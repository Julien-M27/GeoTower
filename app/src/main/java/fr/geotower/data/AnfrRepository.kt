package fr.geotower.data

import kotlin.math.roundToInt
import android.content.Context
import android.os.Handler
import android.os.Looper
import fr.geotower.data.api.AnfrApi
import fr.geotower.data.api.LiveDatabaseStatus
import fr.geotower.data.api.LiveSitesClient
import fr.geotower.data.api.SitesHsRebuildDto
import androidx.sqlite.db.SimpleSQLiteQuery
import fr.geotower.data.db.AppDatabase
import fr.geotower.data.db.CommuneNameRow
import fr.geotower.data.db.CommuneSiteCountRow
import fr.geotower.data.db.DepartmentOperatorTechRow
import fr.geotower.data.db.DepartmentStatRow
import fr.geotower.data.db.GeoTowerDatabaseValidator
import fr.geotower.data.db.GeoTowerDao
import fr.geotower.data.db.InseeRangeBoundsRow
import fr.geotower.data.db.InvalidGeoTowerDatabaseException
import fr.geotower.data.db.RadioStatRow
import fr.geotower.data.db.SupportRadioStatsRow
import fr.geotower.data.db.WeeklyRadioStatRow
import fr.geotower.data.models.AntenneDbEntity
import fr.geotower.data.models.CoverageSiteLocationEntity
import fr.geotower.data.models.DbCluster
import fr.geotower.data.models.FaisceauxEntity
import fr.geotower.data.models.FavoriteScopeSiteRow
import fr.geotower.data.models.FhLinkItem
import fr.geotower.data.models.FrequencyDetailsCodec
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.toFhLinkItem
import fr.geotower.data.models.LiveSiteResponseDto
import fr.geotower.data.models.PhysiqueEntity
import fr.geotower.data.models.RadioFilterMasks
import fr.geotower.data.models.RefTypeAntenneDbEntity
import fr.geotower.data.models.TechniqueEntity
import fr.geotower.data.models.isDeclaredActive
import fr.geotower.data.models.toSiteNetworkIds
import fr.geotower.data.build.OfficialSources
import fr.geotower.data.build.RawSourceDownloader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import fr.geotower.data.api.SignalQuestClient
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.models.SiteHsEntity
import fr.geotower.data.outages.LocalOutageGenerator
import fr.geotower.data.outages.DailyOutageFetcher
import fr.geotower.data.outages.LocalOutageProvider
import fr.geotower.data.outages.OutageSourceMode
import fr.geotower.data.outages.SitesHsGeoJsonParser
import fr.geotower.data.outages.NoOutageProgress
import fr.geotower.data.outages.OutageLocalCache
import fr.geotower.data.outages.OutageLocalConfig
import fr.geotower.data.outages.CachedServerOutages
import fr.geotower.data.outages.OutageProgressCallback
import fr.geotower.data.outages.OutageServerInfo
import fr.geotower.data.outages.HTTP_TOO_MANY_REQUESTS
import fr.geotower.data.outages.ServerOutageCache
import fr.geotower.utils.MobileFrequencyRanges
import fr.geotower.data.outages.ServerOutageRebuildStatus
import fr.geotower.data.outages.parseServerDetail
import fr.geotower.data.outages.parseSitesHsRebuildBody
import fr.geotower.data.outages.toRebuildStatus
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger
import fr.geotower.utils.CommuneNameMatching
import fr.geotower.utils.DepartmentCodes
import fr.geotower.utils.FrenchAdminAreas
import fr.geotower.utils.FrequencyFilterSelection
import fr.geotower.utils.OperatorColors
import fr.geotower.data.models.toDepartmentOperatorTechRow
import fr.geotower.data.models.toDepartmentStatRow
import fr.geotower.data.models.toLocalisationEntity
import fr.geotower.data.models.toPhysiqueEntity
import fr.geotower.data.models.toRadioStatRow
import fr.geotower.data.models.toTechniqueEntity
import fr.geotower.data.models.toWeeklyRadioStatRow
import fr.geotower.data.hidden.HiddenSitesStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.cos

data class ActiveSupportRadioCounts(
    val techCounts: Map<String, Int>,
    val bandCounts: Map<String, Int>
)

/**
 * Emprise d'une zone administrative (département ou région), déduite des stations qui y sont
 * déclarées : la base ne porte aucun contour administratif, l'enveloppe des sites est donc le
 * meilleur cadrage disponible.
 */
data class AdminAreaExtent(
    val latNorth: Double,
    val lonEast: Double,
    val latSouth: Double,
    val lonWest: Double
)

private data class ActiveRadioKeys(
    val techKeys: Set<String>,
    val bandKeys: Set<String>
)

private val digitsRegex = Regex("\\d+")

private const val DETAIL_BACKED_5G_BANDS =
    RadioFilterMasks.BAND_5G_1400 or RadioFilterMasks.BAND_5G_4200 or RadioFilterMasks.BAND_5G_26000

private fun buildActiveSupportRadioCounts(rows: List<SupportRadioStatsRow>): ActiveSupportRadioCounts {
    val techSupportIds = mutableMapOf<String, MutableSet<String>>()
    val bandSupportIds = mutableMapOf<String, MutableSet<String>>()

    rows.forEach { row ->
        val decodedDetails = FrequencyDetailsCodec.decodeBlob(row.encodedDetailsFrequences)
        val detailedKeys = activeRadioKeysFromDetails(decodedDetails)
        val hasDetailedActiveKeys = detailedKeys.techKeys.isNotEmpty() || detailedKeys.bandKeys.isNotEmpty()
        val techKeys = if (hasDetailedActiveKeys) {
            detailedKeys.techKeys
        } else if (row.isActiveGlobally()) {
            techKeysFromMask(row.techMask)
        } else {
            emptySet()
        }
        val bandKeys = if (hasDetailedActiveKeys) {
            detailedKeys.bandKeys
        } else if (row.isActiveGlobally()) {
            bandKeysFromMask(row.bandMask)
        } else {
            emptySet()
        }

        techKeys.forEach { techKey ->
            techSupportIds.getOrPut(techKey) { mutableSetOf() }.add(row.idSupport)
        }
        bandKeys.forEach { bandKey ->
            bandSupportIds.getOrPut(bandKey) { mutableSetOf() }.add(row.idSupport)
        }
    }

    return ActiveSupportRadioCounts(
        techCounts = techSupportIds.mapValues { it.value.size },
        bandCounts = bandSupportIds.mapValues { it.value.size }
    )
}

private fun SupportRadioStatsRow.isActiveGlobally(): Boolean {
    if (hasActive == 1) return true

    val normalizedStatus = statut.orEmpty().lowercase(Locale.ROOT)
    return normalizedStatus.contains("en service") || normalizedStatus.contains("techniquement")
}

private fun activeRadioKeysFromDetails(details: String?): ActiveRadioKeys {
    if (details.isNullOrBlank()) return ActiveRadioKeys(emptySet(), emptySet())

    val techKeys = mutableSetOf<String>()
    val bandKeys = mutableSetOf<String>()
    details.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .forEach { line ->
            val parts = line.split("|").map { it.trim() }
            val rawFrequency = parts.getOrNull(0).orEmpty()
            val status = parts.getOrNull(1).orEmpty()
            if (isActiveFrequencyStatus(status)) {
                rawFrequencyToTechKey(rawFrequency)?.let { techKeys.add(it) }
                bandKeys.addAll(frequencyKeysFromRawDetails(rawFrequency))
            }
        }

    return ActiveRadioKeys(techKeys, bandKeys)
}

internal fun radioBandMaskFromFrequencyDetails(details: String?): Int {
    if (details.isNullOrBlank()) return 0

    var mask = 0
    details.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .forEach { line ->
            val rawFrequency = line.split("|", limit = 2).firstOrNull().orEmpty().trim()
            frequencyKeysFromRawDetails(rawFrequency).forEach { key ->
                mask = mask or radioBandMaskForKey(key)
            }
        }

    return mask
}

private fun isActiveFrequencyStatus(status: String): Boolean {
    val normalized = status.lowercase(Locale.ROOT)
    return normalized.contains("en service") || normalized.contains("techniquement")
}

private fun rawFrequencyToTechKey(rawFrequency: String): String? {
    val systemName = rawFrequency.substringBefore(":").trim().uppercase(Locale.ROOT)
    val gen = when {
        systemName.contains("5G") || systemName.contains("NR") -> 5
        systemName.contains("4G") || systemName.contains("LTE") -> 4
        systemName.contains("3G") || systemName.contains("UMTS") -> 3
        systemName.contains("2G") || systemName.contains("GSM") -> 2
        else -> 0
    }
    return gen.takeIf { it in 2..5 }?.let { "${it}G" }
}

private fun frequencyKeysFromRawDetails(rawFrequency: String): Set<String> {
    val techKey = rawFrequencyToTechKey(rawFrequency) ?: return emptySet()
    val gen = techKey.removeSuffix("G").toIntOrNull() ?: return emptySet()
    val systemName = rawFrequency.substringBefore(":").trim().uppercase(Locale.ROOT)
    val knownValues = MobileFrequencyRanges.valuesForGeneration(gen)
    val systemNumbers = digitsRegex.findAll(systemName)
        .mapNotNull { it.value.toIntOrNull() }
        .toList()
    val systemValue = systemNumbers
        .filter { it in knownValues }
        .maxOrNull()
        ?: if (gen == 5 && systemNumbers.contains(26)) 26000 else null

    if (systemValue != null) return setOf("$techKey|$systemValue")

    val preciseFrequencies = rawFrequency.substringAfter(":", "")
    return MobileFrequencyRanges.valuesFromRanges(gen, preciseFrequencies).map { "$techKey|$it" }.toSet()
}

private fun techKeysFromMask(mask: Int): Set<String> = buildSet {
    if ((mask and RadioFilterMasks.TECH_2G) != 0) add("2G")
    if ((mask and RadioFilterMasks.TECH_3G) != 0) add("3G")
    if ((mask and RadioFilterMasks.TECH_4G) != 0) add("4G")
    if ((mask and RadioFilterMasks.TECH_5G) != 0) add("5G")
}

private fun bandKeysFromMask(mask: Int): Set<String> = buildSet {
    if ((mask and RadioFilterMasks.BAND_2G_900) != 0) add("2G|900")
    if ((mask and RadioFilterMasks.BAND_2G_1800) != 0) add("2G|1800")
    if ((mask and RadioFilterMasks.BAND_3G_900) != 0) add("3G|900")
    if ((mask and RadioFilterMasks.BAND_3G_1900) != 0) add("3G|1900")
    if ((mask and RadioFilterMasks.BAND_3G_2100) != 0) add("3G|2100")
    if ((mask and RadioFilterMasks.BAND_4G_600) != 0) add("4G|600")
    if ((mask and RadioFilterMasks.BAND_4G_700) != 0) add("4G|700")
    if ((mask and RadioFilterMasks.BAND_4G_800) != 0) add("4G|800")
    if ((mask and RadioFilterMasks.BAND_4G_900) != 0) add("4G|900")
    if ((mask and RadioFilterMasks.BAND_4G_1800) != 0) add("4G|1800")
    if ((mask and RadioFilterMasks.BAND_4G_2100) != 0) add("4G|2100")
    if ((mask and RadioFilterMasks.BAND_4G_2300) != 0) add("4G|2300")
    if ((mask and RadioFilterMasks.BAND_4G_2600) != 0) add("4G|2600")
    if ((mask and RadioFilterMasks.BAND_4G_3500) != 0) add("4G|3500")
    if ((mask and RadioFilterMasks.BAND_5G_600) != 0) add("5G|600")
    if ((mask and RadioFilterMasks.BAND_5G_700) != 0) add("5G|700")
    if ((mask and RadioFilterMasks.BAND_5G_850) != 0) add("5G|850")
    if ((mask and RadioFilterMasks.BAND_5G_1400) != 0) add("5G|1400")
    if ((mask and RadioFilterMasks.BAND_5G_1900) != 0) add("5G|1900")
    if ((mask and RadioFilterMasks.BAND_5G_2000) != 0) add("5G|2000")
    if ((mask and RadioFilterMasks.BAND_5G_2100) != 0) add("5G|2100")
    if ((mask and RadioFilterMasks.BAND_5G_2600) != 0) add("5G|2600")
    if ((mask and RadioFilterMasks.BAND_5G_3500) != 0) add("5G|3500")
    if ((mask and RadioFilterMasks.BAND_5G_3800) != 0) add("5G|3800")
    if ((mask and RadioFilterMasks.BAND_5G_4200) != 0) add("5G|4200")
    if ((mask and RadioFilterMasks.BAND_5G_26000) != 0) add("5G|26000")
}

private fun radioBandMaskForKey(key: String): Int {
    return when (key) {
        "2G|900" -> RadioFilterMasks.BAND_2G_900
        "2G|1800" -> RadioFilterMasks.BAND_2G_1800
        "3G|900" -> RadioFilterMasks.BAND_3G_900
        "3G|1900" -> RadioFilterMasks.BAND_3G_1900
        "3G|2100" -> RadioFilterMasks.BAND_3G_2100
        "4G|600" -> RadioFilterMasks.BAND_4G_600
        "4G|700" -> RadioFilterMasks.BAND_4G_700
        "4G|800" -> RadioFilterMasks.BAND_4G_800
        "4G|900" -> RadioFilterMasks.BAND_4G_900
        "4G|1800" -> RadioFilterMasks.BAND_4G_1800
        "4G|2100" -> RadioFilterMasks.BAND_4G_2100
        "4G|2300" -> RadioFilterMasks.BAND_4G_2300
        "4G|2600" -> RadioFilterMasks.BAND_4G_2600
        "4G|3500" -> RadioFilterMasks.BAND_4G_3500
        "5G|600" -> RadioFilterMasks.BAND_5G_600
        "5G|700" -> RadioFilterMasks.BAND_5G_700
        "5G|850" -> RadioFilterMasks.BAND_5G_850
        "5G|1400" -> RadioFilterMasks.BAND_5G_1400
        "5G|1900" -> RadioFilterMasks.BAND_5G_1900
        "5G|2000" -> RadioFilterMasks.BAND_5G_2000
        "5G|2100" -> RadioFilterMasks.BAND_5G_2100
        "5G|2600" -> RadioFilterMasks.BAND_5G_2600
        "5G|3500" -> RadioFilterMasks.BAND_5G_3500
        "5G|3800" -> RadioFilterMasks.BAND_5G_3800
        "5G|4200" -> RadioFilterMasks.BAND_5G_4200
        "5G|26000" -> RadioFilterMasks.BAND_5G_26000
        else -> 0
    }
}

/**
 * Rayons de repli de la recherche « à proximité » en base en ligne, en km.
 *
 * Le dernier palier vaut le plafond du serveur (`liveApiNearbyHardMaxRadiusKm`), soit un peu plus
 * que la demi-circonférence terrestre (20 037 km) : aucun point du globe ne peut lui échapper.
 */
private val LIVE_NEARBY_FALLBACK_RADII_KM = listOf(200.0, 1_000.0, 20_100.0)

/** Tolérance de comparaison des rayons renvoyés par le serveur, en km. */
private const val LIVE_NEARBY_RADIUS_EPSILON_KM = 0.001

/**
 * Le serveur renvoie le rayon qu'il a réellement appliqué (`radius_km`) et le borne de son côté.
 * S'il l'a rogné, élargir encore ne changerait rien à la réponse : autant s'arrêter là plutôt que
 * de rejouer la même requête plafonnée.
 */
internal fun liveNearbyRadiusWasClampedByServer(requestedKm: Double, effectiveKm: Double?): Boolean {
    if (effectiveKm == null) return false
    return effectiveKm < requestedKm - LIVE_NEARBY_RADIUS_EPSILON_KM
}

/**
 * Rayons successifs essayés par la recherche « à proximité » quand la base est en ligne.
 *
 * Le chemin base locale n'a aucun rayon (cf. [AnfrRepository.getNearest] : rayons croissants puis
 * repli sur le plus proche quelle que soit la distance). Sans cet élargissement, une position hors
 * de la zone ANFR — émulateur à l'étranger, plein océan — rend une liste vide alors que la base
 * téléchargée, elle, sortirait bien les sites les plus proches.
 *
 * Le premier rayon reste celui de la limite distante : le cas nominal ne coûte qu'une requête.
 */
internal fun liveNearbyRadiusEscalationKm(baseRadiusKm: Double): List<Double> {
    val base = baseRadiusKm.coerceAtLeast(1.0)
    return listOf(base) + LIVE_NEARBY_FALLBACK_RADII_KM.filter { it > base }
}

class AnfrRepository(
    private val api: AnfrApi,
    private val context: Context // ✅ NOUVEAU : On passe le context
) {

    /** Le clustering pré-agrégé ne connaît pas les préférences locales de masquage. */
    fun hasHiddenSites(): Boolean = HiddenSitesStore.hasAny(context)

    private fun hideHiddenSites(antennas: List<LocalisationEntity>): List<LocalisationEntity> =
        HiddenSitesStore.filter(context, antennas)

    // ✅ NOUVEAU : On récupère toujours le DAO depuis l'instance active (qui se recréera si elle a été fermée)
    private data class LongitudeRange(val min: Double, val max: Double)

    private data class MapQueryBounds(
        val minLat: Double,
        val maxLat: Double,
        val longitudeRanges: List<LongitudeRange>
    )

    private data class ClusterBucket(val latDegrees: Double, val lonDegrees: Double)

    private data class LiveCoverageBounds(
        val minLat: Double,
        val maxLat: Double,
        val minLon: Double,
        val maxLon: Double
    )

    private data class LiveBboxTile(
        val south: Double,
        val north: Double,
        val west: Double,
        val east: Double
    )

    private data class LiveBboxFetchResult(
        val sites: List<LocalisationEntity>,
        val mayBeTruncated: Boolean
    )

    private data class LiveNearestFetchResult(
        val sites: List<LocalisationEntity>,
        /** Rayon réellement appliqué par le serveur, qui peut être plus petit que celui demandé. */
        val effectiveRadiusKm: Double?
    )

    private class LiveBboxRequestBudget(remaining: Int) {
        private val remainingRequests = AtomicInteger(remaining)

        fun tryConsume(): Boolean {
            while (true) {
                val current = remainingRequests.get()
                if (current <= 0) return false
                if (remainingRequests.compareAndSet(current, current - 1)) return true
            }
        }
    }

    private val dao: GeoTowerDao
        get() = AppDatabase.getDatabase(context).geoTowerDao()

    // Génération LOCALE des pannes (opt-in) : config + cache/TTL, adossés à la base ANFR locale.
    private val outageLocalConfig by lazy { OutageLocalConfig(context) }

    // Copie sur l'appareil du fichier de pannes SERVEUR (l'autre source).
    private val serverOutageCache by lazy { ServerOutageCache(context) }
    private val outagePrefs by lazy {
        context.getSharedPreferences(OutageLocalConfig.PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val localOutageProvider by lazy {
        LocalOutageProvider(
            cache = OutageLocalCache(context),
            frequencyMillis = { outageLocalConfig.frequencyMillis },
            markGenerated = { at, sites -> outageLocalConfig.recordGeneration(at, sites, AppConfig.outageSourceMode.value) },
            generate = { lastUpdate, progress -> LocalOutageGenerator.create(dao).generate(lastUpdate, progress) },
        )
    }

    private suspend fun <T> queryLocalDatabase(defaultValue: T, block: suspend GeoTowerDao.() -> T): T {
        currentCoroutineContext().ensureActive()
        return try {
            dao.block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: InvalidGeoTowerDatabaseException) {
            AppLogger.w(TAG_DB, "Local database is unavailable", e)
            publishLocalDatabaseStatus(
                GeoTowerDatabaseValidator.getInstalledDatabaseStatus(context).state
            )
            defaultValue
        } catch (e: Exception) {
            AppLogger.w(TAG_DB, "Local database query failed", e)
            refreshLocalDatabaseStatusAfterFailure()
            defaultValue
        }
    }

    /**
     * Le repli sur l'API live tient à deux choses : l'endpoint est autorisé, et aucune base valide
     * n'est installée. Ce second point est la définition partagée de [LiveDatabaseStatus.isInUse] —
     * la page « À propos » s'en sert pour annoncer les données servies par la base en ligne, et ne
     * doit jamais s'en écarter.
     */
    private fun countryForSiteId(siteId: String): fr.geotower.data.db.DatabaseCountry =
        if (siteId.startsWith("CA-", ignoreCase = true)) {
            fr.geotower.data.db.DatabaseCountry.CA
        } else {
            fr.geotower.data.db.DatabaseCountry.FR
        }

    private suspend fun <T> queryLocalDatabaseForCountry(
        country: fr.geotower.data.db.DatabaseCountry,
        defaultValue: T,
        block: suspend GeoTowerDao.() -> T
    ): T {
        currentCoroutineContext().ensureActive()
        return try {
            AppDatabase.getDatabase(context, country).geoTowerDao().block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG_DB, "Local database query failed for ${country.code}", e)
            defaultValue
        }
    }

    private fun shouldUseLiveApiFallback(
        featureId: String,
        country: fr.geotower.data.db.DatabaseCountry = fr.geotower.data.db.DatabaseCountryStore.getActive(context)
    ): Boolean {
        if (!RemoteFeatureFlags.isFeatureEnabled(featureId)) return false
        return LiveDatabaseStatus.isInUse(context, country)
    }

    private fun liveNearbyRadiusKm(): Double {
        return RemoteFeatureFlags
            .limitOrDefault(RemoteFeatureFlags.Limits.LIVE_API_NEARBY_MAX_RADIUS_KM, 50)
            .coerceAtLeast(1)
            .toDouble()
    }

    private fun liveBboxMaxDegrees(): Double {
        return RemoteFeatureFlags
            .limitOrDefault(RemoteFeatureFlags.Limits.LIVE_API_BBOX_MAX_DEGREES, 3)
            .coerceAtLeast(1)
            .toDouble()
    }

    private fun buildLiveBboxTiles(
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double
    ): List<LiveBboxTile> {
        val bounds = mapQueryBounds(latNorth, lonEast, latSouth, lonWest)
        val maxDegrees = liveBboxMaxDegrees()
        val tiles = mutableListOf<LiveBboxTile>()

        val coverageList = activeLiveCoverageBounds()
        bounds.longitudeRanges.forEach { lonRange ->
            coverageList.forEach { coverage ->
                val south = maxOf(bounds.minLat, coverage.minLat)
                val north = minOf(bounds.maxLat, coverage.maxLat)
                val west = maxOf(lonRange.min, coverage.minLon)
                val east = minOf(lonRange.max, coverage.maxLon)
                if (south >= north || west >= east) return@forEach

                var tileSouth = south
                while (tileSouth < north) {
                    val tileNorth = minOf(tileSouth + maxDegrees, north)
                    var tileWest = west
                    while (tileWest < east) {
                        val tileEast = minOf(tileWest + maxDegrees, east)
                        tiles += LiveBboxTile(
                            south = tileSouth,
                            north = tileNorth,
                            west = tileWest,
                            east = tileEast
                        )
                        tileWest = tileEast
                    }
                    tileSouth = tileNorth
                }
            }
        }

        return tiles.take(LIVE_BBOX_TILE_REQUEST_LIMIT)
    }

    private fun canSplitLiveBboxTile(tile: LiveBboxTile): Boolean {
        return (tile.north - tile.south) > LIVE_BBOX_MIN_TILE_DEGREES ||
            (tile.east - tile.west) > LIVE_BBOX_MIN_TILE_DEGREES
    }

    private fun splitLiveBboxTile(tile: LiveBboxTile): List<LiveBboxTile> {
        val midLat = (tile.south + tile.north) / 2.0
        val midLon = (tile.west + tile.east) / 2.0
        return listOf(
            LiveBboxTile(south = tile.south, north = midLat, west = tile.west, east = midLon),
            LiveBboxTile(south = tile.south, north = midLat, west = midLon, east = tile.east),
            LiveBboxTile(south = midLat, north = tile.north, west = tile.west, east = midLon),
            LiveBboxTile(south = midLat, north = tile.north, west = midLon, east = tile.east)
        ).filter { child ->
            child.south < child.north && child.west < child.east
        }
    }

    private suspend fun getLiveSitesInTileRecursively(
        tile: LiveBboxTile,
        limit: Int,
        budget: LiveBboxRequestBudget,
        semaphore: Semaphore,
        depth: Int = 0
    ): List<LocalisationEntity> {
        if (!budget.tryConsume()) return emptyList()

        val result = semaphore.withPermit {
            getLiveSitesInTile(tile, limit)
        }
        if (
            result.mayBeTruncated &&
            depth < LIVE_BBOX_MAX_SUBDIVISION_DEPTH &&
            canSplitLiveBboxTile(tile)
        ) {
            val childSites = coroutineScope {
                splitLiveBboxTile(tile)
                    .map { child ->
                        async {
                            getLiveSitesInTileRecursively(
                                tile = child,
                                limit = limit,
                                budget = budget,
                                semaphore = semaphore,
                                depth = depth + 1
                            )
                        }
                    }
                    .awaitAll()
                    .flatten()
            }
            if (childSites.isNotEmpty()) return childSites
        }

        return result.sites
    }

    private suspend fun getLiveNearest(
        lat: Double,
        lon: Double,
        limit: Int,
        zbOnly: Boolean,
        country: fr.geotower.data.db.DatabaseCountry? = null,
        activeOnly: Boolean = false
    ): List<LocalisationEntity> {
        val radii = liveNearbyRadiusEscalationKm(liveNearbyRadiusKm())
        radii.forEachIndexed { index, radiusKm ->
            // null = requête en échec (réseau, ou rayon refusé par le serveur) : inutile
            // d'élargir, on ne ferait que rejouer l'erreur.
            val result = getLiveNearestWithinRadius(
                lat = lat,
                lon = lon,
                limit = limit,
                zbOnly = zbOnly,
                radiusKm = radiusKm,
                country = country,
                activeOnly = activeOnly
            ) ?: return emptyList()

            if (result.sites.isNotEmpty()) {
                if (index > 0) {
                    AppLogger.d(TAG_DB, "Live sites nearby: rayon élargi à $radiusKm km")
                }
                return result.sites
            }

            if (liveNearbyRadiusWasClampedByServer(radiusKm, result.effectiveRadiusKm)) {
                return emptyList()
            }
        }
        return emptyList()
    }

    private fun liveCountryCode(
        siteId: String? = null,
        country: fr.geotower.data.db.DatabaseCountry? = null
    ): String {
        if (siteId?.startsWith("CA-", ignoreCase = true) == true) return "ca"
        val resolved = country ?: fr.geotower.data.db.DatabaseCountryStore.getActive(context)
        return if (resolved == fr.geotower.data.db.DatabaseCountry.CA) "ca" else "fr"
    }

    private suspend fun getLiveNearestWithinRadius(
        lat: Double,
        lon: Double,
        limit: Int,
        zbOnly: Boolean,
        radiusKm: Double,
        country: fr.geotower.data.db.DatabaseCountry? = null,
        activeOnly: Boolean = false
    ): LiveNearestFetchResult? {
        return try {
            val response = LiveSitesClient.api.getNearbySites(
                country = liveCountryCode(country = country),
                lat = lat,
                lon = lon,
                limit = limit.coerceAtLeast(1),
                radiusKm = radiusKm,
                zbOnly = zbOnly.takeIf { it },
                activeOnly = activeOnly.takeIf { it }
            )
            if (!response.isSuccessful) return null
            val body = response.body()
            LiveNearestFetchResult(
                sites = body?.sites?.mapNotNull { it.toLocalisationEntity() }.orEmpty(),
                effectiveRadiusKm = body?.radiusKm
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG_DB, "Live sites nearby request failed", e)
            null
        }
    }

    private suspend fun getLiveSitesInBox(
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double
    ): List<LocalisationEntity> {
        val safeLimit = RemoteFeatureFlags
            .limitOrDefault(RemoteFeatureFlags.Limits.LIVE_API_BBOX_MAX_LIMIT, 1000)
            .coerceAtLeast(1)
        val tiles = buildLiveBboxTiles(latNorth, lonEast, latSouth, lonWest)
        if (tiles.isEmpty()) return emptyList()

        val budget = LiveBboxRequestBudget(LIVE_BBOX_TILE_REQUEST_LIMIT)
        val semaphore = Semaphore(LIVE_BBOX_MAX_PARALLEL_REQUESTS)
        val sites = coroutineScope {
            tiles
                .map { tile ->
                    async {
                        getLiveSitesInTileRecursively(
                            tile = tile,
                            limit = safeLimit,
                            budget = budget,
                            semaphore = semaphore
                        )
                    }
                }
                .awaitAll()
                .flatten()
        }
        return sites.distinctBy { it.idAnfr }
    }

    private suspend fun getLiveSitesInTile(tile: LiveBboxTile, limit: Int): LiveBboxFetchResult {
        return try {
            val response = LiveSitesClient.api.getSitesInBox(
                country = liveCountryCode(),
                north = tile.north,
                south = tile.south,
                east = tile.east,
                west = tile.west,
                limit = limit
            )
            if (!response.isSuccessful) return LiveBboxFetchResult(emptyList(), mayBeTruncated = false)
            val sites = response.body()
                ?.sites
                ?.mapNotNull { it.toLocalisationEntity() }
                .orEmpty()
            LiveBboxFetchResult(
                sites = sites,
                mayBeTruncated = sites.size >= limit
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG_DB, "Live sites bbox request failed", e)
            LiveBboxFetchResult(emptyList(), mayBeTruncated = false)
        }
    }

    private suspend fun getLiveSite(siteId: String): LiveSiteResponseDto? {
        if (siteId.isBlank()) return null
        return try {
            val response = LiveSitesClient.api.getSite(liveCountryCode(siteId), siteId)
            if (!response.isSuccessful) return null
            val body = response.body()
            if (body?.caIsedDetails != null) {
                CaIsedSiteDetailsRepository.cacheLiveDetails(siteId, body.caIsedDetails)
            }
            body
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG_DB, "Live site detail request failed", e)
            null
        }
    }

    private suspend fun getLiveSites(siteIds: List<String>): List<LiveSiteResponseDto> {
        return siteIds
            .filter { it.isNotBlank() }
            .distinct()
            .take(LIVE_DETAIL_LOOKUP_LIMIT)
            .mapNotNull { id -> getLiveSite(id) }
    }

    private suspend fun getLiveCurrentRadioStatsByOperator(
        operatorNames: List<String>,
        countryCode: String = liveCountryCode()
    ): List<RadioStatRow> {
        return try {
            val response = LiveSitesClient.api.getCurrentRadioStats(countryCode, operatorNames)
            if (!response.isSuccessful) return emptyList()
            response.body()
                ?.rows
                ?.mapNotNull { it.toRadioStatRow() }
                .orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG_DB, "Live current stats request failed", e)
            emptyList()
        }
    }

    private suspend fun getLiveWeeklyRadioStatsByOperator(operatorNames: List<String>): List<WeeklyRadioStatRow> {
        return try {
            val response = LiveSitesClient.api.getWeeklyRadioStats(operatorNames)
            if (!response.isSuccessful) return emptyList()
            response.body()
                ?.rows
                ?.mapNotNull { it.toWeeklyRadioStatRow() }
                .orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG_DB, "Live weekly stats request failed", e)
            emptyList()
        }
    }

    private fun refreshLocalDatabaseStatusAfterFailure() {
        try {
            val status = GeoTowerDatabaseValidator.getInstalledDatabaseStatus(context)
            if (status.state != GeoTowerDatabaseValidator.LocalDatabaseState.VALID) {
                publishLocalDatabaseStatus(status.state)
            }
        } catch (statusError: Exception) {
            AppLogger.w(TAG_DB, "Local database status refresh failed", statusError)
        }
    }

    private fun publishLocalDatabaseStatus(state: GeoTowerDatabaseValidator.LocalDatabaseState) {
        Handler(Looper.getMainLooper()).post {
            AppConfig.localDatabaseState.value = state
        }
    }

    private fun sanitizeLatitude(value: Double, fallback: Double): Double {
        return if (value.isNaN() || value.isInfinite()) fallback else value.coerceIn(-90.0, 90.0)
    }

    private fun sanitizeLongitude(value: Double, fallback: Double): Double {
        return if (value.isNaN() || value.isInfinite()) fallback else value
    }

    private fun normalizeLongitude(value: Double): Double {
        val normalized = ((value + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        return if (normalized == -180.0 && value > 0.0) 180.0 else normalized
    }

    private fun mapQueryBounds(latNorth: Double, lonEast: Double, latSouth: Double, lonWest: Double): MapQueryBounds {
        val south = sanitizeLatitude(latSouth, -90.0)
        val north = sanitizeLatitude(latNorth, 90.0)
        val minLat = minOf(south, north)
        val maxLat = maxOf(south, north)

        val rawWest = sanitizeLongitude(lonWest, -180.0)
        val rawEast = sanitizeLongitude(lonEast, 180.0)
        val rawSpan = rawEast - rawWest

        val longitudeRanges = if (rawSpan >= 360.0 || rawSpan <= -360.0 || (rawWest <= -180.0 && rawEast >= 180.0)) {
            listOf(LongitudeRange(-180.0, 180.0))
        } else {
            val west = normalizeLongitude(rawWest)
            val east = normalizeLongitude(rawEast)
            if (rawSpan < 0.0 || west > east) {
                listOf(LongitudeRange(west, 180.0), LongitudeRange(-180.0, east))
            } else {
                listOf(LongitudeRange(west, east))
            }
        }

        return MapQueryBounds(minLat = minLat, maxLat = maxLat, longitudeRanges = longitudeRanges)
    }

    private fun databaseAnfrIdCandidates(value: String): List<String> {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return emptyList()
        if (!trimmed.all { it.isDigit() }) return listOf(trimmed)

        val compact = trimmed.trimStart('0').ifEmpty { "0" }
        return listOf(trimmed, compact, trimmed.padStart(10, '0')).distinct()
    }

    private suspend fun GeoTowerDao.getClustersForZoom(
        zoom: Double,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        hideUndergroundSites: Boolean,
        showOnlyZbSites: Boolean
    ): List<DbCluster> {
        if (!hideUndergroundSites && !showOnlyZbSites) {
            return when {
                zoom < 6.5 -> getFastL1Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon)
                zoom < 8.0 -> getFastL2Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon)
                zoom < 9.5 -> getFastL3Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon)
                zoom < 10.5 -> getFastL4Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon)
                zoom < 11.5 -> getFastL5Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon)
                zoom < 12.5 -> getFastL6Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon)
                else -> getFastL7Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon)
            }
        }
        return when {
            zoom < 6.5 -> getL1Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon, hideUndergroundSites = hideUndergroundSites, showOnlyZbSites = showOnlyZbSites)
            zoom < 8.0 -> getL2Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon, hideUndergroundSites = hideUndergroundSites, showOnlyZbSites = showOnlyZbSites)
            zoom < 9.5 -> getL3Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon, hideUndergroundSites = hideUndergroundSites, showOnlyZbSites = showOnlyZbSites)
            zoom < 10.5 -> getL4Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon, hideUndergroundSites = hideUndergroundSites, showOnlyZbSites = showOnlyZbSites)
            zoom < 11.5 -> getL5Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon, hideUndergroundSites = hideUndergroundSites, showOnlyZbSites = showOnlyZbSites)
            zoom < 12.5 -> getL6Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon, hideUndergroundSites = hideUndergroundSites, showOnlyZbSites = showOnlyZbSites)
            else -> getL7Clusters(minLat = minLat, maxLat = maxLat, minLon = minLon, maxLon = maxLon, hideUndergroundSites = hideUndergroundSites, showOnlyZbSites = showOnlyZbSites)
        }
    }

    private fun clusterBucketForZoom(zoom: Double): ClusterBucket {
        return when {
            zoom < 6.5 -> ClusterBucket(latDegrees = 2.5, lonDegrees = 3.0)
            zoom < 8.0 -> ClusterBucket(latDegrees = 1.0, lonDegrees = 1.2)
            zoom < 9.5 -> ClusterBucket(latDegrees = 0.4, lonDegrees = 0.5)
            zoom < 10.5 -> ClusterBucket(latDegrees = 0.15, lonDegrees = 0.2)
            zoom < 11.5 -> ClusterBucket(latDegrees = 0.1, lonDegrees = 0.1)
            zoom < 12.5 -> ClusterBucket(latDegrees = 0.05, lonDegrees = 0.06)
            else -> ClusterBucket(latDegrees = 0.02, lonDegrees = 0.025)
        }
    }

    private class ClusterAccumulator {
        var sumLat = 0.0
        var sumLon = 0.0
        var totalSites = 0
        val distinctIds = LinkedHashSet<String>()
        val operators = LinkedHashSet<String>()
    }

    private fun buildLiveClusters(sites: List<LocalisationEntity>, zoom: Double): List<DbCluster> {
        if (sites.isEmpty()) return emptyList()

        val bucket = clusterBucketForZoom(zoom)
        val buckets = LinkedHashMap<Long, ClusterAccumulator>(sites.size.coerceAtMost(256))
        for (site in sites) {
            val latCell = Math.round(site.latitude / bucket.latDegrees).toInt()
            val lonCell = Math.round(site.longitude / bucket.lonDegrees).toInt()
            val key = ((latCell.toLong() and 0xFFFF_FFFFL) shl 32) or (lonCell.toLong() and 0xFFFF_FFFFL)
            val acc = buckets.getOrPut(key) { ClusterAccumulator() }
            acc.sumLat += site.latitude
            acc.sumLon += site.longitude
            acc.totalSites++
            val idAnfr = site.idAnfr
            if (idAnfr.isNotBlank()) {
                acc.distinctIds.add(idAnfr)
            }
            val operator = site.operateur?.trim()
            if (!operator.isNullOrEmpty()) {
                acc.operators.add(operator)
            }
        }

        val clusters = ArrayList<DbCluster>(buckets.size)
        for (acc in buckets.values) {
            val distinctCount = acc.distinctIds.size
            val count = if (distinctCount > 0) distinctCount else acc.totalSites
            val operators = if (acc.operators.isEmpty()) null else acc.operators.joinToString(", ")
            clusters.add(
                DbCluster(
                    centerLat = acc.sumLat / acc.totalSites,
                    centerLon = acc.sumLon / acc.totalSites,
                    count = count,
                    operators = operators,
                    singleIdAnfr = if (count == 1 && distinctCount == 1) acc.distinctIds.first() else null
                )
            )
        }

        return MacroClusterGrouper.mergeTargetedTerritories(clusters, zoom)
    }

    fun clusterDetailedAntennas(sites: List<LocalisationEntity>, zoom: Double): List<DbCluster> {
        return buildLiveClusters(sites, zoom)
    }

    // =================================================================
    // 1. POUR LA CARTE (Affichage ultra-rapide des points)
    // =================================================================

    /** Date de mise en service la plus ancienne (repli implantation), pour borner le slider temporel de la carte. */
    suspend fun getOldestServiceDate(): String? {
        return queryLocalDatabase<String?>(null) { getOldestServiceDate() }
    }

    /** Dates de mise en service par bande radio (bit [RadioFilterMasks] -> `yyyymmdd`) pour le slider temporel filtré. */
    suspend fun getBandServiceDatesByIds(idAnfrs: List<String>): Map<String, Map<Int, Int>> {
        val distinctIds = idAnfrs.filter { it.isNotBlank() && !it.startsWith("CLUSTER_") }.distinct()
        if (distinctIds.isEmpty()) return emptyMap()
        return distinctIds.groupBy { countryForSiteId(it) }.flatMap { (siteCountry, countryIds) ->
            countryIds.chunked(SQLITE_IN_CLAUSE_BATCH_SIZE).flatMap { chunk ->
                queryLocalDatabaseForCountry(siteCountry, emptyList()) {
                    getDetailsFrequencesByIds(chunk)
                }
            }
        }.associate { row ->
            row.idAnfr to fr.geotower.data.models.FrequencyDetailsCodec.decodeBandServiceDates(row.detailsFrequencesBlob)
        }
    }

    /** Variante compacte sans `HashMap` par site (utilisée par la carte en dézoomé). */
    suspend fun getBandServiceDatesPackedByIds(idAnfrs: List<String>): Map<String, LongArray> {
        val distinctIds = idAnfrs.filter { it.isNotBlank() && !it.startsWith("CLUSTER_") }.distinct()
        if (distinctIds.isEmpty()) return emptyMap()
        return distinctIds.groupBy { countryForSiteId(it) }.flatMap { (siteCountry, countryIds) ->
            countryIds.chunked(SQLITE_IN_CLAUSE_BATCH_SIZE).flatMap { chunk ->
                queryLocalDatabaseForCountry(siteCountry, emptyList()) {
                    getDetailsFrequencesByIds(chunk)
                }
            }
        }.associate { row ->
            row.idAnfr to fr.geotower.data.models.FrequencyDetailsCodec.decodeBandServiceDatesPacked(row.detailsFrequencesBlob)
        }
    }

    suspend fun getAntennasInBox(
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double,
        detailBackedBandMask: Int = 0,
        selectedOperatorKeys: Set<String>? = null
    ): List<LocalisationEntity> {
        val selectedKeys = selectedOperatorKeys?.let(::normalizedSelectedOperatorKeys)
        if (selectedKeys != null && selectedKeys.isEmpty()) {
            return emptyList()
        }
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_BBOX)) {
            val liveSites = hideHiddenSites(getLiveSitesInBox(latNorth, lonEast, latSouth, lonWest))
            return if (selectedKeys != null) {
                liveSites.filter { site -> matchesSelectedOperatorKeys(site.operateur, selectedKeys) }
            } else {
                liveSites
            }
        }

        val hideUnderground = AppConfig.hideUndergroundSites.value
        val bounds = mapQueryBounds(latNorth, lonEast, latSouth, lonWest)
        val localisations = queryLocalDatabase(emptyList()) {
            val operatorIds = if (selectedKeys != null) {
                resolveMatchingOperatorIds(selectedKeys).also { ids ->
                    if (ids.isEmpty()) return@queryLocalDatabase emptyList()
                }
            } else {
                null
            }
            bounds.longitudeRanges
                .flatMap { range ->
                    if (operatorIds != null) {
                        if (hideUnderground) {
                            getLocalisationsInBoxForOperators(
                                minLat = bounds.minLat,
                                maxLat = bounds.maxLat,
                                minLon = range.min,
                                maxLon = range.max,
                                operatorIds = operatorIds
                            )
                        } else {
                            getLocalisationsInBoxFastForOperators(
                                minLat = bounds.minLat,
                                maxLat = bounds.maxLat,
                                minLon = range.min,
                                maxLon = range.max,
                                operatorIds = operatorIds
                            )
                        }
                    } else {
                        if (hideUnderground) {
                            getLocalisationsInBox(
                                minLat = bounds.minLat,
                                maxLat = bounds.maxLat,
                                minLon = range.min,
                                maxLon = range.max
                            )
                        } else {
                            getLocalisationsInBoxFast(
                                minLat = bounds.minLat,
                                maxLat = bounds.maxLat,
                                minLon = range.min,
                                maxLon = range.max
                            )
                        }
                    }
                }
                .distinctBy { it.idAnfr }
        }
        return hideHiddenSites(enrichRadioBandMasksFromDetails(localisations, detailBackedBandMask))
    }

    /**
     * Variante échantillonnée côté SQLite (via stride sur rowid + LIMIT) pour éviter de charger
     * toute la base en RAM lors d'un grand dézoom (ex. France entière avec azimuts visibles).
     */
    suspend fun getSampledAntennasInBox(
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double,
        stride: Int,
        limit: Int
    ): List<LocalisationEntity> {
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_BBOX)) {
            return hideHiddenSites(getLiveSitesInBox(latNorth, lonEast, latSouth, lonWest)).take(limit)
        }
        val bounds = mapQueryBounds(latNorth, lonEast, latSouth, lonWest)
        val localisations = queryLocalDatabase(emptyList()) {
            bounds.longitudeRanges
                .flatMap { range ->
                    getLocalisationsInBoxSampled(
                        minLat = bounds.minLat,
                        maxLat = bounds.maxLat,
                        minLon = range.min,
                        maxLon = range.max,
                        stride = stride.coerceAtLeast(1),
                        limit = limit.coerceAtLeast(1)
                    )
                }
                .distinctBy { it.idAnfr }
        }
        return hideHiddenSites(localisations)
    }

    /**
     * Emprise d'un département ou d'une région, pour la recherche de la carte.
     *
     * Renvoie null quand la zone ne contient aucune station, ce qui couvre aussi le cas « pas de
     * base locale installée » (repli API live) : l'appelant retombe alors sur le géocodeur.
     */
    suspend fun getAdminAreaExtent(departmentCodes: List<String>): AdminAreaExtent? {
        if (departmentCodes.isEmpty()) return null

        val rows = queryLocalDatabase(emptyList<InseeRangeBoundsRow>()) {
            departmentCodes.mapNotNull { code ->
                val (start, end) = FrenchAdminAreas.inseeRange(code)
                getInseeRangeBounds(start, end)
            }
        }.filter { it.count > 0 }

        if (rows.isEmpty()) return null

        return AdminAreaExtent(
            latNorth = rows.mapNotNull { it.maxLat }.maxOrNull() ?: return null,
            lonEast = rows.mapNotNull { it.maxLon }.maxOrNull() ?: return null,
            latSouth = rows.mapNotNull { it.minLat }.minOrNull() ?: return null,
            lonWest = rows.mapNotNull { it.minLon }.minOrNull() ?: return null
        )
    }

    /**
     * Communes proposées pendant la frappe dans la barre de recherche de la carte.
     *
     * Tout est local : `ref_commune` est embarquée dans la base, la liste sort donc sans réseau et
     * sans dépendre d'un géocodeur. Liste vide quand il n'y a pas de base installée (repli API
     * live) — l'appelant garde alors les autres suggestions.
     *
     * Les candidats sont ratissés large puis reclassés par nombre de stations : les noms de communes
     * n'ont ni population ni rang dans la base, et sans ce tri « renn » proposerait Renno avant
     * Rennes, le classement SQL ne pouvant que départager sur la longueur du nom.
     */
    suspend fun searchCommunesByName(query: String, limit: Int): List<CommuneNameRow> {
        if (limit <= 0) return emptyList()
        val containsPattern = CommuneNameMatching.containsPattern(query) ?: return emptyList()
        val startsWithPattern = CommuneNameMatching.startsWithPattern(query) ?: return emptyList()

        val candidates = queryLocalDatabase(emptyList<CommuneNameRow>()) {
            searchCommunes(containsPattern, startsWithPattern, COMMUNE_SUGGESTION_CANDIDATES)
        }
        if (candidates.size <= 1) return candidates

        val siteCounts = queryLocalDatabase(emptyList<CommuneSiteCountRow>()) {
            countSitesByCommune(candidates.map { it.codeInsee })
        }.associate { it.codeInsee to it.count }

        return candidates
            .sortedWith(
                compareByDescending<CommuneNameRow> { it.startsWith }
                    .thenByDescending { siteCounts[it.codeInsee] ?: 0 }
                    .thenBy { it.nom.length }
                    .thenBy { it.nom }
            )
            .take(limit)
    }

    /**
     * Emprise d'une commune, déduite de ses stations. Sert de repli au contour Nominatim : hors
     * réseau, une suggestion de commune cadre quand même la carte au bon endroit.
     */
    suspend fun getCommuneExtent(codeInsee: String): AdminAreaExtent? {
        val bounds = queryLocalDatabase<InseeRangeBoundsRow?>(null) {
            getCommuneBounds(codeInsee)
        } ?: return null
        if (bounds.count == 0) return null

        return AdminAreaExtent(
            latNorth = bounds.maxLat ?: return null,
            lonEast = bounds.maxLon ?: return null,
            latSouth = bounds.minLat ?: return null,
            lonWest = bounds.minLon ?: return null
        )
    }

    /**
     * Stations d'un département ou d'une région. Le filtre porte sur le code INSEE, donc la carte
     * n'affiche que la zone demandée — sans avoir besoin d'un contour, contrairement à la recherche
     * de commune qui découpe une bbox au polygone.
     */
    suspend fun getAntennasInAdminArea(
        departmentCodes: List<String>,
        detailBackedBandMask: Int = 0,
        fallbackExtent: AdminAreaExtent? = null
    ): List<LocalisationEntity> {
        if (departmentCodes.isEmpty()) return emptyList()

        // En mode API live, la base locale n'est volontairement pas consultée. Une recherche de
        // département/région arrivée par Nominatim fournit alors une bbox de secours ; elle permet
        // d'alimenter la fiche même sans référentiel ANFR embarqué.
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_BBOX)) {
            return fallbackExtent?.let {
                hideHiddenSites(getLiveSitesInBox(it.latNorth, it.lonEast, it.latSouth, it.lonWest))
            }.orEmpty()
        }

        val localisations = queryLocalDatabase(emptyList<LocalisationEntity>()) {
            departmentCodes
                .flatMap { code ->
                    val (start, end) = FrenchAdminAreas.inseeRange(code)
                    getLocalisationsInInseeRange(start, end)
                }
                .distinctBy { it.idAnfr }
        }
        return hideHiddenSites(enrichRadioBandMasksFromDetails(localisations, detailBackedBandMask))
    }

    /**
     * Variante de [getAntennasInBox] restreinte aux sites « totalement en projet » (aucune
     * émission en service). Le filtre est poussé en SQL : le filtre carte désactive le
     * clustering, on ne veut donc pas charger toute la zone pour n'en garder que quelques
     * pourcents côté client.
     */
    suspend fun getProjectAntennasInBox(
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double,
        detailBackedBandMask: Int = DETAIL_BACKED_5G_BANDS
    ): List<LocalisationEntity> {
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_BBOX)) {
            return hideHiddenSites(getLiveSitesInBox(latNorth, lonEast, latSouth, lonWest))
                .filterNot { it.isDeclaredActive() }
        }

        val bounds = mapQueryBounds(latNorth, lonEast, latSouth, lonWest)
        val localisations = queryLocalDatabase(emptyList()) {
            bounds.longitudeRanges
                .flatMap { range ->
                    getProjectLocalisationsInBox(
                        minLat = bounds.minLat,
                        maxLat = bounds.maxLat,
                        minLon = range.min,
                        maxLon = range.max
                    )
                }
                .distinctBy { it.idAnfr }
        }
        return hideHiddenSites(enrichRadioBandMasksFromDetails(localisations, detailBackedBandMask))
    }

    suspend fun getAntennasInBoxForFrequencyFilter(
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double,
        frequencyFilter: FrequencyFilterSelection,
        detailBackedBandMask: Int = frequencyFilter.detailBackedBandMaskForEnrichment(),
        selectedOperatorKeys: Set<String>? = null
    ): List<LocalisationEntity> {
        if (frequencyFilter.isFullyEnabled) {
            return getAntennasInBox(
                latNorth = latNorth,
                lonEast = lonEast,
                latSouth = latSouth,
                lonWest = lonWest,
                detailBackedBandMask = detailBackedBandMask,
                selectedOperatorKeys = selectedOperatorKeys
            )
        }

        val selectedKeys = selectedOperatorKeys?.let(::normalizedSelectedOperatorKeys)
        if (selectedKeys != null && selectedKeys.isEmpty()) {
            return emptyList()
        }

        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_BBOX)) {
            val liveSites = getLiveSitesInBox(latNorth, lonEast, latSouth, lonWest)
            val filteredLive = if (selectedKeys != null) {
                liveSites.filter { site -> matchesSelectedOperatorKeys(site.operateur, selectedKeys) }
            } else {
                liveSites
            }
            return if (detailBackedBandMask != 0 && filteredLive.size <= LIVE_DETAIL_LOOKUP_LIMIT) {
                hideHiddenSites(enrichRadioBandMasksFromDetails(filteredLive, detailBackedBandMask))
            } else {
                hideHiddenSites(filteredLive)
            }
        }

        val selectedBandMask = frequencyFilter.selectedMobileBandMask()
        val includeFh = frequencyFilter.includesFh()
        if (selectedBandMask == 0 && detailBackedBandMask == 0 && !includeFh) {
            return emptyList()
        }

        val hideUnderground = AppConfig.hideUndergroundSites.value
        val bounds = mapQueryBounds(latNorth, lonEast, latSouth, lonWest)
        val localisations = queryLocalDatabase(emptyList()) {
            val operatorIds = if (selectedKeys != null) {
                resolveMatchingOperatorIds(selectedKeys).also { ids ->
                    if (ids.isEmpty()) return@queryLocalDatabase emptyList()
                }
            } else {
                null
            }
            bounds.longitudeRanges
                .flatMap { range ->
                    if (operatorIds != null) {
                        if (hideUnderground) {
                            getLocalisationsInBoxForRadioFilterForOperators(
                                minLat = bounds.minLat,
                                maxLat = bounds.maxLat,
                                minLon = range.min,
                                maxLon = range.max,
                                selectedBandMask = selectedBandMask,
                                detailBackedBandMask = detailBackedBandMask,
                                includeFh = includeFh,
                                operatorIds = operatorIds
                            )
                        } else {
                            getLocalisationsInBoxForRadioFilterFastForOperators(
                                minLat = bounds.minLat,
                                maxLat = bounds.maxLat,
                                minLon = range.min,
                                maxLon = range.max,
                                selectedBandMask = selectedBandMask,
                                detailBackedBandMask = detailBackedBandMask,
                                includeFh = includeFh,
                                operatorIds = operatorIds
                            )
                        }
                    } else {
                        if (hideUnderground) {
                            getLocalisationsInBoxForRadioFilter(
                                minLat = bounds.minLat,
                                maxLat = bounds.maxLat,
                                minLon = range.min,
                                maxLon = range.max,
                                selectedBandMask = selectedBandMask,
                                detailBackedBandMask = detailBackedBandMask,
                                includeFh = includeFh
                            )
                        } else {
                            getLocalisationsInBoxForRadioFilterFast(
                                minLat = bounds.minLat,
                                maxLat = bounds.maxLat,
                                minLon = range.min,
                                maxLon = range.max,
                                selectedBandMask = selectedBandMask,
                                detailBackedBandMask = detailBackedBandMask,
                                includeFh = includeFh
                            )
                        }
                    }
                }
                .distinctBy { it.idAnfr }
        }
        return hideHiddenSites(enrichRadioBandMasksFromDetails(localisations, detailBackedBandMask))
    }

    suspend fun getAntennasByIdsInBox(
        idAnfrs: List<String>,
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double,
        detailBackedBandMask: Int = DETAIL_BACKED_5G_BANDS
    ): List<LocalisationEntity> {
        val distinctIds = idAnfrs
            .flatMap(::databaseAnfrIdCandidates)
            .distinct()
        if (distinctIds.isEmpty()) return emptyList()

        val bounds = mapQueryBounds(latNorth, lonEast, latSouth, lonWest)
        val localisations = distinctIds.chunked(SQLITE_IN_CLAUSE_BATCH_SIZE)
            .flatMap { chunk ->
                queryLocalDatabase(emptyList<LocalisationEntity>()) {
                    bounds.longitudeRanges
                        .flatMap { range ->
                            getLocalisationsByIdsInBox(
                                idAnfrs = chunk,
                                minLat = bounds.minLat,
                                maxLat = bounds.maxLat,
                                minLon = range.min,
                                maxLon = range.max
                            )
                        }
                }
            }
            .distinctBy { it.idAnfr }

        return hideHiddenSites(enrichRadioBandMasksFromDetails(localisations, detailBackedBandMask))
    }

    suspend fun getNearest100(lat: Double, lon: Double): List<LocalisationEntity> {
        return getNearest(lat, lon, 100)
    }

    private suspend inline fun queryNearestWithProgressiveRadii(
        candidateLimit: Int,
        radii: List<Double> = DEFAULT_NEAREST_RADII,
        crossinline queryWithinRadius: suspend (Double) -> List<LocalisationEntity>,
        crossinline fallbackFullScan: suspend () -> List<LocalisationEntity>
    ): List<LocalisationEntity> {
        var bestResult = emptyList<LocalisationEntity>()
        for (radius in radii) {
            val nearest = queryWithinRadius(radius)
            if (nearest.size > bestResult.size) bestResult = nearest
            if (nearest.size >= candidateLimit) return nearest
        }
        return fallbackFullScan().ifEmpty { bestResult }
    }

    suspend fun getNearestZb(
        lat: Double,
        lon: Double,
        limit: Int,
        detailBackedBandMask: Int = 0,
        countryOverride: fr.geotower.data.db.DatabaseCountry? = null
    ): List<LocalisationEntity> {
        val safeLimit = limit.coerceAtLeast(1)
        val candidateLimit = (safeLimit.toLong() * 8L).coerceAtMost(5000L).toInt()
        val targetCountry = countryOverride ?: fr.geotower.data.db.DatabaseCountry.forCoordinates(lat, lon)
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_NEARBY, targetCountry)) {
            return hideHiddenSites(getLiveNearest(lat, lon, candidateLimit, zbOnly = true, country = targetCountry))
                .take(safeLimit)
        }

        val localisations = queryLocalDatabaseForCountry(targetCountry, emptyList()) {
            queryNearestWithProgressiveRadii(
                candidateLimit = candidateLimit,
                radii = SPARSE_NEAREST_RADII,
                queryWithinRadius = { radius ->
                    getNearestZbWithinRadius(
                        lat = lat,
                        lon = lon,
                        minLat = lat - radius,
                        maxLat = lat + radius,
                        minLon = lon - radius,
                        maxLon = lon + radius,
                        maxDistanceSquared = radius * radius,
                        limit = candidateLimit
                    )
                },
                fallbackFullScan = { getNearestZb(lat, lon, candidateLimit) }
            )
        }
        return hideHiddenSites(enrichRadioBandMasksFromDetails(localisations, detailBackedBandMask))
            .take(safeLimit)
    }

    suspend fun getNearestByOperatorKeys(
        lat: Double,
        lon: Double,
        operatorKeys: Set<String>,
        limit: Int,
        detailBackedBandMask: Int = 0,
        countryOverride: fr.geotower.data.db.DatabaseCountry? = null
    ): List<LocalisationEntity> {
        val selectedKeys = normalizedSelectedOperatorKeys(operatorKeys)
        if (selectedKeys.isEmpty()) return emptyList()

        val safeLimit = limit.coerceAtLeast(1)
        val candidateLimit = (safeLimit.toLong() * 8L).coerceAtMost(5000L).toInt()
        val targetCountry = countryOverride ?: fr.geotower.data.db.DatabaseCountry.forCoordinates(lat, lon)
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_NEARBY, targetCountry)) {
            return hideHiddenSites(getLiveNearest(lat, lon, candidateLimit, zbOnly = false, country = targetCountry))
                .filter { matchesSelectedOperatorKeys(it.operateur, selectedKeys) }
                .take(safeLimit)
        }

        val localisations = queryLocalDatabaseForCountry(targetCountry, emptyList()) {
            val operatorIds = resolveMatchingOperatorIds(selectedKeys)
            if (operatorIds.isEmpty()) return@queryLocalDatabaseForCountry emptyList()
            queryNearestWithProgressiveRadii(
                candidateLimit = candidateLimit,
                queryWithinRadius = { radius ->
                    getNearestForOperatorsWithinRadius(
                        lat = lat,
                        lon = lon,
                        minLat = lat - radius,
                        maxLat = lat + radius,
                        minLon = lon - radius,
                        maxLon = lon + radius,
                        maxDistanceSquared = radius * radius,
                        operatorIds = operatorIds,
                        limit = candidateLimit
                    )
                },
                fallbackFullScan = {
                    getNearestForOperators(
                        lat = lat,
                        lon = lon,
                        operatorIds = operatorIds,
                        limit = candidateLimit
                    )
                }
            )
        }
        return hideHiddenSites(enrichRadioBandMasksFromDetails(localisations, detailBackedBandMask))
            .take(safeLimit)
    }

    suspend fun getNearest(
        lat: Double,
        lon: Double,
        limit: Int,
        detailBackedBandMask: Int = 0,
        countryOverride: fr.geotower.data.db.DatabaseCountry? = null
    ): List<LocalisationEntity> {
        val safeLimit = limit.coerceAtLeast(1)
        val candidateLimit = (safeLimit.toLong() * 8L).coerceAtMost(5000L).toInt()
        val targetCountry = countryOverride ?: fr.geotower.data.db.DatabaseCountry.forCoordinates(lat, lon)
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_NEARBY, targetCountry)) {
            return hideHiddenSites(getLiveNearest(lat, lon, candidateLimit, zbOnly = false, country = targetCountry))
                .take(safeLimit)
        }

        val localisations = queryLocalDatabaseForCountry(targetCountry, emptyList()) {
            queryNearestWithProgressiveRadii(
                candidateLimit = candidateLimit,
                queryWithinRadius = { radius ->
                    getNearestWithinRadius(
                        lat = lat,
                        lon = lon,
                        minLat = lat - radius,
                        maxLat = lat + radius,
                        minLon = lon - radius,
                        maxLon = lon + radius,
                        maxDistanceSquared = radius * radius,
                        limit = candidateLimit
                    )
                },
                fallbackFullScan = { this.getNearest(lat, lon, candidateLimit) }
            )
        }
        return hideHiddenSites(enrichRadioBandMasksFromDetails(localisations, detailBackedBandMask))
            .take(safeLimit)
    }

    // =================================================================
    // 1.5 POUR LA CARTE (Mode Macro : Clustering progressif à 5 niveaux)
    // =================================================================
    fun shouldUseLiveNearbyFallback(
        country: fr.geotower.data.db.DatabaseCountry
    ): Boolean = shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_NEARBY, country)

    suspend fun getLiveNearestActiveAntennas(
        lat: Double,
        lon: Double,
        operator: String,
        country: fr.geotower.data.db.DatabaseCountry = fr.geotower.data.db.DatabaseCountry.forCoordinates(lat, lon),
        limit: Int = 100
    ): List<LocalisationEntity> {
        if (!shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_NEARBY, country)) {
            return emptyList()
        }
        val safeLimit = limit.coerceAtLeast(1)
        val isNearestMode = operator == "AUCUN"
        val selectedKeys = if (isNearestMode) emptySet() else normalizedSelectedOperatorKeys(setOf(operator))
        val candidateLimit = if (isNearestMode) {
            safeLimit
        } else {
            (safeLimit.toLong() * 5L).coerceAtMost(500L).toInt()
        }
        val candidates = hideHiddenSites(
            getLiveNearest(
                lat = lat,
                lon = lon,
                limit = candidateLimit,
                zbOnly = false,
                country = country,
                activeOnly = true
            )
        )
        return if (isNearestMode) {
            candidates.take(safeLimit)
        } else {
            candidates
                .filter { matchesSelectedOperatorKeys(it.operateur, selectedKeys) }
                .take(safeLimit)
        }
    }

    suspend fun getNearestActiveByOperator(
        operatorName: String,
        lat: Double,
        lon: Double,
        limit: Int
    ): List<LocalisationEntity> {
        val safeLimit = limit.coerceAtLeast(1)
        val localisations = queryLocalDatabase(emptyList()) {
            getNearestActiveLocalisationsByOperator(
                operatorName = operatorName,
                lat = lat,
                lon = lon,
                limit = safeLimit
            )
        }
        return hideHiddenSites(localisations).take(safeLimit)
    }

    private val macroClusterCache = android.util.LruCache<String, List<DbCluster>>(64)

    fun clearMacroClusterCache() {
        macroClusterCache.evictAll()
    }

    suspend fun getClusteredAntennas(zoom: Double, latNorth: Double, lonEast: Double, latSouth: Double, lonWest: Double): List<DbCluster> {
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_BBOX)) {
            val liveSites = getLiveSitesInBox(latNorth, lonEast, latSouth, lonWest)
                .filter { site ->
                    (!AppConfig.showOnlyZbSites.value || site.isZb == 1) &&
                        (!AppConfig.hideUndergroundSites.value || site.hasUndergroundSupport != 1)
                }
            return buildLiveClusters(liveSites, zoom)
        }

        val bounds = mapQueryBounds(latNorth, lonEast, latSouth, lonWest)
        val hideUnderground = AppConfig.hideUndergroundSites.value
        val onlyZb = AppConfig.showOnlyZbSites.value
        val cacheKey = "${(zoom * 2).roundToInt() / 2.0}_" +
            "${(bounds.minLat * 100).roundToInt()}_${(bounds.maxLat * 100).roundToInt()}_" +
            "${bounds.longitudeRanges.joinToString(";") { "${(it.min * 100).roundToInt()}-${(it.max * 100).roundToInt()}" }}_" +
            "${hideUnderground}_${onlyZb}"
        macroClusterCache.get(cacheKey)?.let { return it }
        val result = queryLocalDatabase(emptyList()) {
            val clusters = bounds.longitudeRanges.flatMap { range ->
                currentCoroutineContext().ensureActive()
                getClustersForZoom(
                    zoom = zoom,
                    minLat = bounds.minLat,
                    maxLat = bounds.maxLat,
                    minLon = range.min,
                    maxLon = range.max,
                    hideUndergroundSites = hideUnderground,
                    showOnlyZbSites = onlyZb
                )
            }
            currentCoroutineContext().ensureActive()
            MacroClusterGrouper.mergeTargetedTerritories(clusters, zoom)
        }
        if (result.isNotEmpty()) {
            macroClusterCache.put(cacheKey, result)
        }
        return result
    }

    // =================================================================
    // 2. POUR LES DÉTAILS (Quand on clique sur une antenne)
    // =================================================================
    private suspend fun isLocalAnfrIdHidden(idAnfr: String): Boolean {
        return queryLocalDatabaseForCountry(countryForSiteId(idAnfr), false) {
            getAntennasByExactId(idAnfr).any { antenna -> HiddenSitesStore.isHidden(context, antenna) }
        }
    }

    private fun isLiveSiteHidden(site: LiveSiteResponseDto?): Boolean {
        return site?.matches.orEmpty()
            .mapNotNull { it.toLocalisationEntity() }
            .any { antenna -> HiddenSitesStore.isHidden(context, antenna) }
    }

    suspend fun getTechniqueDetails(idAnfr: String): TechniqueEntity? {
        val siteCountry = countryForSiteId(idAnfr)
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
            val site = getLiveSite(idAnfr)
            if (isLiveSiteHidden(site)) return null
            return site?.detail?.toTechniqueEntity()
        }

        if (isLocalAnfrIdHidden(idAnfr)) return null
        val local = queryLocalDatabaseForCountry(siteCountry, null) {
            getTechniqueDetails(idAnfr)
        }
        if (local != null) return local
        if (RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL)) {
            val site = getLiveSite(idAnfr)
            if (isLiveSiteHidden(site)) return null
            return site?.detail?.toTechniqueEntity()
        }
        return null
    }

    suspend fun getPhysiqueDetails(idAnfr: String): List<PhysiqueEntity> {
        val siteCountry = countryForSiteId(idAnfr)
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
            val site = getLiveSite(idAnfr)
            if (isLiveSiteHidden(site)) return emptyList()
            return site?.supports?.mapNotNull { it.toPhysiqueEntity() }.orEmpty()
        }

        if (isLocalAnfrIdHidden(idAnfr)) return emptyList()
        val local = queryLocalDatabaseForCountry(siteCountry, emptyList()) {
            getPhysiqueDetails(idAnfr)
        }
        if (local.isNotEmpty()) return local
        if (RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL)) {
            val site = getLiveSite(idAnfr)
            if (isLiveSiteHidden(site)) return emptyList()
            return site?.supports?.mapNotNull { it.toPhysiqueEntity() }.orEmpty()
        }
        return emptyList()
    }

    /**
     * Identifiants réseau eNB/gNB servis par l'API Live pour la fiche d'un site, utilisés en
     * repli lorsque la base locale `geotower_fr_enb.db` n'est pas installée.
     */
    suspend fun getLiveNetworkIds(idAnfr: String): EnbRepository.SiteNetworkIds? {
        if (!RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.ENB_DATABASE)) {
            return null
        }
        if (!shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, countryForSiteId(idAnfr))) {
            return null
        }
        val site = getLiveSite(idAnfr) ?: return null
        if (isLiveSiteHidden(site)) return null
        return site.networkIds?.toSiteNetworkIds()
    }

    /** Antennes brutes d'un site (couverture théorique). FH inclus : le moteur filtre `is_fh`. */
    suspend fun getAntennesForCoverage(idAnfr: String): List<AntenneDbEntity> {
        if (isLocalAnfrIdHidden(idAnfr)) return emptyList()
        return queryLocalDatabaseForCountry(countryForSiteId(idAnfr), emptyList()) {
            getAntennesByIdAnfr(idAnfr)
        }
    }

    /** Libellés de type d'antenne (tae_id → libelle), pour classer omni / sectorielle. */
    suspend fun getAntennaTypes(): List<RefTypeAntenneDbEntity> {
        return queryLocalDatabase(emptyList()) {
            getAntennaTypes()
        }
    }

    /** Position + opérateur d'un site (couverture théorique). */
    suspend fun getCoverageSiteLocation(idAnfr: String): CoverageSiteLocationEntity? {
        val siteCountry = countryForSiteId(idAnfr)
        if (isLocalAnfrIdHidden(idAnfr)) return null
        val local = queryLocalDatabaseForCountry(siteCountry, null) {
            getCoverageSiteLocation(idAnfr)
        }
        if (local != null) return local
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
            val site = getLiveSite(idAnfr)
            val match = site?.matches?.firstOrNull()?.toLocalisationEntity()
            if (match != null) {
                return CoverageSiteLocationEntity(
                    idAnfr = match.idAnfr,
                    operateur = match.operateur,
                    latitude = match.latitude,
                    longitude = match.longitude,
                    supportHeight = site.supports.firstOrNull()?.hauteur
                )
            }
        }
        return null
    }

    suspend fun getTechniqueDetailsByIds(idAnfrs: List<String>): Map<String, TechniqueEntity> {
        val distinctIds = idAnfrs.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) return emptyMap()

        return distinctIds.groupBy { countryForSiteId(it) }.flatMap { (siteCountry, countryIds) ->
            if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
                getLiveSites(countryIds).mapNotNull { site -> site.detail?.toTechniqueEntity() }
            } else {
                countryIds.chunked(SQLITE_IN_CLAUSE_BATCH_SIZE).flatMap { chunk ->
                    queryLocalDatabaseForCountry(siteCountry, emptyList<TechniqueEntity>()) {
                        getTechniqueDetailsByIds(chunk)
                    }
                }
            }
        }.associateBy { it.idAnfr }
    }

    suspend fun getTechniqueSummariesByIds(idAnfrs: List<String>): Map<String, TechniqueEntity> {
        val distinctIds = idAnfrs.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) return emptyMap()

        return distinctIds.groupBy { countryForSiteId(it) }.flatMap { (siteCountry, countryIds) ->
            if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
                getLiveSites(countryIds).mapNotNull { site -> site.detail?.toTechniqueEntity() }
            } else {
                countryIds.chunked(SQLITE_IN_CLAUSE_BATCH_SIZE).flatMap { chunk ->
                    queryLocalDatabaseForCountry(siteCountry, emptyList<TechniqueEntity>()) {
                        getTechniqueSummariesByIds(chunk)
                    }
                }
            }
        }.associateBy { it.idAnfr }
    }

    suspend fun getPhysiqueDetailsByIds(idAnfrs: List<String>): Map<String, List<PhysiqueEntity>> {
        val distinctIds = idAnfrs.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) return emptyMap()

        return distinctIds.groupBy { countryForSiteId(it) }.flatMap { (siteCountry, countryIds) ->
            if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
                getLiveSites(countryIds).flatMap { site -> site.supports.mapNotNull { it.toPhysiqueEntity() } }
            } else {
                countryIds.chunked(SQLITE_IN_CLAUSE_BATCH_SIZE).flatMap { chunk ->
                    queryLocalDatabaseForCountry(siteCountry, emptyList<PhysiqueEntity>()) {
                        getPhysiqueDetailsByIds(chunk)
                    }
                }
            }
        }.groupBy { it.idAnfr }
    }

    suspend fun getPhysiqueSummariesByIds(idAnfrs: List<String>): Map<String, List<PhysiqueEntity>> {
        val distinctIds = idAnfrs.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) return emptyMap()

        return distinctIds.groupBy { countryForSiteId(it) }.flatMap { (siteCountry, countryIds) ->
            if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
                getLiveSites(countryIds).flatMap { site -> site.supports.mapNotNull { it.toPhysiqueEntity() } }
            } else {
                countryIds.chunked(SQLITE_IN_CLAUSE_BATCH_SIZE).flatMap { chunk ->
                    queryLocalDatabaseForCountry(siteCountry, emptyList<PhysiqueEntity>()) {
                        getPhysiqueSummariesByIds(chunk)
                    }
                }
            }
        }.groupBy { it.idAnfr }
    }

    suspend fun getFaisceauxDetails(idAnfr: String): List<FaisceauxEntity> {
        if (isLocalAnfrIdHidden(idAnfr)) return emptyList()
        return queryLocalDatabaseForCountry(countryForSiteId(idAnfr), emptyList()) {
            getFaisceauxDetails(idAnfr)
        }
    }

    suspend fun getPhysiqueByAnfr(idAnfr: String): List<PhysiqueEntity> {
        val siteCountry = countryForSiteId(idAnfr)
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
            val site = getLiveSite(idAnfr)
            if (isLiveSiteHidden(site)) return emptyList()
            return site?.supports?.mapNotNull { it.toPhysiqueEntity() }.orEmpty()
        }

        if (isLocalAnfrIdHidden(idAnfr)) return emptyList()
        val local = queryLocalDatabaseForCountry(siteCountry, emptyList()) {
            getPhysiqueByAnfr(idAnfr)
        }
        if (local.isNotEmpty()) return local
        if (RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL)) {
            val site = getLiveSite(idAnfr)
            if (isLiveSiteHidden(site)) return emptyList()
            return site?.supports?.mapNotNull { it.toPhysiqueEntity() }.orEmpty()
        }
        return emptyList()
    }

    suspend fun getTechniqueByAnfr(idAnfr: String): List<TechniqueEntity> {
        val siteCountry = countryForSiteId(idAnfr)
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
            val site = getLiveSite(idAnfr)
            if (isLiveSiteHidden(site)) return emptyList()
            return listOfNotNull(site?.detail?.toTechniqueEntity())
        }

        if (isLocalAnfrIdHidden(idAnfr)) return emptyList()
        val local = queryLocalDatabaseForCountry(siteCountry, emptyList()) {
            getTechniqueByAnfr(idAnfr)
        }
        if (local.isNotEmpty()) return local
        if (RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL)) {
            val site = getLiveSite(idAnfr)
            if (isLiveSiteHidden(site)) return emptyList()
            return listOfNotNull(site?.detail?.toTechniqueEntity())
        }
        return emptyList()
    }

    /**
     * Résout un identifiant de « scope favori » (id_support, ou id_anfr en repli) vers les
     * antennes correspondantes, afin d'afficher adresse/commune/opérateur sur la page des
     * photos favorites. Lecture seule ; renvoie une liste vide si la base locale est indisponible.
     */
    suspend fun getFavoriteScopeSiteRows(scopeId: String): List<FavoriteScopeSiteRow> {
        val normalized = scopeId.trim()
        if (normalized.isBlank()) return emptyList()
        return queryLocalDatabaseForCountry(countryForSiteId(normalized), emptyList()) {
            getFavoriteScopeSiteRows(normalized)
        }
    }

    suspend fun searchAntennasById(query: String): List<LocalisationEntity> {
        val siteCountry = countryForSiteId(query)
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
            return getAntennasByExactId(query)
        }

        val results = queryLocalDatabaseForCountry(siteCountry, emptyList()) {
            searchAntennasById(query)
        }
        return hideHiddenSites(enrichRadioBandMasksFromDetails(results, 0))
    }

    suspend fun searchAntennasByText(query: String, limit: Int = 200): List<LocalisationEntity> {
        val results = queryLocalDatabase(emptyList()) {
            searchAntennasByText(query, limit)
        }
        return hideHiddenSites(enrichRadioBandMasksFromDetails(results, 0))
    }

    suspend fun searchAntennasByAddress(query: String, limit: Int = 5000): List<LocalisationEntity> {
        val results = queryLocalDatabase(emptyList()) {
            searchAntennasByAddress(query, limit)
        }
        return hideHiddenSites(enrichRadioBandMasksFromDetails(results, 0))
    }

    suspend fun getAntennasByExactId(exactId: String): List<LocalisationEntity> {
        val siteCountry = countryForSiteId(exactId)
        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
            return hideHiddenSites(getLiveSite(exactId)
                ?.matches
                ?.mapNotNull { it.toLocalisationEntity() }
                .orEmpty())
        }

        val results = queryLocalDatabaseForCountry(siteCountry, emptyList()) {
            getAntennasByExactId(exactId)
        }
        if (results.isNotEmpty()) {
            return hideHiddenSites(enrichRadioBandMasksFromDetails(results))
        }
        if (RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL)) {
            return hideHiddenSites(getLiveSite(exactId)
                ?.matches
                ?.mapNotNull { it.toLocalisationEntity() }
                .orEmpty())
        }
        return emptyList()
    }

    /**
     * Données minimales nécessaires à la page des sites masqués.
     *
     * Contrairement aux lectures destinées à l'affichage, cette méthode doit pouvoir relire un
     * site déjà masqué afin de compléter les anciennes entrées qui ne conservaient pas encore les
     * azimuts. Elle reste volontairement limitée aux identifiants explicitement fournis par cette
     * page et ne sert pas aux listes publiques de l'application.
     */
    suspend fun getAntennasForHiddenSites(idAnfrs: List<String>): Map<String, List<LocalisationEntity>> {
        val distinctIds = idAnfrs.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) return emptyMap()

        return distinctIds.groupBy { countryForSiteId(it) }.flatMap { (siteCountry, countryIds) ->
            if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL, siteCountry)) {
                getLiveSites(countryIds).flatMap { site -> site.matches.mapNotNull { it.toLocalisationEntity() } }
            } else {
                countryIds.flatMap { id ->
                    queryLocalDatabaseForCountry(siteCountry, emptyList<LocalisationEntity>()) {
                        getAntennasByExactId(id)
                    }
                }
            }
        }.groupBy { it.idAnfr }
    }

    suspend fun enrichRadioBandMasksFromDetails(
        antennas: List<LocalisationEntity>,
        detailBackedBandMask: Int = DETAIL_BACKED_5G_BANDS
    ): List<LocalisationEntity> {
        val requestedDetailBackedBands = detailBackedBandMask and DETAIL_BACKED_5G_BANDS
        if (requestedDetailBackedBands == 0) return antennas

        val idsNeedingFallback = antennas
            .filter { antenna ->
                !antenna.idAnfr.startsWith("CLUSTER_") &&
                    ((antenna.techMask and RadioFilterMasks.TECH_5G) != 0 ||
                        (antenna.bandMask and requestedDetailBackedBands) != 0) &&
                    (antenna.bandMask and requestedDetailBackedBands) != requestedDetailBackedBands
            }
            .map { it.idAnfr }
            .distinct()

        if (idsNeedingFallback.isEmpty()) return antennas

        val techniquesById = getTechniqueDetailsByIds(idsNeedingFallback)
        if (techniquesById.isEmpty()) return antennas

        return antennas.map { antenna ->
            val detailsMask = radioBandMaskFromFrequencyDetails(
                techniquesById[antenna.idAnfr]?.detailsFrequences ?: antenna.frequences
            )
            val enrichedBandMask = antenna.bandMask or detailsMask
            if (enrichedBandMask == antenna.bandMask) {
                antenna
            } else {
                antenna.copy(bandMask = enrichedBandMask).also { copy ->
                    copy.frequences = antenna.frequences
                }
            }
        }
    }

    private fun normalizedSelectedOperatorKeys(keys: Set<String>): Set<String> {
        return keys
            .mapNotNull { key ->
                OperatorColors.specForKey(key)?.key
                    ?: key.trim().uppercase(Locale.ROOT).takeIf(String::isNotBlank)
            }
            .toSet()
    }

    private fun matchesSelectedOperatorKeys(rawOperator: String?, selectedKeys: Set<String>): Boolean {
        return OperatorColors.keysFor(rawOperator).any { it in selectedKeys }
    }

    private suspend fun GeoTowerDao.resolveMatchingOperatorIds(selectedKeys: Set<String>): List<Int> {
        return getAllOperators()
            .filter { op -> matchesSelectedOperatorKeys(op.libelle, selectedKeys) }
            .map { it.id }
    }

    fun normalizeOperatorKeys(keysOrNames: Collection<String>): List<String> {
        return keysOrNames
            .map { it.trim().uppercase(Locale.ROOT) }
            .flatMap { OperatorColors.searchLabelsFor(it) }
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun normalizeOperatorNames(operatorNames: List<String>): List<String> {
        return operatorNames
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
            .distinct()
    }

    suspend fun getUniqueSupportCountByOperator(operatorNames: List<String>): Int {
        val normalizedNames = normalizeOperatorNames(operatorNames)
        if (normalizedNames.isEmpty()) return 0

        return queryLocalDatabase(0) {
            getUniqueSupportCountByOperator(normalizedNames)
        }
    }

    suspend fun getActiveUniqueSupportCountByOperator(operatorNames: List<String>): Int {
        val normalizedNames = normalizeOperatorNames(operatorNames)
        if (normalizedNames.isEmpty()) return 0

        return queryLocalDatabase(0) {
            getActiveUniqueSupportCountByOperator(normalizedNames)
        }
    }

    suspend fun get2GSupportCountByOperator(operatorNames: List<String>): Int {
        val normalizedNames = normalizeOperatorNames(operatorNames)
        if (normalizedNames.isEmpty()) return 0

        return queryLocalDatabase(0) {
            get2GSupportCountByOperator(normalizedNames)
        }
    }

    suspend fun get3GSupportCountByOperator(operatorNames: List<String>): Int {
        val normalizedNames = normalizeOperatorNames(operatorNames)
        if (normalizedNames.isEmpty()) return 0

        return queryLocalDatabase(0) {
            get3GSupportCountByOperator(normalizedNames)
        }
    }

    suspend fun get4GSupportCountByOperator(operatorNames: List<String>): Int {
        val normalizedNames = normalizeOperatorNames(operatorNames)
        if (normalizedNames.isEmpty()) return 0

        return queryLocalDatabase(0) {
            get4GSupportCountByOperator(normalizedNames)
        }
    }

    suspend fun get5GSupportCountByOperator(operatorNames: List<String>): Int {
        val normalizedNames = normalizeOperatorNames(operatorNames)
        if (normalizedNames.isEmpty()) return 0

        return queryLocalDatabase(0) {
            get5GSupportCountByOperator(normalizedNames)
        }
    }

    suspend fun getSupportCountByOperatorAndBand(operatorNames: List<String>, bandMask: Int): Int {
        val normalizedNames = normalizeOperatorNames(operatorNames)
        if (normalizedNames.isEmpty() || bandMask == 0) return 0

        return queryLocalDatabase(0) {
            getSupportCountByOperatorAndBand(normalizedNames, bandMask)
        }
    }

    suspend fun getDensestOperatorLocation(
        operatorKey: String,
        techMask: Int,
        bandMask: Int,
        activeOnly: Boolean,
        regionMode: Int
    ): Pair<Double, Double>? {
        val normalizedKeys = normalizedSelectedOperatorKeys(setOf(operatorKey))
        if (normalizedKeys.isEmpty()) return null

        return queryLocalDatabase<Pair<Double, Double>?>(null) {
            val operatorIds = resolveMatchingOperatorIds(normalizedKeys)
            if (operatorIds.isEmpty()) return@queryLocalDatabase null
            val row = getDensestOperatorLocation(
                operatorIds = operatorIds,
                techMask = techMask,
                bandMask = bandMask,
                activeOnly = if (activeOnly) 1 else 0,
                regionMode = regionMode
            ) ?: return@queryLocalDatabase null
            row.avgLat to row.avgLon
        }
    }

    suspend fun getActiveSupportRadioCountsByOperator(operatorNames: List<String>): ActiveSupportRadioCounts {
        val normalizedNames = normalizeOperatorNames(operatorNames)
        if (normalizedNames.isEmpty()) return ActiveSupportRadioCounts(emptyMap(), emptyMap())

        val rows = queryLocalDatabase<List<SupportRadioStatsRow>>(emptyList()) {
            getSupportRadioStatsRowsByOperator(normalizedNames)
        }
        return buildActiveSupportRadioCounts(rows)
    }

    private fun isCountryDbAvailableLocally(country: fr.geotower.data.db.DatabaseCountry): Boolean {
        val dbFile = context.getDatabasePath(country.dbFileName)
        return dbFile.isFile && dbFile.length() > 0L &&
            fr.geotower.data.db.GeoTowerDatabaseValidator.validateDatabaseFile(
                dbFile,
                checkIntegrity = false,
                expectedCountryCode = country.code
            ).isValid
    }

    private fun readRadioStatsFromCountryDb(
        country: fr.geotower.data.db.DatabaseCountry,
        operatorNames: List<String>
    ): List<RadioStatRow> {
        val dbFile = context.getDatabasePath(country.dbFileName)
        if (!dbFile.isFile || operatorNames.isEmpty()) return emptyList()
        return runCatching {
            android.database.sqlite.SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                android.database.sqlite.SQLiteDatabase.OPEN_READONLY
            ).use { db ->
                val placeholders = operatorNames.joinToString(",") { "?" }
                val sql = """
                    SELECT category, item_key, MAX(label), SUM(total_count), SUM(active_count)
                    FROM radio_stat_current
                    WHERE UPPER(operator_name) IN ($placeholders)
                    GROUP BY category, item_key
                """.trimIndent()
                db.rawQuery(sql, operatorNames.map { it.uppercase(Locale.ROOT) }.toTypedArray()).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            add(
                                RadioStatRow(
                                    category = cursor.getString(0),
                                    itemKey = cursor.getString(1),
                                    label = if (cursor.isNull(2)) null else cursor.getString(2),
                                    totalCount = cursor.getInt(3),
                                    activeCount = cursor.getInt(4)
                                )
                            )
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun getCurrentRadioStatsByOperator(
        operatorNames: List<String>,
        country: fr.geotower.data.db.DatabaseCountry? = null
    ): List<RadioStatRow> {
        val normalizedNames = normalizeOperatorNames(operatorNames)
        if (normalizedNames.isEmpty()) return emptyList()

        if (country != null && country != fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value) {
            return withContext(Dispatchers.IO) {
                if (isCountryDbAvailableLocally(country)) {
                    readRadioStatsFromCountryDb(country, normalizedNames)
                } else {
                    getLiveCurrentRadioStatsByOperator(normalizedNames, country.code.lowercase(Locale.ROOT))
                }
            }
        }

        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_STATS)) {
            return getLiveCurrentRadioStatsByOperator(normalizedNames)
        }

        return queryLocalDatabase(emptyList()) {
            getCurrentRadioStatsByOperator(normalizedNames)
        }
    }

    suspend fun getWeeklyRadioStatsByOperator(operatorNames: List<String>): List<WeeklyRadioStatRow> {
        val normalizedNames = normalizeOperatorNames(operatorNames)
        if (normalizedNames.isEmpty()) return emptyList()

        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_STATS)) {
            return getLiveWeeklyRadioStatsByOperator(normalizedNames)
        }

        return queryLocalDatabase(emptyList()) {
            getWeeklyRadioStatsByOperator(normalizedNames)
        }
    }

    private suspend fun getLiveDepartmentStats(
        countryCode: String = liveCountryCode()
    ): List<DepartmentStatRow> {
        return try {
            val response = LiveSitesClient.api.getDepartmentStats(countryCode)
            if (!response.isSuccessful) {
                AppLogger.w(TAG_DB, "Live department stats failed: ${response.code()}")
                emptyList()
            } else {
                response.body()?.rows?.mapNotNull { it.toDepartmentStatRow() }.orEmpty()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG_DB, "Live department stats unavailable", e)
            emptyList()
        }
    }

    private suspend fun getLiveDepartmentOperatorTechStats(
        deptCode: String,
        countryCode: String = liveCountryCode()
    ): List<DepartmentOperatorTechRow> {
        return try {
            val response = LiveSitesClient.api.getDepartmentOperatorTechStats(countryCode, deptCode)
            if (!response.isSuccessful) {
                AppLogger.w(TAG_DB, "Live department operator stats failed: ${response.code()}")
                emptyList()
            } else {
                response.body()?.rows?.mapNotNull { it.toDepartmentOperatorTechRow() }.orEmpty()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG_DB, "Live department operator stats unavailable", e)
            emptyList()
        }
    }

    /**
     * Statistiques par département, pré-calculées par le serveur.
     *
     * Renvoie une liste vide — et non une erreur — quand les tables sont absentes : c'est le cas
     * d'une base générée sur l'appareil, qui crée les tables mais ne les remplit pas, comme d'une
     * base téléchargée avant cette fonctionnalité. L'écran affiche alors « indisponible ».
     */
    private fun readDepartmentStatsFromCountryDb(
        country: fr.geotower.data.db.DatabaseCountry
    ): List<DepartmentStatRow> {
        val dbFile = context.getDatabasePath(country.dbFileName)
        if (!dbFile.isFile) return emptyList()
        return runCatching {
            android.database.sqlite.SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                android.database.sqlite.SQLiteDatabase.OPEN_READONLY
            ).use { db ->
                val sql = """
                    SELECT dept_code, dept_name, area_km2, population, population_year,
                        supports, supports_active, stations, stations_active,
                        antennas, antennas_active, antennas_fh,
                        stations_per_support, antennas_per_station,
                        supports_per_km2, stations_per_km2, antennas_per_km2,
                        supports_per_1k_hab, stations_per_1k_hab, antennas_per_1k_hab,
                        hab_per_support, hab_per_station, hab_per_antenna
                    FROM dept_stat_current
                    ORDER BY dept_code
                """.trimIndent()
                db.rawQuery(sql, null).use { c ->
                    buildList {
                        while (c.moveToNext()) {
                            add(
                                DepartmentStatRow(
                                    deptCode = c.getString(0),
                                    deptName = if (c.isNull(1)) null else c.getString(1),
                                    areaKm2 = if (c.isNull(2)) null else c.getDouble(2),
                                    population = if (c.isNull(3)) null else c.getInt(3),
                                    populationYear = if (c.isNull(4)) null else c.getString(4),
                                    supports = c.getInt(5),
                                    supportsActive = c.getInt(6),
                                    stations = c.getInt(7),
                                    stationsActive = c.getInt(8),
                                    antennas = c.getInt(9),
                                    antennasActive = c.getInt(10),
                                    antennasFh = c.getInt(11),
                                    stationsPerSupport = if (c.isNull(12)) null else c.getDouble(12),
                                    antennasPerStation = if (c.isNull(13)) null else c.getDouble(13),
                                    supportsPerKm2 = if (c.isNull(14)) null else c.getDouble(14),
                                    stationsPerKm2 = if (c.isNull(15)) null else c.getDouble(15),
                                    antennasPerKm2 = if (c.isNull(16)) null else c.getDouble(16),
                                    supportsPer1kHab = if (c.isNull(17)) null else c.getDouble(17),
                                    stationsPer1kHab = if (c.isNull(18)) null else c.getDouble(18),
                                    antennasPer1kHab = if (c.isNull(19)) null else c.getDouble(19),
                                    habPerSupport = if (c.isNull(20)) null else c.getDouble(20),
                                    habPerStation = if (c.isNull(21)) null else c.getDouble(21),
                                    habPerAntenna = if (c.isNull(22)) null else c.getDouble(22)
                                )
                            )
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun readDepartmentOperatorTechFromCountryDb(
        country: fr.geotower.data.db.DatabaseCountry,
        deptCode: String
    ): List<DepartmentOperatorTechRow> {
        val dbFile = context.getDatabasePath(country.dbFileName)
        if (!dbFile.isFile) return emptyList()
        return runCatching {
            android.database.sqlite.SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                android.database.sqlite.SQLiteDatabase.OPEN_READONLY
            ).use { db ->
                val sql = """
                    SELECT dept_code, operator_name, tech,
                        supports, supports_active, stations, stations_active, antennas, antennas_active
                    FROM dept_stat_operator_tech
                    WHERE dept_code = ?
                    ORDER BY operator_name, tech
                """.trimIndent()
                db.rawQuery(sql, arrayOf(deptCode)).use { c ->
                    buildList {
                        while (c.moveToNext()) {
                            add(
                                DepartmentOperatorTechRow(
                                    deptCode = c.getString(0),
                                    operatorName = c.getString(1),
                                    tech = c.getString(2),
                                    supports = c.getInt(3),
                                    supportsActive = c.getInt(4),
                                    stations = c.getInt(5),
                                    stationsActive = c.getInt(6),
                                    antennas = c.getInt(7),
                                    antennasActive = c.getInt(8)
                                )
                            )
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun getDepartmentStats(
        country: fr.geotower.data.db.DatabaseCountry? = null
    ): List<DepartmentStatRow> {
        if (country != null && country != fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value) {
            return withContext(Dispatchers.IO) {
                if (isCountryDbAvailableLocally(country)) {
                    readDepartmentStatsFromCountryDb(country)
                } else {
                    getLiveDepartmentStats(country.code.lowercase(Locale.ROOT))
                }
            }
        }

        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_STATS)) {
            return getLiveDepartmentStats()
        }

        return queryLocalDatabase(emptyList()) {
            getDepartmentStatsRaw(
                SimpleSQLiteQuery(
                    """
                    SELECT dept_code, dept_name, area_km2, population, population_year,
                        supports, supports_active, stations, stations_active,
                        antennas, antennas_active, antennas_fh,
                        stations_per_support, antennas_per_station,
                        supports_per_km2, stations_per_km2, antennas_per_km2,
                        supports_per_1k_hab, stations_per_1k_hab, antennas_per_1k_hab,
                        hab_per_support, hab_per_station, hab_per_antenna
                    FROM dept_stat_current
                    ORDER BY dept_code
                    """.trimIndent()
                )
            )
        }
    }

    suspend fun getDepartmentOperatorTechStats(
        deptCode: String,
        country: fr.geotower.data.db.DatabaseCountry? = null
    ): List<DepartmentOperatorTechRow> {
        val normalizedCode = deptCode.trim().uppercase(Locale.ROOT)
        if (normalizedCode.isEmpty()) return emptyList()

        if (country != null && country != fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value) {
            return withContext(Dispatchers.IO) {
                if (isCountryDbAvailableLocally(country)) {
                    readDepartmentOperatorTechFromCountryDb(country, normalizedCode)
                } else {
                    getLiveDepartmentOperatorTechStats(normalizedCode, country.code.lowercase(Locale.ROOT))
                }
            }
        }

        if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_STATS)) {
            return getLiveDepartmentOperatorTechStats(normalizedCode)
        }

        return queryLocalDatabase(emptyList()) {
            getDepartmentOperatorTechStatsRaw(
                SimpleSQLiteQuery(
                    """
                    SELECT dept_code, operator_name, tech,
                        supports, supports_active, stations, stations_active, antennas, antennas_active
                    FROM dept_stat_operator_tech
                    WHERE dept_code = ?
                    ORDER BY operator_name, tech
                    """.trimIndent(),
                    arrayOf<Any>(normalizedCode)
                )
            )
        }
    }

    suspend fun getStationMasks(idAnfr: String): fr.geotower.data.db.StationMasksRow? {
        return queryLocalDatabase(null) { getStationMasksByIdAnfr(idAnfr) }
    }

    suspend fun getAnyAntennasByExactId(exactId: String): List<LocalisationEntity> {
        val local = queryLocalDatabase(emptyList()) { getAnyAntennasByExactId(exactId) }
        return if (local.isNotEmpty()) local else getAntennasByExactId(exactId)
    }

    suspend fun getFhLinksForStation(idAnfr: String): List<FhLinkItem> {
        val normalized = idAnfr.trim()
        if (normalized.isEmpty()) return emptyList()
        return queryLocalDatabase(emptyList()) {
            val hasTable = countRaw(
                SimpleSQLiteQuery(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'fh_link'"
                )
            ) > 0
            if (!hasTable) {
                emptyList()
            } else {
                getFhLinksRaw(
                    SimpleSQLiteQuery(
                        """
                        SELECT la.id_anfr AS id_anfr_a, la.latitude AS lat_a, la.longitude AS lon_a,
                               lb.id_anfr AS id_anfr_b, lb.latitude AS lat_b, lb.longitude AS lon_b,
                               fh.operateur_id, fh.adm_id, COALESCE(o.libelle, '') AS operator_label,
                               fh.azimut_ab, fh.distance_m
                        FROM fh_link fh
                        INNER JOIN localisation la ON fh.station_id_a = la.station_id
                        INNER JOIN localisation lb ON fh.station_id_b = lb.station_id
                        LEFT JOIN ref_operateur o ON fh.operateur_id = o.id
                        WHERE la.id_anfr = ? OR lb.id_anfr = ?
                        ORDER BY fh.distance_m ASC
                        LIMIT 20
                        """.trimIndent(),
                        arrayOf<Any>(normalized, normalized)
                    )
                ).map { row ->
                    FhLinkItem(
                        idAnfrA = row.id_anfr_a,
                        latA = row.lat_a,
                        lonA = row.lon_a,
                        idAnfrB = row.id_anfr_b,
                        latB = row.lat_b,
                        lonB = row.lon_b,
                        operateurId = row.operateur_id,
                        admId = row.adm_id,
                        operatorLabel = row.operator_label,
                        azimutAb = row.azimut_ab,
                        distanceM = row.distance_m
                    )
                }
            }
        }
    }

    /**
     * Retourne les liaisons FH precalculees intersectant l'emprise carte donnee,
     * depuis l'API Live ou la table locale `fh_link` (selon la source active).
     * Retourne une liste vide si le serveur ou une ancienne base ne porte pas encore `fh_link`.
     */
    suspend fun getFhLinksInBox(
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double,
        selectedOperatorKeys: Set<String>? = null,
        limit: Int = 1500
    ): List<FhLinkItem> {
        val links = if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_BBOX)) {
            try {
                val response = LiveSitesClient.api.getFhLinksInBox(
                    north = latNorth,
                    south = latSouth,
                    east = lonEast,
                    west = lonWest,
                    limit = limit
                )
                if (!response.isSuccessful) {
                    emptyList()
                } else {
                    response.body()?.links?.mapNotNull { it.toFhLinkItem() }.orEmpty()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG_DB, "Live fh-links bbox request failed", e)
                emptyList()
            }
        } else {
            val bounds = mapQueryBounds(latNorth, lonEast, latSouth, lonWest)
            queryLocalDatabase(emptyList()) {
                val hasTable = countRaw(
                    SimpleSQLiteQuery(
                        "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'fh_link'"
                    )
                ) > 0
                if (!hasTable) {
                    emptyList()
                } else {
                    bounds.longitudeRanges.flatMap { range ->
                        getFhLinksRaw(
                            SimpleSQLiteQuery(
                                """
                                SELECT la.id_anfr AS id_anfr_a, la.latitude AS lat_a, la.longitude AS lon_a,
                                       lb.id_anfr AS id_anfr_b, lb.latitude AS lat_b, lb.longitude AS lon_b,
                                       fh.operateur_id, fh.adm_id, COALESCE(o.libelle, '') AS operator_label,
                                       fh.azimut_ab, fh.distance_m
                                FROM fh_link fh
                                INNER JOIN localisation la ON fh.station_id_a = la.station_id
                                INNER JOIN localisation lb ON fh.station_id_b = lb.station_id
                                LEFT JOIN ref_operateur o ON fh.operateur_id = o.id
                                WHERE fh.max_lat >= ?
                                  AND fh.min_lat <= ?
                                  AND fh.max_lon >= ?
                                  AND fh.min_lon <= ?
                                ORDER BY fh.distance_m ASC
                                LIMIT ?
                                """.trimIndent(),
                                arrayOf<Any>(bounds.minLat, bounds.maxLat, range.min, range.max, limit)
                            )
                        ).map { row ->
                            FhLinkItem(
                                idAnfrA = row.id_anfr_a,
                                latA = row.lat_a,
                                lonA = row.lon_a,
                                idAnfrB = row.id_anfr_b,
                                latB = row.lat_b,
                                lonB = row.lon_b,
                                operateurId = row.operateur_id,
                                admId = row.adm_id,
                                operatorLabel = row.operator_label,
                                azimutAb = row.azimut_ab,
                                distanceM = row.distance_m
                            )
                        }
                    }.distinctBy { "${it.idAnfrA}|${it.idAnfrB}|${it.operatorLabel}" }
                }
            }
        }

        val activeOps = selectedOperatorKeys?.takeIf { it.isNotEmpty() } ?: return links
        return links.filter { link ->
            val keys = fr.geotower.utils.OperatorColors.keysFor(link.operatorLabel)
            keys.isEmpty() || keys.any { it in activeOps }
        }
    }

    data class FhLinksLoadResult(
        val links: List<FhLinkItem>,
        val isViewportScoped: Boolean,
        val hasFhTable: Boolean
    )

    /**
     * Charge les liaisons FH visibles dans l'emprise courante pour la carte dédiée aux faisceaux
     * hertziens, avec le **même** filtrage par bbox et limite ([liveLimit]) en local qu'en ligne
     * afin de garantir un chargement fluide.
     */
    suspend fun getAllFhLinksForMap(
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double,
        liveLimit: Int = 10_000
    ): FhLinksLoadResult {
        var hasLocalTable = false
        val bounds = mapQueryBounds(latNorth, lonEast, latSouth, lonWest)
        val localLinks = queryLocalDatabaseForCountry(fr.geotower.data.db.DatabaseCountry.FR, emptyList()) {
            hasLocalTable = countRaw(
                SimpleSQLiteQuery(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'fh_link'"
                )
            ) > 0
            if (!hasLocalTable) {
                emptyList()
            } else {
                bounds.longitudeRanges.flatMap { range ->
                    getFhLinksRaw(
                        SimpleSQLiteQuery(
                            """
                            SELECT la.id_anfr AS id_anfr_a, la.latitude AS lat_a, la.longitude AS lon_a,
                                   lb.id_anfr AS id_anfr_b, lb.latitude AS lat_b, lb.longitude AS lon_b,
                                   fh.operateur_id, fh.adm_id, COALESCE(o.libelle, '') AS operator_label,
                                   fh.azimut_ab, fh.distance_m
                            FROM fh_link fh
                            INNER JOIN localisation la ON fh.station_id_a = la.station_id
                            INNER JOIN localisation lb ON fh.station_id_b = lb.station_id
                            LEFT JOIN ref_operateur o ON fh.operateur_id = o.id
                            WHERE fh.max_lat >= ?
                              AND fh.min_lat <= ?
                              AND fh.max_lon >= ?
                              AND fh.min_lon <= ?
                            ORDER BY fh.distance_m ASC
                            LIMIT ?
                            """.trimIndent(),
                            arrayOf<Any>(bounds.minLat, bounds.maxLat, range.min, range.max, liveLimit)
                        )
                    ).map { row ->
                        FhLinkItem(
                            idAnfrA = row.id_anfr_a,
                            latA = row.lat_a,
                            lonA = row.lon_a,
                            idAnfrB = row.id_anfr_b,
                            latB = row.lat_b,
                            lonB = row.lon_b,
                            operateurId = row.operateur_id,
                            admId = row.adm_id,
                            operatorLabel = row.operator_label,
                            azimutAb = row.azimut_ab,
                            distanceM = row.distance_m
                        )
                    }
                }.distinctBy { "${it.idAnfrA}|${it.idAnfrB}|${it.operatorLabel}" }
            }
        }
        if (hasLocalTable && localLinks.isNotEmpty()) {
            return FhLinksLoadResult(
                links = localLinks,
                isViewportScoped = true,
                hasFhTable = true
            )
        }

        if (RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.LIVE_API_FR_BBOX)) {
            val liveLinks = try {
                val response = LiveSitesClient.api.getFhLinksInBox(
                    north = latNorth,
                    south = latSouth,
                    east = lonEast,
                    west = lonWest,
                    limit = liveLimit
                )
                if (!response.isSuccessful) {
                    emptyList()
                } else {
                    response.body()?.links?.mapNotNull { it.toFhLinkItem() }.orEmpty()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG_DB, "Live fh-links full map request failed", e)
                emptyList()
            }
            return FhLinksLoadResult(
                links = liveLinks,
                isViewportScoped = true,
                hasFhTable = true
            )
        }

        return FhLinksLoadResult(
            links = localLinks,
            isViewportScoped = false,
            hasFhTable = hasLocalTable
        )
    }

    /**
     * Département d'un point, deviné par les stations les plus proches — la base ne porte aucun
     * contour administratif, seules les antennes situent le terrain.
     *
     * Boîte de ±0,25° (~25 km) : au-delà, mieux vaut ne rien proposer que de désigner un
     * département voisin au hasard. Le résultat est le département **majoritaire** parmi les
     * stations les plus proches : à quelques kilomètres d'une limite, une station isolée de
     * l'autre côté ne doit pas emporter la décision. À égalité, le département de la station la
     * plus proche gagne.
     */
    suspend fun getDepartmentCodeNear(latitude: Double, longitude: Double): String? {
        val longitudeScale = cos(Math.toRadians(latitude)).coerceAtLeast(MIN_LONGITUDE_SCALE)
        val isCanada = fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value == fr.geotower.data.db.DatabaseCountry.CA
        val codes = queryLocalDatabase(emptyList<String>()) {
            getNearestCodesInsee(
                lat = latitude,
                lon = longitude,
                lonScale = longitudeScale,
                minLat = latitude - NEAREST_DEPARTMENT_DEGREES,
                maxLat = latitude + NEAREST_DEPARTMENT_DEGREES,
                minLon = longitude - NEAREST_DEPARTMENT_DEGREES,
                maxLon = longitude + NEAREST_DEPARTMENT_DEGREES,
                limit = NEAREST_DEPARTMENT_SAMPLE
            )
        }.mapNotNull { raw ->
            if (isCanada) {
                raw.trim().uppercase().takeIf { fr.geotower.utils.CanadaAdminAreas.isProvinceCode(it) }
            } else {
                DepartmentCodes.fromInsee(raw)
            }
        }

        if (codes.isEmpty()) return null
        val counts = codes.groupingBy { it }.eachCount()
        return codes.distinct().maxByOrNull { code -> counts[code] ?: 0 }
    }

    // =================================================================
    // 3. PANNES RÉSEAU (Nouveau système GeoJSON GeoTower)
    // =================================================================
    /**
     * Pannes réseau, servies depuis un **cache mémoire partagé par tout le process**.
     *
     * Le fichier de pannes est national : le retélécharger (ou re-parser le cache disque local) à
     * chaque ouverture de site coûtait un aller-retour réseau complet + un parse JSON intégral, en
     * plein chemin bloquant des fiches support/site. On mémorise donc le résultat pendant
     * [SITES_HS_CACHE_TTL_MS], et les appels concurrents se partagent le même chargement (mutex).
     *
     * @param forceRefresh ignore le cache (pull-to-refresh explicite de l'utilisateur).
     */
    suspend fun getSitesHs(forceRefresh: Boolean = false): List<SiteHsEntity> {
        if (!RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.OUTAGES_DATA)) {
            return emptyList()
        }

        val sourceKey = currentSitesHsSourceKey()
        if (!forceRefresh) readSitesHsCache(sourceKey)?.let {
            return it.filterNot { site -> HiddenSitesStore.isHidden(context, site) }
        }

        return sitesHsCacheMutex.withLock {
            // Un appel concurrent a pu remplir le cache pendant l'attente du verrou.
            if (!forceRefresh) readSitesHsCache(sourceKey)?.let {
                return@withLock it.filterNot { site -> HiddenSitesStore.isHidden(context, site) }
            }

            val sites = loadSitesHs(forceRefresh)
            // Une liste vide vient presque toujours d'un échec (réseau coupé, provider off) :
            // on ne la mémorise pas, sinon l'app resterait « sans pannes » pendant tout le TTL.
            if (sites.isNotEmpty()) storeSitesHsCache(sourceKey, sites)
            sites.filterNot { site -> HiddenSitesStore.isHidden(context, site) }
        }
    }

    /** Distingue les deux sources possibles : un changement de réglage doit invalider le cache. */
    private fun currentSitesHsSourceKey(): String {
        val base = if (AppConfig.outagesLocal()) SOURCE_KEY_LOCAL else SOURCE_KEY_REMOTE
        return "${base}_${AppConfig.outageSourceMode.value.key}"
    }

    private fun readSitesHsCache(sourceKey: String): List<SiteHsEntity>? {
        val cached = sitesHsCache ?: return null
        if (cached.sourceKey != sourceKey) return null
        if (System.currentTimeMillis() - cached.loadedAtMillis >= SITES_HS_CACHE_TTL_MS) return null
        return cached.sites
    }

    private fun storeSitesHsCache(sourceKey: String, sites: List<SiteHsEntity>) {
        sitesHsCache = CachedSitesHs(sourceKey, System.currentTimeMillis(), sites)
    }

    private suspend fun loadSitesHs(forceRefresh: Boolean): List<SiteHsEntity> {
        // Source « traitée localement » : télécharge les CSV opérateurs + géocode via la base ANFR.
        // Activée par le mode « traitement local » (crans « pannes en local »), seul réglage qui en décide.
        if (AppConfig.outagesLocal()) {
            return localOutageProvider.getSites()
        }
        return loadServerSitesHs(forceRefresh)
    }

    /**
     * Pannes servies par le serveur GeoTower, adossées à une copie conservée sur l'appareil.
     *
     * La copie sert trois choses : afficher des pannes dès le lancement sans attendre le réseau,
     * en garder quand le serveur est injoignable (avant, l'app n'avait tout simplement rien hors
     * ligne), et alimenter la carte « Sites en panne » des réglages. Sa fenêtre de fraîcheur est
     * volontairement la même que celle du cache mémoire : le rythme de téléchargement automatique
     * ne change pas, seul le redémarrage du process cesse de coûter un fichier national.
     */
    private suspend fun loadServerSitesHs(forceRefresh: Boolean): List<SiteHsEntity> {
        if (!RemoteFeatureFlags.isProviderEnabled(RemoteFeatureFlags.Providers.OUTAGES_GEOTOWER)) {
            return emptyList()
        }

        // Lecture + parsing d'un fichier national : jamais sur le dispatcher de l'appelant, qui
        // peut être le fil principal (fiche site, carte).
        val stored = withContext(Dispatchers.IO) { serverOutageCache.load() }
        if (!forceRefresh && stored != null &&
            System.currentTimeMillis() - stored.downloadedAtMillis < SITES_HS_CACHE_TTL_MS
        ) {
            return stored.sites
        }

        return try {
            downloadServerSitesHsFile()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG_MAP, "Outage data request failed", e)
            // Serveur injoignable : la copie conservée, même vieille, vaut mieux que « aucune panne ».
            stored?.sites ?: emptyList()
        }
    }

    /**
     * Télécharge le fichier de pannes du serveur, le range sur l'appareil et renvoie son contenu.
     *
     * Volontairement SANS filet : le bouton « Télécharger les pannes » des réglages a besoin de
     * l'échec pour le dire à l'utilisateur. C'est [loadServerSitesHs] qui décide du repli.
     */
    private suspend fun downloadServerSitesHsFile(): List<SiteHsEntity> {
        val sourceMode = AppConfig.outageSourceMode.value
        val sourceKey = sourceMode.key

        var sourceLastUpdate = runCatching {
            api.getSitesHsInfo(source = sourceKey).lastUpdate
                ?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals("Inconnue", ignoreCase = true) }
        }.getOrNull()

        val jsonString = try {
            val response = api.getSitesHsGeoJson(source = sourceKey)
            response.string()
        } catch (e: Exception) {
            if (sourceMode == OutageSourceMode.DAILY) {
                try {
                    val dailyResult = DailyOutageFetcher.real().fetch()
                    val effectiveDate = dailyResult.sourceDate ?: sourceLastUpdate
                    val downloadedAt = System.currentTimeMillis()
                    val currentDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(downloadedAt))
                    val generatedAt = OutageServerInfo.recordDownload(
                        prefs = outagePrefs,
                        lastUpdate = effectiveDate ?: currentDate,
                        generatedAtIso = null,
                        sites = dailyResult.sites,
                        downloadedAtMillis = downloadedAt,
                        mode = sourceMode,
                    )
                    withContext(Dispatchers.IO) {
                        serverOutageCache.save(
                            CachedServerOutages(
                                downloadedAtMillis = downloadedAt,
                                sourceLastUpdate = effectiveDate,
                                serverGeneratedAtMillis = generatedAt,
                                sites = dailyResult.sites,
                            )
                        )
                    }
                    return dailyResult.sites
                } catch (_: Exception) {
                    throw e
                }
            } else {
                throw e
            }
        }

        val parseResult = SitesHsGeoJsonParser.parse(jsonString, sourceLastUpdate)
        val hsList = parseResult.sites

        val downloadedAt = System.currentTimeMillis()
        val currentDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(downloadedAt))
        val generatedAt = OutageServerInfo.recordDownload(
            prefs = outagePrefs,
            lastUpdate = sourceLastUpdate ?: currentDate,
            generatedAtIso = parseResult.generatedAtIso,
            sites = hsList,
            downloadedAtMillis = downloadedAt,
            mode = sourceMode,
        )

        withContext(Dispatchers.IO) {
            serverOutageCache.save(
                CachedServerOutages(
                    downloadedAtMillis = downloadedAt,
                    sourceLastUpdate = sourceLastUpdate,
                    serverGeneratedAtMillis = generatedAt,
                    sites = hsList,
                )
            )
        }

        return hsList
    }
    /**
     * Force le téléchargement du fichier de pannes du SERVEUR (bouton « Télécharger les pannes »
     * des réglages), en ignorant la copie conservée. Propage l'échec pour que la carte puisse le dire.
     */
    suspend fun downloadServerSitesHs(): List<SiteHsEntity> {
        val sites = downloadServerSitesHsFile()
        // Le cache mémoire ne porte les pannes serveur que si c'est bien la source active : au
        // cran « pannes en local » du traitement local, il contient les pannes produites sur l'appareil.
        if (!AppConfig.outagesLocal()) {
            sitesHsCache = null
            if (sites.isNotEmpty()) storeSitesHsCache(currentSitesHsSourceKey(), sites)
        }
        notifyOutagesUpdated()
        return sites
    }

    /**
     * Récupère la dernière date de mise à jour des pannes disponible en ligne
     * pour la source demandée, sans télécharger le GeoJSON complet.
     */
    suspend fun getServerSitesHsLastUpdate(
        sourceMode: OutageSourceMode = AppConfig.outageSourceMode.value,
    ): String? {
        val sourceKey = sourceMode.key
        val remoteUpdate = runCatching {
            api.getSitesHsInfo(source = sourceKey).lastUpdate
                ?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals("Inconnue", ignoreCase = true) }
        }.getOrNull()

        if (remoteUpdate != null) return remoteUpdate

        if (sourceMode == OutageSourceMode.DAILY) {
            return runCatching {
                val downloader = RawSourceDownloader()
                val datasetJson = downloader.fetchText(
                    OfficialSources.ARCEP_SITES_INDISPONIBLES_DATASET_API_URL,
                    10L * 1024 * 1024,
                )
                OfficialSources.selectLatestDailyOutageResource(datasetJson)?.date
            }.getOrNull()
        }
        return null
    }

    /**
     * Demande au SERVEUR de refabriquer le fichier national des pannes (bouton « Demander une
     * régénération » des réglages), quand son relevé est plus vieux que la panne constatée.
     *
     * Le serveur n'en accepte que deux par heure : ce plafond est une réponse normale (429), pas
     * une panne, donc il revient dans le statut avec le délai avant le prochain créneau. Seules les
     * vraies erreurs (réseau, fonction coupée, générateur absent) lèvent une exception, pour que la
     * carte des réglages puisse les afficher comme telles.
     */
    suspend fun requestServerSitesHsRebuild(): ServerOutageRebuildStatus {
        val response = api.requestSitesHsRebuild()
        val code = response.code()
        if (code == HTTP_TOO_MANY_REQUESTS) {
            val refused = parseSitesHsRebuildBody(response.errorBody()?.string())
            return (refused ?: SitesHsRebuildDto()).toRebuildStatus(code)
        }
        if (!response.isSuccessful) {
            // 503 (fonctionnalité coupée), 500 (générateur introuvable)… : le serveur explique
            // pourquoi dans `detail`, et ce message vaut mieux qu'un code HTTP nu.
            throw IOException(parseServerDetail(response.errorBody()?.string()) ?: "HTTP $code")
        }
        return (response.body() ?: SitesHsRebuildDto()).toRebuildStatus(code)
    }

    /** Où en est la génération demandée au serveur, et ce qu'il reste de quota. Sans effet de bord. */
    suspend fun getServerSitesHsRebuildStatus(): ServerOutageRebuildStatus =
        api.getSitesHsRebuildStatus().toRebuildStatus(200)

    /** Supprime la copie du fichier serveur et tout ce que l'app en retenait. */
    fun clearServerSitesHs() {
        serverOutageCache.clear()
        OutageServerInfo.clear(outagePrefs)
        if (!AppConfig.outagesLocal()) sitesHsCache = null
        notifyOutagesUpdated()
    }

    /**
     * Force une génération LOCALE des pannes (bouton « Générer maintenant » et planification en fond),
     * en ignorant le TTL du cache. Renvoie la liste produite (ou l'ancien cache si la génération échoue).
     */
    suspend fun regenerateLocalSitesHs(
        onProgress: OutageProgressCallback = NoOutageProgress,
    ): List<SiteHsEntity> {
        val sites = localOutageProvider.regenerate(force = true, onProgress = onProgress)
        // Le cache mémoire deviendrait obsolète juste après une génération manuelle.
        sitesHsCache = null
        if (sites.isNotEmpty()) storeSitesHsCache(currentSitesHsSourceKey(), sites)
        notifyOutagesUpdated()
        return sites
    }

    private fun org.json.JSONObject.optNullableString(name: String): String? {
        return if (isNull(name)) null else optString(name)
    }

    /** Entrée du cache mémoire des pannes : la source + l'instant de chargement bornent sa validité. */
    private data class CachedSitesHs(
        val sourceKey: String,
        val loadedAtMillis: Long,
        val sites: List<SiteHsEntity>,
    )

    private fun activeLiveCoverageBounds(): List<LiveCoverageBounds> {
        return if (liveCountryCode() == "ca") {
            liveCanadaCoverageBounds
        } else {
            liveCoverageBounds
        }
    }

    companion object {
        const val TAG_DB = "GeoTowerDb"
        const val TAG_MAP = "GeoTowerMap"

        /**
         * Communes ramenées de la base avant reclassement par nombre de stations. Assez large pour
         * que la bonne y soit (« saint » en touche des centaines), assez court pour que le comptage
         * qui suit tienne en une requête indexée.
         */
        const val COMMUNE_SUGGESTION_CANDIDATES = 40

        /**
         * Durée de vie du cache mémoire des pannes. Volontairement court : les pannes bougent, mais
         * plusieurs écrans ouverts à la suite (carte → support → site) doivent partager un seul
         * chargement. Le cache est au niveau process (plusieurs `AnfrRepository` coexistent :
         * application, activité, service live, worker).
         */
        const val SITES_HS_CACHE_TTL_MS = 5 * 60 * 1000L

        /** Les deux sources possibles des pannes, clés du cache mémoire. */
        const val SOURCE_KEY_LOCAL = "local"
        const val SOURCE_KEY_REMOTE = "remote"

        private val _outageUpdateSignal = MutableStateFlow(0L)
        val outageUpdateSignal = _outageUpdateSignal.asStateFlow()

        fun notifyOutagesUpdated() {
            _outageUpdateSignal.value = System.currentTimeMillis()
        }

        private val sitesHsCacheMutex = Mutex()

        @Volatile
        private var sitesHsCache: CachedSitesHs? = null

        fun clearMemoryCaches() {
            sitesHsCache = null
        }

        /** Demi-côté de la boîte de recherche du département courant, en degrés (~25 km). */
        const val NEAREST_DEPARTMENT_DEGREES = 0.25

        /** Stations examinées pour le vote majoritaire du département. */
        const val NEAREST_DEPARTMENT_SAMPLE = 15

        /** Garde-fou du facteur cos(latitude), pour ne jamais annuler l'écart en longitude. */
        const val MIN_LONGITUDE_SCALE = 0.1

        const val SQLITE_IN_CLAUSE_BATCH_SIZE = 900
        private val DEFAULT_NEAREST_RADII = listOf(0.03, 0.08, 0.18, 0.45, 1.0, 2.5, 5.0)
        private val SPARSE_NEAREST_RADII = listOf(0.15, 0.45, 1.2, 3.0, 6.0)
        const val LIVE_DETAIL_LOOKUP_LIMIT = 120
        const val LIVE_BBOX_TILE_REQUEST_LIMIT = 96
        const val LIVE_BBOX_MAX_PARALLEL_REQUESTS = 8
        const val LIVE_BBOX_MAX_SUBDIVISION_DEPTH = 4
        const val LIVE_BBOX_MIN_TILE_DEGREES = 0.2

        private val liveCanadaCoverageBounds = listOf(
            LiveCoverageBounds(minLat = 41.5, maxLat = 83.5, minLon = -141.5, maxLon = -52.0)
        )

        private val liveCoverageBounds = listOf(
            LiveCoverageBounds(minLat = 41.0, maxLat = 51.6, minLon = -5.8, maxLon = 10.1),
            LiveCoverageBounds(minLat = 14.2, maxLat = 18.3, minLon = -63.4, maxLon = -60.6),
            LiveCoverageBounds(minLat = 1.8, maxLat = 6.2, minLon = -54.9, maxLon = -51.2),
            LiveCoverageBounds(minLat = -21.5, maxLat = -20.8, minLon = 55.1, maxLon = 55.9),
            LiveCoverageBounds(minLat = -13.1, maxLat = -12.6, minLon = 44.9, maxLon = 45.4),
            LiveCoverageBounds(minLat = 46.6, maxLat = 47.2, minLon = -56.6, maxLon = -55.8)
        )
    }
}
