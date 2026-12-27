package fr.geotower.data

import fr.geotower.data.api.BdTopoBuilding
import fr.geotower.data.coverage.AntennaSpec
import fr.geotower.data.coverage.SectorRay
import fr.geotower.data.coverage.SectorViewshed
import fr.geotower.data.coverage.TerrainField
import fr.geotower.data.coverage.ViewshedParams
import fr.geotower.data.models.SiteHsEntity
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pont JNI vers les accélérateurs natifs Rust de `libgeotower_builder.so`
 * (parsing binaire sans arbre JSON JVM, calcul viewshed, génération GeoJSON).
 *
 * Chaque méthode retourne `null` si la bibliothèque native n'est pas disponible
 * (ex. tests unitaires JVM hors Android) afin de basculer de manière transparente
 * sur l'implémentation Kotlin pure.
 */
internal object RustNativeEngine {
    private const val SITES_HS_MAGIC = 0x4754_4853 // "GTHS"
    private const val BUILDINGS_MAGIC = 0x4754_4244 // "GTBD"

    private val loaded: Boolean by lazy {
        runCatching {
            System.loadLibrary("geotower_builder")
            true
        }.getOrDefault(false)
    }

    fun isAvailable(): Boolean = loaded

    fun parseSitesHsGeoJson(
        jsonString: String,
        sourceLastUpdate: String?,
        normalizeOperator: (String) -> String,
    ): Pair<List<SiteHsEntity>, String?>? {
        if (!loaded) return null
        val bytes = runCatching { nativeParseSitesHsGeoJson(jsonString) }.getOrNull() ?: return null
        return runCatching { decodeSitesHsBinary(bytes, sourceLastUpdate, normalizeOperator) }.getOrNull()
    }

    internal fun decodeSitesHsBinary(
        bytes: ByteArray,
        sourceLastUpdate: String?,
        normalizeOperator: (String) -> String,
    ): Pair<List<SiteHsEntity>, String?>? {
        if (bytes.size < 12) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (buf.int != SITES_HS_MAGIC) return null

        val generatedAtIso = readOptString(buf)
        val count = buf.int
        if (count < 0 || count > 500_000) return null

        val result = ArrayList<SiteHsEntity>(count.coerceAtMost(4096))
        for (i in 0 until count) {
            val lat = buf.double
            val lon = buf.double
            val propre = buf.int
            val stationAnfr = readReqString(buf)
            val rawOperateur = readReqString(buf)
            val geometryType = readOptString(buf)
            val departement = readOptString(buf)
            val codePostal = readOptString(buf)
            val codeInsee = readOptString(buf)
            val commune = readOptString(buf)
            val voix2g = readOptString(buf)
            val voix3g = readOptString(buf)
            val voix4g = readOptString(buf)
            val voix5g = readOptString(buf)
            val data2g = readOptString(buf)
            val data3g = readOptString(buf)
            val data4g = readOptString(buf)
            val data5g = readOptString(buf)
            val voixGlobal = readOptString(buf)
            val dataGlobal = readOptString(buf)
            val raison = readOptString(buf)
            val detail = readOptString(buf)
            val debutVoix = readOptString(buf)
            val finVoix = readOptString(buf)
            val debutData = readOptString(buf)
            val finData = readOptString(buf)
            val dateDebut = readOptString(buf)
            val dateFin = readOptString(buf)

            result.add(
                SiteHsEntity(
                    idAnfr = stationAnfr,
                    operateur = normalizeOperator(rawOperateur),
                    latitude = lat,
                    longitude = lon,
                    geometryType = geometryType,
                    departement = departement,
                    codePostal = codePostal,
                    codeInsee = codeInsee,
                    commune = commune,
                    voix2g = voix2g,
                    voix3g = voix3g,
                    voix4g = voix4g,
                    voix5g = voix5g,
                    data2g = data2g,
                    data3g = data3g,
                    data4g = data4g,
                    data5g = data5g,
                    voixGlobal = voixGlobal,
                    dataGlobal = dataGlobal,
                    raison = raison,
                    detail = detail,
                    propre = propre,
                    debutVoix = debutVoix,
                    finVoix = finVoix,
                    debutData = debutData,
                    finData = finData,
                    dateDebut = dateDebut,
                    dateFin = dateFin,
                    sourceLastUpdate = sourceLastUpdate,
                )
            )
        }
        return result to generatedAtIso
    }

    fun parseBdTopoBuildings(json: String): List<BdTopoBuilding>? {
        if (!loaded) return null
        val bytes = runCatching { nativeParseBdTopoBuildings(json) }.getOrNull() ?: return null
        return runCatching { decodeBuildingsBinary(bytes) }.getOrNull()
    }

    internal fun decodeBuildingsBinary(bytes: ByteArray): List<BdTopoBuilding>? {
        if (bytes.size < 8) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (buf.int != BUILDINGS_MAGIC) return null

        val count = buf.int
        if (count < 0 || count > 500_000) return null
        val out = ArrayList<BdTopoBuilding>(count.coerceAtMost(4096))
        for (i in 0 until count) {
            val rawRoof = buf.double
            val rawHeight = buf.double
            val minLon = buf.double
            val minLat = buf.double
            val maxLon = buf.double
            val maxLat = buf.double
            val ringCount = buf.int
            if (ringCount < 0 || ringCount > 100_000) return null
            val rings = ArrayList<List<DoubleArray>>(ringCount.coerceAtMost(64))
            for (r in 0 until ringCount) {
                val ptCount = buf.int
                if (ptCount < 0 || ptCount > 500_000) return null
                val pts = ArrayList<DoubleArray>(ptCount.coerceAtMost(256))
                for (p in 0 until ptCount) {
                    val lon = buf.double
                    val lat = buf.double
                    pts.add(doubleArrayOf(lon, lat))
                }
                rings.add(pts)
            }
            out.add(
                BdTopoBuilding(
                    exteriorRings = rings,
                    roofAltitudeAbsolute = if (rawRoof.isNaN()) null else rawRoof,
                    heightMeters = if (rawHeight.isNaN()) null else rawHeight,
                    minLon = minLon,
                    minLat = minLat,
                    maxLon = maxLon,
                    maxLat = maxLat,
                )
            )
        }
        return out
    }

    fun solveViewshedSector(
        field: TerrainField,
        ant: AntennaSpec,
        params: ViewshedParams,
    ): SectorViewshed? {
        if (!loaded) return null
        val rayCount = field.rays.size
        val bearings = DoubleArray(rayCount)
        val rayLengths = IntArray(rayCount)
        var totalSamples = 0
        for (i in 0 until rayCount) {
            val ray = field.rays[i]
            bearings[i] = ray.bearingDeg
            val len = ray.distances.size
            rayLengths[i] = len
            totalSamples += len
        }
        val distancesFlat = DoubleArray(totalSamples)
        val groundFlat = DoubleArray(totalSamples)
        var offset = 0
        for (i in 0 until rayCount) {
            val ray = field.rays[i]
            val len = ray.distances.size
            System.arraycopy(ray.distances, 0, distancesFlat, offset, len)
            System.arraycopy(ray.ground, 0, groundFlat, offset, len)
            offset += len
        }

        val freq = params.frequencyMHz ?: ant.frequencyMHz ?: 0
        val packed = runCatching {
            nativeSolveViewshedSector(
                bearings = bearings,
                rayLengths = rayLengths,
                distancesFlat = distancesFlat,
                groundFlat = groundFlat,
                siteGroundM = field.siteGroundM,
                maxRadiusM = field.maxRadiusM,
                antAzimutDeg = ant.azimutDeg,
                antTxHeightM = ant.txHeightM,
                antOmni = ant.omni,
                freqMHz = freq,
                curvature = params.curvature,
                fresnel = params.fresnel,
                tiltDeg = params.tiltDeg,
                verticalBeamwidthDeg = params.verticalBeamwidthDeg,
                theta3dbDeg = params.theta3dbDeg,
                patternAmDb = params.patternAmDb,
                gainThresholdDb = params.gainThresholdDb,
                receiverHeightM = params.receiverHeightM,
            )
        }.getOrNull() ?: return null

        val rays = ArrayList<SectorRay>(packed.size / 3)
        var idx = 0
        while (idx + 2 < packed.size) {
            rays.add(SectorRay(packed[idx], packed[idx + 1], packed[idx + 2]))
            idx += 3
        }
        return SectorViewshed(ant, rays)
    }

    fun buildAzimuthRaysGeoJson(
        startLons: DoubleArray,
        startLats: DoubleArray,
        endLons: DoubleArray,
        endLats: DoubleArray,
        colorsRgb: IntArray,
    ): String? {
        if (!loaded) return null
        return runCatching {
            nativeBuildAzimuthRaysGeoJson(startLons, startLats, endLons, endLats, colorsRgb)
        }.getOrNull()
    }

    fun buildSiteDotsGeoJson(
        lons: DoubleArray,
        lats: DoubleArray,
        colorsRgb: IntArray,
        idAnfrs: Array<String>,
    ): String? {
        if (!loaded) return null
        return runCatching {
            nativeBuildSiteDotsGeoJson(lons, lats, colorsRgb, idAnfrs)
        }.getOrNull()
    }

    private fun readReqString(buf: ByteBuffer): String {
        val len = buf.int
        if (len <= 0) return ""
        if (len > buf.remaining()) throw java.nio.BufferUnderflowException()
        val bytes = ByteArray(len)
        buf.get(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    private fun readOptString(buf: ByteBuffer): String? {
        val len = buf.int
        if (len < 0) return null
        if (len == 0) return ""
        if (len > buf.remaining()) throw java.nio.BufferUnderflowException()
        val bytes = ByteArray(len)
        buf.get(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    @JvmStatic
    private external fun nativeParseSitesHsGeoJson(json: String): ByteArray?

    @JvmStatic
    private external fun nativeParseBdTopoBuildings(json: String): ByteArray?

    @JvmStatic
    private external fun nativeSolveViewshedSector(
        bearings: DoubleArray,
        rayLengths: IntArray,
        distancesFlat: DoubleArray,
        groundFlat: DoubleArray,
        siteGroundM: Double,
        maxRadiusM: Double,
        antAzimutDeg: Double,
        antTxHeightM: Double,
        antOmni: Boolean,
        freqMHz: Int,
        curvature: Boolean,
        fresnel: Boolean,
        tiltDeg: Double,
        verticalBeamwidthDeg: Double,
        theta3dbDeg: Double,
        patternAmDb: Double,
        gainThresholdDb: Double,
        receiverHeightM: Double,
    ): DoubleArray?

    @JvmStatic
    private external fun nativeBuildAzimuthRaysGeoJson(
        startLons: DoubleArray,
        startLats: DoubleArray,
        endLons: DoubleArray,
        endLats: DoubleArray,
        colorsRgb: IntArray,
    ): String?

    @JvmStatic
    private external fun nativeBuildSiteDotsGeoJson(
        lons: DoubleArray,
        lats: DoubleArray,
        colorsRgb: IntArray,
        idAnfrs: Array<String>,
    ): String?
}
