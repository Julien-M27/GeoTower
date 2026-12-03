package fr.geotower.wear.data.network

import android.location.Location
import android.util.Log
import com.google.gson.annotations.SerializedName
import fr.geotower.wear.BuildConfig
import fr.geotower.wear.data.model.WearOperatorSite
import fr.geotower.wear.data.model.WearTower
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface WearLiveSitesApi {
    @GET("api/v2/live/{country}/sites/nearby")
    suspend fun getNearbySites(
        @Path("country") country: String,
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("limit") limit: Int = 20,
        @Query("radius_km") radiusKm: Double = 5.0,
        @Query("active_only") activeOnly: Boolean = true
    ): Response<WearLiveSitesResponseDto>
}

data class WearLiveSitesResponseDto(
    @SerializedName("sites") val sites: List<WearLiveSiteSummaryDto> = emptyList()
)

data class WearLiveSiteSummaryDto(
    @SerializedName("id_anfr") val idAnfr: String? = null,
    @SerializedName("operator_name") val operatorName: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("azimuts") val azimuts: String? = null,
    @SerializedName("commune") val commune: String? = null,
    @SerializedName("adresse") val adresse: String? = null,
    @SerializedName("nature_support") val natureSupport: String? = null,
    @SerializedName("hauteur") val hauteur: Double? = null,
    @SerializedName("tech_mask") val techMask: Int? = null,
    @SerializedName("band_mask") val bandMask: Int? = null
)

object WearWebApiClient {
    private const val TAG = "WearWebApiClient"
    private const val PRIMARY_BASE_URL = "https://api.geotower.fr/"
    private const val MIRROR_BASE_URL = "https://geotower.cajejuma.fr/api/"

    @Volatile
    var currentServer: fr.geotower.wear.data.model.WearApiServer = fr.geotower.wear.data.model.WearApiServer.AUTO

    // Timeouts adaptés au Bluetooth proxy Wear OS (latence plus élevée qu'en Wi-Fi direct)
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "GeoTower-WearOS/${BuildConfig.VERSION_NAME}")
                .header("Accept", "application/json")
                .build()
            chain.proceed(req)
        }
        .build()

    private val primaryApi: WearLiveSitesApi by lazy {
        Retrofit.Builder()
            .baseUrl(PRIMARY_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WearLiveSitesApi::class.java)
    }

    private val mirrorApi: WearLiveSitesApi by lazy {
        Retrofit.Builder()
            .baseUrl(MIRROR_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WearLiveSitesApi::class.java)
    }

    private fun orderedServers(): List<Pair<String, WearLiveSitesApi>> = when (currentServer) {
        fr.geotower.wear.data.model.WearApiServer.PRIMARY -> listOf(PRIMARY_BASE_URL to primaryApi)
        fr.geotower.wear.data.model.WearApiServer.MIRROR -> listOf(MIRROR_BASE_URL to mirrorApi)
        fr.geotower.wear.data.model.WearApiServer.AUTO -> listOf(
            PRIMARY_BASE_URL to primaryApi,
            MIRROR_BASE_URL to mirrorApi
        )
    }

    suspend fun fetchNearbyTowers(lat: Double, lon: Double, radiusKm: Double = 5.0, limit: Int = 15): List<WearTower> = withContext(Dispatchers.IO) {
        Log.i(TAG, "fetchNearbyTowers début : lat=$lat, lon=$lon, radius=$radiusKm, limit=$limit, server=$currentServer")

        val isCanada = lat in 41.0..84.0 && lon in -142.0..-52.0 &&
            !(lat in 46.7..47.2 && lon in -56.5..-56.0)
        val country = if (isCanada) "ca" else "fr"

        for ((baseUrl, liveApi) in orderedServers()) {
            // Interrogation directe de l'API Live v2 (FR / CA) avec regroupement par support physique
            Log.i(TAG, "Interrogation de l'API Live v2 ($baseUrl/$country)...")
            try {
                val resp = liveApi.getNearbySites(country = country, lat = lat, lon = lon, limit = limit * 2, radiusKm = radiusKm)
                if (resp.isSuccessful) {
                    val rawSites = resp.body()?.sites.orEmpty()
                    if (rawSites.isNotEmpty()) {
                        val resultsArray = FloatArray(2)
                        val supportMap = mutableMapOf<String, MutableList<WearLiveSiteSummaryDto>>()

                        for (site in rawSites) {
                            val siteLat = site.latitude ?: continue
                            val siteLon = site.longitude ?: continue
                            val key = "${roundTo4(siteLat)}_${roundTo4(siteLon)}"
                            supportMap.getOrPut(key) { mutableListOf() }.add(site)
                        }

                        val parsedV2 = supportMap.values.mapNotNull { group ->
                            val first = group.first()
                            val siteLat = first.latitude ?: return@mapNotNull null
                            val siteLon = first.longitude ?: return@mapNotNull null

                            Location.distanceBetween(lat, lon, siteLat, siteLon, resultsArray)
                            val distance = resultsArray[0]
                            val bearing = (resultsArray[1] + 360f) % 360f

                            val addressParts = listOfNotNull(first.adresse, first.commune).filter { it.isNotBlank() }
                            val formattedAddress = if (addressParts.isEmpty()) "Site relais" else addressParts.joinToString(", ")

                            val operatorsList = group.map { s ->
                                val opName = s.operatorName ?: "Inconnu"
                                val azList = s.azimuts?.split(",", ";", "-")
                                    ?.mapNotNull { it.replace("°", "").trim().toIntOrNull() }
                                    ?.distinct()
                                    ?.sorted() ?: listOf(0, 120, 240)

                                WearOperatorSite(
                                    operator = opName,
                                    technologies = parseTechMask(s.techMask ?: 0),
                                    bands = fr.geotower.wear.data.model.BandFormatter.formatBands(s.bandMask ?: 0, s.techMask ?: 0),
                                    azimuths = azList,
                                    rawTechMask = s.techMask ?: 0,
                                    rawBandMask = s.bandMask ?: 0
                                )
                            }.distinctBy { it.operator }

                            WearTower(
                                id = first.idAnfr ?: first.hashCode().toString(),
                                distanceMeters = distance.toInt(),
                                bearingDegrees = bearing.toInt(),
                                address = formattedAddress,
                                latitude = siteLat,
                                longitude = siteLon,
                                supportType = first.natureSupport ?: "Pylône autostable",
                                supportHeight = first.hauteur?.toInt() ?: 35,
                                operators = operatorsList,
                                source = "web_api"
                            )
                        }.sortedBy { it.distanceMeters }.take(limit)

                        if (parsedV2.isNotEmpty()) {
                            Log.i(TAG, "Succès API Live v2 ($baseUrl/$country) : ${parsedV2.size} supports agrégés")
                            return@withContext parsedV2
                        }
                    }
                } else {
                    Log.w(TAG, "Erreur API Live v2 ($baseUrl/$country) : HTTP ${resp.code()}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erreur API Live v2 ($baseUrl/$country) : ${e.message}", e)
            }
        }

        emptyList()
    }

    private fun parseWatchApiJson(jsonStr: String, userLat: Double, userLon: Double): List<WearTower> {
        val root = JSONObject(jsonStr)
        val sitesArray = root.optJSONArray("sites") ?: return emptyList()
        val result = mutableListOf<WearTower>()

        for (i in 0 until sitesArray.length()) {
            val obj = sitesArray.getJSONObject(i)
            val d = obj.optInt("d", 0)
            val az = obj.optInt("az", 0)
            val lat = obj.optDouble("lat", userLat)
            val lon = obj.optDouble("lon", userLon)
            val supName = obj.optString("sup_name").ifBlank { obj.optString("support_name", "Pylône autostable") }
            val h = obj.optInt("h", 30)
            val addr = obj.optString("addr", "")
            val loc = obj.optString("loc", "")
            val fullAddr = if (addr.isNotBlank() && loc.isNotBlank()) "$addr, $loc" else (addr.ifBlank { loc })

            val opsArray = obj.optJSONArray("ops")
            val opList = mutableListOf<WearOperatorSite>()
            if (opsArray != null) {
                for (j in 0 until opsArray.length()) {
                    val opObj = opsArray.getJSONObject(j)
                    val opId = opObj.optInt("id", 1)
                    val directName = opObj.optString("name", "").ifBlank { null }
                    val opName = directName ?: when (opId) {
                        1 -> "ORANGE"
                        2 -> "SFR"
                        3 -> "BOUYGUES TELECOM"
                        4 -> "FREE"
                        5 -> "DIGICEL"
                        6 -> "FREE CARAÏBE"
                        7 -> "OUTREMER TELECOM"
                        8 -> "UTS CARAÏBE"
                        9 -> "DAUPHIN TELECOM"
                        10 -> "SRR"
                        11 -> "TELCO OI"
                        12 -> "ZEOP"
                        13 -> "MAORÉ MOBILE"
                        14 -> "SPM TELECOM"
                        15 -> "GLOBALTEL"
                        16 -> "OPT NC"
                        17 -> "ONATi"
                        18 -> "PMT / VODAFONE"
                        19 -> "ORA"
                        20 -> "SPT"
                        21 -> "ROGERS"
                        22 -> "BELL"
                        23 -> "TELUS"
                        24 -> "VIDÉOTRON"
                        25 -> "FREEDOM"
                        26 -> "SASKTEL"
                        27 -> "XPLORE"
                        28 -> "EASTLINK"
                        29 -> "TBAYTEL"
                        30 -> "SSI MICRO"
                        31 -> "ECOTEL"
                        32 -> "COGECO"
                        33 -> "SOGETEL"
                        34 -> "ICE WIRELESS"
                        else -> "AUTRE"
                    }
                    val t = opObj.optString("t", "4G / 5G")
                    val rawBands = opObj.optString("bands", "")
                    val bandMask = opObj.optInt("band_mask", opObj.optInt("bm", 0))
                    val techMask = opObj.optInt("tech_mask", opObj.optInt("tm", 0))
                    val formattedBands = if (bandMask != 0 || techMask != 0) {
                        fr.geotower.wear.data.model.BandFormatter.formatBands(bandMask, techMask)
                    } else {
                        fr.geotower.wear.data.model.BandFormatter.normalizeBandsString(rawBands, t)
                    }
                    val azArray = opObj.optJSONArray("az")
                    val azimList = mutableListOf<Int>()
                    if (azArray != null) {
                        for (k in 0 until azArray.length()) {
                            azimList.add(azArray.getInt(k))
                        }
                    }
                    opList.add(
                        WearOperatorSite(
                            operator = opName,
                            technologies = t,
                            bands = formattedBands,
                            azimuths = azimList.ifEmpty { listOf(0, 120, 240) },
                            rawTechMask = techMask,
                            rawBandMask = bandMask
                        )
                    )
                }
            }

            result.add(
                WearTower(
                    id = obj.optString("id", i.toString()),
                    distanceMeters = d,
                    bearingDegrees = az,
                    address = fullAddr,
                    latitude = lat,
                    longitude = lon,
                    supportType = supName,
                    supportHeight = h,
                    operators = opList,
                    source = "web_api"
                )
            )
        }
        return result
    }

    private fun roundTo4(v: Double): Double = Math.round(v * 10000.0) / 10000.0

    private fun parseTechMask(mask: Int): String {
        val techs = mutableListOf<String>()
        if (mask and 1 != 0) techs.add("2G")
        if (mask and 2 != 0) techs.add("3G")
        if (mask and 4 != 0) techs.add("4G")
        if (mask and 8 != 0) techs.add("5G")
        return if (techs.isEmpty()) "4G / 5G" else techs.joinToString(" / ")
    }
}
