package fr.geotower.ui.screens.car

import android.app.Presentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.view.Surface
import android.view.View
import android.widget.FrameLayout
import androidx.car.app.CarContext
import fr.geotower.data.trip.TripPlan
import fr.geotower.ui.components.MiniMapViewMode
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppFileLog
import fr.geotower.utils.MapEngineConfig
import fr.geotower.utils.MapProviderRules
import fr.geotower.utils.MapUtils
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.PreferenceStores
import fr.geotower.widget.WidgetRouteStepData
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin

private const val MAPLIBRE_CAR_LOG_TAG = "GeoTowerCarMapLibre"

private const val SRC_ROUTE = "car-route-src"
private const val SRC_AZIMUTHS = "car-azimuts-src"
private const val SRC_AZIMUTH_TIPS = "car-azimuts-tips-src"
private const val SRC_USER_LINE = "car-user-line-src"
private const val SRC_SITES = "car-sites-src"
private const val SRC_STEPS = "car-steps-src"
private const val SRC_USER_DOT = "car-user-dot-src"

private const val LYR_ROUTE_OUTLINE = "car-route-outline"
private const val LYR_ROUTE_FILL = "car-route-fill"
private const val LYR_AZIMUTS_OUTLINE = "car-azimuts-outline"
private const val LYR_AZIMUTS_FILL = "car-azimuts-fill"
private const val LYR_AZIMUT_TIPS = "car-azimut-tips"
private const val LYR_USER_LINE_OUTLINE = "car-user-line-outline"
private const val LYR_USER_LINE_FILL = "car-user-line-fill"
private const val LYR_SITES_OUTLINE = "car-sites-outline"
private const val LYR_SITES_FILL = "car-sites-fill"
private const val LYR_SITES_ICON = "car-sites-icon"
private const val LYR_STEPS_CIRCLE = "car-steps-circle"
private const val LYR_STEPS_LABEL = "car-steps-label"
private const val LYR_USER_HALO = "car-user-halo"
private const val LYR_USER_BORDER = "car-user-border"
private const val LYR_USER_DOT = "car-user-dot"

internal class CarMapLibreRenderer(
    private val carContext: CarContext
) {
    private var virtualDisplay: VirtualDisplay? = null
    private var presentation: Presentation? = null
    private var mapView: MapView? = null
    private var mapLibreMap: MapLibreMap? = null
    private var overlayView: CarControlsOverlayView? = null

    private var surfaceWidth: Int = 0
    private var surfaceHeight: Int = 0
    private var surfaceDpi: Int = 160
    private var stableArea: Rect? = null

    private var loadedStyleUri: String? = null
    private var hasManualCamera: Boolean = false

    private var sites: List<CarSiteListItem> = emptyList()
    private var focusedSite: CarSiteListItem? = null
    private var viewMode: MiniMapViewMode = MiniMapViewMode.UserToAntenna
    private var userLat: Double? = null
    private var userLon: Double? = null
    private var accentColor: Int = Color.rgb(72, 166, 255)
    private var currentSpeedKmH: Int? = null

    private var routeSegments: List<List<Pair<Double, Double>>> = emptyList()
    private var routeSteps: List<WidgetRouteStepData> = emptyList()

    private val zoomInRect = RectF()
    private val zoomOutRect = RectF()

    val isAttached: Boolean
        get() = mapLibreMap != null && virtualDisplay != null

    fun attach(
        surface: Surface,
        width: Int,
        height: Int,
        dpi: Int,
        onFatalError: () -> Unit
    ) {
        release()
        surfaceWidth = width
        surfaceHeight = height
        surfaceDpi = dpi.takeIf { it > 0 } ?: 160

        runCatching {
            val dm = carContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val vd = dm.createVirtualDisplay(
                "GeoTowerCarMap",
                width,
                height,
                surfaceDpi,
                surface,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY
            )
            virtualDisplay = vd

            val container = FrameLayout(carContext)
            val mv = MapView(carContext)
            val overlay = CarControlsOverlayView(carContext)
            container.addView(
                mv,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            container.addView(
                overlay,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )

            val pres = object : Presentation(carContext, vd.display) {}
            pres.setContentView(container)
            pres.show()

            mv.onCreate(null)
            mv.onStart()
            mv.onResume()

            presentation = pres
            mapView = mv
            overlayView = overlay

            mv.getMapAsync { map ->
                if (presentation == null) return@getMapAsync
                mapLibreMap = map
                map.uiSettings.apply {
                    isLogoEnabled = false
                    isAttributionEnabled = false
                    isCompassEnabled = false
                    isRotateGesturesEnabled = false
                    isTiltGesturesEnabled = false
                }
                applyPadding(map)
                map.addOnCameraIdleListener { updateAzimuthSourcesOnly() }
                loadCurrentStyle(map)
            }
        }.onFailure { error ->
            AppFileLog.e(MAPLIBRE_CAR_LOG_TAG, "Echec initialisation MapLibre sur Surface voiture, repli Canvas", error)
            release()
            onFatalError()
        }
    }

    fun release() {
        mapLibreMap = null
        loadedStyleUri = null
        runCatching { mapView?.onPause() }
        runCatching { mapView?.onStop() }
        runCatching { mapView?.onDestroy() }
        mapView = null
        overlayView = null
        runCatching { presentation?.dismiss() }
        presentation = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
    }

    fun onStableAreaChanged(area: Rect) {
        stableArea = Rect(area)
        mapLibreMap?.let(::applyPadding)
        overlayView?.invalidate()
        if (!hasManualCamera) {
            updateCamera(animate = false)
        }
    }

    fun setAccentColor(color: Int) {
        accentColor = color
        updateAllSources()
    }

    fun setState(
        sites: List<CarSiteListItem>,
        focusedSite: CarSiteListItem?,
        viewMode: MiniMapViewMode,
        userLat: Double?,
        userLon: Double?,
        routeSegments: List<List<Pair<Double, Double>>>,
        routeSteps: List<WidgetRouteStepData>,
        resetCamera: Boolean
    ) {
        this.sites = sites
        this.focusedSite = focusedSite
        this.viewMode = viewMode
        if (userLat != null && userLon != null) {
            this.userLat = userLat
            this.userLon = userLon
        }
        this.routeSegments = routeSegments
        this.routeSteps = routeSteps
        if (resetCamera) {
            hasManualCamera = false
        }
        updateAllSources()
        if (!hasManualCamera) {
            updateCamera(animate = true)
        }
    }

    fun updateLiveUserPosition(lat: Double, lon: Double, speedKmH: Int?) {
        userLat = lat
        userLon = lon
        currentSpeedKmH = speedKmH
        overlayView?.invalidate()
        updateUserSourcesOnly()
    }

    fun updateSpeed(speedKmH: Int?) {
        if (currentSpeedKmH != speedKmH) {
            currentSpeedKmH = speedKmH
            overlayView?.invalidate()
        }
    }

    fun refreshStyleIfNeeded() {
        val map = mapLibreMap ?: return
        val desiredUri = resolveStyleUri()
        if (desiredUri != loadedStyleUri) {
            loadCurrentStyle(map)
        }
        overlayView?.invalidate()
    }

    fun forceResetCamera() {
        hasManualCamera = false
        updateCamera(animate = true)
    }

    fun onScroll(distanceX: Float, distanceY: Float) {
        val map = mapLibreMap ?: return
        hasManualCamera = true
        map.scrollBy(-distanceX, -distanceY, 0L)
    }

    fun onFling(velocityX: Float, velocityY: Float) {
        val map = mapLibreMap ?: return
        hasManualCamera = true
        map.scrollBy(velocityX * 0.16f, velocityY * 0.16f, 320L)
    }

    fun onScale(scaleFactor: Float) {
        val map = mapLibreMap ?: return
        if (scaleFactor <= 0f) return
        hasManualCamera = true
        val zoomDelta = ln(scaleFactor.toDouble()) / ln(2.0)
        val currentZoom = map.cameraPosition.zoom
        val minZoom = resolveMinZoom()
        val nextZoom = (currentZoom + zoomDelta).coerceIn(minZoom, 18.5)
        map.moveCamera(CameraUpdateFactory.zoomTo(nextZoom))
    }

    fun onClick(x: Float, y: Float): Boolean {
        val map = mapLibreMap ?: return false
        return when {
            zoomInRect.contains(x, y) -> {
                hasManualCamera = true
                val nextZoom = (map.cameraPosition.zoom + 1.0).coerceAtMost(18.5)
                map.animateCamera(CameraUpdateFactory.zoomTo(nextZoom), 200)
                true
            }
            zoomOutRect.contains(x, y) -> {
                hasManualCamera = true
                val minZoom = resolveMinZoom()
                val nextZoom = (map.cameraPosition.zoom - 1.0).coerceAtLeast(minZoom)
                map.animateCamera(CameraUpdateFactory.zoomTo(nextZoom), 200)
                true
            }
            else -> false
        }
    }

    private fun resolveStyleUri(): String {
        val prefs = carContext.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
        val provider = MapProviderRules.sanitize(AppConfig.mapProvider.intValue)
        val ignStyle = resolveCarIgnStyle(carContext)
        return if (provider == MapProviderRules.OSM && ignStyle != 2 && AppConfig.mapLibreUseVector.value) {
            MapEngineConfig.resolveVectorStyleUri(prefs, ignStyle)
        } else {
            MapEngineConfig.resolveRasterStyleUri(provider, ignStyle)
        }
    }

    private fun loadCurrentStyle(map: MapLibreMap) {
        val uri = resolveStyleUri()
        loadedStyleUri = uri
        map.setStyle(MapEngineConfig.buildStyleBuilder(uri)) { style ->
            setupLayers(style)
            updateAllSources()
            if (!hasManualCamera) {
                updateCamera(animate = false)
            }
        }
    }

    private fun applyPadding(map: MapLibreMap) {
        val area = stableArea ?: return
        if (area.isEmpty || surfaceWidth <= 0 || surfaceHeight <= 0) return
        val rightPad = (surfaceWidth - area.right).coerceAtLeast(0)
        val bottomPad = (surfaceHeight - area.bottom).coerceAtLeast(0)
        @Suppress("DEPRECATION")
        map.setPadding(area.left.coerceAtLeast(0), area.top.coerceAtLeast(0), rightPad, bottomPad)
    }

    private fun setupLayers(style: Style) {
        style.addSource(GeoJsonSource(SRC_ROUTE))
        style.addSource(GeoJsonSource(SRC_AZIMUTHS))
        style.addSource(GeoJsonSource(SRC_AZIMUTH_TIPS))
        style.addSource(GeoJsonSource(SRC_USER_LINE))
        style.addSource(GeoJsonSource(SRC_SITES))
        style.addSource(GeoJsonSource(SRC_STEPS))
        style.addSource(GeoJsonSource(SRC_USER_DOT))

        style.addLayer(
            LineLayer(LYR_ROUTE_OUTLINE, SRC_ROUTE).withProperties(
                PropertyFactory.lineColor(Color.WHITE),
                PropertyFactory.lineWidth(7f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
        style.addLayer(
            LineLayer(LYR_ROUTE_FILL, SRC_ROUTE).withProperties(
                PropertyFactory.lineColor(Expression.get("color")),
                PropertyFactory.lineWidth(4.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )

        style.addLayer(
            LineLayer(LYR_AZIMUTS_OUTLINE, SRC_AZIMUTHS).withProperties(
                PropertyFactory.lineColor(Color.WHITE),
                PropertyFactory.lineWidth(6.0f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineOpacity(0f)
            )
        )
        style.addLayer(
            LineLayer(LYR_AZIMUTS_FILL, SRC_AZIMUTHS).withProperties(
                PropertyFactory.lineColor(Expression.get("color")),
                PropertyFactory.lineWidth(3.2f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
            )
        )
        style.addLayer(
            CircleLayer(LYR_AZIMUT_TIPS, SRC_AZIMUTH_TIPS).withProperties(
                PropertyFactory.circleRadius(3.8f),
                PropertyFactory.circleColor(Expression.get("color")),
                PropertyFactory.circleStrokeColor(Color.WHITE),
                PropertyFactory.circleStrokeWidth(0f)
            )
        )

        style.addLayer(
            LineLayer(LYR_USER_LINE_OUTLINE, SRC_USER_LINE).withProperties(
                PropertyFactory.lineColor(Color.WHITE),
                PropertyFactory.lineWidth(7f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
            )
        )
        style.addLayer(
            LineLayer(LYR_USER_LINE_FILL, SRC_USER_LINE).withProperties(
                PropertyFactory.lineColor(Expression.get("color")),
                PropertyFactory.lineWidth(4.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND)
            )
        )

        style.addLayer(
            SymbolLayer(LYR_SITES_ICON, SRC_SITES).withProperties(
                PropertyFactory.iconImage(Expression.get("iconId")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconSize(1.85f)
            )
        )

        style.addLayer(
            CircleLayer(LYR_STEPS_CIRCLE, SRC_STEPS).withProperties(
                PropertyFactory.circleRadius(13f),
                PropertyFactory.circleColor(Expression.get("color")),
                PropertyFactory.circleStrokeColor(Color.WHITE),
                PropertyFactory.circleStrokeWidth(2.5f)
            )
        )
        style.addLayer(
            SymbolLayer(LYR_STEPS_LABEL, SRC_STEPS).withProperties(
                PropertyFactory.textField(Expression.get("label")),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textSize(12f),
                PropertyFactory.textAllowOverlap(true),
                PropertyFactory.textIgnorePlacement(true)
            )
        )

        style.addLayer(
            CircleLayer(LYR_USER_HALO, SRC_USER_DOT).withProperties(
                PropertyFactory.circleRadius(18f),
                PropertyFactory.circleColor(Expression.get("color")),
                PropertyFactory.circleOpacity(0.25f)
            )
        )
        style.addLayer(
            CircleLayer(LYR_USER_BORDER, SRC_USER_DOT).withProperties(
                PropertyFactory.circleRadius(10f),
                PropertyFactory.circleColor(Color.WHITE)
            )
        )
        style.addLayer(
            CircleLayer(LYR_USER_DOT, SRC_USER_DOT).withProperties(
                PropertyFactory.circleRadius(7f),
                PropertyFactory.circleColor(Expression.get("color"))
            )
        )
    }

    private fun updateAllSources() {
        val style = mapLibreMap?.style ?: return
        if (!style.isFullyLoaded) return

        val accentHex = String.format("#%06X", 0xFFFFFF and accentColor)

        val routeFeatures = routeSegments.mapNotNull { seg ->
            if (seg.size < 2) null
            else Feature.fromGeometry(
                LineString.fromLngLats(seg.map { Point.fromLngLat(it.second, it.first) })
            ).apply { addStringProperty("color", accentHex) }
        }
        style.getSourceAs<GeoJsonSource>(SRC_ROUTE)?.setGeoJson(FeatureCollection.fromFeatures(routeFeatures))

        val siteFeatures = mutableListOf<Feature>()
        val satelliteContrast = resolveCarIgnStyle(carContext) == 2
        style.getLayerAs<LineLayer>(LYR_AZIMUTS_OUTLINE)?.setProperties(
            PropertyFactory.lineOpacity(if (satelliteContrast) 1f else 0f)
        )
        style.getLayerAs<CircleLayer>(LYR_AZIMUT_TIPS)?.setProperties(
            PropertyFactory.circleStrokeWidth(if (satelliteContrast) 1.5f else 0f)
        )
        if (routeSteps.isEmpty()) {
            sites.forEach { site ->
                val iconId = "car-site-${site.idAnfr}-$satelliteContrast"
                val existingBmp = style.getImage(iconId)
                val markerBmp: Bitmap? = existingBmp ?: MapUtils.createAdaptiveMarker(
                    context = carContext,
                    siteAntennas = site.antennas,
                    showAzimuths = false,
                    defaultOp = AppConfig.defaultOperator.value,
                    satelliteContrast = satelliteContrast
                ).bitmap
                if (existingBmp == null && markerBmp != null) {
                    style.addImage(iconId, markerBmp)
                }
                siteFeatures += Feature.fromGeometry(
                    Point.fromLngLat(site.longitude, site.latitude)
                ).apply {
                    addStringProperty("iconId", iconId)
                }
            }
        }
        style.getSourceAs<GeoJsonSource>(SRC_SITES)?.setGeoJson(FeatureCollection.fromFeatures(siteFeatures))

        val stepFeatures = routeSteps.map { step ->
            val stepColor = when {
                step.isNext -> accentHex
                step.visited -> "#2E7D32"
                else -> "#607D8B"
            }
            Feature.fromGeometry(Point.fromLngLat(step.longitude, step.latitude)).apply {
                addStringProperty("color", stepColor)
                addStringProperty("label", step.number.toString())
            }
        }
        style.getSourceAs<GeoJsonSource>(SRC_STEPS)?.setGeoJson(FeatureCollection.fromFeatures(stepFeatures))

        updateAzimuthSourcesOnly()
        updateUserSourcesOnly()
    }

    private fun updateAzimuthSourcesOnly() {
        val map = mapLibreMap ?: return
        val style = map.style ?: return
        if (!style.isFullyLoaded) return
        val azimutFeatures = mutableListOf<Feature>()
        val azimutTipFeatures = mutableListOf<Feature>()
        if (routeSteps.isEmpty() && AppConfig.showAzimuths.value) {
            val showTechnoFh = AppConfig.showTechnoFH.value
            val currentZoom = map.cameraPosition.zoom
            val targetDp = 44.0
            sites.forEach { site ->
                // MapLibre utilise des tuiles de 512 px : la résolution est moitié moindre que la formule 256 px.
                val metersPerDp = 78271.51696 * cos(Math.toRadians(site.latitude)) / Math.pow(2.0, currentZoom)
                val beamMeters = (targetDp * metersPerDp).coerceIn(15.0, 2000.0)
                site.antennas.forEach { antenna ->
                    val antColor = OperatorColors.colorInt(antenna.operateur)
                    val antHex = String.format("#%06X", 0xFFFFFF and antColor)
                    val angles = parseAngles(antenna.azimuts) +
                        if (showTechnoFh) parseAngles(antenna.azimutsFh) else emptyList()
                    angles.distinct().forEach { deg ->
                        val end = destinationLatLng(site.latitude, site.longitude, deg, beamMeters)
                        azimutFeatures += Feature.fromGeometry(
                            LineString.fromLngLats(
                                listOf(
                                    Point.fromLngLat(site.longitude, site.latitude),
                                    Point.fromLngLat(end.second, end.first)
                                )
                            )
                        ).apply { addStringProperty("color", antHex) }
                        azimutTipFeatures += Feature.fromGeometry(
                            Point.fromLngLat(end.second, end.first)
                        ).apply { addStringProperty("color", antHex) }
                    }
                }
            }
        }
        style.getSourceAs<GeoJsonSource>(SRC_AZIMUTHS)?.setGeoJson(FeatureCollection.fromFeatures(azimutFeatures))
        style.getSourceAs<GeoJsonSource>(SRC_AZIMUTH_TIPS)?.setGeoJson(FeatureCollection.fromFeatures(azimutTipFeatures))
    }

    private fun updateUserSourcesOnly() {
        val style = mapLibreMap?.style ?: return
        if (!style.isFullyLoaded) return
        val uLat = userLat ?: focusedSite?.userLatitude ?: sites.firstOrNull()?.userLatitude ?: return
        val uLon = userLon ?: focusedSite?.userLongitude ?: sites.firstOrNull()?.userLongitude ?: return
        val accentHex = String.format("#%06X", 0xFFFFFF and accentColor)

        val dotFeature = Feature.fromGeometry(Point.fromLngLat(uLon, uLat)).apply {
            addStringProperty("color", accentHex)
        }
        style.getSourceAs<GeoJsonSource>(SRC_USER_DOT)?.setGeoJson(dotFeature)

        val target = focusedSite
        val lineFeatures = if (routeSteps.isEmpty() && viewMode == MiniMapViewMode.UserToAntenna && target != null) {
            listOf(
                Feature.fromGeometry(
                    LineString.fromLngLats(
                        listOf(
                            Point.fromLngLat(uLon, uLat),
                            Point.fromLngLat(target.longitude, target.latitude)
                        )
                    )
                ).apply { addStringProperty("color", accentHex) }
            )
        } else {
            emptyList()
        }
        style.getSourceAs<GeoJsonSource>(SRC_USER_LINE)?.setGeoJson(FeatureCollection.fromFeatures(lineFeatures))
    }

    private fun stablePaddingArray(): DoubleArray {
        if (surfaceWidth <= 0 || surfaceHeight <= 0) return doubleArrayOf(0.0, 0.0, 0.0, 0.0)
        val scale = maxOf(surfaceDpi / 160f, surfaceHeight / 480f).coerceIn(1.5f, 3.0f)
        val controlsReserve = (76f * scale).toDouble()
        val area = stableArea?.takeUnless { it.isEmpty }
        val left = area?.left?.coerceAtLeast(0)?.toDouble() ?: 0.0
        val top = area?.top?.coerceAtLeast(0)?.toDouble() ?: 0.0
        val areaRightPad = area?.let { (surfaceWidth - it.right).coerceAtLeast(0).toDouble() } ?: 0.0
        val maxRightPad = (surfaceWidth - left - 80.0).coerceAtLeast(0.0)
        val right = maxOf(areaRightPad, controlsReserve).coerceAtMost(maxRightPad)
        val bottom = area?.let { (surfaceHeight - it.bottom).coerceAtLeast(0).toDouble() } ?: 0.0
        return doubleArrayOf(left, top, right, bottom)
    }

    private fun updateCamera(animate: Boolean) {
        val map = mapLibreMap ?: return
        val target = focusedSite ?: sites.firstOrNull()
        val uLat = userLat ?: target?.userLatitude
        val uLon = userLon ?: target?.userLongitude
        val camPad = stablePaddingArray()

        val update = when {
            target == null && uLat != null && uLon != null -> {
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(LatLng(uLat, uLon))
                        .zoom(14.5)
                        .padding(camPad)
                        .build()
                )
            }
            target != null && viewMode == MiniMapViewMode.AntennaCentered -> {
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(LatLng(target.latitude, target.longitude))
                        .zoom(16.0)
                        .padding(camPad)
                        .build()
                )
            }
            target != null && uLat != null && uLon != null -> {
                val builder = LatLngBounds.Builder()
                    .include(LatLng(uLat, uLon))
                    .include(LatLng(target.latitude, target.longitude))
                if (uLat == target.latitude && uLon == target.longitude) {
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder()
                            .target(LatLng(target.latitude, target.longitude))
                            .zoom(16.0)
                            .padding(camPad)
                            .build()
                    )
                } else {
                    val pad = (40 * (surfaceDpi / 160f)).roundToInt()
                    val maxHPad = (surfaceWidth - 40).coerceAtLeast(0)
                    val maxVPad = (surfaceHeight - 40).coerceAtLeast(0)
                    val rawLeft = camPad[0].roundToInt() + pad
                    val rawRight = camPad[2].roundToInt() + pad
                    val rawTop = camPad[1].roundToInt() + pad
                    val rawBottom = camPad[3].roundToInt() + pad
                    val boundsPad = intArrayOf(
                        rawLeft.coerceAtMost(maxHPad),
                        rawTop.coerceAtMost(maxVPad),
                        rawRight.coerceAtMost((maxHPad - rawLeft).coerceAtLeast(0)),
                        rawBottom.coerceAtMost((maxVPad - rawTop).coerceAtLeast(0))
                    )
                    val boundsCam = map.getCameraForLatLngBounds(builder.build(), boundsPad)
                    if (boundsCam != null) {
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder(boundsCam)
                                .zoom(boundsCam.zoom.coerceAtMost(16.0))
                                .padding(camPad)
                                .build()
                        )
                    } else {
                        CameraUpdateFactory.newLatLngBounds(
                            builder.build(),
                            boundsPad[0],
                            boundsPad[1],
                            boundsPad[2],
                            boundsPad[3]
                        )
                    }
                }
            }
            else -> return
        }

        if (animate) {
            map.animateCamera(update, 350)
        } else {
            map.moveCamera(update)
        }
    }

    private fun resolveMinZoom(): Double {
        if (sites.isEmpty()) return 3.0
        val uLat = userLat ?: sites.first().userLatitude
        val uLon = userLon ?: sites.first().userLongitude
        val allLats = sites.map { it.latitude } + uLat
        val allLons = sites.map { it.longitude } + uLon
        val spanLat = (allLats.max() - allLats.min()).coerceAtLeast(0.002)
        val spanLon = (allLons.max() - allLons.min()).coerceAtLeast(0.002)
        val maxSpan = maxOf(spanLat, spanLon)
        return (ln(180.0 / maxSpan) / ln(2.0)).coerceIn(3.0, 15.0)
    }

    private fun resolveSiteColor(site: CarSiteListItem): Int {
        val rawOp = site.antennas.firstOrNull()?.operateur ?: site.operators
        return OperatorColors.colorInt(rawOp)
    }

    private fun parseAngles(raw: String?): List<Double> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(Regex("[,;/\\s]+"))
            .mapNotNull { it.trim().removeSuffix("°").toDoubleOrNull() }
    }

    private fun destinationLatLng(lat: Double, lon: Double, bearingDeg: Double, distanceMeters: Double): Pair<Double, Double> {
        val r = 6_371_000.0
        val angDist = distanceMeters / r
        val brng = Math.toRadians(bearingDeg)
        val lat1 = Math.toRadians(lat)
        val lon1 = Math.toRadians(lon)
        val lat2 = kotlin.math.asin(sin(lat1) * cos(angDist) + cos(lat1) * sin(angDist) * cos(brng))
        val lon2 = lon1 + kotlin.math.atan2(
            sin(brng) * sin(angDist) * cos(lat1),
            cos(angDist) - sin(lat1) * sin(lat2)
        )
        return Math.toDegrees(lat2) to Math.toDegrees(lon2)
    }

    private inner class CarControlsOverlayView(context: Context) : View(context) {
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (width <= 0 || height <= 0) return
            val scale = maxOf(surfaceDpi / 160f, height / 480f).coerceIn(1.5f, 3.0f)
            val bottomBound = stableArea?.takeUnless { it.isEmpty }?.bottom ?: height
            val radius = 24f * scale
            val marginRight = 14f * scale
            val marginBottom = 12f * scale
            val gap = 10f * scale
            val cx = (width - marginRight - radius).coerceAtLeast(radius + 8f * scale)
            val showSpeed = AppConfig.showSpeedometer.value && currentSpeedKmH != null

            val isDark = carContext.isDarkMode
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) Color.argb(230, 32, 33, 36) else Color.argb(242, 255, 255, 255)
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.4f * scale
                color = if (isDark) Color.argb(90, 255, 255, 255) else Color.argb(55, 0, 0, 0)
            }
            val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.2f * scale
                strokeCap = Paint.Cap.ROUND
                color = if (isDark) Color.WHITE else Color.BLACK
            }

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
                    color = if (isDark) Color.WHITE else Color.BLACK
                }
                val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 8.5f * scale
                    textAlign = Paint.Align.CENTER
                    color = if (isDark) Color.argb(190, 255, 255, 255) else Color.argb(180, 0, 0, 0)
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
            zoomOutRect.set(cx - radius, minusCy - radius, cx + radius, minusCy + radius)

            val plusCy = (minusCy - radius - gap - radius).coerceAtLeast(radius + 8f * scale)
            canvas.drawCircle(cx, plusCy, radius, bgPaint)
            canvas.drawCircle(cx, plusCy, radius, borderPaint)
            canvas.drawLine(cx - arm, plusCy, cx + arm, plusCy, iconPaint)
            canvas.drawLine(cx, plusCy - arm, cx, plusCy + arm, iconPaint)
            zoomInRect.set(cx - radius, plusCy - radius, cx + radius, plusCy + radius)
        }
    }
}
