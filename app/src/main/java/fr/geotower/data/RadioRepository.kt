package fr.geotower.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Base64
import fr.geotower.data.api.LiveDatabaseStatus
import fr.geotower.data.api.LiveSitesClient
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.DatabaseCountry
import fr.geotower.data.db.DatabaseCountryStore
import fr.geotower.data.db.RadioDatabaseValidator
import fr.geotower.data.hidden.HiddenSitesStore
import fr.geotower.data.models.RadioMapCategoryMasks
import fr.geotower.data.models.RadioMapMarker
import fr.geotower.data.models.RadioServiceMasks
import fr.geotower.data.models.RadioSystemMasks
import fr.geotower.utils.AppLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.InflaterInputStream
import kotlin.math.roundToInt

class RadioRepository(private val context: Context) {
    val appContext: Context get() = context.applicationContext

    private data class LongitudeRange(val minE6: Int, val maxE6: Int)

    private data class QueryBounds(
        val minLatE6: Int,
        val maxLatE6: Int,
        val longitudeRanges: List<LongitudeRange>
    )

    private data class SqlFilter(
        val clause: String,
        val args: List<String>
    )

    suspend fun getVisibleMarkers(
        zoom: Double,
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double,
        serviceMask: Int = RadioServiceMasks.ALL,
        categoryMask: Int = RadioMapCategoryMasks.ALL
    ): List<RadioMapMarker> = withContext(Dispatchers.IO) {
        if (serviceMask == 0 || categoryMask == 0) return@withContext emptyList()
        if (!isInstalled()) {
            return@withContext if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_BBOX)) {
                HiddenSitesStore.filterRadio(
                    context,
                    fetchLiveVisibleMarkers(zoom, latNorth, lonEast, latSouth, lonWest, serviceMask, categoryMask)
                )
            } else {
                emptyList()
            }
        }

        try {
            val bounds = queryBounds(latNorth, lonEast, latSouth, lonWest)
            val markers = withReadableDatabase { db ->
                if (hasUnifiedServiceMask(db)) {
                    queryUnifiedVisibleMarkers(db, zoom, latNorth, lonEast, latSouth, lonWest, serviceMask, categoryMask)
                } else if (zoom < RAW_MARKER_MIN_ZOOM) {
                    bounds.longitudeRanges
                        .flatMap { range -> queryClusters(db, zoom, bounds, range, serviceMask, categoryMask) }
                        .sortedByDescending { it.clusterCount }
                        .take(MAX_CLUSTER_MARKERS)
                } else {
                    bounds.longitudeRanges
                        .flatMap { range -> querySites(db, bounds, range, serviceMask, categoryMask) }
                        .distinctBy { it.id }
                        .take(MAX_RAW_MARKERS)
                }
            }
            HiddenSitesStore.filterRadio(context, markers)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Radio database map query failed", e)
            emptyList()
        }
    }

    fun isInstalled(): Boolean {
        return databaseFile().isFile
    }

    fun isAvailable(): Boolean {
        return isInstalled() || shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR)
    }

    suspend fun getMarkersForSupport(supportId: String, limit: Int = MAX_SUPPORT_MARKERS): List<RadioMapMarker> = withContext(Dispatchers.IO) {
        val candidates = supportIdCandidates(supportId)
        if (candidates.isEmpty()) return@withContext emptyList()
        if (!isInstalled()) {
            return@withContext if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL)) {
                HiddenSitesStore.filterRadio(context, fetchLiveMarkersForSupport(supportId, limit))
            } else {
                emptyList()
            }
        }

        try {
            val markers = withReadableDatabase { db ->
                if (hasUnifiedServiceMask(db)) {
                    return@withReadableDatabase queryUnifiedMarkersForSupport(db, candidates, limit)
                }
                val placeholders = candidates.joinToString(",") { "?" }
                val cursor = db.rawQuery(
                    """
                    SELECT
                        s.sta_nm_anfr,
                        s.sup_id,
                        s.lat_e6,
                        s.lon_e6,
                        s.service_mask,
                        s.system_mask,
                        a.label,
                        s.emitter_count,
                        s.antenna_count,
                        s.min_freq_khz,
                        s.max_freq_khz,
                        s.detail_chunk,
                        d.data AS detail_chunk_data
                    FROM non_mobile_site s
                    LEFT JOIN ref_actor a ON a.adm_id = s.adm_id
                    LEFT JOIN non_mobile_detail_chunk d ON d.chunk_id = s.detail_chunk
                    WHERE s.sup_id IN ($placeholders)
                      ${excludePublicMobileFhSql()}
                    ORDER BY s.service_mask, a.label, s.emitter_count DESC
                    LIMIT ?
                    """.trimIndent(),
                    (
                        candidates +
                            excludePublicMobileFhArgs() +
                            limit.coerceAtLeast(1).toString()
                    ).toTypedArray()
                )

                cursor.use { it.toRadioMarkers(typeLabels = loadAntennaTypeLabels(db)) }
            }
            HiddenSitesStore.filterRadio(context, markers)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Radio support query failed for supportId=$supportId", e)
            emptyList()
        }
    }

    suspend fun getMarkerForSite(stationId: String, supportId: String): RadioMapMarker? = withContext(Dispatchers.IO) {
        val stationCandidates = supportIdCandidates(stationId)
        val supportCandidates = supportIdCandidates(supportId)
        if (stationCandidates.isEmpty() || supportCandidates.isEmpty()) {
            return@withContext null
        }
        if (!isInstalled()) {
            return@withContext if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR_SITE_DETAIL)) {
                fetchLiveMarkerForSite(stationId, supportId)?.takeUnless { HiddenSitesStore.isHidden(context, it) }
            } else {
                null
            }
        }

        try {
            val marker = withReadableDatabase { db ->
                if (hasUnifiedServiceMask(db)) {
                    return@withReadableDatabase queryUnifiedMarkerForSite(db, stationCandidates)
                }
                val stationPlaceholders = stationCandidates.joinToString(",") { "?" }
                val supportPlaceholders = supportCandidates.joinToString(",") { "?" }
                val cursor = db.rawQuery(
                    """
                    SELECT
                        s.sta_nm_anfr,
                        s.sup_id,
                        s.lat_e6,
                        s.lon_e6,
                        s.service_mask,
                        s.system_mask,
                        a.label,
                        s.emitter_count,
                        s.antenna_count,
                        s.min_freq_khz,
                        s.max_freq_khz,
                        s.detail_chunk,
                        d.data AS detail_chunk_data
                    FROM non_mobile_site s
                    LEFT JOIN ref_actor a ON a.adm_id = s.adm_id
                    LEFT JOIN non_mobile_detail_chunk d ON d.chunk_id = s.detail_chunk
                    WHERE s.sta_nm_anfr IN ($stationPlaceholders)
                      AND s.sup_id IN ($supportPlaceholders)
                      ${excludePublicMobileFhSql()}
                    LIMIT 1
                    """.trimIndent(),
                    (
                        stationCandidates +
                            supportCandidates +
                            excludePublicMobileFhArgs()
                    ).toTypedArray()
                )

                cursor.use { it.toRadioMarkers(typeLabels = loadAntennaTypeLabels(db)).firstOrNull() }
            }
            marker?.takeUnless { HiddenSitesStore.isHidden(context, it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Radio site query failed for stationId=$stationId supportId=$supportId", e)
            null
        }
    }

    suspend fun searchSites(query: String, limit: Int = 20): List<RadioMapMarker> = withContext(Dispatchers.IO) {
        val trimmed = query.trim().removePrefix("#").trim()
        if (trimmed.length < 2) return@withContext emptyList()
        if (!isInstalled()) {
            return@withContext if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR)) {
                HiddenSitesStore.filterRadio(context, fetchLiveSearchSites(trimmed, limit, exactId = false))
            } else {
                emptyList()
            }
        }

        try {
            val markers = withReadableDatabase { db ->
                if (hasUnifiedServiceMask(db)) {
                    val hasDigits = trimmed.any { it.isDigit() }
                    val cands = if (hasDigits) supportIdCandidates(trimmed) else emptyList()
                    return@withReadableDatabase queryUnifiedSearchSites(db, trimmed, cands, limit, exactId = false)
                }
                val hasDigits = trimmed.any { it.isDigit() }
                val candidates = if (hasDigits) supportIdCandidates(trimmed) else emptyList()
                val likeQuery = "%$trimmed%"

                val whereClause = buildString {
                    append("WHERE (")
                    val subClauses = mutableListOf<String>()
                    if (candidates.isNotEmpty()) {
                        val placeholders = candidates.joinToString(",") { "?" }
                        subClauses += "s.sup_id IN ($placeholders)"
                        subClauses += "s.sta_nm_anfr IN ($placeholders)"
                    }
                    subClauses += "s.sta_nm_anfr LIKE ?"
                    subClauses += "s.sup_id LIKE ?"
                    subClauses += "a.label LIKE ?"
                    append(subClauses.joinToString(" OR "))
                    append(")")
                    append(" ")
                    append(excludePublicMobileFhSql())
                }

                val args = mutableListOf<String>()
                if (candidates.isNotEmpty()) {
                    args.addAll(candidates)
                    args.addAll(candidates)
                }
                args.add(likeQuery)
                args.add(likeQuery)
                args.add(likeQuery)
                args.addAll(excludePublicMobileFhArgs())
                args.add(limit.coerceAtLeast(1).toString())

                val cursor = db.rawQuery(
                    """
                    SELECT
                        s.sta_nm_anfr,
                        s.sup_id,
                        s.lat_e6,
                        s.lon_e6,
                        s.service_mask,
                        s.system_mask,
                        a.label,
                        s.emitter_count,
                        s.antenna_count,
                        s.min_freq_khz,
                        s.max_freq_khz,
                        s.detail_chunk,
                        d.data AS detail_chunk_data
                    FROM non_mobile_site s
                    LEFT JOIN ref_actor a ON a.adm_id = s.adm_id
                    LEFT JOIN non_mobile_detail_chunk d ON d.chunk_id = s.detail_chunk
                    $whereClause
                    ORDER BY s.emitter_count DESC, s.antenna_count DESC
                    LIMIT ?
                    """.trimIndent(),
                    args.toTypedArray()
                )

                cursor.use { it.toRadioMarkers(typeLabels = loadAntennaTypeLabels(db)) }
            }
            HiddenSitesStore.filterRadio(context, markers)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Radio search sites failed for query=$query", e)
            emptyList()
        }
    }

    suspend fun searchSiteById(query: String): RadioMapMarker? = withContext(Dispatchers.IO) {
        val trimmed = query.trim().removePrefix("#").trim()
        if (trimmed.isBlank()) return@withContext null
        if (!isInstalled()) {
            return@withContext if (shouldUseLiveApiFallback(RemoteFeatureFlags.Features.LIVE_API_FR)) {
                fetchLiveSearchSites(trimmed, limit = 1, exactId = true)
                    .firstOrNull()
                    ?.takeUnless { HiddenSitesStore.isHidden(context, it) }
            } else {
                null
            }
        }

        try {
            val marker = withReadableDatabase { db ->
                if (hasUnifiedServiceMask(db)) {
                    val cands = supportIdCandidates(trimmed)
                    return@withReadableDatabase queryUnifiedSearchSites(db, trimmed, cands, limit = 1, exactId = true).firstOrNull()
                }
                val candidates = supportIdCandidates(trimmed)
                val placeholders = candidates.joinToString(",") { "?" }
                val likeArg = "%$trimmed%"

                val cursor = db.rawQuery(
                    """
                    SELECT
                        s.sta_nm_anfr,
                        s.sup_id,
                        s.lat_e6,
                        s.lon_e6,
                        s.service_mask,
                        s.system_mask,
                        a.label,
                        s.emitter_count,
                        s.antenna_count,
                        s.min_freq_khz,
                        s.max_freq_khz,
                        s.detail_chunk,
                        d.data AS detail_chunk_data
                    FROM non_mobile_site s
                    LEFT JOIN ref_actor a ON a.adm_id = s.adm_id
                    LEFT JOIN non_mobile_detail_chunk d ON d.chunk_id = s.detail_chunk
                    WHERE (s.sta_nm_anfr IN ($placeholders) OR s.sup_id IN ($placeholders) OR s.sta_nm_anfr LIKE ? OR s.sup_id LIKE ?)
                      ${excludePublicMobileFhSql()}
                    ORDER BY (s.sta_nm_anfr = ? OR s.sup_id = ?) DESC, s.emitter_count DESC
                    LIMIT 1
                    """.trimIndent(),
                    (candidates + candidates + listOf(likeArg, likeArg) + excludePublicMobileFhArgs() + listOf(trimmed, trimmed)).toTypedArray()
                )

                cursor.use { it.toRadioMarkers(typeLabels = loadAntennaTypeLabels(db)).firstOrNull() }
            }
            marker?.takeUnless { HiddenSitesStore.isHidden(context, it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Radio search site by id failed for query=$query", e)
            null
        }
    }

    private fun querySites(
        db: SQLiteDatabase,
        bounds: QueryBounds,
        longitudeRange: LongitudeRange,
        serviceMask: Int,
        categoryMask: Int
    ): List<RadioMapMarker> {
        val categoryFilter = radioCategoryFilter(categoryMask)
        val cursor = db.rawQuery(
            """
            SELECT
                s.sta_nm_anfr,
                s.sup_id,
                s.lat_e6,
                s.lon_e6,
                s.service_mask,
                s.system_mask,
                a.label,
                s.emitter_count,
                s.antenna_count,
                s.min_freq_khz,
                s.max_freq_khz,
                s.detail_chunk,
                d.data AS detail_chunk_data
            FROM non_mobile_site s
            LEFT JOIN ref_actor a ON a.adm_id = s.adm_id
            LEFT JOIN non_mobile_detail_chunk d ON d.chunk_id = s.detail_chunk
            WHERE s.lat_e6 BETWEEN ? AND ?
              AND s.lon_e6 BETWEEN ? AND ?
              AND (s.service_mask & ?) != 0
              ${categoryFilter.clause}
              ${excludePublicMobileFhSql()}
            ORDER BY s.emitter_count DESC, s.antenna_count DESC
            LIMIT ?
            """.trimIndent(),
            (listOf(
                bounds.minLatE6.toString(),
                bounds.maxLatE6.toString(),
                longitudeRange.minE6.toString(),
                longitudeRange.maxE6.toString(),
                serviceMask.toString()
            ) + categoryFilter.args + excludePublicMobileFhArgs() + listOf(
                MAX_RAW_MARKERS.toString()
            )).toTypedArray()
        )

        return cursor.use { it.toRadioMarkers() }
    }

    private fun queryClusters(
        db: SQLiteDatabase,
        zoom: Double,
        bounds: QueryBounds,
        longitudeRange: LongitudeRange,
        serviceMask: Int,
        categoryMask: Int
    ): List<RadioMapMarker> {
        val bucket = clusterBucketE6(zoom)
        val categoryFilter = radioCategoryFilter(categoryMask)
        val clusterServiceMaskSql = bitwiseOrSql(
            column = "s.service_mask",
            bits = RADIO_SERVICE_MASK_BITS
        )
        val clusterSystemMaskSql = bitwiseOrSql(
            column = "s.system_mask",
            bits = RADIO_SYSTEM_MASK_BITS
        )
        val cursor = db.rawQuery(
            """
            SELECT
                CAST(s.lat_e6 / ? AS INTEGER) AS lat_bucket,
                CAST(s.lon_e6 / ? AS INTEGER) AS lon_bucket,
                AVG(s.lat_e6) AS center_lat_e6,
                AVG(s.lon_e6) AS center_lon_e6,
                COUNT(*) AS site_count,
                $clusterServiceMaskSql AS service_mask,
                $clusterSystemMaskSql AS system_mask,
                CASE WHEN COUNT(DISTINCT s.adm_id) = 1 THEN MIN(a.label) ELSE NULL END AS actor_label,
                SUM(s.emitter_count) AS emitter_count,
                SUM(s.antenna_count) AS antenna_count,
                MIN(s.min_freq_khz) AS min_freq_khz,
                MAX(s.max_freq_khz) AS max_freq_khz
            FROM non_mobile_site s
            LEFT JOIN ref_actor a ON a.adm_id = s.adm_id
            WHERE s.lat_e6 BETWEEN ? AND ?
              AND s.lon_e6 BETWEEN ? AND ?
              AND (s.service_mask & ?) != 0
              ${categoryFilter.clause}
              ${excludePublicMobileFhSql()}
            GROUP BY lat_bucket, lon_bucket
            ORDER BY site_count DESC
            LIMIT ?
            """.trimIndent(),
            (listOf(
                bucket.toString(),
                bucket.toString(),
                bounds.minLatE6.toString(),
                bounds.maxLatE6.toString(),
                longitudeRange.minE6.toString(),
                longitudeRange.maxE6.toString(),
                serviceMask.toString()
            ) + categoryFilter.args + excludePublicMobileFhArgs() + listOf(
                MAX_CLUSTER_MARKERS.toString()
            )).toTypedArray()
        )

        return cursor.use {
            val latBucketIndex = it.getColumnIndexOrThrow("lat_bucket")
            val lonBucketIndex = it.getColumnIndexOrThrow("lon_bucket")
            val latIndex = it.getColumnIndexOrThrow("center_lat_e6")
            val lonIndex = it.getColumnIndexOrThrow("center_lon_e6")
            val countIndex = it.getColumnIndexOrThrow("site_count")
            val serviceIndex = it.getColumnIndexOrThrow("service_mask")
            val systemIndex = it.getColumnIndexOrThrow("system_mask")
            val actorIndex = it.getColumnIndexOrThrow("actor_label")
            val emitterIndex = it.getColumnIndexOrThrow("emitter_count")
            val antennaIndex = it.getColumnIndexOrThrow("antenna_count")
            val minFreqIndex = it.getColumnIndexOrThrow("min_freq_khz")
            val maxFreqIndex = it.getColumnIndexOrThrow("max_freq_khz")

            buildList {
                while (it.moveToNext()) {
                    val count = it.getInt(countIndex)
                    add(
                        RadioMapMarker(
                            id = "${RadioMapMarker.RADIO_CLUSTER_ID_PREFIX}${it.getInt(latBucketIndex)}_${it.getInt(lonBucketIndex)}",
                            latitude = it.getDouble(latIndex) / 1_000_000.0,
                            longitude = it.getDouble(lonIndex) / 1_000_000.0,
                            serviceMask = it.getInt(serviceIndex),
                            systemMask = it.getInt(systemIndex),
                            actorLabel = it.getNullableString(actorIndex),
                            emitterCount = it.getLong(emitterIndex).coerceToInt(),
                            antennaCount = it.getLong(antennaIndex).coerceToInt(),
                            minFreqKhz = it.getNullableInt(minFreqIndex),
                            maxFreqKhz = it.getNullableInt(maxFreqIndex),
                            clusterCount = count
                        )
                    )
                }
            }
        }
    }

    private fun clusterBucketE6(zoom: Double): Int {
        return when {
            zoom < 6.5 -> 2_000_000
            zoom < 8.0 -> 900_000
            zoom < 9.5 -> 350_000
            zoom < 10.5 -> 140_000
            zoom < 11.5 -> 60_000
            zoom < 12.5 -> 25_000
            else -> 12_000
        }
    }

    private fun queryBounds(
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double
    ): QueryBounds {
        val south = sanitizeLatitude(latSouth, -90.0)
        val north = sanitizeLatitude(latNorth, 90.0)
        val minLatE6 = minOf(south, north).toE6()
        val maxLatE6 = maxOf(south, north).toE6()

        val rawWest = sanitizeLongitude(lonWest, -180.0)
        val rawEast = sanitizeLongitude(lonEast, 180.0)
        val rawSpan = rawEast - rawWest

        val ranges = if (rawSpan >= 360.0 || rawSpan <= -360.0 || (rawWest <= -180.0 && rawEast >= 180.0)) {
            listOf(LongitudeRange((-180.0).toE6(), 180.0.toE6()))
        } else {
            val west = normalizeLongitude(rawWest)
            val east = normalizeLongitude(rawEast)
            if (rawSpan < 0.0 || west > east) {
                listOf(
                    LongitudeRange(west.toE6(), 180.0.toE6()),
                    LongitudeRange((-180.0).toE6(), east.toE6())
                )
            } else {
                listOf(LongitudeRange(west.toE6(), east.toE6()))
            }
        }

        return QueryBounds(minLatE6 = minLatE6, maxLatE6 = maxLatE6, longitudeRanges = ranges)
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

    private fun Double.toE6(): Int {
        return (this * 1_000_000.0).roundToInt()
    }

    private fun supportIdCandidates(value: String): List<String> {
        val trimmed = value.trim().removePrefix("#").trim()
        if (trimmed.isBlank()) return emptyList()
        if (!trimmed.all { it.isDigit() }) return listOf(trimmed)

        val compact = trimmed.trimStart('0').ifEmpty { "0" }
        return listOf(trimmed, compact, trimmed.padStart(10, '0')).distinct()
    }

    private fun excludePublicMobileFhSql(): String {
        val actorPredicates = PUBLIC_MOBILE_OPERATOR_MARKERS.joinToString(" OR ") {
            "UPPER(COALESCE(a.label, '')) LIKE ?"
        }
        return "AND NOT ((s.service_mask & ?) != 0 AND ($actorPredicates))"
    }

    private fun excludePublicMobileFhArgs(): List<String> {
        return listOf(RadioServiceMasks.FH.toString()) +
            PUBLIC_MOBILE_OPERATOR_MARKERS.map { "%$it%" }
    }

    private fun radioCategoryFilter(categoryMask: Int): SqlFilter {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()

        fun addSystem(mask: Int) {
            clauses += "(s.system_mask & ?) != 0"
            args += mask.toString()
        }

        fun addService(mask: Int) {
            clauses += "(s.service_mask & ?) != 0"
            args += mask.toString()
        }

        if ((categoryMask and RadioMapCategoryMasks.TV) != 0) {
            addSystem(RadioSystemMasks.TV)
        }
        if ((categoryMask and RadioMapCategoryMasks.RADIO) != 0) {
            addSystem(RadioSystemMasks.RADIO)
        }
        if ((categoryMask and RadioMapCategoryMasks.PRIVATE_MOBILE) != 0) {
            addService(RadioServiceMasks.PRIVATE or RadioServiceMasks.RAIL or RadioServiceMasks.TRANSPORT)
        }
        if ((categoryMask and RadioMapCategoryMasks.FH) != 0) {
            addService(RadioServiceMasks.FH)
        }
        if ((categoryMask and RadioMapCategoryMasks.OTHER) != 0) {
            addService(RadioServiceMasks.SATELLITE or RadioServiceMasks.RADAR or RadioServiceMasks.OTHER)
        }

        return if (clauses.isEmpty()) {
            SqlFilter("AND 0", emptyList())
        } else {
            SqlFilter("AND (${clauses.joinToString(" OR ")})", args)
        }
    }

    private fun bitwiseOrSql(column: String, bits: List<Int>): String {
        return bits.joinToString(" + ") { bit ->
            "MAX(CASE WHEN ($column & $bit) != 0 THEN $bit ELSE 0 END)"
        }
    }

    private fun Cursor.toRadioMarkers(typeLabels: Map<String, String> = emptyMap()): List<RadioMapMarker> {
        val staIndex = getColumnIndexOrThrow("sta_nm_anfr")
        val supIndex = getColumnIndexOrThrow("sup_id")
        val latIndex = getColumnIndexOrThrow("lat_e6")
        val lonIndex = getColumnIndexOrThrow("lon_e6")
        val serviceIndex = getColumnIndexOrThrow("service_mask")
        val systemIndex = getColumnIndexOrThrow("system_mask")
        val actorIndex = getColumnIndexOrThrow("label")
        val emitterIndex = getColumnIndexOrThrow("emitter_count")
        val antennaIndex = getColumnIndexOrThrow("antenna_count")
        val minFreqIndex = getColumnIndexOrThrow("min_freq_khz")
        val maxFreqIndex = getColumnIndexOrThrow("max_freq_khz")
        val chunkIdIndex = getColumnIndex("detail_chunk")
        val chunkDataIndex = getColumnIndex("detail_chunk_data")
        val chunkCache = HashMap<Long, Map<String, String>>()

        return buildList {
            while (moveToNext()) {
                val sta = getString(staIndex).orEmpty()
                val sup = getString(supIndex).orEmpty()
                val rawDetail = if (chunkIdIndex >= 0 && chunkDataIndex >= 0 && !isNull(chunkIdIndex) && !isNull(chunkDataIndex)) {
                    val cid = getLong(chunkIdIndex)
                    val map = chunkCache.getOrPut(cid) {
                        val blob = getBlob(chunkDataIndex) ?: return@getOrPut emptyMap()
                        decodeRadioDetailChunk(blob)
                    }
                    map["$sta\t$sup"]
                } else {
                    null
                }
                add(
                    RadioMapMarker(
                        id = "RADIO_${sta}_$sup",
                        latitude = getInt(latIndex) / 1_000_000.0,
                        longitude = getInt(lonIndex) / 1_000_000.0,
                        serviceMask = getInt(serviceIndex),
                        systemMask = getInt(systemIndex),
                        actorLabel = getNullableString(actorIndex),
                        emitterCount = getInt(emitterIndex),
                        antennaCount = getInt(antennaIndex),
                        minFreqKhz = getNullableInt(minFreqIndex),
                        maxFreqKhz = getNullableInt(maxFreqIndex),
                        detailText = if (rawDetail != null) decodeDetail(rawDetail, typeLabels) else null,
                        stationId = sta,
                        supportId = sup
                    )
                )
            }
        }
    }

    private fun decodeRadioDetailChunk(blob: ByteArray): Map<String, String> {
        if (blob.isEmpty()) return emptyMap()
        val text = try {
            when (blob[0].toInt() and 0xFF) {
                0x01 -> java.util.zip.InflaterInputStream(
                    java.io.ByteArrayInputStream(blob, 1, blob.size - 1)
                ).bufferedReader(Charsets.UTF_8).use { it.readText() }
                0x00 -> String(blob, 1, blob.size - 1, Charsets.UTF_8)
                else -> String(blob, Charsets.UTF_8)
            }
        } catch (_: Exception) {
            return emptyMap()
        }
        val out = HashMap<String, String>()
        for (line in text.split('\n')) {
            val t1 = line.indexOf('\t')
            if (t1 <= 0) continue
            val t2 = line.indexOf('\t', t1 + 1)
            if (t2 <= t1) continue
            val key = line.substring(0, t2)
            out[key] = line.substring(t2 + 1).replace('\u001f', '\n')
        }
        return out
    }

    private fun decodeDetail(raw: String?, typeLabels: Map<String, String>): String? {
        val value = raw?.takeIf { it.isNotBlank() } ?: return null
        if (!value.startsWith("Z1:")) return normalizeAntennaTypeLabels(value, typeLabels)

        return try {
            val compressed = Base64.decode(value.removePrefix("Z1:"), Base64.DEFAULT)
            InflaterInputStream(ByteArrayInputStream(compressed)).use { input ->
                normalizeAntennaTypeLabels(input.readBytes().toString(Charsets.UTF_8), typeLabels)
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "Radio detail decompression failed", e)
            null
        }
    }

    private fun loadAntennaTypeLabels(db: SQLiteDatabase): Map<String, String> {
        return try {
            db.rawQuery("SELECT tae_id, label FROM ref_type_antenne", emptyArray()).use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow("tae_id")
                val labelIndex = cursor.getColumnIndexOrThrow("label")
                buildMap {
                    while (cursor.moveToNext()) {
                        val label = cursor.getNullableString(labelIndex)?.takeIf { it.isNotBlank() }
                        if (label != null) {
                            put(cursor.getInt(idIndex).toString(), label)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun normalizeAntennaTypeLabels(value: String, typeLabels: Map<String, String>): String {
        if (typeLabels.isEmpty() || "TAE_ID" !in value) return value
        return value
            .replace(Regex("""TAE_ID\s+(\d+):""", RegexOption.IGNORE_CASE)) { match ->
                "${typeLabels[match.groupValues[1]] ?: match.value.removeSuffix(":")}:"
            }
            .replace(Regex("""\s*\[TAE_ID\s+\d+\]""", RegexOption.IGNORE_CASE), "")
    }

    private fun Cursor.getNullableString(index: Int): String? {
        return if (isNull(index)) null else getString(index)
    }

    private fun Cursor.getNullableInt(index: Int): Int? {
        return if (isNull(index)) null else getInt(index)
    }

    private fun Long.coerceToInt(): Int {
        return coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
    }

    private fun shouldUseLiveApiFallback(featureId: String): Boolean {
        if (!RemoteFeatureFlags.isFeatureEnabled(featureId)) return false
        return LiveDatabaseStatus.isInUse(context)
    }

    private suspend fun fetchLiveVisibleMarkers(
        zoom: Double,
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double,
        serviceMask: Int,
        categoryMask: Int
    ): List<RadioMapMarker> {
        return try {
            val south = sanitizeLatitude(latSouth, -90.0)
            val north = sanitizeLatitude(latNorth, 90.0)
            val west = normalizeLongitude(sanitizeLongitude(lonWest, -180.0))
            val east = normalizeLongitude(sanitizeLongitude(lonEast, 180.0))
            val response = LiveSitesClient.api.getRadioMarkersInBox(
                zoom = zoom,
                north = maxOf(south, north),
                south = minOf(south, north),
                east = east,
                west = west,
                serviceMask = serviceMask,
                categoryMask = categoryMask
            )
            if (!response.isSuccessful) return emptyList()
            response.body()?.markers.orEmpty().mapNotNull { it.toRadioMapMarker() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Live radio bbox request failed", e)
            emptyList()
        }
    }

    private suspend fun fetchLiveMarkersForSupport(supportId: String, limit: Int): List<RadioMapMarker> {
        return try {
            val response = LiveSitesClient.api.getRadioMarkersForSupport(
                supportId = supportId.trim().removePrefix("#"),
                limit = limit.coerceAtLeast(1)
            )
            if (!response.isSuccessful) return emptyList()
            response.body()?.markers.orEmpty().mapNotNull { it.toRadioMapMarker() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Live radio support request failed for supportId=$supportId", e)
            emptyList()
        }
    }

    private suspend fun fetchLiveMarkerForSite(stationId: String, supportId: String): RadioMapMarker? {
        return try {
            val response = LiveSitesClient.api.getRadioMarkerForSite(
                stationId = stationId.trim().removePrefix("#"),
                supportId = supportId.trim().removePrefix("#")
            )
            if (!response.isSuccessful) return null
            response.body()?.marker?.toRadioMapMarker()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Live radio site request failed for stationId=$stationId supportId=$supportId", e)
            null
        }
    }

    private suspend fun fetchLiveSearchSites(query: String, limit: Int, exactId: Boolean): List<RadioMapMarker> {
        return try {
            val response = LiveSitesClient.api.searchRadioSites(
                query = query,
                limit = limit.coerceAtLeast(1),
                exactId = exactId
            )
            if (!response.isSuccessful) return emptyList()
            response.body()?.markers.orEmpty().mapNotNull { it.toRadioMapMarker() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "Live radio search failed for query=$query", e)
            emptyList()
        }
    }

    private fun <T> withReadableDatabase(block: (SQLiteDatabase) -> T): T {
        val file = databaseFile()
        val db = getOrOpenCachedDatabase(file)
        return block(db)
    }

    private fun databaseFile(): File {
        val legacy = context.getDatabasePath(RadioDatabaseValidator.DB_NAME)
        if (legacy.isFile) return legacy
        if (DatabaseCountryStore.getActive(context) == DatabaseCountry.FR) {
            val unified = context.getDatabasePath(DatabaseCountry.FR.dbFileName)
            if (unified.isFile) return unified
        }
        return legacy
    }

    private fun hasUnifiedServiceMask(db: SQLiteDatabase): Boolean {
        return runCatching {
            db.rawQuery("PRAGMA table_info(localisation)", null).use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0 && cursor.getString(nameIdx) == "service_mask") {
                        return@use true
                    }
                }
                false
            }
        }.getOrDefault(false)
    }

    private fun queryUnifiedVisibleMarkers(
        db: SQLiteDatabase,
        zoom: Double,
        latNorth: Double,
        lonEast: Double,
        latSouth: Double,
        lonWest: Double,
        serviceMask: Int,
        categoryMask: Int
    ): List<RadioMapMarker> {
        if (categoryMask == 0 || serviceMask == 0) return emptyList()
        val minLat = minOf(latNorth, latSouth)
        val maxLat = maxOf(latNorth, latSouth)
        val minLon = minOf(lonEast, lonWest)
        val maxLon = maxOf(lonEast, lonWest)
        val shiftedMask = serviceMask shl 1
        if (zoom < RAW_MARKER_MIN_ZOOM) {
            val bucketDeg = clusterBucketE6(zoom) / 1_000_000.0
            val svcOr = bitwiseOrSql("(l.service_mask >> 1)", RADIO_SERVICE_MASK_BITS)
            val sysOr = bitwiseOrSql("l.system_mask", RADIO_SYSTEM_MASK_BITS)
            val sql = """
                SELECT
                    CAST(l.latitude / ? AS INTEGER) AS lb,
                    CAST(l.longitude / ? AS INTEGER) AS ob,
                    AVG(l.latitude) AS clat,
                    AVG(l.longitude) AS clon,
                    COUNT(*) AS cnt,
                    $svcOr AS svc,
                    $sysOr AS sys,
                    CASE WHEN COUNT(DISTINCT l.operateur_id) = 1 THEN MIN(o.libelle) ELSE NULL END AS actor
                FROM localisation l
                LEFT JOIN ref_operateur o ON o.id = l.operateur_id
                WHERE l.latitude BETWEEN ? AND ?
                  AND l.longitude BETWEEN ? AND ?
                  AND (l.service_mask & ?) != 0
                  AND (l.service_mask & 1) = 0
                  AND (l.service_mask & ~1) != 0
                GROUP BY lb, ob
                ORDER BY cnt DESC
                LIMIT ?
            """.trimIndent()
            return db.rawQuery(
                sql,
                arrayOf(
                    bucketDeg.toString(),
                    bucketDeg.toString(),
                    minLat.toString(),
                    maxLat.toString(),
                    minLon.toString(),
                    maxLon.toString(),
                    shiftedMask.toString(),
                    MAX_CLUSTER_MARKERS.toString()
                )
            ).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val cnt = c.getInt(4)
                        add(
                            RadioMapMarker(
                                id = "RADIO_CLUSTER_${c.getLong(0)}_${c.getLong(1)}",
                                latitude = c.getDouble(2),
                                longitude = c.getDouble(3),
                                clusterCount = cnt,
                                serviceMask = c.getInt(5),
                                systemMask = c.getInt(6),
                                actorLabel = if (c.isNull(7)) null else c.getString(7),
                                emitterCount = cnt,
                                antennaCount = cnt,
                                minFreqKhz = null,
                                maxFreqKhz = null,
                                detailText = null
                            )
                        )
                    }
                }
            }
        }
        val sql = """
            SELECT
                l.id_anfr,
                COALESCE((SELECT s.id_support FROM support s WHERE s.station_id = l.station_id LIMIT 1), '') AS sup_id,
                l.latitude,
                l.longitude,
                (l.service_mask >> 1) AS svc,
                l.system_mask AS sys,
                COALESCE(a.libelle, o.libelle) AS actor,
                t.adresse,
                1 AS ant_cnt,
                l.azimuts,
                l.azimuts_fh
            FROM localisation l
            LEFT JOIN technique t ON t.station_id = l.station_id
            LEFT JOIN ref_operateur o ON o.id = l.operateur_id
            LEFT JOIN ref_exploitant a ON a.adm_id = t.adm_id
            WHERE l.latitude BETWEEN ? AND ?
              AND l.longitude BETWEEN ? AND ?
              AND (l.service_mask & ?) != 0
              AND (l.service_mask & 1) = 0
              AND (l.service_mask & ~1) != 0
            LIMIT ?
        """.trimIndent()
        return db.rawQuery(
            sql,
            arrayOf(
                minLat.toString(),
                maxLat.toString(),
                minLon.toString(),
                maxLon.toString(),
                shiftedMask.toString(),
                MAX_RAW_MARKERS.toString()
            )
        ).use { it.toUnifiedRadioMarkers() }
    }

    private fun queryUnifiedMarkersForSupport(
        db: SQLiteDatabase,
        supportCandidates: List<String>,
        limit: Int
    ): List<RadioMapMarker> {
        val ph = supportCandidates.joinToString(",") { "?" }
        val sql = """
            SELECT
                l.id_anfr,
                s.id_support,
                l.latitude,
                l.longitude,
                (l.service_mask >> 1) AS svc,
                l.system_mask AS sys,
                COALESCE(a.libelle, o.libelle) AS actor,
                t.adresse,
                (SELECT COUNT(*) FROM antenne an WHERE an.station_id = l.station_id) AS ant_cnt,
                l.azimuts,
                l.azimuts_fh
            FROM support s
            INNER JOIN localisation l ON l.station_id = s.station_id
            LEFT JOIN technique t ON t.station_id = l.station_id
            LEFT JOIN ref_operateur o ON o.id = l.operateur_id
            LEFT JOIN ref_exploitant a ON a.adm_id = t.adm_id
            WHERE s.id_support IN ($ph)
              AND (l.service_mask & 1) = 0
              AND (l.service_mask & ~1) != 0
            ORDER BY l.service_mask, actor
            LIMIT ?
        """.trimIndent()
        return db.rawQuery(
            sql,
            (supportCandidates + limit.coerceAtLeast(1).toString()).toTypedArray()
        ).use { it.toUnifiedRadioMarkers() }
    }

    private fun queryUnifiedMarkerForSite(
        db: SQLiteDatabase,
        stationCandidates: List<String>
    ): RadioMapMarker? {
        val ph = stationCandidates.joinToString(",") { "?" }
        val sql = """
            SELECT
                l.id_anfr,
                COALESCE((SELECT s.id_support FROM support s WHERE s.station_id = l.station_id LIMIT 1), '') AS sup_id,
                l.latitude,
                l.longitude,
                (l.service_mask >> 1) AS svc,
                l.system_mask AS sys,
                COALESCE(a.libelle, o.libelle) AS actor,
                t.adresse,
                (SELECT COUNT(*) FROM antenne an WHERE an.station_id = l.station_id) AS ant_cnt,
                l.azimuts,
                l.azimuts_fh
            FROM localisation l
            LEFT JOIN technique t ON t.station_id = l.station_id
            LEFT JOIN ref_operateur o ON o.id = l.operateur_id
            LEFT JOIN ref_exploitant a ON a.adm_id = t.adm_id
            WHERE l.id_anfr IN ($ph)
              AND (l.service_mask & 1) = 0
              AND (l.service_mask & ~1) != 0
            LIMIT 1
        """.trimIndent()
        return db.rawQuery(sql, stationCandidates.toTypedArray()).use {
            it.toUnifiedRadioMarkers().firstOrNull()
        }
    }

    private fun queryUnifiedSearchSites(
        db: SQLiteDatabase,
        trimmed: String,
        candidates: List<String>,
        limit: Int,
        exactId: Boolean
    ): List<RadioMapMarker> {
        val likeArg = "%$trimmed%"
        val parts = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (candidates.isNotEmpty()) {
            val ph = candidates.joinToString(",") { "?" }
            parts += "l.id_anfr IN ($ph)"
            args.addAll(candidates)
            parts += "EXISTS (SELECT 1 FROM support s WHERE s.station_id = l.station_id AND s.id_support IN ($ph))"
            args.addAll(candidates)
        }
        parts += "l.id_anfr LIKE ?"
        args.add(likeArg)
        parts += "EXISTS (SELECT 1 FROM support s WHERE s.station_id = l.station_id AND s.id_support LIKE ?)"
        args.add(likeArg)
        if (!exactId) {
            parts += "COALESCE(a.libelle, o.libelle, '') LIKE ?"
            args.add(likeArg)
            parts += "COALESCE(t.adresse, '') LIKE ?"
            args.add(likeArg)
        }
        val orderBy = if (exactId && candidates.isNotEmpty()) {
            val ph = candidates.joinToString(",") { "?" }
            args.addAll(candidates)
            args.addAll(candidates)
            "(l.id_anfr IN ($ph) OR EXISTS (SELECT 1 FROM support s WHERE s.station_id = l.station_id AND s.id_support IN ($ph))) DESC, ant_cnt DESC, l.id_anfr"
        } else {
            "ant_cnt DESC, l.id_anfr"
        }
        args.add(limit.coerceAtLeast(1).toString())
        val sql = """
            SELECT
                l.id_anfr,
                COALESCE((SELECT s.id_support FROM support s WHERE s.station_id = l.station_id LIMIT 1), '') AS sup_id,
                l.latitude,
                l.longitude,
                (l.service_mask >> 1) AS svc,
                l.system_mask AS sys,
                COALESCE(a.libelle, o.libelle) AS actor,
                t.adresse,
                (SELECT COUNT(*) FROM antenne an WHERE an.station_id = l.station_id) AS ant_cnt,
                l.azimuts,
                l.azimuts_fh
            FROM localisation l
            LEFT JOIN technique t ON t.station_id = l.station_id
            LEFT JOIN ref_operateur o ON o.id = l.operateur_id
            LEFT JOIN ref_exploitant a ON a.adm_id = t.adm_id
            WHERE (l.service_mask & 1) = 0
              AND (l.service_mask & ~1) != 0
              AND (${parts.joinToString(" OR ")})
            ORDER BY $orderBy
            LIMIT ?
        """.trimIndent()
        return db.rawQuery(sql, args.toTypedArray()).use { it.toUnifiedRadioMarkers() }
    }

    private fun Cursor.toUnifiedRadioMarkers(): List<RadioMapMarker> {
        return buildList {
            while (moveToNext()) {
                val sta = getString(0) ?: continue
                val sup = if (isNull(1)) "" else (getString(1) ?: "")
                val actor = if (isNull(6)) null else getString(6)
                val addr = if (isNull(7)) null else getString(7)
                val antCnt = if (isNull(8)) 1 else getInt(8).coerceAtLeast(1)
                val azRaw = if (columnCount > 9 && !isNull(9)) getString(9) else null
                val azFhRaw = if (columnCount > 10 && !isNull(10)) getString(10) else null
                fun formatAzimuthLine(label: String, raw: String?): String? = raw
                    ?.split(",")
                    ?.mapNotNull { it.trim().toFloatOrNull() }
                    ?.filter { it in 0f..360f }
                    ?.distinct()
                    ?.takeIf { it.isNotEmpty() }
                    ?.joinToString("; ") { az ->
                        val formatted = if (az % 1f == 0f) az.toInt().toString() else az.toString()
                        "$formatted°"
                    }
                    ?.let { "$label: $it" }
                val detail = listOfNotNull(
                    actor,
                    addr?.takeIf { it.isNotBlank() },
                    formatAzimuthLine("Antennes", azRaw),
                    formatAzimuthLine("AzimutsFH", azFhRaw)
                ).joinToString("\n").ifBlank { null }
                add(
                    RadioMapMarker(
                        id = "RADIO_${sta}_$sup",
                        latitude = getDouble(2),
                        longitude = getDouble(3),
                        clusterCount = 1,
                        serviceMask = getInt(4),
                        systemMask = getInt(5),
                        actorLabel = actor,
                        emitterCount = 1,
                        antennaCount = antCnt,
                        minFreqKhz = null,
                        maxFreqKhz = null,
                        detailText = detail,
                        stationId = sta,
                        supportId = sup
                    )
                )
            }
        }
    }

    private companion object {
        private val dbLock = Any()
        private var cachedDb: SQLiteDatabase? = null
        private var cachedPath: String? = null
        private var cachedSignature: Long = -1L

        private fun getOrOpenCachedDatabase(file: File): SQLiteDatabase {
            val signature = file.lastModified() xor (file.length() shl 1)
            val path = file.absolutePath
            synchronized(dbLock) {
                val existing = cachedDb
                if (existing != null && existing.isOpen && cachedPath == path && cachedSignature == signature) {
                    return existing
                }
                runCatching { existing?.close() }
                if (file.name == RadioDatabaseValidator.DB_NAME) {
                    ensureSupIdIndex(path)
                }
                val finalSignature = file.lastModified() xor (file.length() shl 1)
                val opened = SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY)
                cachedDb = opened
                cachedPath = path
                cachedSignature = finalSignature
                return opened
            }
        }

        private fun ensureSupIdIndex(path: String) {
            runCatching {
                val hasIndex = SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY).use { ro ->
                    ro.rawQuery(
                        "SELECT 1 FROM sqlite_master WHERE type = 'index' AND name = 'idx_non_mobile_site_sup_id' LIMIT 1",
                        null
                    ).use { it.moveToFirst() }
                }
                if (!hasIndex) {
                    SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READWRITE).use { rw ->
                        rw.execSQL("CREATE INDEX IF NOT EXISTS idx_non_mobile_site_sup_id ON non_mobile_site(sup_id)")
                    }
                }
            }
        }
        const val TAG = "GeoTowerRadioDb"
        const val RAW_MARKER_MIN_ZOOM = 13.0
        const val MAX_RAW_MARKERS = 4500
        const val MAX_CLUSTER_MARKERS = 1800
        const val MAX_SUPPORT_MARKERS = 40

        private val RADIO_SERVICE_MASK_BITS = listOf(
            RadioServiceMasks.BROADCAST,
            RadioServiceMasks.PRIVATE,
            RadioServiceMasks.RAIL,
            RadioServiceMasks.TRANSPORT,
            RadioServiceMasks.FH,
            RadioServiceMasks.SATELLITE,
            RadioServiceMasks.RADAR,
            RadioServiceMasks.OTHER
        )

        private val RADIO_SYSTEM_MASK_BITS = listOf(
            RadioSystemMasks.FM,
            RadioSystemMasks.DVB_T,
            RadioSystemMasks.DAB,
            RadioSystemMasks.AM,
            RadioSystemMasks.FH,
            RadioSystemMasks.GSM_R,
            RadioSystemMasks.PMR,
            RadioSystemMasks.TETRA,
            RadioSystemMasks.POCSAG,
            RadioSystemMasks.COM_TER,
            RadioSystemMasks.COM_MAR,
            RadioSystemMasks.AIS,
            RadioSystemMasks.SAT,
            RadioSystemMasks.RADAR,
            RadioSystemMasks.BLR,
            RadioSystemMasks.LTE_PRIVATE,
            RadioSystemMasks.BROADCAST_5G,
            RadioSystemMasks.METEO_RS,
            RadioSystemMasks.TELEMETRY,
            RadioSystemMasks.OTHER
        )

        private val PUBLIC_MOBILE_OPERATOR_MARKERS = listOf(
            "BOUYGUES",
            "ORANGE",
            "SFR",
            "SOCIETE FRANCAISE DU RADIOTELEPHONE",
            "FREE MOBILE",
            "FREE CARAIB",
            "DIGICEL",
            "OUTREMER",
            "SRR",
            "ZEOP",
            "MAORE",
            "DAUPHIN",
            "TELCO OI",
            "VITI",
            "PMT",
            "VODAFONE",
            "SPM TELECOM",
            "ONATI",
            "GLOBALTEL",
            "UTS CARAIBE",
            "OPT"
        )
    }
}
