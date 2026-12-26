package fr.geotower.ui.screens.changes

import android.content.Context
import android.net.Uri
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import fr.geotower.R
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import fr.geotower.data.api.RetrofitClient
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.db.DatabaseCountry
import fr.geotower.data.db.DatabaseCountryStore
import fr.geotower.data.models.ChangeMapPoint
import fr.geotower.data.models.ChangeType
import fr.geotower.data.models.ChangesWeekItem
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.GeoTowerDropdownMenu
import fr.geotower.ui.components.liquidGlassBackdropSource
import fr.geotower.ui.screens.map.LocationMarkerPainter
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger
import fr.geotower.utils.MapProviderRules
import fr.geotower.utils.MapUtils
import fr.geotower.utils.PersistentMapTileProvider
import fr.geotower.utils.PreferenceStores
import fr.geotower.utils.isNetworkAvailable
import fr.geotower.utils.location.FusedMyLocationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.log2
import org.osmdroid.mapsforge.MapsForgeTileProvider
import org.osmdroid.mapsforge.MapsForgeTileSource
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.util.SimpleRegisterReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.text.SimpleDateFormat
import java.util.Locale

const val CHANGES_MAP_ROUTE = "changes_map"
private const val DEFAULT_CHANGES_MAP_WEB_URL = "https://fraetech.github.io/"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangesMapScreen(
    navController: NavController,
    onOpenSupportDetail: ((String) -> Unit)? = null,
    isSplitScreen: Boolean = false,
    onCloseSplitScreen: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }
    val showScale = remember { prefs.getBoolean("show_map_scale", true) }
    val showAttribution = remember { prefs.getBoolean("show_map_attribution", true) }

    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isSystemDark = isSystemInDarkTheme()
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemDark)
    val bgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.background
    val primaryColorArgb = MaterialTheme.colorScheme.primary.toArgb()

    var weeks by remember { mutableStateOf<List<ChangesWeekItem>>(emptyList()) }
    var selectedWeek by remember { mutableStateOf<ChangesWeekItem?>(null) }
    var allPoints by remember { mutableStateOf<List<ChangeMapPoint>>(emptyList()) }
    var selectedPoint by remember { mutableStateOf<ChangeMapPoint?>(null) }
    var coLocatedPointChoices by remember { mutableStateOf<List<ChangeMapPoint>>(emptyList()) }
    var sheetHeightPx by remember { mutableIntStateOf(0) }
    var mapContainerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density)
    val minVisibleTopPx = statusBarTopPx + with(density) { 104.dp.roundToPx() }

    // Mémorisation de la caméra et du support sélectionné pour restaurer la vue au retour de la fiche
    var savedLat by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    var savedLon by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    var savedZoom by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    var savedSelectedSupportId by rememberSaveable { mutableStateOf<String?>(null) }

    // Restauration du point sélectionné au retour sur la carte quand les points sont prêts
    LaunchedEffect(allPoints, savedSelectedSupportId) {
        val targetId = savedSelectedSupportId
        if (selectedPoint == null && targetId != null && allPoints.isNotEmpty()) {
            val found = allPoints.firstOrNull {
                (it.supportId ?: it.changes.firstOrNull()?.stationId) == targetId
            }
            if (found != null) {
                selectedPoint = found
            }
        }
    }

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showWeekMenu by remember { mutableStateOf(false) }
    var filterState by remember { mutableStateOf(ChangesFilterState()) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    // Filtrage dynamique des points de changement selon les critères sélectionnés
    val filteredPoints = remember(allPoints, filterState) {
        allPoints.filter { ChangesFilterHelper.matches(it, filterState) }
    }

    // Référence vers MapView
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var locationOverlayRef by remember { mutableStateOf<ChangesLocationOverlay?>(null) }
    val folderOverlay = remember { FolderOverlay() }

    val mapProvider by AppConfig.mapProvider
    val ignStyle by AppConfig.ignStyle
    var effectiveProvider by remember { mutableIntStateOf(MapProviderRules.sanitize(AppConfig.mapProvider.intValue)) }
    var mapFiles by remember { mutableStateOf(emptyArray<java.io.File>()) }

    LaunchedEffect(AppConfig.mapProvider.intValue) {
        effectiveProvider = MapProviderRules.sanitize(AppConfig.mapProvider.intValue)
    }

    LaunchedEffect(Unit) {
        val offlineDir = java.io.File(context.getExternalFilesDir(null), "maps")
        val files = offlineDir.listFiles { file -> file.extension == "map" && file.length() > 0L } ?: emptyArray()
        mapFiles = files

        if (!isNetworkAvailable(context) && files.isNotEmpty()) {
            effectiveProvider = 4
        }
    }

    val shouldInvertColors = ((mapProvider == 0 || mapProvider == 1) && ignStyle == 1)
    val lastTilesColorFilterMap = remember { arrayOfNulls<MapView>(1) }
    val lastTilesColorFilterInverted = remember { arrayOfNulls<Boolean>(1) }
    val useMapLibre = fr.geotower.utils.MapEngineConfig.isMapLibre2DActive(effectiveProvider)
    var mapLibreMapRef by remember { mutableStateOf<org.maplibre.android.maps.MapLibreMap?>(null) }
    var mapLibreUserLocation by remember { mutableStateOf<android.location.Location?>(null) }

    fun getTargetTileSource(provider: Int, style: Int): ITileSource {
        return when (provider) {
            1 -> if (style == 2) MapUtils.EsriSource.SATELLITE else MapUtils.OSM_Source
            3 -> TileSourceFactory.OpenTopo
            else -> if (style == 2) MapUtils.IgnSource.SATELLITE else MapUtils.IgnSource.PLAN_IGN
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            locationOverlayRef?.disableMyLocation()
            mapViewRef?.onPause()
            mapViewRef?.onDetach()
            mapViewRef = null
        }
    }

    BackHandler {
        navController.popBackStack()
    }

    // Chargement initial des semaines disponibles
    fun loadWeeks() {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.changesApi.getAvailableWeeks()
                }
                if (response.isSuccessful && response.body() != null) {
                    val loadedWeeks = response.body()!!.weeks
                    weeks = loadedWeeks
                    if (loadedWeeks.isNotEmpty()) {
                        selectedWeek = loadedWeeks.first()
                    } else {
                        errorMessage = context.getString(R.string.changes_map_no_weeks)
                    }
                } else {
                    errorMessage = context.getString(R.string.changes_map_weeks_error, response.code())
                }
            } catch (e: Exception) {
                AppLogger.w("ChangesMap", "Erreur chargement semaines", e)
                errorMessage = if (!isNetworkAvailable(context)) {
                    context.getString(R.string.changes_map_offline_error)
                } else {
                    context.getString(
                        R.string.changes_map_connection_error,
                        e.localizedMessage ?: context.getString(R.string.changes_map_server_unreachable)
                    )
                }
            } finally {
                isLoading = false
            }
        }
    }

    // Chargement des points de la semaine sélectionnée
    LaunchedEffect(selectedWeek?.date, refreshTrigger) {
        val weekDate = selectedWeek?.date ?: return@LaunchedEffect
        isLoading = true
        errorMessage = null
        try {
            val response = withContext(Dispatchers.IO) {
                RetrofitClient.changesApi.getMapChanges(weekDate)
            }
            if (response.isSuccessful && response.body() != null) {
                allPoints = response.body()!!.points
            } else {
                errorMessage = context.getString(R.string.changes_map_load_week_error, response.code())
            }
        } catch (e: Exception) {
            AppLogger.w("ChangesMap", "Erreur chargement points", e)
            errorMessage = if (!isNetworkAvailable(context)) {
                context.getString(R.string.changes_map_offline_error)
            } else {
                context.getString(R.string.changes_map_download_points_error, e.localizedMessage ?: "")
            }
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadWeeks()
    }

    val effectiveZoom = if (!savedZoom.isNaN()) savedZoom else 5.0
    val clusterZoomBucket = (effectiveZoom * 2).toInt()

    // Mise à jour des marqueurs et du clustering sur la carte
    LaunchedEffect(filteredPoints, clusterZoomBucket, filterState, mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect

        withContext(Dispatchers.Default) {
            val clusteredItems = clusterChangePoints(filteredPoints, effectiveZoom, filterState)
            val density = context.resources.displayMetrics.density
            val defaultOp = AppConfig.defaultOperator.value
            val isSatellite = ignStyle == 2
            val clusterStrength = AppConfig.mapClusterStrength.intValue

            val newMarkers = clusteredItems.map { item ->
                val isCluster = item.isSpatialCluster()
                object : Marker(map) {
                    override fun hitTest(event: android.view.MotionEvent, mapView: MapView): Boolean {
                        val pj = mapView.projection ?: return false
                        val screenCoords = android.graphics.Point()
                        pj.toPixels(position, screenCoords)

                        val dx = event.x - screenCoords.x
                        val dy = event.y - screenCoords.y

                        val clickRadius = (if (isCluster) 26f else 22f) * density
                        return (dx * dx + dy * dy) <= (clickRadius * clickRadius)
                    }
                }.apply {
                    position = GeoPoint(item.latitude, item.longitude)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                    if (isCluster) {
                        icon = MapUtils.createClusterIcon(
                            context = context,
                            operators = item.operators,
                            count = item.points.size,
                            defaultOp = defaultOp,
                            satelliteContrast = isSatellite,
                            clusterStrength = clusterStrength
                        )
                        setOnMarkerClickListener { _, m ->
                            val targetPoint = GeoPoint(item.latitude, item.longitude)
                            val targetZoom = (m.zoomLevelDouble + 2.0).coerceAtMost(19.0)
                            m.post {
                                m.controller.stopAnimation(false)
                                m.controller.setZoom(targetZoom)
                                m.controller.setCenter(targetPoint)
                            }
                            true
                        }
                    } else {
                        val pt = item.points.first()
                        val matchingType = pt.primaryChangeType(
                            ChangesFilterHelper.matchingChanges(pt, filterState)
                        )
                        icon = ChangesMarkerPainter.createMarker(
                            context = context,
                            operators = item.operators,
                            changeType = matchingType,
                            satelliteContrast = isSatellite
                        )
                        setOnMarkerClickListener { _, _ ->
                            if (item.points.size > 1) {
                                coLocatedPointChoices = item.points
                                map.controller.animateTo(GeoPoint(item.latitude, item.longitude))
                            } else {
                                sheetHeightPx = 0
                                selectedPoint = pt
                                savedLat = pt.latitude
                                savedLon = pt.longitude
                                savedSelectedSupportId = pt.supportId ?: pt.changes.firstOrNull()?.stationId
                            }
                            true
                        }
                    }
                }
            }

            withContext(Dispatchers.Main) {
                folderOverlay.items.clear()
                newMarkers.forEach { folderOverlay.add(it) }
                map.invalidate()
            }
        }
    }

    // Centre le point sélectionné dans la zone de carte visible au-dessus de la fiche
    LaunchedEffect(selectedPoint, sheetHeightPx, mapViewRef, mapLibreMapRef, useMapLibre) {
        val pt = selectedPoint ?: return@LaunchedEffect
        if (sheetHeightPx <= 0) return@LaunchedEffect
        if (useMapLibre) {
            mapLibreMapRef?.let { map ->
                centerMapLibreAboveSheet(
                    map = map,
                    lat = pt.latitude,
                    lon = pt.longitude,
                    sheetHeightPx = sheetHeightPx,
                    mapHeightPx = mapContainerHeightPx,
                    minScreenY = minVisibleTopPx
                )
            }
        } else {
            mapViewRef?.let { map ->
                centerOsmAboveSheet(
                    map = map,
                    lat = pt.latitude,
                    lon = pt.longitude,
                    sheetHeightPx = sheetHeightPx,
                    minScreenY = minVisibleTopPx
                )
            }
        }
    }

    val mapControlButtonDiameter = sizing.component(54.dp)

    Scaffold(
        containerColor = bgColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onSizeChanged { mapContainerHeightPx = it.height }
        ) {
            val useLiveMapGlass = fr.geotower.ui.components.isLiveLiquidGlassActive(useOneUi = LocalGeoTowerUiStyle.current.useOneUi)
            val changesMapBackdrop = fr.geotower.ui.components.rememberLiquidGlassBackdropState(enabled = useLiveMapGlass)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlassBackdropSource(changesMapBackdrop)
            ) {
            if (useMapLibre) {
                val changesStyleUri = fr.geotower.utils.MapEngineConfig.resolveMapLibreStyleUri(
                    prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE),
                    effectiveProvider = effectiveProvider,
                    ignStyle = ignStyle
                )
                ChangesMapLibreView(
                    initialLat = if (!savedLat.isNaN()) savedLat else 46.5,
                    initialLon = if (!savedLon.isNaN()) savedLon else 2.4,
                    initialOsmZoom = effectiveZoom,
                    styleUri = changesStyleUri,
                    filteredPoints = filteredPoints,
                    filterState = filterState,
                    clusterZoomBucket = clusterZoomBucket,
                    effectiveZoom = effectiveZoom,
                    isSatellite = ignStyle == 2 || changesStyleUri.contains("dark"),
                    primaryColorArgb = primaryColorArgb,
                    useTextureMode = isSplitScreen ||
                        fr.geotower.ui.components.isLiveLiquidGlassActive(useOneUi = LocalGeoTowerUiStyle.current.useOneUi),
                    onMapReady = { mapLibreMapRef = it },
                    onUserLocationChanged = { mapLibreUserLocation = it },
                    onCameraChanged = { lat, lon, osmZoom ->
                        savedLat = lat
                        savedLon = lon
                        savedZoom = osmZoom
                    },
                    onPointSelected = { pt ->
                        sheetHeightPx = 0
                        selectedPoint = pt
                        savedLat = pt.latitude
                        savedLon = pt.longitude
                        savedSelectedSupportId = pt.supportId ?: pt.changes.firstOrNull()?.stationId
                    },
                    onCoLocatedPointsSelected = { choices ->
                        coLocatedPointChoices = choices
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
            // Vue Carte OSMDroid pleine page
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val initialTileSource = getTargetTileSource(effectiveProvider, ignStyle)
                    val initialProvider = if (effectiveProvider != 4) {
                        PersistentMapTileProvider(ctx, initialTileSource)
                    } else null

                    (if (initialProvider != null) MapView(ctx, initialProvider) else MapView(ctx)).apply {
                        if (effectiveProvider != 4) {
                            setTileSource(initialTileSource)
                        } else if (mapFiles.isNotEmpty()) {
                            runCatching {
                                val forgeProvider = MapsForgeTileProvider(
                                    SimpleRegisterReceiver(ctx),
                                    MapsForgeTileSource.createFromFiles(mapFiles),
                                    null
                                )
                                tileProvider = forgeProvider
                            }
                        }
                        overlayManager.tilesOverlay.setColorFilter(if (shouldInvertColors) MapUtils.getInvertFilter() else null)
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        setMultiTouchControls(true)
                        isTilesScaledToDpi = true
                        applyWorldMapBounds()
                        addOnLayoutChangeListener { view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                            val newWidth = right - left
                            val oldWidth = oldRight - oldLeft
                            val newHeight = bottom - top
                            val oldHeight = oldBottom - oldTop
                            if (newWidth != oldWidth || newHeight != oldHeight) {
                                val map = view as? MapView
                                map?.applyWorldMapBounds()
                            }
                        }

                        // Centrage : position sauvegardée prioritaire (retour fiche), sinon vue d'ensemble France
                        val initialLat = if (!savedLat.isNaN()) savedLat else 46.5
                        val initialLon = if (!savedLon.isNaN()) savedLon else 2.4
                        val initialZoom = if (!savedZoom.isNaN()) savedZoom else 5.0

                        controller.setZoom(initialZoom)
                        controller.setCenter(GeoPoint(initialLat, initialLon))

                        addMapListener(object : org.osmdroid.events.MapListener {
                            override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean {
                                mapCenter?.let {
                                    savedLat = it.latitude
                                    savedLon = it.longitude
                                }
                                return false
                            }
                            override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean {
                                savedZoom = event?.zoomLevel ?: zoomLevelDouble
                                return false
                            }
                        })

                        val locOverlay = ChangesLocationOverlay(FusedMyLocationProvider(ctx), this, primaryColorArgb).apply {
                            enableMyLocation()
                        }
                        overlays.add(locOverlay)
                        locationOverlayRef = locOverlay

                        overlays.add(folderOverlay)
                        mapViewRef = this
                    }
                },
                update = { view ->
                    mapViewRef = view
                    var shouldInvalidateMap = false
                    if (effectiveProvider == 4) {
                        if (mapFiles.isNotEmpty()) {
                            if (view.tileProvider !is MapsForgeTileProvider) {
                                runCatching {
                                    val forgeProvider = MapsForgeTileProvider(
                                        SimpleRegisterReceiver(context),
                                        MapsForgeTileSource.createFromFiles(mapFiles),
                                        null
                                    )
                                    view.tileProvider = forgeProvider
                                    shouldInvalidateMap = true
                                }.onFailure {
                                    mapFiles = emptyArray()
                                    effectiveProvider = 1
                                    AppConfig.mapProvider.value = 1
                                    if (view.tileProvider is MapsForgeTileProvider) {
                                        runCatching { (view.tileProvider as? MapsForgeTileProvider)?.detach() }
                                        val newSource = if (ignStyle == 2) MapUtils.EsriSource.SATELLITE else MapUtils.OSM_Source
                                        view.tileProvider = PersistentMapTileProvider(context, newSource)
                                        view.setTileSource(newSource)
                                        shouldInvalidateMap = true
                                    }
                                }
                            }
                        } else {
                            effectiveProvider = 1
                            AppConfig.mapProvider.value = 1
                            if (view.tileProvider is MapsForgeTileProvider) {
                                runCatching { (view.tileProvider as? MapsForgeTileProvider)?.detach() }
                                val newSource = if (ignStyle == 2) MapUtils.EsriSource.SATELLITE else MapUtils.OSM_Source
                                view.tileProvider = PersistentMapTileProvider(context, newSource)
                                view.setTileSource(newSource)
                                shouldInvalidateMap = true
                            }
                        }
                    } else {
                        val newSource = getTargetTileSource(effectiveProvider, ignStyle)
                        if (view.tileProvider is MapsForgeTileProvider) {
                            runCatching { (view.tileProvider as? MapsForgeTileProvider)?.detach() }
                            view.tileProvider = PersistentMapTileProvider(context, newSource)
                            shouldInvalidateMap = true
                        }

                        if (view.tileProvider.tileSource.name() != newSource.name()) {
                            view.setTileSource(newSource)
                            shouldInvalidateMap = true
                        }
                    }

                    if (lastTilesColorFilterMap[0] !== view || lastTilesColorFilterInverted[0] != shouldInvertColors) {
                        view.overlayManager.tilesOverlay.setColorFilter(if (shouldInvertColors) MapUtils.getInvertFilter() else null)
                        lastTilesColorFilterMap[0] = view
                        lastTilesColorFilterInverted[0] = shouldInvertColors
                        shouldInvalidateMap = true
                    }

                    if (shouldInvalidateMap) {
                        view.invalidate()
                    }
                }
            )
            }
            }

            // Barre du haut flottante à 2 rangées :
            // Rangée 1 : [Retour] --- [Changements / Semaine du ...] --- [Actualiser]
            // Rangée 2 : [Filtres] --- [Nb de changements] --- [Calendrier / Semaines]
            val elementHeight = mapControlButtonDiameter
            val uploadBannerBottom = fr.geotower.ui.components.LocalGeoTowerUploadBannerBottom.current
            val headerTopModifier = if (uploadBannerBottom > 0.dp) {
                Modifier.padding(top = uploadBannerBottom + sizing.spacing(16.dp))
            } else {
                Modifier.statusBarsPadding().padding(top = sizing.spacing(4.dp))
            }
            androidx.compose.runtime.CompositionLocalProvider(
                fr.geotower.ui.components.LocalLiquidGlassBackdrop provides changesMapBackdrop
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(headerTopModifier)
                    .padding(horizontal = sizing.spacing(16.dp))
                    .padding(bottom = sizing.spacing(4.dp)),
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp))
            ) {
                // Ligne 1 : [Retour] --- [Changements / Semaine du ...] --- [Actualiser]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallFloatingCircleButton(
                        icon = if (isSplitScreen) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,
                        desc = if (isSplitScreen) "Fermer" else "Retour",
                        size = 54.dp,
                        onClick = {
                            if (isSplitScreen && onCloseSplitScreen != null) {
                                onCloseSplitScreen()
                            } else {
                                navController.popBackStack()
                            }
                        }
                    )

                    fr.geotower.ui.components.LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = sizing.spacing(8.dp))
                            .height(elementHeight),
                        shape = RoundedCornerShape(elementHeight / 2f),
                        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
                        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(4.dp),
                        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                        glassShadowElevation = 6.dp,
                        useLiveBackdrop = true
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = sizing.spacing(8.dp))
                        ) {
                            Text(
                                text = stringResource(R.string.drawer_changes_map),
                                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                            selectedWeek?.let { week ->
                                Text(
                                    text = stringResource(R.string.changes_map_week_of, formatDisplayDate(week.date)),
                                    style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    SmallFloatingCircleButton(
                        icon = Icons.Default.Refresh,
                        desc = stringResource(R.string.common_refresh),
                        size = 54.dp,
                        onClick = {
                            refreshTrigger++
                            loadWeeks()
                        }
                    )
                }

                // Ligne 2 : [Site web] --- [Nb de changements] --- [Semaine]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallFloatingCircleButton(
                        icon = Icons.Default.Public,
                        desc = stringResource(R.string.changes_map_open_site),
                        size = 54.dp,
                        onClick = {
                            val url = RemoteFeatureFlags.changesMapWebUrlOrNull() ?: DEFAULT_CHANGES_MAP_WEB_URL
                            uriHandler.openUri(url)
                        }
                    )

                    val isFiltered = !filterState.isDefault
                    val countPillShape = RoundedCornerShape(elementHeight / 2f)
                    fr.geotower.ui.components.LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = sizing.spacing(8.dp))
                            .height(elementHeight),
                        shape = countPillShape,
                        fallbackColor = if (isFiltered) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = AppConfig.floatingUiAlpha)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha)
                        },
                        fallbackContentColor = if (isFiltered) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(4.dp),
                        fallbackBorder = BorderStroke(
                            1.dp,
                            if (isFiltered) MaterialTheme.colorScheme.primary else AppConfig.floatingUiBorderColor()
                        ),
                        glassShadowElevation = 6.dp,
                        useLiveBackdrop = true
                    ) {
                        Surface(
                            onClick = {
                                if (isFiltered) {
                                    filterState = ChangesFilterState()
                                } else {
                                    showFilterSheet = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(countPillShape),
                            shape = countPillShape,
                            color = Color.Transparent,
                            contentColor = if (isFiltered) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = sizing.spacing(10.dp)),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isFiltered) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.changes_filter_reset),
                                        modifier = Modifier.size(sizing.component(14.dp)),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(sizing.spacing(4.dp)))
                                }
                                val countText = if (!isFiltered) {
                                    val tot = allPoints.size
                                    if (tot > 1) stringResource(R.string.changes_map_count_plural, tot) else stringResource(R.string.changes_map_count_singular, tot)
                                } else {
                                    val f = filteredPoints.size
                                    val tot = allPoints.size
                                    stringResource(R.string.changes_map_count_filtered, f, tot)
                                }
                                Text(
                                    text = countText,
                                    style = sizing.textStyle(MaterialTheme.typography.labelMedium),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isFiltered) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Box {
                        SmallFloatingCircleButton(
                            icon = Icons.Default.CalendarMonth,
                            desc = stringResource(R.string.changes_map_choose_week),
                            size = 54.dp,
                            onClick = { showWeekMenu = true }
                        )
                        GeoTowerDropdownMenu(
                            expanded = showWeekMenu,
                            onDismissRequest = { showWeekMenu = false }
                        ) {
                            weeks.forEach { week ->
                                val isSelected = week.date == selectedWeek?.date
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.changes_map_week_of, formatDisplayDate(week.date)),
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            val ptsCount = week.pointsCount
                                            val ptsCountLabel = if (ptsCount > 1) stringResource(R.string.changes_map_supports_plural, ptsCount) else stringResource(R.string.changes_map_supports_singular, ptsCount)
                                            Text(
                                                text = ptsCountLabel,
                                                fontSize = sizing.text(11.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        selectedWeek = week
                                        showWeekMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Ligne 3 : [Filtres] sous le bouton web
                SmallFloatingCircleButton(
                    icon = Icons.Default.Tune,
                    desc = "Filtres",
                    size = 54.dp,
                    isActive = !filterState.isDefault,
                    badgeCount = if (!filterState.isDefault) filterState.activeCount else null,
                    onClick = { showFilterSheet = true }
                )
            }
            }

            val navRailStartPadding = fr.geotower.ui.components.LocalGeoTowerNavRailStartPadding.current
            val navRailEndPadding = fr.geotower.ui.components.LocalGeoTowerNavRailEndPadding.current
            // Boutons flottants de contrôle de la carte (Zoom en HAUT, Localisation en BAS) identiques à la carte principale
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = sizing.spacing(16.dp) + navRailEndPadding,
                        bottom = fr.geotower.ui.components.geoTowerBottomContentPadding(
                            defaultBottomPadding = sizing.spacing(24.dp),
                            bottomBarExtraPadding = sizing.spacing(12.dp)
                        )
                    ),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    fr.geotower.ui.components.LocalLiquidGlassBackdrop provides changesMapBackdrop
                ) {
                // 1. Segment de zoom (+ / -) identique à la carte principale (en HAUT)
                val zoomControlShape = RoundedCornerShape(mapControlButtonDiameter / 2f)
                fr.geotower.ui.components.LiquidGlassSurface(
                    modifier = Modifier.width(mapControlButtonDiameter),
                    shape = zoomControlShape,
                    fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha),
                    fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
                    fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                    glassShadowElevation = 6.dp,
                    useLiveBackdrop = true
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(zoomControlShape)
                    ) {
                        Surface(
                            onClick = {
                                if (useMapLibre) {
                                    mapLibreMapRef?.let { m ->
                                        m.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.zoomIn())
                                    }
                                } else {
                                    mapViewRef?.controller?.zoomIn()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(mapControlButtonDiameter)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = mapControlButtonDiameter / 2f,
                                        topEnd = mapControlButtonDiameter / 2f,
                                        bottomStart = 10.dp,
                                        bottomEnd = 10.dp
                                    )
                                ),
                            shape = RoundedCornerShape(
                                topStart = mapControlButtonDiameter / 2f,
                                topEnd = mapControlButtonDiameter / 2f,
                                bottomStart = 10.dp,
                                bottomEnd = 10.dp
                            ),
                            color = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.map_zoom_in),
                                    modifier = Modifier.size(sizing.component(26.dp))
                                )
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.width(sizing.component(32.dp)),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                        Surface(
                            onClick = {
                                if (useMapLibre) {
                                    mapLibreMapRef?.let { m ->
                                        m.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.zoomOut())
                                    }
                                } else {
                                    mapViewRef?.controller?.zoomOut()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(mapControlButtonDiameter)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 10.dp,
                                        topEnd = 10.dp,
                                        bottomStart = mapControlButtonDiameter / 2f,
                                        bottomEnd = mapControlButtonDiameter / 2f
                                    )
                                ),
                            shape = RoundedCornerShape(
                                topStart = 10.dp,
                                topEnd = 10.dp,
                                bottomStart = mapControlButtonDiameter / 2f,
                                bottomEnd = mapControlButtonDiameter / 2f
                            ),
                            color = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = stringResource(R.string.map_zoom_out),
                                    modifier = Modifier.size(sizing.component(26.dp))
                                )
                            }
                        }
                    }
                }

                // 2. Bouton de localisation identique à la carte normale (en BAS, fond primaryContainer)
                fr.geotower.ui.components.LiquidGlassSurface(
                    shape = CircleShape,
                    fallbackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = AppConfig.floatingUiAlpha),
                    fallbackContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
                    fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                    glassShadowElevation = 6.dp,
                    useLiveBackdrop = true,
                    modifier = Modifier.size(mapControlButtonDiameter)
                ) {
                    Surface(
                        onClick = {
                            if (useMapLibre) {
                                mapLibreMapRef?.let { m ->
                                    val loc = mapLibreUserLocation
                                    val targetLat: Double
                                    val targetLon: Double
                                    val targetOsmZoom: Double
                                    if (loc != null) {
                                        targetLat = loc.latitude
                                        targetLon = loc.longitude
                                        targetOsmZoom = 14.0
                                    } else {
                                        val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
                                        targetLat = prefs.getFloat("last_map_lat", 46.603354f).toDouble()
                                        targetLon = prefs.getFloat("last_map_lon", 1.888334f).toDouble()
                                        targetOsmZoom = 11.0
                                    }
                                    m.animateCamera(
                                        org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(
                                            org.maplibre.android.geometry.LatLng(targetLat, targetLon),
                                            fr.geotower.utils.MapEngineConfig.osmZoomToMapLibre(targetOsmZoom, context)
                                        )
                                    )
                                }
                            } else {
                                mapViewRef?.let { map ->
                                    val myLoc = locationOverlayRef?.myLocation
                                    if (myLoc != null) {
                                        map.controller.animateTo(myLoc)
                                        map.controller.setZoom(14.0)
                                    } else {
                                        val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
                                        val lat = prefs.getFloat("last_map_lat", 46.603354f).toDouble()
                                        val lon = prefs.getFloat("last_map_lon", 1.888334f).toDouble()
                                        map.controller.animateTo(GeoPoint(lat, lon))
                                        map.controller.setZoom(11.0)
                                    }
                                }
                            }
                        },
                        shape = CircleShape,
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = stringResource(R.string.map_my_location),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(sizing.component(24.dp))
                            )
                        }
                    }
                }
            }
            }

            // Échelle et sources en bas à gauche (identique à MapScreen)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = sizing.spacing(16.dp) + navRailStartPadding,
                        bottom = fr.geotower.ui.components.geoTowerBottomContentPadding(
                            defaultBottomPadding = sizing.spacing(16.dp),
                            bottomBarExtraPadding = sizing.spacing(12.dp)
                        )
                    ),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(fr.geotower.ui.components.GEO_TOWER_MAP_OVERLAY_SPACING))
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    fr.geotower.ui.components.LocalLiquidGlassBackdrop provides changesMapBackdrop
                ) {
                    if (showScale) {
                        fr.geotower.ui.components.GeoTowerMapScaleBar(
                            zoom = if (!savedZoom.isNaN()) savedZoom else 5.0,
                            latitude = if (!savedLat.isNaN()) savedLat else 46.5
                        )
                    }

                    if (showAttribution) {
                        fr.geotower.ui.components.GeoTowerMapAttributionBadge(
                            attributionText = MapUtils.MapAttribution.text(effectiveProvider, ignStyle),
                            attributionUrl = MapUtils.MapAttribution.url(effectiveProvider, ignStyle),
                            showFrenchFlag = effectiveProvider == 0
                        )
                    }
                }
            }

            // Indicateur de chargement
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        fr.geotower.ui.components.LocalLiquidGlassBackdrop provides changesMapBackdrop
                    ) {
                        fr.geotower.ui.components.LiquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                            fallbackShadowElevation = 6.dp,
                            fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                            glassShadowElevation = 6.dp,
                            useLiveBackdrop = true
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = sizing.spacing(20.dp), vertical = sizing.spacing(14.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(sizing.component(24.dp)), strokeWidth = sizing.component(2.5.dp))
                                Spacer(modifier = Modifier.width(sizing.spacing(14.dp)))
                                Text(text = stringResource(R.string.changes_map_loading), fontSize = sizing.text(13.sp), fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            // Message d'erreur éventuel
            if (errorMessage != null && !isLoading) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .statusBarsPadding()
                        .padding(
                            start = sizing.spacing(16.dp),
                            end = sizing.spacing(16.dp),
                            top = sizing.spacing(16.dp),
                            bottom = fr.geotower.ui.components.geoTowerBottomContentPadding(
                                defaultBottomPadding = sizing.spacing(16.dp),
                                bottomBarExtraPadding = sizing.spacing(12.dp)
                            )
                        )
                        .widthIn(max = 420.dp)
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        fr.geotower.ui.components.LocalLiquidGlassBackdrop provides changesMapBackdrop
                    ) {
                        fr.geotower.ui.components.LiquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            fallbackColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.95f),
                            fallbackContentColor = MaterialTheme.colorScheme.onErrorContainer,
                            fallbackShadowElevation = 4.dp,
                            glassShadowElevation = 6.dp,
                            useLiveBackdrop = true
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = errorMessage!!,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                                Button(onClick = { loadWeeks() }) {
                                    Text(stringResource(R.string.appstrings_retry), fontSize = sizing.text(12.sp))
                                }
                            }
                        }
                    }
                }
            }

            // Dialogue de choix du support lorsque plusieurs supports partagent les mêmes coordonnées
            if (coLocatedPointChoices.isNotEmpty()) {
                fr.geotower.ui.components.SupportChoiceDialog(
                    choices = coLocatedPointChoices,
                    supportIdOf = { pt ->
                        pt.supportId ?: pt.changes.firstOrNull()?.stationId.orEmpty()
                    },
                    operatorKeysOf = { pt -> ChangesFilterHelper.matchingOperators(pt, filterState) },
                    detailOf = { pt -> pt.address?.trim()?.takeIf { it.isNotEmpty() } },
                    onSelect = { pt ->
                        coLocatedPointChoices = emptyList()
                        sheetHeightPx = 0
                        selectedPoint = pt
                        savedLat = pt.latitude
                        savedLon = pt.longitude
                        savedSelectedSupportId = pt.supportId ?: pt.changes.firstOrNull()?.stationId
                    },
                    onDismiss = { coLocatedPointChoices = emptyList() }
                )
            }

            // Bottom sheet au clic sur un marker
            selectedPoint?.let { pt ->
                ChangeDetailSheet(
                    point = pt,
                    filterState = filterState,
                    onSheetHeightChanged = { measuredHeight ->
                        if (measuredHeight > 0 && measuredHeight != sheetHeightPx) {
                            sheetHeightPx = measuredHeight
                        }
                    },
                    onDismiss = {
                        selectedPoint = null
                        sheetHeightPx = 0
                        savedSelectedSupportId = null
                        savedLat = pt.latitude
                        savedLon = pt.longitude
                        if (useMapLibre) {
                            mapLibreMapRef?.animateCamera(
                                org.maplibre.android.camera.CameraUpdateFactory.newLatLng(
                                    org.maplibre.android.geometry.LatLng(pt.latitude, pt.longitude)
                                )
                            )
                        } else {
                            mapViewRef?.controller?.animateTo(GeoPoint(pt.latitude, pt.longitude))
                        }
                    },
                    onOpenSupportDetail = { supId ->
                        savedLat = pt.latitude
                        savedLon = pt.longitude
                        mapViewRef?.let { map ->
                            savedZoom = map.zoomLevelDouble
                        }
                        savedSelectedSupportId = supId
                        // La carte des changements affiche uniquement les évolutions ANFR (France) :
                        // si la base Canada est active, basculer sur la base France avant d'ouvrir la fiche.
                        if (DatabaseCountryStore.getActive(context) != DatabaseCountry.FR) {
                            DatabaseCountryStore.setActive(context, DatabaseCountry.FR)
                        }
                        prefs.edit()
                            .putFloat("clicked_lat", pt.latitude.toFloat())
                            .putFloat("clicked_lon", pt.longitude.toFloat())
                            .apply()
                        if (onOpenSupportDetail != null) {
                            onOpenSupportDetail.invoke(supId)
                        } else {
                            navController.navigate("support_detail/${Uri.encode(supId)}")
                        }
                    }
                )
            }

            // Bottom sheet de filtres complets (Technologies, Fréquences, Opérateurs, Actions, Statut)
            if (showFilterSheet) {
                ChangesFilterSheet(
                    currentFilter = filterState,
                    allPoints = allPoints,
                    onApply = { newFilter -> filterState = newFilter },
                    onDismiss = { showFilterSheet = false }
                )
            }
        }
    }
}

/**
 * Bouton de filtre rapide pour les changements : haute lisibilité sur la carte
 * avec fond opaque/givré, bordure nette et badge de comptage.
 */
@Composable
private fun ChangeFilterChipButton(
    selected: Boolean,
    label: String,
    count: Int,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        AppConfig.floatingUiBorderColor()
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = AppConfig.floatingUiShadowElevation(if (selected) 5.dp else 3.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.height(sizing.component(38.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = sizing.spacing(14.dp), vertical = sizing.spacing(6.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp))
        ) {
            Text(
                text = "$label ($count)",
                fontSize = sizing.text(13.sp),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

private fun formatDisplayDate(rawDate: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE)
        val d = parser.parse(rawDate)
        if (d != null) {
            val formatter = SimpleDateFormat("d MMMM yyyy", Locale.FRANCE)
            formatter.format(d)
        } else {
            rawDate
        }
    } catch (_: Exception) {
        rawDate
    }
}

/**
 * Carte d'accès vers la carte des changements depuis l'écran Statistiques.
 */
@Composable
fun ChangesMapEntryCard(
    bgColor: Color,
    onClick: () -> Unit,
    isSelected: Boolean = false
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val shape = if (fr.geotower.utils.AppConfig.useOneUiDesign) RoundedCornerShape(24.dp) else RoundedCornerShape(12.dp)

    Surface(
        onClick = onClick,
        color = bgColor,
        shape = shape,
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sizing.spacing(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.Refresh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(sizing.component(24.dp))
            )
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.drawer_changes_map),
                    style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.changes_map_subtitle),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(sizing.component(16.dp))
                    .rotate(180f)
            )
        }
    }
}

/**
 * Calque de localisation utilisant exactement le même repère (LocationMarkerPainter)
 * que la carte normale : anneau aux couleurs du thème, rond blanc/couleur et flèche de cap.
 */
class ChangesLocationOverlay(
    provider: org.osmdroid.views.overlay.mylocation.IMyLocationProvider,
    private val mapView: MapView,
    primaryColor: Int
) : MyLocationNewOverlay(provider, mapView), SensorEventListener {

    private val pt = android.graphics.Point()
    private val painter = LocationMarkerPainter(
        mapView.context.resources.displayMetrics.density,
        primaryColor
    )

    private val sensorManager = mapView.context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    @Suppress("DEPRECATION")
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ORIENTATION)

    var currentAzimuth: Float = 0f

    override fun enableMyLocation(): Boolean {
        if (AppConfig.hasCompass.value) {
            rotationSensor?.let {
                sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        }
        return super.enableMyLocation()
    }

    override fun disableMyLocation() {
        sensorManager?.unregisterListener(this)
        super.disableMyLocation()
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            val rotationMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientation)
            val az = Math.toDegrees(orientation[0].toDouble()).toFloat()
            currentAzimuth = (az + 360f) % 360f
            mapView.postInvalidate()
        } else if (event.sensor.type == Sensor.TYPE_ORIENTATION) {
            currentAzimuth = (event.values[0] + 360f) % 360f
            mapView.postInvalidate()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun drawMyLocation(
        canvas: android.graphics.Canvas,
        projection: org.osmdroid.views.Projection,
        lastFix: android.location.Location
    ) {
        projection.toPixels(org.osmdroid.util.GeoPoint(lastFix.latitude, lastFix.longitude), pt)
        val hasCompass = AppConfig.hasCompass.value
        val rotation = if (!hasCompass) {
            0f
        } else if (lastFix.hasBearing()) {
            lastFix.bearing
        } else {
            currentAzimuth
        }
        painter.draw(
            canvas = canvas,
            x = pt.x.toFloat(),
            y = pt.y.toFloat(),
            rotationDegrees = rotation,
            showDirection = hasCompass
        )
    }
}

private const val WEB_MERCATOR_WORLD_TILE_SIZE_PX = 256.0

private fun MapView.applyWorldMapBounds() {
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

@Composable
private fun SmallFloatingCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 54.dp,
    isActive: Boolean = false,
    badgeCount: Int? = null,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val buttonSize = sizing.component(size)

    fr.geotower.ui.components.LiquidGlassSurface(
        shape = CircleShape,
        fallbackColor = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = AppConfig.floatingUiAlpha)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = AppConfig.floatingUiAlpha)
        },
        fallbackContentColor = if (isActive) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(4.dp),
        fallbackBorder = BorderStroke(
            1.dp,
            if (isActive) MaterialTheme.colorScheme.primary else AppConfig.floatingUiBorderColor()
        ),
        glassShadowElevation = 6.dp,
        useLiveBackdrop = true,
        modifier = modifier.size(buttonSize)
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color.Transparent,
            contentColor = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = desc,
                    modifier = Modifier.size(sizing.component(24.dp)),
                    tint = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                if (badgeCount != null && badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = sizing.spacing(4.dp), end = sizing.spacing(4.dp))
                            .size(sizing.component(16.dp))
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeCount.toString(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = sizing.text(9.sp),
                            fontWeight = FontWeight.Bold,
                            lineHeight = sizing.text(9.sp)
                        )
                    }
                }
            }
        }
    }
}

internal data class ChangeClusterItem(
    val latitude: Double,
    val longitude: Double,
    val points: List<ChangeMapPoint>,
    val operators: List<String>
) {
    /**
     * Vrai si cet élément agrège plusieurs sites physiques distincts (un vrai cluster spatial)
     * et non plusieurs supports superposés aux mêmes coordonnées.
     */
    fun isSpatialCluster(): Boolean =
        points.size > 1 && points.distinctBy { it.physicalSiteKey() }.size > 1
}

private fun ChangeMapPoint.physicalSiteKey(): String =
    "${Math.round(latitude * 10000.0)}_${Math.round(longitude * 10000.0)}"

private fun centerOsmAboveSheet(
    map: MapView,
    lat: Double,
    lon: Double,
    sheetHeightPx: Int,
    minScreenY: Int
) {
    val targetGeo = GeoPoint(lat, lon)
    val height = map.height
    if (height <= 0 || sheetHeightPx <= 0) {
        map.controller.animateTo(targetGeo)
        return
    }
    val effectiveSheetHeightPx = sheetHeightPx.coerceIn(0, (height * 0.75f).toInt())
    val rawDesiredY = (height - effectiveSheetHeightPx) / 2
    val desiredY = rawDesiredY.coerceAtLeast(minScreenY.coerceAtMost(height / 2))
    val offsetPx = (height / 2 - desiredY).coerceAtLeast(0)
    if (offsetPx <= 0) {
        map.controller.animateTo(targetGeo)
        return
    }
    val pj = map.projection
    val targetScreen = android.graphics.Point()
    pj.toPixels(targetGeo, targetScreen)
    val shiftedCenter = pj.fromPixels(targetScreen.x, targetScreen.y + offsetPx)
    map.controller.animateTo(shiftedCenter)
}

private fun centerMapLibreAboveSheet(
    map: org.maplibre.android.maps.MapLibreMap,
    lat: Double,
    lon: Double,
    sheetHeightPx: Int,
    mapHeightPx: Int,
    minScreenY: Int
) {
    val targetLatLng = org.maplibre.android.geometry.LatLng(lat, lon)
    val height = if (mapHeightPx > 0) mapHeightPx else 0
    if (height <= 0 || sheetHeightPx <= 0) {
        map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLng(targetLatLng))
        return
    }
    val effectiveSheetHeightPx = sheetHeightPx.coerceIn(0, (height * 0.75f).toInt())
    val rawDesiredY = (height - effectiveSheetHeightPx) / 2
    val desiredY = rawDesiredY.coerceAtLeast(minScreenY.coerceAtMost(height / 2))
    val offsetPx = (height / 2 - desiredY).coerceAtLeast(0)
    if (offsetPx <= 0) {
        map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLng(targetLatLng))
        return
    }
    val targetScreen = map.projection.toScreenLocation(targetLatLng)
    val shiftedTarget = map.projection.fromScreenLocation(
        android.graphics.PointF(targetScreen.x, targetScreen.y + offsetPx.toFloat())
    )
    map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLng(shiftedTarget))
}

private class MutableCluster(firstPoint: ChangeMapPoint, firstOperators: List<String>) {
    var count: Int = 1
    var sumLat: Double = firstPoint.latitude
    var sumLon: Double = firstPoint.longitude
    val points: ArrayList<ChangeMapPoint> = ArrayList<ChangeMapPoint>().apply { add(firstPoint) }
    val operators: LinkedHashSet<String> = LinkedHashSet<String>().apply { addAll(firstOperators) }

    val lat: Double get() = sumLat / count
    val lon: Double get() = sumLon / count

    fun add(pt: ChangeMapPoint, ptOperators: List<String>) {
        count++
        sumLat += pt.latitude
        sumLon += pt.longitude
        points.add(pt)
        operators.addAll(ptOperators)
    }

    fun toClusterItem(): ChangeClusterItem = ChangeClusterItem(
        latitude = lat,
        longitude = lon,
        points = points,
        operators = operators.toList()
    )
}

internal fun clusterChangePoints(
    points: List<ChangeMapPoint>,
    zoom: Double,
    filter: ChangesFilterState = ChangesFilterState()
): List<ChangeClusterItem> {
    if (zoom >= 16.5 || points.size <= 1) {
        return points
            .groupBy { it.physicalSiteKey() }
            .values
            .map { group ->
                val distinctGroup = group.distinctBy {
                    it.supportId ?: "${it.latitude}_${it.longitude}_${it.changes.firstOrNull()?.stationId}"
                }
                val first = distinctGroup.first()
                ChangeClusterItem(
                    latitude = first.latitude,
                    longitude = first.longitude,
                    points = distinctGroup,
                    operators = distinctGroup.flatMap { ChangesFilterHelper.matchingOperators(it, filter) }.distinct()
                )
            }
    }

    // Séparation minimale garantie sur l'écran : 60 dp pour éviter tout chevauchement
    val minSpacingDp = 60.0
    val radiusLat = minSpacingDp * 360.0 / (256.0 * (1 shl zoom.toInt().coerceIn(3, 18)))
    val radiusLon = radiusLat / kotlin.math.cos(Math.toRadians(46.5)).coerceAtLeast(0.5)
    val rLatSq = radiusLat * radiusLat
    val rLonSq = radiusLon * radiusLon

    // Grille spatiale pour indexation O(1)
    val grid = LinkedHashMap<Pair<Long, Long>, MutableList<MutableCluster>>()

    for (pt in points) {
        val ptOps = ChangesFilterHelper.matchingOperators(pt, filter)
        val cellX = (pt.longitude / radiusLon).toLong()
        val cellY = (pt.latitude / radiusLat).toLong()

        var bestCluster: MutableCluster? = null
        var bestDistSq = Double.MAX_VALUE

        for (dx in -1L..1L) {
            for (dy in -1L..1L) {
                val list = grid[Pair(cellX + dx, cellY + dy)] ?: continue
                for (cluster in list) {
                    val dLat = pt.latitude - cluster.lat
                    val dLon = pt.longitude - cluster.lon
                    val normDist = (dLat * dLat) / rLatSq + (dLon * dLon) / rLonSq
                    if (normDist <= 1.0 && normDist < bestDistSq) {
                        bestDistSq = normDist
                        bestCluster = cluster
                    }
                }
            }
        }

        if (bestCluster != null) {
            bestCluster.add(pt, ptOps)
        } else {
            val newCluster = MutableCluster(pt, ptOps)
            val list = grid.getOrPut(Pair(cellX, cellY)) { ArrayList(2) }
            list.add(newCluster)
        }
    }

    return grid.values.flatten().map { it.toClusterItem() }
}

private const val CHANGES_MARKERS_SOURCE_ID = "geotower-changes-markers-source"
private const val CHANGES_MARKERS_LAYER_ID = "geotower-changes-markers-layer"
private const val CHANGES_USER_SOURCE_ID = "geotower-changes-user-source"
private const val CHANGES_USER_ARROW_LAYER_ID = "geotower-changes-user-arrow-layer"
private const val CHANGES_USER_ARROW_ICON_ID = "geotower-changes-user-arrow-icon"

@Composable
private fun ChangesMapLibreView(
    initialLat: Double,
    initialLon: Double,
    initialOsmZoom: Double,
    styleUri: String,
    filteredPoints: List<ChangeMapPoint>,
    filterState: ChangesFilterState,
    clusterZoomBucket: Int,
    effectiveZoom: Double,
    isSatellite: Boolean,
    primaryColorArgb: Int,
    useTextureMode: Boolean = false,
    onMapReady: (org.maplibre.android.maps.MapLibreMap) -> Unit,
    onUserLocationChanged: (android.location.Location?) -> Unit,
    onCameraChanged: (lat: Double, lon: Double, osmZoom: Double) -> Unit,
    onPointSelected: (ChangeMapPoint) -> Unit,
    onCoLocatedPointsSelected: (List<ChangeMapPoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    remember {
        org.maplibre.android.MapLibre.getInstance(context)
        true
    }

    val mapView = remember(useTextureMode) {
        val options = org.maplibre.android.maps.MapLibreMapOptions.createFromAttributes(context)
        if (useTextureMode) {
            options.textureMode(true)
        }
        org.maplibre.android.maps.MapView(context, options).apply {
            onCreate(null)
        }
    }

    var mapLibreMapInstance by remember { mutableStateOf<org.maplibre.android.maps.MapLibreMap?>(null) }
    var isStyleLoaded by remember { mutableStateOf(false) }
    var styleGeneration by remember { mutableIntStateOf(0) }
    var currentLoadedStyleUri by remember { mutableStateOf<String?>(null) }
    var itemsLookup by remember { mutableStateOf<Map<String, ChangeClusterItem>>(emptyMap()) }
    var userLocation by remember { mutableStateOf<android.location.Location?>(null) }
    var compassAzimuth by remember { mutableFloatStateOf(0f) }

    val currentFilteredPoints by rememberUpdatedState(filteredPoints)
    val currentFilterState by rememberUpdatedState(filterState)
    val currentEffectiveZoom by rememberUpdatedState(effectiveZoom)
    val currentOnCameraChanged by rememberUpdatedState(onCameraChanged)
    val currentOnPointSelected by rememberUpdatedState(onPointSelected)
    val currentOnCoLocatedPointsSelected by rememberUpdatedState(onCoLocatedPointsSelected)
    val currentOnMapReady by rememberUpdatedState(onMapReady)
    val currentOnUserLocationChanged by rememberUpdatedState(onUserLocationChanged)

    DisposableEffect(context) {
        val provider = FusedMyLocationProvider(context)
        val started = runCatching {
            provider.startLocationProvider { location, _ ->
                userLocation = location
                currentOnUserLocationChanged(location)
            }
        }.getOrDefault(false)
        if (started) {
            provider.lastKnownLocation?.let { loc ->
                userLocation = loc
                currentOnUserLocationChanged(loc)
            }
        }
        onDispose {
            runCatching { provider.stopLocationProvider() }
        }
    }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val listener = object : SensorEventListener {
            private val rotationMatrix = FloatArray(9)
            private val orientation = FloatArray(3)
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    val az = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    compassAzimuth = (az + 360f) % 360f
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sensorManager != null && rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_START -> mapView.onStart()
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> mapView.onResume()
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> mapView.onStop()
                androidx.lifecycle.Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    LaunchedEffect(styleUri, mapLibreMapInstance) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        if (currentLoadedStyleUri == styleUri && isStyleLoaded) return@LaunchedEffect
        isStyleLoaded = false
        currentLoadedStyleUri = styleUri
        map.setStyle(fr.geotower.utils.MapEngineConfig.buildStyleBuilder(styleUri)) { style ->
            style.getLayer("building-3d")?.setProperties(
                org.maplibre.android.style.layers.PropertyFactory.visibility(
                    org.maplibre.android.style.layers.Property.NONE
                )
            )
            style.addSource(org.maplibre.android.style.sources.GeoJsonSource(CHANGES_MARKERS_SOURCE_ID))
            style.addLayer(
                org.maplibre.android.style.layers.SymbolLayer(CHANGES_MARKERS_LAYER_ID, CHANGES_MARKERS_SOURCE_ID).apply {
                    setProperties(
                        org.maplibre.android.style.layers.PropertyFactory.iconImage(
                            org.maplibre.android.style.expressions.Expression.get("icon")
                        ),
                        org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap(true),
                        org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement(true),
                        org.maplibre.android.style.layers.PropertyFactory.iconAnchor(
                            org.maplibre.android.style.layers.Property.ICON_ANCHOR_CENTER
                        )
                    )
                }
            )
            val density = context.resources.displayMetrics.density
            val arrowBitmap = fr.geotower.ui.screens.map.createCustomLocationMarkerBitmap(
                density = density,
                primaryColorInt = primaryColorArgb,
                showDirection = AppConfig.hasCompass.value
            )
            style.addImage(CHANGES_USER_ARROW_ICON_ID, arrowBitmap)
            style.addSource(org.maplibre.android.style.sources.GeoJsonSource(CHANGES_USER_SOURCE_ID))
            style.addLayer(
                org.maplibre.android.style.layers.SymbolLayer(CHANGES_USER_ARROW_LAYER_ID, CHANGES_USER_SOURCE_ID).apply {
                    setProperties(
                        org.maplibre.android.style.layers.PropertyFactory.iconImage(CHANGES_USER_ARROW_ICON_ID),
                        org.maplibre.android.style.layers.PropertyFactory.iconRotate(
                            org.maplibre.android.style.expressions.Expression.get("bearing")
                        ),
                        org.maplibre.android.style.layers.PropertyFactory.iconPitchAlignment(
                            org.maplibre.android.style.layers.Property.ICON_PITCH_ALIGNMENT_MAP
                        ),
                        org.maplibre.android.style.layers.PropertyFactory.iconRotationAlignment(
                            org.maplibre.android.style.layers.Property.ICON_ROTATION_ALIGNMENT_MAP
                        ),
                        org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap(true),
                        org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement(true),
                        org.maplibre.android.style.layers.PropertyFactory.iconSize(1.0f)
                    )
                }
            )
            isStyleLoaded = true
            styleGeneration++
        }
    }

    LaunchedEffect(userLocation, compassAzimuth, isStyleLoaded, styleGeneration, mapLibreMapInstance) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect
        val source = style.getSourceAs<org.maplibre.android.style.sources.GeoJsonSource>(CHANGES_USER_SOURCE_ID)
            ?: return@LaunchedEffect
        val loc = userLocation
        if (loc != null) {
            val heading = if (loc.hasBearing()) loc.bearing else compassAzimuth
            val feat = org.maplibre.geojson.Feature.fromGeometry(
                org.maplibre.geojson.Point.fromLngLat(loc.longitude, loc.latitude)
            ).apply {
                addNumberProperty("bearing", heading)
            }
            source.setGeoJson(org.maplibre.geojson.FeatureCollection.fromFeatures(listOf(feat)))
        } else {
            source.setGeoJson(org.maplibre.geojson.FeatureCollection.fromFeatures(emptyList()))
        }
    }

    LaunchedEffect(filteredPoints, filterState, clusterZoomBucket, isSatellite, isStyleLoaded, styleGeneration, mapLibreMapInstance) {
        val map = mapLibreMapInstance ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!isStyleLoaded) return@LaunchedEffect

        val defaultOp = AppConfig.defaultOperator.value
        val clusterStrength = AppConfig.mapClusterStrength.intValue
        val zoomForCluster = currentEffectiveZoom
        val activeFilter = currentFilterState

        val (collection, imagesToAdd, lookup) = withContext(Dispatchers.Default) {
            val clusteredItems = clusterChangePoints(currentFilteredPoints, zoomForCluster, activeFilter)
            val features = ArrayList<org.maplibre.geojson.Feature>(clusteredItems.size)
            val images = HashMap<String, android.graphics.Bitmap>()
            val mapLookup = HashMap<String, ChangeClusterItem>(clusteredItems.size)

            clusteredItems.forEachIndexed { index, item ->
                val isCluster = item.isSpatialCluster()
                val itemId = if (isCluster) {
                    "c_${index}_${item.points.size}"
                } else {
                    val pt = item.points.first()
                    "p_${pt.supportId ?: index}_${pt.latitude}_${pt.longitude}_${item.points.size}"
                }
                val iconKey = if (isCluster) {
                    "chg_cluster_${item.points.size}_${item.operators.joinToString("_")}_${defaultOp}_${isSatellite}_${clusterStrength}"
                } else {
                    val pt = item.points.first()
                    val ops = item.operators
                    val type = pt.primaryChangeType(
                        ChangesFilterHelper.matchingChanges(pt, activeFilter)
                    )
                    "chg_pt_${ops.joinToString("_")}_${type.name}_${isSatellite}"
                }

                if (!images.containsKey(iconKey)) {
                    val bmp = if (isCluster) {
                        MapUtils.createClusterIcon(
                            context = context,
                            operators = item.operators,
                            count = item.points.size,
                            defaultOp = defaultOp,
                            satelliteContrast = isSatellite,
                            clusterStrength = clusterStrength
                        )
                    } else {
                        val pt = item.points.first()
                        val type = pt.primaryChangeType(
                            ChangesFilterHelper.matchingChanges(pt, activeFilter)
                        )
                        ChangesMarkerPainter.createMarker(
                            context = context,
                            operators = item.operators,
                            changeType = type,
                            satelliteContrast = isSatellite
                        )
                    }
                    (bmp as? android.graphics.drawable.BitmapDrawable)?.bitmap?.let {
                        images[iconKey] = it
                    }
                }

                val feat = org.maplibre.geojson.Feature.fromGeometry(
                    org.maplibre.geojson.Point.fromLngLat(item.longitude, item.latitude)
                ).apply {
                    addStringProperty("icon", iconKey)
                    addStringProperty("itemId", itemId)
                    addBooleanProperty("isCluster", isCluster)
                }
                features.add(feat)
                mapLookup[itemId] = item
            }

            Triple(org.maplibre.geojson.FeatureCollection.fromFeatures(features), images, mapLookup)
        }

        imagesToAdd.forEach { (id, bmp) ->
            if (style.getImage(id) == null) {
                style.addImage(id, bmp)
            }
        }
        itemsLookup = lookup
        style.getSourceAs<org.maplibre.android.style.sources.GeoJsonSource>(CHANGES_MARKERS_SOURCE_ID)
            ?.setGeoJson(collection)
    }

    AndroidView(
        modifier = modifier,
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    mapLibreMapInstance = map
                    map.uiSettings.isLogoEnabled = false
                    map.uiSettings.isAttributionEnabled = false
                    map.uiSettings.isCompassEnabled = false
                    map.uiSettings.isTiltGesturesEnabled = false
                    map.uiSettings.isRotateGesturesEnabled = false
                    map.cameraPosition = org.maplibre.android.camera.CameraPosition.Builder()
                        .target(org.maplibre.android.geometry.LatLng(initialLat, initialLon))
                        .zoom(fr.geotower.utils.MapEngineConfig.osmZoomToMapLibre(initialOsmZoom, context))
                        .build()

                    map.addOnMapClickListener { latLng ->
                        val screenPoint = map.projection.toScreenLocation(latLng)
                        val hitRadiusPx = 26f * context.resources.displayMetrics.density
                        val hitRect = android.graphics.RectF(
                            screenPoint.x - hitRadiusPx,
                            screenPoint.y - hitRadiusPx,
                            screenPoint.x + hitRadiusPx,
                            screenPoint.y + hitRadiusPx
                        )
                        val rendered = map.queryRenderedFeatures(hitRect, CHANGES_MARKERS_LAYER_ID)
                        if (rendered.isEmpty()) return@addOnMapClickListener false
                        val maxHitSq = hitRadiusPx * hitRadiusPx
                        val feat = rendered
                            .mapNotNull { candidate ->
                                val geom = candidate.geometry() as? org.maplibre.geojson.Point ?: return@mapNotNull null
                                val pt = map.projection.toScreenLocation(
                                    org.maplibre.android.geometry.LatLng(geom.latitude(), geom.longitude())
                                )
                                val dx = pt.x - screenPoint.x
                                val dy = pt.y - screenPoint.y
                                val distSq = dx * dx + dy * dy
                                if (distSq <= maxHitSq) candidate to distSq else null
                            }
                            .minByOrNull { it.second }
                            ?.first ?: return@addOnMapClickListener false

                        val itemId = feat.getStringProperty("itemId") ?: return@addOnMapClickListener false
                        val item = itemsLookup[itemId] ?: return@addOnMapClickListener false
                        if (item.isSpatialCluster()) {
                            val targetOsmZoom = (fr.geotower.utils.MapEngineConfig.mapLibreZoomToOsm(map.cameraPosition.zoom, context) + 2.0)
                                .coerceAtMost(19.0)
                            map.animateCamera(
                                org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(
                                    org.maplibre.android.geometry.LatLng(item.latitude, item.longitude),
                                    fr.geotower.utils.MapEngineConfig.osmZoomToMapLibre(targetOsmZoom, context)
                                )
                            )
                        } else if (item.points.size > 1) {
                            currentOnCoLocatedPointsSelected(item.points)
                            map.animateCamera(
                                org.maplibre.android.camera.CameraUpdateFactory.newLatLng(
                                    org.maplibre.android.geometry.LatLng(item.latitude, item.longitude)
                                )
                            )
                        } else {
                            val pt = item.points.first()
                            currentOnPointSelected(pt)
                        }
                        true
                    }

                    map.addOnCameraIdleListener {
                        val cam = map.cameraPosition
                        val target = cam.target ?: return@addOnCameraIdleListener
                        currentOnCameraChanged(
                            target.latitude,
                            target.longitude,
                            fr.geotower.utils.MapEngineConfig.mapLibreZoomToOsm(cam.zoom, context)
                        )
                    }

                    currentOnMapReady(map)
                }
            }
        }
    )
}
