package fr.geotower.widget

import android.content.Context
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.graphics.ColorUtils
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapUtils
import fr.geotower.utils.OperatorColors
import org.mapsforge.map.android.graphics.AndroidGraphicFactory
import org.mapsforge.map.rendertheme.InternalRenderTheme
import org.osmdroid.mapsforge.MapsForgeTileSource
import org.osmdroid.util.MapTileIndex
import fr.geotower.utils.AppFileLog
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sinh

internal const val PREF_WIDGET_MAP_IMAGE_PATH = "widget_map_image_path"
internal const val PREF_WIDGET_MAP_IMAGE_WIDE_PATH = "widget_map_image_wide_path"
internal const val PREF_WIDGET_MAP_IMAGE_SQUARE_PATH = "widget_map_image_square_path"
internal const val PREF_WIDGET_MAP_IMAGE_WIDE_EXPANDED_PATH = "widget_map_image_wide_expanded_path"
internal const val PREF_WIDGET_MAP_IMAGE_SQUARE_EXPANDED_PATH = "widget_map_image_square_expanded_path"
internal const val PREF_WIDGET_MAP_SITE_COUNT = "widget_map_site_count"
internal const val PREF_WIDGET_MAP_CENTER_LAT = "widget_map_center_lat"
internal const val PREF_WIDGET_MAP_CENTER_LON = "widget_map_center_lon"

private const val MAP_RENDER_LOG_TAG = "GeoTowerCarMap"

data class WidgetMapData(
    val userLat: Double,
    val userLon: Double,
    val sites: List<WidgetMapSiteData>
)

data class WidgetMapSiteData(
    val id: String,
    val operatorKeys: List<String>,
    val distanceMeters: Float,
    val distanceLabel: String,
    val latitude: Double,
    val longitude: Double,
    val hasOutage: Boolean = false,
    val antennas: List<WidgetMapAntennaData> = emptyList()
)

data class WidgetMapAntennaData(
    val id: String,
    val operatorName: String?,
    val azimuts: String?,
    val azimutsFh: String?
)

data class WidgetMapImagePaths(
    val widePath: String,
    val squarePath: String,
    val wideExpandedPath: String,
    val squareExpandedPath: String
)

data class WidgetRouteStepData(
    val number: Int,
    val latitude: Double,
    val longitude: Double,
    val visited: Boolean,
    val isNext: Boolean
)

data class WidgetMapRenderOptions(
    val defaultOperator: String,
    val showAzimuths: Boolean,
    val showAzimuthCones: Boolean,
    val showTechnoFh: Boolean,
    /** Permet d'isoler le pipeline de fond du dessin des sites pendant un diagnostic Android Auto. */
    val drawSiteOverlays: Boolean = true,
    /** Dessine la position utilisateur et le trait dans la bitmap (false si dessinés en surimpression temps réel). */
    val drawUserOverlay: Boolean = true,
    /** Cible optionnelle (lat, lon) pour tracer la ligne directe depuis la position utilisateur. */
    val userPathTarget: Pair<Double, Double>? = null,
    /** Couleur ARGB optionnelle du point de localisation et du trait vers l'antenne. */
    val userLocationColor: Int? = null,
    /** Segments du trajet (liste de polylignes lat/lon) à afficher sur la carte voiture. */
    val routeSegments: List<List<Pair<Double, Double>>> = emptyList(),
    /** Étapes numérotées du trajet à dessiner sur la carte voiture. */
    val routeSteps: List<WidgetRouteStepData> = emptyList()
)

/** Caméra persistante de la carte voiture, exprimée en centre géographique et niveau de zoom. */
data class WidgetMapCamera(
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Int
)

object AntennaMapWidgetRenderer {
    private const val TILE_SIZE = 256
    private const val METERS_PER_DEGREE_LAT = 111_320.0
    private const val MIN_ZOOM = 4
    private const val MAX_ZOOM = 17
    private const val WIDGET_TILE_CACHE_MAX_BYTES = 20L * 1024L * 1024L
    private const val WIDGET_TILE_CACHE_MAX_AGE_MS = 14L * 24L * 3600L * 1000L
    private val tileExecutor = java.util.concurrent.Executors.newFixedThreadPool(6)
    private val tileMemoryCache = object : android.util.LruCache<String, Bitmap>(8 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    fun clearMemoryCache() {
        tileMemoryCache.evictAll()
    }

    fun pruneTileDiskCache(context: Context) {
        runCatching {
            val root = File(context.cacheDir, "widget_tiles")
            if (!root.exists()) return
            val now = System.currentTimeMillis()
            val files = root.walkTopDown().filter { it.isFile }.toMutableList()
            var totalBytes = 0L
            val surviving = ArrayList<File>(files.size)
            for (file in files) {
                if (now - file.lastModified() > WIDGET_TILE_CACHE_MAX_AGE_MS) {
                    file.delete()
                } else {
                    totalBytes += file.length()
                    surviving.add(file)
                }
            }
            if (totalBytes > WIDGET_TILE_CACHE_MAX_BYTES) {
                surviving.sortBy { it.lastModified() }
                for (file in surviving) {
                    if (totalBytes <= WIDGET_TILE_CACHE_MAX_BYTES * 3 / 4) break
                    val len = file.length()
                    if (file.delete()) totalBytes -= len
                }
            }
        }
    }
    private val WIDE_SPEC = RenderSpec(
        fileSuffix = "wide",
        width = 1280,
        height = 768,
        logicalWidth = 640,
        logicalHeight = 384,
        paddingPx = 72.0,
        viewportScale = 1.0,
        renderZoomBoost = 1
    )
    private val WIDE_EXPANDED_SPEC = RenderSpec(
        fileSuffix = "wide_expanded",
        width = 1280,
        height = 768,
        logicalWidth = 640,
        logicalHeight = 384,
        paddingPx = 72.0,
        viewportScale = 1.3,
        renderZoomBoost = 2
    )
    private val SQUARE_SPEC = RenderSpec(
        fileSuffix = "square",
        width = 960,
        height = 960,
        logicalWidth = 480,
        logicalHeight = 480,
        paddingPx = 72.0,
        viewportScale = 1.0,
        renderZoomBoost = 1
    )
    private val SQUARE_EXPANDED_SPEC = RenderSpec(
        fileSuffix = "square_expanded",
        width = 960,
        height = 960,
        logicalWidth = 480,
        logicalHeight = 480,
        paddingPx = 72.0,
        viewportScale = 1.3,
        renderZoomBoost = 2
    )

    private fun defaultRenderOptions(): WidgetMapRenderOptions {
        return WidgetMapRenderOptions(
            defaultOperator = AppConfig.defaultOperator.value,
            showAzimuths = AppConfig.showAzimuths.value,
            showAzimuthCones = AppConfig.showAzimuthsCone.value,
            showTechnoFh = AppConfig.showTechnoFH.value
        )
    }

    fun renderAndSaveVariants(
        context: Context,
        data: WidgetMapData,
        mapProvider: Int,
        ignStyle: Int,
        options: WidgetMapRenderOptions = defaultRenderOptions()
    ): WidgetMapImagePaths {
        return WidgetMapImagePaths(
            widePath = renderAndSave(context, data, mapProvider, ignStyle, WIDE_SPEC, options),
            squarePath = renderAndSave(context, data, mapProvider, ignStyle, SQUARE_SPEC, options),
            wideExpandedPath = renderAndSave(context, data, mapProvider, ignStyle, WIDE_EXPANDED_SPEC, options),
            squareExpandedPath = renderAndSave(context, data, mapProvider, ignStyle, SQUARE_EXPANDED_SPEC, options)
        )
    }

    /**
     * Rend une carte directement dans une surface Android Auto.
     *
     * La surface n'a pas les dimensions fixes d'un widget : on réutilise donc exactement le
     * moteur de tuiles et les marqueurs du widget avec une spécification adaptée à la surface.
     */
    data class SurfaceRenderResult(
        val bitmap: Bitmap,
        val hasMissingTiles: Boolean
    )

    fun renderForSurfaceWithStatus(
        context: Context,
        data: WidgetMapData,
        mapProvider: Int,
        ignStyle: Int,
        width: Int,
        height: Int,
        options: WidgetMapRenderOptions,
        camera: WidgetMapCamera? = null,
        drawBaseTiles: Boolean = true,
        allowNetwork: Boolean = true
    ): SurfaceRenderResult {
        return renderInternal(
            context = context,
            data = data,
            mapProvider = mapProvider,
            ignStyle = ignStyle,
            spec = surfaceRenderSpec(width, height),
            options = options,
            camera = camera,
            drawBaseTiles = drawBaseTiles,
            allowNetwork = allowNetwork
        )
    }

    fun renderForSurface(
        context: Context,
        data: WidgetMapData,
        mapProvider: Int,
        ignStyle: Int,
        width: Int,
        height: Int,
        options: WidgetMapRenderOptions,
        camera: WidgetMapCamera? = null,
        drawBaseTiles: Boolean = true,
        allowNetwork: Boolean = true
    ): Bitmap {
        return renderInternal(
            context = context,
            data = data,
            mapProvider = mapProvider,
            ignStyle = ignStyle,
            spec = surfaceRenderSpec(width, height),
            options = options,
            camera = camera,
            drawBaseTiles = drawBaseTiles,
            allowNetwork = allowNetwork
        ).bitmap
    }

    fun initialSurfaceCamera(data: WidgetMapData, width: Int, height: Int): WidgetMapCamera {
        val viewport = widgetViewport(data, surfaceRenderSpec(width, height), MAX_ZOOM)
        return WidgetMapCamera(viewport.centerLat, viewport.centerLon, viewport.logicalZoom)
    }

    fun panSurfaceCamera(camera: WidgetMapCamera, distanceX: Float, distanceY: Float): WidgetMapCamera {
        val worldSize = (1 shl camera.zoom) * TILE_SIZE.toDouble()
        val centerX = lonToPixelX(camera.centerLon, camera.zoom) + distanceX
        val centerY = latToPixelY(camera.centerLat, camera.zoom) + distanceY
        val wrappedX = ((centerX % worldSize) + worldSize) % worldSize
        return camera.copy(
            centerLat = pixelYToLat(centerY, camera.zoom).coerceIn(-85.05112878, 85.05112878),
            centerLon = pixelXToLon(wrappedX, camera.zoom)
        )
    }

    fun zoomSurfaceCamera(
        camera: WidgetMapCamera,
        zoomDelta: Int,
        width: Int = 0,
        height: Int = 0,
        stableArea: Rect? = null,
        minZoom: Int = MIN_ZOOM
    ): WidgetMapCamera {
        val nextZoom = (camera.zoom + zoomDelta).coerceIn(minZoom.coerceAtLeast(MIN_ZOOM), MAX_ZOOM)
        if (stableArea == null || stableArea.isEmpty || width <= 0 || height <= 0) {
            return camera.copy(zoom = nextZoom)
        }
        val shiftX = stableArea.exactCenterX() - width / 2f
        val shiftY = stableArea.exactCenterY() - height / 2f
        if (kotlin.math.abs(shiftX) < 1f && kotlin.math.abs(shiftY) < 1f) {
            return camera.copy(zoom = nextZoom)
        }
        val focused = panSurfaceCamera(camera, shiftX, shiftY)
        return offsetCameraForStableArea(focused.copy(zoom = nextZoom), width, height, stableArea)
    }

    fun fitZoomForPoints(
        points: List<Pair<Double, Double>>,
        width: Int,
        height: Int,
        stableArea: Rect? = null,
        maxZoom: Int = MAX_ZOOM
    ): Int {
        val safeWidth = width.coerceAtLeast(1)
        val safeHeight = height.coerceAtLeast(1)
        val areaWidth = stableArea?.width()?.takeIf { it > 0 } ?: safeWidth
        val areaHeight = stableArea?.height()?.takeIf { it > 0 } ?: safeHeight
        val padding = minOf(56.0, areaWidth / 8.0, areaHeight / 8.0)
        return if (points.size <= 1) {
            maxZoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        } else {
            (maxZoom.coerceAtMost(MAX_ZOOM) downTo MIN_ZOOM).firstOrNull { candidateZoom ->
                val bounds = pixelBounds(points, candidateZoom)
                bounds.width <= areaWidth - padding * 2.0 &&
                    bounds.height <= areaHeight - padding * 2.0
            } ?: MIN_ZOOM
        }
    }

    fun surfaceCameraForPoints(
        points: List<Pair<Double, Double>>,
        width: Int,
        height: Int,
        stableArea: Rect? = null,
        maxZoom: Int = MAX_ZOOM,
        zoomOffset: Int = 0,
        minZoom: Int = MIN_ZOOM
    ): WidgetMapCamera {
        val safeWidth = width.coerceAtLeast(1)
        val safeHeight = height.coerceAtLeast(1)
        val fitZoom = fitZoomForPoints(points, safeWidth, safeHeight, stableArea, maxZoom)
        val bounds = pixelBounds(points, fitZoom)
        val targetLat = pixelYToLat(bounds.centerY, fitZoom)
        val targetLon = pixelXToLon(bounds.centerX, fitZoom)
        val effectiveZoom = (fitZoom + zoomOffset).coerceIn(minZoom.coerceAtLeast(MIN_ZOOM), MAX_ZOOM)
        return offsetCameraForStableArea(
            WidgetMapCamera(targetLat, targetLon, effectiveZoom),
            safeWidth,
            safeHeight,
            stableArea
        )
    }

    fun surfaceCameraCenteredOn(
        latitude: Double,
        longitude: Double,
        zoom: Int = 17,
        width: Int,
        height: Int,
        stableArea: Rect? = null
    ): WidgetMapCamera {
        val safeCamera = WidgetMapCamera(
            centerLat = latitude.coerceIn(-85.05112878, 85.05112878),
            centerLon = longitude,
            zoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        )
        return offsetCameraForStableArea(safeCamera, width.coerceAtLeast(1), height.coerceAtLeast(1), stableArea)
    }

    private fun offsetCameraForStableArea(
        camera: WidgetMapCamera,
        width: Int,
        height: Int,
        stableArea: Rect?
    ): WidgetMapCamera {
        if (stableArea == null || stableArea.isEmpty) return camera
        val shiftX = stableArea.exactCenterX() - width / 2f
        val shiftY = stableArea.exactCenterY() - height / 2f
        if (kotlin.math.abs(shiftX) < 1f && kotlin.math.abs(shiftY) < 1f) return camera
        return panSurfaceCamera(camera, -shiftX, -shiftY)
    }

    private fun surfaceRenderSpec(width: Int, height: Int): RenderSpec {
        val safeWidth = width.coerceAtLeast(1)
        val safeHeight = height.coerceAtLeast(1)
        return RenderSpec(
            fileSuffix = "surface",
            width = safeWidth,
            height = safeHeight,
            logicalWidth = safeWidth,
            logicalHeight = safeHeight,
            paddingPx = minOf(72.0, safeWidth / 8.0, safeHeight / 8.0),
            viewportScale = 1.0,
            renderZoomBoost = 1
        )
    }

    private fun renderAndSave(
        context: Context,
        data: WidgetMapData,
        mapProvider: Int,
        ignStyle: Int,
        spec: RenderSpec,
        options: WidgetMapRenderOptions
    ): String {
        val dir = File(context.filesDir, "widgets")
        if (!dir.exists()) dir.mkdirs()

        val file = File(dir, "antenna_map_widget_${spec.fileSuffix}.png")
        val bitmap = render(context, data, mapProvider, ignStyle, spec, options)
        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, output)
        }
        bitmap.recycle()
        return file.absolutePath
    }

    private fun render(
        context: Context,
        data: WidgetMapData,
        mapProvider: Int,
        ignStyle: Int,
        spec: RenderSpec = WIDE_SPEC,
        options: WidgetMapRenderOptions = defaultRenderOptions(),
        camera: WidgetMapCamera? = null,
        drawBaseTiles: Boolean = true,
        allowNetwork: Boolean = true
    ): Bitmap = renderInternal(
        context = context,
        data = data,
        mapProvider = mapProvider,
        ignStyle = ignStyle,
        spec = spec,
        options = options,
        camera = camera,
        drawBaseTiles = drawBaseTiles,
        allowNetwork = allowNetwork
    ).bitmap

    private fun renderInternal(
        context: Context,
        data: WidgetMapData,
        mapProvider: Int,
        ignStyle: Int,
        spec: RenderSpec = WIDE_SPEC,
        options: WidgetMapRenderOptions = defaultRenderOptions(),
        camera: WidgetMapCamera? = null,
        drawBaseTiles: Boolean = true,
        allowNetwork: Boolean = true
    ): SurfaceRenderResult {
        val bitmap = Bitmap.createBitmap(spec.width, spec.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val density = spec.width.toFloat() / spec.logicalWidth
        AppFileLog.i(
            MAP_RENDER_LOG_TAG,
            "Rendu démarré: sourceDemandée=$mapProvider, ignStyle=$ignStyle, " +
                "fond=$drawBaseTiles, bitmap=${spec.width}x${spec.height}, " +
                "sites=${data.sites.size}, antennes=${data.sites.sumOf { it.antennas.size }}, " +
                "sitesSurCarte=${options.drawSiteOverlays}, " +
                "caméra=${camera ?: "automatique"}"
        )
        // Le fond de secours est posé avant les tuiles : une tuile manquante ou un fournisseur
        // momentanément indisponible ne laisse jamais une bitmap transparente sur la surface.
        drawFallbackBackground(canvas, density, spec)
        val tileSource = if (drawBaseTiles) {
            runCatching { tileSourceFor(context, mapProvider, ignStyle) }
                .onFailure {
                    AppFileLog.e(MAP_RENDER_LOG_TAG, "Sélection de la source de tuiles en échec", it)
                }
                .getOrElse { fallbackTileSource() }
        } else {
            fallbackTileSource()
        }
        val tileTrace = TileRenderTrace(tileSource.cacheKey, drawBaseTiles)
        val viewport = widgetViewport(data, spec, tileSource.maxRenderZoom, camera)
        AppFileLog.i(
            MAP_RENDER_LOG_TAG,
            "Viewport calculé: source=${tileSource.cacheKey}, zoom=${viewport.zoom}, " +
                "zoomLogique=${viewport.logicalZoom}, centre=${viewport.centerLat},${viewport.centerLon}, " +
                "topLeft=${viewport.topLeftPixelX},${viewport.topLeftPixelY}, " +
                "pixelsSourceParPixel=${viewport.sourcePixelsPerOutputPixel}"
        )

        try {
            if (drawBaseTiles) {
                runCatching {
                    drawTileBackground(context, canvas, viewport, tileSource, spec, tileTrace, allowNetwork)
                }.onFailure {
                    tileTrace.failure("drawTileBackground:${it.javaClass.simpleName}")
                    AppFileLog.e(MAP_RENDER_LOG_TAG, "Rendu des tuiles en échec", it)
                }
            }
            if (options.routeSegments.isNotEmpty()) {
                runCatching {
                    drawRouteSegments(
                        canvas = canvas,
                        viewport = viewport,
                        segments = options.routeSegments,
                        density = density,
                        accentColor = options.userLocationColor
                    )
                }.onFailure {
                    tileTrace.failure("drawRouteSegments:${it.javaClass.simpleName}")
                    AppFileLog.e(MAP_RENDER_LOG_TAG, "Rendu du tracé de trajet en échec", it)
                }
            }
            if (options.drawUserOverlay && options.userPathTarget != null) {
                runCatching {
                    drawUserPathLine(
                        canvas = canvas,
                        userX = viewport.projectX(data.userLon),
                        userY = viewport.projectY(data.userLat),
                        targetX = viewport.projectX(options.userPathTarget.second),
                        targetY = viewport.projectY(options.userPathTarget.first),
                        density = density,
                        accentColor = options.userLocationColor
                    )
                }.onFailure {
                    tileTrace.failure("drawUserPathLine:${it.javaClass.simpleName}")
                    AppFileLog.e(MAP_RENDER_LOG_TAG, "Rendu de la ligne utilisateur-antenne en échec", it)
                }
            }
            if (options.drawSiteOverlays) {
                // Un site malformé ne doit pas empêcher l'affichage du fond et des autres sites.
                runCatching {
                    drawSites(
                        context = context,
                        canvas = canvas,
                        data = data,
                        viewport = viewport,
                        density = density,
                        spec = spec,
                        options = options,
                        satelliteContrast = ignStyle == 2
                    )
                }
                    .onFailure {
                        tileTrace.failure("drawSites:${it.javaClass.simpleName}")
                        AppFileLog.e(MAP_RENDER_LOG_TAG, "Rendu des antennes en échec", it)
                    }
            } else {
                tileTrace.failure("drawSites:diagnosticDésactivé")
                AppFileLog.i(MAP_RENDER_LOG_TAG, "Dessin des sites désactivé pour ce rendu de diagnostic")
            }
            if (options.routeSteps.isNotEmpty()) {
                runCatching {
                    drawRouteSteps(
                        canvas = canvas,
                        viewport = viewport,
                        steps = options.routeSteps,
                        density = density,
                        accentColor = options.userLocationColor
                    )
                }.onFailure {
                    tileTrace.failure("drawRouteSteps:${it.javaClass.simpleName}")
                    AppFileLog.e(MAP_RENDER_LOG_TAG, "Rendu des étapes du trajet en échec", it)
                }
            }
            if (options.drawUserOverlay) {
                runCatching {
                    drawUserMarker(
                        canvas = canvas,
                        centerX = viewport.projectX(data.userLon),
                        centerY = viewport.projectY(data.userLat),
                        density = density,
                        accentColor = options.userLocationColor
                    )
                }.onFailure {
                    tileTrace.failure("drawUserMarker:${it.javaClass.simpleName}")
                    AppFileLog.e(MAP_RENDER_LOG_TAG, "Rendu de la position utilisateur en échec", it)
                }
            }
        } finally {
            runCatching { tileSource.mapsForgeTileSource?.dispose() }
                .onFailure {
                    tileTrace.failure("disposeSource:${it.javaClass.simpleName}")
                    AppFileLog.e(MAP_RENDER_LOG_TAG, "Libération de la source de tuiles en échec", it)
                }
            tileTrace.log()
        }
        return SurfaceRenderResult(bitmap, tileTrace.missing > 0)
    }

    private fun widgetViewport(
        data: WidgetMapData,
        spec: RenderSpec,
        maxRenderZoom: Int,
        camera: WidgetMapCamera? = null
    ): WidgetViewport {
        val fitSites = chooseFitSites(data)
        val points = buildList {
            add(data.userLat to data.userLon)
            fitSites.forEach { add(it.latitude to it.longitude) }
        }

        val fitZoom = (MAX_ZOOM downTo MIN_ZOOM).firstOrNull { candidateZoom ->
            val bounds = pixelBounds(points, candidateZoom)
            bounds.width <= spec.logicalWidth - spec.paddingPx * 2.0 &&
                bounds.height <= spec.logicalHeight - spec.paddingPx * 2.0
        } ?: MIN_ZOOM

        val logicalZoom = camera?.zoom?.coerceIn(MIN_ZOOM, MAX_ZOOM) ?: fitZoom
        val bounds = pixelBounds(points, fitZoom)
        val centerLat = camera?.centerLat?.coerceIn(-85.05112878, 85.05112878)
            ?: pixelYToLat(bounds.centerY, fitZoom)
        val centerLon = camera?.centerLon ?: pixelXToLon(bounds.centerX, fitZoom)
        val renderZoom = (logicalZoom + spec.renderZoomBoost).coerceAtMost(maxRenderZoom)
        val effectiveZoomBoost = (renderZoom - logicalZoom).coerceAtLeast(0)
        val sourcePixelsPerOutputPixel =
            ((1 shl effectiveZoomBoost).toDouble() * spec.viewportScale) / spec.outputDensity
        val renderCenterPixelX = lonToPixelX(centerLon, renderZoom)
        val renderCenterPixelY = latToPixelY(centerLat, renderZoom)
        val topLeftX = renderCenterPixelX - spec.width * sourcePixelsPerOutputPixel / 2.0
        val topLeftY = renderCenterPixelY - spec.height * sourcePixelsPerOutputPixel / 2.0

        return WidgetViewport(
            zoom = renderZoom,
            logicalZoom = logicalZoom,
            centerLat = centerLat,
            centerLon = centerLon,
            topLeftPixelX = topLeftX,
            topLeftPixelY = topLeftY,
            sourcePixelsPerOutputPixel = sourcePixelsPerOutputPixel
        )
    }

    private fun chooseFitSites(data: WidgetMapData): List<WidgetMapSiteData> {
        val sortedSites = data.sites.sortedBy { it.distanceMeters }
        val nearest = sortedSites.firstOrNull() ?: return emptyList()
        val targetDistance = max(nearest.distanceMeters * 2.2f, 900f)
        val nearbyCluster = sortedSites
            .takeWhile { it.distanceMeters <= targetDistance }
            .take(6)
        return nearbyCluster.ifEmpty { listOf(nearest) }
    }

    private fun drawTileBackground(
        context: Context,
        canvas: Canvas,
        viewport: WidgetViewport,
        source: WidgetTileSource,
        spec: RenderSpec,
        trace: TileRenderTrace,
        allowNetwork: Boolean = true
    ): Int {
        val tilesPerAxis = 1 shl viewport.zoom
        val sourceOriginX = floor(viewport.topLeftPixelX).toInt()
        val sourceOriginY = floor(viewport.topLeftPixelY).toInt()
        val sourceWidth = ceil(
            viewport.topLeftPixelX + spec.width * viewport.sourcePixelsPerOutputPixel - sourceOriginX
        ).toInt().coerceAtLeast(1)
        val sourceHeight = ceil(
            viewport.topLeftPixelY + spec.height * viewport.sourcePixelsPerOutputPixel - sourceOriginY
        ).toInt().coerceAtLeast(1)
        val startTileX = floor(sourceOriginX / TILE_SIZE.toDouble()).toInt()
        val endTileX = floor((sourceOriginX + sourceWidth) / TILE_SIZE.toDouble()).toInt()
        val startTileY = floor(sourceOriginY / TILE_SIZE.toDouble()).toInt()
        val endTileY = floor((sourceOriginY + sourceHeight) / TILE_SIZE.toDouble()).toInt()
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = if (source.invertColors) MapUtils.getInvertFilter() else null
        }
        val scalePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val sourceBitmap = Bitmap.createBitmap(sourceWidth, sourceHeight, Bitmap.Config.ARGB_8888)
        val sourceCanvas = Canvas(sourceBitmap)

        val tileCoords = buildList {
            for (tileY in startTileY..endTileY) {
                if (tileY !in 0 until tilesPerAxis) continue
                for (tileXRaw in startTileX..endTileX) {
                    add(tileXRaw to tileY)
                }
            }
        }
        trace.requested += tileCoords.size

        val loadedTiles: List<Triple<Int, Int, Bitmap?>> = if (allowNetwork && source.mapsForgeTileSource == null && tileCoords.size > 1) {
            val futures = tileCoords.map { (tileXRaw, tileY) ->
                val tileX = floorMod(tileXRaw, tilesPerAxis)
                tileExecutor.submit(java.util.concurrent.Callable {
                    val bmp = loadTile(context, source, viewport.zoom, tileX, tileY, trace, allowNetwork = true)
                    Triple(tileXRaw, tileY, bmp)
                })
            }
            try {
                futures.map { future ->
                    runCatching { future.get() }.getOrElse { Triple(0, 0, null) }
                }
            } finally {
                futures.forEach { it.cancel(true) }
            }
        } else {
            tileCoords.map { (tileXRaw, tileY) ->
                val tileX = floorMod(tileXRaw, tilesPerAxis)
                Triple(tileXRaw, tileY, loadTile(context, source, viewport.zoom, tileX, tileY, trace, allowNetwork))
            }
        }

        var drawn = 0
        for ((tileXRaw, tileY, tileBitmap) in loadedTiles) {
            if (tileBitmap == null || tileBitmap.isRecycled) {
                trace.missing++
                continue
            }
            val dstLeft = (tileXRaw * TILE_SIZE - sourceOriginX).toFloat()
            val dstTop = (tileY * TILE_SIZE - sourceOriginY).toFloat()
            sourceCanvas.drawBitmap(tileBitmap, dstLeft, dstTop, tilePaint)
            drawn++
            trace.drawn++
        }

        if (drawn > 0) {
            val offsetX = viewport.topLeftPixelX - sourceOriginX
            val offsetY = viewport.topLeftPixelY - sourceOriginY
            val dst = RectF(
                (-offsetX / viewport.sourcePixelsPerOutputPixel).toFloat(),
                (-offsetY / viewport.sourcePixelsPerOutputPixel).toFloat(),
                ((sourceWidth - offsetX) / viewport.sourcePixelsPerOutputPixel).toFloat(),
                ((sourceHeight - offsetY) / viewport.sourcePixelsPerOutputPixel).toFloat()
            )
            canvas.drawBitmap(sourceBitmap, Rect(0, 0, sourceWidth, sourceHeight), dst, scalePaint)
        }
        sourceBitmap.recycle()
        return drawn
    }

    private fun loadTile(
        context: Context,
        source: WidgetTileSource,
        zoom: Int,
        x: Int,
        y: Int,
        trace: TileRenderTrace,
        allowNetwork: Boolean = true
    ): Bitmap? {
        val memoryKey = "${source.cacheKey}/$zoom/$x/$y"
        tileMemoryCache.get(memoryKey)?.takeUnless { it.isRecycled }?.let { cached ->
            trace.cacheHits++
            return cached
        }
        val tileFile = File(context.cacheDir, "widget_tiles/${source.cacheKey}/$zoom/$x/$y.png")
        val tileDecodeOpts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        if (tileFile.isFile) {
            BitmapFactory.decodeFile(tileFile.absolutePath, tileDecodeOpts)?.let {
                tileMemoryCache.put(memoryKey, it)
                trace.cacheHits++
                return it
            }
            // Une ancienne réponse HTTP (HTML d'erreur, réponse vide…) a pu être enregistrée
            // avec l'extension PNG. La supprimer permet de retenter proprement le téléchargement.
            trace.invalidCache++
            trace.failure("cacheCorrompu:$zoom/$x/$y")
            runCatching { tileFile.delete() }
        }

        source.mapsForgeTileSource?.let { mapsForgeSource ->
            trace.offlineAttempts++
            if (!allowNetwork) {
            return null
        }

        return runCatching {
                val drawable = mapsForgeSource.renderTile(MapTileIndex.getTileIndex(zoom, x, y))
                val bitmap = (drawable as? BitmapDrawable)?.bitmap ?: run {
                    trace.failure("offlineDrawableInvalide:$zoom/$x/$y")
                    return@runCatching null
                }
                tileFile.parentFile?.mkdirs()
                FileOutputStream(tileFile).use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 92, output)
                }
                trace.offlineSuccess++
                bitmap
            }.onFailure {
                trace.failure("offlineException:${it.javaClass.simpleName}")
            }.getOrNull()
        }

        if (!allowNetwork) {
            return null
        }

        return runCatching {
            val urlFor = source.urlFor ?: run {
                trace.failure("aucuneUrl")
                return@runCatching null
            }
            val url = urlFor(zoom, x, y)
            trace.networkAttempts++
            val request = okhttp3.Request.Builder()
                .url(url)
                .header("User-Agent", "GeoTower/2.1 (${context.packageName})")
                .header("Accept", "image/png,image/jpeg,image/*;q=0.8")
                .get()
                .build()
            val client = fr.geotower.data.api.RetrofitClient.currentClient
                .newBuilder()
                .connectTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            client.newCall(request).execute().use { response ->
                val responseCode = response.code
                if (!response.isSuccessful) {
                    trace.httpFailures++
                    trace.failure("http:$responseCode:$zoom/$x/$y")
                    return@runCatching null
                }
                val bytes = response.body?.bytes() ?: ByteArray(0)
                if (bytes.isEmpty()) {
                    trace.emptyResponses++
                    trace.failure("réponseVide:$zoom/$x/$y")
                    return@runCatching null
                }
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, tileDecodeOpts)
                    ?: run {
                        trace.decodeFailures++
                        trace.failure("decodeEchec:${bytes.size}o:$zoom/$x/$y")
                        return@runCatching null
                    }
                tileFile.parentFile?.mkdirs()
                FileOutputStream(tileFile).use { output -> output.write(bytes) }
                tileMemoryCache.put(memoryKey, bitmap)
                trace.networkSuccess++
                bitmap
            }
        }.onFailure {
            trace.networkExceptions++
            trace.failure("networkException:${it.javaClass.simpleName}:${it.message ?: "-"}")
        }.getOrNull()
    }

    private fun drawFallbackBackground(canvas: Canvas, density: Float, spec: RenderSpec) {
        canvas.drawColor(Color.rgb(18, 29, 40))
        val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 224, 238, 244)
            strokeWidth = 3f * density
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val minorRoadPaint = Paint(roadPaint).apply {
            color = Color.argb(24, 224, 238, 244)
            strokeWidth = 2f * density
        }

        for (offset in -320..960 step 160) {
            canvas.drawLine(offset.toFloat(), 0f, offset + 520f, spec.height.toFloat(), minorRoadPaint)
            canvas.drawLine(offset.toFloat(), spec.height.toFloat(), offset + 580f, 0f, minorRoadPaint)
        }

        canvas.drawLine(-30f, spec.height * 0.75f, spec.width + 30f, spec.height * 0.55f, roadPaint)
    }

    private fun drawSites(
        context: Context,
        canvas: Canvas,
        data: WidgetMapData,
        viewport: WidgetViewport,
        density: Float,
        spec: RenderSpec,
        options: WidgetMapRenderOptions,
        satelliteContrast: Boolean = false
    ) {
        data.sites
            .map { site ->
                ProjectedSite(
                    site = site,
                    x = viewport.projectX(site.longitude),
                    y = viewport.projectY(site.latitude)
                )
            }
            .filter { it.x in -32f..(spec.width + 32f) && it.y in -32f..(spec.height + 32f) }
            .sortedByDescending { it.site.distanceMeters }
            .forEach { projected ->
                drawAntennaMarker(
                    context = context,
                    canvas = canvas,
                    projected = projected,
                    density = density,
                    viewport = viewport,
                    options = options,
                    satelliteContrast = satelliteContrast
                )
            }
    }

    private fun drawAntennaMarker(
        context: Context,
        canvas: Canvas,
        projected: ProjectedSite,
        density: Float,
        viewport: WidgetViewport,
        options: WidgetMapRenderOptions,
        satelliteContrast: Boolean = false
    ) {
        val site = projected.site
        val x = projected.x
        val y = projected.y
        val antennas = site.toLocalisationEntities()

        drawAntennaAzimuths(
            canvas = canvas,
            centerX = x,
            centerY = y,
            antennas = antennas,
            density = density,
            logicalZoom = viewport.logicalZoom,
            options = options,
            satelliteContrast = satelliteContrast
        )

        val marker = MapUtils.createAdaptiveMarker(
            context = context,
            siteAntennas = antennas,
            showAzimuths = false,
            defaultOp = options.defaultOperator,
            satelliteContrast = satelliteContrast
        )
        val markerBitmap = marker.bitmap ?: return
        val iconSize = 72f * density
        val dst = RectF(
            x - iconSize / 2f,
            y - iconSize / 2f,
            x + iconSize / 2f,
            y + iconSize / 2f
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(markerBitmap, null, dst, paint)
        if (site.hasOutage) {
            drawHsBadge(canvas, x, y, density)
        }
    }

    private fun drawHsBadge(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        density: Float
    ) {
        val radius = 16f * density
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F5F5")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(centerX, centerY, radius, maskPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E53935")
            textSize = 24f * density
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(
            "!",
            centerX,
            centerY - (textPaint.ascent() + textPaint.descent()) / 2f,
            textPaint
        )
    }

    private fun drawAntennaAzimuths(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        antennas: List<LocalisationEntity>,
        density: Float,
        logicalZoom: Int,
        options: WidgetMapRenderOptions,
        satelliteContrast: Boolean = false
    ) {
        if (logicalZoom < 14 || (!options.showAzimuths && !options.showAzimuthCones)) return

        val mobileAzimuths = groupedAzimuths(
            antennas = antennas,
            useFh = false,
            defaultOperator = options.defaultOperator,
            density = density
        )
        val fhAzimuths = if (options.showTechnoFh) {
            groupedAzimuths(
                antennas = antennas,
                useFh = true,
                defaultOperator = options.defaultOperator,
                density = density
            )
        } else {
            emptyList()
        }

        val beamLengthPx = when {
            logicalZoom >= 18 -> 62f * density
            logicalZoom >= 17 -> 54f * density
            logicalZoom >= 16 -> 48f * density
            else -> 44f * density
        }
        val pointRadius = 3.5f * density
        val fhRadius = pointRadius * 0.7f
        val circleOffsetPx = 0f
        val totalRadiusPx = beamLengthPx
        val mobileGap = pointRadius * 2f
        val fhGap = fhRadius * 2f
        val coneRect = RectF(
            centerX - totalRadiusPx,
            centerY - totalRadiusPx,
            centerX + totalRadiusPx,
            centerY + totalRadiusPx
        )

        mobileAzimuths.forEach { data ->
            if (options.showAzimuthCones) {
                val startAngle = data.azimuth - 90f - 35f
                data.conePaint?.let { canvas.drawArc(coneRect, startAngle, 70f, true, it) }
                data.coneEdgePaint?.let {
                    drawConeEdgeLines(
                        canvas = canvas,
                        centerX = centerX,
                        centerY = centerY,
                        azimuth = data.azimuth,
                        startRadiusPx = circleOffsetPx,
                        endRadiusPx = totalRadiusPx,
                        paint = it,
                        density = density,
                        satelliteContrast = satelliteContrast
                    )
                }
            }

            if (options.showAzimuths) {
                drawAzimuthLine(
                    canvas = canvas,
                    centerX = centerX,
                    centerY = centerY,
                    data = data,
                    startRadiusPx = circleOffsetPx,
                    endRadiusPx = totalRadiusPx,
                    pointRadius = pointRadius,
                    gap = mobileGap,
                    density = density,
                    satelliteContrast = satelliteContrast
                )
            }
        }

        if (options.showTechnoFh && options.showAzimuths) {
            fhAzimuths.forEach { data ->
                drawAzimuthLine(
                    canvas = canvas,
                    centerX = centerX,
                    centerY = centerY,
                    data = data,
                    startRadiusPx = circleOffsetPx,
                    endRadiusPx = totalRadiusPx,
                    pointRadius = fhRadius,
                    gap = fhGap,
                    density = density,
                    satelliteContrast = satelliteContrast
                )
            }
        }
    }

    private fun groupedAzimuths(
        antennas: List<LocalisationEntity>,
        useFh: Boolean,
        defaultOperator: String,
        density: Float
    ): List<GroupedAzimuthData> {
        val angleToColors = mutableMapOf<Float, MutableSet<Int>>()
        antennas.forEach { antenna ->
            val operatorColor = OperatorColors.colorInt(antenna.operateur, fallback = OperatorColors.UNKNOWN_ARGB.toInt())
            val rawAzimuths = if (useFh) antenna.azimutsFh else antenna.azimuts
            parseAzimuths(rawAzimuths).forEach { azimuth ->
                angleToColors.getOrPut(azimuth) { mutableSetOf() }.add(operatorColor)
            }
        }

        val defaultColor = OperatorColors.colorInt(defaultOperator, fallback = OperatorColors.UNKNOWN_ARGB.toInt())
        return angleToColors.map { (azimuth, colors) ->
            val rad = Math.toRadians(azimuth - 90.0)
            val sortedColors = colors.toList().sortedByDescending { it == defaultColor }
            val mainColor = sortedColors.firstOrNull() ?: OperatorColors.UNKNOWN_ARGB.toInt()
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = if (useFh) {
                    Color.argb(200, Color.red(mainColor), Color.green(mainColor), Color.blue(mainColor))
                } else {
                    mainColor
                }
                strokeWidth = if (useFh) 3f * density else 3.5f * density
                strokeCap = Paint.Cap.ROUND
                if (useFh) {
                    pathEffect = DashPathEffect(floatArrayOf(5f * density, 5f * density), 0f)
                }
            }
            val conePaint = if (useFh) {
                null
            } else {
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = ColorUtils.setAlphaComponent(mainColor, 50)
                }
            }
            val coneEdgePaint = if (useFh) {
                null
            } else {
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = ColorUtils.setAlphaComponent(mainColor, 170)
                    strokeWidth = 2.2f * density
                    strokeCap = Paint.Cap.ROUND
                }
            }

            GroupedAzimuthData(
                azimuth = azimuth,
                cos = kotlin.math.cos(rad).toFloat(),
                sin = kotlin.math.sin(rad).toFloat(),
                linePaint = linePaint,
                conePaint = conePaint,
                coneEdgePaint = coneEdgePaint,
                dotColors = sortedColors
            )
        }
    }

    private fun parseAzimuths(value: String?): List<Float> {
        val raw = value?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) } ?: return emptyList()
        return raw
            .split(",", ";", "/", "|", "\n")
            .mapNotNull { part ->
                part.trim().replace("°", "").replace(",", ".").toFloatOrNull()
                    ?: Regex("""-?\d+(?:[\.,]\d+)?""").find(part)?.value?.replace(",", ".")?.toFloatOrNull()
            }
            .map { azimuth -> ((azimuth % 360f) + 360f) % 360f }
            .distinct()
    }

    private fun drawAzimuthLine(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        data: GroupedAzimuthData,
        startRadiusPx: Float,
        endRadiusPx: Float,
        pointRadius: Float,
        gap: Float,
        density: Float,
        satelliteContrast: Boolean
    ) {
        val startX = centerX + startRadiusPx * data.cos
        val startY = centerY + startRadiusPx * data.sin
        val endX = centerX + endRadiusPx * data.cos
        val endY = centerY + endRadiusPx * data.sin
        if (satelliteContrast) {
            val outlinePaint = Paint(data.linePaint).apply {
                color = MapUtils.contrastOutlineColor(data.linePaint.color)
                strokeWidth = data.linePaint.strokeWidth + 2.4f * density
            }
            canvas.drawLine(startX, startY, endX, endY, outlinePaint)
        }
        canvas.drawLine(startX, startY, endX, endY, data.linePaint)

        data.dotColors.forEachIndexed { index, color ->
            val offset = index * gap
            val dotX = endX + data.cos * offset
            val dotY = endY + data.sin * offset
            if (satelliteContrast) {
                val outlineDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    this.color = MapUtils.contrastOutlineColor(color)
                }
                canvas.drawCircle(dotX, dotY, pointRadius + 1.2f * density, outlineDotPaint)
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                this.color = color
            }
            canvas.drawCircle(dotX, dotY, pointRadius, dotPaint)
        }
    }

    private fun drawConeEdgeLines(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        azimuth: Float,
        startRadiusPx: Float,
        endRadiusPx: Float,
        paint: Paint,
        density: Float,
        satelliteContrast: Boolean
    ) {
        val outlinePaint = if (satelliteContrast) {
            Paint(paint).apply {
                color = Color.argb(215, 255, 255, 255)
                strokeWidth = paint.strokeWidth + 2f * density
            }
        } else {
            null
        }
        listOf(azimuth - 35f, azimuth + 35f).forEach { edgeAzimuth ->
            val edgeRad = Math.toRadians(edgeAzimuth - 90.0)
            val edgeCos = kotlin.math.cos(edgeRad).toFloat()
            val edgeSin = kotlin.math.sin(edgeRad).toFloat()
            val sx = centerX + startRadiusPx * edgeCos
            val sy = centerY + startRadiusPx * edgeSin
            val ex = centerX + endRadiusPx * edgeCos
            val ey = centerY + endRadiusPx * edgeSin
            outlinePaint?.let { canvas.drawLine(sx, sy, ex, ey, it) }
            canvas.drawLine(sx, sy, ex, ey, paint)
        }
    }

    private fun drawRouteSegments(
        canvas: Canvas,
        viewport: WidgetViewport,
        segments: List<List<Pair<Double, Double>>>,
        density: Float,
        accentColor: Int?
    ) {
        val baseColor = accentColor ?: Color.rgb(33, 150, 243)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 9f * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.argb(225, 255, 255, 255)
        }
        val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5.5f * density
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = ColorUtils.setAlphaComponent(baseColor, 235)
        }
        segments.forEach { points ->
            if (points.size < 2) return@forEach
            val path = android.graphics.Path()
            points.forEachIndexed { index, (lat, lon) ->
                val x = viewport.projectX(lon)
                val y = viewport.projectY(lat)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, borderPaint)
            canvas.drawPath(path, routePaint)
        }
    }

    private fun drawRouteSteps(
        canvas: Canvas,
        viewport: WidgetViewport,
        steps: List<WidgetRouteStepData>,
        density: Float,
        accentColor: Int?
    ) {
        val nextColor = accentColor ?: Color.rgb(33, 150, 243)
        val visitedColor = Color.rgb(46, 125, 50)
        val pendingColor = Color.rgb(96, 125, 139)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * density
            color = Color.WHITE
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            textSize = 14f * density
        }
        steps.forEach { step ->
            val x = viewport.projectX(step.longitude)
            val y = viewport.projectY(step.latitude)
            val radius = if (step.isNext) 18f * density else 14f * density
            fillPaint.color = when {
                step.visited -> visitedColor
                step.isNext -> nextColor
                else -> pendingColor
            }
            canvas.drawCircle(x, y, radius, fillPaint)
            canvas.drawCircle(x, y, radius, strokePaint)
            val textY = y - (textPaint.ascent() + textPaint.descent()) / 2f
            canvas.drawText(step.number.toString(), x, textY, textPaint)
        }
    }

    fun drawUserOverlayOnSurface(
        canvas: Canvas,
        camera: WidgetMapCamera,
        width: Int,
        height: Int,
        userLat: Double,
        userLon: Double,
        targetLat: Double?,
        targetLon: Double?,
        density: Float,
        accentColor: Int?,
        targetMarkerBitmap: Bitmap? = null
    ) {
        val spec = surfaceRenderSpec(width, height)
        val viewport = widgetViewport(WidgetMapData(userLat, userLon, emptyList()), spec, MAX_ZOOM, camera)
        val userX = viewport.projectX(userLon)
        val userY = viewport.projectY(userLat)
        if (targetLat != null && targetLon != null) {
            val targetX = viewport.projectX(targetLon)
            val targetY = viewport.projectY(targetLat)
            drawUserPathLine(
                canvas = canvas,
                userX = userX,
                userY = userY,
                targetX = targetX,
                targetY = targetY,
                density = density,
                accentColor = accentColor
            )
            if (targetMarkerBitmap != null && !targetMarkerBitmap.isRecycled) {
                val iconSize = 72f * (spec.width.toFloat() / spec.logicalWidth)
                val dst = RectF(
                    targetX - iconSize / 2f,
                    targetY - iconSize / 2f,
                    targetX + iconSize / 2f,
                    targetY + iconSize / 2f
                )
                canvas.drawBitmap(targetMarkerBitmap, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            }
        }
        drawUserMarker(
            canvas = canvas,
            centerX = userX,
            centerY = userY,
            density = density,
            accentColor = accentColor
        )
    }

    private fun drawUserPathLine(
        canvas: Canvas,
        userX: Float,
        userY: Float,
        targetX: Float,
        targetY: Float,
        density: Float,
        accentColor: Int? = null
    ) {
        val baseColor = accentColor ?: Color.rgb(72, 166, 255)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f * density
            strokeCap = Paint.Cap.ROUND
            color = Color.argb(225, 255, 255, 255)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.5f * density
            strokeCap = Paint.Cap.ROUND
            color = ColorUtils.setAlphaComponent(baseColor, 240)
        }
        canvas.drawLine(userX, userY, targetX, targetY, shadowPaint)
        canvas.drawLine(userX, userY, targetX, targetY, linePaint)
    }

    private fun drawUserMarker(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        density: Float,
        accentColor: Int? = null
    ) {
        val baseColor = accentColor ?: Color.rgb(72, 166, 255)
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(baseColor, 64)
            style = Paint.Style.FILL
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = baseColor
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = 3.5f * density
            style = Paint.Style.STROKE
        }

        canvas.drawCircle(centerX, centerY, 25f * density, haloPaint)
        canvas.drawCircle(centerX, centerY, 10.5f * density, fillPaint)
        canvas.drawCircle(centerX, centerY, 10.5f * density, strokePaint)
    }

    private fun tileSourceFor(context: Context, mapProvider: Int, ignStyle: Int): WidgetTileSource {
        if (!hasNetworkTransport(context)) {
            val offline = offlineTileSource(context)
            val source = offline ?: fallbackTileSource()
            AppFileLog.i(
                MAP_RENDER_LOG_TAG,
                "Source tuiles: pas de transport réseau utilisable, choix=${source.cacheKey}, " +
                    "provider=$mapProvider, ignStyle=$ignStyle"
            )
            return source
        }

        val source = when (mapProvider) {
            0 -> WidgetTileSource(
                cacheKey = if (ignStyle == 2) "ign_satellite" else "ign_plan_${ignStyle}",
                invertColors = ignStyle == 1,
                maxRenderZoom = 19,
                urlFor = { z, x, y ->
                    val layer = if (ignStyle == 2) "ORTHOIMAGERY.ORTHOPHOTOS" else "GEOGRAPHICALGRIDSYSTEMS.PLANIGNV2"
                    val format = if (ignStyle == 2) "image/jpeg" else "image/png"
                    "https://data.geopf.fr/wmts?SERVICE=WMTS&VERSION=1.0.0&REQUEST=GetTile&LAYER=$layer&STYLE=normal&FORMAT=$format&TILEMATRIXSET=PM&TILEMATRIX=$z&TILEROW=$y&TILECOL=$x"
                }
            )
            3 -> WidgetTileSource(
                cacheKey = "opentopo_${ignStyle}",
                invertColors = ignStyle == 1,
                maxRenderZoom = 17,
                urlFor = { z, x, y -> "https://a.tile.opentopomap.org/$z/$x/$y.png" }
            )
            4 -> offlineTileSource(context, ignStyle) ?: osmTileSource(ignStyle)
            else -> osmTileSource(ignStyle)
        }
        AppFileLog.i(
            MAP_RENDER_LOG_TAG,
            "Source tuiles: choix=${source.cacheKey}, provider=$mapProvider, ignStyle=$ignStyle, " +
                "offline=${source.mapsForgeTileSource != null}"
        )
        return source
    }

    /**
     * Pour les tuiles, « réseau disponible » ne doit pas exiger NET_CAPABILITY_VALIDATED.
     * Android Auto peut fournir un réseau de projection/voiture utilisable avant que le système
     * n'ait terminé sa validation captive. Le téléchargement vérifie ensuite le code HTTP et le
     * décodage de l'image ; un réseau réellement inutilisable retombe donc proprement sur le fond
     * de secours.
     */
    private fun hasNetworkTransport(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? ConnectivityManager ?: run {
                AppFileLog.w(MAP_RENDER_LOG_TAG, "Réseau tuiles: ConnectivityManager absent")
                return false
            }
        val network = connectivityManager.activeNetwork ?: run {
            AppFileLog.i(MAP_RENDER_LOG_TAG, "Réseau tuiles: aucun activeNetwork")
            return false
        }
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: run {
            AppFileLog.i(MAP_RENDER_LOG_TAG, "Réseau tuiles: capacités absentes pour activeNetwork")
            return false
        }
        val hasInternetCapability = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val hasTransport = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        AppFileLog.i(
            MAP_RENDER_LOG_TAG,
            "Réseau tuiles: internetCapability=$hasInternetCapability, transport=$hasTransport, " +
                "wifi=${capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)}, " +
                "cellulaire=${capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)}, " +
                "ethernet=${capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)}"
        )
        return hasInternetCapability && hasTransport
    }

    private fun fallbackTileSource(): WidgetTileSource {
        return WidgetTileSource(
            cacheKey = "fallback",
            invertColors = false,
            maxRenderZoom = 19,
            urlFor = null
        )
    }

    private fun offlineTileSource(context: Context, ignStyle: Int = 0): WidgetTileSource? {
        val offlineDir = File(context.getExternalFilesDir(null), "maps")
        val files = offlineDir.listFiles { file -> file.extension == "map" && file.length() > 0L }
            ?.takeIf { it.isNotEmpty() }
            ?: return null

        return runCatching {
            if (AndroidGraphicFactory.INSTANCE == null) {
                MapsForgeTileSource.createInstance(context.applicationContext as Application)
            }
            WidgetTileSource(
                cacheKey = "offline_${ignStyle}_${files.size}_${files.sumOf { it.length() }}",
                invertColors = ignStyle == 1,
                maxRenderZoom = 20,
                urlFor = null,
                mapsForgeTileSource = MapsForgeTileSource.createFromFiles(
                    files,
                    InternalRenderTheme.OSMARENDER,
                    "osmarender"
                )
            )
        }.getOrNull()
    }

    private fun osmTileSource(ignStyle: Int): WidgetTileSource {
        if (ignStyle == 2) {
            return WidgetTileSource(
                cacheKey = "esri_satellite",
                invertColors = false,
                maxRenderZoom = 19,
                urlFor = { z, x, y ->
                    "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x"
                }
            )
        }
        return WidgetTileSource(
            cacheKey = "osm_${ignStyle}",
            invertColors = ignStyle == 1,
            maxRenderZoom = 19,
            urlFor = { z, x, y -> "https://tile.openstreetmap.org/$z/$x/$y.png" }
        )
    }

    private fun pixelBounds(points: List<Pair<Double, Double>>, zoom: Int): PixelBounds {
        val xs = points.map { (_, lon) -> lonToPixelX(lon, zoom) }
        val ys = points.map { (lat, _) -> latToPixelY(lat, zoom) }
        val minX = xs.minOrNull() ?: lonToPixelX(0.0, zoom)
        val maxX = xs.maxOrNull() ?: minX
        val minY = ys.minOrNull() ?: latToPixelY(0.0, zoom)
        val maxY = ys.maxOrNull() ?: minY
        return PixelBounds(minX, maxX, minY, maxY)
    }

    internal fun lonToPixelX(lon: Double, zoom: Int): Double {
        val worldSize = (1 shl zoom) * TILE_SIZE.toDouble()
        return ((lon + 180.0) / 360.0) * worldSize
    }

    internal fun latToPixelY(lat: Double, zoom: Int): Double {
        val safeLat = lat.coerceIn(-85.05112878, 85.05112878)
        val sinLat = kotlin.math.sin(Math.toRadians(safeLat))
        val worldSize = (1 shl zoom) * TILE_SIZE.toDouble()
        return (0.5 - ln((1.0 + sinLat) / (1.0 - sinLat)) / (4.0 * PI)) * worldSize
    }

    private fun pixelXToLon(pixelX: Double, zoom: Int): Double {
        val worldSize = (1 shl zoom) * TILE_SIZE.toDouble()
        return pixelX / worldSize * 360.0 - 180.0
    }

    private fun pixelYToLat(pixelY: Double, zoom: Int): Double {
        val worldSize = (1 shl zoom) * TILE_SIZE.toDouble()
        val y = 0.5 - pixelY / worldSize
        return Math.toDegrees(atan(sinh(2.0 * PI * y)))
    }

    private fun floorMod(value: Int, divisor: Int): Int {
        val mod = value % divisor
        return if (mod < 0) mod + divisor else mod
    }

    /** Statistiques d'un rendu : assez détaillées pour diagnostiquer le réseau sans écrire une
     * ligne de journal pour chaque tuile réussie. Les premières anomalies sont conservées. */
    private class TileRenderTrace(
        private val sourceKey: String,
        private val drawBaseTiles: Boolean
    ) {
        var requested = 0
        var drawn = 0
        var missing = 0
        var cacheHits = 0
        var invalidCache = 0
        var offlineAttempts = 0
        var offlineSuccess = 0
        var networkAttempts = 0
        var networkSuccess = 0
        var httpFailures = 0
        var emptyResponses = 0
        var decodeFailures = 0
        var networkExceptions = 0
        private val failureSamples = ArrayList<String>(8)

        @Synchronized
        fun failure(description: String) {
            if (failureSamples.size < 8) failureSamples += description
        }

        @Synchronized
        fun log() {
            AppFileLog.i(
                MAP_RENDER_LOG_TAG,
                "TileTrace: source=$sourceKey, fond=$drawBaseTiles, demandées=$requested, " +
                    "dessinées=$drawn, manquantes=$missing, cache=$cacheHits, cacheCorrompu=$invalidCache, " +
                    "offline=$offlineSuccess/$offlineAttempts, réseau=$networkSuccess/$networkAttempts, " +
                    "http4xx5xx=$httpFailures, réponsesVides=$emptyResponses, " +
                    "decodeÉchecs=$decodeFailures, exceptionsRéseau=$networkExceptions, " +
                    "échantillons=${failureSamples.joinToString("|").ifBlank { "aucun" }}"
            )
        }
    }

    private data class WidgetTileSource(
        val cacheKey: String,
        val invertColors: Boolean,
        val maxRenderZoom: Int,
        val urlFor: ((Int, Int, Int) -> String)?,
        val mapsForgeTileSource: MapsForgeTileSource? = null
    )

    private data class RenderSpec(
        val fileSuffix: String,
        val width: Int,
        val height: Int,
        val logicalWidth: Int,
        val logicalHeight: Int,
        val paddingPx: Double,
        val viewportScale: Double,
        val renderZoomBoost: Int
    ) {
        val outputDensity: Double = width.toDouble() / logicalWidth.toDouble()
    }

    private data class WidgetViewport(
        val zoom: Int,
        val logicalZoom: Int,
        val centerLat: Double,
        val centerLon: Double,
        val topLeftPixelX: Double,
        val topLeftPixelY: Double,
        val sourcePixelsPerOutputPixel: Double
    ) {
        fun projectX(lon: Double): Float = ((lonToPixelX(lon, zoom) - topLeftPixelX) / sourcePixelsPerOutputPixel).toFloat()
        fun projectY(lat: Double): Float = ((latToPixelY(lat, zoom) - topLeftPixelY) / sourcePixelsPerOutputPixel).toFloat()
    }

    private data class PixelBounds(
        val minX: Double,
        val maxX: Double,
        val minY: Double,
        val maxY: Double
    ) {
        val width: Double = max(1.0, maxX - minX)
        val height: Double = max(1.0, maxY - minY)
        val centerX: Double = (minX + maxX) / 2.0
        val centerY: Double = (minY + maxY) / 2.0
    }

    private data class ProjectedSite(
        val site: WidgetMapSiteData,
        val x: Float,
        val y: Float
    )

    private data class GroupedAzimuthData(
        val azimuth: Float,
        val cos: Float,
        val sin: Float,
        val linePaint: Paint,
        val conePaint: Paint?,
        val coneEdgePaint: Paint?,
        val dotColors: List<Int>
    )

    private fun WidgetMapSiteData.toLocalisationEntities(): List<LocalisationEntity> {
        val siteAntennas = antennas.ifEmpty {
            operatorKeys.map { operatorKey ->
                WidgetMapAntennaData(
                    id = id,
                    operatorName = operatorKey,
                    azimuts = null,
                    azimutsFh = null
                )
            }
        }

        return siteAntennas.map { antenna ->
            LocalisationEntity(
                idAnfr = antenna.id,
                operateur = antenna.operatorName,
                latitude = latitude,
                longitude = longitude,
                azimuts = antenna.azimuts,
                codeInsee = null,
                azimutsFh = antenna.azimutsFh
            )
        }
    }
}
