package fr.geotower.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Point
import android.location.Location
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.ColorUtils
import fr.geotower.R
import fr.geotower.data.models.LocalisationEntity
import fr.geotower.data.models.RadioMapMarker
import fr.geotower.data.models.SiteHsEntity
import fr.geotower.data.trip.mapSwoopZoom
import fr.geotower.ui.screens.map.MAP_SWOOP_DURATION_MS
import fr.geotower.ui.screens.map.MAP_SWOOP_OUT_FRACTION
import fr.geotower.ui.screens.map.mapSwoopEase
import fr.geotower.utils.AppConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import fr.geotower.utils.MapUtils
import fr.geotower.utils.OperatorColors
import fr.geotower.utils.isNetworkAvailable
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.Projection
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.mapsforge.MapsForgeTileProvider
import org.osmdroid.mapsforge.MapsForgeTileSource
import org.mapsforge.map.rendertheme.InternalRenderTheme
import org.osmdroid.tileprovider.MapTileProviderBasic
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sqrt

private const val MINI_MAP_HS_OPERATOR_WILDCARD = "*"
private const val MINI_MAP_DEFAULT_MIN_ZOOM = 14.0
private const val MINI_MAP_AZIMUTH_COMPACT_ZOOM = 14.0
private const val MINI_MAP_AZIMUTH_FULL_ZOOM = 17.0
private const val MINI_MAP_AZIMUTH_COMPACT_BEAM_DP = 18f
private const val MINI_MAP_AZIMUTH_FULL_BEAM_DP = 50f
private const val MINI_MAP_AZIMUTH_LINE_DP = 3.5f
private const val MINI_MAP_AZIMUTH_POINT_RADIUS_DP = 3.5f
private const val MINI_MAP_AZIMUTH_CONE_EDGE_DP = 2.2f
private const val MINI_MAP_AZIMUTH_COMPACT_THICKNESS_SCALE = 0.7f
private const val MINI_MAP_AZIMUTH_FULL_THICKNESS_SCALE = 1f
private const val MINI_MAP_TILE_SIZE = 256.0
private const val MINI_MAP_EARTH_RADIUS_METERS = 6_378_137.0
private val MINI_MAP_EARTH_CIRCUMFERENCE_METERS = 2.0 * Math.PI * MINI_MAP_EARTH_RADIUS_METERS

enum class MiniMapViewMode(val storageKey: String) {
    AntennaCentered("antenna_centered"),
    UserToAntenna("user_to_antenna");

    companion object {
        fun fromStorageKey(storageKey: String?): MiniMapViewMode {
            return values().firstOrNull { it.storageKey == storageKey } ?: AntennaCentered
        }
    }
}

@Composable
fun SharedMiniMapCard(
    modifier: Modifier = Modifier,
    centerLat: Double,
    centerLon: Double,
    mappedAntennas: List<LocalisationEntity>,
    radioMarkers: List<RadioMapMarker> = emptyList(),
    sitesHs: List<SiteHsEntity> = emptyList(),
    blockShape: Shape,
    cardBorder: BorderStroke?,
    onMapReady: (MapView) -> Unit,
    onMapLibreReady: ((org.maplibre.android.maps.MapLibreMap) -> Unit)? = null,
    focusOperator: String? = null,
    focusRadioStationId: String? = null,
    userLocation: Location? = null,
    defaultViewMode: MiniMapViewMode = MiniMapViewMode.AntennaCentered,
    showViewModeToggle: Boolean = false,
    coneOverlay: MiniMapConeOverlayData? = null,
    initialZoom: Double = 17.5,
    onMapTap: ((Double, Double) -> Unit)? = null,
    allowGestures: Boolean = false,
    fitSelectedPointRequest: Int = 0,
    activeOperatorKeys: Set<String>? = null,
    showAzimuths: Boolean? = null,
    showAzimuthCones: Boolean? = null,
    showZoomControls: Boolean = true,
    forceOsmDroid: Boolean = false
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val currentOnMapTap by rememberUpdatedState(onMapTap)
    val currentAllowGestures by rememberUpdatedState(allowGestures)
    var mapRef by remember { mutableStateOf<MapView?>(null) }
    val mapProvider by AppConfig.mapProvider

    // ✅ NOUVEAU : État calculé une seule fois
    var effectiveProvider by remember { mutableIntStateOf(fr.geotower.utils.MapProviderRules.sanitize(AppConfig.mapProvider.intValue)) }
    var mapFiles by remember { mutableStateOf(emptyArray<java.io.File>()) }

    LaunchedEffect(AppConfig.mapProvider.intValue) {
        effectiveProvider = fr.geotower.utils.MapProviderRules.sanitize(AppConfig.mapProvider.intValue)
    }

    LaunchedEffect(Unit) {
        val offlineDir = java.io.File(context.getExternalFilesDir(null), "maps")
        val files = offlineDir.listFiles { file -> file.extension == "map" && file.length() > 0L } ?: emptyArray()
        mapFiles = files

        // Si hors-ligne ET présence de fichiers : on bascule.
        if (!isNetworkAvailable(context) && files.isNotEmpty()) {
            effectiveProvider = 4
        }
    }

    val ignStyle by AppConfig.ignStyle
    val configuredShowAzimuthLines by AppConfig.showAzimuths
    val configuredShowAzimuthCones by AppConfig.showAzimuthsCone
    val effectiveShowAzimuthLines = showAzimuths ?: configuredShowAzimuthLines
    val effectiveShowAzimuthCones = showAzimuthCones ?: configuredShowAzimuthCones
    val shouldInvertColors = (mapProvider == 0 && ignStyle == 1)
    // Sur orthophoto seulement, le marqueur est cerné d'un liseré de contraste (cf. MapUtils).
    val satelliteMarkerContrast = MapUtils.isSatelliteBasemap(effectiveProvider, ignStyle)
    var currentZoom by remember(initialZoom) { mutableDoubleStateOf(initialZoom) }
    var lastFitSelectedPointRequest by remember { mutableIntStateOf(fitSelectedPointRequest) }
    var viewMode by remember(defaultViewMode, centerLat, centerLon) { mutableStateOf(defaultViewMode) }
    var lastAppliedViewportKey by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val miniMapAnimToken = remember { mutableIntStateOf(0) }

    // ✅ NOUVEAU : Récupération de la couleur du thème pour le marqueur par défaut
    val rawPrimaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val isColorTooLight = ColorUtils.calculateLuminance(rawPrimaryColor) > 0.85
    val safePrimaryColor = remember(rawPrimaryColor, isColorTooLight) {
        if (isColorTooLight) android.graphics.Color.parseColor("#2196F3") else rawPrimaryColor
    }
    val effectiveViewMode = if (userLocation != null) viewMode else MiniMapViewMode.AntennaCentered
    val canUseUserView = userLocation != null
    val inactiveOperatorKeys = remember(mappedAntennas, activeOperatorKeys) {
        activeOperatorKeys?.let { activeKeys ->
            mappedAntennas
                .flatMap { OperatorColors.keysFor(it.operateur) }
                .toSet() - activeKeys
        }.orEmpty()
    }
    val toggleContentDescription = if (effectiveViewMode == MiniMapViewMode.UserToAntenna) {
        stringResource(R.string.appstrings_mini_map_switch_to_antenna)
    } else {
        stringResource(R.string.appstrings_mini_map_switch_to_user)
    }

    var miniMapZoom by remember(centerLat, centerLon, initialZoom) { mutableDoubleStateOf(initialZoom) }
    var miniMapRecenterTrigger by remember { mutableLongStateOf(0L) }
    val useMapLibre2D by AppConfig.useMapLibre2D
    val mapLibreUseVector by AppConfig.mapLibreUseVector
    val prefs = remember(context) { context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE) }
    val useMapLibreMiniMap = !forceOsmDroid &&
        useMapLibre2D &&
        fr.geotower.utils.MapEngineConfig.isMapLibre2DActive(effectiveProvider) &&
        coneOverlay == null
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val density = context.resources.displayMetrics.density
    val userPathViewport = if (useMapLibreMiniMap && effectiveViewMode == MiniMapViewMode.UserToAntenna && userLocation != null) {
        val vpWidth = if (containerSize.width > 0) containerSize.width else (360f * density).toInt()
        val vpHeight = if (containerSize.height > 0) containerSize.height else (200f * density).toInt()
        miniMapViewportForUserPath(
            antennaLat = centerLat,
            antennaLon = centerLon,
            userLat = userLocation.latitude,
            userLon = userLocation.longitude,
            fallbackZoom = initialZoom,
            viewportWidthPx = vpWidth,
            viewportHeightPx = vpHeight,
            density = density
        )
    } else {
        null
    }
    val minAllowedOsmZoom = if (effectiveViewMode == MiniMapViewMode.UserToAntenna && userPathViewport != null) {
        userPathViewport.zoom
    } else {
        MINI_MAP_DEFAULT_MIN_ZOOM
    }

    fun zoomMiniMapAroundAntenna(zoomDirection: Double) {
        if (useMapLibreMiniMap) {
            miniMapZoom = (miniMapZoom + zoomDirection).coerceIn(minAllowedOsmZoom, 20.0)
            miniMapRecenterTrigger++
            return
        }
        val map = mapRef ?: return
        val antennaPoint = GeoPoint(centerLat, centerLon)
        map.post {
            // Les boutons doivent zoomer autour de l'antenne, même si une interaction précédente
            // a laissé la caméra légèrement décalée ou si une animation est encore active.
            map.controller.stopAnimation(false)
            map.controller.setCenter(antennaPoint)
            if (zoomDirection > 0.0) {
                map.controller.zoomIn()
            } else {
                map.controller.zoomOut()
            }
        }
    }

    Box(
        modifier = modifier
            .height(sizing.component(200.dp))
            .onSizeChanged { containerSize = it }
            .clip(blockShape)
            .border(cardBorder ?: BorderStroke(0.dp, Color.Transparent), blockShape)
    ) {
        if (useMapLibreMiniMap) {
            val miniStyleUri = remember(effectiveProvider, ignStyle, mapLibreUseVector) {
                fr.geotower.utils.MapEngineConfig.resolveMapLibreStyleUri(
                    prefs = prefs,
                    effectiveProvider = effectiveProvider,
                    ignStyle = ignStyle
                )
            }
            val userLatKey = if (effectiveViewMode == MiniMapViewMode.UserToAntenna) userLocation?.latitude?.roundForViewportKey() else null
            val userLonKey = if (effectiveViewMode == MiniMapViewMode.UserToAntenna) userLocation?.longitude?.roundForViewportKey() else null
            LaunchedEffect(effectiveViewMode, centerLat, centerLon, userLatKey, userLonKey, containerSize) {
                if (effectiveViewMode == MiniMapViewMode.UserToAntenna && userPathViewport != null) {
                    miniMapZoom = userPathViewport.zoom
                    miniMapRecenterTrigger++
                } else if (effectiveViewMode == MiniMapViewMode.AntennaCentered) {
                    miniMapZoom = initialZoom
                    miniMapRecenterTrigger++
                }
            }
            val targetLat = userPathViewport?.centerLat ?: centerLat
            val targetLon = userPathViewport?.centerLon ?: centerLon
            val showUserToAntenna = effectiveViewMode == MiniMapViewMode.UserToAntenna && userLocation != null
            val hasOperatorMarkerColors = remember(mappedAntennas) {
                mappedAntennas.any { OperatorColors.keysFor(it.operateur).isNotEmpty() }
            }
            val focusOperatorKey = remember(focusOperator) { OperatorColors.keyFor(focusOperator) }
            val allMobileKeysOnSite = remember(mappedAntennas) {
                mappedAntennas.flatMap { OperatorColors.keysFor(it.operateur) }.toSet()
            }
            val mapLibreInactiveOperatorKeys = remember(allMobileKeysOnSite, inactiveOperatorKeys, focusOperatorKey, focusRadioStationId) {
                when {
                    focusRadioStationId != null -> inactiveOperatorKeys + allMobileKeysOnSite
                    focusOperatorKey != null -> inactiveOperatorKeys + (allMobileKeysOnSite - focusOperatorKey)
                    else -> inactiveOperatorKeys
                }
            }
            fr.geotower.ui.screens.map.MapLibreMapView(
                centerLat = targetLat,
                centerLon = targetLon,
                zoom = fr.geotower.utils.MapEngineConfig.osmZoomToMapLibre(miniMapZoom, context),
                bearing = 0f,
                userLatitude = if (showUserToAntenna) userLocation?.latitude else null,
                userLongitude = if (showUserToAntenna) userLocation?.longitude else null,
                userHeading = { 0f },
                primaryColorInt = MaterialTheme.colorScheme.primary.toArgb(),
                antennas = mappedAntennas,
                sitesHs = sitesHs,
                clusterStrength = AppConfig.mapClusterStrength.intValue,
                satelliteMarkerContrast = MapUtils.isSatelliteBasemap(effectiveProvider, ignStyle) || miniStyleUri.contains("dark"),
                radioMarkers = radioMarkers,
                recenterTrigger = miniMapRecenterTrigger,
                styleUri = miniStyleUri,
                gesturesEnabled = allowGestures,
                rotationEnabled = false,
                isFlat2D = true,
                miniMapZoomScaling = true,
                minMapZoom = fr.geotower.utils.MapEngineConfig.osmZoomToMapLibre(minAllowedOsmZoom, context),
                inactiveOperatorKeys = mapLibreInactiveOperatorKeys,
                focusOperatorKey = focusOperatorKey,
                focusRadioStationId = focusRadioStationId,
                userToAntennaTarget = if (showUserToAntenna) centerLat to centerLon else null,
                onMapClick = { lat, lon -> currentOnMapTap?.invoke(lat, lon) },
                onCameraChange = { _, _, _, _ -> },
                onViewportChanged = { _, _, _, _, _ -> },
                onSiteClick = { site -> currentOnMapTap?.invoke(site.latitude, site.longitude) },
                onMapLibreReady = onMapLibreReady,
                useTextureMode = true,
                modifier = Modifier.fillMaxSize()
            )
        } else {
        val lastAppliedColorFilter = remember { arrayOfNulls<Boolean>(1) }
        val lastMarkerIconKey = remember { arrayOfNulls<String>(1) }
        DisposableEffect(Unit) {
            onDispose {
                mapRef?.onPause()
                mapRef?.onDetach()
                mapRef = null
            }
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                    setMultiTouchControls(allowGestures)
                    setOnTouchListener { view, event ->
                        if (!currentAllowGestures) return@setOnTouchListener true
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN,
                            MotionEvent.ACTION_POINTER_DOWN,
                            MotionEvent.ACTION_MOVE -> view.requestAncestorTouchInterception(false)
                            MotionEvent.ACTION_UP,
                            MotionEvent.ACTION_CANCEL -> view.requestAncestorTouchInterception(true)
                        }
                        false
                    }
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    controller.setZoom(initialZoom)
                    controller.setCenter(GeoPoint(centerLat, centerLon))
                    setMinZoomLevel(MINI_MAP_DEFAULT_MIN_ZOOM)

                    addMapListener(object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean = false
                        override fun onZoom(event: ZoomEvent?): Boolean {
                            currentZoom = zoomLevelDouble
                            return true
                        }
                    })

                    updateMiniMapConeOverlay(coneOverlay, safePrimaryColor)
                    overlays.add(MiniMapTapOverlay { currentOnMapTap })

                    // ✅ MODIFICATION : On utilise le nouveau marqueur personnalisé avec les azimuts
                    val marker = MiniMapAntennaMarker(this, mappedAntennas, safePrimaryColor, focusOperator, inactiveOperatorKeys).apply { // 👈 AJOUTEZ focusOperator
                        this.showAzimuthLines = effectiveShowAzimuthLines
                        this.showAzimuthCones = effectiveShowAzimuthCones
                        position = GeoPoint(centerLat, centerLon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        infoWindow = null
                        setOnMarkerClickListener { _, _ -> true }
                    }
                    overlays.add(marker)
                    mapRef = this
                    onMapReady(this)
                }
            },
            update = { map ->
                map.setMultiTouchControls(allowGestures)
                val selectedPoint = coneOverlay?.selectedPoint
                if (fitSelectedPointRequest != lastFitSelectedPointRequest && selectedPoint != null) {
                    val viewport = miniMapViewportForSelection(
                        centerLat = centerLat,
                        centerLon = centerLon,
                        selectedLat = selectedPoint.latitude,
                        selectedLon = selectedPoint.longitude,
                        coneRadiusMeters = coneOverlay.radiusMeters,
                        fallbackZoom = initialZoom
                    )
                    animateMiniMapTo(
                        map = map,
                        coroutineScope = coroutineScope,
                        animTokenRef = miniMapAnimToken,
                        targetLat = viewport.centerLat,
                        targetLon = viewport.centerLon,
                        targetZoom = viewport.zoom,
                        finalMinZoom = map.minZoomLevel,
                        density = context.resources.displayMetrics.density,
                        onZoomUpdated = { currentZoom = it }
                    )
                    lastFitSelectedPointRequest = fitSelectedPointRequest
                } else if (!allowGestures) {
                    val viewportKey = if (effectiveViewMode == MiniMapViewMode.UserToAntenna && userLocation != null) {
                        "gps:${centerLat.roundForViewportKey()},${centerLon.roundForViewportKey()}:" +
                            "${userLocation.latitude.roundForViewportKey()},${userLocation.longitude.roundForViewportKey()}:" +
                            "${map.width}x${map.height}"
                    } else {
                        "antenna:${centerLat.roundForViewportKey()},${centerLon.roundForViewportKey()}:${map.width}x${map.height}"
                    }

                    if (viewportKey != lastAppliedViewportKey) {
                        val shouldAnimate = lastAppliedViewportKey.isNotEmpty() && !lastAppliedViewportKey.endsWith(":0x0")
                        val targetLat: Double
                        val targetLon: Double
                        val targetZoom: Double
                        val finalMinZoom: Double
                        if (effectiveViewMode == MiniMapViewMode.UserToAntenna && userLocation != null) {
                            val viewport = miniMapViewportForUserPath(
                                antennaLat = centerLat,
                                antennaLon = centerLon,
                                userLat = userLocation.latitude,
                                userLon = userLocation.longitude,
                                fallbackZoom = initialZoom,
                                viewportWidthPx = map.width,
                                viewportHeightPx = map.height,
                                density = context.resources.displayMetrics.density
                            )
                            targetLat = viewport.centerLat
                            targetLon = viewport.centerLon
                            targetZoom = viewport.zoom
                            finalMinZoom = viewport.zoom
                        } else {
                            targetLat = centerLat
                            targetLon = centerLon
                            targetZoom = initialZoom
                            finalMinZoom = MINI_MAP_DEFAULT_MIN_ZOOM
                        }

                        if (shouldAnimate) {
                            animateMiniMapTo(
                                map = map,
                                coroutineScope = coroutineScope,
                                animTokenRef = miniMapAnimToken,
                                targetLat = targetLat,
                                targetLon = targetLon,
                                targetZoom = targetZoom,
                                finalMinZoom = finalMinZoom,
                                density = context.resources.displayMetrics.density,
                                onZoomUpdated = { currentZoom = it }
                            )
                        } else {
                            miniMapAnimToken.intValue++
                            map.controller.stopAnimation(false)
                            map.setMinZoomLevel(finalMinZoom)
                            map.controller.setZoom(targetZoom)
                            map.controller.setCenter(GeoPoint(targetLat, targetLon))
                            currentZoom = targetZoom
                        }
                        lastAppliedViewportKey = viewportKey
                    }
                }

                // 🗺️ LOGIQUE HORS-LIGNE
                if (effectiveProvider == 4) {
                    if (mapFiles.isNotEmpty()) {
                        if (map.tileProvider !is MapsForgeTileProvider) {
                            runCatching {
                                val forgeSource = MapsForgeTileSource.createFromFiles(
                                    mapFiles,
                                    InternalRenderTheme.OSMARENDER,
                                    "osmarender"
                                )
                                val forgeProvider = MapsForgeTileProvider(
                                    org.osmdroid.tileprovider.util.SimpleRegisterReceiver(context),
                                    forgeSource,
                                    null
                                )
                                map.tileProvider = forgeProvider
                            }.onFailure {
                                mapFiles = emptyArray()
                                effectiveProvider = 1
                                AppConfig.mapProvider.value = 1
                                if (map.tileProvider is MapsForgeTileProvider) {
                                    map.tileProvider = MapTileProviderBasic(context)
                                }
                                runCatching { map.setTileSource(MapUtils.OSM_Source) }
                            }
                        }
                    } else {
                        AppConfig.mapProvider.value = 1
                    }
                } else {
                    // 🌐 LOGIQUE EN LIGNE
                    if (map.tileProvider is MapsForgeTileProvider) {
                        map.tileProvider = MapTileProviderBasic(context)
                    }

                    val useCanadaOsmFallback = effectiveProvider == 0 && (
                        centerLon < -40.0 ||
                            fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value == fr.geotower.data.db.DatabaseCountry.CA
                        )
                    val newSource = when {
                        useCanadaOsmFallback -> if (ignStyle == 2) MapUtils.EsriSource.SATELLITE else MapUtils.OSM_Source
                        effectiveProvider == 1 -> if (ignStyle == 2) MapUtils.EsriSource.SATELLITE else MapUtils.OSM_Source
                        effectiveProvider == 3 -> org.osmdroid.tileprovider.tilesource.TileSourceFactory.OpenTopo
                        else -> if (ignStyle == 2) MapUtils.IgnSource.SATELLITE else MapUtils.IgnSource.PLAN_IGN
                    }
                    if (map.tileProvider.tileSource.name() != newSource.name()) {
                        map.setTileSource(newSource)
                    }
                }

                var needsInvalidate = false
                if (lastAppliedColorFilter[0] != shouldInvertColors) {
                    map.overlayManager.tilesOverlay.setColorFilter(if (shouldInvertColors) MapUtils.getInvertFilter() else null)
                    lastAppliedColorFilter[0] = shouldInvertColors
                    needsInvalidate = true
                }
                map.updateMiniMapConeOverlay(coneOverlay, safePrimaryColor)

                // ✅ CORRECTION ICI : On cherche notre marqueur spécifique (MiniMapAntennaMarker)
                map.updateMiniMapUserPathOverlay(
                    data = if (effectiveViewMode == MiniMapViewMode.UserToAntenna && userLocation != null) {
                        MiniMapUserPathOverlayData(
                            antennaLat = centerLat,
                            antennaLon = centerLon,
                            userLat = userLocation.latitude,
                            userLon = userLocation.longitude
                        )
                    } else {
                        null
                    },
                    primaryColor = safePrimaryColor
                )

                val marker = map.overlays.filterIsInstance<MiniMapAntennaMarker>().firstOrNull()

                if (marker != null) {
                    val scale = ((currentZoom - 11.0) / 6.5).coerceIn(0.5, 1.0).toFloat()
                    val quantizedScale = (scale * 20f).toInt()
                    val effectiveInactiveKeys = if (focusRadioStationId != null) {
                        inactiveOperatorKeys + mappedAntennas.flatMap { OperatorColors.keysFor(it.operateur) }.toSet()
                    } else {
                        inactiveOperatorKeys
                    }
                    val markerIconSignature = buildString {
                        append(mappedAntennas.size).append('|')
                        append(mappedAntennas.hashCode()).append('|')
                        append(focusOperator).append('|')
                        append(focusRadioStationId).append('|')
                        append(effectiveInactiveKeys.hashCode()).append('|')
                        append(radioMarkers.size).append('|')
                        append(radioMarkers.hashCode()).append('|')
                        append(satelliteMarkerContrast).append('|')
                        append(sitesHs.size).append('|')
                        append(sitesHs.hashCode()).append('|')
                        append(AppConfig.defaultOperator.value).append('|')
                        append(quantizedScale)
                    }

                    marker.siteAntennas = mappedAntennas
                    marker.focusOperator = focusOperator
                    marker.inactiveOperatorKeys = effectiveInactiveKeys
                    marker.radioMarkers = radioMarkers
                    marker.showAzimuthLines = effectiveShowAzimuthLines
                    marker.showAzimuthCones = effectiveShowAzimuthCones
                    marker.satelliteContrast = satelliteMarkerContrast

                    if (lastMarkerIconKey[0] != markerIconSignature) {
                        lastMarkerIconKey[0] = markerIconSignature
                        needsInvalidate = true

                        val markerAntennas = if (!focusOperator.isNullOrBlank()) {
                            val focusKey = OperatorColors.keyFor(focusOperator)
                            val matching = mappedAntennas.filter { OperatorColors.keyFor(it.operateur) == focusKey }
                            if (matching.isNotEmpty()) {
                                matching
                            } else if (focusKey != null) {
                                listOf(
                                    LocalisationEntity(
                                        idAnfr = "",
                                        operateur = focusOperator,
                                        latitude = centerLat,
                                        longitude = centerLon,
                                        azimuts = null,
                                        codeInsee = null,
                                        azimutsFh = null
                                    )
                                )
                            } else {
                                mappedAntennas
                            }
                        } else {
                            mappedAntennas
                        }

                        val hasOperatorMarkerColors = markerAntennas.any { antenna ->
                            OperatorColors.keysFor(antenna.operateur).isNotEmpty()
                        }
                        val radioServiceMask = radioMarkers.fold(0) { acc, radioMarker -> acc or radioMarker.serviceMask }
                        val radioSystemMask = radioMarkers.fold(0) { acc, radioMarker -> acc or radioMarker.systemMask }

                        // 1. On génère l'icône de base
                        val baseIcon = if (!hasOperatorMarkerColors && radioMarkers.isNotEmpty()) {
                            MapUtils.createRadioMarkerIcon(
                                context = context,
                                serviceMask = radioServiceMask,
                                systemMask = radioSystemMask,
                                count = 1,
                                actorLabel = radioMarkers.firstOrNull { !it.isCluster }?.actorLabel
                            )
                        } else {
                            // Sur une mini-carte dédiée à un site/support, on affiche toujours les usages réellement présents
                            // (et si une station non mobile est focusée, on ne garde que ses couleurs à elle).
                            val focusedRadio = focusRadioStationId?.let { id ->
                                radioMarkers.filter { !it.isCluster && it.stationId.equals(id, ignoreCase = true) }
                            }?.takeIf { it.isNotEmpty() } ?: radioMarkers
                            val miniRadioColors = focusedRadio
                                .asSequence()
                                .filterNot { it.isCluster }
                                .flatMap {
                                    MapUtils.radioMarkerColors(
                                        it.serviceMask,
                                        it.systemMask,
                                        fr.geotower.data.models.RadioMapCategoryMasks.ALL,
                                        actorLabel = it.actorLabel
                                    ).asSequence()
                                }
                                .distinct()
                                .toList()
                            MapUtils.createAdaptiveMarker(
                                context,
                                markerAntennas,
                                false,
                                focusOperator ?: AppConfig.defaultOperator.value,
                                effectiveInactiveKeys,
                                satelliteMarkerContrast,
                                radioRingColors = miniRadioColors
                            )
                        }

                        // 🚨 LE MÊME CODE QUE MAPSCREEN : LOGIQUE DE FUSION SITES HS
                        val hsOperatorMap = buildMiniMapHsOperatorMap(sitesHs)
                        val isHs = markerAntennas.any { antenna ->
                            hasMiniMapHsOperator(antenna, hsOperatorMap)
                        }

                        val finalIcon = if (isHs) {
                            val badgeIcon = createHsBadge(context)
                            val combinedBitmap = android.graphics.Bitmap.createBitmap(
                                baseIcon.intrinsicWidth, baseIcon.intrinsicHeight, android.graphics.Bitmap.Config.ARGB_8888
                            )
                            val canvas = android.graphics.Canvas(combinedBitmap)
                            baseIcon.setBounds(0, 0, canvas.width, canvas.height)
                            baseIcon.draw(canvas)
                            val offsetX = (canvas.width - badgeIcon.intrinsicWidth) / 2
                            val offsetY = (canvas.height - badgeIcon.intrinsicHeight) / 2
                            badgeIcon.setBounds(offsetX, offsetY, offsetX + badgeIcon.intrinsicWidth, offsetY + badgeIcon.intrinsicHeight)
                            badgeIcon.draw(canvas)
                            android.graphics.drawable.BitmapDrawable(context.resources, combinedBitmap)
                        } else {
                            baseIcon
                        }

                        // On applique le scale sur l'icône finale
                        if (scale < 1f) {
                            val originalBitmap = finalIcon.bitmap
                            val scaledWidth = (originalBitmap.width * scale).toInt()
                            val scaledHeight = (originalBitmap.height * scale).toInt()
                            if (scaledWidth > 0 && scaledHeight > 0) {
                                val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(originalBitmap, scaledWidth, scaledHeight, true)
                                marker.icon = android.graphics.drawable.BitmapDrawable(context.resources, scaledBitmap)
                            } else { marker.icon = finalIcon }
                        } else {
                            marker.icon = finalIcon
                        }
                    }
                }
                if (needsInvalidate || coneOverlay != null || effectiveViewMode == MiniMapViewMode.UserToAntenna) {
                    map.invalidate()
                }
            }
        )
        }
        if (showZoomControls) {
            Column(modifier = Modifier.align(Alignment.BottomEnd).padding(sizing.spacing(12.dp)), verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    fallbackShadowElevation = 4.dp,
                    glassShadowElevation = 4.dp,
                    useLiveBackdrop = false,
                    modifier = Modifier
                        .size(sizing.component(38.dp))
                        .clip(CircleShape)
                        .clickable { zoomMiniMapAroundAntenna(1.0) }
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.padding(sizing.spacing(6.dp)))
                }
                LiquidGlassSurface(
                    shape = CircleShape,
                    fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    fallbackShadowElevation = 4.dp,
                    glassShadowElevation = 4.dp,
                    useLiveBackdrop = false,
                    modifier = Modifier
                        .size(sizing.component(38.dp))
                        .clip(CircleShape)
                        .clickable { zoomMiniMapAroundAntenna(-1.0) }
                ) {
                    Icon(Icons.Default.Remove, null, modifier = Modifier.padding(sizing.spacing(6.dp)))
                }
            }
        }
        if (showViewModeToggle) {
            LiquidGlassSurface(
                shape = CircleShape,
                fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = if (canUseUserView) 0.88f else 0.58f),
                fallbackShadowElevation = 4.dp,
                glassShadowElevation = 4.dp,
                useLiveBackdrop = false,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(sizing.spacing(12.dp))
                    .size(sizing.component(38.dp))
                    .clip(CircleShape)
                    .clickable(enabled = canUseUserView) {
                        viewMode = if (effectiveViewMode == MiniMapViewMode.UserToAntenna) {
                            MiniMapViewMode.AntennaCentered
                        } else {
                            MiniMapViewMode.UserToAntenna
                        }
                    }
            ) {
                Icon(
                    imageVector = if (effectiveViewMode == MiniMapViewMode.UserToAntenna) Icons.Default.Map else Icons.Default.MyLocation,
                    contentDescription = toggleContentDescription,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (canUseUserView) 1f else 0.45f),
                    modifier = Modifier.padding(sizing.spacing(7.dp))
                )
            }
        }
    }
}

private fun animateMiniMapTo(
    map: MapView,
    coroutineScope: CoroutineScope,
    animTokenRef: MutableIntState,
    targetLat: Double,
    targetLon: Double,
    targetZoom: Double,
    finalMinZoom: Double,
    density: Float,
    onZoomUpdated: (Double) -> Unit
) {
    val token = ++animTokenRef.intValue
    map.controller.stopAnimation(false)

    val startCenter = map.mapCenter
    val startLat = startCenter.latitude
    val startLon = startCenter.longitude
    val startZoom = map.zoomLevelDouble
    val movedDistanceMeters = FloatArray(1).also {
        Location.distanceBetween(startLat, startLon, targetLat, targetLon, it)
    }[0]
    val shouldSwoop = movedDistanceMeters > 100f && map.width > 0 && map.height > 0
    val outZoom = if (shouldSwoop) {
        mapSwoopZoom(
            fromLatitude = startLat,
            fromLongitude = startLon,
            toLatitude = targetLat,
            toLongitude = targetLon,
            currentZoom = startZoom,
            targetZoom = targetZoom,
            viewportWidthPixels = map.width,
            viewportHeightPixels = map.height,
            borderPixels = (56f * density).toInt()
        )
    } else {
        targetZoom
    }

    if (!shouldSwoop || (targetZoom - outZoom < 0.1 && startZoom - outZoom < 0.1)) {
        map.setMinZoomLevel(minOf(MINI_MAP_DEFAULT_MIN_ZOOM, startZoom, targetZoom))
        map.controller.animateTo(GeoPoint(targetLat, targetLon), targetZoom, 500L)
        onZoomUpdated(targetZoom)
        coroutineScope.launch {
            delay(520L)
            if (animTokenRef.intValue == token) {
                map.setMinZoomLevel(finalMinZoom)
            }
        }
        return
    }

    map.setMinZoomLevel(minOf(MINI_MAP_DEFAULT_MIN_ZOOM, outZoom, targetZoom))
    coroutineScope.launch {
        val beganAtNs = withFrameNanos { it }
        while (true) {
            val nowNs = withFrameNanos { it }
            if (animTokenRef.intValue != token) return@launch

            val elapsed = (nowNs - beganAtNs) / 1_000_000.0 / MAP_SWOOP_DURATION_MS
            val progress = elapsed.coerceIn(0.0, 1.0)
            val glide = mapSwoopEase(progress)
            val zoom = if (progress <= MAP_SWOOP_OUT_FRACTION) {
                val phase = mapSwoopEase(progress / MAP_SWOOP_OUT_FRACTION)
                startZoom + (outZoom - startZoom) * phase
            } else {
                val phase = mapSwoopEase(
                    (progress - MAP_SWOOP_OUT_FRACTION) / (1.0 - MAP_SWOOP_OUT_FRACTION)
                )
                outZoom + (targetZoom - outZoom) * phase
            }

            map.controller.setZoom(zoom)
            map.controller.setCenter(
                GeoPoint(
                    startLat + (targetLat - startLat) * glide,
                    startLon + (targetLon - startLon) * glide
                )
            )
            map.invalidate()
            if (progress >= 1.0) break
        }
        if (animTokenRef.intValue == token) {
            map.setMinZoomLevel(finalMinZoom)
            onZoomUpdated(targetZoom)
        }
    }
}

private fun android.view.View.requestAncestorTouchInterception(allowInterception: Boolean) {
    var currentParent = parent
    while (currentParent != null) {
        currentParent.requestDisallowInterceptTouchEvent(!allowInterception)
        currentParent = currentParent.parent
    }
}

private data class MiniMapViewport(
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Double
)

private fun miniMapViewportForSelection(
    centerLat: Double,
    centerLon: Double,
    selectedLat: Double,
    selectedLon: Double,
    coneRadiusMeters: Double,
    fallbackZoom: Double
): MiniMapViewport {
    val distanceMeters = roughDistanceMeters(centerLat, centerLon, selectedLat, selectedLon)
    val usefulRadius = max(coneRadiusMeters, distanceMeters / 2.0)
    val zoom = miniMapZoomForRadius(usefulRadius).coerceAtMost(fallbackZoom)
    return MiniMapViewport(
        centerLat = (centerLat + selectedLat) / 2.0,
        centerLon = (centerLon + selectedLon) / 2.0,
        zoom = zoom
    )
}

private fun miniMapViewportForUserPath(
    antennaLat: Double,
    antennaLon: Double,
    userLat: Double,
    userLon: Double,
    fallbackZoom: Double,
    viewportWidthPx: Int,
    viewportHeightPx: Int,
    density: Float
): MiniMapViewport {
    if (viewportWidthPx <= 0 || viewportHeightPx <= 0) {
        val distanceMeters = roughDistanceMeters(antennaLat, antennaLon, userLat, userLon)
        val zoom = miniMapZoomForRadius((distanceMeters / 2.0) + 650.0).coerceAtMost(fallbackZoom)
        return MiniMapViewport(
            centerLat = (antennaLat + userLat) / 2.0,
            centerLon = (antennaLon + userLon) / 2.0,
            zoom = zoom
        )
    }

    val antenna = miniMapMercatorPoint(antennaLat, antennaLon)
    val user = miniMapMercatorPoint(userLat, userLon)
    val safeDensity = density.toDouble().coerceAtLeast(0.75)
    val safeGutterPx = 12.0 * safeDensity
    val antennaPaddingPx = (76.0 * safeDensity) + safeGutterPx
    val userPaddingPx = (20.0 * safeDensity) + safeGutterPx
    val usableWidthPx = (viewportWidthPx.toDouble() - antennaPaddingPx - userPaddingPx).coerceAtLeast(1.0)
    val usableHeightPx = (viewportHeightPx.toDouble() - antennaPaddingPx - userPaddingPx).coerceAtLeast(1.0)

    val requiredMetersPerPixel = max(
        abs(antenna.x - user.x) / usableWidthPx,
        abs(antenna.y - user.y) / usableHeightPx
    ).coerceAtLeast(0.05)
    val referenceLat = ((antennaLat + userLat) / 2.0).coerceIn(-80.0, 80.0)
    val zoom = miniMapZoomForMetersPerPixel(referenceLat, requiredMetersPerPixel)
        .coerceAtMost(fallbackZoom)
        .coerceAtLeast(3.0)
    val metersPerPixel = miniMapMetersPerPixel(referenceLat, zoom)
    val antennaPaddingMeters = antennaPaddingPx * metersPerPixel
    val userPaddingMeters = userPaddingPx * metersPerPixel

    val minX = minOf(antenna.x - antennaPaddingMeters, user.x - userPaddingMeters)
    val maxX = maxOf(antenna.x + antennaPaddingMeters, user.x + userPaddingMeters)
    val minY = minOf(antenna.y - antennaPaddingMeters, user.y - userPaddingMeters)
    val maxY = maxOf(antenna.y + antennaPaddingMeters, user.y + userPaddingMeters)
    val center = miniMapLatLonFromMercator(
        x = (minX + maxX) / 2.0,
        y = (minY + maxY) / 2.0
    )

    return MiniMapViewport(
        centerLat = center.latitude,
        centerLon = center.longitude,
        zoom = zoom
    )
}

private data class MiniMapMercatorPoint(
    val x: Double,
    val y: Double
)

private data class MiniMapLatLon(
    val latitude: Double,
    val longitude: Double
)

private fun miniMapMercatorPoint(latitude: Double, longitude: Double): MiniMapMercatorPoint {
    val safeLat = latitude.coerceIn(-85.05112878, 85.05112878)
    val latRad = Math.toRadians(safeLat)
    return MiniMapMercatorPoint(
        x = MINI_MAP_EARTH_RADIUS_METERS * Math.toRadians(longitude),
        y = MINI_MAP_EARTH_RADIUS_METERS * Math.log(Math.tan(Math.PI / 4.0 + latRad / 2.0))
    )
}

private fun miniMapLatLonFromMercator(x: Double, y: Double): MiniMapLatLon {
    return MiniMapLatLon(
        latitude = Math.toDegrees(2.0 * Math.atan(Math.exp(y / MINI_MAP_EARTH_RADIUS_METERS)) - Math.PI / 2.0),
        longitude = Math.toDegrees(x / MINI_MAP_EARTH_RADIUS_METERS)
    )
}

private fun miniMapZoomForMetersPerPixel(latitude: Double, metersPerPixel: Double): Double {
    val latitudeScale = cos(Math.toRadians(latitude)).coerceAtLeast(0.01)
    return Math.log(latitudeScale * MINI_MAP_EARTH_CIRCUMFERENCE_METERS / (MINI_MAP_TILE_SIZE * metersPerPixel)) / Math.log(2.0)
}

private fun miniMapMetersPerPixel(latitude: Double, zoom: Double): Double {
    val latitudeScale = cos(Math.toRadians(latitude)).coerceAtLeast(0.01)
    return latitudeScale * MINI_MAP_EARTH_CIRCUMFERENCE_METERS / (MINI_MAP_TILE_SIZE * Math.pow(2.0, zoom))
}

private fun Double.roundForViewportKey(): String {
    return String.format(Locale.US, "%.4f", this)
}

private fun roughDistanceMeters(
    firstLat: Double,
    firstLon: Double,
    secondLat: Double,
    secondLon: Double
): Double {
    val middleLat = Math.toRadians((firstLat + secondLat) / 2.0)
    val latMeters = (secondLat - firstLat) * 111_320.0
    val lonMeters = (secondLon - firstLon) * 111_320.0 * cos(middleLat)
    return sqrt(latMeters * latMeters + lonMeters * lonMeters)
}

private fun miniMapZoomForRadius(radiusMeters: Double): Double {
    return when {
        radiusMeters >= 40_000.0 -> 9.0
        radiusMeters >= 20_000.0 -> 10.0
        radiusMeters >= 10_000.0 -> 11.0
        radiusMeters >= 5_000.0 -> 12.0
        radiusMeters >= 2_500.0 -> 13.0
        radiusMeters >= 1_200.0 -> 14.0
        radiusMeters >= 650.0 -> 15.0
        radiusMeters >= 300.0 -> 16.0
        else -> 17.0
    }
}

/**
 * Les azimuts sont des indications visuelles, pas des distances cartographiques. À faible
 * zoom, leur conserver une longueur fixe les fait prendre toute la place dans une mini-carte.
 * On les compacte progressivement jusqu'au zoom de détail, puis on garde leur taille lisible.
 */
private fun miniMapAzimuthBeamLengthDp(zoom: Double): Float {
    val progress = ((zoom - MINI_MAP_AZIMUTH_COMPACT_ZOOM) /
        (MINI_MAP_AZIMUTH_FULL_ZOOM - MINI_MAP_AZIMUTH_COMPACT_ZOOM))
        .coerceIn(0.0, 1.0)
    return (MINI_MAP_AZIMUTH_COMPACT_BEAM_DP +
        (MINI_MAP_AZIMUTH_FULL_BEAM_DP - MINI_MAP_AZIMUTH_COMPACT_BEAM_DP) * progress).toFloat()
}

private fun miniMapAzimuthThicknessScale(zoom: Double): Float {
    val progress = ((zoom - MINI_MAP_AZIMUTH_COMPACT_ZOOM) /
        (MINI_MAP_AZIMUTH_FULL_ZOOM - MINI_MAP_AZIMUTH_COMPACT_ZOOM))
        .coerceIn(0.0, 1.0)
    return (MINI_MAP_AZIMUTH_COMPACT_THICKNESS_SCALE +
        (MINI_MAP_AZIMUTH_FULL_THICKNESS_SCALE - MINI_MAP_AZIMUTH_COMPACT_THICKNESS_SCALE) * progress).toFloat()
}

private fun normalizedMiniMapAnfrId(value: String): String {
    val trimmed = value.trim()
    return trimmed.toLongOrNull()?.toString() ?: trimmed
}

private fun extractMiniMapOperatorKeys(value: String?): List<String> {
    return OperatorColors.keysFor(value)
}

private fun buildMiniMapHsOperatorMap(sitesHs: List<SiteHsEntity>): Map<String, Set<String>> {
    val result = mutableMapOf<String, MutableSet<String>>()

    sitesHs.forEach { hs ->
        val id = normalizedMiniMapAnfrId(hs.idAnfr)
        if (id.isBlank()) return@forEach

        val parsedOperators = extractMiniMapOperatorKeys(hs.operateur)
        val operators = if (parsedOperators.isEmpty()) {
            listOf(MINI_MAP_HS_OPERATOR_WILDCARD)
        } else {
            parsedOperators
        }
        result.getOrPut(id) { mutableSetOf() }.addAll(operators)
    }

    return result
}

private fun hasMiniMapHsOperator(
    antenna: LocalisationEntity,
    hsOperatorMap: Map<String, Set<String>>
): Boolean {
    val hsOperators = hsOperatorMap[normalizedMiniMapAnfrId(antenna.idAnfr)] ?: return false
    return extractMiniMapOperatorKeys(antenna.operateur).any { operatorKey ->
        MINI_MAP_HS_OPERATOR_WILDCARD in hsOperators || operatorKey in hsOperators
    }
}

private class MiniMapTapOverlay(
    private val onTapProvider: () -> ((Double, Double) -> Unit)?
) : Overlay() {
    override fun onSingleTapConfirmed(e: MotionEvent?, mapView: MapView?): Boolean {
        val tap = onTapProvider() ?: return false
        val safeEvent = e ?: return false
        val safeMapView = mapView ?: return false
        val point = safeMapView.projection.fromPixels(safeEvent.x.toInt(), safeEvent.y.toInt())
        tap(point.latitude, point.longitude)
        return true
    }
}

// =====================================================================
// MARQUEUR MINI-CARTE (DESSINE LES AZIMUTS + L'ICÔNE)
// =====================================================================
private data class MiniMapUserPathOverlayData(
    val antennaLat: Double,
    val antennaLon: Double,
    val userLat: Double,
    val userLon: Double
)

private fun MapView.updateMiniMapUserPathOverlay(data: MiniMapUserPathOverlayData?, primaryColor: Int) {
    val current = overlays.filterIsInstance<MiniMapUserPathOverlay>().firstOrNull()
    if (data == null) {
        if (current != null) overlays.remove(current)
        return
    }

    if (current == null) {
        overlays.add(0, MiniMapUserPathOverlay(data, primaryColor, context.resources.displayMetrics.density))
    } else {
        current.data = data
        current.primaryColor = primaryColor
        current.refreshPaints()
    }
}

private class MiniMapUserPathOverlay(
    var data: MiniMapUserPathOverlayData,
    var primaryColor: Int,
    private val density: Float
) : Overlay() {
    private val userPoint = Point()
    private val antennaPoint = Point()
    private val lineShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val userFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val userStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val userOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        refreshPaints()
    }

    fun refreshPaints() {
        lineShadowPaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 5.5f * density
            strokeCap = Paint.Cap.ROUND
            color = android.graphics.Color.argb(210, 255, 255, 255)
        }
        linePaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.2f * density
            strokeCap = Paint.Cap.ROUND
            color = ColorUtils.setAlphaComponent(primaryColor, 230)
        }
        userOuterPaint.apply {
            style = Paint.Style.FILL
            color = android.graphics.Color.argb(
                72,
                android.graphics.Color.red(primaryColor),
                android.graphics.Color.green(primaryColor),
                android.graphics.Color.blue(primaryColor)
            )
        }
        userFillPaint.apply {
            style = Paint.Style.FILL
            color = primaryColor
        }
        userStrokePaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f * density
            color = android.graphics.Color.WHITE
        }
    }

    override fun draw(canvas: Canvas, projection: Projection) {
        projection.toPixels(GeoPoint(data.userLat, data.userLon), userPoint)
        projection.toPixels(GeoPoint(data.antennaLat, data.antennaLon), antennaPoint)

        canvas.drawLine(userPoint.x.toFloat(), userPoint.y.toFloat(), antennaPoint.x.toFloat(), antennaPoint.y.toFloat(), lineShadowPaint)
        canvas.drawLine(userPoint.x.toFloat(), userPoint.y.toFloat(), antennaPoint.x.toFloat(), antennaPoint.y.toFloat(), linePaint)

        val outerRadius = 12f * density
        val innerRadius = 6.5f * density
        canvas.drawCircle(userPoint.x.toFloat(), userPoint.y.toFloat(), outerRadius, userOuterPaint)
        canvas.drawCircle(userPoint.x.toFloat(), userPoint.y.toFloat(), innerRadius, userFillPaint)
        canvas.drawCircle(userPoint.x.toFloat(), userPoint.y.toFloat(), innerRadius, userStrokePaint)
    }
}

data class MiniMapConeOverlayData(
    val centerLat: Double,
    val centerLon: Double,
    val radiusMeters: Double,
    val strongPoints: List<MiniMapStrongPoint>,
    val selectedPoint: MiniMapStrongPoint? = null
)

data class MiniMapStrongPoint(
    val latitude: Double,
    val longitude: Double
)

private fun MapView.updateMiniMapConeOverlay(data: MiniMapConeOverlayData?, primaryColor: Int) {
    val current = overlays.filterIsInstance<MiniMapConeOverlay>().firstOrNull()
    if (data == null) {
        if (current != null) overlays.remove(current)
        return
    }

    if (current == null) {
        overlays.add(0, MiniMapConeOverlay(data, primaryColor))
    } else {
        current.data = data
        current.primaryColor = primaryColor
        current.refreshPaints()
    }
}

private class MiniMapConeOverlay(
    var data: MiniMapConeOverlayData,
    var primaryColor: Int
) : Overlay() {
    private val centerPoint = Point()
    private val radiusPoint = Point()
    private val strongPoint = Point()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pointFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pointStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val selectedFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val selectedStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        refreshPaints()
    }

    fun refreshPaints() {
        fillPaint.apply {
            style = Paint.Style.FILL
            color = android.graphics.Color.argb(
                32,
                android.graphics.Color.red(primaryColor),
                android.graphics.Color.green(primaryColor),
                android.graphics.Color.blue(primaryColor)
            )
        }
        strokePaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = android.graphics.Color.argb(
                210,
                android.graphics.Color.red(primaryColor),
                android.graphics.Color.green(primaryColor),
                android.graphics.Color.blue(primaryColor)
            )
        }
        pointFillPaint.apply {
            style = Paint.Style.FILL
            color = android.graphics.Color.argb(
                235,
                android.graphics.Color.red(primaryColor),
                android.graphics.Color.green(primaryColor),
                android.graphics.Color.blue(primaryColor)
            )
        }
        pointStrokePaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = android.graphics.Color.WHITE
        }
        selectedFillPaint.apply {
            style = Paint.Style.FILL
            color = android.graphics.Color.argb(
                245,
                android.graphics.Color.red(primaryColor),
                android.graphics.Color.green(primaryColor),
                android.graphics.Color.blue(primaryColor)
            )
        }
        selectedStrokePaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = android.graphics.Color.WHITE
        }
    }

    override fun draw(canvas: Canvas, projection: Projection) {
        if (data.radiusMeters <= 0.0) return

        val center = GeoPoint(data.centerLat, data.centerLon)
        projection.toPixels(center, centerPoint)
        val radiusLonOffset = data.radiusMeters / metersPerDegreeLongitude(data.centerLat)
        projection.toPixels(GeoPoint(data.centerLat, data.centerLon + radiusLonOffset), radiusPoint)
        val radiusPx = abs(radiusPoint.x - centerPoint.x).toFloat().coerceAtLeast(8f)

        canvas.drawCircle(centerPoint.x.toFloat(), centerPoint.y.toFloat(), radiusPx, fillPaint)
        canvas.drawCircle(centerPoint.x.toFloat(), centerPoint.y.toFloat(), radiusPx, strokePaint)

        data.strongPoints.forEach { point ->
            projection.toPixels(GeoPoint(point.latitude, point.longitude), strongPoint)
            canvas.drawCircle(strongPoint.x.toFloat(), strongPoint.y.toFloat(), 9f, pointStrokePaint)
            canvas.drawCircle(strongPoint.x.toFloat(), strongPoint.y.toFloat(), 6f, pointFillPaint)
        }

        data.selectedPoint?.let { point ->
            projection.toPixels(GeoPoint(point.latitude, point.longitude), strongPoint)
            canvas.drawCircle(strongPoint.x.toFloat(), strongPoint.y.toFloat(), 14f, selectedStrokePaint)
            canvas.drawCircle(strongPoint.x.toFloat(), strongPoint.y.toFloat(), 9f, selectedFillPaint)
        }
    }

    private fun metersPerDegreeLongitude(latitude: Double): Double {
        return (111_320.0 * cos(Math.toRadians(latitude))).coerceAtLeast(1.0)
    }
}

class MiniMapAntennaMarker(
    private val mapView: MapView,
    initialSiteAntennas: List<LocalisationEntity>,
    private val primaryColor: Int,
    initialFocusOperator: String? = null,
    initialInactiveOperatorKeys: Set<String> = emptySet(),
    initialRadioMarkers: List<RadioMapMarker> = emptyList()
) : Marker(mapView) {

    private val density = mapView.context.resources.displayMetrics.density
    private val ptCenter = android.graphics.Point()
    private val inactiveOperatorColor = android.graphics.Color.rgb(196, 199, 204)

    // Débord du liseré de contraste (fond satellite seulement), de part et d'autre du trait
    // ou de la pastille. Les azimuts estompés (opérateur non consulté) n'en reçoivent pas :
    // un liseré opaque sous un trait à 27 % d'opacité annulerait justement l'estompage.
    private val outlineWidthPx = 0.8f * density
    private val thinOutlineWidthPx = 0.6f * density // pastilles FH et bords de cône : liseré plus fin

    // Cache pour les pinceaux de couleur
    private val dotPaints = mutableMapOf<Int, android.graphics.Paint>()
    private fun getDotPaint(colorInt: Int): android.graphics.Paint {
        return dotPaints.getOrPut(colorInt) {
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = colorInt
            }
        }
    }

    private val dotOutlinePaints = mutableMapOf<Int, android.graphics.Paint>()
    private fun getDotOutlinePaint(colorInt: Int): android.graphics.Paint {
        return dotOutlinePaints.getOrPut(colorInt) {
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.FILL
                color = MapUtils.contrastOutlineColor(colorInt)
            }
        }
    }

    private class GroupedAzimuthData(
        val azimuth: Float,
        val cos: Float,
        val sin: Float,
        val linePaint: android.graphics.Paint,
        val conePaint: android.graphics.Paint?,
        val coneEdgePaint: android.graphics.Paint?,
        val dotColors: List<Int>,
        val lineOutlinePaint: android.graphics.Paint? = null, // liseré de contraste (satellite)
        val coneEdgeOutlinePaint: android.graphics.Paint? = null,
        val hasLine: Boolean = true
    )

    private val precalculatedMobileAzimuths = mutableListOf<GroupedAzimuthData>()
    private val precalculatedFhAzimuths = mutableListOf<GroupedAzimuthData>()
    private val precalculatedRadioAzimuths = mutableListOf<GroupedAzimuthData>()

    private val baseOrder = listOf(
        OperatorColors.ORANGE_KEY,
        OperatorColors.BOUYGUES_KEY,
        OperatorColors.SFR_KEY,
        OperatorColors.FREE_KEY
    )

    private fun orderIndex(operatorKey: String): Int {
        val metroIndex = baseOrder.indexOf(operatorKey)
        if (metroIndex >= 0) return metroIndex
        val globalIndex = OperatorColors.orderedKeys.indexOf(operatorKey)
        return if (globalIndex >= 0) baseOrder.size + globalIndex else Int.MAX_VALUE
    }

    private fun sortAzimuthOperatorKeys(
        operatorKeys: Set<String>,
        preferredOperatorKey: String?
    ): List<String> {
        return operatorKeys.sortedWith(
            compareBy<String> { if (it in inactiveOperatorKeys) 1 else 0 }
                .thenBy { if (preferredOperatorKey != null && it == preferredOperatorKey) 0 else 1 }
                .thenBy { orderIndex(it) }
        )
    }

    private fun colorForOperatorKey(operatorKey: String): Int {
        return if (operatorKey in inactiveOperatorKeys) {
            inactiveOperatorColor
        } else {
            OperatorColors.colorIntForKey(operatorKey, fallback = primaryColor)
        }
    }

    // ✅ ASTUCE : Quand Compose met à jour ces variables, on recalcule les traits
    var siteAntennas: List<LocalisationEntity> = initialSiteAntennas
        set(value) {
            field = value
            recalculateAzimuths()
        }

    var focusOperator: String? = initialFocusOperator
        set(value) {
            field = value
            recalculateAzimuths()
        }

    var inactiveOperatorKeys: Set<String> = initialInactiveOperatorKeys
        set(value) {
            field = value
            recalculateAzimuths()
        }

    var radioMarkers: List<RadioMapMarker> = initialRadioMarkers
        set(value) {
            field = value
            recalculateAzimuths()
        }

    var showAzimuthLines: Boolean = AppConfig.showAzimuths.value
    var showAzimuthCones: Boolean = AppConfig.showAzimuthsCone.value

    /** Fond orthophoto : les traits sont doublés d'un liseré. Change les pinceaux, donc recalcul. */
    var satelliteContrast: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            recalculateAzimuths()
        }

    init {
        recalculateAzimuths()
    }

    private fun outlinePaintFor(
        sourcePaint: android.graphics.Paint,
        baseColor: Int,
        widthPx: Float = outlineWidthPx
    ): android.graphics.Paint {
        return android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            color = MapUtils.contrastOutlineColor(baseColor)
            strokeWidth = sourcePaint.strokeWidth + 2f * widthPx
            strokeCap = android.graphics.Paint.Cap.ROUND
            // Le liseré d'un trait pointillé doit reprendre le MÊME pointillé, sinon il
            // apparaîtrait comme un trait plein sous les tirets de couleur.
            pathEffect = sourcePaint.pathEffect
        }
    }

    private fun recalculateAzimuths() {
        precalculatedMobileAzimuths.clear()
        precalculatedFhAzimuths.clear()
        precalculatedRadioAzimuths.clear()

        val angleToOperatorsMobile = mutableMapOf<Float, MutableSet<String>>()
        val angleToOperatorsFh = mutableMapOf<Float, MutableSet<String>>()
        val angleToRadioKinds = mutableMapOf<Float, MutableSet<RadioUsageKind>>()

        siteAntennas.forEach { antenna ->
            val operatorKeys = OperatorColors.keysFor(antenna.operateur)
            if (operatorKeys.isEmpty()) return@forEach

            if (!antenna.azimuts.isNullOrBlank()) {
                antenna.azimuts.split(",").mapNotNull { it.trim().toFloatOrNull() }.forEach { az ->
                    angleToOperatorsMobile.getOrPut(az) { mutableSetOf() }.addAll(operatorKeys)
                }
            }

            if (AppConfig.showTechnoFH.value && !antenna.azimutsFh.isNullOrBlank()) {
                antenna.azimutsFh.split(",").mapNotNull { it.trim().toFloatOrNull() }.forEach { az ->
                    angleToOperatorsFh.getOrPut(az) { mutableSetOf() }.addAll(operatorKeys)
                }
            }
        }

        val mobileStationIds = siteAntennas.mapTo(HashSet(siteAntennas.size)) { it.idAnfr }
        radioMarkers
            .asSequence()
            .filterNot { it.isCluster }
            .forEach { radioMarker ->
                val radioFhColorInt = MapUtils.radioFhColorForActor(radioMarker.actorLabel)
                val radioKinds = radioUsageKindsFor(radioMarker.serviceMask, radioMarker.systemMask)
                radioMarker.azimuths.forEach { rawAzimuth ->
                    val azimuth = if (rawAzimuth == 360f) 0f else rawAzimuth
                    angleToRadioKinds.getOrPut(azimuth) { mutableSetOf() }.addAll(radioKinds)
                }
                if (AppConfig.showTechnoFH.value &&
                    radioMarker.fhAzimuths.isNotEmpty() &&
                    radioMarker.stationId !in mobileStationIds
                ) {
                    radioMarker.fhAzimuths.forEach { rawAzimuth ->
                        val az = if (rawAzimuth == 360f) 0f else rawAzimuth
                        val rad = Math.toRadians(az - 90.0)
                        val cos = Math.cos(rad).toFloat()
                        val sin = Math.sin(rad).toFloat()
                        val fhPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            style = android.graphics.Paint.Style.STROKE
                            color = ColorUtils.setAlphaComponent(radioFhColorInt, 210)
                            strokeWidth = 2.2f * density
                            strokeCap = android.graphics.Paint.Cap.ROUND
                        }
                        val fhOutline = if (satelliteContrast) outlinePaintFor(fhPaint, radioFhColorInt) else null
                        precalculatedFhAzimuths.add(
                            GroupedAzimuthData(
                                az, cos, sin, fhPaint, null, null, listOf(radioFhColorInt),
                                fhOutline, null, hasLine = true
                            )
                        )
                    }
                }
            }

        // Sur la mini-carte, l'opérateur prioritaire est celui qu'on consulte, sinon le favori
        val focusOperatorKey = OperatorColors.keyFor(focusOperator)
        val preferredOperatorKey = focusOperatorKey ?: OperatorColors.keyFor(AppConfig.defaultOperator.value)

        angleToOperatorsMobile.forEach { (az, operatorKeys) ->
            val rad = Math.toRadians(az - 90.0)
            val cos = Math.cos(rad).toFloat()
            val sin = Math.sin(rad).toFloat()

            if (focusOperatorKey != null) {
                val isFocusedOperatorAzimuth = focusOperatorKey in operatorKeys
                if (isFocusedOperatorAzimuth) {
                    val isFocusInactive = focusOperatorKey in inactiveOperatorKeys
                    val focusColor = if (isFocusInactive) inactiveOperatorColor else OperatorColors.colorIntForKey(focusOperatorKey, fallback = primaryColor)
                    val lineAlpha = if (isFocusInactive) 70 else 255
                    val coneAlpha = if (isFocusInactive) 14 else 50
                    val coneEdgeAlpha = if (isFocusInactive) 55 else 170

                    val linePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.STROKE
                        color = ColorUtils.setAlphaComponent(focusColor, lineAlpha)
                        strokeWidth = MINI_MAP_AZIMUTH_LINE_DP * density
                        strokeCap = android.graphics.Paint.Cap.ROUND
                    }

                    val conePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.FILL
                        color = ColorUtils.setAlphaComponent(focusColor, coneAlpha)
                    }

                    val coneEdgePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.STROKE
                        color = ColorUtils.setAlphaComponent(focusColor, coneEdgeAlpha)
                        strokeWidth = MINI_MAP_AZIMUTH_CONE_EDGE_DP * density
                        strokeCap = android.graphics.Paint.Cap.ROUND
                    }

                    val lineOutlinePaint = if (satelliteContrast && !isFocusInactive) outlinePaintFor(linePaint, focusColor) else null
                    val coneEdgeOutlinePaint = if (satelliteContrast && !isFocusInactive) {
                        outlinePaintFor(coneEdgePaint, focusColor, thinOutlineWidthPx)
                    } else {
                        null
                    }

                    val otherOps = (operatorKeys - focusOperatorKey).sortedWith(compareBy { orderIndex(it) })
                    val dotColors = listOf(ColorUtils.setAlphaComponent(focusColor, lineAlpha)) + otherOps.map { inactiveOperatorColor }

                    precalculatedMobileAzimuths.add(
                        GroupedAzimuthData(
                            az, cos, sin, linePaint, conePaint, coneEdgePaint, dotColors,
                            lineOutlinePaint, coneEdgeOutlinePaint, hasLine = true
                        )
                    )
                } else {
                    // Cet azimut appartient à d'autres opérateurs : on le garde, mais entièrement grisé
                    val otherOps = operatorKeys.sortedWith(compareBy { orderIndex(it) })
                    val dotColors = otherOps.map { inactiveOperatorColor }

                    val linePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.STROKE
                        color = ColorUtils.setAlphaComponent(inactiveOperatorColor, 200)
                        strokeWidth = MINI_MAP_AZIMUTH_LINE_DP * density
                        strokeCap = android.graphics.Paint.Cap.ROUND
                    }

                    val conePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.FILL
                        color = ColorUtils.setAlphaComponent(inactiveOperatorColor, 25)
                    }

                    val coneEdgePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.STROKE
                        color = ColorUtils.setAlphaComponent(inactiveOperatorColor, 90)
                        strokeWidth = MINI_MAP_AZIMUTH_CONE_EDGE_DP * density
                        strokeCap = android.graphics.Paint.Cap.ROUND
                    }

                    val lineOutlinePaint = if (satelliteContrast) outlinePaintFor(linePaint, inactiveOperatorColor) else null
                    val coneEdgeOutlinePaint = if (satelliteContrast) {
                        outlinePaintFor(coneEdgePaint, inactiveOperatorColor, thinOutlineWidthPx)
                    } else {
                        null
                    }

                    precalculatedMobileAzimuths.add(
                        GroupedAzimuthData(
                            az, cos, sin, linePaint, conePaint, coneEdgePaint, dotColors,
                            lineOutlinePaint, coneEdgeOutlinePaint, hasLine = true
                        )
                    )
                }
            } else {
                val sortedColors = sortAzimuthOperatorKeys(operatorKeys, preferredOperatorKey)
                    .map(::colorForOperatorKey)
                val mainColor = sortedColors.first()
                val allOperatorsInactive = inactiveOperatorKeys.isNotEmpty() && operatorKeys.all { it in inactiveOperatorKeys }
                val isMuted = allOperatorsInactive
                val lineAlpha = if (isMuted) 70 else 255
                val coneAlpha = if (isMuted) 14 else 50
                val coneEdgeAlpha = if (isMuted) 55 else 170
                val dotColors = if (isMuted) sortedColors.map { ColorUtils.setAlphaComponent(it, 80) } else sortedColors

                val linePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.STROKE
                    color = ColorUtils.setAlphaComponent(mainColor, lineAlpha)
                    strokeWidth = MINI_MAP_AZIMUTH_LINE_DP * density
                    strokeCap = android.graphics.Paint.Cap.ROUND
                }

                val conePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.FILL
                    color = ColorUtils.setAlphaComponent(mainColor, coneAlpha)
                }

                val coneEdgePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.STROKE
                    color = ColorUtils.setAlphaComponent(mainColor, coneEdgeAlpha)
                    strokeWidth = MINI_MAP_AZIMUTH_CONE_EDGE_DP * density
                    strokeCap = android.graphics.Paint.Cap.ROUND
                }

                val lineOutlinePaint = if (satelliteContrast && !isMuted) outlinePaintFor(linePaint, mainColor) else null
                val coneEdgeOutlinePaint = if (satelliteContrast && !isMuted) {
                    outlinePaintFor(coneEdgePaint, mainColor, thinOutlineWidthPx)
                } else {
                    null
                }

                precalculatedMobileAzimuths.add(
                    GroupedAzimuthData(
                        az, cos, sin, linePaint, conePaint, coneEdgePaint, dotColors,
                        lineOutlinePaint, coneEdgeOutlinePaint, hasLine = true
                    )
                )
            }
        }

        angleToOperatorsFh.forEach { (az, operatorKeys) ->
            val rad = Math.toRadians(az - 90.0)
            val cos = Math.cos(rad).toFloat()
            val sin = Math.sin(rad).toFloat()

            if (focusOperatorKey != null) {
                val isFocusedOperatorAzimuth = focusOperatorKey in operatorKeys
                if (isFocusedOperatorAzimuth) {
                    val isFocusInactive = focusOperatorKey in inactiveOperatorKeys
                    val focusColor = if (isFocusInactive) inactiveOperatorColor else OperatorColors.colorIntForKey(focusOperatorKey, fallback = primaryColor)
                    val lineAlpha = if (isFocusInactive) 70 else 200

                    val dashedPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.STROKE
                        color = ColorUtils.setAlphaComponent(focusColor, lineAlpha)
                        strokeWidth = 2.2f * density
                        strokeCap = android.graphics.Paint.Cap.ROUND
                        pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f * density, 5f * density), 0f)
                    }

                    val dashedOutlinePaint = if (satelliteContrast && !isFocusInactive) outlinePaintFor(dashedPaint, focusColor) else null
                    val otherOps = (operatorKeys - focusOperatorKey).sortedWith(compareBy { orderIndex(it) })
                    val dotColors = listOf(ColorUtils.setAlphaComponent(focusColor, lineAlpha)) + otherOps.map { inactiveOperatorColor }

                    precalculatedFhAzimuths.add(
                        GroupedAzimuthData(
                            az, cos, sin, dashedPaint, null, null, dotColors,
                            dashedOutlinePaint, null, hasLine = true
                        )
                    )
                } else {
                    // Faisceau hertzien d'un autre opérateur : on le garde, grisé
                    val otherOps = operatorKeys.sortedWith(compareBy { orderIndex(it) })
                    val dotColors = otherOps.map { inactiveOperatorColor }

                    val dashedPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.STROKE
                        color = ColorUtils.setAlphaComponent(inactiveOperatorColor, 180)
                        strokeWidth = 2.2f * density
                        strokeCap = android.graphics.Paint.Cap.ROUND
                        pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f * density, 5f * density), 0f)
                    }

                    val dashedOutlinePaint = if (satelliteContrast) outlinePaintFor(dashedPaint, inactiveOperatorColor) else null

                    precalculatedFhAzimuths.add(
                        GroupedAzimuthData(
                            az, cos, sin, dashedPaint, null, null, dotColors,
                            dashedOutlinePaint, null, hasLine = true
                        )
                    )
                }
            } else {
                val sortedColors = sortAzimuthOperatorKeys(operatorKeys, preferredOperatorKey)
                    .map(::colorForOperatorKey)
                val mainColor = sortedColors.first()
                val allOperatorsInactive = inactiveOperatorKeys.isNotEmpty() && operatorKeys.all { it in inactiveOperatorKeys }
                val isMuted = allOperatorsInactive
                val lineAlpha = if (isMuted) 70 else 200
                val dotColors = if (isMuted) sortedColors.map { ColorUtils.setAlphaComponent(it, 80) } else sortedColors

                val dashedPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.STROKE
                    color = android.graphics.Color.argb(lineAlpha, android.graphics.Color.red(mainColor), android.graphics.Color.green(mainColor), android.graphics.Color.blue(mainColor))
                    strokeWidth = 2.2f * density
                    strokeCap = android.graphics.Paint.Cap.ROUND
                    pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f * density, 5f * density), 0f)
                }

                val dashedOutlinePaint = if (satelliteContrast && !isMuted) outlinePaintFor(dashedPaint, mainColor) else null

                precalculatedFhAzimuths.add(
                    GroupedAzimuthData(
                        az, cos, sin, dashedPaint, null, null, dotColors,
                        dashedOutlinePaint, null, hasLine = true
                    )
                )
            }
        }

        val radioCategoryMask = AppConfig.radioMapCategoryMask()
        val isRadioCategoryFiltered = radioCategoryMask != fr.geotower.data.models.RadioMapCategoryMasks.ALL
        angleToRadioKinds.forEach { (az, kindsSet) ->
            val rad = Math.toRadians(az - 90.0)
            val cos = Math.cos(rad).toFloat()
            val sin = Math.sin(rad).toFloat()
            val radioKinds = kindsSet.toList()
            val isMuted = isRadioCategoryFiltered && radioKinds.none { (radioCategoryMask and radioCategoryMaskForKind(it)) != 0 }
            val dotColors = radioKinds.map { kind ->
                val baseColor = radioUsageColor(kind).toArgb()
                if (isMuted) ColorUtils.setAlphaComponent(baseColor, 80) else baseColor
            }
            val mainColor = dotColors.first()

            val radioPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                color = ColorUtils.setAlphaComponent(mainColor, if (isMuted) 70 else 230)
                strokeWidth = 2.1f * density
                strokeCap = android.graphics.Paint.Cap.ROUND
            }

            val radioOutlinePaint = if (satelliteContrast && !isMuted) outlinePaintFor(radioPaint, mainColor) else null

            precalculatedRadioAzimuths.add(
                GroupedAzimuthData(az, cos, sin, radioPaint, null, null, dotColors, radioOutlinePaint)
            )
        }
    }

    override fun draw(canvas: android.graphics.Canvas, projection: org.osmdroid.views.Projection) {
        val zoom = mapView.zoomLevelDouble
        val showLines = showAzimuthLines
        val showCones = showAzimuthCones

        if (showLines || showCones) {
            projection.toPixels(mPosition, ptCenter)

            val scale = ((zoom - 11.0) / 6.5).coerceIn(0.5, 1.0).toFloat()
            val thicknessScale = miniMapAzimuthThicknessScale(zoom)

            val beamLengthPx = miniMapAzimuthBeamLengthDp(zoom) * density

            val pointRadius = MINI_MAP_AZIMUTH_POINT_RADIUS_DP * density * thicknessScale
            val fhRadius = pointRadius * 0.7f
            val outlineWidth = outlineWidthPx * thicknessScale
            val thinOutlineWidth = thinOutlineWidthPx * thicknessScale

            val baseOffset = 18f * density
            val circleOffsetPx = baseOffset * scale
            val totalRadiusPx = circleOffsetPx + beamLengthPx

            // ✅ NOUVEAU : Gap parfait pour que les points se collent
            val gapMobile = pointRadius * 2.0f
            val gapFh = fhRadius * 2.0f
            val rectF = android.graphics.RectF(
                ptCenter.x - totalRadiusPx,
                ptCenter.y - totalRadiusPx,
                ptCenter.x + totalRadiusPx,
                ptCenter.y + totalRadiusPx
            )

            // --- DESSIN DES MOBILES ---
            precalculatedMobileAzimuths.forEach { data ->
                if (data.hasLine && showCones && data.conePaint != null) {
                    val startAngle = data.azimuth - 90f - 35f
                    canvas.drawArc(rectF, startAngle, 70f, true, data.conePaint)
                    data.coneEdgeOutlinePaint?.let { outlinePaint ->
                        drawConeEdgeLines(canvas, data.azimuth, 0f, totalRadiusPx, outlinePaint, thicknessScale)
                    }
                    data.coneEdgePaint?.let { edgePaint ->
                        drawConeEdgeLines(canvas, data.azimuth, 0f, totalRadiusPx, edgePaint, thicknessScale)
                    }
                }

                if (showLines) {
                    val startX = ptCenter.x.toFloat()
                    val startY = ptCenter.y.toFloat()
                    val endX = ptCenter.x + totalRadiusPx * data.cos
                    val endY = ptCenter.y + totalRadiusPx * data.sin

                    if (data.hasLine) {
                        data.lineOutlinePaint?.let { drawMiniMapAzimuthLine(canvas, startX, startY, endX, endY, it, thicknessScale) }
                        drawMiniMapAzimuthLine(canvas, startX, startY, endX, endY, data.linePaint, thicknessScale)
                    }

                    // Les pastilles se touchent (écart = un diamètre) : on pose TOUS les liserés
                    // d'abord, sinon celui d'une pastille rognerait la couleur de la précédente.
                    if (satelliteContrast) {
                        data.dotColors.forEachIndexed { index, colorInt ->
                            val offsetMag = index * gapMobile
                            canvas.drawCircle(
                                endX + (data.cos * offsetMag),
                                endY + (data.sin * offsetMag),
                                pointRadius + outlineWidth,
                                getDotOutlinePaint(colorInt)
                            )
                        }
                    }

                    // Alignement des points dans le prolongement
                    data.dotColors.forEachIndexed { index, colorInt ->
                        val offsetMag = index * gapMobile
                        val dotX = endX + (data.cos * offsetMag)
                        val dotY = endY + (data.sin * offsetMag)

                        canvas.drawCircle(dotX, dotY, pointRadius, getDotPaint(colorInt))
                    }
                }
            }

            // --- DESSIN DES FAISCEAUX HERTZIENS ---
            if (AppConfig.showTechnoFH.value && showLines) {
                precalculatedFhAzimuths.forEach { data ->
                    val startX = ptCenter.x.toFloat()
                    val startY = ptCenter.y.toFloat()
                    val endX = ptCenter.x + totalRadiusPx * data.cos
                    val endY = ptCenter.y + totalRadiusPx * data.sin

                    if (data.hasLine) {
                        data.lineOutlinePaint?.let { drawMiniMapAzimuthLine(canvas, startX, startY, endX, endY, it, thicknessScale) }
                        drawMiniMapAzimuthLine(canvas, startX, startY, endX, endY, data.linePaint, thicknessScale)
                    }

                    if (satelliteContrast) {
                        data.dotColors.forEachIndexed { index, colorInt ->
                            val offsetMag = index * gapFh
                            canvas.drawCircle(
                                endX + (data.cos * offsetMag),
                                endY + (data.sin * offsetMag),
                                fhRadius + thinOutlineWidth,
                                getDotOutlinePaint(colorInt)
                            )
                        }
                    }

                    data.dotColors.forEachIndexed { index, colorInt ->
                        val offsetMag = index * gapFh
                        val dotX = endX + (data.cos * offsetMag)
                        val dotY = endY + (data.sin * offsetMag)

                        canvas.drawCircle(dotX, dotY, fhRadius, getDotPaint(colorInt))
                    }
                }
            }

            if (showLines) {
                val radioRadius = pointRadius
                val radioGap = radioRadius * 2.0f
                precalculatedRadioAzimuths.forEach { data ->
                    val startX = ptCenter.x.toFloat()
                    val startY = ptCenter.y.toFloat()
                    val endX = ptCenter.x + totalRadiusPx * data.cos
                    val endY = ptCenter.y + totalRadiusPx * data.sin

                    if (data.hasLine) {
                        data.lineOutlinePaint?.let { drawMiniMapAzimuthLine(canvas, startX, startY, endX, endY, it, thicknessScale) }
                        drawMiniMapAzimuthLine(canvas, startX, startY, endX, endY, data.linePaint, thicknessScale)
                    }

                    if (satelliteContrast) {
                        data.dotColors.forEachIndexed { index, colorInt ->
                            val offsetMag = index * radioGap
                            canvas.drawCircle(
                                endX + (data.cos * offsetMag),
                                endY + (data.sin * offsetMag),
                                radioRadius + outlineWidth,
                                getDotOutlinePaint(colorInt)
                            )
                        }
                    }

                    data.dotColors.forEachIndexed { index, colorInt ->
                        val offsetMag = index * radioGap
                        val dotX = endX + (data.cos * offsetMag)
                        val dotY = endY + (data.sin * offsetMag)

                        canvas.drawCircle(dotX, dotY, radioRadius, getDotPaint(colorInt))
                    }
                }
            }
        }
        super.draw(canvas, projection)
        // Sur les supports mutualisés (anneau mobile externe + anneau radio interne),
        // on prolonge le trait radio par-dessus l'anneau externe pour qu'il se raccorde
        // exactement à l'anneau interne sans laisser de vide gris entre les deux.
        if (radioMarkers.isNotEmpty() && siteAntennas.any { OperatorColors.keysFor(it.operateur).isNotEmpty() }) {
            val zoom = mapView.zoomLevelDouble
            if (showAzimuthLines && (precalculatedRadioAzimuths.isNotEmpty() || (AppConfig.showTechnoFH.value && precalculatedFhAzimuths.isNotEmpty()))) {
                projection.toPixels(mPosition, ptCenter)
                val markerScale = ((zoom - 11.0) / 6.5).coerceIn(0.5, 1.0).toFloat()
                val thicknessScale = miniMapAzimuthThicknessScale(zoom)
                val pieRadiusPx = 45f * ((105f * density * markerScale) / 230f)
                val innerEdgePx = pieRadiusPx * 0.78f
                val outerEdgePx = pieRadiusPx * 1.04f
                precalculatedRadioAzimuths.forEach { data ->
                    if (!data.hasLine) return@forEach
                    val sx = ptCenter.x + innerEdgePx * data.cos
                    val sy = ptCenter.y + innerEdgePx * data.sin
                    val ex = ptCenter.x + outerEdgePx * data.cos
                    val ey = ptCenter.y + outerEdgePx * data.sin
                    drawMiniMapAzimuthLine(canvas, sx, sy, ex, ey, data.linePaint, thicknessScale)
                }
                if (AppConfig.showTechnoFH.value && precalculatedFhAzimuths.isNotEmpty()) {
                    precalculatedFhAzimuths.forEach { data ->
                        if (!data.hasLine) return@forEach
                        val sx = ptCenter.x + innerEdgePx * data.cos
                        val sy = ptCenter.y + innerEdgePx * data.sin
                        val ex = ptCenter.x + outerEdgePx * data.cos
                        val ey = ptCenter.y + outerEdgePx * data.sin
                        drawMiniMapAzimuthLine(canvas, sx, sy, ex, ey, data.linePaint, thicknessScale)
                    }
                }
            }
        }
    }

    private fun drawConeEdgeLines(
        canvas: android.graphics.Canvas,
        azimuth: Float,
        startRadiusPx: Float,
        endRadiusPx: Float,
        paint: android.graphics.Paint,
        thicknessScale: Float
    ) {
        listOf(azimuth - 35f, azimuth + 35f).forEach { edgeAzimuth ->
            val edgeRad = Math.toRadians(edgeAzimuth - 90.0)
            val edgeCos = Math.cos(edgeRad).toFloat()
            val edgeSin = Math.sin(edgeRad).toFloat()
            drawMiniMapAzimuthLine(
                canvas,
                ptCenter.x + startRadiusPx * edgeCos,
                ptCenter.y + startRadiusPx * edgeSin,
                ptCenter.x + endRadiusPx * edgeCos,
                ptCenter.y + endRadiusPx * edgeSin,
                paint = paint,
                thicknessScale = thicknessScale
            )
        }
    }

    private fun drawMiniMapAzimuthLine(
        canvas: android.graphics.Canvas,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        paint: android.graphics.Paint,
        thicknessScale: Float
    ) {
        val originalStrokeWidth = paint.strokeWidth
        paint.strokeWidth = originalStrokeWidth * thicknessScale
        canvas.drawLine(startX, startY, endX, endY, paint)
        paint.strokeWidth = originalStrokeWidth
    }

}

// 🚨 LE MÊME CODE QUE MAPSCREEN : DESSINE LE POINT D'EXCLAMATION
fun createHsBadge(context: Context): android.graphics.drawable.BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val size = (32 * density).toInt()
    val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val maskPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#F5F5F5")
        style = android.graphics.Paint.Style.FILL
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, maskPaint)
    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#E53935")
        textSize = 24f * density
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    canvas.drawText("!", size / 2f, size / 2f - (textPaint.ascent() + textPaint.descent()) / 2f, textPaint)
    return android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
}
