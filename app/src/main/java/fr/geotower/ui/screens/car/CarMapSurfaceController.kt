package fr.geotower.ui.screens.car

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.view.Surface
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.navigation.model.MapController
import androidx.car.app.navigation.model.MapWithContentTemplate
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.IconCompat
import fr.geotower.R
import fr.geotower.data.trip.TripPlan
import fr.geotower.ui.components.MiniMapViewMode
import fr.geotower.ui.theme.AppColorPalette
import fr.geotower.ui.theme.appAccessibleDarkColorScheme
import fr.geotower.ui.theme.appStaticColorScheme
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppFileLog
import fr.geotower.utils.OperatorColors
import fr.geotower.widget.AntennaMapWidgetRenderer
import fr.geotower.widget.WidgetMapAntennaData
import fr.geotower.widget.WidgetMapCamera
import fr.geotower.widget.WidgetMapData
import fr.geotower.widget.WidgetMapRenderOptions
import fr.geotower.widget.WidgetMapSiteData
import fr.geotower.widget.WidgetRouteStepData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CAR_SURFACE_LOG_TAG = "GeoTowerCarMap"
private const val CAR_SURFACE_CENTERED_ZOOM = 17
private const val CAR_SURFACE_LIST_FIT_LIMIT = 6

/**
 * Pilote le rendu de la carte sur la Surface Android Auto pour `MapWithContentTemplate`,
 * avec les mêmes deux modes que la mini-carte téléphone :
 * - `UserToAntenna` (par défaut) : position utilisateur + antenne sélectionnée avec ligne directe
 * - `AntennaCentered` : zoom centré sur l'antenne sélectionnée
 */
internal class CarMapSurfaceController(
    private val carContext: CarContext,
    private val scope: CoroutineScope
) {
    var viewMode: MiniMapViewMode = MiniMapViewMode.UserToAntenna
        private set

    private val surfaceLock = Any()
    private var surface: Surface? = null
    private var surfaceWidth: Int = 0
    private var surfaceHeight: Int = 0
    private var stableArea: Rect? = null

    private var sites: List<CarSiteListItem> = emptyList()
    private var previewLocation: Pair<Double, Double>? = null
    private var routeSegments: List<List<Pair<Double, Double>>> = emptyList()
    private var routeSteps: List<WidgetRouteStepData> = emptyList()
    private var routeSignature: String = ""
    var focusedSite: CarSiteListItem? = null
        private set
    private var manualCamera: WidgetMapCamera? = null
    private var userZoomOffset: Int = 0
    private var renderJob: Job? = null
    private var inFlightKey: String? = null
    private var inFlightMode: MiniMapViewMode? = null
    private var cachedKey: String? = null
    private val cachedModeBitmaps = mutableMapOf<MiniMapViewMode, Bitmap>()

    private val surfaceCallback = object : SurfaceCallback {
        override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
            synchronized(surfaceLock) {
                surface = surfaceContainer.surface
                surfaceWidth = surfaceContainer.width
                surfaceHeight = surfaceContainer.height
            }
            carLog("Surface disponible: ${surfaceContainer.width}x${surfaceContainer.height} (dpi=${surfaceContainer.dpi})")
            scheduleRender()
        }

        override fun onStableAreaChanged(stableArea: Rect) {
            val changed = synchronized(surfaceLock) {
                if (this@CarMapSurfaceController.stableArea == stableArea) {
                    false
                } else {
                    this@CarMapSurfaceController.stableArea = Rect(stableArea)
                    true
                }
            }
            if (changed) {
                scheduleRender()
            }
        }

        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
            carLog("Surface détruite")
            renderJob?.cancel()
            renderJob = null
            synchronized(surfaceLock) {
                if (surface === surfaceContainer.surface) {
                    surface = null
                }
            }
        }

        override fun onScroll(distanceX: Float, distanceY: Float) {
            val baseCamera = currentCamera() ?: return
            manualCamera = AntennaMapWidgetRenderer.panSurfaceCamera(baseCamera, distanceX, distanceY)
            scheduleRender()
        }

        override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) {
            val zoomDelta = when {
                scaleFactor > 1.15f -> 1
                scaleFactor < 0.85f -> -1
                else -> return
            }
            zoomBy(zoomDelta)
        }
    }

    fun attach() {
        runCatching {
            carContext.getCarService(AppManager::class.java).setSurfaceCallback(surfaceCallback)
        }.onFailure {
            AppFileLog.e(CAR_SURFACE_LOG_TAG, "Impossible d'enregistrer le SurfaceCallback", it)
        }
        // Si la Surface est déjà disponible (retour depuis un autre écran carte), on redessine immédiatement.
        scheduleRender()
    }

    fun pause() {
        renderJob?.cancel()
        renderJob = null
    }

    fun destroy() {
        pause()
        clearBitmapCache()
        synchronized(surfaceLock) {
            surface = null
        }
    }

    private fun clearBitmapCache() {
        synchronized(cachedModeBitmaps) {
            cachedModeBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
            cachedModeBitmaps.clear()
            cachedKey = null
        }
    }

    fun setPreviewLocation(latitude: Double, longitude: Double) {
        if (!latitude.isFinite() || !longitude.isFinite()) return
        previewLocation = latitude to longitude
        if (sites.isEmpty()) {
            scheduleRender()
        }
    }

    fun setSites(newSites: List<CarSiteListItem>, selectedSite: CarSiteListItem? = null) {
        routeSegments = emptyList()
        routeSteps = emptyList()
        routeSignature = ""
        val target = selectedSite ?: newSites.firstOrNull { it.idAnfr == focusedSite?.idAnfr } ?: newSites.firstOrNull()
        val targetChanged = focusedSite?.idAnfr != target?.idAnfr
        val unchanged = sites == newSites && !targetChanged
        sites = newSites
        focusedSite = target
        if (targetChanged) {
            userZoomOffset = 0
        }
        if (!unchanged) {
            manualCamera = null
            scheduleRender()
        }
    }

    fun setTripRoute(plan: TripPlan, userLat: Double, userLon: Double, nextStepIndex: Int?) {
        val segments = plan.legPairs().mapNotNull { (fromIdx, toIdx) ->
            val leg = plan.legBetween(fromIdx, toIdx)
            val pts = leg?.points().orEmpty()
            if (pts.size >= 2) {
                pts.map { it[0] to it[1] }
            } else {
                val from = plan.steps.getOrNull(fromIdx)
                val to = plan.steps.getOrNull(toIdx)
                if (from != null && to != null) {
                    listOf(from.latitude to from.longitude, to.latitude to to.longitude)
                } else {
                    null
                }
            }
        }
        val stepsData = plan.steps.mapIndexed { index, step ->
            WidgetRouteStepData(
                number = index + 1,
                latitude = step.latitude,
                longitude = step.longitude,
                visited = step.visitedAtMillis != null,
                isNext = index == nextStepIndex
            )
        }
        val targetStepIdx = nextStepIndex
            ?: plan.steps.indexOfFirst { it.visitedAtMillis == null }.takeIf { it >= 0 }
            ?: 0
        val targetStep = plan.steps.getOrNull(targetStepIdx)
        routeSegments = segments
        routeSteps = stepsData
        routeSignature = "${plan.id}:${plan.visitedCount()}:$nextStepIndex"
        sites = emptyList()
        focusedSite = targetStep?.let { step ->
            CarSiteListItem(
                idAnfr = "trip_step_$targetStepIdx",
                title = step.label,
                subtitle = "",
                operators = "",
                distanceMeters = calculateCarDistance(userLat, userLon, step.latitude, step.longitude),
                latitude = step.latitude,
                longitude = step.longitude,
                userLatitude = userLat,
                userLongitude = userLon
            )
        }
        previewLocation = userLat to userLon
        manualCamera = null
        scheduleRender()
    }

    fun selectSite(site: CarSiteListItem) {
        if (focusedSite?.idAnfr == site.idAnfr) return
        focusedSite = site
        manualCamera = null
        userZoomOffset = 0
        scheduleRender()
    }

    fun refreshThemeIfNeeded() {
        val currentProviderKey = "${AppConfig.mapProvider.intValue}:${resolveCarIgnStyle(carContext)}"
        val cached = cachedKey ?: return
        if (!cached.startsWith("$currentProviderKey|") && !cached.startsWith("preview|$currentProviderKey|")) {
            scheduleRender()
        }
    }

    fun forceRefresh() {
        manualCamera = null
        userZoomOffset = 0
        clearBitmapCache()
        scheduleRender()
    }

    fun toggleViewMode() {
        viewMode = if (viewMode == MiniMapViewMode.UserToAntenna) {
            MiniMapViewMode.AntennaCentered
        } else {
            MiniMapViewMode.UserToAntenna
        }
        manualCamera = null
        scheduleRender()
    }

    fun buildViewModeActionStrip(
        onRefresh: (() -> Unit)? = null,
        trackNearest: Boolean? = null,
        onToggleTrackNearest: (() -> Unit)? = null,
        onToggled: () -> Unit
    ): ActionStrip {
        val isUserMode = viewMode == MiniMapViewMode.UserToAntenna
        val title = carContext.getString(
            if (isUserMode) R.string.car_map_center_antenna else R.string.car_map_user_and_antenna
        )
        val iconRes = if (isUserMode) R.drawable.ic_place else R.drawable.ic_car_map
        val toggleAction = Action.Builder()
            .setTitle(title)
            .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, iconRes)).build())
            .setOnClickListener {
                toggleViewMode()
                onToggled()
            }
            .build()
        val builder = ActionStrip.Builder()
        if (onRefresh != null) {
            builder.addAction(buildRefreshAction(onRefresh))
        }
        if (onToggleTrackNearest != null && trackNearest != null) {
            val iconResTrack = if (trackNearest) R.drawable.ic_car_track else R.drawable.ic_car_track_off
            val tint = if (trackNearest) {
                CarColor.createCustom(resolveUserAccentColor(0), resolveUserAccentColor(1))
            } else {
                CarColor.DEFAULT
            }
            builder.addAction(
                Action.Builder()
                    .setIcon(
                        CarIcon.Builder(IconCompat.createWithResource(carContext, iconResTrack))
                            .setTint(tint)
                            .build()
                    )
                    .setOnClickListener { onToggleTrackNearest() }
                    .build()
            )
        }
        return builder
            .addAction(toggleAction)
            .build()
    }

    fun buildRefreshActionStrip(onRefresh: () -> Unit): ActionStrip {
        return ActionStrip.Builder()
            .addAction(buildRefreshAction(onRefresh))
            .build()
    }

    fun buildMapController(): MapController {
        val mapStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_car_zoom_in)).build())
                    .setOnClickListener { zoomBy(1) }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_car_zoom_out)).build())
                    .setOnClickListener { zoomBy(-1) }
                    .build()
            )
            .build()
        return MapController.Builder()
            .setMapActionStrip(mapStrip)
            .build()
    }

    private fun resolveMinZoom(width: Int, height: Int, area: Rect?): Int {
        if (sites.isEmpty()) return 4
        val first = focusedSite ?: sites.first()
        val allPoints = buildList {
            add(first.userLatitude to first.userLongitude)
            sites.forEach { add(it.latitude to it.longitude) }
        }
        return AntennaMapWidgetRenderer.fitZoomForPoints(allPoints, width, height, area, maxZoom = CAR_SURFACE_CENTERED_ZOOM)
    }

    private fun zoomBy(delta: Int) {
        val width: Int
        val height: Int
        val area: Rect?
        synchronized(surfaceLock) {
            width = surfaceWidth
            height = surfaceHeight
            area = stableArea
        }
        val minZoom = resolveMinZoom(width, height, area)
        val currentManual = manualCamera
        if (currentManual == null) {
            val baseCamera = currentCamera() ?: return
            val targetZoom = (baseCamera.zoom + delta).coerceIn(minZoom, 17)
            val actualDelta = targetZoom - baseCamera.zoom
            if (actualDelta == 0) return
            userZoomOffset += actualDelta
            scheduleRender()
            return
        }
        manualCamera = AntennaMapWidgetRenderer.zoomSurfaceCamera(
            currentManual,
            delta,
            width,
            height,
            area,
            minZoom = minZoom
        )
        scheduleRender()
    }

    private fun buildRefreshAction(onRefresh: () -> Unit): Action {
        return Action.Builder()
            .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_car_refresh)).build())
            .setOnClickListener {
                forceRefresh()
                onRefresh()
            }
            .build()
    }

    private fun buildWidgetMapData(): WidgetMapData? {
        val reference = focusedSite ?: sites.firstOrNull()
        val userLat = reference?.userLatitude ?: previewLocation?.first ?: return null
        val userLon = reference?.userLongitude ?: previewLocation?.second ?: return null
        val widgetSites = sites.map { site ->
            val keys = OperatorColors.keysFor(site.operators).ifEmpty {
                site.antennas.flatMap { OperatorColors.keysFor(it.operateur) }.distinct()
            }
            WidgetMapSiteData(
                id = site.idAnfr,
                operatorKeys = keys,
                distanceMeters = site.distanceMeters,
                distanceLabel = formatCarDistance(site.distanceMeters),
                latitude = site.latitude,
                longitude = site.longitude,
                antennas = site.antennas.map { antenna ->
                    WidgetMapAntennaData(
                        id = antenna.idAnfr,
                        operatorName = antenna.operateur,
                        azimuts = antenna.azimuts,
                        azimutsFh = antenna.azimutsFh
                    )
                }
            )
        }
        return WidgetMapData(
            userLat = userLat,
            userLon = userLon,
            sites = widgetSites
        )
    }

    private fun currentCamera(mode: MiniMapViewMode = viewMode): WidgetMapCamera? {
        if (mode == viewMode) {
            manualCamera?.let { return it }
        }
        val width: Int
        val height: Int
        val area: Rect?
        synchronized(surfaceLock) {
            width = surfaceWidth
            height = surfaceHeight
            area = stableArea
        }
        if (width <= 0 || height <= 0) return null
        val target = focusedSite ?: sites.firstOrNull()
        if (target == null) {
            val preview = previewLocation ?: return null
            return AntennaMapWidgetRenderer.surfaceCameraCenteredOn(
                latitude = preview.first,
                longitude = preview.second,
                zoom = (15 + userZoomOffset).coerceIn(4, 17),
                width = width,
                height = height,
                stableArea = area
            )
        }
        val minZoom = resolveMinZoom(width, height, area)
        return when (mode) {
            MiniMapViewMode.AntennaCentered -> {
                AntennaMapWidgetRenderer.surfaceCameraCenteredOn(
                    latitude = target.latitude,
                    longitude = target.longitude,
                    zoom = (CAR_SURFACE_CENTERED_ZOOM + userZoomOffset).coerceIn(minZoom, 17),
                    width = width,
                    height = height,
                    stableArea = area
                )
            }
            MiniMapViewMode.UserToAntenna -> {
                val points = if (focusedSite != null) {
                    listOf(
                        target.userLatitude to target.userLongitude,
                        target.latitude to target.longitude
                    )
                } else {
                    buildList {
                        add(target.userLatitude to target.userLongitude)
                        sites.take(CAR_SURFACE_LIST_FIT_LIMIT).forEach {
                            add(it.latitude to it.longitude)
                        }
                    }
                }
                AntennaMapWidgetRenderer.surfaceCameraForPoints(
                    points = points,
                    width = width,
                    height = height,
                    stableArea = area,
                    zoomOffset = userZoomOffset,
                    minZoom = minZoom
                )
            }
        }
    }

    private fun resolveUserAccentColor(effectiveIgnStyle: Int): Int {
        val isDarkMap = effectiveIgnStyle == 1 || effectiveIgnStyle == 2
        val palette = AppColorPalette.fromKey(AppConfig.colorPalette.value)
        val scheme = if (palette == AppColorPalette.Dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (isDarkMap) dynamicDarkColorScheme(carContext) else dynamicLightColorScheme(carContext)
        } else {
            appStaticColorScheme(palette, isDarkMap)
        }
        return appAccessibleDarkColorScheme(scheme, isDarkMap).primary.toArgb()
    }

    private fun renderOptionsForMode(
        mode: MiniMapViewMode,
        target: CarSiteListItem?,
        userAccentColor: Int
    ): WidgetMapRenderOptions {
        return WidgetMapRenderOptions(
            defaultOperator = AppConfig.defaultOperator.value,
            showAzimuths = AppConfig.showAzimuths.value,
            showAzimuthCones = AppConfig.showAzimuthsCone.value,
            showTechnoFh = AppConfig.showTechnoFH.value,
            drawSiteOverlays = routeSteps.isEmpty(),
            userPathTarget = if (routeSteps.isEmpty() && mode == MiniMapViewMode.UserToAntenna && target != null) {
                target.latitude to target.longitude
            } else {
                null
            },
            userLocationColor = userAccentColor,
            routeSegments = routeSegments,
            routeSteps = routeSteps
        )
    }

    private fun drawBitmapOnSurface(activeSurface: Surface, bitmap: Bitmap) {
        synchronized(surfaceLock) {
            if (surface !== activeSurface || !activeSurface.isValid || bitmap.isRecycled) return@synchronized
            var canvas: Canvas? = null
            try {
                // lockCanvas(null) évite les crashs natifs HWUI sur certaines surfaces virtuelles Android Auto.
                canvas = activeSurface.lockCanvas(null)
                canvas?.drawBitmap(bitmap, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
            } catch (error: Throwable) {
                AppFileLog.e(CAR_SURFACE_LOG_TAG, "Echec du dessin sur le Canvas de la surface", error)
            } finally {
                if (canvas != null) {
                    runCatching { activeSurface.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }

    private fun scheduleRender() {
        val activeSurface: Surface
        val width: Int
        val height: Int
        val areaKey: String
        synchronized(surfaceLock) {
            val s = surface ?: return
            if (!s.isValid || surfaceWidth <= 0 || surfaceHeight <= 0) return
            activeSurface = s
            width = surfaceWidth
            height = surfaceHeight
            areaKey = stableArea?.flattenToString() ?: "full"
        }
        val effectiveIgnStyle = resolveCarIgnStyle(carContext)
        val data = buildWidgetMapData()
        if (data == null) {
            // Évite un fond noir (ou clair) sur la surface tant qu'aucune position n'est encore connue.
            val fallbackCanvas = synchronized(surfaceLock) {
                if (surface === activeSurface && activeSurface.isValid) {
                    runCatching { activeSurface.lockCanvas(null) }.getOrNull()
                } else null
            }
            if (fallbackCanvas != null) {
                try {
                    val color = if (effectiveIgnStyle == 1) {
                        android.graphics.Color.rgb(24, 28, 36)
                    } else {
                        android.graphics.Color.rgb(226, 232, 240)
                    }
                    fallbackCanvas.drawColor(color)
                } finally {
                    runCatching { activeSurface.unlockCanvasAndPost(fallbackCanvas) }
                }
            }
            return
        }
        val mode = viewMode
        val camera = currentCamera(mode) ?: return
        val target = focusedSite
        val userAccentColor = resolveUserAccentColor(effectiveIgnStyle)
        val providerKey = "${AppConfig.mapProvider.intValue}:$effectiveIgnStyle:$userAccentColor:z$userZoomOffset"
        val userLocKey = "${String.format(java.util.Locale.US, "%.5f", data.userLat)},${String.format(java.util.Locale.US, "%.5f", data.userLon)}"
        val key = if (routeSignature.isNotEmpty()) {
            "trip|$providerKey|$routeSignature|$userLocKey|${width}x${height}|$areaKey"
        } else if (sites.isEmpty()) {
            "preview|$providerKey|$userLocKey|${width}x${height}|$areaKey"
        } else {
            "$providerKey|${target?.idAnfr}|$userLocKey|${sites.size}|${width}x${height}|$areaKey"
        }

        if (manualCamera == null) {
            val cached = synchronized(cachedModeBitmaps) {
                if (cachedKey != key) {
                    cachedModeBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
                    cachedModeBitmaps.clear()
                    cachedKey = key
                    null
                } else {
                    cachedModeBitmaps[mode]?.takeUnless { it.isRecycled }
                }
            }
            if (cached != null) {
                renderJob?.cancel()
                inFlightKey = null
                inFlightMode = null
                drawBitmapOnSurface(activeSurface, cached)
                return
            }
            if (inFlightKey == key && inFlightMode == mode && renderJob?.isActive == true) {
                return
            }
        }

        val options = renderOptionsForMode(mode, target, userAccentColor)
        renderJob?.cancel()
        inFlightKey = if (manualCamera == null) key else null
        inFlightMode = mode
        renderJob = scope.launch {
            var transientBitmap: Bitmap? = null
            try {
                // Passe 1 : rendu immédiat depuis le cache mémoire/disque (sans attendre le réseau)
                // pour que la carte saute tout de suite sur l'antenne sélectionnée.
                val quickBitmap = withContext(Dispatchers.IO) {
                    AntennaMapWidgetRenderer.renderForSurface(
                        context = carContext,
                        data = data,
                        mapProvider = AppConfig.mapProvider.intValue,
                        ignStyle = effectiveIgnStyle,
                        width = width,
                        height = height,
                        options = options,
                        camera = camera,
                        drawBaseTiles = true,
                        allowNetwork = false
                    )
                }
                drawBitmapOnSurface(activeSurface, quickBitmap)
                if (!quickBitmap.isRecycled) quickBitmap.recycle()

                // Passe 2 : téléchargement des tuiles manquantes et mise à jour finale + cache.
                val rendered = withContext(Dispatchers.IO) {
                    AntennaMapWidgetRenderer.renderForSurface(
                        context = carContext,
                        data = data,
                        mapProvider = AppConfig.mapProvider.intValue,
                        ignStyle = effectiveIgnStyle,
                        width = width,
                        height = height,
                        options = options,
                        camera = camera,
                        drawBaseTiles = true,
                        allowNetwork = true
                    )
                }
                if (manualCamera == null) {
                    synchronized(cachedModeBitmaps) {
                        if (cachedKey == key) {
                            cachedModeBitmaps.put(mode, rendered)?.let { old ->
                                if (old !== rendered && !old.isRecycled) old.recycle()
                            }
                        } else {
                            transientBitmap = rendered
                        }
                    }
                } else {
                    transientBitmap = rendered
                }
                drawBitmapOnSurface(activeSurface, rendered)

                // Pré-rend silencieusement le mode alternatif pour un basculement instantané au clic.
                if (manualCamera == null) {
                    val otherMode = if (mode == MiniMapViewMode.UserToAntenna) {
                        MiniMapViewMode.AntennaCentered
                    } else {
                        MiniMapViewMode.UserToAntenna
                    }
                    val needsPrewarm = synchronized(cachedModeBitmaps) {
                        cachedKey == key && cachedModeBitmaps[otherMode]?.let { !it.isRecycled } != true
                    }
                    val otherCamera = currentCamera(otherMode)
                    if (needsPrewarm && otherCamera != null) {
                        val prewarmed = withContext(Dispatchers.IO) {
                            AntennaMapWidgetRenderer.renderForSurface(
                                context = carContext,
                                data = data,
                                mapProvider = AppConfig.mapProvider.intValue,
                                ignStyle = effectiveIgnStyle,
                                width = width,
                                height = height,
                                options = renderOptionsForMode(otherMode, target, userAccentColor),
                                camera = otherCamera,
                                drawBaseTiles = true
                            )
                        }
                        synchronized(cachedModeBitmaps) {
                            if (cachedKey == key) {
                                cachedModeBitmaps.put(otherMode, prewarmed)?.let { old ->
                                    if (old !== prewarmed && !old.isRecycled) old.recycle()
                                }
                            } else if (!prewarmed.isRecycled) {
                                prewarmed.recycle()
                            }
                        }
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                AppFileLog.e(CAR_SURFACE_LOG_TAG, "Echec du rendu sur la surface Android Auto", error)
            } finally {
                if (inFlightKey == key && inFlightMode == mode) {
                    inFlightKey = null
                    inFlightMode = null
                }
                transientBitmap?.let {
                    if (!it.isRecycled) it.recycle()
                }
            }
        }
    }

    companion object {
        fun supportsMapWithContent(carContext: CarContext): Boolean {
            val apiLevel = runCatching { carContext.carAppApiLevel }.getOrElse { 1 }
            if (apiLevel < 7) return false
            val hasSurfacePermission = runCatching {
                carContext.checkSelfPermission("androidx.car.app.ACCESS_SURFACE") ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
            }.getOrElse { false }
            return hasSurfacePermission || runCatching { MapWithContentTemplate.Builder() }.isSuccess
        }
    }
}
