package fr.geotower.ui.screens.car

import android.graphics.Bitmap
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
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
import fr.geotower.utils.MapEngineConfig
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
    private var surfaceDpi: Int = 160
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
    private var currentSpeedKmH: Int? = null
    private var animatedUserLat: Double? = null
    private var animatedUserLon: Double? = null
    private var locationAnimJob: Job? = null
    private var lastPresentedBitmap: Bitmap? = null
    private var transientPresentedBitmap: Bitmap? = null
    private var lastPresentedCamera: WidgetMapCamera? = null
    private var lastPresentedAccentColor: Int? = null
    private var cachedTargetMarkerKey: String? = null
    private var cachedTargetMarkerBitmap: Bitmap? = null
    private var zoomInRect: android.graphics.RectF? = null
    private var zoomOutRect: android.graphics.RectF? = null
    private var mapLibreRenderer: CarMapLibreRenderer? = null
    private var mapLibreDisabledForSession: Boolean = false
    private var renderJob: Job? = null

    private fun shouldUseMapLibre(): Boolean {
        if (mapLibreDisabledForSession) return false
        return AppConfig.supports3DMap.value &&
            isCarMapLibreEnabled(carContext) &&
            AppConfig.mapProvider.intValue != fr.geotower.utils.MapProviderRules.OFFLINE
    }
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
                surfaceDpi = surfaceContainer.dpi.takeIf { it > 0 } ?: 160
            }
            carLog("Surface disponible: ${surfaceContainer.width}x${surfaceContainer.height} (dpi=${surfaceContainer.dpi})")
            val activeSurface = surfaceContainer.surface
            if (activeSurface != null && shouldUseMapLibre()) {
                attachMapLibre(activeSurface, surfaceContainer.width, surfaceContainer.height, surfaceDpi)
            } else {
                mapLibreRenderer?.release()
                mapLibreRenderer = null
                scheduleRender()
            }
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
                mapLibreRenderer?.onStableAreaChanged(stableArea)
                if (mapLibreRenderer == null) {
                    scheduleRender()
                }
            }
        }

        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
            carLog("Surface détruite")
            renderJob?.cancel()
            renderJob = null
            mapLibreRenderer?.release()
            mapLibreRenderer = null
            synchronized(surfaceLock) {
                if (surface === surfaceContainer.surface) {
                    surface = null
                }
            }
        }

        override fun onScroll(distanceX: Float, distanceY: Float) {
            val ml = mapLibreRenderer
            if (ml != null) {
                ml.onScroll(distanceX, distanceY)
                return
            }
            val baseCamera = currentCamera() ?: return
            val nextCamera = AntennaMapWidgetRenderer.panSurfaceCamera(baseCamera, distanceX, distanceY)
            manualCamera = nextCamera
            redrawPanPreview(nextCamera)
            scheduleRender(debounceMs = 120L)
        }

        override fun onFling(velocityX: Float, velocityY: Float) {
            mapLibreRenderer?.onFling(velocityX, velocityY)
        }

        override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) {
            val ml = mapLibreRenderer
            if (ml != null) {
                ml.onScale(scaleFactor)
                return
            }
            val zoomDelta = when {
                scaleFactor > 1.15f -> 1
                scaleFactor < 0.85f -> -1
                else -> return
            }
            zoomBy(zoomDelta)
        }

        override fun onClick(x: Float, y: Float) {
            if (mapLibreRenderer?.onClick(x, y) == true) return
            when {
                zoomInRect?.contains(x, y) == true -> zoomBy(1)
                zoomOutRect?.contains(x, y) == true -> zoomBy(-1)
            }
        }
    }

    private fun attachMapLibre(activeSurface: Surface, width: Int, height: Int, dpi: Int) {
        if (width <= 0 || height <= 0 || !activeSurface.isValid) return
        val ml = mapLibreRenderer ?: CarMapLibreRenderer(carContext).also { mapLibreRenderer = it }
        ml.attach(activeSurface, width, height, dpi) {
            mapLibreDisabledForSession = true
            mapLibreRenderer = null
            scheduleRender()
        }
        stableArea?.let { ml.onStableAreaChanged(it) }
        ml.setAccentColor(resolveUserAccentColor(resolveCarIgnStyle(carContext)))
        ml.setState(
            sites = sites,
            focusedSite = focusedSite,
            viewMode = viewMode,
            userLat = animatedUserLat ?: previewLocation?.first,
            userLon = animatedUserLon ?: previewLocation?.second,
            routeSegments = routeSegments,
            routeSteps = routeSteps,
            resetCamera = true
        )
        ml.updateSpeed(currentSpeedKmH)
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
        locationAnimJob?.cancel()
        locationAnimJob = null
    }

    fun destroy() {
        pause()
        mapLibreRenderer?.release()
        mapLibreRenderer = null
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
        synchronized(surfaceLock) {
            lastPresentedBitmap = null
            lastPresentedCamera = null
            transientPresentedBitmap?.let { if (!it.isRecycled) it.recycle() }
            transientPresentedBitmap = null
        }
    }

    fun setPreviewLocation(latitude: Double, longitude: Double) {
        if (!latitude.isFinite() || !longitude.isFinite()) return
        previewLocation = latitude to longitude
        mapLibreRenderer?.let { ml ->
            ml.updateLiveUserPosition(latitude, longitude, currentSpeedKmH)
            return
        }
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
        val sameSiteSet = !targetChanged && sites.map { it.idAnfr } == newSites.map { it.idAnfr }
        val unchanged = sites == newSites && !targetChanged
        sites = newSites
        focusedSite = target
        if (targetChanged) {
            userZoomOffset = 0
        }
        mapLibreRenderer?.let { ml ->
            ml.setState(
                sites = sites,
                focusedSite = focusedSite,
                viewMode = viewMode,
                userLat = animatedUserLat ?: target?.userLatitude ?: previewLocation?.first,
                userLon = animatedUserLon ?: target?.userLongitude ?: previewLocation?.second,
                routeSegments = routeSegments,
                routeSteps = routeSteps,
                resetCamera = targetChanged
            )
            return
        }
        if (sameSiteSet) {
            if (!unchanged && routeSteps.isEmpty()) {
                redrawLiveOverlayOnly()
            }
            return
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
        mapLibreRenderer?.let { ml ->
            ml.setState(
                sites = sites,
                focusedSite = focusedSite,
                viewMode = viewMode,
                userLat = userLat,
                userLon = userLon,
                routeSegments = routeSegments,
                routeSteps = routeSteps,
                resetCamera = true
            )
            return
        }
        scheduleRender()
    }

    fun selectSite(site: CarSiteListItem) {
        if (focusedSite?.idAnfr == site.idAnfr) return
        focusedSite = site
        manualCamera = null
        userZoomOffset = 0
        mapLibreRenderer?.let { ml ->
            ml.setState(
                sites = sites,
                focusedSite = focusedSite,
                viewMode = viewMode,
                userLat = animatedUserLat ?: site.userLatitude,
                userLon = animatedUserLon ?: site.userLongitude,
                routeSegments = routeSegments,
                routeSteps = routeSteps,
                resetCamera = true
            )
            return
        }
        scheduleRender()
    }

    fun refreshThemeIfNeeded() {
        val wantMapLibre = shouldUseMapLibre()
        val activeSurface = synchronized(surfaceLock) { surface }
        if (wantMapLibre && mapLibreRenderer == null && activeSurface != null && activeSurface.isValid) {
            attachMapLibre(activeSurface, surfaceWidth, surfaceHeight, surfaceDpi)
            return
        }
        if (!wantMapLibre && mapLibreRenderer != null) {
            mapLibreRenderer?.release()
            mapLibreRenderer = null
            scheduleRender()
            return
        }
        mapLibreRenderer?.let { ml ->
            ml.setAccentColor(resolveUserAccentColor(resolveCarIgnStyle(carContext)))
            ml.refreshStyleIfNeeded()
            return
        }
        val currentProviderKey = "${AppConfig.mapProvider.intValue}:${resolveCarIgnStyle(carContext)}"
        val cached = cachedKey ?: return
        if (!cached.startsWith("$currentProviderKey|") && !cached.startsWith("preview|$currentProviderKey|")) {
            scheduleRender()
        }
    }

    fun updateLiveLocation(location: android.location.Location?) {
        if (location == null) return
        updateSpeed(location)
        val targetLat = location.latitude
        val targetLon = location.longitude
        if (!targetLat.isFinite() || !targetLon.isFinite()) return
        previewLocation = targetLat to targetLon

        mapLibreRenderer?.let { ml ->
            animatedUserLat = targetLat
            animatedUserLon = targetLon
            ml.updateLiveUserPosition(targetLat, targetLon, currentSpeedKmH)
            return
        }

        val startLat = animatedUserLat ?: targetLat
        val startLon = animatedUserLon ?: targetLon
        if (startLat == targetLat && startLon == targetLon) return

        locationAnimJob?.cancel()
        if (kotlin.math.abs(targetLat - startLat) < 1e-6 && kotlin.math.abs(targetLon - startLon) < 1e-6) {
            animatedUserLat = targetLat
            animatedUserLon = targetLon
            redrawLiveOverlayOnly()
            return
        }
        locationAnimJob = scope.launch {
            val steps = 18
            for (step in 1..steps) {
                val t = step.toFloat() / steps.toFloat()
                // Ease-out quadratique pour un glissement naturel
                val eased = 1f - (1f - t) * (1f - t)
                animatedUserLat = startLat + (targetLat - startLat) * eased
                animatedUserLon = startLon + (targetLon - startLon) * eased
                redrawLiveOverlayOnly()
                if (step < steps) {
                    delay(30L)
                }
            }
        }
    }

    fun updateSpeed(location: android.location.Location?) {
        val nextSpeedKmH = if (location != null && location.hasSpeed()) {
            (location.speed * 3.6f).roundToInt().coerceAtLeast(0)
        } else {
            0
        }
        if (nextSpeedKmH != currentSpeedKmH) {
            currentSpeedKmH = nextSpeedKmH
            mapLibreRenderer?.updateSpeed(nextSpeedKmH)
            if (mapLibreRenderer == null && AppConfig.showSpeedometer.value) {
                scheduleRender()
            }
        }
    }

    fun forceRefresh() {
        manualCamera = null
        userZoomOffset = 0
        mapLibreRenderer?.let { ml ->
            ml.setAccentColor(resolveUserAccentColor(resolveCarIgnStyle(carContext)))
            ml.refreshStyleIfNeeded()
            ml.forceResetCamera()
            return
        }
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
        mapLibreRenderer?.let { ml ->
            ml.setState(
                sites = sites,
                focusedSite = focusedSite,
                viewMode = viewMode,
                userLat = animatedUserLat ?: previewLocation?.first,
                userLon = animatedUserLon ?: previewLocation?.second,
                routeSegments = routeSegments,
                routeSteps = routeSteps,
                resetCamera = true
            )
            return
        }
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

    private fun effectiveStableArea(area: Rect?, width: Int, height: Int): Rect? {
        if (width <= 0 || height <= 0) return area
        val scale = maxOf(surfaceDpi / 160f, height / 480f).coerceIn(1.5f, 3.0f)
        val controlsReserve = (76f * scale).roundToInt()
        val base = area?.takeUnless { it.isEmpty } ?: Rect(0, 0, width, height)
        val maxRight = (width - controlsReserve).coerceAtLeast((base.left + 80).coerceAtMost(width))
        val adjustedRight = minOf(base.right, maxRight)
        return Rect(base.left, base.top, adjustedRight, base.bottom)
    }

    private fun zoomBy(delta: Int) {
        val width: Int
        val height: Int
        val area: Rect?
        synchronized(surfaceLock) {
            width = surfaceWidth
            height = surfaceHeight
            area = effectiveStableArea(stableArea, width, height)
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
            area = effectiveStableArea(stableArea, width, height)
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
            drawUserOverlay = false,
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

    private fun drawBitmapOnSurface(
        activeSurface: Surface,
        bitmap: Bitmap,
        camera: WidgetMapCamera? = lastPresentedCamera,
        accentColor: Int? = lastPresentedAccentColor,
        isTransient: Boolean = false
    ) {
        synchronized(surfaceLock) {
            if (surface !== activeSurface || !activeSurface.isValid || bitmap.isRecycled) return@synchronized
            if (isTransient) {
                transientPresentedBitmap?.let { prev ->
                    if (prev !== bitmap && !prev.isRecycled) prev.recycle()
                }
                transientPresentedBitmap = bitmap
            }
            lastPresentedBitmap = bitmap
            if (camera != null) lastPresentedCamera = camera
            if (accentColor != null) lastPresentedAccentColor = accentColor

            var canvas: Canvas? = null
            try {
                // lockCanvas(null) évite les crashs natifs HWUI sur certaines surfaces virtuelles Android Auto.
                canvas = activeSurface.lockCanvas(null)
                if (canvas != null) {
                    canvas.drawBitmap(bitmap, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                    if (camera != null) {
                        drawLiveUserOverlay(canvas, camera, accentColor)
                    }
                    drawSpeedometerOverlay(canvas)
                }
            } catch (error: Throwable) {
                AppFileLog.e(CAR_SURFACE_LOG_TAG, "Echec du dessin sur le Canvas de la surface", error)
            } finally {
                if (canvas != null) {
                    runCatching { activeSurface.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }

    private fun redrawLiveOverlayOnly() {
        synchronized(surfaceLock) {
            val activeSurface = surface ?: return
            if (!activeSurface.isValid) return
            val bmp = lastPresentedBitmap?.takeUnless { it.isRecycled } ?: return
            val camera = lastPresentedCamera ?: return
            val accentColor = lastPresentedAccentColor
            var canvas: Canvas? = null
            try {
                canvas = activeSurface.lockCanvas(null)
                if (canvas != null) {
                    canvas.drawBitmap(bmp, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                    drawLiveUserOverlay(canvas, camera, accentColor)
                    drawSpeedometerOverlay(canvas)
                }
            } catch (error: Throwable) {
                AppFileLog.e(CAR_SURFACE_LOG_TAG, "Echec du dessin temps réel sur la surface", error)
            } finally {
                if (canvas != null) {
                    runCatching { activeSurface.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }

    private fun redrawPanPreview(toCamera: WidgetMapCamera) {
        synchronized(surfaceLock) {
            val activeSurface = surface ?: return
            if (!activeSurface.isValid) return
            val bmp = lastPresentedBitmap?.takeUnless { it.isRecycled } ?: return
            val baseCam = lastPresentedCamera ?: return
            if (baseCam.zoom != toCamera.zoom) return
            val dx = (AntennaMapWidgetRenderer.lonToPixelX(baseCam.centerLon, baseCam.zoom) -
                AntennaMapWidgetRenderer.lonToPixelX(toCamera.centerLon, toCamera.zoom)).toFloat()
            val dy = (AntennaMapWidgetRenderer.latToPixelY(baseCam.centerLat, baseCam.zoom) -
                AntennaMapWidgetRenderer.latToPixelY(toCamera.centerLat, toCamera.zoom)).toFloat()
            var canvas: Canvas? = null
            try {
                canvas = activeSurface.lockCanvas(null)
                if (canvas != null) {
                    val matrix = android.graphics.Matrix().apply { setTranslate(dx, dy) }
                    canvas.drawColor(
                        if (isCarAppDarkTheme(carContext)) android.graphics.Color.rgb(24, 28, 36)
                        else android.graphics.Color.rgb(226, 232, 240)
                    )
                    canvas.drawBitmap(bmp, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
                    drawLiveUserOverlay(canvas, toCamera, lastPresentedAccentColor)
                    drawSpeedometerOverlay(canvas)
                }
            } catch (_: Throwable) {
            } finally {
                if (canvas != null) {
                    runCatching { activeSurface.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }

    private fun drawLiveUserOverlay(canvas: Canvas, camera: WidgetMapCamera, accentColor: Int?) {
        val data = buildWidgetMapData() ?: return
        val userLat = animatedUserLat ?: data.userLat
        val userLon = animatedUserLon ?: data.userLon
        val target = focusedSite
        val targetLat = if (routeSteps.isEmpty() && viewMode == MiniMapViewMode.UserToAntenna && target != null) {
            target.latitude
        } else null
        val targetLon = if (routeSteps.isEmpty() && viewMode == MiniMapViewMode.UserToAntenna && target != null) {
            target.longitude
        } else null
        val density = carContext.resources.displayMetrics.density.coerceAtLeast(1f)
        val targetMarkerBmp = if (target != null && targetLat != null && targetLon != null && target.antennas.isNotEmpty()) {
            val satContrast = resolveCarIgnStyle(carContext) == 2
            val markerKey = "${target.idAnfr}:$satContrast:${AppConfig.defaultOperator.value}"
            if (cachedTargetMarkerKey != markerKey || cachedTargetMarkerBitmap?.isRecycled == true) {
                cachedTargetMarkerKey = markerKey
                cachedTargetMarkerBitmap = fr.geotower.utils.MapUtils.createAdaptiveMarker(
                    context = carContext,
                    siteAntennas = target.antennas,
                    showAzimuths = false,
                    defaultOp = AppConfig.defaultOperator.value,
                    satelliteContrast = satContrast
                ).bitmap
            }
            cachedTargetMarkerBitmap
        } else {
            null
        }
        AntennaMapWidgetRenderer.drawUserOverlayOnSurface(
            canvas = canvas,
            camera = camera,
            width = surfaceWidth,
            height = surfaceHeight,
            userLat = userLat,
            userLon = userLon,
            targetLat = targetLat,
            targetLon = targetLon,
            density = density,
            accentColor = accentColor,
            targetMarkerBitmap = targetMarkerBmp
        )
    }

    private fun drawSpeedometerOverlay(canvas: Canvas) {
        val scale = maxOf(surfaceDpi / 160f, surfaceHeight / 480f).coerceIn(1.5f, 3.0f)
        val area = stableArea?.takeUnless { it.isEmpty }
        val bottomBound = area?.bottom ?: surfaceHeight
        val rightEdge = surfaceWidth
        if (rightEdge <= 0 || bottomBound <= 0) return

        val radius = 24f * scale
        val marginRight = 14f * scale
        val marginBottom = 12f * scale
        val gap = 10f * scale
        val cx = (rightEdge - marginRight - radius).coerceAtLeast(radius + 8f * scale)
        val showSpeed = AppConfig.showSpeedometer.value && currentSpeedKmH != null

        val isDark = carContext.isDarkMode
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) {
                android.graphics.Color.argb(230, 32, 33, 36)
            } else {
                android.graphics.Color.argb(242, 255, 255, 255)
            }
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * scale
            color = if (isDark) {
                android.graphics.Color.argb(90, 255, 255, 255)
            } else {
                android.graphics.Color.argb(55, 0, 0, 0)
            }
        }
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * scale
            strokeCap = Paint.Cap.ROUND
            color = if (isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
        }

        // Pile en bas à droite : [+] en haut, [-] au milieu, [Compteur] tout en bas.
        var nextBottom = bottomBound - marginBottom
        if (showSpeed) {
            val speedKmH = currentSpeedKmH ?: 0
            val isMph = AppConfig.speedUnit.intValue == 1
            val displaySpeed = if (isMph) (speedKmH * 0.621371).roundToInt() else speedKmH
            val speedText = displaySpeed.toString()
            val unitLabel = if (isMph) "mph" else "km/h"
            val speedCy = (nextBottom - radius).coerceAtLeast(radius + 8f * scale)

            val speedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = if (speedText.length >= 3) 14f * scale else 16f * scale
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
                color = if (isDark) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            }
            val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 8.5f * scale
                textAlign = Paint.Align.CENTER
                color = if (isDark) {
                    android.graphics.Color.argb(190, 255, 255, 255)
                } else {
                    android.graphics.Color.argb(180, 0, 0, 0)
                }
            }
            canvas.drawCircle(cx, speedCy, radius, bgPaint)
            canvas.drawCircle(cx, speedCy, radius, borderPaint)
            canvas.drawText(speedText, cx, speedCy + 2f * scale, speedPaint)
            canvas.drawText(unitLabel, cx, speedCy + 13f * scale, unitPaint)
            nextBottom = speedCy - radius - gap
        }

        val minusCy = (nextBottom - radius).coerceAtLeast(radius + 8f * scale)
        canvas.drawCircle(cx, minusCy, radius, bgPaint)
        canvas.drawCircle(cx, minusCy, radius, borderPaint)
        val arm = 7.5f * scale
        canvas.drawLine(cx - arm, minusCy, cx + arm, minusCy, iconPaint)
        zoomOutRect = android.graphics.RectF(cx - radius, minusCy - radius, cx + radius, minusCy + radius)

        val plusCy = (minusCy - radius - gap - radius).coerceAtLeast(radius + 8f * scale)
        canvas.drawCircle(cx, plusCy, radius, bgPaint)
        canvas.drawCircle(cx, plusCy, radius, borderPaint)
        canvas.drawLine(cx - arm, plusCy, cx + arm, plusCy, iconPaint)
        canvas.drawLine(cx, plusCy - arm, cx, plusCy + arm, iconPaint)
        zoomInRect = android.graphics.RectF(cx - radius, plusCy - radius, cx + radius, plusCy + radius)
    }

    private fun scheduleRender(debounceMs: Long = 0L) {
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
        } else if (mode == MiniMapViewMode.AntennaCentered) {
            "$providerKey|${target?.idAnfr}|${sites.size}|${width}x${height}|$areaKey"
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
                drawBitmapOnSurface(activeSurface, cached, camera, userAccentColor, isTransient = false)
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
            try {
                if (debounceMs > 0L) {
                    delay(debounceMs)
                }
                // Passe 1 : rendu immédiat depuis le cache mémoire/disque (sans attendre le réseau)
                // pour que la carte saute tout de suite sur l'antenne sélectionnée.
                val quickResult = withContext(Dispatchers.IO) {
                    AntennaMapWidgetRenderer.renderForSurfaceWithStatus(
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
                val quickBitmap = quickResult.bitmap
                val needsNetworkPass = quickResult.hasMissingTiles &&
                    AppConfig.mapProvider.intValue != fr.geotower.utils.MapProviderRules.OFFLINE

                if (!needsNetworkPass) {
                    var isTransientQuick = true
                    if (manualCamera == null) {
                        synchronized(cachedModeBitmaps) {
                            if (cachedKey == key) {
                                cachedModeBitmaps.put(mode, quickBitmap)?.let { old ->
                                    if (old !== quickBitmap && !old.isRecycled) old.recycle()
                                }
                                isTransientQuick = false
                            }
                        }
                    }
                    drawBitmapOnSurface(activeSurface, quickBitmap, camera, userAccentColor, isTransient = isTransientQuick)
                } else {
                    drawBitmapOnSurface(activeSurface, quickBitmap, camera, userAccentColor, isTransient = true)

                    // Passe 2 : téléchargement uniquement s'il manquait des tuiles en cache.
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
                    var isTransientRendered = true
                    if (manualCamera == null) {
                        synchronized(cachedModeBitmaps) {
                            if (cachedKey == key) {
                                cachedModeBitmaps.put(mode, rendered)?.let { old ->
                                    if (old !== rendered && !old.isRecycled) old.recycle()
                                }
                                isTransientRendered = false
                            }
                        }
                    }
                    drawBitmapOnSurface(activeSurface, rendered, camera, userAccentColor, isTransient = isTransientRendered)
                }

                // Pré-rend silencieusement le mode alternatif après un court délai d'inactivité.
                if (manualCamera == null) {
                    delay(400L)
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
