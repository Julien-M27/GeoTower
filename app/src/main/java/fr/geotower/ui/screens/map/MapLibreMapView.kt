package fr.geotower.ui.screens.map

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.graphics.Bitmap
import androidx.compose.ui.graphics.nativeCanvas
import android.graphics.Canvas
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import fr.geotower.data.db.AppDatabase
import fr.geotower.data.hidden.HiddenSitesStore
import fr.geotower.data.models.FhLinkItem
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.RadioMapMarker
import fr.geotower.data.models.SiteHsEntity
import fr.geotower.data.models.physicalSiteKey
import fr.geotower.data.trip.TripPlan
import fr.geotower.data.trip.TripRouteProgress
import fr.geotower.data.trip.remainingLegPoints
import fr.geotower.data.trip.tripBoundingBox
import fr.geotower.data.trip.tripDirectionArrows
import fr.geotower.data.trip.tripFlowTrack
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger
import fr.geotower.utils.MapClusterStrengthProfile
import fr.geotower.utils.MapUtils
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.PowerProfile
import fr.geotower.utils.zbPotentialOutages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.roundToInt

private const val ANTENNAS_SOURCE_ID = "geotower-antennas-source"
private const val ANTENNAS_AZIMUTHS_LAYER_ID = "geotower-antennas-azimuths-layer"
private const val ANTENNAS_LAYER_ID = "geotower-antennas-layer"
private const val CLUSTERS_LAYER_ID = "geotower-clusters-layer"
private const val RADIO_MARKERS_SOURCE_ID = "geotower-radio-markers-source"
private const val RADIO_AZIMUTHS_3D_LAYER_ID = "geotower-radio-azimuths-3d-layer"
private const val RADIO_MARKERS_LAYER_ID = "geotower-radio-markers-layer"
private const val RADIO_AZIMUTHS_RAYS_SOURCE_ID = "geotower-radio-azimuths-rays-source"
private const val RADIO_AZIMUTHS_RAYS_OUTLINE_LAYER_ID = "geotower-radio-azimuths-rays-outline-layer"
private const val RADIO_AZIMUTHS_RAYS_LAYER_ID = "geotower-radio-azimuths-rays-layer"
private const val RADIO_AZIMUTHS_BRIDGE_SOURCE_ID = "geotower-radio-azimuths-bridge-source"
private const val RADIO_AZIMUTHS_BRIDGE_LAYER_ID = "geotower-radio-azimuths-bridge-layer"
private const val RADIO_AZIMUTHS_DOTS_SOURCE_ID = "geotower-radio-azimuths-dots-source"
private const val RADIO_AZIMUTHS_DOTS_LAYER_ID = "geotower-radio-azimuths-dots-layer"
private const val RADIO_MAPLIBRE_MARKER_LIMIT = 4500
private data class Map3dAntennaUpdate(
    val collection: FeatureCollection,
    val imagesToAdd: Map<String, Bitmap>,
    val newSitesMap: Map<String, LocalisationEntity>,
    val zoomedOutRaysCol: FeatureCollection,
    val zoomedOutDotsCol: FeatureCollection,
    val zoomedOutRaysJson: String? = null,
    val zoomedOutDotsJson: String? = null,
    val circleRadiusPx: Float = 0f
)

private const val FH_LINKS_SOURCE_ID = "geotower-fh-links-source"
private const val FH_LINKS_LAYER_ID = "geotower-fh-links-layer"
private const val SIGNALQUEST_COVERAGE_SOURCE_ID = "geotower-sq-coverage-source"
private const val SIGNALQUEST_COVERAGE_LAYER_ID = "geotower-sq-coverage-layer"
private const val SPEEDTESTS_SOURCE_ID = "geotower-speedtests-source"
private const val SPEEDTESTS_LAYER_ID = "geotower-speedtests-layer"
private const val SITE_PHOTOS_SOURCE_ID = "geotower-site-photos-source"
private const val SITE_PHOTOS_LAYER_ID = "geotower-site-photos-layer"
private const val ZOOMED_OUT_AZIMUTH_RAYS_SOURCE_ID = "geotower-zoomed-out-az-rays-source"
private const val ZOOMED_OUT_AZIMUTH_RAYS_LAYER_ID = "geotower-zoomed-out-az-rays-layer"
private const val ZOOMED_OUT_AZIMUTH_DOTS_SOURCE_ID = "geotower-zoomed-out-az-dots-source"
private const val ZOOMED_OUT_AZIMUTH_DOTS_LAYER_ID = "geotower-zoomed-out-az-dots-layer"
private const val MEASURE_LINES_SOURCE_ID = "geotower-measure-lines-source"
private const val MEASURE_LINES_LAYER_ID = "geotower-measure-lines-layer"
private const val MEASURE_POINTS_SOURCE_ID = "geotower-measure-points-source"
private const val MEASURE_POINTS_LAYER_ID = "geotower-measure-points-layer"
private const val MEASURE_LABELS_SOURCE_ID = "geotower-measure-labels-source"
private const val MEASURE_LABELS_LAYER_ID = "geotower-measure-labels-layer"
private const val MEASURE_POINT_ICON_ID = "geotower-measure-point-icon"
private const val MEASURE_ANCHOR_ICON_ID = "geotower-measure-anchor-icon"
private const val USER_LOCATION_SOURCE_ID = "geotower-user-location-source"
private const val USER_ARROW_LAYER_ID = "geotower-user-arrow-layer"
private const val USER_ARROW_ICON_ID = "geotower-user-arrow-icon"
private const val MINI_USER_PATH_SOURCE_ID = "geotower-mini-user-path-source"
private const val MINI_USER_PATH_CASING_LAYER_ID = "geotower-mini-user-path-casing-layer"
private const val MINI_USER_PATH_LAYER_ID = "geotower-mini-user-path-layer"
private const val MINI_USER_DOT_OUTER_LAYER_ID = "geotower-mini-user-dot-outer-layer"
private const val MINI_USER_DOT_INNER_LAYER_ID = "geotower-mini-user-dot-inner-layer"
private const val SEARCH_MASK_SOURCE_ID = "geotower-search-mask-source"
private const val SEARCH_MASK_LAYER_ID = "geotower-search-mask-layer"
private const val SEARCH_OUTLINE_SOURCE_ID = "geotower-search-outline-source"
private const val SEARCH_OUTLINE_LAYER_ID = "geotower-search-outline-layer"
private const val FOCUS_WAVE_SOURCE_ID = "geotower-focus-wave-source"
private const val FOCUS_WAVE_GLOW_LAYER_ID = "geotower-focus-wave-glow-layer"
private const val FOCUS_WAVE_OUTLINE_LAYER_ID = "geotower-focus-wave-outline-layer"
private const val FOCUS_WAVE_STROKE_LAYER_ID = "geotower-focus-wave-stroke-layer"
private const val FOCUS_WAVE_RIM_LAYER_ID = "geotower-focus-wave-rim-layer"

private const val FOCUS_WAVE_COUNT = 5
private const val FOCUS_WAVE_TOTAL_DURATION_MS = 6600L
private const val FOCUS_WAVE_DURATION_MS = 3200L
private const val FOCUS_WAVE_INTERVAL_MS = 850L
private const val FOCUS_WAVE_FADE_OUT_START_MS = 5600L
private const val FOCUS_WAVE_SEGMENTS = 64
private const val FOCUS_WAVE_BASE_DP_2D = 21.0
private const val FOCUS_WAVE_MAX_EXPAND_DP_2D = 68.0
private const val FOCUS_WAVE_BASE_DP_3D = 10.0
private const val FOCUS_WAVE_MAX_EXPAND_DP_3D = 78.0

private const val TRIP_ROUTE_SOURCE_ID = "geotower-trip-route-source"
private const val TRIP_ROUTE_CASING_LAYER_ID = "geotower-trip-route-casing-layer"
private const val TRIP_ROUTE_LAYER_ID = "geotower-trip-route-layer"
private const val TRIP_ROUTE_DASHED_LAYER_ID = "geotower-trip-route-dashed-layer"

private const val TRIP_APPROACH_SOURCE_ID = "geotower-trip-approach-source"
private const val TRIP_APPROACH_CASING_LAYER_ID = "geotower-trip-approach-casing-layer"
private const val TRIP_APPROACH_LAYER_ID = "geotower-trip-approach-layer"
private const val TRIP_APPROACH_DASHED_LAYER_ID = "geotower-trip-approach-dashed-layer"

private const val TRIP_ARROWS_SOURCE_ID = "geotower-trip-arrows-source"
private const val TRIP_ARROWS_LAYER_ID = "geotower-trip-arrows-layer"

private const val TRIP_STEPS_SOURCE_ID = "geotower-trip-steps-source"
private const val TRIP_STEPS_LAYER_ID = "geotower-trip-steps-layer"

private data class TripRenderData(
    val approachCollection: FeatureCollection,
    val routeCollection: FeatureCollection,
    val arrowsCollection: FeatureCollection,
    val stepsCollection: FeatureCollection,
    val stepImages: Map<String, Bitmap>
)

private const val CROPPED_MARKER_CACHE_MAX_KB = 8 * 1024
private const val PYLON_MARKER_CACHE_MAX_KB = 12 * 1024
private const val RADIO_MARKER_CACHE_MAX_KB = 4 * 1024

private val croppedMarkerCache = object : android.util.LruCache<String, Bitmap>(CROPPED_MARKER_CACHE_MAX_KB) {
    override fun sizeOf(key: String, value: Bitmap): Int =
        (value.allocationByteCount / 1024).coerceAtLeast(1)
}
private val pylonMarkerCache = object : android.util.LruCache<String, Bitmap>(PYLON_MARKER_CACHE_MAX_KB) {
    override fun sizeOf(key: String, value: Bitmap): Int =
        (value.allocationByteCount / 1024).coerceAtLeast(1)
}
private val radioMarkerCache = object : android.util.LruCache<String, Bitmap>(RADIO_MARKER_CACHE_MAX_KB) {
    override fun sizeOf(key: String, value: Bitmap): Int =
        (value.allocationByteCount / 1024).coerceAtLeast(1)
}
private val pylonCircleRadiusCache = android.util.LruCache<String, Float>(500)

internal fun clearMapLibreMemoryCaches() {
    croppedMarkerCache.evictAll()
    pylonMarkerCache.evictAll()
    radioMarkerCache.evictAll()
    pylonCircleRadiusCache.evictAll()
}

private fun cropRadioMarkerCircle(bitmap: Bitmap): Bitmap {
    // MapUtils.createRadioMarkerIcon dessine un disque de rayon 45/230 centré dans un carré transparent
    // (105dp * density). Rogner ce surplus réduit fortement l'empreinte GPU/atlas dans MapLibre.
    val scale = bitmap.width / 230f
    val radiusPx = ((45f + 6f) * scale).toInt() + 1
    val centerPx = bitmap.width / 2
    val left = (centerPx - radiusPx).coerceAtLeast(0)
    val top = (centerPx - radiusPx).coerceAtLeast(0)
    val cropSize = (radiusPx * 2).coerceAtMost(minOf(bitmap.width - left, bitmap.height - top))
    if (cropSize <= 0 || cropSize >= bitmap.width) return bitmap
    return Bitmap.createBitmap(bitmap, left, top, cropSize, cropSize)
}

private fun radioSupportGroupKey(marker: RadioMapMarker): String {
    return marker.supportId
        .takeIf { it.isNotBlank() }
        ?.let { "support:$it" }
        ?: "location:${mapLocationKey(marker.latitude, marker.longitude)}"
}

private fun aggregateRadioSupportMarkers(group: List<RadioMapMarker>): RadioMapMarker {
    val primary = group.maxWithOrNull(
        compareBy<RadioMapMarker> { it.emitterCount }
            .thenBy { it.antennaCount }
    ) ?: group.first()
    val actorLabels = group.mapNotNull { it.actorLabel?.takeIf { label -> label.isNotBlank() } }.distinct()
    return primary.copy(
        id = "RADIO_SUPPORT_${primary.supportId.ifBlank { mapLocationKey(primary.latitude, primary.longitude) }}",
        serviceMask = group.fold(0) { acc, marker -> acc or marker.serviceMask },
        systemMask = group.fold(0) { acc, marker -> acc or marker.systemMask },
        actorLabel = actorLabels.singleOrNull(),
        emitterCount = group.sumOf { it.emitterCount },
        antennaCount = group.sumOf { it.antennaCount },
        minFreqKhz = group.mapNotNull { it.minFreqKhz }.minOrNull(),
        maxFreqKhz = group.mapNotNull { it.maxFreqKhz }.maxOrNull(),
        clusterCount = 1,
        detailText = null
    )
}

private fun colorIntToHex(colorInt: Int): String =
    String.format(java.util.Locale.US, "#%06X", 0xFFFFFF and colorInt)

private data class RadioMapLibreUpdate(
    val markersCollection: FeatureCollection,
    val raysCollection: FeatureCollection,
    val dotsCollection: FeatureCollection,
    val imagesToAdd: Map<String, Bitmap>,
    val markersById: Map<String, RadioMapMarker>,
    val bridgeCollection: FeatureCollection = FeatureCollection.fromFeatures(emptyArray())
)

/**
 * Trie les clés d'opérateurs pour un azimut en priorisant l'opérateur par défaut de l'utilisateur.
 */
private fun buildFocusWaveCollection(
    centerLat: Double,
    centerLon: Double,
    baseRadiusMeters: Double,
    maxExpandMeters: Double,
    elapsedMs: Long,
    colorHex: String
): FeatureCollection {
    val features = ArrayList<Feature>(FOCUS_WAVE_COUNT + 1)
    val globalFadeOut = if (elapsedMs > FOCUS_WAVE_FADE_OUT_START_MS) {
        ((FOCUS_WAVE_TOTAL_DURATION_MS - elapsedMs).toFloat() /
            (FOCUS_WAVE_TOTAL_DURATION_MS - FOCUS_WAVE_FADE_OUT_START_MS)).coerceIn(0f, 1f)
    } else {
        1f
    }

    for (i in 0 until FOCUS_WAVE_COUNT) {
        val waveStart = i * FOCUS_WAVE_INTERVAL_MS
        val waveElapsed = elapsedMs - waveStart
        if (waveElapsed in 0L..FOCUS_WAVE_DURATION_MS) {
            val progress = waveElapsed.toFloat() / FOCUS_WAVE_DURATION_MS
            val ease = kotlin.math.sin(progress * (Math.PI / 2.0)).toFloat()
            val radiusMeters = baseRadiusMeters + ease * maxExpandMeters
            val alphaFraction = (1f - ease) * globalFadeOut

            val strokeWidth = (3.5f - ease * 1.8f).coerceAtLeast(1.4f)
            val glowWidth = strokeWidth + 4f
            val outlineWidth = strokeWidth + 2f

            val feature = Feature.fromGeometry(
                buildGeoCircleLineString(centerLat, centerLon, radiusMeters, FOCUS_WAVE_SEGMENTS)
            )
            feature.addStringProperty("kind", "wave")
            feature.addStringProperty("color", colorHex)
            feature.addNumberProperty("glowWidth", glowWidth)
            feature.addNumberProperty("outlineWidth", outlineWidth)
            feature.addNumberProperty("strokeWidth", strokeWidth)
            feature.addNumberProperty("glowOpacity", (alphaFraction * (75f / 255f)).coerceIn(0f, 1f))
            feature.addNumberProperty("outlineOpacity", (alphaFraction * (140f / 255f)).coerceIn(0f, 1f))
            feature.addNumberProperty("strokeOpacity", (alphaFraction * (230f / 255f)).coerceIn(0f, 1f))
            features.add(feature)
        }
    }

    val rimPulse = (0.5f + 0.5f * kotlin.math.sin(elapsedMs / 380.0).toFloat()) * globalFadeOut
    val rimOpacity = (rimPulse * (160f / 255f)).coerceIn(0f, 1f)
    if (rimOpacity > 0.01f) {
        val rimFeature = Feature.fromGeometry(
            buildGeoCircleLineString(centerLat, centerLon, baseRadiusMeters, FOCUS_WAVE_SEGMENTS)
        )
        rimFeature.addStringProperty("kind", "rim")
        rimFeature.addStringProperty("color", colorHex)
        rimFeature.addNumberProperty("strokeWidth", 2.5f)
        rimFeature.addNumberProperty("strokeOpacity", rimOpacity)
        features.add(rimFeature)
    }

    return FeatureCollection.fromFeatures(features)
}

private fun buildGeoCircleLineString(
    centerLat: Double,
    centerLon: Double,
    radiusMeters: Double,
    segments: Int = 64
): LineString {
    val latRadians = Math.toRadians(centerLat)
    val metersPerDegLat = 111_320.0
    val metersPerDegLon = (111_320.0 * kotlin.math.cos(latRadians)).coerceAtLeast(1.0)
    val dLat = radiusMeters / metersPerDegLat
    val dLon = radiusMeters / metersPerDegLon
    val points = ArrayList<Point>(segments + 1)
    for (i in 0..segments) {
        val angle = (2.0 * Math.PI * i) / segments
        val lat = centerLat + dLat * kotlin.math.sin(angle)
        val lon = centerLon + dLon * kotlin.math.cos(angle)
        points.add(Point.fromLngLat(lon, lat))
    }
    return LineString.fromLngLats(points)
}

private fun sortAzimuthOperatorKeys(
    operatorKeys: Set<String>,
    defaultOperatorKey: String?
): List<String> {
    val baseOrder = listOf(
        OperatorColors.ORANGE_KEY,
        OperatorColors.BOUYGUES_KEY,
        OperatorColors.SFR_KEY,
        OperatorColors.FREE_KEY
    )
    val ordered = mutableListOf<String>()
    if (defaultOperatorKey != null && defaultOperatorKey in operatorKeys) {
        ordered += defaultOperatorKey
    }
    baseOrder.forEach { key ->
        if (key in operatorKeys && key !in ordered) ordered += key
    }
    OperatorColors.orderedKeys.forEach { key ->
        if (key in operatorKeys && key !in ordered) ordered += key
    }
    return ordered.ifEmpty { operatorKeys.toList() }
}

/**
 * Dessine un secteur d'azimut (cône) de 70° derrière le trait d'antenne mobile.
 */
private fun drawAzimuthCone(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    visualAngleDeg: Float,
    colorInt: Int,
    density: Float
) {
    val coneRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
    // 0° est orienté vers le haut (Nord, soit -90° dans le repère Canvas standard)
    val startAngle = visualAngleDeg - 35f - 90f
    val sweepAngle = 70f

    val conePath = android.graphics.Path()
    conePath.moveTo(cx, cy)
    conePath.arcTo(coneRect, startAngle, sweepAngle)
    conePath.close()

    val conePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
        color = colorInt
        alpha = 0x26 // ~15%
    }
    canvas.drawPath(conePath, conePaint)

    val edgePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        color = colorInt
        alpha = 0x66 // ~40%
        strokeWidth = 1.0f * density
    }
    canvas.drawPath(conePath, edgePaint)
}

/**
 * Dessine un trait rayonnant d'azimut (style officiel GeoTower).
 */
private fun drawAzimuthLine(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    startDist: Float,
    endDist: Float,
    visualAngleDeg: Float,
    colorInt: Int,
    density: Float,
    isDashed: Boolean = false,
    satelliteContrast: Boolean = false,
    isFlat2D: Boolean = false
) {
    val rad = Math.toRadians((visualAngleDeg - 90.0))
    val dirX = Math.cos(rad).toFloat()
    val dirY = Math.sin(rad).toFloat()

    val startX = cx + startDist * dirX
    val startY = cy + startDist * dirY
    val endX = cx + endDist * dirX
    val endY = cy + endDist * dirY

    val lineWidth = if (isFlat2D) {
        if (isDashed) 3.0f * density else 3.5f * density
    } else {
        2.0f * density
    }

    if (satelliteContrast) {
        val shadowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            color = MapUtils.contrastOutlineColor(colorInt)
            strokeWidth = lineWidth + (if (isFlat2D) 2.4f else 1.6f) * density
            strokeCap = android.graphics.Paint.Cap.ROUND
        }
        if (isDashed) {
            shadowPaint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f * density, 5f * density), 0f)
        }
        canvas.drawLine(startX, startY, endX, endY, shadowPaint)
    }

    val linePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        color = colorInt
        strokeWidth = lineWidth
        strokeCap = android.graphics.Paint.Cap.ROUND
    }
    if (isDashed) {
        linePaint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f * density, 5f * density), 0f)
    }
    canvas.drawLine(startX, startY, endX, endY, linePaint)
}

/**
 * Dessine les pastilles rondes colorées d'opérateurs au bout de l'azimut (style officiel GeoTower).
 * Si plusieurs opérateurs partagent le même azimut, les pastilles sont empilées le long du rayon.
 */
private fun drawAzimuthDots(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    baseDist: Float,
    visualAngleDeg: Float,
    operatorKeys: List<String>,
    density: Float,
    isFh: Boolean = false,
    satelliteContrast: Boolean = false,
    isFlat2D: Boolean = false,
    inactiveOperatorKeys: Set<String> = emptySet()
) {
    val rad = Math.toRadians((visualAngleDeg - 90.0))
    val dirX = Math.cos(rad).toFloat()
    val dirY = Math.sin(rad).toFloat()

    val dotRadius = if (isFh) 2.4f * density else 3.4f * density
    val gap = dotRadius * 2.1f

    operatorKeys.forEachIndexed { index, opKey ->
        val opColor = if (opKey in inactiveOperatorKeys) {
            android.graphics.Color.rgb(196, 199, 204)
        } else {
            OperatorColors.colorInt(opKey)
        }
        val dist = baseDist + (index * gap)
        val dotX = cx + dist * dirX
        val dotY = cy + dist * dirY

        if (satelliteContrast || !isFlat2D) {
            // Liseré de contraste (toujours en 3D sur le ciel, uniquement sur satellite en 2D comme Osmdroid)
            val outlinePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = if (satelliteContrast) MapUtils.contrastOutlineColor(opColor) else android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 1.2f * density
            }
            canvas.drawCircle(dotX, dotY, dotRadius, outlinePaint)
        }

        // Pastille pleine de l'opérateur
        val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.FILL
            color = opColor
        }
        canvas.drawCircle(dotX, dotY, (dotRadius - 0.2f * density).coerceAtLeast(0.5f), fillPaint)
    }
}

/**
 * Rogne le carré transparent issu de createAdaptiveMarker pour ne garder que le disque
 * de l'antenne (avec son liseré de contraste éventuel).
 */
private fun cropToMarkerCircle(bitmap: Bitmap, clusterStrength: Int): Bitmap {
    val normalizedStrength = MapClusterStrengthProfile.normalize(clusterStrength)
    val coreRadiusUnits = MapClusterStrengthProfile.antennaCoreRadiusUnits(normalizedStrength)
    val scale = bitmap.width / 230f
    val radiusPx = ((coreRadiusUnits + 6f) * scale).toInt() + 1
    val centerPx = bitmap.width / 2
    val left = (centerPx - radiusPx).coerceAtLeast(0)
    val top = (centerPx - radiusPx).coerceAtLeast(0)
    val cropSize = (radiusPx * 2).coerceAtMost(minOf(bitmap.width - left, bitmap.height - top))
    if (cropSize <= 0) return bitmap
    return Bitmap.createBitmap(bitmap, left, top, cropSize, cropSize)
}

/**
 * Types visuels de support 3D dérivés de la nature ANFR (ref_nature).
 */
private enum class SupportVisualType {
    LATTICE,        // Pylône treillis / autostable / autoportant
    TUBULAR,        // Pylône tubulaire / Mât / Fût
    GUYED,          // Pylône haubané
    WATER_TOWER,    // Château d'eau / réservoir / silo
    ROOFTOP_MAST,   // Immeuble / Bâtiment / Toit terrasse
    STEALTH_TREE    // Pylône arbre
}

private fun resolveSupportVisualType(nature: String?): SupportVisualType {
    if (nature == null) return SupportVisualType.LATTICE
    val n = nature.lowercase()
    return when {
        n.contains("arbre") -> SupportVisualType.STEALTH_TREE
        n.contains("chateau") || n.contains("château") || n.contains("réservoir") || n.contains("reservoir") || n.contains("silo") -> SupportVisualType.WATER_TOWER
        n.contains("haubane") || n.contains("haubané") -> SupportVisualType.GUYED
        n.contains("immeuble") || n.contains("bâtiment") || n.contains("batiment") || n.contains("toit") || n.contains("terrasse") || n.contains("local") -> SupportVisualType.ROOFTOP_MAST
        n.contains("tubulaire") || n.contains("mât") || n.contains("mat") || n.contains("fût") || n.contains("fut") || n.contains("béton") || n.contains("beton") -> SupportVisualType.TUBULAR
        else -> SupportVisualType.LATTICE
    }
}

/**
 * Dessine la structure physique du support en fonction de sa nature ANFR.
 */
private fun drawSupportStructure(
    canvas: Canvas,
    cx: Float,
    towerTop: Float,
    towerBottom: Float,
    pylonHeight: Float,
    clampedHeightM: Float,
    visualType: SupportVisualType,
    density: Float
) {
    when (visualType) {
        SupportVisualType.LATTICE -> {
            val baseWidth = (7.5f + clampedHeightM * 0.08f) * density
            val topWidth = 5.0f * density
            val numSections = when {
                clampedHeightM < 16f -> 2
                clampedHeightM < 32f -> 3
                clampedHeightM < 50f -> 4
                else -> 5
            }
            val sectionHeight = (towerBottom - towerTop) / numSections
            val path = android.graphics.Path()

            val leftBase = cx - baseWidth / 2f
            val rightBase = cx + baseWidth / 2f
            val leftTop = cx - topWidth / 2f
            val rightTop = cx + topWidth / 2f

            path.moveTo(leftBase, towerBottom)
            path.lineTo(leftTop, towerTop)
            path.moveTo(rightBase, towerBottom)
            path.lineTo(rightTop, towerTop)

            // Platine d'ancrage au sol
            path.moveTo(leftBase - 2f * density, towerBottom)
            path.lineTo(rightBase + 2f * density, towerBottom)

            // Croisillons en X et entretoises horizontales
            for (i in 0 until numSections) {
                val y0 = towerBottom - (i * sectionHeight)
                val y1 = towerBottom - ((i + 1) * sectionHeight)
                val t0 = i.toFloat() / numSections
                val t1 = (i + 1).toFloat() / numSections

                val w0 = baseWidth + (topWidth - baseWidth) * t0
                val w1 = baseWidth + (topWidth - baseWidth) * t1

                val x0L = cx - w0 / 2f
                val x0R = cx + w0 / 2f
                val x1L = cx - w1 / 2f
                val x1R = cx + w1 / 2f

                path.moveTo(x1L, y1)
                path.lineTo(x1R, y1)

                path.moveTo(x0L, y0)
                path.lineTo(x1R, y1)
                path.moveTo(x0R, y0)
                path.lineTo(x1L, y1)
            }

            val shadowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 2.8f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
                strokeJoin = android.graphics.Paint.Join.ROUND
            }
            canvas.drawPath(path, shadowPaint)

            val corePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#FFFFFF")
                strokeWidth = 1.4f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
                strokeJoin = android.graphics.Paint.Join.ROUND
            }
            canvas.drawPath(path, corePaint)
        }

        SupportVisualType.TUBULAR -> {
            val baseWidth = (5.2f + clampedHeightM * 0.05f) * density
            val topWidth = 3.6f * density

            val tubePath = android.graphics.Path().apply {
                moveTo(cx - baseWidth / 2f, towerBottom)
                lineTo(cx - topWidth / 2f, towerTop)
                lineTo(cx + topWidth / 2f, towerTop)
                lineTo(cx + baseWidth / 2f, towerBottom)
                close()
            }

            val shadowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 2.4f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
                strokeJoin = android.graphics.Paint.Join.ROUND
            }
            canvas.drawPath(tubePath, shadowPaint)

            val bodyPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = android.graphics.Color.parseColor("#94A3B8")
            }
            canvas.drawPath(tubePath, bodyPaint)

            // Reflet spéculaire métallique vertical
            val highlightPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#F8FAFC")
                strokeWidth = 1.3f * density
            }
            canvas.drawLine(cx, towerTop, cx, towerBottom, highlightPaint)

            // Brides horizontales intermédiaires
            val numFlanges = when {
                clampedHeightM < 20f -> 1
                clampedHeightM < 40f -> 2
                else -> 3
            }
            val flangePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 1.8f * density
            }
            for (f in 1..numFlanges) {
                val fy = towerBottom - (f.toFloat() / (numFlanges + 1)) * (towerBottom - towerTop)
                val t = (towerBottom - fy) / (towerBottom - towerTop)
                val fw = (baseWidth + (topWidth - baseWidth) * t) * 0.7f
                canvas.drawLine(cx - fw, fy, cx + fw, fy, flangePaint)
            }
            canvas.drawLine(cx - baseWidth * 0.8f, towerBottom, cx + baseWidth * 0.8f, towerBottom, shadowPaint)
        }

        SupportVisualType.GUYED -> {
            val mastWidth = 3.2f * density
            val guySpread = (8f * density + clampedHeightM * 0.18f * density).coerceAtLeast(14f * density)

            val guyPath = android.graphics.Path()
            val leftAnchorX = cx - guySpread
            val rightAnchorX = cx + guySpread

            val attachY1 = towerBottom - (towerBottom - towerTop) * 0.60f
            val attachY2 = towerBottom - (towerBottom - towerTop) * 0.88f

            guyPath.moveTo(leftAnchorX, towerBottom)
            guyPath.lineTo(cx, attachY1)
            guyPath.moveTo(rightAnchorX, towerBottom)
            guyPath.lineTo(cx, attachY1)

            guyPath.moveTo(leftAnchorX, towerBottom)
            guyPath.lineTo(cx, attachY2)
            guyPath.moveTo(rightAnchorX, towerBottom)
            guyPath.lineTo(cx, attachY2)

            val cableShadow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 2.0f * density
            }
            canvas.drawPath(guyPath, cableShadow)

            val cablePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#CBD5E1")
                strokeWidth = 1.0f * density
            }
            canvas.drawPath(guyPath, cablePaint)

            val mastPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = mastWidth + 1.2f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            canvas.drawLine(cx, towerTop, cx, towerBottom, mastPaint)

            val mastCore = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#FFFFFF")
                strokeWidth = mastWidth
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            canvas.drawLine(cx, towerTop, cx, towerBottom, mastCore)

            val stakePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 2.4f * density
            }
            canvas.drawLine(leftAnchorX - 2f * density, towerBottom, leftAnchorX + 2f * density, towerBottom, stakePaint)
            canvas.drawLine(rightAnchorX - 2f * density, towerBottom, rightAnchorX + 2f * density, towerBottom, stakePaint)
            canvas.drawLine(cx - 3f * density, towerBottom, cx + 3f * density, towerBottom, stakePaint)
        }

        SupportVisualType.WATER_TOWER -> {
            // Château d'eau / réservoir : l'antenne est posée sur la toiture / coupole du réservoir 3D
            val mastLength = 6.5f * density
            val domeY = towerTop + mastLength
            val flangeWidth = 8.5f * density

            // Embase de fixation sur le dôme
            val flangePath = android.graphics.Path().apply {
                moveTo(cx - flangeWidth / 2f, domeY)
                lineTo(cx + flangeWidth / 2f, domeY)
                moveTo(cx - flangeWidth * 0.3f, domeY)
                lineTo(cx, domeY - 3f * density)
                moveTo(cx + flangeWidth * 0.3f, domeY)
                lineTo(cx, domeY - 3f * density)
            }
            val flangeShadow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 2.4f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            canvas.drawPath(flangePath, flangeShadow)

            val flangePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#94A3B8")
                strokeWidth = 1.2f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            canvas.drawPath(flangePath, flangePaint)

            // Court mât tubulaire
            val mastPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 3.2f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            canvas.drawLine(cx, towerTop, cx, domeY, mastPaint)

            val mastCore = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#FFFFFF")
                strokeWidth = 1.6f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            canvas.drawLine(cx, towerTop, cx, domeY, mastCore)
            // L'espace sous domeY jusqu'au sol reste transparent pour laisser voir le château d'eau 3D !
        }

        SupportVisualType.ROOFTOP_MAST -> {
            // Immeuble / Bâtiment / Toit terrasse : l'antenne est posée sur le toit du bâtiment 3D
            val mastLength = 7f * density
            val roofY = towerTop + mastLength
            val footWidth = 10f * density

            // Platine / socle de toiture compact
            val footPath = android.graphics.Path().apply {
                moveTo(cx - footWidth / 2f, roofY)
                lineTo(cx + footWidth / 2f, roofY)
                moveTo(cx - footWidth * 0.35f, roofY)
                lineTo(cx, roofY - 3.5f * density)
                moveTo(cx + footWidth * 0.35f, roofY)
                lineTo(cx, roofY - 3.5f * density)
            }
            val footShadow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 2.4f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            canvas.drawPath(footPath, footShadow)

            val footPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#CBD5E1")
                strokeWidth = 1.2f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            canvas.drawPath(footPath, footPaint)

            // Tube court du mât de toiture
            val mastPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 3.2f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            canvas.drawLine(cx, towerTop, cx, roofY, mastPaint)

            val mastCore = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#FFFFFF")
                strokeWidth = 1.6f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
            }
            canvas.drawLine(cx, towerTop, cx, roofY, mastCore)
            // L'espace sous roofY jusqu'au sol reste transparent pour laisser voir le bâtiment 3D !
        }

        SupportVisualType.STEALTH_TREE -> {
            val trunkWidth = (5.5f + clampedHeightM * 0.05f) * density
            val trunkTopWidth = 3.5f * density

            val trunkPath = android.graphics.Path().apply {
                moveTo(cx - trunkWidth / 2f, towerBottom)
                lineTo(cx - trunkTopWidth / 2f, towerTop)
                lineTo(cx + trunkTopWidth / 2f, towerTop)
                lineTo(cx + trunkWidth / 2f, towerBottom)
                close()
            }
            val shadowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1A202C")
                strokeWidth = 2.2f * density
            }
            canvas.drawPath(trunkPath, shadowPaint)

            val trunkPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = android.graphics.Color.parseColor("#4E342E")
            }
            canvas.drawPath(trunkPath, trunkPaint)

            val numTiers = 4
            val branchPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = android.graphics.Color.parseColor("#2E7D32")
            }
            val branchStroke = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = android.graphics.Color.parseColor("#1B5E20")
                strokeWidth = 1.2f * density
            }
            val foliageBottom = towerBottom - (towerBottom - towerTop) * 0.35f
            for (t in 0 until numTiers) {
                val y = foliageBottom - t * ((foliageBottom - towerTop) / numTiers)
                val tierFrac = (numTiers - t).toFloat() / numTiers
                val branchSpread = (4f * density + tierFrac * 8f * density)

                val bPath = android.graphics.Path().apply {
                    moveTo(cx - branchSpread, y + 2.5f * density)
                    lineTo(cx, y - 2f * density)
                    lineTo(cx + branchSpread, y + 2.5f * density)
                    lineTo(cx, y)
                    close()
                }
                canvas.drawPath(bPath, branchPaint)
                canvas.drawPath(bPath, branchStroke)
            }
            canvas.drawLine(cx - trunkWidth * 0.7f, towerBottom, cx + trunkWidth * 0.7f, towerBottom, shadowPaint)
        }
    }
}

private fun pylonHeadOffsetDp(heightM: Float, rCirclePx: Float, density: Float): Float {
    val safeDensity = density.coerceAtLeast(1f)
    val clampedHeightM = heightM.coerceIn(8f, 75f)
    val pylonHeightDp = (10f + clampedHeightM * 0.55f).coerceIn(14f, 48f)
    return rCirclePx / safeDensity + pylonHeightDp + 3f
}

private fun azimuthOffsetExpression(bearingDeg: Float, rCirclePx: Float, density: Float): Expression {
    if (rCirclePx <= 0f) return Expression.literal(arrayOf(0f, 0f))
    val rad = Math.toRadians(bearingDeg.toDouble())
    val sinB = Math.sin(rad).toFloat()
    val cosB = Math.cos(rad).toFloat()
    val h8 = pylonHeadOffsetDp(8f, rCirclePx, density)
    val h69 = pylonHeadOffsetDp(69.09f, rCirclePx, density)
    val h75 = pylonHeadOffsetDp(75f, rCirclePx, density)
    return Expression.interpolate(
        Expression.linear(),
        Expression.get("heightM"),
        Expression.stop(8f, arrayOf(h8 * sinB, -h8 * cosB)),
        Expression.stop(69.09f, arrayOf(h69 * sinB, -h69 * cosB)),
        Expression.stop(75f, arrayOf(h75 * sinB, -h75 * cosB))
    )
}

/**
 * Dessine uniquement la couche des azimuts (cônes, traits mobiles/FH et pastilles) centrée
 * et orientée vers le Nord (0° = haut). Elle tourne en temps réel sur GPU sans régénérer
 * de bitmaps.
 */
private fun createAzimuthRaysBitmap(
    rCircle: Float,
    density: Float,
    azimuths: Map<Float, Set<String>>,
    fhAzimuths: Map<Float, Set<String>>,
    defaultOp: String,
    showLines: Boolean,
    showCones: Boolean,
    showFh: Boolean,
    satelliteContrast: Boolean = false,
    isFlat2D: Boolean = false,
    inactiveOperatorKeys: Set<String> = emptySet()
): Bitmap? {
    val hasRays = (showLines && azimuths.isNotEmpty()) ||
        (showFh && fhAzimuths.isNotEmpty()) ||
        (showCones && azimuths.isNotEmpty())
    if (!hasRays) return null

    val beamLength = if (isFlat2D) 42f * density else 22f * density
    val pointRadius = 3.4f * density
    val gapMobile = pointRadius * 2.1f

    var maxDotCount = 1
    if (showLines && azimuths.isNotEmpty()) {
        maxDotCount = maxOf(maxDotCount, azimuths.values.maxOfOrNull { it.size } ?: 1)
    }
    if (showFh && fhAzimuths.isNotEmpty()) {
        maxDotCount = maxOf(maxDotCount, fhAzimuths.values.maxOfOrNull { it.size } ?: 1)
    }

    val rayExtension = beamLength + (maxDotCount - 1) * gapMobile + pointRadius + 4f * density
    val maxRadius = rCircle + rayExtension + 4f * density
    val size = (maxRadius * 2f).toInt().coerceAtLeast(1)
    val cx = size / 2f
    val cy = size / 2f

    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // 1. Cônes d'azimut en arrière-plan (si activés)
    if (showCones) {
        azimuths.forEach { (az, ops) ->
            val sortedOps = sortAzimuthOperatorKeys(ops, defaultOp).sortedBy { it in inactiveOperatorKeys }
            val mainOp = sortedOps.first()
            val opColor = if (mainOp in inactiveOperatorKeys) android.graphics.Color.rgb(196, 199, 204) else OperatorColors.colorInt(mainOp)
            drawAzimuthCone(canvas, cx, cy, rCircle + beamLength, az, opColor, density)
        }
    }

    // 2. Traits et pastilles d'azimut mobiles (style officiel GeoTower)
    if (showLines) {
        azimuths.forEach { (az, ops) ->
            val sortedOps = sortAzimuthOperatorKeys(ops, defaultOp).sortedBy { it in inactiveOperatorKeys }
            val mainOp = sortedOps.first()
            val opColor = if (mainOp in inactiveOperatorKeys) android.graphics.Color.rgb(196, 199, 204) else OperatorColors.colorInt(mainOp)
            drawAzimuthLine(
                canvas = canvas,
                cx = cx,
                cy = cy,
                startDist = 0f,
                endDist = rCircle + beamLength,
                visualAngleDeg = az,
                colorInt = opColor,
                density = density,
                isDashed = false,
                satelliteContrast = satelliteContrast,
                isFlat2D = isFlat2D
            )
            drawAzimuthDots(
                canvas = canvas,
                cx = cx,
                cy = cy,
                baseDist = rCircle + beamLength,
                visualAngleDeg = az,
                operatorKeys = sortedOps,
                density = density,
                isFh = false,
                satelliteContrast = satelliteContrast,
                isFlat2D = isFlat2D,
                inactiveOperatorKeys = inactiveOperatorKeys
            )
        }
    }

    // 3. Traits et pastilles d'azimut FH (faisceaux hertziens en pointillés)
    if (showFh) {
        fhAzimuths.forEach { (az, ops) ->
            val sortedOps = sortAzimuthOperatorKeys(ops, defaultOp).sortedBy { it in inactiveOperatorKeys }
            val mainOp = sortedOps.first()
            val opColor = if (mainOp in inactiveOperatorKeys) android.graphics.Color.rgb(196, 199, 204) else OperatorColors.colorInt(mainOp)
            drawAzimuthLine(
                canvas = canvas,
                cx = cx,
                cy = cy,
                startDist = 0f,
                endDist = rCircle + beamLength,
                visualAngleDeg = az,
                colorInt = opColor,
                density = density,
                isDashed = true,
                satelliteContrast = satelliteContrast,
                isFlat2D = isFlat2D
            )
            drawAzimuthDots(
                canvas = canvas,
                cx = cx,
                cy = cy,
                baseDist = rCircle + beamLength,
                visualAngleDeg = az,
                operatorKeys = sortedOps,
                density = density,
                isFh = true,
                satelliteContrast = satelliteContrast,
                isFlat2D = isFlat2D,
                inactiveOperatorKeys = inactiveOperatorKeys
            )
        }
    }

    return bitmap
}

/**
 * Dessine les rayons et pastilles d'azimut radio/FH en tête de pylône 3D (même géométrie que
 * [createAzimuthRaysBitmap] pour les sites mobiles).
 */
private fun createRadioAzimuthRaysBitmap(
    rCircle: Float,
    density: Float,
    rays: List<Triple<Float, Int, Boolean>>, // (angleDeg, colorInt, isFh)
    satelliteContrast: Boolean
): Bitmap? {
    if (rays.isEmpty()) return null
    val beamLength = 26f * density
    val maxRadius = rCircle + beamLength + 10f * density
    val size = (maxRadius * 2f).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f

    rays.forEach { (az, colorInt, isFh) ->
        drawAzimuthLine(
            canvas = canvas,
            cx = cx,
            cy = cy,
            startDist = 0f,
            endDist = rCircle + beamLength,
            visualAngleDeg = az,
            colorInt = colorInt,
            density = density,
            isDashed = isFh,
            satelliteContrast = satelliteContrast,
            isFlat2D = false
        )
        val rad = Math.toRadians(az - 90.0)
        val dotX = cx + (rCircle + beamLength) * kotlin.math.cos(rad).toFloat()
        val dotY = cy + (rCircle + beamLength) * kotlin.math.sin(rad).toFloat()
        val dotR = (if (isFh) 2.1f else 2.6f) * density
        if (satelliteContrast) {
            val outlinePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = MapUtils.contrastOutlineColor(colorInt)
            }
            canvas.drawCircle(dotX, dotY, dotR + 1.0f * density, outlinePaint)
        }
        val dotPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.FILL
            color = colorInt
        }
        canvas.drawCircle(dotX, dotY, dotR, dotPaint)
    }

    return bitmap
}

/**
 * Dessine le corps du marqueur d'antenne (macaron seul en 2D, ou mât/pylône + macaron droit en 3D).
 * Toujours aligné sur le viewport pour que le cercle central reste droit par rapport à l'utilisateur.
 */
private fun createPylonBodyBitmap(
    circleBitmap: Bitmap,
    density: Float,
    supportHeightMeters: Double,
    visualType: SupportVisualType = SupportVisualType.LATTICE,
    isFlat2D: Boolean = false
): Bitmap {
    if (isFlat2D) return circleBitmap

    val rCircle = circleBitmap.width / 2f
    val clampedHeightM = supportHeightMeters.coerceIn(8.0, 75.0).toFloat()
    val pylonHeightDp = (10f + clampedHeightM * 0.55f).coerceIn(14f, 48f)
    val pylonHeight = pylonHeightDp * density

    val minSupportMargin = when (visualType) {
        SupportVisualType.GUYED -> (8f * density + clampedHeightM * 0.18f * density).coerceAtLeast(14f * density) + 3f * density
        SupportVisualType.WATER_TOWER -> 10f * density
        else -> 8f * density
    }
    val cx = maxOf(rCircle + 4f * density, minSupportMargin)
    val cy = rCircle
    val pylonBottom = cy + rCircle + pylonHeight
    val totalWidth = (cx * 2f).toInt().coerceAtLeast(1)
    val totalHeight = (pylonBottom + 3f * density).toInt().coerceAtLeast(1)

    val bitmap = Bitmap.createBitmap(totalWidth, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val towerTop = cy + rCircle - 3f * density
    drawSupportStructure(
        canvas = canvas,
        cx = cx,
        towerTop = towerTop,
        towerBottom = pylonBottom,
        pylonHeight = pylonHeight,
        clampedHeightM = clampedHeightM,
        visualType = visualType,
        density = density
    )

    canvas.drawBitmap(circleBitmap, cx - rCircle, cy - rCircle, null)
    return bitmap
}

/**
 * Crée un bitmap avec le repère de position personnalisé exact de GeoTower (LocationMarkerPainter).
 */
internal fun createCustomLocationMarkerBitmap(
    density: Float,
    primaryColorInt: Int,
    showDirection: Boolean = true
): Bitmap {
    val radius = 18f * density
    val stemLength = 35f * density
    val tipDistance = radius + stemLength + 15f
    val halfSize = (tipDistance + 8f * density).toInt()
    val sizePx = (halfSize * 2).coerceAtLeast(64)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val painter = LocationMarkerPainter(density, primaryColorInt)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    painter.draw(canvas, cx, cy, rotationDegrees = 0f, showDirection = showDirection)
    return bitmap
}

/**
 * Composant de carte 2D/3D propulsé par MapLibre Native.
 * Supporte le mode 2D plat (`isFlat2D = true`) et la perspective inclinée (pitch/tilt 55°),
 * les bâtiments 3D extrudés et le relief, avec des pylônes en treillis proportionnés et des flèches d'azimut au sommet.
 */
@Composable
fun MapLibreMapView(
    centerLat: Double,
    centerLon: Double,
    zoom: Double,
    bearing: Float,
    userLatitude: Double?,
    userLongitude: Double?,
    userHeading: () -> Float,
    primaryColorInt: Int,
    antennas: List<LocalisationEntity>,
    sitesHs: List<SiteHsEntity> = emptyList(),
    clusterStrength: Int = AppConfig.DEFAULT_MAP_CLUSTER_STRENGTH,
    satelliteMarkerContrast: Boolean = false,
    radioMarkers: List<RadioMapMarker> = emptyList(),
    fhLinks: List<FhLinkItem> = emptyList(),
    signalQuestCoveragePoints: List<fr.geotower.ui.screens.map.SignalQuestCoveragePoint> = emptyList(),
    speedtestEntries: List<fr.geotower.data.speedtest.SpeedtestEntryEntity> = emptyList(),
    sitePhotoMarkers: List<SitePhotoMapMarker> = emptyList(),
    measureSegments: List<Measure3DSegment> = emptyList(),
    measurePoints: List<Measure3DPoint> = emptyList(),
    recenterTrigger: Long = 0L,
    panTrigger: Long = 0L,
    viewportReloadTrigger: Long = 0L,
    styleUri: String = "https://tiles.openfreemap.org/styles/liberty",
    tripPlan: TripPlan? = null,
    tripApproachPoints: List<DoubleArray>? = null,
    tripApproachRouted: Boolean = true,
    tripProgress: TripRouteProgress? = null,
    tripMode: String = TRIP_MODE_VIEW,
    navCameraLocked: Boolean = false,
    followUserLocation: Boolean = false,
    gesturesEnabled: Boolean = true,
    rotationEnabled: Boolean = true,
    followOrientation: Boolean = false,
    isFlat2D: Boolean = false,
    miniMapZoomScaling: Boolean = false,
    minMapZoom: Double = 2.0,
    inactiveOperatorKeys: Set<String> = emptySet(),
    focusOperatorKey: String? = null,
    userToAntennaTarget: Pair<Double, Double>? = null,
    smoothLocationEngine: fr.geotower.utils.location.SmoothLocationEngine? = null,
    smoothWakeChannel: kotlinx.coroutines.channels.Channel<Unit>? = null,
    searchBoundaryPolygons: List<List<Pair<Double, Double>>> = emptyList(),
    frameBounds: DoubleArray? = null,
    frameBoundsTrigger: Long = 0L,
    focusHighlightTarget: Pair<Double, Double>? = null,
    focusHighlightTrigger: Long = 0L,
    alwaysShowFhLinks: Boolean = false,
    isMeasuringMode: Boolean = false,
    onStepClick: ((Int) -> Unit)? = null,
    onFhLinkClick: ((FhLinkItem) -> Unit)? = null,
    onSignalQuestCoverageClick: ((fr.geotower.ui.screens.map.SignalQuestCoveragePoint) -> Unit)? = null,
    onSpeedtestClick: ((fr.geotower.data.speedtest.SpeedtestEntryEntity) -> Unit)? = null,
    onSitePhotoClick: ((SitePhotoMapMarker) -> Unit)? = null,
    onMeasurePointClick: ((Int) -> Unit)? = null,
    onMeasureSegmentClick: ((Int) -> Unit)? = null,
    onMapClick: ((lat: Double, lon: Double) -> Unit)? = null,
    onUserInteraction: (() -> Unit)? = null,
    onRotationGesture: (() -> Unit)? = null,
    onCameraChange: (lat: Double, lon: Double, zoom: Double, bearing: Float) -> Unit,
    onViewportChanged: (zoom: Double, latNorth: Double, lonEast: Double, latSouth: Double, lonWest: Double) -> Unit,
    onSiteClick: (LocalisationEntity) -> Unit,
    onSiteLongClick: ((LocalisationEntity) -> Unit)? = null,
    onRadioSiteClick: ((RadioMapMarker) -> Unit)? = null,
    onRadioSiteLongClick: ((RadioMapMarker) -> Unit)? = null,
    onMapLibreReady: ((MapLibreMap) -> Unit)? = null,
    useTextureMode: Boolean = false,
    splitRightFraction: Float = 0f,
    targetSplitRightFraction: Float = splitRightFraction,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Initialisation du singleton MapLibre
    remember(context) {
        try {
            MapLibre.getInstance(context)
        } catch (e: Exception) {
            AppLogger.w("MapLibreMapView", "MapLibre.getInstance failed", e)
        }
    }

    val effectiveTextureMode = useTextureMode ||
        fr.geotower.ui.components.isLiveLiquidGlassActive(
            useOneUi = fr.geotower.ui.theme.LocalGeoTowerUiStyle.current.useOneUi
        )
    val mapView = remember(effectiveTextureMode) {
        val options = MapLibreMapOptions.createFromAttributes(context)
            .foregroundLoadColor(android.graphics.Color.parseColor("#F2EFE9"))
        if (effectiveTextureMode) {
            options.textureMode(true)
        }
        MapView(context, options).apply {
            onCreate(null)
        }
    }

    var mapLibreMapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    val density = context.resources.displayMetrics.density
    var currentCircleRadiusPx by remember { mutableFloatStateOf(0f) }
    var isStyleLoaded by remember { mutableStateOf(false) }
    var styleGeneration by remember { mutableIntStateOf(0) }
    var sitesMap by remember { mutableStateOf<Map<String, LocalisationEntity>>(emptyMap()) }
    var radioMarkersMap by remember { mutableStateOf<Map<String, RadioMapMarker>>(emptyMap()) }
    var currentLoadedStyleUri by remember { mutableStateOf<String?>(null) }
    val currentSplitRightFraction by rememberUpdatedState(splitRightFraction)
    val currentTargetSplitRightFraction by rememberUpdatedState(targetSplitRightFraction)

    fun currentRightPaddingPx(): Double {
        val width = mapView.width
        return if (width > 0) (width * currentSplitRightFraction).toDouble() else 0.0
    }

    fun targetRightPaddingPx(): Double {
        val width = mapView.width
        return if (width > 0) (width * currentTargetSplitRightFraction).toDouble() else 0.0
    }

    fun ensure3DBuildingsLayer(style: Style, flat2D: Boolean, isDark: Boolean) {
        if (!flat2D) {
            val existing = style.getLayer("building-3d")
            if (existing == null && style.getSource("openmaptiles") != null) {
                val b3d = FillExtrusionLayer("building-3d", "openmaptiles").apply {
                    sourceLayer = "building"
                    minZoom = 14f
                    setFilter(Expression.not(Expression.has("hide_3d")))
                    setProperties(
                        PropertyFactory.fillExtrusionBase(Expression.get("render_min_height")),
                        PropertyFactory.fillExtrusionHeight(Expression.get("render_height")),
                        PropertyFactory.fillExtrusionColor(if (isDark) "#2c333d" else "#d8d3c5"),
                        PropertyFactory.fillExtrusionOpacity(0.85f),
                        PropertyFactory.fillExtrusionVerticalGradient(true)
                    )
                }
                style.addLayer(b3d)
            } else {
                existing?.setProperties(PropertyFactory.visibility(Property.VISIBLE))
            }
        } else {
            style.getLayer("building-3d")?.setProperties(PropertyFactory.visibility(Property.NONE))
        }
    }

    fun setup3DStyle(style: Style, isDark: Boolean) {
        // 0. Bâtiments 3D extrudés (uniquement en mode 3D ; masqués en 2D plat)
        ensure3DBuildingsLayer(style, isFlat2D, isDark)

        // 1. Couches pour l'itinéraire et les étapes de tournée
        // Trajet d'approche
        val approachSource = GeoJsonSource(TRIP_APPROACH_SOURCE_ID)
        style.addSource(approachSource)

        val approachCasingLayer = LineLayer(TRIP_APPROACH_CASING_LAYER_ID, TRIP_APPROACH_SOURCE_ID).apply {
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#102027" else "#FFFFFF"),
                PropertyFactory.lineWidth(8f),
                PropertyFactory.lineOpacity(0.6f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        }
        style.addLayer(approachCasingLayer)

        val approachLayer = LineLayer(TRIP_APPROACH_LAYER_ID, TRIP_APPROACH_SOURCE_ID).apply {
            setFilter(Expression.eq(Expression.get("dashed"), Expression.literal(false)))
            setProperties(
                PropertyFactory.lineColor("#00897B"),
                PropertyFactory.lineWidth(5.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        }
        style.addLayer(approachLayer)

        val approachDashedLayer = LineLayer(TRIP_APPROACH_DASHED_LAYER_ID, TRIP_APPROACH_SOURCE_ID).apply {
            setFilter(Expression.eq(Expression.get("dashed"), Expression.literal(true)))
            setProperties(
                PropertyFactory.lineColor("#00897B"),
                PropertyFactory.lineWidth(5.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineDasharray(arrayOf(2f, 2f))
            )
        }
        style.addLayer(approachDashedLayer)

        // Segments de la tournée principale
        val routeSource = GeoJsonSource(TRIP_ROUTE_SOURCE_ID)
        style.addSource(routeSource)

        val routeCasingLayer = LineLayer(TRIP_ROUTE_CASING_LAYER_ID, TRIP_ROUTE_SOURCE_ID).apply {
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#0D47A1" else "#FFFFFF"),
                PropertyFactory.lineWidth(9f),
                PropertyFactory.lineOpacity(0.6f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        }
        style.addLayer(routeCasingLayer)

        val routeLayer = LineLayer(TRIP_ROUTE_LAYER_ID, TRIP_ROUTE_SOURCE_ID).apply {
            setFilter(Expression.eq(Expression.get("dashed"), Expression.literal(false)))
            setProperties(
                PropertyFactory.lineColor("#1976D2"),
                PropertyFactory.lineWidth(6f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        }
        style.addLayer(routeLayer)

        val routeDashedLayer = LineLayer(TRIP_ROUTE_DASHED_LAYER_ID, TRIP_ROUTE_SOURCE_ID).apply {
            setFilter(Expression.eq(Expression.get("dashed"), Expression.literal(true)))
            setProperties(
                PropertyFactory.lineColor("#1976D2"),
                PropertyFactory.lineWidth(6f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineDasharray(arrayOf(2f, 2f))
            )
        }
        style.addLayer(routeDashedLayer)

        // Flèches de sens posées à plat sur la route
        val chevronBitmap = (createTripArrowIcon(context, 0.0) as? BitmapDrawable)?.bitmap
        if (chevronBitmap != null && style.getImage("trip_direction_chevron") == null) {
            style.addImage("trip_direction_chevron", chevronBitmap)
        }

        val arrowsSource = GeoJsonSource(TRIP_ARROWS_SOURCE_ID)
        style.addSource(arrowsSource)

        val arrowsLayer = SymbolLayer(TRIP_ARROWS_LAYER_ID, TRIP_ARROWS_SOURCE_ID).apply {
            setProperties(
                PropertyFactory.iconImage("trip_direction_chevron"),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
                PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                PropertyFactory.iconRotate(Expression.get("bearing")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconSize(1.0f),
                PropertyFactory.iconOpacity(Expression.coalesce(Expression.get("alpha"), Expression.literal(1.0f)))
            )
        }
        style.addLayer(arrowsLayer)

        // Pastilles numérotées des étapes (alignées avec la vue pour rester lisibles)
        val stepsSource = GeoJsonSource(TRIP_STEPS_SOURCE_ID)
        style.addSource(stepsSource)

        val stepsLayer = SymbolLayer(TRIP_STEPS_LAYER_ID, TRIP_STEPS_SOURCE_ID).apply {
            setProperties(
                PropertyFactory.iconImage(Expression.get("icon")),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
                PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconSize(1.0f),
                PropertyFactory.iconOpacity(Expression.coalesce(Expression.get("alpha"), Expression.literal(1.0f)))
            )
        }
        style.addLayer(stepsLayer)

        // 2b. Points de couverture SignalQuest + Liaisons FH (sous les pylônes 3D)
        style.addSource(GeoJsonSource(SIGNALQUEST_COVERAGE_SOURCE_ID))
        style.addLayer(
            CircleLayer(SIGNALQUEST_COVERAGE_LAYER_ID, SIGNALQUEST_COVERAGE_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleRadius(3.6f),
                    PropertyFactory.circleColor(Expression.get("color")),
                    PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP)
                )
            }
        )

        val fhLinksSource = GeoJsonSource(FH_LINKS_SOURCE_ID)
        style.addSource(fhLinksSource)
        val fhLinksLayer = LineLayer(FH_LINKS_LAYER_ID, FH_LINKS_SOURCE_ID).apply {
            setProperties(
                PropertyFactory.lineColor(Expression.get("color")),
                PropertyFactory.lineWidth(2.4f),
                PropertyFactory.lineOpacity(0.82f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
            )
        }
        style.addLayer(fhLinksLayer)

        // 2b-bis. Azimuts LOD en mode dézoomé (rendu vectoriel GPU sans génération de bitmaps)
        style.addSource(GeoJsonSource(ZOOMED_OUT_AZIMUTH_RAYS_SOURCE_ID))
        style.addLayer(
            LineLayer(ZOOMED_OUT_AZIMUTH_RAYS_LAYER_ID, ZOOMED_OUT_AZIMUTH_RAYS_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.lineColor(Expression.get("color")),
                    PropertyFactory.lineWidth(1.8f),
                    PropertyFactory.lineOpacity(0.85f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
                )
            }
        )
        style.addSource(GeoJsonSource(ZOOMED_OUT_AZIMUTH_DOTS_SOURCE_ID))
        style.addLayer(
            CircleLayer(ZOOMED_OUT_AZIMUTH_DOTS_LAYER_ID, ZOOMED_OUT_AZIMUTH_DOTS_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleColor(Expression.get("color")),
                    PropertyFactory.circleRadius(3.0f),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(0.75f)
                )
            }
        )

        // 2c. Trait utilisateur -> antenne en mini-carte (style Osmdroid sous les marqueurs)
        style.addSource(GeoJsonSource(MINI_USER_PATH_SOURCE_ID))
        style.addLayer(
            LineLayer(MINI_USER_PATH_CASING_LAYER_ID, MINI_USER_PATH_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.lineColor(android.graphics.Color.argb(210, 255, 255, 255)),
                    PropertyFactory.lineWidth(5.5f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            }
        )
        style.addLayer(
            LineLayer(MINI_USER_PATH_LAYER_ID, MINI_USER_PATH_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.lineColor(androidx.core.graphics.ColorUtils.setAlphaComponent(primaryColorInt, 230)),
                    PropertyFactory.lineWidth(3.2f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            }
        )

        // 2d. Masque et contour rouge de zone délimitée (recherche ville / département / région)
        style.addSource(GeoJsonSource(SEARCH_MASK_SOURCE_ID))
        style.addLayer(
            FillLayer(SEARCH_MASK_LAYER_ID, SEARCH_MASK_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.fillColor(android.graphics.Color.parseColor("#66000000"))
                )
            }
        )
        style.addSource(GeoJsonSource(SEARCH_OUTLINE_SOURCE_ID))
        style.addLayer(
            LineLayer(SEARCH_OUTLINE_LAYER_ID, SEARCH_OUTLINE_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.lineColor(android.graphics.Color.RED),
                    PropertyFactory.lineWidth(2.0f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            }
        )

        // 2e. Ondes de mise en valeur d'un site / support (recherche ou ouverture depuis une fiche)
        // Rendues en couches vectorielles LineLayer directement au sol : en 3D inclinée, elles
        // restent plaquées en perspective autour du pied du pylône au lieu de flotter à l'écran.
        style.addSource(GeoJsonSource(FOCUS_WAVE_SOURCE_ID))
        style.addLayer(
            LineLayer(FOCUS_WAVE_GLOW_LAYER_ID, FOCUS_WAVE_SOURCE_ID).apply {
                setFilter(Expression.eq(Expression.get("kind"), Expression.literal("wave")))
                setProperties(
                    PropertyFactory.lineColor(Expression.get("color")),
                    PropertyFactory.lineWidth(Expression.get("glowWidth")),
                    PropertyFactory.lineOpacity(Expression.get("glowOpacity")),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            }
        )
        style.addLayer(
            LineLayer(FOCUS_WAVE_OUTLINE_LAYER_ID, FOCUS_WAVE_SOURCE_ID).apply {
                setFilter(Expression.eq(Expression.get("kind"), Expression.literal("wave")))
                setProperties(
                    PropertyFactory.lineColor(android.graphics.Color.WHITE),
                    PropertyFactory.lineWidth(Expression.get("outlineWidth")),
                    PropertyFactory.lineOpacity(Expression.get("outlineOpacity")),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            }
        )
        style.addLayer(
            LineLayer(FOCUS_WAVE_STROKE_LAYER_ID, FOCUS_WAVE_SOURCE_ID).apply {
                setFilter(Expression.eq(Expression.get("kind"), Expression.literal("wave")))
                setProperties(
                    PropertyFactory.lineColor(Expression.get("color")),
                    PropertyFactory.lineWidth(Expression.get("strokeWidth")),
                    PropertyFactory.lineOpacity(Expression.get("strokeOpacity")),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            }
        )
        style.addLayer(
            LineLayer(FOCUS_WAVE_RIM_LAYER_ID, FOCUS_WAVE_SOURCE_ID).apply {
                setFilter(Expression.eq(Expression.get("kind"), Expression.literal("rim")))
                setProperties(
                    PropertyFactory.lineColor(Expression.get("color")),
                    PropertyFactory.lineWidth(Expression.get("strokeWidth")),
                    PropertyFactory.lineOpacity(Expression.get("strokeOpacity")),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            }
        )

        // 3. Source et couches de symboles pour les antennes (pylônes) et clusters
        val antennasSource = GeoJsonSource(ANTENNAS_SOURCE_ID)
        style.addSource(antennasSource)

        val iconSizeExpr = if (isFlat2D) {
            if (miniMapZoomScaling) {
                val offset = fr.geotower.utils.MapEngineConfig.zoomOffset(context)
                Expression.interpolate(
                    Expression.linear(),
                    Expression.zoom(),
                    Expression.stop((14.25 - offset).toFloat(), 0.5f),
                    Expression.stop((17.5 - offset).toFloat(), 1.0f)
                )
            } else {
                Expression.literal(1.0f)
            }
        } else {
            Expression.interpolate(
                Expression.linear(),
                Expression.zoom(),
                Expression.stop(10f, 0.40f),
                Expression.stop(13f, 0.55f),
                Expression.stop(15f, 0.72f),
                Expression.stop(17f, 0.88f),
                Expression.stop(18f, 1.0f)
            )
        }

        // Couche des azimuts (sous le macaron central) :
        // - en 2D : alignée sur la carte (rotation GPU native)
        // - en 3D : alignée sur le viewport et tournée en temps réel via iconRotate + iconOffset
        val antennasAzimuthsLayer = SymbolLayer(ANTENNAS_AZIMUTHS_LAYER_ID, ANTENNAS_SOURCE_ID).apply {
            setFilter(
                Expression.all(
                    Expression.eq(Expression.get("isCluster"), Expression.literal(false)),
                    Expression.has("azIcon")
                )
            )
            setProperties(
                PropertyFactory.iconImage(Expression.get("azIcon")),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconPitchAlignment(
                    if (isFlat2D) Property.ICON_PITCH_ALIGNMENT_MAP else Property.ICON_PITCH_ALIGNMENT_VIEWPORT
                ),
                PropertyFactory.iconRotationAlignment(
                    if (isFlat2D) Property.ICON_ROTATION_ALIGNMENT_MAP else Property.ICON_ROTATION_ALIGNMENT_VIEWPORT
                ),
                PropertyFactory.iconRotate(if (isFlat2D) 0f else -bearing),
                PropertyFactory.iconOffset(
                    if (isFlat2D) {
                        Expression.literal(arrayOf(0f, 0f))
                    } else {
                        azimuthOffsetExpression(bearing, currentCircleRadiusPx, density)
                    }
                ),
                PropertyFactory.iconSize(iconSizeExpr)
            )
        }
        style.addLayer(antennasAzimuthsLayer)

        // Pylônes / macarons centraux d'antennes individuelles (toujours droits face à l'utilisateur)
        val antennasLayer = SymbolLayer(ANTENNAS_LAYER_ID, ANTENNAS_SOURCE_ID).apply {
            setFilter(Expression.eq(Expression.get("isCluster"), Expression.literal(false)))
            setProperties(
                PropertyFactory.iconImage(Expression.get("icon")),
                PropertyFactory.iconAnchor(if (isFlat2D) Property.ICON_ANCHOR_CENTER else Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconPitchAlignment(if (isFlat2D) Property.ICON_PITCH_ALIGNMENT_MAP else Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
                // Échelle 1:1 en 2D (ou 0.5x–1.0x en mini-carte), proportionnée aux immeubles en 3D
                PropertyFactory.iconSize(iconSizeExpr)
            )
        }
        style.addLayer(antennasLayer)

        // Clusters macro (ancrés au centre, taille 1:1 en 2D)
        val clustersLayer = SymbolLayer(CLUSTERS_LAYER_ID, ANTENNAS_SOURCE_ID).apply {
            setFilter(Expression.eq(Expression.get("isCluster"), Expression.literal(true)))
            setProperties(
                PropertyFactory.iconImage(Expression.get("icon")),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
                PropertyFactory.iconSize(
                    if (isFlat2D) {
                        Expression.literal(1.0f)
                    } else {
                        Expression.interpolate(
                            Expression.linear(),
                            Expression.zoom(),
                            Expression.stop(8f, 0.6f),
                            Expression.stop(12f, 0.8f),
                            Expression.stop(15f, 1.0f)
                        )
                    }
                )
            )
        }
        style.addLayer(clustersLayer)

        // 3b. Couches des azimuts et marqueurs radio annexes (FM, DAB+, TV, PMR…)
        // Les rayons/points radio sont placés SOUS la couche ANTENNAS_LAYER_ID pour que
        // tout rayon partant du centre (0.0) s'arrête exactement au bord du disque mobile ou radio.
        style.addSource(GeoJsonSource(RADIO_AZIMUTHS_RAYS_SOURCE_ID))
        style.addLayerBelow(
            LineLayer(RADIO_AZIMUTHS_RAYS_OUTLINE_LAYER_ID, RADIO_AZIMUTHS_RAYS_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.lineColor(Expression.get("outlineColor")),
                    PropertyFactory.lineWidth(if (isFlat2D) 5.9f else 3.6f),
                    PropertyFactory.lineOpacity(Expression.get("outlineOpacity")),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
                )
            },
            ANTENNAS_LAYER_ID
        )
        style.addLayerBelow(
            LineLayer(RADIO_AZIMUTHS_RAYS_LAYER_ID, RADIO_AZIMUTHS_RAYS_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.lineColor(Expression.get("color")),
                    PropertyFactory.lineWidth(if (isFlat2D) 3.5f else 2.0f),
                    PropertyFactory.lineOpacity(1.0f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
                )
            },
            ANTENNAS_LAYER_ID
        )
        style.addSource(GeoJsonSource(RADIO_AZIMUTHS_DOTS_SOURCE_ID))
        style.addLayerBelow(
            CircleLayer(RADIO_AZIMUTHS_DOTS_LAYER_ID, RADIO_AZIMUTHS_DOTS_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.circleColor(Expression.get("color")),
                    PropertyFactory.circleRadius(if (isFlat2D) 3.5f else 2.6f),
                    PropertyFactory.circleOpacity(1.0f),
                    PropertyFactory.circleStrokeColor(Expression.get("outlineColor")),
                    PropertyFactory.circleStrokeWidth(Expression.get("outlineWidth"))
                )
            },
            ANTENNAS_LAYER_ID
        )
        // Court raccord (0.78R -> 1.05R) dessiné AU-DESSUS de l'anneau externe mobile
        // pour relier visuellement chaque rayon radio/FH jusqu'à son anneau interne sur
        // les supports mutualisés sans recouvrir le centre du marqueur.
        style.addSource(GeoJsonSource(RADIO_AZIMUTHS_BRIDGE_SOURCE_ID))
        style.addLayerAbove(
            LineLayer(RADIO_AZIMUTHS_BRIDGE_LAYER_ID, RADIO_AZIMUTHS_BRIDGE_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.lineColor(Expression.get("color")),
                    PropertyFactory.lineWidth(if (isFlat2D) 3.5f else 2.0f),
                    PropertyFactory.lineOpacity(1.0f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
                )
            },
            ANTENNAS_LAYER_ID
        )

        style.addSource(GeoJsonSource(RADIO_MARKERS_SOURCE_ID))
        style.addLayerBelow(
            SymbolLayer(RADIO_AZIMUTHS_3D_LAYER_ID, RADIO_MARKERS_SOURCE_ID).apply {
                setFilter(
                    Expression.all(
                        Expression.eq(Expression.get("isCluster"), Expression.literal(false)),
                        Expression.has("azIcon")
                    )
                )
                setProperties(
                    PropertyFactory.iconImage(Expression.get("azIcon")),
                    PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true),
                    PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
                    PropertyFactory.iconRotate(if (isFlat2D) 0f else -bearing),
                    PropertyFactory.iconOffset(
                        if (isFlat2D) {
                            Expression.literal(arrayOf(0f, 0f))
                        } else {
                            azimuthOffsetExpression(bearing, currentCircleRadiusPx, density)
                        }
                    ),
                    PropertyFactory.iconSize(iconSizeExpr)
                )
            },
            ANTENNAS_LAYER_ID
        )
        style.addLayer(
            SymbolLayer(RADIO_MARKERS_LAYER_ID, RADIO_MARKERS_SOURCE_ID).apply {
                setFilter(Expression.has("icon"))
                setProperties(
                    PropertyFactory.iconImage(Expression.get("icon")),
                    PropertyFactory.iconAnchor(
                        if (isFlat2D) Property.ICON_ANCHOR_CENTER else Property.ICON_ANCHOR_BOTTOM
                    ),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true),
                    PropertyFactory.iconPitchAlignment(
                        if (isFlat2D) Property.ICON_PITCH_ALIGNMENT_MAP else Property.ICON_PITCH_ALIGNMENT_VIEWPORT
                    ),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
                    PropertyFactory.iconSize(
                        if (isFlat2D) {
                            if (miniMapZoomScaling) iconSizeExpr else Expression.literal(1.0f)
                        } else {
                            iconSizeExpr
                        }
                    )
                )
            }
        )

        // 3b. Miniatures des speedtests géolocalisés
        style.addSource(GeoJsonSource(SPEEDTESTS_SOURCE_ID))
        style.addLayer(
            SymbolLayer(SPEEDTESTS_LAYER_ID, SPEEDTESTS_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.iconImage(Expression.get("iconId")),
                    PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true)
                )
            }
        )

        // 3c. Miniatures des photos SignalQuest des sites
        style.addSource(GeoJsonSource(SITE_PHOTOS_SOURCE_ID))
        style.addLayer(
            SymbolLayer(SITE_PHOTOS_LAYER_ID, SITE_PHOTOS_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.iconImage(Expression.get("iconId")),
                    PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true)
                )
            }
        )

        // 4. Couches de l'outil de mesure (lignes, sommets, pastilles de distance)
        style.addSource(GeoJsonSource(MEASURE_LINES_SOURCE_ID))
        style.addLayer(
            LineLayer(MEASURE_LINES_LAYER_ID, MEASURE_LINES_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.lineColor("#3B5998"),
                    PropertyFactory.lineWidth(4.0f),
                    PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                    PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
                )
            }
        )
        style.addImage(MEASURE_POINT_ICON_ID, createMeasure3DPointBitmap(context, highlight = false))
        style.addImage(MEASURE_ANCHOR_ICON_ID, createMeasure3DPointBitmap(context, highlight = true))
        style.addSource(GeoJsonSource(MEASURE_POINTS_SOURCE_ID))
        style.addLayer(
            SymbolLayer(MEASURE_POINTS_LAYER_ID, MEASURE_POINTS_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.iconImage(Expression.get("iconId")),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true)
                )
            }
        )
        style.addSource(GeoJsonSource(MEASURE_LABELS_SOURCE_ID))
        style.addLayer(
            SymbolLayer(MEASURE_LABELS_LAYER_ID, MEASURE_LABELS_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.iconImage(Expression.get("iconId")),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true)
                )
            }
        )

        // 5. Repère de localisation utilisateur tout au-dessus (point halo en mini-carte, flèche sur la carte principale)
        val userLocationSource = GeoJsonSource(USER_LOCATION_SOURCE_ID)
        style.addSource(userLocationSource)

        if (miniMapZoomScaling) {
            style.addLayer(
                CircleLayer(MINI_USER_DOT_OUTER_LAYER_ID, USER_LOCATION_SOURCE_ID).apply {
                    setProperties(
                        PropertyFactory.circleRadius(12f),
                        PropertyFactory.circleColor(primaryColorInt),
                        PropertyFactory.circleOpacity(72f / 255f),
                        PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP)
                    )
                }
            )
            style.addLayer(
                CircleLayer(MINI_USER_DOT_INNER_LAYER_ID, USER_LOCATION_SOURCE_ID).apply {
                    setProperties(
                        PropertyFactory.circleRadius(6.5f),
                        PropertyFactory.circleColor(primaryColorInt),
                        PropertyFactory.circleStrokeWidth(2.5f),
                        PropertyFactory.circleStrokeColor(android.graphics.Color.WHITE),
                        PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP)
                    )
                }
            )
        } else {
            val density = context.resources.displayMetrics.density
            val showUserDirection = tripMode == TRIP_MODE_FOLLOW || AppConfig.hasCompass.value
            val markerBitmap = createCustomLocationMarkerBitmap(
                density = density,
                primaryColorInt = primaryColorInt,
                showDirection = showUserDirection
            )
            style.addImage(USER_ARROW_ICON_ID, markerBitmap)

            val userArrowLayer = SymbolLayer(USER_ARROW_LAYER_ID, USER_LOCATION_SOURCE_ID).apply {
                setProperties(
                    PropertyFactory.iconImage(USER_ARROW_ICON_ID),
                    PropertyFactory.iconRotate(Expression.get("bearing")),
                    PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                    PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                    PropertyFactory.iconAllowOverlap(true),
                    PropertyFactory.iconIgnorePlacement(true),
                    PropertyFactory.iconSize(1.0f),
                    PropertyFactory.visibility(Property.VISIBLE)
                )
            }
            style.addLayer(userArrowLayer)
        }

        isStyleLoaded = true
        styleGeneration++
        AppLogger.d("MapLibreMapView", "3D Map style ($styleUri) loaded")
    }

    // Chargement et rechargement dynamique du style de carte 3D (clair, sombre, etc.)
    LaunchedEffect(styleUri, mapLibreMapInstance) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        if (currentLoadedStyleUri == styleUri && isStyleLoaded) return@LaunchedEffect
        isStyleLoaded = false
        currentLoadedStyleUri = styleUri
        val isDark = styleUri.contains("dark")
        map.setStyle(fr.geotower.utils.MapEngineConfig.buildStyleBuilder(styleUri)) { style ->
            setup3DStyle(style, isDark)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            } catch (e: Exception) {
                AppLogger.w("MapLibreMapView", "Error destroying MapView", e)
            }
        }
    }

    val targetTilt = if (isFlat2D) 0.0 else 55.0

    LaunchedEffect(gesturesEnabled, rotationEnabled, isFlat2D, mapLibreMapInstance) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        map.uiSettings.isScrollGesturesEnabled = gesturesEnabled
        map.uiSettings.isZoomGesturesEnabled = gesturesEnabled
        map.uiSettings.isDoubleTapGesturesEnabled = gesturesEnabled
        map.uiSettings.isQuickZoomGesturesEnabled = gesturesEnabled
        map.uiSettings.isTiltGesturesEnabled = gesturesEnabled && !isFlat2D
        map.uiSettings.isRotateGesturesEnabled = gesturesEnabled && rotationEnabled
    }

    // Bascule fluide entre MapLibre 2D (0°) et 3D (55°)
    LaunchedEffect(isFlat2D, isStyleLoaded, styleGeneration, mapLibreMapInstance) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        if (isStyleLoaded) {
            val style = map.style
            if (style != null) {
                ensure3DBuildingsLayer(style, isFlat2D, styleUri.contains("dark"))
            }
            val currentBearing = map.cameraPosition.bearing.toFloat()
            val iconSizeExpr = if (isFlat2D) {
                if (miniMapZoomScaling) {
                    val offset = fr.geotower.utils.MapEngineConfig.zoomOffset(context)
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.zoom(),
                        Expression.stop((14.25 - offset).toFloat(), 0.5f),
                        Expression.stop((17.5 - offset).toFloat(), 1.0f)
                    )
                } else {
                    Expression.literal(1.0f)
                }
            } else {
                Expression.interpolate(
                    Expression.linear(),
                    Expression.zoom(),
                    Expression.stop(10f, 0.40f),
                    Expression.stop(13f, 0.55f),
                    Expression.stop(15f, 0.72f),
                    Expression.stop(17f, 0.88f),
                    Expression.stop(18f, 1.0f)
                )
            }
            (style?.getLayer(ANTENNAS_AZIMUTHS_LAYER_ID) as? SymbolLayer)?.setProperties(
                PropertyFactory.iconPitchAlignment(
                    if (isFlat2D) Property.ICON_PITCH_ALIGNMENT_MAP else Property.ICON_PITCH_ALIGNMENT_VIEWPORT
                ),
                PropertyFactory.iconRotationAlignment(
                    if (isFlat2D) Property.ICON_ROTATION_ALIGNMENT_MAP else Property.ICON_ROTATION_ALIGNMENT_VIEWPORT
                ),
                PropertyFactory.iconRotate(if (isFlat2D) 0f else -currentBearing),
                PropertyFactory.iconOffset(
                    if (isFlat2D) {
                        Expression.literal(arrayOf(0f, 0f))
                    } else {
                        azimuthOffsetExpression(currentBearing, currentCircleRadiusPx, density)
                    }
                ),
                PropertyFactory.iconSize(iconSizeExpr)
            )
            (style?.getLayer(RADIO_AZIMUTHS_3D_LAYER_ID) as? SymbolLayer)?.setProperties(
                PropertyFactory.iconRotate(if (isFlat2D) 0f else -currentBearing),
                PropertyFactory.iconOffset(
                    if (isFlat2D) {
                        Expression.literal(arrayOf(0f, 0f))
                    } else {
                        azimuthOffsetExpression(currentBearing, currentCircleRadiusPx, density)
                    }
                ),
                PropertyFactory.iconSize(iconSizeExpr)
            )
            (style?.getLayer(RADIO_MARKERS_LAYER_ID) as? SymbolLayer)?.setProperties(
                PropertyFactory.iconAnchor(
                    if (isFlat2D) Property.ICON_ANCHOR_CENTER else Property.ICON_ANCHOR_BOTTOM
                ),
                PropertyFactory.iconPitchAlignment(
                    if (isFlat2D) Property.ICON_PITCH_ALIGNMENT_MAP else Property.ICON_PITCH_ALIGNMENT_VIEWPORT
                ),
                PropertyFactory.iconSize(
                    if (isFlat2D) {
                        if (miniMapZoomScaling) iconSizeExpr else Expression.literal(1.0f)
                    } else {
                        iconSizeExpr
                    }
                )
            )
            (style?.getLayer(ANTENNAS_LAYER_ID) as? SymbolLayer)?.setProperties(
                PropertyFactory.iconAnchor(if (isFlat2D) Property.ICON_ANCHOR_CENTER else Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconPitchAlignment(if (isFlat2D) Property.ICON_PITCH_ALIGNMENT_MAP else Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
                PropertyFactory.iconSize(iconSizeExpr)
            )
            (style?.getLayer(CLUSTERS_LAYER_ID) as? SymbolLayer)?.setProperties(
                PropertyFactory.iconSize(
                    if (isFlat2D) {
                        Expression.literal(1.0f)
                    } else {
                        Expression.interpolate(
                            Expression.linear(),
                            Expression.zoom(),
                            Expression.stop(8f, 0.6f),
                            Expression.stop(12f, 0.8f),
                            Expression.stop(15f, 1.0f)
                        )
                    }
                )
            )
        }
        val cam = map.cameraPosition
        if (kotlin.math.abs(cam.tilt - targetTilt) > 0.5) {
            map.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder(cam)
                        .tilt(targetTilt)
                        .build()
                ),
                450
            )
        }
    }

    LaunchedEffect(minMapZoom, mapLibreMapInstance) {
        mapLibreMapInstance?.setMinZoomPreference(minMapZoom.coerceIn(2.0, 20.0))
    }

    var swoopToken by remember { mutableIntStateOf(0) }
    var isSwoopActive by remember { mutableStateOf(false) }
    var isRecenterAnimating by remember { mutableStateOf(false) }

    LaunchedEffect(mapLibreMapInstance, splitRightFraction, mapView.width) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val rightPadding = currentRightPaddingPx()
        @Suppress("DEPRECATION")
        map.setPadding(0, 0, rightPadding.toInt(), 0)
        if (!isRecenterAnimating && !isSwoopActive) {
            val cam = map.cameraPosition
            map.moveCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder(cam)
                        .padding(0.0, 0.0, rightPadding, 0.0)
                        .build()
                )
            )
        }
    }

    // Glissement doux vers la cible sans « swoop » (ex. sélection d'un site en mode split).
    LaunchedEffect(panTrigger) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        if (panTrigger <= 0L) return@LaunchedEffect
        val cam = map.cameraPosition
        val targetPadding = targetRightPaddingPx()
        @Suppress("DEPRECATION")
        map.setPadding(0, 0, targetPadding.toInt(), 0)
        swoopToken++
        isRecenterAnimating = true
        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder(cam)
                    .target(LatLng(centerLat, centerLon))
                    .padding(0.0, 0.0, targetPadding, 0.0)
                    .build()
            ),
            400,
            object : MapLibreMap.CancelableCallback {
                override fun onCancel() { isRecenterAnimating = false }
                override fun onFinish() { isRecenterAnimating = false }
            }
        )
    }

    // Recentrage caméra natif fluide (avec survol doux en 2 temps pour les longues distances)
    LaunchedEffect(recenterTrigger) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        if (recenterTrigger <= 0L) return@LaunchedEffect

        val targetZoom = zoom.coerceIn(2.0, 20.0)
        val cam = map.cameraPosition
        val startTarget = cam.target
        val movedDistanceMeters = if (startTarget != null) {
            FloatArray(1).also {
                android.location.Location.distanceBetween(
                    startTarget.latitude,
                    startTarget.longitude,
                    centerLat,
                    centerLon,
                    it
                )
            }[0]
        } else {
            0f
        }
        val rightPadding = currentRightPaddingPx()
        val targetPos = CameraPosition.Builder()
            .target(LatLng(centerLat, centerLon))
            .zoom(targetZoom)
            .tilt(targetTilt)
            .bearing(bearing.toDouble())
            .padding(0.0, 0.0, rightPadding, 0.0)
            .build()

        val viewWidth = mapView.width
        val viewHeight = mapView.height
        val shouldArc = startTarget != null &&
            movedDistanceMeters > 2000f &&
            viewWidth > 0 &&
            viewHeight > 0
        val outZoom = if (shouldArc) {
            fr.geotower.data.trip.mapSwoopZoom(
                fromLatitude = startTarget.latitude,
                fromLongitude = startTarget.longitude,
                toLatitude = centerLat,
                toLongitude = centerLon,
                currentZoom = cam.zoom,
                targetZoom = targetZoom,
                viewportWidthPixels = viewWidth,
                viewportHeightPixels = viewHeight,
                borderPixels = (56f * context.resources.displayMetrics.density).toInt()
            )
        } else {
            targetZoom
        }
        val gentleOutZoom = if (shouldArc) {
            maxOf(outZoom, minOf(cam.zoom, targetZoom) - 2.5).coerceIn(2.0, 20.0)
        } else {
            targetZoom
        }

        val token = ++swoopToken
        isRecenterAnimating = true
        isSwoopActive = false
        map.cancelTransitions()

        if (!shouldArc || (targetZoom - gentleOutZoom < 0.8 && cam.zoom - gentleOutZoom < 0.8)) {
            val durationMs = (500 + (movedDistanceMeters / 20f).toInt()).coerceIn(500, 900)
            map.animateCamera(
                CameraUpdateFactory.newCameraPosition(targetPos),
                durationMs,
                object : MapLibreMap.CancelableCallback {
                    override fun onCancel() {
                        if (swoopToken == token) isRecenterAnimating = false
                    }
                    override fun onFinish() {
                        if (swoopToken == token) isRecenterAnimating = false
                    }
                }
            )
            return@LaunchedEffect
        }

        val midLat = (startTarget.latitude + centerLat) / 2.0
        val midLon = (startTarget.longitude + centerLon) / 2.0
        val startBearing = cam.bearing
        val deltaBearing = ((bearing.toDouble() - startBearing + 540.0) % 360.0) - 180.0
        val midPos = CameraPosition.Builder()
            .target(LatLng(midLat, midLon))
            .zoom(gentleOutZoom)
            .tilt(targetTilt)
            .bearing(startBearing + deltaBearing * 0.5)
            .padding(0.0, 0.0, rightPadding, 0.0)
            .build()

        isSwoopActive = true
        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(midPos),
            420,
            object : MapLibreMap.CancelableCallback {
                override fun onCancel() {
                    if (swoopToken == token) {
                        isSwoopActive = false
                        isRecenterAnimating = false
                    }
                }
                override fun onFinish() {
                    if (swoopToken != token) return
                    isSwoopActive = false
                    map.animateCamera(
                        CameraUpdateFactory.newCameraPosition(targetPos),
                        700,
                        object : MapLibreMap.CancelableCallback {
                            override fun onCancel() {
                                if (swoopToken == token) isRecenterAnimating = false
                            }
                            override fun onFinish() {
                                if (swoopToken == token) isRecenterAnimating = false
                            }
                        }
                    )
                }
            }
        )
    }

    // Position utilisateur (repère personnalisé au sol)
    val hasCompass = AppConfig.hasCompass.value
    val showUserDirection = tripMode == TRIP_MODE_FOLLOW || hasCompass
    LaunchedEffect(showUserDirection, isStyleLoaded, styleGeneration, mapLibreMapInstance, primaryColorInt) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!isStyleLoaded || miniMapZoomScaling) return@LaunchedEffect
        val density = context.resources.displayMetrics.density
        style.addImage(
            USER_ARROW_ICON_ID,
            createCustomLocationMarkerBitmap(
                density = density,
                primaryColorInt = primaryColorInt,
                showDirection = showUserDirection
            )
        )
    }

    val currentUserHeading by rememberUpdatedState(userHeading)
    LaunchedEffect(userLatitude, userLongitude, isStyleLoaded, styleGeneration, mapLibreMapInstance) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect

        androidx.compose.runtime.snapshotFlow { currentUserHeading() }.collect { heading ->
            val style = map.style ?: return@collect
            smoothWakeChannel?.trySend(Unit)

            val source = style.getSourceAs<GeoJsonSource>(USER_LOCATION_SOURCE_ID) ?: return@collect
            val smoothPos = smoothLocationEngine?.sample(android.os.SystemClock.elapsedRealtime())
            val lat = smoothPos?.latitude ?: userLatitude
            val lon = smoothPos?.longitude ?: userLongitude
            if (lat != null && lon != null) {
                val pt = Point.fromLngLat(lon, lat)
                val feature = Feature.fromGeometry(pt)
                feature.addNumberProperty("bearing", heading)
                source.setGeoJson(FeatureCollection.fromFeatures(listOf(feature)))
            } else {
                source.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            }
        }
    }

    // Boucle 120 Hz pour le déplacement fluide sans surcharger MapLibre de GeoJSON à chaque image
    LaunchedEffect(
        smoothLocationEngine,
        smoothWakeChannel,
        isStyleLoaded,
        styleGeneration,
        mapLibreMapInstance,
        followUserLocation,
        tripMode,
        navCameraLocked
    ) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect

        // Toujours afficher le repère natif MapLibre : partagé avec la même passe OpenGL que la
        // carte, il ne se décale jamais lors d'un déplacement, zoom ou rotation.
        val userArrowLayer = style.getLayer(USER_ARROW_LAYER_ID)
        userArrowLayer?.setProperties(PropertyFactory.visibility(Property.VISIBLE))
        val userLocationSource = style.getSourceAs<GeoJsonSource>(USER_LOCATION_SOURCE_ID)
        val engine = smoothLocationEngine ?: return@LaunchedEffect
        var lastPushedLat = Double.NaN
        var lastPushedLon = Double.NaN
        var lastPushedHeading = Float.NaN
        var lastGeoJsonPushMs = 0L
        var lastCameraPushMs = 0L
        var lastCamHeading = Float.NaN

        while (true) {
            if (engine.isIdle(android.os.SystemClock.elapsedRealtime())) {
                if (smoothWakeChannel != null) {
                    smoothWakeChannel.receive()
                } else {
                    kotlinx.coroutines.delay(100L)
                }
                continue
            }

            withFrameNanos { }
            val nowMs = android.os.SystemClock.elapsedRealtime()
            val pos = engine.sample(nowMs) ?: continue
            val heading = currentUserHeading()
            val latChanged = lastPushedLat.isNaN() || kotlin.math.abs(pos.latitude - lastPushedLat) > 5e-7
            val lonChanged = lastPushedLon.isNaN() || kotlin.math.abs(pos.longitude - lastPushedLon) > 5e-7
            val headingDiff = if (lastPushedHeading.isNaN()) 180f else {
                val raw = kotlin.math.abs(heading - lastPushedHeading) % 360f
                if (raw > 180f) 360f - raw else raw
            }
            // Cadence bridée (~10 Hz en Normal, ~5 Hz en Éco) : le lissage reste fluide tout en
            // divisant les sérialisations/parsings GeoJSON.
            val geoJsonMinIntervalMs = if (PowerProfile.isEco) 200L else 100L
            if (userLocationSource != null &&
                (nowMs - lastGeoJsonPushMs >= geoJsonMinIntervalMs || lastGeoJsonPushMs == 0L) &&
                (latChanged || lonChanged || headingDiff >= 0.8f)
            ) {
                lastGeoJsonPushMs = nowMs
                lastPushedLat = pos.latitude
                lastPushedLon = pos.longitude
                lastPushedHeading = heading
                val feature = Feature.fromGeometry(Point.fromLngLat(pos.longitude, pos.latitude))
                feature.addNumberProperty("bearing", heading)
                userLocationSource.setGeoJson(FeatureCollection.fromFeatures(listOf(feature)))
            }

            if (nowMs - lastCameraPushMs < 66L) continue

            if (!isSwoopActive && !isRecenterAnimating && followUserLocation && tripMode != TRIP_MODE_FOLLOW) {
                val cam = map.cameraPosition
                val projected = map.projection.toScreenLocation(LatLng(pos.latitude, pos.longitude))
                val cx = mapView.width * (1f - currentSplitRightFraction) / 2f
                val cy = mapView.height / 2f
                if (kotlin.math.abs(projected.x - cx) >= 4f || kotlin.math.abs(projected.y - cy) >= 4f) {
                    lastCameraPushMs = nowMs
                    map.easeCamera(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder(cam)
                                .target(LatLng(pos.latitude, pos.longitude))
                                .tilt(targetTilt)
                                .build()
                        ),
                        120
                    )
                }
            } else if (!isSwoopActive && !isRecenterAnimating && tripMode == TRIP_MODE_FOLLOW && navCameraLocked) {
                val cam = map.cameraPosition
                val projected = map.projection.toScreenLocation(LatLng(pos.latitude, pos.longitude))
                val cx = mapView.width * (1f - currentSplitRightFraction) / 2f
                val cy = mapView.height / 2f
                val camHeadingDiff = if (lastCamHeading.isNaN()) 180f else {
                    val raw = kotlin.math.abs(heading - lastCamHeading) % 360f
                    if (raw > 180f) 360f - raw else raw
                }
                if (kotlin.math.abs(projected.x - cx) >= 3f ||
                    kotlin.math.abs(projected.y - cy) >= 3f ||
                    camHeadingDiff >= 1.0f ||
                    cam.zoom < 15.0
                ) {
                    lastCameraPushMs = nowMs
                    lastCamHeading = heading
                    val targetZoom = if (cam.zoom < 15.0) 17.5 else cam.zoom
                    map.easeCamera(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder()
                                .target(LatLng(pos.latitude, pos.longitude))
                                .zoom(targetZoom)
                                .bearing(heading.toDouble())
                                .tilt(targetTilt)
                                .padding(0.0, 0.0, currentRightPaddingPx(), 0.0)
                                .build()
                        ),
                        120
                    )
                }
            }
        }
    }

    // Animation des ondes radar au sol autour du site ciblé (recherche ou ouverture depuis une fiche)
    val focusWaveStartMs = remember(focusHighlightTrigger) {
        if (focusHighlightTrigger > 0L) android.os.SystemClock.elapsedRealtime() else 0L
    }
    LaunchedEffect(focusHighlightTrigger, focusHighlightTarget, isStyleLoaded, styleGeneration, isFlat2D, primaryColorInt) {
        val target = focusHighlightTarget ?: return@LaunchedEffect
        if (focusHighlightTrigger <= 0L || focusWaveStartMs <= 0L || !isStyleLoaded) return@LaunchedEffect
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(FOCUS_WAVE_SOURCE_ID) ?: return@LaunchedEffect

        val colorHex = String.format("#%06X", 0xFFFFFF and primaryColorInt)
        val targetLat = target.first
        val targetLon = target.second
        val zoomOffset = fr.geotower.utils.MapEngineConfig.zoomOffset(context)
        val referenceZoom = (18.0 - zoomOffset).coerceIn(2.0, 20.0)
        val metersPerPixel = (78271.51696 * kotlin.math.cos(Math.toRadians(targetLat)) / Math.pow(2.0, referenceZoom))
            .coerceAtLeast(0.05)

        val baseDp = if (isFlat2D) FOCUS_WAVE_BASE_DP_2D else FOCUS_WAVE_BASE_DP_3D
        val maxExpandDp = if (isFlat2D) FOCUS_WAVE_MAX_EXPAND_DP_2D else FOCUS_WAVE_MAX_EXPAND_DP_3D
        val baseRadiusMeters = baseDp * density * metersPerPixel
        val maxExpandMeters = maxExpandDp * density * metersPerPixel

        try {
            while (true) {
                val elapsed = android.os.SystemClock.elapsedRealtime() - focusWaveStartMs
                if (elapsed >= FOCUS_WAVE_TOTAL_DURATION_MS) {
                    source.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
                    break
                }
                val collection = buildFocusWaveCollection(
                    centerLat = targetLat,
                    centerLon = targetLon,
                    baseRadiusMeters = baseRadiusMeters,
                    maxExpandMeters = maxExpandMeters,
                    elapsedMs = elapsed,
                    colorHex = colorHex
                )
                source.setGeoJson(collection)
                withFrameNanos { }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } finally {
            try {
                map.style?.getSourceAs<GeoJsonSource>(FOCUS_WAVE_SOURCE_ID)
                    ?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            } catch (_: Exception) {
            }
        }
    }

    // Trait utilisateur -> antenne en mini-carte (style Osmdroid)
    LaunchedEffect(userLatitude, userLongitude, userToAntennaTarget, isStyleLoaded, styleGeneration, mapLibreMapInstance) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect

        val source = style.getSourceAs<GeoJsonSource>(MINI_USER_PATH_SOURCE_ID) ?: return@LaunchedEffect
        if (userLatitude != null && userLongitude != null && userToAntennaTarget != null) {
            val (targetLat, targetLon) = userToAntennaTarget
            val line = LineString.fromLngLats(
                listOf(
                    Point.fromLngLat(userLongitude, userLatitude),
                    Point.fromLngLat(targetLon, targetLat)
                )
            )
            source.setGeoJson(FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(line))))
        } else {
            source.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
        }
    }

    // Mise à jour du masque et du contour rouge des zones délimitées de recherche
    LaunchedEffect(searchBoundaryPolygons, isStyleLoaded, styleGeneration, mapLibreMapInstance) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect

        val maskSource = style.getSourceAs<GeoJsonSource>(SEARCH_MASK_SOURCE_ID)
        val outlineSource = style.getSourceAs<GeoJsonSource>(SEARCH_OUTLINE_SOURCE_ID)
        val validPolys = searchBoundaryPolygons.filter { it.size >= 3 }
        if (validPolys.isEmpty()) {
            maskSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            outlineSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            return@LaunchedEffect
        }

        val (maskCollection, outlineCollection) = withContext(Dispatchers.Default) {
            val worldOuter = LineString.fromLngLats(
                listOf(
                    Point.fromLngLat(-180.0, -85.0),
                    Point.fromLngLat(180.0, -85.0),
                    Point.fromLngLat(180.0, 85.0),
                    Point.fromLngLat(-180.0, 85.0),
                    Point.fromLngLat(-180.0, -85.0)
                )
            )
            val holeRings = ArrayList<LineString>(validPolys.size)
            val outlineFeatures = ArrayList<Feature>(validPolys.size)
            validPolys.forEach { poly ->
                val ringPoints = ArrayList<Point>(poly.size + 1)
                poly.forEach { (lat, lon) -> ringPoints.add(Point.fromLngLat(lon, lat)) }
                val first = poly.first()
                val last = poly.last()
                if (first.first != last.first || first.second != last.second) {
                    ringPoints.add(Point.fromLngLat(first.second, first.first))
                }
                val ringLine = LineString.fromLngLats(ringPoints)
                holeRings.add(ringLine)
                outlineFeatures.add(Feature.fromGeometry(ringLine))
            }
            val maskPoly = Polygon.fromOuterInner(worldOuter, holeRings)
            FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(maskPoly))) to
                FeatureCollection.fromFeatures(outlineFeatures)
        }
        maskSource?.setGeoJson(maskCollection)
        outlineSource?.setGeoJson(outlineCollection)
    }

    // Cadrage sur une emprise (ex: recherche de ville / département / région)
    var lastHandledFrameBoundsTrigger by remember { mutableStateOf(0L) }
    LaunchedEffect(frameBoundsTrigger, isStyleLoaded, mapLibreMapInstance) {
        if (frameBoundsTrigger <= 0L || frameBoundsTrigger == lastHandledFrameBoundsTrigger || !isStyleLoaded) return@LaunchedEffect
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val bbox = frameBounds ?: return@LaunchedEffect
        if (bbox.size < 4) return@LaunchedEffect
        lastHandledFrameBoundsTrigger = frameBoundsTrigger
        try {
            val bounds = LatLngBounds.Builder()
                .include(LatLng(bbox[0], bbox[1]))
                .include(LatLng(bbox[2], bbox[3]))
                .build()
            val padding = (48 * context.resources.displayMetrics.density).toInt()
            swoopToken++
            map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding), 800)
        } catch (e: Exception) {
            AppLogger.w("MapLibreMapView", "Failed to frame search bounds", e)
        }
    }

    // Cadrage automatique de la tournée complète en mode consultation
    var lastFramedPlanId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tripPlan?.id, tripMode, isStyleLoaded, styleGeneration, mapLibreMapInstance) {
        val plan = tripPlan ?: return@LaunchedEffect
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        if (!isStyleLoaded || tripMode != TRIP_MODE_VIEW || lastFramedPlanId == plan.id) return@LaunchedEffect
        val bbox = tripBoundingBox(plan) ?: return@LaunchedEffect
        lastFramedPlanId = plan.id
        try {
            val bounds = LatLngBounds.Builder()
                .include(LatLng(bbox[0], bbox[1]))
                .include(LatLng(bbox[2], bbox[3]))
                .build()
            val padding = (64 * context.resources.displayMetrics.density).toInt()
            map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding), 1000)
        } catch (e: Exception) {
            AppLogger.w("MapLibreMapView", "Error framing trip plan in 3D", e)
        }
    }

    // Contrôle de la rotation manuelle à deux doigts (identique à mapRotationEnabled sur Osmdroid)
    LaunchedEffect(rotationEnabled, followOrientation, tripMode, mapLibreMapInstance) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        map.uiSettings.isRotateGesturesEnabled = rotationEnabled
        if (!rotationEnabled && !followOrientation && tripMode != TRIP_MODE_FOLLOW) {
            val cam = map.cameraPosition
            if (kotlin.math.abs(cam.bearing) > 0.5) {
                map.animateCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder(cam)
                            .bearing(0.0)
                            .build()
                    ),
                    300
                )
            }
        }
    }

    // Alignement continu sur la boussole (appui long sur la boussole)
    LaunchedEffect(followOrientation, tripMode, isStyleLoaded, styleGeneration, mapLibreMapInstance) {
        if (!isStyleLoaded || !followOrientation || tripMode == TRIP_MODE_FOLLOW) return@LaunchedEffect
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow { currentUserHeading() }.collect { heading ->
            if (isSwoopActive || isRecenterAnimating) return@collect
            val cam = map.cameraPosition
            val targetBearing = heading.toDouble()
            val delta = kotlin.math.abs(((targetBearing - cam.bearing + 540.0) % 360.0) - 180.0)
            if (delta > 1.0) {
                map.moveCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder(cam)
                            .bearing(targetBearing)
                            .build()
                    )
                )
            }
        }
    }

    // Suivi GPS continu (bouton localiser/suivi hors mode navigation)
    LaunchedEffect(userLatitude, userLongitude, followUserLocation, tripMode, isStyleLoaded, styleGeneration, mapLibreMapInstance) {
        if (!isStyleLoaded || !followUserLocation || tripMode == TRIP_MODE_FOLLOW) return@LaunchedEffect
        if (isSwoopActive || isRecenterAnimating) return@LaunchedEffect
        if (smoothLocationEngine != null) return@LaunchedEffect
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        if (userLatitude == null || userLongitude == null) return@LaunchedEffect
        val cam = map.cameraPosition
        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder(cam)
                    .target(LatLng(userLatitude, userLongitude))
                    .tilt(targetTilt)
                    .build()
            ),
            450
        )
    }

    // Suivi GPS de navigation en mode 3D cockpit
    var hasInitialNavFollowCentered by remember { mutableStateOf(false) }
    LaunchedEffect(userLatitude, userLongitude, navCameraLocked, tripMode, isStyleLoaded, styleGeneration, mapLibreMapInstance) {
        if (tripMode != TRIP_MODE_FOLLOW || !navCameraLocked) {
            hasInitialNavFollowCentered = false
            return@LaunchedEffect
        }
        if (!isStyleLoaded || isSwoopActive || isRecenterAnimating) return@LaunchedEffect
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        if (userLatitude == null || userLongitude == null) return@LaunchedEffect
        val isInitialCenter = !hasInitialNavFollowCentered
        val isSmoothIdle = smoothLocationEngine == null ||
            smoothLocationEngine.isIdle(android.os.SystemClock.elapsedRealtime())
        if (!isInitialCenter && !isSmoothIdle) return@LaunchedEffect
        hasInitialNavFollowCentered = true
        val cam = map.cameraPosition
        val targetZoom = if (cam.zoom < 15.0) 17.5 else cam.zoom
        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(LatLng(userLatitude, userLongitude))
                    .zoom(targetZoom)
                    .bearing(currentUserHeading().toDouble())
                    .tilt(targetTilt)
                    .padding(0.0, 0.0, currentRightPaddingPx(), 0.0)
                    .build()
            ),
            500
        )
    }

    // Mise à jour des tracés de trajets, chevrons et pastilles d'étapes dans MapLibre
    LaunchedEffect(
        tripPlan,
        tripApproachPoints,
        tripApproachRouted,
        tripProgress,
        tripMode,
        isStyleLoaded,
        styleGeneration,
        mapLibreMapInstance
    ) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect

        val approachSource = style.getSourceAs<GeoJsonSource>(TRIP_APPROACH_SOURCE_ID) ?: return@LaunchedEffect
        val routeSource = style.getSourceAs<GeoJsonSource>(TRIP_ROUTE_SOURCE_ID) ?: return@LaunchedEffect
        val arrowsSource = style.getSourceAs<GeoJsonSource>(TRIP_ARROWS_SOURCE_ID) ?: return@LaunchedEffect
        val stepsSource = style.getSourceAs<GeoJsonSource>(TRIP_STEPS_SOURCE_ID) ?: return@LaunchedEffect

        val renderData = withContext(Dispatchers.Default) {
            val approachFeatures = mutableListOf<Feature>()
            val routeFeatures = mutableListOf<Feature>()
            val arrowFeatures = mutableListOf<Feature>()
            val stepFeatures = mutableListOf<Feature>()
            val images = mutableMapOf<String, Bitmap>()

            // 1. Trajet d'approche (position courante vers 1ère étape)
            val approach = tripApproachPoints
            if (approach != null && approach.size >= 2) {
                val pts = approach.map { Point.fromLngLat(it[1], it[0]) }
                val feat = Feature.fromGeometry(LineString.fromLngLats(pts))
                feat.addBooleanProperty("dashed", !tripApproachRouted)
                approachFeatures.add(feat)
            }

            // 2. Segments de tournée et flèches de direction
            val plan = tripPlan
            if (plan != null) {
                plan.legPairs().forEachIndexed { ordinal, (fromIndex, toIndex) ->
                    val computed = plan.legBetween(fromIndex, toIndex)?.points()?.takeIf { it.size >= 2 }
                    val rawPoints = computed ?: listOf(
                        doubleArrayOf(plan.steps[fromIndex].latitude, plan.steps[fromIndex].longitude),
                        doubleArrayOf(plan.steps[toIndex].latitude, plan.steps[toIndex].longitude)
                    )

                    val remainingPoints = when {
                        tripProgress == null -> rawPoints
                        ordinal < tripProgress.legOrdinal -> emptyList()
                        ordinal > tripProgress.legOrdinal -> rawPoints
                        else -> remainingLegPoints(rawPoints, tripProgress.distanceIntoLegMeters)
                    }

                    if (remainingPoints.size >= 2) {
                        val pts = remainingPoints.map { Point.fromLngLat(it[1], it[0]) }
                        val feat = Feature.fromGeometry(LineString.fromLngLats(pts))
                        feat.addBooleanProperty("dashed", computed == null)
                        routeFeatures.add(feat)
                    }

                    // Flèches de direction statiques posées à plat sur la route (en suivi de navigation)
                    val staticArrows = if (tripMode == TRIP_MODE_FOLLOW) {
                        tripDirectionArrows(rawPoints)
                    } else {
                        emptyList()
                    }

                    val visibleArrows = when {
                        tripProgress == null -> staticArrows
                        ordinal < tripProgress.legOrdinal -> emptyList()
                        ordinal > tripProgress.legOrdinal -> staticArrows
                        else -> staticArrows.filter { it.distanceAlongMeters > tripProgress.distanceIntoLegMeters }
                    }

                    visibleArrows.forEach { arrow ->
                        val feat = Feature.fromGeometry(Point.fromLngLat(arrow.longitude, arrow.latitude))
                        feat.addNumberProperty("bearing", arrow.bearingDegrees.toFloat())
                        arrowFeatures.add(feat)
                    }
                }

                // 3. Pastilles numérotées des étapes
                plan.steps.forEachIndexed { index, step ->
                    val iconKey = "trip_step_${index + 1}_${step.visitedAtMillis != null}"
                    if (!images.containsKey(iconKey)) {
                        val drawable = createTripStepIcon(context, index + 1, step.visitedAtMillis != null)
                        val bmp = (drawable as? BitmapDrawable)?.bitmap
                        if (bmp != null) {
                            images[iconKey] = bmp
                        }
                    }

                    val feat = Feature.fromGeometry(Point.fromLngLat(step.longitude, step.latitude))
                    feat.addStringProperty("icon", iconKey)
                    feat.addNumberProperty("stepIndex", index)
                    stepFeatures.add(feat)
                }
            }

            TripRenderData(
                approachCollection = FeatureCollection.fromFeatures(approachFeatures),
                routeCollection = FeatureCollection.fromFeatures(routeFeatures),
                arrowsCollection = FeatureCollection.fromFeatures(arrowFeatures),
                stepsCollection = FeatureCollection.fromFeatures(stepFeatures),
                stepImages = images
            )
        }

        renderData.stepImages.forEach { (key, bmp) ->
            if (style.getImage(key) == null) {
                style.addImage(key, bmp)
            }
        }

        approachSource.setGeoJson(renderData.approachCollection)
        routeSource.setGeoJson(renderData.routeCollection)
        arrowsSource.setGeoJson(renderData.arrowsCollection)
        stepsSource.setGeoJson(renderData.stepsCollection)
    }

    val zoomClusterStep = (zoom * 2.0).roundToInt()

    // Mise à jour des antennes et clusters dans la couche GeoJSON MapLibre
    val hiddenSites by fr.geotower.data.hidden.HiddenSitesStore.flow(context).collectAsStateWithLifecycle()

    LaunchedEffect(
        antennas,
        radioMarkers,
        hiddenSites,
        AppConfig.radioMapCategoryMask(),
        sitesHs,
        clusterStrength,
        satelliteMarkerContrast,
        zoomClusterStep,
        AppConfig.showAzimuths.value,
        AppConfig.keepAzimuthsWhenZoomedOut.value,
        AppConfig.showAzimuthsCone.value,
        AppConfig.showTechnoFH.value,
        isFlat2D,
        inactiveOperatorKeys,
        focusOperatorKey,
        isStyleLoaded,
        styleGeneration,
        mapLibreMapInstance
    ) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect
        val currentMapZoom = map.cameraPosition.zoom

        val antennaUpdate = withContext(Dispatchers.Default) {
            val selectedOperators = AppConfig.selectedOperatorKeys.value
            val showSitesInService = AppConfig.showSitesInService.value
            val showSitesOutOfService = AppConfig.showSitesOutOfService.value
            val showProjectSites = AppConfig.showProjectSites.value
            val defaultOp = AppConfig.defaultOperator.value
            val showAzimuthLines = AppConfig.showAzimuths.value
            val showAzimuthCones = PowerProfile.drawAzimuthCones
            val showFh = AppConfig.showTechnoFH.value

            val clusterAntennas = antennas.filter { it.idAnfr.startsWith("CLUSTER_") }
            val directAntennas = antennas.filterNot { it.idAnfr.startsWith("CLUSTER_") }

            val equivalentOsmZoom = fr.geotower.utils.MapEngineConfig.mapLibreZoomToOsm(currentMapZoom, context)
            val allGroupedDirectSites = directAntennas.groupBy { it.physicalSiteKey() }.values.toList()
            val useZoomedOutAzimuthLod = !miniMapZoomScaling &&
                clusterAntennas.isEmpty() &&
                equivalentOsmZoom < 14.0 &&
                showAzimuthLines &&
                AppConfig.keepAzimuthsWhenZoomedOut.value &&
                allGroupedDirectSites.size > ZoomedOutAzimuthLod.FULL_MARKER_THRESHOLD

            if (useZoomedOutAzimuthLod) {
                val maxSites = ZoomedOutAzimuthLod.maxSitesForZoom(equivalentOsmZoom, PowerProfile.isEco)
                val sampledSites = ZoomedOutAzimuthLod.sampleSpatially(
                    items = allGroupedDirectSites,
                    maxSites = maxSites,
                    latOf = { it.first().latitude },
                    lonOf = { it.first().longitude },
                    hasPriority = { site ->
                        site.any { !it.azimuts.isNullOrBlank() || !it.azimutsFh.isNullOrBlank() }
                    }
                )
                val sampledAntennas = sampledSites.flatten()
                val hsOperatorMap = buildHsOperatorMap(sitesHs)
                val zbPotentialHs = zbPotentialOutages(sampledAntennas, sitesHs)
                val hsColorOperatorMap = if (zbPotentialHs.isEmpty()) {
                    hsOperatorMap
                } else {
                    buildHsOperatorMap(sitesHs + zbPotentialHs)
                }

                val defaultOperatorKey = OperatorColors.keyFor(defaultOp)
                val primaryColorInt = android.graphics.Color.parseColor("#3B5998")
                val degPerDp = 360.0 / (512.0 * Math.pow(2.0, currentMapZoom))
                val rayLenDeg = (16.0 * degPerDp).coerceIn(0.0004, 0.35)

                val useRustGeoJson = fr.geotower.data.RustNativeEngine.isAvailable()
                val rayFeatures = if (useRustGeoJson) null else ArrayList<Feature>(sampledSites.size * 3)
                val dotFeatures = if (useRustGeoJson) null else ArrayList<Feature>(sampledSites.size)
                val rayStartLons = if (useRustGeoJson) ArrayList<Double>(sampledSites.size * 3) else null
                val rayStartLats = if (useRustGeoJson) ArrayList<Double>(sampledSites.size * 3) else null
                val rayEndLons = if (useRustGeoJson) ArrayList<Double>(sampledSites.size * 3) else null
                val rayEndLats = if (useRustGeoJson) ArrayList<Double>(sampledSites.size * 3) else null
                val rayColors = if (useRustGeoJson) ArrayList<Int>(sampledSites.size * 3) else null
                val dotLons = if (useRustGeoJson) ArrayList<Double>(sampledSites.size) else null
                val dotLats = if (useRustGeoJson) ArrayList<Double>(sampledSites.size) else null
                val dotColors = if (useRustGeoJson) ArrayList<Int>(sampledSites.size) else null
                val dotIds = if (useRustGeoJson) ArrayList<String>(sampledSites.size) else null
                val siteLookup = HashMap<String, LocalisationEntity>(sampledSites.size)

                sampledSites.forEach { siteAntennas ->
                    val filteredSiteAntennas = siteAntennas.mapNotNull { antenna ->
                        val activeOps = visibleOperatorKeysForAntenna(
                            antenna = antenna,
                            hsOperatorMap = hsOperatorMap,
                            showSitesInService = showSitesInService,
                            showSitesOutOfService = showSitesOutOfService,
                            showProjectSites = showProjectSites,
                            selectedOperatorKeys = selectedOperators
                        )
                        val notHiddenOps = activeOps.filterNot { operatorKey ->
                            HiddenSitesStore.isHidden(context, antenna.physicalSiteKey(), operatorKey)
                        }
                        if (notHiddenOps.isEmpty()) null else antenna.copy(operateur = notHiddenOps.joinToString(", "))
                    }
                    if (filteredSiteAntennas.isEmpty()) return@forEach
                    val mainAntenna = filteredSiteAntennas.first()
                    if (mainAntenna.latitude == 0.0 && mainAntenna.longitude == 0.0) return@forEach

                    val isHs = filteredSiteAntennas.any { antenna ->
                        hasVisibleHsOperator(antenna, hsColorOperatorMap)
                    }
                    val built = ZoomedOutAzimuthsCanvasOverlay.buildSite(
                        filteredSiteAntennas = filteredSiteAntennas,
                        isHs = isHs,
                        defaultOperatorKey = defaultOperatorKey,
                        primaryColor = primaryColorInt,
                        includeFh = showFh
                    )
                    if (!built.lat.isFinite() || !built.lon.isFinite()) return@forEach
                    val safeLat = built.lat.coerceIn(-89.999, 89.999)
                    val safeLon = built.lon.coerceIn(-180.0, 180.0)
                    val lonScale = 1.0 / kotlin.math.cos(Math.toRadians(safeLat)).coerceAtLeast(0.15)
                    for (ray in built.rays) {
                        val endLon = (safeLon + ray.dx * rayLenDeg * lonScale).coerceIn(-180.0, 180.0)
                        // Note: ray.dy est en coordonnées écran (Y vers le bas), donc -ray.dy pour la latitude (nord vers le haut)
                        val endLat = (safeLat - ray.dy * rayLenDeg).coerceIn(-89.999, 89.999)
                        if (!endLat.isFinite() || !endLon.isFinite()) continue
                        if (useRustGeoJson) {
                            rayStartLons!!.add(safeLon)
                            rayStartLats!!.add(safeLat)
                            rayEndLons!!.add(endLon)
                            rayEndLats!!.add(endLat)
                            rayColors!!.add(ray.colorInt)
                        } else {
                            val lineFeat = Feature.fromGeometry(
                                LineString.fromLngLats(
                                    listOf(
                                        Point.fromLngLat(safeLon, safeLat),
                                        Point.fromLngLat(endLon, endLat)
                                    )
                                )
                            )
                            lineFeat.addStringProperty("color", String.format(java.util.Locale.US, "#%06X", 0xFFFFFF and ray.colorInt))
                            rayFeatures!!.add(lineFeat)
                        }
                    }
                    val dotColor = if (isHs) android.graphics.Color.parseColor("#E53935") else built.dotColorInt
                    if (useRustGeoJson) {
                        dotLons!!.add(safeLon)
                        dotLats!!.add(safeLat)
                        dotColors!!.add(dotColor)
                        dotIds!!.add(mainAntenna.idAnfr)
                    } else {
                        val dotFeat = Feature.fromGeometry(Point.fromLngLat(safeLon, safeLat))
                        dotFeat.addStringProperty("color", String.format(java.util.Locale.US, "#%06X", 0xFFFFFF and dotColor))
                        dotFeat.addStringProperty("idAnfr", mainAntenna.idAnfr)
                        dotFeat.addBooleanProperty("isCluster", false)
                        dotFeatures!!.add(dotFeat)
                    }
                    siteLookup[mainAntenna.idAnfr] = mainAntenna
                }

                val raysJson = if (useRustGeoJson) {
                    fr.geotower.data.RustNativeEngine.buildAzimuthRaysGeoJson(
                        rayStartLons!!.toDoubleArray(),
                        rayStartLats!!.toDoubleArray(),
                        rayEndLons!!.toDoubleArray(),
                        rayEndLats!!.toDoubleArray(),
                        rayColors!!.toIntArray(),
                    )
                } else null
                val dotsJson = if (useRustGeoJson) {
                    fr.geotower.data.RustNativeEngine.buildSiteDotsGeoJson(
                        dotLons!!.toDoubleArray(),
                        dotLats!!.toDoubleArray(),
                        dotColors!!.toIntArray(),
                        dotIds!!.toTypedArray(),
                    )
                } else null

                return@withContext Map3dAntennaUpdate(
                    FeatureCollection.fromFeatures(emptyList()),
                    emptyMap(),
                    siteLookup,
                    if (raysJson != null) FeatureCollection.fromFeatures(emptyList()) else FeatureCollection.fromFeatures(rayFeatures ?: emptyList()),
                    if (dotsJson != null) FeatureCollection.fromFeatures(emptyList()) else FeatureCollection.fromFeatures(dotFeatures ?: emptyList()),
                    zoomedOutRaysJson = raysJson,
                    zoomedOutDotsJson = dotsJson
                )
            }

            val hsOperatorMap = buildHsOperatorMap(sitesHs)
            val zbPotentialHs = zbPotentialOutages(antennas, sitesHs)
            val hsColorOperatorMap = if (zbPotentialHs.isEmpty()) {
                hsOperatorMap
            } else {
                buildHsOperatorMap(sitesHs + zbPotentialHs)
            }

            // En 2D, les pylônes ne sont pas dessinés : inutile de requêter la table support
            val visibleAnfrIds = if (isFlat2D) emptyList() else directAntennas.map { it.idAnfr }.distinct()
            val supportInfoMap = if (visibleAnfrIds.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    try {
                        val dao = AppDatabase.getDatabase(context).geoTowerDao()
                        visibleAnfrIds.chunked(500).flatMap { dao.getSupportInfoForAnfrIds(it) }
                            .groupBy { it.idAnfr }
                            .mapValues { (_, rows) -> rows.first() }
                    } catch (e: Exception) {
                        AppLogger.w("MapLibreMapView", "Failed to load support info", e)
                        emptyMap()
                    }
                }
            } else {
                emptyMap()
            }

            val features = mutableListOf<Feature>()
            val images = mutableMapOf<String, Bitmap>()
            val siteLookup = mutableMapOf<String, LocalisationEntity>()
            var computedCircleRadiusPx = 0f
            val density = context.resources.displayMetrics.density

            // Index spatial des marqueurs radio non-cluster au même pas que LocalisationEntity.physicalSiteKey() (~11 m)
            // Sur une mini-carte de fiche détail, on affiche toujours les usages réellement présents sur le site
            // même si un filtre de catégorie radio est désactivé sur la carte principale.
            val radioCatMaskForSites = if (miniMapZoomScaling) {
                fr.geotower.data.models.RadioMapCategoryMasks.ALL
            } else {
                AppConfig.radioMapCategoryMask()
            }
            val radioByCell: Map<Long, List<RadioMapMarker>> = if (radioCatMaskForSites != 0 && radioMarkers.isNotEmpty()) {
                val map = HashMap<Long, MutableList<RadioMapMarker>>()
                radioMarkers.forEach { rm ->
                    if (!rm.isCluster) {
                        val cx = Math.round(rm.latitude * 10_000.0)
                        val cy = Math.round(rm.longitude * 10_000.0)
                        val key = (cx shl 32) or (cy and 0xFFFFFFFFL)
                        map.getOrPut(key) { ArrayList(2) }.add(rm)
                    }
                }
                map
            } else {
                emptyMap()
            }

            // 1. Clusters (vue macro)
            clusterAntennas.forEach { fakeAntenna ->
                if (fakeAntenna.latitude == 0.0 && fakeAntenna.longitude == 0.0) return@forEach
                val count = fakeAntenna.idAnfr.removePrefix("CLUSTER_").toIntOrNull() ?: 1
                val activeOps = visibleOperatorKeysForCluster(
                    antenna = fakeAntenna,
                    selectedOperatorKeys = selectedOperators
                )
                val radioCatMask = AppConfig.radioMapCategoryMask()
                val radioRingColors = if (radioCatMask != 0 && radioMarkers.isNotEmpty()) {
                    radioMarkers
                        .asSequence()
                        .filter {
                            kotlin.math.abs(it.latitude - fakeAntenna.latitude) < 0.28 &&
                                kotlin.math.abs(it.longitude - fakeAntenna.longitude) < 0.36
                        }
                        .flatMap { MapUtils.radioMarkerColors(it.serviceMask, it.systemMask, radioCatMask, actorLabel = it.actorLabel).asSequence() }
                        .distinct()
                        .toList()
                } else {
                    emptyList()
                }
                val radioSuffix = if (radioRingColors.isEmpty()) "" else "_r${radioRingColors.joinToString("-")}"
                val iconKey = "cluster_${activeOps.sorted().joinToString("_")}_${count}_${defaultOp}_${satelliteMarkerContrast}_${clusterStrength}$radioSuffix"
                if (!images.containsKey(iconKey)) {
                    val cached = pylonMarkerCache.get(iconKey)
                    if (cached != null) {
                        images[iconKey] = cached
                    } else {
                        val clusterDrawable = MapUtils.createClusterIcon(
                            context,
                            activeOps,
                            count,
                            defaultOp,
                            satelliteMarkerContrast,
                            clusterStrength = clusterStrength,
                            radioRingColors = radioRingColors
                        )
                        pylonMarkerCache.put(iconKey, clusterDrawable.bitmap)
                        images[iconKey] = clusterDrawable.bitmap
                    }
                }

                val feat = Feature.fromGeometry(Point.fromLngLat(fakeAntenna.longitude, fakeAntenna.latitude))
                feat.addStringProperty("icon", iconKey)
                feat.addStringProperty("idAnfr", fakeAntenna.idAnfr)
                feat.addBooleanProperty("isCluster", true)
                features.add(feat)
            }

            // 1.1 Regroupement micro à l'écran en MapLibre 2D (identique à RadiusMarkerClusterer d'Osmdroid)
            val microClusterRadiusPx = Math.round(
                MapClusterStrengthProfile.nearbyRadiusPx(equivalentOsmZoom, clusterStrength) * 0.5f
            )
            val groupedDirectSites = allGroupedDirectSites.take(PowerProfile.mapMarkerCap)
            val sitesToRenderIndividually = mutableListOf<List<LocalisationEntity>>()
            if (isFlat2D && clusterAntennas.isEmpty() && microClusterRadiusPx > 0 && groupedDirectSites.size > 1) {
                val radiusDp = microClusterRadiusPx / density.coerceAtLeast(1f)
                val degPerDp = 360.0 / (512.0 * Math.pow(2.0, currentMapZoom))
                val lonThresh = radiusDp * degPerDp
                val invCell = 1.0 / lonThresh.coerceAtLeast(1e-7)
                val visited = BooleanArray(groupedDirectSites.size)
                val siteList = groupedDirectSites.toList()
                // Grille spatiale O(N) : garantit de trouver tous les voisins à distance <= 1 en
                // vérifiant les 9 cellules adjacentes (latThresh <= lonThresh partout sur le globe).
                val grid = HashMap<Long, MutableList<Int>>(siteList.size)
                fun cellKey(cx: Int, cy: Int): Long = (cx.toLong() shl 32) or (cy.toLong() and 0xFFFFFFFFL)
                for (i in siteList.indices) {
                    val first = siteList[i].first()
                    val cx = kotlin.math.floor(first.longitude * invCell).toInt()
                    val cy = kotlin.math.floor(first.latitude * invCell).toInt()
                    grid.getOrPut(cellKey(cx, cy)) { ArrayList(4) }.add(i)
                }
                for (i in siteList.indices) {
                    if (visited[i]) continue
                    visited[i] = true
                    val seedSite = siteList[i]
                    val seed = seedSite.first()
                    val latThresh = lonThresh * kotlin.math.cos(Math.toRadians(seed.latitude)).coerceAtLeast(0.1)
                    val cx0 = kotlin.math.floor(seed.longitude * invCell).toInt()
                    val cy0 = kotlin.math.floor(seed.latitude * invCell).toInt()
                    val members = mutableListOf(seedSite)
                    for (dx in -1..1) {
                        for (dy in -1..1) {
                            val bucket = grid[cellKey(cx0 + dx, cy0 + dy)] ?: continue
                            for (k in bucket.indices) {
                                val j = bucket[k]
                                if (j <= i || visited[j]) continue
                                val other = siteList[j].first()
                                val dLat = (other.latitude - seed.latitude) / latThresh
                                val dLon = (other.longitude - seed.longitude) / lonThresh
                                if (dLat * dLat + dLon * dLon <= 1.0) {
                                    visited[j] = true
                                    members.add(siteList[j])
                                }
                            }
                        }
                    }
                    if (members.size == 1) {
                        sitesToRenderIndividually.add(seedSite)
                    } else {
                        var sumLat = 0.0
                        var sumLon = 0.0
                        val clusterOps = LinkedHashSet<String>()
                        members.forEach { site ->
                            val main = site.first()
                            sumLat += main.latitude
                            sumLon += main.longitude
                            site.forEach { ant ->
                                visibleOperatorKeysForAntenna(
                                    antenna = ant,
                                    hsOperatorMap = hsOperatorMap,
                                    showSitesInService = showSitesInService,
                                    showSitesOutOfService = showSitesOutOfService,
                                    showProjectSites = showProjectSites,
                                    selectedOperatorKeys = selectedOperators
                                ).forEach { clusterOps.add(it) }
                            }
                        }
                        val activeOps = clusterOps.toList()
                        val count = members.size
                        val cLat = sumLat / count
                        val cLon = sumLon / count
                        val microCatMask = AppConfig.radioMapCategoryMask()
                        val microRadioColors = if (microCatMask != 0 && radioMarkers.isNotEmpty()) {
                            val cLatThresh = lonThresh * kotlin.math.cos(Math.toRadians(cLat)).coerceAtLeast(0.1)
                            radioMarkers
                                .asSequence()
                                .filter { r ->
                                    val dLat = (r.latitude - cLat) / cLatThresh
                                    val dLon = (r.longitude - cLon) / lonThresh
                                    dLat * dLat + dLon * dLon <= 1.0
                                }
                                .flatMap { MapUtils.radioMarkerColors(it.serviceMask, it.systemMask, microCatMask, actorLabel = it.actorLabel).asSequence() }
                                .distinct()
                                .toList()
                        } else {
                            emptyList()
                        }
                        val microRadioSuffix = if (microRadioColors.isEmpty()) "" else "_r${microRadioColors.joinToString("-")}"
                        val iconKey = "cluster_${activeOps.sorted().joinToString("_")}_${count}_${defaultOp}_${satelliteMarkerContrast}_${clusterStrength}$microRadioSuffix"
                        if (!images.containsKey(iconKey)) {
                            val cached = pylonMarkerCache.get(iconKey)
                            if (cached != null) {
                                images[iconKey] = cached
                            } else {
                                val clusterDrawable = MapUtils.createClusterIcon(
                                    context,
                                    activeOps,
                                    count,
                                    defaultOp,
                                    satelliteMarkerContrast,
                                    clusterStrength = clusterStrength,
                                    radioRingColors = microRadioColors
                                )
                                pylonMarkerCache.put(iconKey, clusterDrawable.bitmap)
                                images[iconKey] = clusterDrawable.bitmap
                            }
                        }
                        val feat = Feature.fromGeometry(Point.fromLngLat(cLon, cLat))
                        feat.addStringProperty("icon", iconKey)
                        feat.addNumberProperty("clusterCount", count)
                        feat.addBooleanProperty("isCluster", true)
                        features.add(feat)
                    }
                }
            } else {
                sitesToRenderIndividually.addAll(groupedDirectSites)
            }

            // 2. Antennes physiques directes
            sitesToRenderIndividually.forEach { siteAntennas ->
                val filteredSiteAntennas = if (miniMapZoomScaling) {
                    siteAntennas
                } else {
                    siteAntennas.mapNotNull { antenna ->
                        val activeOps = visibleOperatorKeysForAntenna(
                            antenna = antenna,
                            hsOperatorMap = hsOperatorMap,
                            showSitesInService = showSitesInService,
                            showSitesOutOfService = showSitesOutOfService,
                            showProjectSites = showProjectSites,
                            selectedOperatorKeys = selectedOperators
                        )
                        val notHiddenOps = activeOps.filterNot { operatorKey ->
                            HiddenSitesStore.isHidden(context, antenna.physicalSiteKey(), operatorKey)
                        }
                        if (notHiddenOps.isEmpty()) null else antenna.copy(operateur = notHiddenOps.joinToString(", "))
                    }
                }
                if (filteredSiteAntennas.isEmpty()) return@forEach

                val mainAntenna = filteredSiteAntennas.first()
                if (mainAntenna.latitude == 0.0 && mainAntenna.longitude == 0.0) return@forEach

                val markerAntennas = if (focusOperatorKey != null) {
                    val matching = filteredSiteAntennas.filter { focusOperatorKey in OperatorColors.keysFor(it.operateur) }
                    if (matching.isNotEmpty()) {
                        matching.map { it.copy(operateur = focusOperatorKey) }
                    } else {
                        filteredSiteAntennas
                    }
                } else {
                    filteredSiteAntennas
                }

                val isHs = markerAntennas.any { antenna ->
                    hasVisibleHsOperator(antenna, hsColorOperatorMap)
                }

                val markerOpsOnSite = markerAntennas.mapNotNull { it.operateur }
                    .flatMap { OperatorColors.keysFor(it) }
                    .distinct()
                    .sorted()

                // Extraction des azimuts de ce site
                val mobileAzimuths = mutableMapOf<Float, MutableSet<String>>()
                val fhAzimuths = mutableMapOf<Float, MutableSet<String>>()

                filteredSiteAntennas.forEach { antenna ->
                    val operatorKeys = OperatorColors.keysFor(antenna.operateur)
                    if (operatorKeys.isEmpty()) return@forEach

                    if (!antenna.azimuts.isNullOrBlank()) {
                        antenna.azimuts.split(",").mapNotNull { it.trim().toFloatOrNull() }.forEach { az ->
                            mobileAzimuths.getOrPut(az) { mutableSetOf() }.addAll(operatorKeys)
                        }
                    }

                    if (showFh && !antenna.azimutsFh.isNullOrBlank()) {
                        antenna.azimutsFh.split(",").mapNotNull { it.trim().toFloatOrNull() }.forEach { az ->
                            fhAzimuths.getOrPut(az) { mutableSetOf() }.addAll(operatorKeys)
                        }
                    }
                }

                val azSig = if (showAzimuthLines) mobileAzimuths.entries.sortedBy { it.key }.joinToString(";") { "${it.key.toInt()}:${it.value.sorted().joinToString("+")}" } else ""
                val fhSig = if (showFh) fhAzimuths.entries.sortedBy { it.key }.joinToString(";") { "${it.key.toInt()}:${it.value.sorted().joinToString("+")}" } else ""

                // Support ANFR pour ce site : hauteur et nature
                val siteSupportInfo = siteAntennas.mapNotNull { supportInfoMap[it.idAnfr] }.maxByOrNull { it.hauteur ?: 0.0 }
                val siteHeight = siteSupportInfo?.hauteur ?: 25.0
                val visualType = resolveSupportVisualType(siteSupportInfo?.nature)
                val heightBucket = ((siteHeight / 2.0).roundToInt() * 2).coerceIn(8, 76)
                val coneSig = if (showAzimuthCones) "1" else "0"

                val inactSig = if (inactiveOperatorKeys.isEmpty()) "" else "_inact[${inactiveOperatorKeys.sorted().joinToString(",")}]"
                val hasRays = (showAzimuthLines && mobileAzimuths.isNotEmpty()) ||
                    (showFh && fhAzimuths.isNotEmpty()) ||
                    (showAzimuthCones && mobileAzimuths.isNotEmpty())
                val sharedRadioColors = if (radioByCell.isNotEmpty()) {
                    val colors = LinkedHashSet<Int>()
                    siteAntennas.forEach { ant ->
                        val cx0 = Math.round(ant.latitude * 10_000.0)
                        val cy0 = Math.round(ant.longitude * 10_000.0)
                        for (dx in -1L..1L) {
                            for (dy in -1L..1L) {
                                val bucket = radioByCell[((cx0 + dx) shl 32) or ((cy0 + dy) and 0xFFFFFFFFL)]
                                    ?: continue
                                bucket.forEach { rm ->
                                    if (kotlin.math.abs(rm.latitude - ant.latitude) <= 0.00015 &&
                                        kotlin.math.abs(rm.longitude - ant.longitude) <= 0.00022
                                    ) {
                                        colors.addAll(
                                            MapUtils.radioMarkerColors(
                                                rm.serviceMask,
                                                rm.systemMask,
                                                radioCatMaskForSites,
                                                actorLabel = rm.actorLabel
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    colors.toList()
                } else {
                    emptyList()
                }
                val radioSig = if (sharedRadioColors.isEmpty()) "" else "_rr[${sharedRadioColors.joinToString("-")}]"
                val bodyIconKey = if (isFlat2D) {
                    "flat2d_body_${isHs}_${satelliteMarkerContrast}_${clusterStrength}_${defaultOp}_${markerOpsOnSite.joinToString("_")}${inactSig}$radioSig"
                } else {
                    "pylon_body_${visualType.name}_${isHs}_${satelliteMarkerContrast}_${clusterStrength}_${defaultOp}_${markerOpsOnSite.joinToString("_")}_h${heightBucket}${inactSig}$radioSig"
                }
                val azIconKey = if (hasRays) {
                    "${if (isFlat2D) "flat2d" else "pylon"}_az_${satelliteMarkerContrast}_${clusterStrength}_${defaultOp}_az[$azSig]_fh[$fhSig]_c$coneSig$inactSig"
                } else {
                    null
                }

                var cachedCroppedCircle: Bitmap? = null
                fun getOrCreateCroppedCircle(): Bitmap {
                    cachedCroppedCircle?.let { return it }
                    val baseIcon = MapUtils.createAdaptiveMarker(
                        context,
                        markerAntennas,
                        false,
                        defaultOp,
                        inactiveOperatorKeys = inactiveOperatorKeys,
                        satelliteContrast = satelliteMarkerContrast,
                        clusterStrength = clusterStrength,
                        radioRingColors = sharedRadioColors
                    )
                    val iconDrawable = if (isHs) {
                        createHsMarkerIcon(context, baseIcon, clusterStrength)
                    } else {
                        baseIcon
                    }
                    return cropToMarkerCircle(iconDrawable.bitmap, clusterStrength).also {
                        cachedCroppedCircle = it
                        computedCircleRadiusPx = it.width / 2f
                    }
                }

                if (!images.containsKey(bodyIconKey)) {
                    val cached = pylonMarkerCache.get(bodyIconKey)
                    if (cached != null) {
                        images[bodyIconKey] = cached
                        if (computedCircleRadiusPx <= 0f) {
                            pylonCircleRadiusCache.get(bodyIconKey)?.let { cachedRadius ->
                                computedCircleRadiusPx = cachedRadius
                            }
                        }
                    } else {
                        val cropped = getOrCreateCroppedCircle()
                        val bodyBitmap = createPylonBodyBitmap(
                            circleBitmap = cropped,
                            density = density,
                            supportHeightMeters = heightBucket.toDouble(),
                            visualType = visualType,
                            isFlat2D = isFlat2D
                        )
                        pylonMarkerCache.put(bodyIconKey, bodyBitmap)
                        pylonCircleRadiusCache.put(bodyIconKey, cropped.width / 2f)
                        images[bodyIconKey] = bodyBitmap
                    }
                }

                if (azIconKey != null && !images.containsKey(azIconKey)) {
                    val cachedAz = pylonMarkerCache.get(azIconKey)
                    if (cachedAz != null) {
                        images[azIconKey] = cachedAz
                    } else {
                        val rCircle = if (computedCircleRadiusPx > 0f) {
                            computedCircleRadiusPx
                        } else {
                            getOrCreateCroppedCircle().width / 2f
                        }
                        val azBitmap = createAzimuthRaysBitmap(
                            rCircle = rCircle,
                            density = density,
                            azimuths = mobileAzimuths,
                            fhAzimuths = fhAzimuths,
                            defaultOp = defaultOp,
                            showLines = showAzimuthLines,
                            showCones = showAzimuthCones,
                            showFh = showFh,
                            satelliteContrast = satelliteMarkerContrast,
                            isFlat2D = isFlat2D,
                            inactiveOperatorKeys = inactiveOperatorKeys
                        )
                        if (azBitmap != null) {
                            pylonMarkerCache.put(azIconKey, azBitmap)
                            images[azIconKey] = azBitmap
                        }
                    }
                }

                val feat = Feature.fromGeometry(Point.fromLngLat(mainAntenna.longitude, mainAntenna.latitude))
                feat.addStringProperty("icon", bodyIconKey)
                if (azIconKey != null) {
                    feat.addStringProperty("azIcon", azIconKey)
                }
                feat.addNumberProperty("heightM", heightBucket.toFloat())
                feat.addStringProperty("idAnfr", mainAntenna.idAnfr)
                feat.addBooleanProperty("isCluster", false)
                features.add(feat)

                siteLookup[mainAntenna.idAnfr] = mainAntenna
            }

            Map3dAntennaUpdate(
                FeatureCollection.fromFeatures(features),
                images,
                siteLookup,
                FeatureCollection.fromFeatures(emptyList()),
                FeatureCollection.fromFeatures(emptyList()),
                circleRadiusPx = computedCircleRadiusPx
            )
        }

        // Ajout des images manquantes au style MapLibre (après vérification que le style est toujours actif)
        val collection = antennaUpdate.collection
        val imagesToAdd = antennaUpdate.imagesToAdd
        val newSitesMap = antennaUpdate.newSitesMap
        val zoomedOutRaysCol = antennaUpdate.zoomedOutRaysCol
        val zoomedOutDotsCol = antennaUpdate.zoomedOutDotsCol
        if (antennaUpdate.circleRadiusPx > 0f && antennaUpdate.circleRadiusPx != currentCircleRadiusPx) {
            currentCircleRadiusPx = antennaUpdate.circleRadiusPx
            if (!isFlat2D) {
                val currentBearing = map.cameraPosition.bearing.toFloat()
                (style.getLayer(ANTENNAS_AZIMUTHS_LAYER_ID) as? SymbolLayer)?.setProperties(
                    PropertyFactory.iconRotate(-currentBearing),
                    PropertyFactory.iconOffset(
                        azimuthOffsetExpression(currentBearing, currentCircleRadiusPx, density)
                    )
                )
                (style.getLayer(RADIO_AZIMUTHS_3D_LAYER_ID) as? SymbolLayer)?.setProperties(
                    PropertyFactory.iconRotate(-currentBearing),
                    PropertyFactory.iconOffset(
                        azimuthOffsetExpression(currentBearing, currentCircleRadiusPx, density)
                    )
                )
            }
        }
        // Calcul des marqueurs et azimuts radio AVANT de pousser quoi que ce soit à la carte
        // pour synchroniser l'affichage mobile + radio dans la même frame (plus de flash en deux temps).
        val radioMarkersSource = style.getSourceAs<GeoJsonSource>(RADIO_MARKERS_SOURCE_ID)
        val radioRaysSource = style.getSourceAs<GeoJsonSource>(RADIO_AZIMUTHS_RAYS_SOURCE_ID)
        val radioBridgeSource = style.getSourceAs<GeoJsonSource>(RADIO_AZIMUTHS_BRIDGE_SOURCE_ID)
        val radioDotsSource = style.getSourceAs<GeoJsonSource>(RADIO_AZIMUTHS_DOTS_SOURCE_ID)
        val radioCategoryMask = if (miniMapZoomScaling) {
            fr.geotower.data.models.RadioMapCategoryMasks.ALL
        } else {
            AppConfig.radioMapCategoryMask()
        }
        val radioEquivalentOsmZoom = fr.geotower.utils.MapEngineConfig.mapLibreZoomToOsm(currentMapZoom, context)
        val showRadioAzimuths = (miniMapZoomScaling || radioEquivalentOsmZoom >= 14.0 || AppConfig.keepAzimuthsWhenZoomedOut.value) &&
            AppConfig.showAzimuths.value
        val filteredRadio = if (miniMapZoomScaling) {
            radioMarkers
        } else if (radioCategoryMask == 0 || radioEquivalentOsmZoom < 13.0) {
            emptyList()
        } else {
            fr.geotower.data.hidden.HiddenSitesStore.filterRadio(
                context,
                radioMarkers.filter {
                    !it.isCluster &&
                        MapUtils.radioMarkerColors(it.serviceMask, it.systemMask, radioCategoryMask).isNotEmpty()
                }
            )
        }
        val radioSupportInfoMap = if (!isFlat2D && radioMarkersSource != null && filteredRadio.isNotEmpty()) {
            val radioAnfrIds = filteredRadio.asSequence()
                .filterNot { it.isCluster }
                .map { it.stationId }
                .filter { it.isNotBlank() }
                .distinct()
                .toList()
            if (radioAnfrIds.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    try {
                        val dao = AppDatabase.getDatabase(context).geoTowerDao()
                        radioAnfrIds.chunked(500).flatMap { dao.getSupportInfoForAnfrIds(it) }
                            .groupBy { it.idAnfr }
                            .mapValues { (_, rows) -> rows.first() }
                    } catch (e: Exception) {
                        AppLogger.w("MapLibreMapView", "Failed to load radio support info", e)
                        emptyMap()
                    }
                }
            } else {
                emptyMap()
            }
        } else {
            emptyMap()
        }
        val radioDensity = context.resources.displayMetrics.density
        val radioUpdate: RadioMapLibreUpdate? = if (radioMarkersSource == null || filteredRadio.isEmpty()) {
            null
        } else {
            withContext(Dispatchers.Default) {
            val mobileByCell: Map<Long, List<LocalisationEntity>> = buildMobileCellIndex(antennas)

            val limitedMarkers = filteredRadio.take(RADIO_MAPLIBRE_MARKER_LIMIT)
            val displayEntries: List<Pair<RadioMapMarker, List<RadioMapMarker>>> = buildList {
                limitedMarkers
                    .filter { it.isCluster }
                    .forEach { cluster -> add(cluster to listOf(cluster)) }
                limitedMarkers
                    .filterNot { it.isCluster }
                    .groupBy(::radioSupportGroupKey)
                    .values
                    .forEach { group -> add(aggregateRadioSupportMarkers(group) to group) }
            }

            val markerFeatures = ArrayList<Feature>(displayEntries.size)
            val rayFeatures = ArrayList<Feature>()
            val bridgeFeatures = ArrayList<Feature>()
            val dotFeatures = ArrayList<Feature>()
            val images = HashMap<String, Bitmap>()
            val lookup = HashMap<String, RadioMapMarker>(displayEntries.size)

            val degPerDp = 360.0 / (512.0 * Math.pow(2.0, currentMapZoom))
            val circleOffsetDp = 17.0
            val beamLengthDp = when {
                radioEquivalentOsmZoom >= 18.0 -> 56.0
                radioEquivalentOsmZoom >= 17.0 -> 47.0
                radioEquivalentOsmZoom >= 16.0 -> 38.0
                radioEquivalentOsmZoom >= 15.0 -> 29.0
                else -> 23.0
            }
            val startDistDeg = 0.0
            val endDistDeg = ((circleOffsetDp + beamLengthDp) * degPerDp).coerceIn(0.0, 0.6)

            displayEntries.forEach { (item, members) ->
                val hasMobileOnSameSupport = !item.isCluster && mobileByCell.isNotEmpty() && run {
                    val cx0 = Math.round(item.latitude * 10_000.0)
                    val cy0 = Math.round(item.longitude * 10_000.0)
                    var matched = false
                    outer@ for (dx in -1L..1L) {
                        for (dy in -1L..1L) {
                            val bucket = mobileByCell[((cx0 + dx) shl 32) or ((cy0 + dy) and 0xFFFFFFFFL)]
                                ?: continue
                            for (ant in bucket) {
                                if (kotlin.math.abs(item.latitude - ant.latitude) <= 0.00015 &&
                                    kotlin.math.abs(item.longitude - ant.longitude) <= 0.00022
                                ) {
                                    matched = true
                                    break@outer
                                }
                            }
                        }
                    }
                    matched
                }
                val showRadioCircle = item.isCluster || !hasMobileOnSameSupport
                val showRadioFhRays = AppConfig.showTechnoFH.value &&
                    (miniMapZoomScaling || radioEquivalentOsmZoom >= 14.0 || AppConfig.keepAzimuthsWhenZoomedOut.value)
                val hasRadioAzimuths = (showRadioAzimuths && members.any { !it.isCluster && it.azimuths.isNotEmpty() }) ||
                    (showRadioFhRays && members.any { !it.isCluster && it.fhAzimuths.isNotEmpty() })
                if (!showRadioCircle && !hasRadioAzimuths) return@forEach

                if (isFlat2D && hasRadioAzimuths && item.latitude.isFinite() && item.longitude.isFinite()) {
                    val safeLat = item.latitude.coerceIn(-89.999, 89.999)
                    val safeLon = item.longitude.coerceIn(-180.0, 180.0)
                    val lonScale = 1.0 / kotlin.math.cos(Math.toRadians(safeLat)).coerceAtLeast(0.15)
                    fun emitRay(azimuth: Float, colorHex: String, outlineHex: String) {
                        val rad = Math.toRadians(azimuth - 90.0)
                        val cosA = kotlin.math.cos(rad)
                        val sinA = kotlin.math.sin(rad)
                        val startLon = (safeLon + startDistDeg * cosA * lonScale).coerceIn(-180.0, 180.0)
                        val startLat = (safeLat - startDistDeg * sinA).coerceIn(-89.999, 89.999)
                        val endLon = (safeLon + endDistDeg * cosA * lonScale).coerceIn(-180.0, 180.0)
                        val endLat = (safeLat - endDistDeg * sinA).coerceIn(-89.999, 89.999)
                        if (!startLat.isFinite() || !startLon.isFinite() || !endLat.isFinite() || !endLon.isFinite()) {
                            return
                        }
                        rayFeatures.add(
                            Feature.fromGeometry(
                                LineString.fromLngLats(
                                    listOf(
                                        Point.fromLngLat(startLon, startLat),
                                        Point.fromLngLat(endLon, endLat)
                                    )
                                )
                            ).apply {
                                addStringProperty("color", colorHex)
                                addStringProperty("outlineColor", outlineHex)
                                addNumberProperty("outlineOpacity", if (satelliteMarkerContrast) 0.9 else 0.0)
                            }
                        )
                        if (hasMobileOnSameSupport) {
                            val coreRadiusDp = MapClusterStrengthProfile.antennaCoreRadiusUnits(
                                MapClusterStrengthProfile.normalize(clusterStrength)
                            ) * (105.0 / 230.0)
                            val bStartDeg = (coreRadiusDp * 0.78 * degPerDp).coerceIn(0.0, 0.25)
                            val bEndDeg = (coreRadiusDp * 1.05 * degPerDp).coerceIn(bStartDeg, 0.35)
                            val bStartLon = (safeLon + bStartDeg * cosA * lonScale).coerceIn(-180.0, 180.0)
                            val bStartLat = (safeLat - bStartDeg * sinA).coerceIn(-89.999, 89.999)
                            val bEndLon = (safeLon + bEndDeg * cosA * lonScale).coerceIn(-180.0, 180.0)
                            val bEndLat = (safeLat - bEndDeg * sinA).coerceIn(-89.999, 89.999)
                            bridgeFeatures.add(
                                Feature.fromGeometry(
                                    LineString.fromLngLats(
                                        listOf(
                                            Point.fromLngLat(bStartLon, bStartLat),
                                            Point.fromLngLat(bEndLon, bEndLat)
                                        )
                                    )
                                ).apply {
                                    addStringProperty("color", colorHex)
                                }
                            )
                        }
                        dotFeatures.add(
                            Feature.fromGeometry(Point.fromLngLat(endLon, endLat)).apply {
                                addStringProperty("color", colorHex)
                                addStringProperty("outlineColor", outlineHex)
                                addNumberProperty("outlineWidth", if (satelliteMarkerContrast) 1.2 else 0.0)
                            }
                        )
                    }
                    members.forEach { member ->
                        if (member.isCluster) return@forEach
                        if (showRadioAzimuths && member.azimuths.isNotEmpty()) {
                            val colorInt = MapUtils.radioMarkerColor(member.serviceMask, member.systemMask, member.actorLabel)
                            val colorHex = colorIntToHex(colorInt)
                            val outlineHex = colorIntToHex(MapUtils.contrastOutlineColor(colorInt))
                            member.azimuths.forEach { azimuth -> emitRay(azimuth, colorHex, outlineHex) }
                        }
                        if (showRadioFhRays && member.fhAzimuths.isNotEmpty()) {
                            val fhColorInt = MapUtils.radioFhColorForActor(member.actorLabel)
                            val fhColorHex = colorIntToHex(fhColorInt)
                            val fhOutlineHex = colorIntToHex(MapUtils.contrastOutlineColor(fhColorInt))
                            member.fhAzimuths.forEach { azimuth -> emitRay(azimuth, fhColorHex, fhOutlineHex) }
                        }
                    }
                }

                val radioSupportInfo = if (!isFlat2D && !item.isCluster) {
                    members.mapNotNull { radioSupportInfoMap[it.stationId] }.maxByOrNull { it.hauteur ?: 0.0 }
                } else {
                    null
                }
                val radioHeightBucket = (((radioSupportInfo?.hauteur ?: 25.0) / 2.0).roundToInt() * 2).coerceIn(8, 76)
                val radioVisualType = resolveSupportVisualType(radioSupportInfo?.nature)

                var radioAzIconKey: String? = null
                if (!isFlat2D && !item.isCluster && hasRadioAzimuths) {
                    val rays3d = mutableListOf<Triple<Float, Int, Boolean>>()
                    members.forEach { member ->
                        if (member.isCluster) return@forEach
                        if (showRadioAzimuths && member.azimuths.isNotEmpty()) {
                            val colorInt = MapUtils.radioMarkerColor(member.serviceMask, member.systemMask, member.actorLabel)
                            member.azimuths.forEach { az -> rays3d += Triple(az, colorInt, false) }
                        }
                        if (showRadioFhRays && member.fhAzimuths.isNotEmpty()) {
                            val fhColorInt3d = MapUtils.radioFhColorForActor(member.actorLabel)
                            member.fhAzimuths.forEach { az -> rays3d += Triple(az, fhColorInt3d, true) }
                        }
                    }
                    if (rays3d.isNotEmpty()) {
                        val sig = rays3d.sortedWith(compareBy({ it.first }, { it.third }, { it.second }))
                            .joinToString(";") { "${it.first.toInt()}:${it.second}:${if (it.third) 1 else 0}" }
                        val key = "radio_az3d_${satelliteMarkerContrast}_cs${clusterStrength}_$sig"
                        radioAzIconKey = key
                        if (!images.containsKey(key)) {
                            val cachedAz = radioMarkerCache.get(key)?.takeUnless { it.isRecycled }
                            val normStrength = MapClusterStrengthProfile.normalize(clusterStrength)
                            val coreRadiusUnits = MapClusterStrengthProfile.antennaCoreRadiusUnits(normStrength)
                            val rCircle3d = (coreRadiusUnits + 6f) * (105f * radioDensity * MapClusterStrengthProfile.iconScale(normStrength) / 230f)
                            val azBmp = cachedAz ?: createRadioAzimuthRaysBitmap(
                                rCircle = rCircle3d,
                                density = radioDensity,
                                rays = rays3d,
                                satelliteContrast = satelliteMarkerContrast
                            )?.also { radioMarkerCache.put(key, it) }
                            if (azBmp != null) {
                                images[key] = azBmp
                            } else {
                                radioAzIconKey = null
                            }
                        }
                    }
                }

                if (!showRadioCircle) {
                    if (!isFlat2D && radioAzIconKey != null) {
                        markerFeatures.add(
                            Feature.fromGeometry(Point.fromLngLat(item.longitude, item.latitude)).apply {
                                addStringProperty("radioId", item.id)
                                addBooleanProperty("isCluster", false)
                                addStringProperty("azIcon", radioAzIconKey)
                                addNumberProperty("heightM", radioHeightBucket.toDouble())
                            }
                        )
                    }
                    return@forEach
                }

                val count = if (item.isCluster) item.clusterCount.coerceAtLeast(2) else 1
                val actorOpKey = if (item.isCluster) "" else OperatorColors.keyFor(item.actorLabel).orEmpty()
                val iconKey = if (!isFlat2D && !item.isCluster) {
                    "radio_3d_${radioVisualType.name}_h${radioHeightBucket}_cs${clusterStrength}_${actorOpKey}_${item.serviceMask}_${item.systemMask}_$count"
                } else {
                    "radio_crop_cs${clusterStrength}_${actorOpKey}_${item.serviceMask}_${item.systemMask}_$count"
                }
                if (!images.containsKey(iconKey)) {
                    val cached = radioMarkerCache.get(iconKey)?.takeUnless { it.isRecycled }
                    val bmp = cached ?: run {
                        val raw = MapUtils.createRadioMarkerIcon(
                            context = context,
                            serviceMask = item.serviceMask,
                            systemMask = item.systemMask,
                            count = count,
                            clusterStrength = clusterStrength,
                            actorLabel = item.actorLabel
                        ).bitmap
                        val cropped = if (item.isCluster) raw else cropToMarkerCircle(raw, clusterStrength)
                        val finalBmp = if (!isFlat2D && !item.isCluster) {
                            createPylonBodyBitmap(
                                circleBitmap = cropped,
                                density = radioDensity,
                                supportHeightMeters = radioHeightBucket.toDouble(),
                                visualType = radioVisualType,
                                isFlat2D = false
                            )
                        } else {
                            cropped
                        }
                        radioMarkerCache.put(iconKey, finalBmp)
                        finalBmp
                    }
                    images[iconKey] = bmp
                }
                lookup[item.id] = item
                markerFeatures.add(
                    Feature.fromGeometry(Point.fromLngLat(item.longitude, item.latitude)).apply {
                        addStringProperty("icon", iconKey)
                        addStringProperty("radioId", item.id)
                        addBooleanProperty("isCluster", item.isCluster)
                        if (radioAzIconKey != null) {
                            addStringProperty("azIcon", radioAzIconKey)
                            addNumberProperty("heightM", radioHeightBucket.toDouble())
                        }
                    }
                )
            }

            RadioMapLibreUpdate(
                markersCollection = FeatureCollection.fromFeatures(markerFeatures),
                raysCollection = FeatureCollection.fromFeatures(rayFeatures),
                dotsCollection = FeatureCollection.fromFeatures(dotFeatures),
                imagesToAdd = images,
                markersById = lookup,
                bridgeCollection = FeatureCollection.fromFeatures(bridgeFeatures)
            )
            }
        }

        val allImagesToAdd = if (radioUpdate != null && radioUpdate.imagesToAdd.isNotEmpty()) {
            HashMap<String, Bitmap>(imagesToAdd.size + radioUpdate.imagesToAdd.size).apply {
                putAll(imagesToAdd)
                putAll(radioUpdate.imagesToAdd)
            }
        } else {
            imagesToAdd
        }
        if (!safeAddStyleImages(map, style, allImagesToAdd)) return@LaunchedEffect

        // Commit synchronisé : opérateurs mobiles + usages radio dans la même passe
        sitesMap = newSitesMap
        style.getSourceAs<GeoJsonSource>(ANTENNAS_SOURCE_ID)?.setGeoJson(collection)
        val raysSource = style.getSourceAs<GeoJsonSource>(ZOOMED_OUT_AZIMUTH_RAYS_SOURCE_ID)
        if (antennaUpdate.zoomedOutRaysJson != null) {
            raysSource?.setGeoJson(antennaUpdate.zoomedOutRaysJson)
        } else {
            raysSource?.setGeoJson(zoomedOutRaysCol)
        }
        val dotsSource = style.getSourceAs<GeoJsonSource>(ZOOMED_OUT_AZIMUTH_DOTS_SOURCE_ID)
        if (antennaUpdate.zoomedOutDotsJson != null) {
            dotsSource?.setGeoJson(antennaUpdate.zoomedOutDotsJson)
        } else {
            dotsSource?.setGeoJson(zoomedOutDotsCol)
        }
        if (radioUpdate != null && radioMarkersSource != null) {
            radioMarkersMap = radioUpdate.markersById
            radioMarkersSource.setGeoJson(radioUpdate.markersCollection)
            radioRaysSource?.setGeoJson(radioUpdate.raysCollection)
            radioBridgeSource?.setGeoJson(radioUpdate.bridgeCollection)
            radioDotsSource?.setGeoJson(radioUpdate.dotsCollection)
        } else if (radioMarkersSource != null) {
            radioMarkersMap = emptyMap()
            val emptyCollection = FeatureCollection.fromFeatures(emptyArray())
            radioMarkersSource.setGeoJson(emptyCollection)
            radioRaysSource?.setGeoJson(emptyCollection)
            radioBridgeSource?.setGeoJson(emptyCollection)
            radioDotsSource?.setGeoJson(emptyCollection)
        }
    }

    val currentSignalQuestPoints by rememberUpdatedState(signalQuestCoveragePoints)
    val currentSpeedtestEntries by rememberUpdatedState(speedtestEntries)
    val currentSitePhotoMarkers by rememberUpdatedState(sitePhotoMarkers)
    val currentOnSignalQuestCoverageClick by rememberUpdatedState(onSignalQuestCoverageClick)
    val currentOnSpeedtestClick by rememberUpdatedState(onSpeedtestClick)
    val currentOnSitePhotoClick by rememberUpdatedState(onSitePhotoClick)

    LaunchedEffect(isStyleLoaded, styleGeneration, signalQuestCoveragePoints) {
        if (!isStyleLoaded) return@LaunchedEffect
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(SIGNALQUEST_COVERAGE_SOURCE_ID) ?: return@LaunchedEffect

        val collection = withContext(Dispatchers.Default) {
            val features = signalQuestCoveragePoints.mapIndexed { index, pt ->
                val colorInt = when {
                    pt.signalStrength == null -> android.graphics.Color.GRAY
                    pt.signalStrength >= -80f -> android.graphics.Color.parseColor("#1B7F2E")
                    pt.signalStrength >= -95f -> android.graphics.Color.parseColor("#66BB6A")
                    pt.signalStrength >= -105f -> android.graphics.Color.parseColor("#FDD835")
                    pt.signalStrength >= -115f -> android.graphics.Color.parseColor("#FB8C00")
                    else -> android.graphics.Color.parseColor("#E53935")
                }
                val colorHex = String.format(java.util.Locale.US, "#%06X", 0xFFFFFF and colorInt)
                Feature.fromGeometry(Point.fromLngLat(pt.longitude, pt.latitude)).apply {
                    addStringProperty("color", colorHex)
                    addNumberProperty("sqIndex", index)
                }
            }
            FeatureCollection.fromFeatures(features)
        }
        if (map.style !== style || !style.isFullyLoaded) return@LaunchedEffect
        source.setGeoJson(collection)
    }

    LaunchedEffect(isStyleLoaded, styleGeneration, speedtestEntries) {
        if (!isStyleLoaded) return@LaunchedEffect
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(SPEEDTESTS_SOURCE_ID) ?: return@LaunchedEffect

        val geolocated = speedtestEntries.filter { entry ->
            val lat = entry.latitude
            val lon = entry.longitude
            lat != null && lon != null && lat.isFinite() && lon.isFinite()
        }
        val bitmaps = withContext(Dispatchers.IO) {
            geolocated.associate { entry ->
                val iconId = "geotower-st-${entry.id}"
                iconId to fr.geotower.ui.screens.speedtests.SpeedtestMapOverlay.buildSpeedtestMarkerBitmap(context, entry)
            }
        }
        if (!safeAddStyleImages(map, style, bitmaps)) return@LaunchedEffect
        val features = geolocated.mapIndexedNotNull { index, entry ->
            val lat = entry.latitude ?: return@mapIndexedNotNull null
            val lon = entry.longitude ?: return@mapIndexedNotNull null
            Feature.fromGeometry(Point.fromLngLat(lon, lat)).apply {
                addStringProperty("iconId", "geotower-st-${entry.id}")
                addNumberProperty("stIndex", index)
            }
        }
        source.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    LaunchedEffect(isStyleLoaded, styleGeneration, sitePhotoMarkers) {
        if (!isStyleLoaded) return@LaunchedEffect
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(SITE_PHOTOS_SOURCE_ID) ?: return@LaunchedEffect

        if (sitePhotoMarkers.isEmpty()) {
            source.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            return@LaunchedEffect
        }

        val missingMarkers = sitePhotoMarkers.filter { marker ->
            val iconId = "geotower-sqphoto-${marker.physicalKey}-${marker.thumbnailUrl.hashCode()}"
            style.getImage(iconId) == null
        }

        val bitmaps = if (missingMarkers.isEmpty()) {
            emptyMap()
        } else {
            withContext(Dispatchers.IO) {
                val loaded = HashMap<String, Bitmap>()
                for (marker in missingMarkers) {
                    val iconId = "geotower-sqphoto-${marker.physicalKey}-${marker.thumbnailUrl.hashCode()}"
                    val bmp = SitePhotoMapOverlay.buildSitePhotoMarkerBitmap(context, marker.thumbnailUrl)
                    if (bmp != null) {
                        loaded[iconId] = bmp
                    }
                }
                loaded
            }
        }
        if (!safeAddStyleImages(map, style, bitmaps)) return@LaunchedEffect
        val features = sitePhotoMarkers.mapIndexedNotNull { index, marker ->
            val iconId = "geotower-sqphoto-${marker.physicalKey}-${marker.thumbnailUrl.hashCode()}"
            if (style.getImage(iconId) == null) return@mapIndexedNotNull null
            Feature.fromGeometry(Point.fromLngLat(marker.longitude, marker.latitude)).apply {
                addStringProperty("iconId", iconId)
                addNumberProperty("spIndex", index)
            }
        }
        source.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    val currentFhLinks by rememberUpdatedState(fhLinks)
    val currentOnFhLinkClick by rememberUpdatedState(onFhLinkClick)

    LaunchedEffect(
        isStyleLoaded,
        styleGeneration,
        fhLinks,
        AppConfig.showTechnoFH.value,
        AppConfig.showFhLinks.value,
        AppConfig.selectedOperatorKeys.value
    ) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect
        val source = style.getSourceAs<GeoJsonSource>(FH_LINKS_SOURCE_ID) ?: return@LaunchedEffect
        if ((!alwaysShowFhLinks && (!AppConfig.showTechnoFH.value || !AppConfig.showFhLinks.value)) || fhLinks.isEmpty()) {
            source.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
            return@LaunchedEffect
        }
        val activeOps = if (alwaysShowFhLinks) emptySet() else AppConfig.selectedOperatorKeys.value
        val collection = withContext(Dispatchers.Default) {
            val features = ArrayList<Feature>(fhLinks.size)
            fhLinks.forEachIndexed { index, link ->
                val opKeys = OperatorColors.keysFor(link.operatorLabel)
                val visibleKey = if (activeOps.isEmpty()) {
                    opKeys.firstOrNull()
                } else {
                    if (opKeys.isNotEmpty() && opKeys.none { it in activeOps }) return@forEachIndexed
                    opKeys.firstOrNull { it in activeOps }
                }
                val colorHex = visibleKey?.let { OperatorColors.specForKey(it)?.colorHex }
                    ?: OperatorColors.colorHex(link.operatorLabel, fallback = OperatorColors.UNKNOWN_HEX)
                val line = LineString.fromLngLats(
                    listOf(
                        Point.fromLngLat(link.lonA, link.latA),
                        Point.fromLngLat(link.lonB, link.latB)
                    )
                )
                features.add(
                    Feature.fromGeometry(line).apply {
                        addStringProperty("color", colorHex)
                        addNumberProperty("linkIndex", index)
                    }
                )
            }
            FeatureCollection.fromFeatures(features)
        }
        if (map.style !== style || !style.isFullyLoaded) return@LaunchedEffect
        source.setGeoJson(collection)
    }

    val currentOnMapClick by rememberUpdatedState(onMapClick)
    val currentOnSiteClick by rememberUpdatedState(onSiteClick)
    val currentOnSiteLongClick by rememberUpdatedState(onSiteLongClick)
    val currentOnRadioSiteClick by rememberUpdatedState(onRadioSiteClick)
    val currentOnRadioSiteLongClick by rememberUpdatedState(onRadioSiteLongClick)
    val currentOnMapLibreReady by rememberUpdatedState(onMapLibreReady)
    val currentOnMeasurePointClick by rememberUpdatedState(onMeasurePointClick)
    val currentOnMeasureSegmentClick by rememberUpdatedState(onMeasureSegmentClick)
    val currentIsMeasuringMode by rememberUpdatedState(isMeasuringMode)
    val currentIsFlat2D by rememberUpdatedState(isFlat2D)
    val currentMiniMapZoomScaling by rememberUpdatedState(miniMapZoomScaling)
    val currentGesturesEnabled by rememberUpdatedState(gesturesEnabled)
    val latestCircleRadiusPx by rememberUpdatedState(currentCircleRadiusPx)
    val currentOnUserInteraction by rememberUpdatedState(onUserInteraction)
    val currentOnRotationGesture by rememberUpdatedState(onRotationGesture)
    val currentOnCameraChange by rememberUpdatedState(onCameraChange)
    val currentOnViewportChanged by rememberUpdatedState(onViewportChanged)

    // Chargement initial dès que le style MapLibre est prêt, et rechargement explicite (recherche, time slider…)
    var hasLoadedInitialViewport by remember { mutableStateOf(false) }
    LaunchedEffect(isStyleLoaded, styleGeneration, mapLibreMapInstance, viewportReloadTrigger) {
        if (!isStyleLoaded) return@LaunchedEffect
        if (hasLoadedInitialViewport && viewportReloadTrigger <= 0L) return@LaunchedEffect
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val cam = map.cameraPosition
        val bounds = safeVisibleLatLngBounds(map)
        if (bounds != null) {
            hasLoadedInitialViewport = true
            currentOnViewportChanged(
                fr.geotower.utils.MapEngineConfig.mapLibreZoomToOsm(cam.zoom, context),
                bounds.latitudeNorth,
                bounds.longitudeEast,
                bounds.latitudeSouth,
                bounds.longitudeWest
            )
        }
    }

    val activeMeasureLabelCount = remember { intArrayOf(0) }
    LaunchedEffect(isStyleLoaded, styleGeneration, measureSegments, measurePoints) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect

        val prepared = withContext(Dispatchers.Default) {
            val lineFeatures = measureSegments.mapNotNull { seg ->
                if (seg.points.size < 2) return@mapNotNull null
                val line = LineString.fromLngLats(seg.points.map { (lat, lon) -> Point.fromLngLat(lon, lat) })
                Feature.fromGeometry(line)
            }
            val pointFeatures = measurePoints.map { pt ->
                Feature.fromGeometry(Point.fromLngLat(pt.longitude, pt.latitude)).apply {
                    addStringProperty("iconId", if (pt.isAnchor) MEASURE_ANCHOR_ICON_ID else MEASURE_POINT_ICON_ID)
                    addNumberProperty("pointIndex", pt.index)
                }
            }
            val labelBitmaps = ArrayList<Pair<String, Bitmap>>(measureSegments.size)
            val labelFeatures = measureSegments.mapIndexed { idx, seg ->
                val iconId = "geotower-measure-label-$idx"
                labelBitmaps.add(iconId to createMeasure3DLabelBitmap(context, seg.label))
                Feature.fromGeometry(Point.fromLngLat(seg.labelLon, seg.labelLat)).apply {
                    addStringProperty("iconId", iconId)
                    addNumberProperty("toIndex", seg.toIndex)
                }
            }
            Triple(
                FeatureCollection.fromFeatures(lineFeatures),
                FeatureCollection.fromFeatures(pointFeatures),
                labelBitmaps to FeatureCollection.fromFeatures(labelFeatures)
            )
        }

        val currentStyle = map.style ?: return@LaunchedEffect
        val prevCount = activeMeasureLabelCount[0]
        val newCount = measureSegments.size
        for (staleIdx in newCount until prevCount) {
            runCatching { currentStyle.removeImage("geotower-measure-label-$staleIdx") }
        }
        activeMeasureLabelCount[0] = newCount

        currentStyle.getSourceAs<GeoJsonSource>(MEASURE_LINES_SOURCE_ID)
            ?.setGeoJson(prepared.first)
        currentStyle.getSourceAs<GeoJsonSource>(MEASURE_POINTS_SOURCE_ID)
            ?.setGeoJson(prepared.second)

        val (labelBitmaps, labelCollection) = prepared.third
        labelBitmaps.forEach { (iconId, bmp) ->
            currentStyle.addImage(iconId, bmp)
            if (!bmp.isRecycled) bmp.recycle()
        }
        currentStyle.getSourceAs<GeoJsonSource>(MEASURE_LABELS_SOURCE_ID)
            ?.setGeoJson(labelCollection)
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                mapView.apply {
                    setOnTouchListener { view, event ->
                        if (currentMiniMapZoomScaling && currentGesturesEnabled) {
                            when (event.actionMasked) {
                                android.view.MotionEvent.ACTION_DOWN,
                                android.view.MotionEvent.ACTION_POINTER_DOWN,
                                android.view.MotionEvent.ACTION_MOVE -> {
                                    var p = view.parent
                                    while (p != null) {
                                        p.requestDisallowInterceptTouchEvent(true)
                                        p = p.parent
                                    }
                                }
                                android.view.MotionEvent.ACTION_UP,
                                android.view.MotionEvent.ACTION_CANCEL -> {
                                    var p = view.parent
                                    while (p != null) {
                                        p.requestDisallowInterceptTouchEvent(false)
                                        p = p.parent
                                    }
                                }
                            }
                        }
                        false
                    }
                    getMapAsync { map ->
                        mapLibreMapInstance = map
                        currentOnMapLibreReady?.invoke(map)

                        // Désactive les widgets natifs MapLibre (logo, attribution & boussole)
                        map.uiSettings.isLogoEnabled = false
                        map.uiSettings.isAttributionEnabled = false
                        map.uiSettings.isCompassEnabled = false
                        map.uiSettings.isScrollGesturesEnabled = gesturesEnabled
                        map.uiSettings.isZoomGesturesEnabled = gesturesEnabled
                        map.uiSettings.isDoubleTapGesturesEnabled = gesturesEnabled
                        map.uiSettings.isQuickZoomGesturesEnabled = gesturesEnabled
                        map.uiSettings.isTiltGesturesEnabled = gesturesEnabled && !isFlat2D
                        map.uiSettings.isRotateGesturesEnabled = gesturesEnabled && rotationEnabled
                        map.setMinZoomPreference(minMapZoom.coerceIn(2.0, 20.0))

                        val initialPosition = CameraPosition.Builder()
                            .target(LatLng(centerLat, centerLon))
                            .zoom(zoom.coerceIn(2.0, 20.0))
                            .tilt(targetTilt)
                            .bearing(bearing.toDouble())
                            .padding(0.0, 0.0, currentRightPaddingPx(), 0.0)
                            .build()
                        map.cameraPosition = initialPosition

                        // Détection des clics sur les étapes, antennes et clusters, ou la carte
                        map.addOnMapClickListener { latLng ->
                            val screenPoint = map.projection.toScreenLocation(latLng)
                            val touchSlop = 36f
                            val rect = RectF(
                                screenPoint.x - touchSlop,
                                screenPoint.y - touchSlop,
                                screenPoint.x + touchSlop,
                                screenPoint.y + touchSlop
                            )

                            // 0. Clic sur un sommet ou une pastille de distance de l'outil de mesure
                            val renderedMeasurePoints = map.queryRenderedFeatures(rect, MEASURE_POINTS_LAYER_ID)
                            if (renderedMeasurePoints.isNotEmpty()) {
                                val pointIndex = renderedMeasurePoints[0].getNumberProperty("pointIndex")?.toInt()
                                if (pointIndex != null && currentOnMeasurePointClick != null) {
                                    currentOnMeasurePointClick?.invoke(pointIndex)
                                    return@addOnMapClickListener true
                                }
                            }
                            val renderedMeasureLabels = map.queryRenderedFeatures(rect, MEASURE_LABELS_LAYER_ID)
                            if (renderedMeasureLabels.isNotEmpty()) {
                                val toIndex = renderedMeasureLabels[0].getNumberProperty("toIndex")?.toInt()
                                if (toIndex != null && currentOnMeasureSegmentClick != null) {
                                    currentOnMeasureSegmentClick?.invoke(toIndex)
                                    return@addOnMapClickListener true
                                }
                            }

                            // 1. Clic sur une étape de trajet (hors mode mesure)
                            if (!currentIsMeasuringMode) {
                                val renderedSteps = map.queryRenderedFeatures(rect, TRIP_STEPS_LAYER_ID)
                                if (renderedSteps.isNotEmpty()) {
                                    val stepIndex = renderedSteps[0].getNumberProperty("stepIndex")?.toInt()
                                    if (stepIndex != null && onStepClick != null) {
                                        onStepClick(stepIndex)
                                        return@addOnMapClickListener true
                                    }
                                }
                            }

                            // 1b. Clic sur une miniature speedtest (hors mode mesure)
                            if (!currentIsMeasuringMode && currentOnSpeedtestClick != null) {
                                val renderedSpeedtests = map.queryRenderedFeatures(rect, SPEEDTESTS_LAYER_ID)
                                if (renderedSpeedtests.isNotEmpty()) {
                                    val stIndex = renderedSpeedtests[0].getNumberProperty("stIndex")?.toInt()
                                    val geolocated = currentSpeedtestEntries.filter {
                                        val lat = it.latitude; val lon = it.longitude
                                        lat != null && lon != null && lat.isFinite() && lon.isFinite()
                                    }
                                    val clickedSt = stIndex?.let { geolocated.getOrNull(it) }
                                    if (clickedSt != null) {
                                        currentOnSpeedtestClick?.invoke(clickedSt)
                                        return@addOnMapClickListener true
                                    }
                                }
                            }

                            // 1c. Clic sur une miniature photo de site (hors mode mesure)
                            if (!currentIsMeasuringMode && currentOnSitePhotoClick != null) {
                                val renderedSitePhotos = map.queryRenderedFeatures(rect, SITE_PHOTOS_LAYER_ID)
                                if (renderedSitePhotos.isNotEmpty()) {
                                    val spIndex = renderedSitePhotos[0].getNumberProperty("spIndex")?.toInt()
                                    val clickedSitePhoto = spIndex?.let { currentSitePhotoMarkers.getOrNull(it) }
                                    if (clickedSitePhoto != null) {
                                        currentOnSitePhotoClick?.invoke(clickedSitePhoto)
                                        return@addOnMapClickListener true
                                    }
                                }
                            }

                            // 2. Clic sur antennes ou clusters (hitbox ronde 22dp centrée sur le marqueur, identique à Osmdroid)
                            val hitRadiusPx = 22f * context.resources.displayMetrics.density
                            val hitRect = RectF(
                                screenPoint.x - hitRadiusPx,
                                screenPoint.y - hitRadiusPx,
                                screenPoint.x + hitRadiusPx,
                                screenPoint.y + hitRadiusPx
                            )
                            val rendered = map.queryRenderedFeatures(hitRect, ANTENNAS_LAYER_ID, ZOOMED_OUT_AZIMUTH_DOTS_LAYER_ID, CLUSTERS_LAYER_ID)
                            if (rendered.isNotEmpty()) {
                                val feat = pickBestRenderedFeature(
                                    map = map,
                                    rendered = rendered,
                                    screenPoint = screenPoint,
                                    hitRadiusPx = hitRadiusPx,
                                    density = context.resources.displayMetrics.density,
                                    isFlat2D = currentIsFlat2D
                                )
                                if (feat != null) {
                                    val isCluster = feat.getBooleanProperty("isCluster") ?: false
                                    if (isCluster) {
                                        if (!currentIsMeasuringMode) {
                                            val geom = feat.geometry() as? Point
                                            if (geom != null) {
                                                val cam = map.cameraPosition
                                                map.animateCamera(
                                                    CameraUpdateFactory.newCameraPosition(
                                                        CameraPosition.Builder()
                                                            .target(LatLng(geom.latitude(), geom.longitude()))
                                                            .zoom(cam.zoom + 1.5)
                                                            .tilt(cam.tilt)
                                                            .bearing(cam.bearing)
                                                            .padding(0.0, 0.0, currentRightPaddingPx(), 0.0)
                                                            .build()
                                                    )
                                                )
                                                return@addOnMapClickListener true
                                            }
                                        }
                                    } else {
                                        val idAnfr = feat.getStringProperty("idAnfr")
                                        val match = sitesMap[idAnfr] ?: antennas.find { it.idAnfr == idAnfr }
                                        if (match != null) {
                                            currentOnSiteClick(match)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                }
                            }

                            // 2a-bis. Clic sur un marqueur ou cluster radio annexe (FM, DAB+, TV, PMR…)
                            val renderedRadio = map.queryRenderedFeatures(hitRect, RADIO_MARKERS_LAYER_ID)
                            if (renderedRadio.isNotEmpty()) {
                                val radioFeat = pickBestRenderedFeature(
                                    map = map,
                                    rendered = renderedRadio,
                                    screenPoint = screenPoint,
                                    hitRadiusPx = hitRadiusPx,
                                    density = context.resources.displayMetrics.density,
                                    isFlat2D = true
                                )
                                if (radioFeat != null) {
                                    val isCluster = radioFeat.getBooleanProperty("isCluster") ?: false
                                    if (isCluster) {
                                        if (!currentIsMeasuringMode) {
                                            val geom = radioFeat.geometry() as? Point
                                            if (geom != null) {
                                                val cam = map.cameraPosition
                                                map.animateCamera(
                                                    CameraUpdateFactory.newCameraPosition(
                                                        CameraPosition.Builder()
                                                            .target(LatLng(geom.latitude(), geom.longitude()))
                                                            .zoom(cam.zoom + 1.5)
                                                            .tilt(cam.tilt)
                                                            .bearing(cam.bearing)
                                                            .padding(0.0, 0.0, currentRightPaddingPx(), 0.0)
                                                            .build()
                                                    )
                                                )
                                                return@addOnMapClickListener true
                                            }
                                        }
                                    } else {
                                        val radioId = radioFeat.getStringProperty("radioId")
                                        val match = radioId?.let { radioMarkersMap[it] }
                                        if (match != null && currentOnRadioSiteClick != null) {
                                            currentOnRadioSiteClick?.invoke(match)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                }
                            }

                            // 2b. Clic sur une liaison FH (hors mode mesure)
                            if (!currentIsMeasuringMode) {
                                val renderedFhLinks = map.queryRenderedFeatures(rect, FH_LINKS_LAYER_ID)
                                if (renderedFhLinks.isNotEmpty()) {
                                    val linkIndex = renderedFhLinks[0].getNumberProperty("linkIndex")?.toInt()
                                    val clickedLink = linkIndex?.let { currentFhLinks.getOrNull(it) }
                                    if (clickedLink != null && currentOnFhLinkClick != null) {
                                        currentOnFhLinkClick?.invoke(clickedLink)
                                        return@addOnMapClickListener true
                                    }
                                }

                                // 2c. Clic sur un point de couverture SignalQuest
                                if (currentOnSignalQuestCoverageClick != null) {
                                    val renderedSq = map.queryRenderedFeatures(rect, SIGNALQUEST_COVERAGE_LAYER_ID)
                                    if (renderedSq.isNotEmpty()) {
                                        val sqIndex = renderedSq[0].getNumberProperty("sqIndex")?.toInt()
                                        val clickedSq = sqIndex?.let { currentSignalQuestPoints.getOrNull(it) }
                                        if (clickedSq != null) {
                                            currentOnSignalQuestCoverageClick?.invoke(clickedSq)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                }
                            }

                            // 3. Clic sur la carte libre (ex: ajout d'étape manuelle en édition)
                            if (currentOnMapClick != null) {
                                currentOnMapClick?.invoke(latLng.latitude, latLng.longitude)
                                return@addOnMapClickListener true
                            }

                            false
                        }

                        // Appui long sur une antenne ou un site radio annexe (ex: masquer un site)
                        map.addOnMapLongClickListener { latLng ->
                            val longClickHandler = currentOnSiteLongClick
                            val radioLongClickHandler = currentOnRadioSiteLongClick
                            if (longClickHandler == null && radioLongClickHandler == null) {
                                return@addOnMapLongClickListener false
                            }
                            val screenPoint = map.projection.toScreenLocation(latLng)
                            val hitRadiusPx = 22f * context.resources.displayMetrics.density
                            val hitRect = RectF(
                                screenPoint.x - hitRadiusPx,
                                screenPoint.y - hitRadiusPx,
                                screenPoint.x + hitRadiusPx,
                                screenPoint.y + hitRadiusPx
                            )
                            if (longClickHandler != null) {
                                val rendered = map.queryRenderedFeatures(hitRect, ANTENNAS_LAYER_ID, ZOOMED_OUT_AZIMUTH_DOTS_LAYER_ID)
                                if (rendered.isNotEmpty()) {
                                    val feat = pickBestRenderedFeature(
                                        map = map,
                                        rendered = rendered,
                                        screenPoint = screenPoint,
                                        hitRadiusPx = hitRadiusPx,
                                        density = context.resources.displayMetrics.density,
                                        isFlat2D = currentIsFlat2D
                                    )
                                    val idAnfr = feat?.getStringProperty("idAnfr")
                                    val match = idAnfr?.let { sitesMap[it] ?: antennas.find { ant -> ant.idAnfr == it } }
                                    if (match != null) {
                                        longClickHandler(match)
                                        return@addOnMapLongClickListener true
                                    }
                                }
                            }
                            if (radioLongClickHandler != null) {
                                val renderedRadio = map.queryRenderedFeatures(hitRect, RADIO_MARKERS_LAYER_ID)
                                if (renderedRadio.isNotEmpty()) {
                                    val radioFeat = pickBestRenderedFeature(
                                        map = map,
                                        rendered = renderedRadio,
                                        screenPoint = screenPoint,
                                        hitRadiusPx = hitRadiusPx,
                                        density = context.resources.displayMetrics.density,
                                        isFlat2D = true
                                    )
                                    if (radioFeat != null && radioFeat.getBooleanProperty("isCluster") != true) {
                                        val radioId = radioFeat.getStringProperty("radioId")
                                        val match = radioId?.let { radioMarkersMap[it] }
                                        if (match != null) {
                                            radioLongClickHandler(match)
                                            return@addOnMapLongClickListener true
                                        }
                                    }
                                }
                            }
                            false
                        }

                        // Détection de l'interaction utilisateur pour libérer le suivi caméra
                        map.addOnCameraMoveStartedListener { reason ->
                            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                                swoopToken++
                                isRecenterAnimating = false
                                currentOnUserInteraction?.invoke()
                            }
                        }

                        // Détection de la rotation à deux doigts pour libérer le mode boussole
                        map.addOnRotateListener(object : MapLibreMap.OnRotateListener {
                            override fun onRotateBegin(detector: org.maplibre.android.gestures.RotateGestureDetector) {
                                currentOnRotationGesture?.invoke()
                            }

                            override fun onRotate(detector: org.maplibre.android.gestures.RotateGestureDetector) {}

                            override fun onRotateEnd(detector: org.maplibre.android.gestures.RotateGestureDetector) {}
                        })

                        var lastReportedMoveBearing = bearing
                        var lastReportedMoveMs = 0L

                        map.addOnCameraMoveListener {
                            val cam = map.cameraPosition
                            val target = cam.target
                            val currentBearing = cam.bearing.toFloat()
                            if (!currentIsFlat2D) {
                                (map.style?.getLayer(ANTENNAS_AZIMUTHS_LAYER_ID) as? SymbolLayer)?.setProperties(
                                    PropertyFactory.iconRotate(-currentBearing),
                                    PropertyFactory.iconOffset(
                                        azimuthOffsetExpression(currentBearing, latestCircleRadiusPx, density)
                                    )
                                )
                                (map.style?.getLayer(RADIO_AZIMUTHS_3D_LAYER_ID) as? SymbolLayer)?.setProperties(
                                    PropertyFactory.iconRotate(-currentBearing),
                                    PropertyFactory.iconOffset(
                                        azimuthOffsetExpression(currentBearing, latestCircleRadiusPx, density)
                                    )
                                )
                            }
                            val nowMs = android.os.SystemClock.elapsedRealtime()
                            val rawDiff = kotlin.math.abs(currentBearing - lastReportedMoveBearing) % 360f
                            val angularDiff = if (rawDiff > 180f) 360f - rawDiff else rawDiff
                            if (target != null && angularDiff >= 1.5f && nowMs - lastReportedMoveMs >= 66L) {
                                lastReportedMoveBearing = currentBearing
                                lastReportedMoveMs = nowMs
                                currentOnCameraChange(
                                    target.latitude,
                                    target.longitude,
                                    cam.zoom,
                                    currentBearing
                                )
                            }
                        }

                        // Notification de déplacement caméra pour mise à jour viewport et rechargement des antennes
                        map.addOnCameraIdleListener {
                            val cam = map.cameraPosition
                            val target = cam.target
                            if (target != null) {
                                lastReportedMoveBearing = cam.bearing.toFloat()
                                currentOnCameraChange(
                                    target.latitude,
                                    target.longitude,
                                    cam.zoom,
                                    cam.bearing.toFloat()
                                )
                                val bounds = safeVisibleLatLngBounds(map)
                                if (bounds != null) {
                                    currentOnViewportChanged(
                                        fr.geotower.utils.MapEngineConfig.mapLibreZoomToOsm(cam.zoom, context),
                                        bounds.latitudeNorth,
                                        bounds.longitudeEast,
                                        bounds.latitudeSouth,
                                        bounds.longitudeWest
                                    )
                                }
                            }
                        }
                    }
                }
            }
        )

        // Fil animé des chevrons de direction directement dans la couche MapLibre : ainsi les
        // chevrons partagent la même projection et la même passe OpenGL que le tracé, sans jamais
        // se décrocher lors d'un déplacement ou d'un zoom de la carte.
        LaunchedEffect(isStyleLoaded, styleGeneration, tripMode, tripPlan, mapLibreMapInstance) {
            val plan = tripPlan
            if (!isStyleLoaded || tripMode == TRIP_MODE_FOLLOW || plan == null) return@LaunchedEffect
            val map = mapLibreMapInstance ?: return@LaunchedEffect
            val style = map.style ?: return@LaunchedEffect
            val arrowsSource = style.getSourceAs<GeoJsonSource>(TRIP_ARROWS_SOURCE_ID) ?: return@LaunchedEffect
            val track = withContext(Dispatchers.Default) { tripFlowTrack(plan) }
            if (track.size < 2) {
                arrowsSource.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
                return@LaunchedEffect
            }

            val lastIndex = track.size - 1
            val fadeSpan = TRIP_FLOW_STRIDE.toFloat()
            val startNanos = withFrameNanos { it }
            var lastFrameNanos = 0L

            while (isActive) {
                withFrameNanos { nowNanos ->
                    if (lastFrameNanos != 0L && nowNanos - lastFrameNanos < 30_000_000L) {
                        return@withFrameNanos
                    }
                    lastFrameNanos = nowNanos

                    val elapsedMs = (nowNanos - startNanos) / 1_000_000L
                    val flowCursor = (elapsedMs % TRIP_FLOW_CYCLE_MS).toFloat() / TRIP_FLOW_CYCLE_MS.toFloat()
                    val advance = flowCursor * TRIP_FLOW_STRIDE
                    val ratio = advance - advance.toInt()

                    val features = ArrayList<Feature>(track.size / TRIP_FLOW_STRIDE + 2)
                    var position = advance
                    while (position < lastIndex) {
                        val base = position.toInt()
                        val from = track[base]
                        val to = track[base + 1]
                        val lat = from.latitude + (to.latitude - from.latitude) * ratio
                        val lon = from.longitude + (to.longitude - from.longitude) * ratio
                        val alpha = minOf(
                            1f,
                            position / fadeSpan,
                            (lastIndex - position) / fadeSpan
                        ).coerceIn(0f, 1f)

                        val feat = Feature.fromGeometry(Point.fromLngLat(lon, lat))
                        feat.addNumberProperty("bearing", from.bearingDegrees.toFloat())
                        feat.addNumberProperty("alpha", alpha)
                        features.add(feat)

                        position += TRIP_FLOW_STRIDE
                    }
                    arrowsSource.setGeoJson(FeatureCollection.fromFeatures(features))
                }
            }
        }
    }
}

data class Measure3DSegment(
    val toIndex: Int,
    val points: List<Pair<Double, Double>>,
    val label: String,
    val labelLat: Double,
    val labelLon: Double
)

data class Measure3DPoint(
    val index: Int,
    val latitude: Double,
    val longitude: Double,
    val isAnchor: Boolean
)

private fun createMeasure3DPointBitmap(context: android.content.Context, highlight: Boolean): Bitmap {
    val density = context.resources.displayMetrics.density
    val visibleDiameter = (if (highlight) 24f else 15f) * density
    val touchDiameter = (if (highlight) 44f else 34f) * density
    val sizePx = touchDiameter.toInt().coerceAtLeast(24)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = sizePx / 2f
    val ringWidth = visibleDiameter / 6f
    val radius = visibleDiameter / 2f - ringWidth
    val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#3B5998")
        style = android.graphics.Paint.Style.FILL
    }
    val ringPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = ringWidth
    }
    canvas.drawCircle(center, center, radius, fillPaint)
    if (highlight) {
        val holePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawCircle(center, center, radius * 0.42f, holePaint)
    }
    canvas.drawCircle(center, center, radius, ringPaint)
    return bitmap
}

private fun createMeasure3DLabelBitmap(context: android.content.Context, text: String): Bitmap {
    val density = context.resources.displayMetrics.density
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 13f * density
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    val textWidth = paint.measureText(text)
    val padX = (14f * density).toInt()
    val width = (textWidth + padX * 2).toInt().coerceAtLeast((56f * density).toInt())
    val height = (26f * density).toInt().coerceAtLeast(36)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val rectPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#3B5998")
        style = android.graphics.Paint.Style.FILL
    }
    val radius = 10f * density
    canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, rectPaint)
    canvas.drawText(
        text,
        width / 2f,
        height / 2f - (paint.ascent() + paint.descent()) / 2f,
        paint
    )
    return bitmap
}

/**
 * Retourne les bornes visibles MapLibre de manière sûre, même lors d'un dézoom extrême ou d'une
 * inclinaison 3D où les coins supérieurs dépassent l'horizon.
 */
private fun safeVisibleLatLngBounds(map: MapLibreMap): LatLngBounds? {
    val bounds = try {
        map.projection.visibleRegion.latLngBounds
    } catch (_: Throwable) {
        return null
    }
    val north = bounds.latitudeNorth
    val south = bounds.latitudeSouth
    val east = bounds.longitudeEast
    val west = bounds.longitudeWest
    if (!north.isFinite() || !south.isFinite() || !east.isFinite() || !west.isFinite()) return null
    if (north <= south) return null
    return bounds
}

/**
 * Ajoute les bitmaps manquants au style MapLibre uniquement si le style est toujours actif et chargé
 * et que les bitmaps n'ont pas été recyclés.
 */
private const val STYLE_IMAGE_UPLOAD_BATCH_SIZE = 16

private fun safeAddStyleImages(
    map: MapLibreMap,
    style: Style,
    images: Map<String, Bitmap>
): Boolean {
    if (map.style !== style || !style.isFullyLoaded) return false
    val batch = HashMap<String, Bitmap>(STYLE_IMAGE_UPLOAD_BATCH_SIZE)
    for ((id, bmp) in images) {
        if (bmp.isRecycled || style.getImage(id) != null) continue
        batch[id] = bmp
        if (batch.size >= STYLE_IMAGE_UPLOAD_BATCH_SIZE) {
            if (map.style !== style || !style.isFullyLoaded) return false
            style.addImages(batch)
            batch.clear()
        }
    }
    if (batch.isNotEmpty()) {
        if (map.style !== style || !style.isFullyLoaded) return false
        style.addImages(batch)
    }
    return map.style === style && style.isFullyLoaded
}

/**
 * Sélectionne le marqueur ou cluster le plus proche du point touché. En 3D, les pylônes sont
 * ancrés par le bas (`ICON_ANCHOR_BOTTOM`) : le cercle cliquable se trouve au-dessus de la base.
 */
private fun pickBestRenderedFeature(
    map: MapLibreMap,
    rendered: List<Feature>,
    screenPoint: android.graphics.PointF,
    hitRadiusPx: Float,
    density: Float,
    isFlat2D: Boolean
): Feature? {
    val maxHitSq = hitRadiusPx * hitRadiusPx
    val maxPylonAbovePx = 95f * density
    return rendered
        .mapNotNull { candidate ->
            val geom = candidate.geometry() as? Point ?: return@mapNotNull null
            val pt = map.projection.toScreenLocation(LatLng(geom.latitude(), geom.longitude()))
            val dx = pt.x - screenPoint.x
            val dy = pt.y - screenPoint.y
            val distSq = dx * dx + dy * dy
            val isCluster = candidate.getBooleanProperty("isCluster") ?: false
            val matches = if (isFlat2D || isCluster) {
                distSq <= maxHitSq
            } else {
                kotlin.math.abs(dx) <= hitRadiusPx && dy in -hitRadiusPx..maxPylonAbovePx
            }
            if (matches) candidate to distSq else null
        }
        .minByOrNull { it.second }
        ?.first
}
