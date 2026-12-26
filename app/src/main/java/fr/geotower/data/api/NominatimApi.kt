package fr.geotower.data.api

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import fr.geotower.BuildConfig
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.utils.AppLogger
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.Locale

data class NominatimArea(
    val latNorth: Double,
    val lonEast: Double,
    val latSouth: Double,
    val lonWest: Double,
    val geoJsonFeature: String?,
    val polygons: List<List<NominatimGeoPoint>>
)

data class NominatimGeoPoint(
    val latitude: Double,
    val longitude: Double
)

object GeoTowerDataCoverage {
    private val supportedCountryCodes = setOf(
        "FR",
        "CA",
        "GP",
        "MQ",
        "GF",
        "RE",
        "YT",
        "PM",
        "NC",
        "PF",
        "WF",
        "BL",
        "MF"
    )

    val nominatimCountryCodes: String =
        supportedCountryCodes.joinToString(",") { it.lowercase(Locale.US) }

    fun isKnownUnsupportedCountryCode(countryCode: String?): Boolean {
        val normalizedCountryCode = countryCode
            ?.trim()
            ?.uppercase(Locale.US)
            .orEmpty()
        return normalizedCountryCode.isNotEmpty() &&
            normalizedCountryCode !in supportedCountryCodes
    }
}

object NominatimApi {
    private const val TAG = "GeoTowerNominatim"
    private const val SEARCH_URL = "https://nominatim.openstreetmap.org/search"

    /**
     * Simplification du tracé demandée au serveur, en degrés (~0,004° ≈ 400 m). Un contour
     * départemental brut pèse plusieurs milliers de points, invisibles à l'échelle où on l'affiche
     * mais coûteux à transporter puis à redessiner à chaque image.
     */
    private const val ADMIN_AREA_POLYGON_THRESHOLD = 0.004
    private const val CANADA_PROVINCE_POLYGON_THRESHOLD = 0.02

    private val userAgent = "GeoTower/${BuildConfig.VERSION_NAME} (Android)"

    fun searchArea(query: String, polygonThreshold: Double? = null): NominatimArea? {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isBlank()) return null

        return execute(polygonThreshold) { builder -> builder.addQueryParameter("q", trimmedQuery) }
    }

    /**
     * Contour d'un département, d'une région ou d'une province canadienne, pour l'habillage de la
     * carte.
     *
     * La requête est **structurée** (`state` pour une région/province, `county` pour un
     * département, les niveaux OSM correspondants) : un `q` libre ferait tomber « Nord » sur un
     * quartier portant ce nom. Repli sur la recherche libre pour les collectivités que ce
     * découpage ne couvre pas.
     */
    fun searchAdminAreaOutline(
        name: String,
        isRegion: Boolean,
        countryName: String = "France",
        countryCode: String? = null
    ): NominatimArea? {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return null

        val threshold = if (countryCode.equals("CA", ignoreCase = true)) {
            CANADA_PROVINCE_POLYGON_THRESHOLD
        } else {
            ADMIN_AREA_POLYGON_THRESHOLD
        }
        val structured = execute(threshold, countryCode = countryCode) { builder ->
            builder.addQueryParameter(if (isRegion) "state" else "county", trimmedName)
        }
        if (structured != null && structured.polygons.isNotEmpty()) return structured

        return execute(threshold, countryCode = countryCode) { builder ->
            builder.addQueryParameter("q", "$trimmedName, $countryName")
        }
    }

    private fun execute(
        polygonThreshold: Double?,
        countryCode: String? = null,
        applyQuery: (okhttp3.HttpUrl.Builder) -> Unit
    ): NominatimArea? {
        if (
            !RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.MAP_SEARCH_NOMINATIM) ||
            !RemoteFeatureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.SEARCH_NOMINATIM)
        ) {
            return null
        }

        val urlBuilder = SEARCH_URL.toHttpUrl().newBuilder()
        applyQuery(urlBuilder)
        urlBuilder
            .addQueryParameter("format", "json")
            .addQueryParameter("polygon_geojson", "1")
            .addQueryParameter(
                "countrycodes",
                countryCode?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() }
                    ?: GeoTowerDataCoverage.nominatimCountryCodes
            )
            .addQueryParameter("limit", "10")
        if (polygonThreshold != null) {
            urlBuilder.addQueryParameter(
                "polygon_threshold",
                String.format(Locale.US, "%.4f", polygonThreshold)
            )
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", userAgent)
            .build()

        return try {
            RetrofitClient.currentClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    AppLogger.w(TAG, "Nominatim request failed code=${response.code}")
                    return@use null
                }
                val body = response.body?.string() ?: return@use null
                parseNominatimArea(body)
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "Nominatim request failed", e)
            null
        }
    }
}

internal fun parseNominatimArea(json: String): NominatimArea? {
    return runCatching {
        val root = JsonParser.parseString(json).asJsonArrayOrNull() ?: return@runCatching null
        if (root.size() == 0) return@runCatching null

        val areas = (0 until root.size())
            .mapNotNull { index -> root[index].asJsonObjectOrNull()?.toNominatimAreaOrNull() }

        areas.firstOrNull { it.polygons.isNotEmpty() } ?: areas.firstOrNull()
    }.getOrNull()
}

private fun JsonObject.toNominatimAreaOrNull(): NominatimArea? {
    val boundingBox = get("boundingbox").asJsonArrayOrNull() ?: return null
    if (boundingBox.size() < 4) return null

    val geoJson = get("geojson").asJsonObjectOrNull()
    return NominatimArea(
        latSouth = boundingBox[0].asDoubleValue(),
        latNorth = boundingBox[1].asDoubleValue(),
        lonWest = boundingBox[2].asDoubleValue(),
        lonEast = boundingBox[3].asDoubleValue(),
        geoJsonFeature = geoJson?.let { geometry ->
            """{"type":"Feature","properties":{},"geometry":$geometry}"""
        },
        polygons = geoJson?.let(::extractNominatimGeoJsonPolygons).orEmpty()
    )
}

private fun extractNominatimGeoJsonPolygons(geoJson: JsonObject): List<List<NominatimGeoPoint>> {
    return when (geoJson.get("type")?.asString) {
        "Polygon" -> extractNominatimPolygonRings(geoJson.get("coordinates").asJsonArrayOrNull())
        "MultiPolygon" -> {
            val polygons = mutableListOf<List<NominatimGeoPoint>>()
            val coordinates = geoJson.get("coordinates").asJsonArrayOrNull() ?: return emptyList()
            for (index in 0 until coordinates.size()) {
                polygons += extractNominatimPolygonRings(coordinates[index].asJsonArrayOrNull())
            }
            polygons
        }
        else -> emptyList()
    }
}

private fun extractNominatimPolygonRings(coordinates: JsonArray?): List<List<NominatimGeoPoint>> {
    if (coordinates == null) return emptyList()

    val rings = mutableListOf<List<NominatimGeoPoint>>()
    for (ringIndex in 0 until coordinates.size()) {
        val ring = coordinates[ringIndex].asJsonArrayOrNull() ?: continue
        val points = mutableListOf<NominatimGeoPoint>()
        for (pointIndex in 0 until ring.size()) {
            val point = ring[pointIndex].asJsonArrayOrNull() ?: continue
            if (point.size() < 2) continue
            points += NominatimGeoPoint(
                latitude = point[1].asDoubleValue(),
                longitude = point[0].asDoubleValue()
            )
        }
        if (points.size >= 3) rings += points
    }
    return rings
}

private fun JsonElement?.asJsonArrayOrNull(): JsonArray? {
    return this?.takeIf { it.isJsonArray }?.asJsonArray
}

private fun JsonElement?.asJsonObjectOrNull(): JsonObject? {
    return this?.takeIf { it.isJsonObject }?.asJsonObject
}

private fun JsonElement.asDoubleValue(): Double {
    return if (isJsonPrimitive && asJsonPrimitive.isString) asString.toDouble() else asDouble
}
