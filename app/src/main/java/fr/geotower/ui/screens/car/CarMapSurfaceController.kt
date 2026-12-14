package fr.geotower.ui.screens.car

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.view.Surface
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.navigation.model.MapWithContentTemplate
import androidx.core.graphics.drawable.IconCompat
import fr.geotower.R
import fr.geotower.ui.components.MiniMapViewMode
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppFileLog
import fr.geotower.utils.OperatorColors
import fr.geotower.widget.AntennaMapWidgetRenderer
import fr.geotower.widget.WidgetMapAntennaData
import fr.geotower.widget.WidgetMapCamera
import fr.geotower.widget.WidgetMapData
import fr.geotower.widget.WidgetMapRenderOptions
import fr.geotower.widget.WidgetMapSiteData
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
 * - `UserToAntenna` (par défaut) : position utilisateur + antenne(s) avec ligne directe
 * - `AntennaCentered` : zoom centré sur l'antenne sélectionnée
 */
internal class CarMapSurfaceController(
    private val carContext: CarContext,
    private val scope: CoroutineScope
) {
    var viewMode: MiniMapViewMode = MiniMapViewMode.UserToAntenna
        private set

    private var surface: Surface? = null
    private var surfaceWidth: Int = 0
    private var surfaceHeight: Int = 0
    private var stableArea: Rect? = null

    private var sites: List<CarSiteListItem> = emptyList()
    private var focusedSite: CarSiteListItem? = null
    private var manualCamera: WidgetMapCamera? = null
    private var renderJob: Job? = null

    private val surfaceCallback = object : SurfaceCallback {
        override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
            surface = surfaceContainer.surface
            surfaceWidth = surfaceContainer.width
            surfaceHeight = surfaceContainer.height
            carLog("Surface disponible: ${surfaceWidth}x${surfaceHeight} (dpi=${surfaceContainer.dpi})")
            scheduleRender()
        }

        override fun onStableAreaChanged(stableArea: Rect) {
            this@CarMapSurfaceController.stableArea = Rect(stableArea)
            scheduleRender()
        }

        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
            carLog("Surface détruite")
            renderJob?.cancel()
            renderJob = null
            surface = null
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
            val baseCamera = currentCamera() ?: return
            manualCamera = AntennaMapWidgetRenderer.zoomSurfaceCamera(baseCamera, zoomDelta)
            scheduleRender()
        }
    }

    fun attach() {
        runCatching {
            carContext.getCarService(AppManager::class.java).setSurfaceCallback(surfaceCallback)
        }.onFailure {
            AppFileLog.e(CAR_SURFACE_LOG_TAG, "Impossible d'enregistrer le SurfaceCallback", it)
        }
    }

    fun pause() {
        renderJob?.cancel()
        renderJob = null
    }

    fun destroy() {
        pause()
        surface = null
    }

    fun setSites(sites: List<CarSiteListItem>, focusedSite: CarSiteListItem? = sites.firstOrNull()) {
        this.sites = sites
        this.focusedSite = focusedSite ?: sites.firstOrNull()
        this.manualCamera = null
        scheduleRender()
    }

    fun setSingleSite(site: CarSiteListItem) {
        this.sites = listOf(site)
        this.focusedSite = site
        this.manualCamera = null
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

    fun buildViewModeActionStrip(onToggled: () -> Unit): ActionStrip {
        val isUserMode = viewMode == MiniMapViewMode.UserToAntenna
        val title = carContext.getString(
            if (isUserMode) R.string.car_map_center_antenna else R.string.car_map_user_and_antenna
        )
        val iconRes = if (isUserMode) R.drawable.ic_place else R.drawable.ic_car_map
        val action = Action.Builder()
            .setTitle(title)
            .setIcon(CarIcon.Builder(IconCompat.createWithResource(carContext, iconRes)).build())
            .setOnClickListener {
                toggleViewMode()
                onToggled()
            }
            .build()
        return ActionStrip.Builder()
            .addAction(action)
            .build()
    }

    private fun buildWidgetMapData(): WidgetMapData? {
        val reference = focusedSite ?: sites.firstOrNull() ?: return null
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
            userLat = reference.userLatitude,
            userLon = reference.userLongitude,
            sites = widgetSites
        )
    }

    private fun currentCamera(): WidgetMapCamera? {
        manualCamera?.let { return it }
        if (surfaceWidth <= 0 || surfaceHeight <= 0) return null
        val target = focusedSite ?: sites.firstOrNull() ?: return null
        return when (viewMode) {
            MiniMapViewMode.AntennaCentered -> {
                AntennaMapWidgetRenderer.surfaceCameraCenteredOn(
                    latitude = target.latitude,
                    longitude = target.longitude,
                    zoom = CAR_SURFACE_CENTERED_ZOOM,
                    width = surfaceWidth,
                    height = surfaceHeight,
                    stableArea = stableArea
                )
            }
            MiniMapViewMode.UserToAntenna -> {
                val points = if (sites.size <= 1) {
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
                    width = surfaceWidth,
                    height = surfaceHeight,
                    stableArea = stableArea
                )
            }
        }
    }

    private fun scheduleRender() {
        val activeSurface = surface ?: return
        if (!activeSurface.isValid || surfaceWidth <= 0 || surfaceHeight <= 0) return
        val data = buildWidgetMapData() ?: return
        val camera = currentCamera() ?: return
        val target = focusedSite
        val options = WidgetMapRenderOptions(
            defaultOperator = AppConfig.defaultOperator.value,
            showAzimuths = AppConfig.showAzimuths.value,
            showAzimuthCones = AppConfig.showAzimuthsCone.value,
            showTechnoFh = AppConfig.showTechnoFH.value,
            drawSiteOverlays = true,
            userPathTarget = if (viewMode == MiniMapViewMode.UserToAntenna && target != null) {
                target.latitude to target.longitude
            } else {
                null
            }
        )

        renderJob?.cancel()
        renderJob = scope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    AntennaMapWidgetRenderer.renderForSurface(
                        context = carContext,
                        data = data,
                        mapProvider = AppConfig.mapProvider.intValue,
                        ignStyle = AppConfig.ignStyle.intValue,
                        width = surfaceWidth,
                        height = surfaceHeight,
                        options = options,
                        camera = camera,
                        drawBaseTiles = true
                    )
                }
                if (!activeSurface.isValid) {
                    bitmap.recycle()
                    return@launch
                }
                var canvas: Canvas? = null
                try {
                    canvas = runCatching { activeSurface.lockHardwareCanvas() }
                        .getOrElse { activeSurface.lockCanvas(null) }
                    canvas?.drawBitmap(bitmap, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                } finally {
                    if (canvas != null) {
                        runCatching { activeSurface.unlockCanvasAndPost(canvas) }
                    }
                    bitmap.recycle()
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                AppFileLog.e(CAR_SURFACE_LOG_TAG, "Echec du rendu sur la surface Android Auto", error)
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
            // Sur Android Auto, ACCESS_SURFACE est une permission normale accordée à l'installation
            // dès qu'elle est déclarée dans le manifeste.
            return hasSurfacePermission || runCatching { MapWithContentTemplate.Builder() }.isSuccess
        }
    }
}
