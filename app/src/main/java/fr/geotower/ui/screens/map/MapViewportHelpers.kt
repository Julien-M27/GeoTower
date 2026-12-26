package fr.geotower.ui.screens.map

import android.content.SharedPreferences
import android.graphics.Point
import android.view.MotionEvent
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.isDeclaredActive
import fr.geotower.data.models.physicalSiteKey
import fr.geotower.utils.AppConfig
import fr.geotower.utils.CanadaAdminAreas
import fr.geotower.utils.FrenchAdminAreas
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private const val MOUSE_WHEEL_ZOOM_STEP = 1.0
private const val MOUSE_WHEEL_ZOOM_ANIMATION_MS = 80L
private const val WEB_MERCATOR_WORLD_TILE_SIZE_PX = 256.0
private const val MAP_RELOAD_MIN_ZOOM_DELTA = 0.08
private const val MAP_RELOAD_MIN_VIEWPORT_SHIFT_RATIO = 0.10

internal data class DeclaredSiteStats(
    val activeCount: Int,
    val totalCount: Int
)

internal data class MapViewportSnapshot(
    val zoom: Double,
    val latNorth: Double,
    val lonEast: Double,
    val latSouth: Double,
    val lonWest: Double,
    val centerLat: Double,
    val centerLon: Double
)

internal data class SearchAreaBounds(
    val latNorth: Double,
    val lonEast: Double,
    val latSouth: Double,
    val lonWest: Double
)

internal fun declaredSiteStats(antennas: List<LocalisationEntity>): DeclaredSiteStats {
    val siteGroups = antennas
        .asSequence()
        .filter { !it.idAnfr.startsWith("CLUSTER_") }
        .groupBy { it.physicalSiteKey() }

    return DeclaredSiteStats(
        activeCount = siteGroups.values.count { siteAntennas -> siteAntennas.any { it.isDeclaredActive() } },
        totalCount = siteGroups.size
    )
}

internal fun hasSavedMapPosition(prefs: SharedPreferences): Boolean {
    if (!prefs.contains("last_map_lat") || !prefs.contains("last_map_lon") || !prefs.contains("last_map_zoom")) {
        return false
    }

    val lat = prefs.getFloat("last_map_lat", Float.NaN).toDouble()
    val lon = prefs.getFloat("last_map_lon", Float.NaN).toDouble()
    val zoom = prefs.getFloat("last_map_zoom", Float.NaN).toDouble()

    return lat in -90.0..90.0 &&
        lon in -180.0..180.0 &&
        zoom in 0.0..25.0
}

/**
 * Niveau de zoom du recentrage sur la position : réglable dans Réglages > Cartographie.
 */
internal fun preferredLocationZoom(): Double = AppConfig.mapLocationZoom.intValue
    .coerceIn(AppConfig.MIN_MAP_LOCATION_ZOOM, AppConfig.MAX_MAP_LOCATION_ZOOM)
    .toDouble()

internal fun MapView.enableMouseWheelZoom(onUserZoom: () -> Unit = {}) {
    setOnGenericMotionListener { _, event ->
        if (event.action != MotionEvent.ACTION_SCROLL) return@setOnGenericMotionListener false

        val scrollY = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
        if (scrollY == 0f) return@setOnGenericMotionListener false

        onUserZoom()

        val zoomDirection = if (scrollY > 0f) 1.0 else -1.0
        val targetZoom = (zoomLevelDouble + zoomDirection * MOUSE_WHEEL_ZOOM_STEP)
            .coerceIn(minZoomLevel, maxZoomLevel)

        controller.stopAnimation(false)
        controller.zoomToFixing(
            targetZoom,
            event.x.roundToInt(),
            event.y.roundToInt(),
            MOUSE_WHEEL_ZOOM_ANIMATION_MS
        )
        true
    }
}

internal fun MapView.applyWorldMapBounds() {
    if (isHorizontalMapRepetitionEnabled()) setHorizontalMapRepetitionEnabled(false)
    if (isVerticalMapRepetitionEnabled()) setVerticalMapRepetitionEnabled(false)

    val tileSystem = MapView.getTileSystem()
    setScrollableAreaLimitLatitude(tileSystem.maxLatitude, tileSystem.minLatitude, 0)
    setScrollableAreaLimitLongitude(tileSystem.minLongitude, tileSystem.maxLongitude, 0)

    val mapWidthPx = width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
    val mapHeightPx = height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
    val minZoom = log2((maxOf(mapWidthPx, mapHeightPx).toDouble() / WEB_MERCATOR_WORLD_TILE_SIZE_PX).coerceAtLeast(1.0))
    setMinZoomLevel(minZoom)
    if (zoomLevelDouble < minZoom) {
        controller.stopAnimation(false)
        controller.setZoom(minZoom)
    }
}

/** Écart signé le plus court entre deux caps, ramené dans ]-180°, 180°]. */
internal fun shortestAngleDelta(from: Float, to: Float): Float {
    var delta = (to - from) % 360f
    if (delta <= -180f) delta += 360f
    else if (delta > 180f) delta -= 360f
    return delta
}

/** Orientation ramenée dans [0°, 360°[, pour ne pas laisser filer l'angle au fil des gestes. */
internal fun normalizeMapOrientation(degrees: Float): Float {
    val normalized = degrees % 360f
    return if (normalized < 0f) normalized + 360f else normalized
}

/**
 * Tourne la carte sans passer par `mapOrientation = x` qui déclenche `requestLayout()`.
 */
internal fun MapView.applyOrientation(degrees: Float) {
    setMapOrientation(degrees, false)
    if (childCount > 0) requestLayout()
    invalidate()
}

/** Angle auquel un cap géographique apparaît à l'écran, carte tournée comprise. */
internal fun MapView.screenAngleOf(bearingDegrees: Float): Float = bearingDegrees + mapOrientation

/** Passe un point de la projection osmdroid aux coordonnées écran réellement affichées. */
internal fun MapView.projectedPointToScreen(point: Point) {
    val orientation = mapOrientation
    if (orientation % 360f == 0f) return
    val centerX = width / 2f
    val centerY = height / 2f
    val radians = Math.toRadians(orientation.toDouble())
    val cosAngle = cos(radians).toFloat()
    val sinAngle = sin(radians).toFloat()
    val dx = point.x - centerX
    val dy = point.y - centerY
    point.x = (centerX + dx * cosAngle - dy * sinAngle).roundToInt()
    point.y = (centerY + dx * sinAngle + dy * cosAngle).roundToInt()
}

internal fun MapView.visibleLongitudeBounds(): Pair<Double, Double> {
    val worldWidthPx = WEB_MERCATOR_WORLD_TILE_SIZE_PX * 2.0.pow(zoomLevelDouble)
    return if (width > 0 && width.toDouble() >= worldWidthPx) {
        -180.0 to 180.0
    } else {
        boundingBox.lonWest to boundingBox.lonEast
    }
}

internal fun MapView.visibleViewportSnapshot(): MapViewportSnapshot {
    val box = boundingBox
    val (lonWest, lonEast) = visibleLongitudeBounds()
    return MapViewportSnapshot(
        zoom = zoomLevelDouble,
        latNorth = box.latNorth,
        lonEast = lonEast,
        latSouth = box.latSouth,
        lonWest = lonWest,
        centerLat = mapCenter.latitude,
        centerLon = mapCenter.longitude
    )
}

internal fun longitudeDeltaDegrees(a: Double, b: Double): Double {
    return abs(((a - b + 540.0) % 360.0) - 180.0)
}

internal fun longitudeSpanDegrees(lonEast: Double, lonWest: Double): Double {
    val rawSpan = lonEast - lonWest
    return if (rawSpan < 0.0) rawSpan + 360.0 else rawSpan
}

internal fun MapViewportSnapshot.isCloseTo(other: MapViewportSnapshot): Boolean {
    if (abs(zoom - other.zoom) >= MAP_RELOAD_MIN_ZOOM_DELTA) return false

    val latSpan = abs(latNorth - latSouth).coerceAtLeast(0.001)
    val lonSpan = longitudeSpanDegrees(lonEast, lonWest).coerceAtLeast(0.001)
    val maxLatShift = latSpan * MAP_RELOAD_MIN_VIEWPORT_SHIFT_RATIO
    val maxLonShift = lonSpan * MAP_RELOAD_MIN_VIEWPORT_SHIFT_RATIO

    return abs(centerLat - other.centerLat) < maxLatShift &&
        longitudeDeltaDegrees(centerLon, other.centerLon) < maxLonShift
}

internal fun MapView.loadVisibleAntennas(viewModel: MapViewModel) {
    val snapshot = visibleViewportSnapshot()
    viewModel.loadAntennasInBox(
        snapshot.zoom,
        snapshot.latNorth,
        snapshot.lonEast,
        snapshot.latSouth,
        snapshot.lonWest
    )
}

internal fun MapView.loadVisibleSignalQuestCoverage(viewModel: MapViewModel, enabled: Boolean) {
    if (!enabled) {
        viewModel.clearSignalQuestCoveragePoints()
        return
    }

    val snapshot = visibleViewportSnapshot()
    viewModel.loadSignalQuestCoveragePointsInBox(
        snapshot.zoom,
        snapshot.latNorth,
        snapshot.lonEast,
        snapshot.latSouth,
        snapshot.lonWest
    )
}

internal fun MapView.clearCityFilterAndReloadVisible(viewModel: MapViewModel) {
    val box = boundingBox
    val (lonWest, lonEast) = visibleLongitudeBounds()
    viewModel.clearCityFilterAndReload(zoomLevelDouble, box.latNorth, lonEast, box.latSouth, lonWest)
}

internal fun encodeGeoPointPolygons(polygons: List<List<GeoPoint>>?): String? {
    return polygons?.takeIf { it.isNotEmpty() }?.joinToString("|") { polygon ->
        polygon.joinToString(";") { point -> "${point.latitude},${point.longitude}" }
    }
}

internal fun decodeGeoPointPolygons(encoded: String?): List<List<GeoPoint>>? {
    if (encoded.isNullOrBlank()) return null
    return encoded.split("|")
        .mapNotNull { polygonText ->
            val points = polygonText.split(";").mapNotNull { pointText ->
                val parts = pointText.split(",", limit = 2)
                val latitude = parts.getOrNull(0)?.toDoubleOrNull()
                val longitude = parts.getOrNull(1)?.toDoubleOrNull()
                if (latitude != null && longitude != null) GeoPoint(latitude, longitude) else null
            }
            points.takeIf { it.isNotEmpty() }
        }
        .takeIf { it.isNotEmpty() }
}

internal fun encodeSearchAreaBounds(bounds: SearchAreaBounds?): String? {
    return bounds?.let { "${it.latNorth},${it.lonEast},${it.latSouth},${it.lonWest}" }
}

internal fun decodeSearchAreaBounds(encoded: String?): SearchAreaBounds? {
    if (encoded.isNullOrBlank()) return null
    val parts = encoded.split(",", limit = 4)
    if (parts.size != 4) return null

    val latNorth = parts[0].toDoubleOrNull()
    val lonEast = parts[1].toDoubleOrNull()
    val latSouth = parts[2].toDoubleOrNull()
    val lonWest = parts[3].toDoubleOrNull()

    return if (latNorth != null && lonEast != null && latSouth != null && lonWest != null) {
        SearchAreaBounds(latNorth, lonEast, latSouth, lonWest)
    } else {
        null
    }
}

/** `D:35`, `R:53`, `P:QC` — le nom et les zones couvertes se relisent dans [FrenchAdminAreas] / [CanadaAdminAreas]. */
internal fun encodeAdminArea(area: FrenchAdminAreas.Area): String {
    val kind = when (area.kind) {
        FrenchAdminAreas.Kind.REGION -> "R"
        FrenchAdminAreas.Kind.PROVINCE -> "P"
        FrenchAdminAreas.Kind.DEPARTMENT -> "D"
    }
    return "$kind:${area.code}"
}

internal fun decodeAdminArea(encoded: String?): FrenchAdminAreas.Area? {
    if (encoded.isNullOrBlank()) return null
    val parts = encoded.split(":", limit = 2)
    if (parts.size != 2) return null

    return when (parts[0]) {
        "P" -> CanadaAdminAreas.match("province:${parts[1]}")
        "R" -> FrenchAdminAreas.match("region:${parts[1]}")
        else -> FrenchAdminAreas.match("dept:${parts[1]}")
    }
}

internal fun encodeBooleanList(values: List<Boolean>): String? {
    return values.takeIf { it.isNotEmpty() }
        ?.joinToString(",") { value -> if (value) "1" else "0" }
}

internal fun decodeBooleanList(encoded: String?): List<Boolean> {
    if (encoded.isNullOrBlank()) return emptyList()
    return encoded.split(",").map { value -> value == "1" }
}
