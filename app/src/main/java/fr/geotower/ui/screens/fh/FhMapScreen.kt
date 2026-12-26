package fr.geotower.ui.screens.fh

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import fr.geotower.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import fr.geotower.data.AnfrRepository
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.ui.components.MapScaleAndAttribution
import fr.geotower.ui.components.liquidGlassBackdropSource
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.ui.screens.changes.ChangesLocationOverlay
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapProviderRules
import fr.geotower.utils.MapUtils
import fr.geotower.utils.PersistentMapTileProvider
import fr.geotower.utils.PreferenceStores
import fr.geotower.utils.isNetworkAvailable
import fr.geotower.utils.location.FusedMyLocationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.mapsforge.MapsForgeTileProvider
import org.osmdroid.mapsforge.MapsForgeTileSource
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.util.SimpleRegisterReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import java.io.File
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.log2
import kotlin.math.roundToInt

const val FH_MAP_ROUTE = "fh_map"
private const val PREF_FH_EXCLUDED_OPERATORS = "fh_map_excluded_operators"
private const val DEFAULT_CARTE_FH_WEB_URL = "https://julierose23.github.io/Carte-FH/"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FhMapScreen(
    navController: NavController,
    repository: AnfrRepository
) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val uriHandler = LocalUriHandler.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val scope = rememberCoroutineScope()
    val safeBackNavigation = rememberSafeBackNavigation(navController)
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }
    val showScale = remember { prefs.getBoolean("show_map_scale", true) }
    val showAttribution = remember { prefs.getBoolean("show_map_attribution", true) }

    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isSystemDark = isSystemInDarkTheme()
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemDark)
    val bgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.background
    val primaryColorArgb = MaterialTheme.colorScheme.primary.toArgb()

    BackHandler {
        safeBackNavigation.navigateBack()
    }

    var savedLat by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    var savedLon by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    var savedZoom by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    val scaleZoomState = remember { mutableDoubleStateOf(if (!savedZoom.isNaN()) savedZoom else 6.0) }
    val scaleLatState = remember { mutableDoubleStateOf(if (!savedLat.isNaN()) savedLat else 46.6) }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var locationOverlayRef by remember { mutableStateOf<ChangesLocationOverlay?>(null) }
    val fhOverlay = remember(context) { FhLinksCanvasOverlay(context) }

    var preparedLinks by remember { mutableStateOf<List<FhPreparedLink>>(emptyList()) }
    var operatorBuckets by remember { mutableStateOf<List<FhOperatorBucket>>(emptyList()) }
    var excludedOperatorIds by remember {
        mutableStateOf(prefs.getStringSet(PREF_FH_EXCLUDED_OPERATORS, emptySet()).orEmpty().toSet())
    }
    var selectedLink by remember { mutableStateOf<FhPreparedLink?>(null) }
    var showOperatorSheet by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isViewportScoped by remember { mutableStateOf(false) }
    var hasFhTable by remember { mutableStateOf(true) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var viewportVersion by remember { mutableIntStateOf(0) }
    val lastFetchedViewport = remember { doubleArrayOf(Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN) }
    val mapLibreViewport = remember { doubleArrayOf(Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN) }
    var mapLibreViewportTick by remember { mutableIntStateOf(0) }
    val mapProvider by AppConfig.mapProvider
    val ignStyle by AppConfig.ignStyle
    var effectiveProvider by remember { mutableIntStateOf(MapProviderRules.sanitize(AppConfig.mapProvider.intValue)) }
    val useMapLibre = fr.geotower.utils.MapEngineConfig.isMapLibre2DActive(effectiveProvider)
    var selectedDistanceFilter by remember { mutableStateOf(FhDistanceFilter.ALL) }
    var showExportDialog by remember { mutableStateOf(false) }

    fun updateExcludedOperators(next: Set<String>) {
        excludedOperatorIds = next
        prefs.edit().putStringSet(PREF_FH_EXCLUDED_OPERATORS, next).apply()
    }

    val filteredLinks = remember(preparedLinks, excludedOperatorIds, selectedDistanceFilter) {
        preparedLinks.filter { prepared ->
            (excludedOperatorIds.isEmpty() || prepared.operatorId !in excludedOperatorIds) &&
                selectedDistanceFilter.matches(prepared.link.distanceM)
        }
    }

    LaunchedEffect(fhOverlay) {
        fhOverlay.onLinkClick = { tapped ->
            selectedLink = tapped
        }
    }

    LaunchedEffect(filteredLinks, selectedLink) {
        fhOverlay.setLinks(filteredLinks)
        fhOverlay.setSelectedLink(selectedLink)
        mapViewRef?.invalidate()
    }

    LaunchedEffect(refreshTrigger) {
        isLoading = true
        errorMessage = null
        try {
            val map = mapViewRef
            val bbox = map?.boundingBox
            val north = bbox?.latNorth ?: 51.5
            val east = bbox?.lonEast ?: 9.8
            val south = bbox?.latSouth ?: 41.0
            val west = bbox?.lonWest ?: -5.5
            val zoom = map?.zoomLevelDouble ?: 6.0
            val result = withContext(Dispatchers.IO) {
                repository.getAllFhLinksForMap(
                    latNorth = north,
                    lonEast = east,
                    latSouth = south,
                    lonWest = west
                )
            }
            val prepared = withContext(Dispatchers.Default) {
                FhOperatorResolver.prepare(result.links)
            }
            val buckets = withContext(Dispatchers.Default) {
                FhOperatorResolver.buildBuckets(prepared)
            }
            lastFetchedViewport[0] = north
            lastFetchedViewport[1] = east
            lastFetchedViewport[2] = south
            lastFetchedViewport[3] = west
            lastFetchedViewport[4] = zoom
            preparedLinks = prepared
            operatorBuckets = buckets
            isViewportScoped = result.isViewportScoped
            hasFhTable = result.hasFhTable
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: resources.getString(R.string.appstrings_error)
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(viewportVersion, isViewportScoped) {
        if (!isViewportScoped || viewportVersion == 0) return@LaunchedEffect
        delay(350L)
        val north: Double
        val east: Double
        val south: Double
        val west: Double
        val zoom: Double
        if (useMapLibre) {
            if (mapLibreViewport[0].isNaN()) return@LaunchedEffect
            north = mapLibreViewport[0]
            east = mapLibreViewport[1]
            south = mapLibreViewport[2]
            west = mapLibreViewport[3]
            zoom = mapLibreViewport[4]
        } else {
            val map = mapViewRef ?: return@LaunchedEffect
            val bbox = map.boundingBox
            north = bbox.latNorth
            east = bbox.lonEast
            south = bbox.latSouth
            west = bbox.lonWest
            zoom = map.zoomLevelDouble
        }
        isLoading = true
        errorMessage = null
        try {
            val result = withContext(Dispatchers.IO) {
                repository.getAllFhLinksForMap(
                    latNorth = north,
                    lonEast = east,
                    latSouth = south,
                    lonWest = west
                )
            }
            val prepared = withContext(Dispatchers.Default) {
                FhOperatorResolver.prepare(result.links)
            }
            val buckets = withContext(Dispatchers.Default) {
                FhOperatorResolver.buildBuckets(prepared)
            }
            lastFetchedViewport[0] = north
            lastFetchedViewport[1] = east
            lastFetchedViewport[2] = south
            lastFetchedViewport[3] = west
            lastFetchedViewport[4] = zoom
            preparedLinks = prepared
            operatorBuckets = buckets
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMessage = e.localizedMessage ?: resources.getString(R.string.appstrings_error)
        } finally {
            isLoading = false
        }
    }

    var mapFiles by remember { mutableStateOf(emptyArray<File>()) }

    LaunchedEffect(AppConfig.mapProvider.intValue) {
        effectiveProvider = MapProviderRules.sanitize(AppConfig.mapProvider.intValue)
    }

    LaunchedEffect(Unit) {
        val offlineDir = File(context.getExternalFilesDir(null), "maps")
        val files = offlineDir.listFiles { file -> file.extension == "map" && file.length() > 0L } ?: emptyArray()
        mapFiles = files
        if (!isNetworkAvailable(context) && files.isNotEmpty()) {
            effectiveProvider = 4
        }
    }

    val shouldInvertColors = ((mapProvider == 0 || mapProvider == 1) && ignStyle == 1)
    val lastTilesColorFilterMap = remember { arrayOfNulls<MapView>(1) }
    val lastTilesColorFilterInverted = remember { arrayOfNulls<Boolean>(1) }
    var fhMapLat by remember { mutableDoubleStateOf(if (!savedLat.isNaN()) savedLat else 46.6) }
    var fhMapLon by remember { mutableDoubleStateOf(if (!savedLon.isNaN()) savedLon else 2.4) }
    var fhMapOsmZoom by remember { mutableDoubleStateOf(if (!savedZoom.isNaN()) savedZoom else 6.0) }
    var fhMapRecenterTrigger by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    var fhMapUserLocation by remember { mutableStateOf<android.location.Location?>(null) }

    DisposableEffect(useMapLibre, context) {
        if (!useMapLibre) return@DisposableEffect onDispose {}
        val hasLoc = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        if (!hasLoc) return@DisposableEffect onDispose {}
        val provider = FusedMyLocationProvider(context)
        val started = runCatching {
            provider.startLocationProvider { location, _ ->
                fhMapUserLocation = location
            }
        }.getOrDefault(false)
        if (started) {
            fhMapUserLocation = provider.lastKnownLocation
        }
        onDispose {
            runCatching { provider.stopLocationProvider() }
        }
    }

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
            mapViewRef?.let { mv ->
                runCatching {
                    if (mv.tileProvider is MapsForgeTileProvider) {
                        (mv.tileProvider as? MapsForgeTileProvider)?.detach()
                    }
                    mv.onDetach()
                }
            }
        }
    }

    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    val activeOperatorCount = remember(operatorBuckets, excludedOperatorIds) {
        operatorBuckets.count { it.id !in excludedOperatorIds }
    }

    Scaffold(
        containerColor = bgColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            val useLiveFhGlass = fr.geotower.ui.components.isLiveLiquidGlassActive(useOneUi = LocalGeoTowerUiStyle.current.useOneUi)
            val fhMapBackdrop = fr.geotower.ui.components.rememberLiquidGlassBackdropState(enabled = useLiveFhGlass)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlassBackdropSource(fhMapBackdrop)
            ) {
            if (useMapLibre) {
                val fhStyleUri = fr.geotower.utils.MapEngineConfig.resolveMapLibreStyleUri(
                    prefs = prefs,
                    effectiveProvider = effectiveProvider,
                    ignStyle = ignStyle
                )
                val mappedFhLinks = remember(
                    filteredLinks,
                    mapLibreViewportTick
                ) {
                    val hasBox = !mapLibreViewport[0].isNaN()
                    val visible = if (hasBox) {
                        val n = mapLibreViewport[0]
                        val e = mapLibreViewport[1]
                        val s = mapLibreViewport[2]
                        val w = mapLibreViewport[3]
                        filteredLinks.asSequence()
                            .map { it.link }
                            .filter { link ->
                                (link.latA in s..n && link.lonA in w..e) ||
                                    (link.latB in s..n && link.lonB in w..e)
                            }
                            .take(5000)
                            .toList()
                    } else {
                        filteredLinks.asSequence().map { it.link }.take(5000).toList()
                    }
                    visible
                }
                fr.geotower.ui.screens.map.MapLibreMapView(
                    centerLat = fhMapLat,
                    centerLon = fhMapLon,
                    zoom = fr.geotower.utils.MapEngineConfig.osmZoomToMapLibre(fhMapOsmZoom, context),
                    bearing = 0f,
                    userLatitude = fhMapUserLocation?.latitude,
                    userLongitude = fhMapUserLocation?.longitude,
                    userHeading = 0f,
                    primaryColorInt = primaryColorArgb,
                    antennas = emptyList(),
                    sitesHs = emptyList(),
                    clusterStrength = AppConfig.mapClusterStrength.intValue,
                    satelliteMarkerContrast = ignStyle == 2 || fhStyleUri.contains("dark"),
                    fhLinks = mappedFhLinks,
                    recenterTrigger = fhMapRecenterTrigger,
                    styleUri = fhStyleUri,
                    rotationEnabled = false,
                    isFlat2D = true,
                    alwaysShowFhLinks = true,
                    onFhLinkClick = { clicked ->
                        selectedLink = filteredLinks.firstOrNull { it.link == clicked }
                    },
                    onCameraChange = { lat, lon, zoom, _ ->
                        val osmZoom = fr.geotower.utils.MapEngineConfig.mapLibreZoomToOsm(zoom, context)
                        fhMapLat = lat
                        fhMapLon = lon
                        fhMapOsmZoom = osmZoom
                        savedLat = lat
                        savedLon = lon
                        savedZoom = osmZoom
                        scaleLatState.doubleValue = lat
                        if (kotlin.math.abs(osmZoom - scaleZoomState.doubleValue) >= 0.05) {
                            scaleZoomState.doubleValue = osmZoom
                        }
                    },
                    onViewportChanged = { zoom, north, east, south, west ->
                        mapLibreViewport[0] = north
                        mapLibreViewport[1] = east
                        mapLibreViewport[2] = south
                        mapLibreViewport[3] = west
                        mapLibreViewport[4] = zoom
                        mapLibreViewportTick++
                        if (isViewportScoped) {
                            val prevN = lastFetchedViewport[0]
                            val prevE = lastFetchedViewport[1]
                            val prevS = lastFetchedViewport[2]
                            val prevW = lastFetchedViewport[3]
                            val prevZ = lastFetchedViewport[4]
                            if (prevN.isNaN()) {
                                viewportVersion++
                            } else {
                                val latSpan = kotlin.math.abs(prevN - prevS).coerceAtLeast(1e-4)
                                val lonSpan = kotlin.math.abs(prevE - prevW).coerceAtLeast(1e-4)
                                val movedEnough =
                                    kotlin.math.abs(north - prevN) > latSpan * 0.03 ||
                                    kotlin.math.abs(south - prevS) > latSpan * 0.03 ||
                                    kotlin.math.abs(east - prevE) > lonSpan * 0.03 ||
                                    kotlin.math.abs(west - prevW) > lonSpan * 0.03 ||
                                    kotlin.math.abs(zoom - prevZ) > 0.15
                                if (movedEnough) {
                                    viewportVersion++
                                }
                            }
                        }
                    },
                    onSiteClick = {},
                    modifier = Modifier.fillMaxSize()
                )
            } else {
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
                                tileProvider = MapsForgeTileProvider(
                                    SimpleRegisterReceiver(ctx),
                                    MapsForgeTileSource.createFromFiles(mapFiles),
                                    null
                                )
                            }
                        }
                        overlayManager.tilesOverlay.setColorFilter(
                            if (shouldInvertColors) MapUtils.getInvertFilter() else null
                        )
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        setMultiTouchControls(true)
                        isTilesScaledToDpi = true
                        applyWorldMapBounds()
                        addOnLayoutChangeListener { view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
                            if ((right - left) != (oldRight - oldLeft) || (bottom - top) != (oldBottom - oldTop)) {
                                (view as? MapView)?.applyWorldMapBounds()
                            }
                        }

                        val initialLat = if (!savedLat.isNaN()) savedLat else 46.6
                        val initialLon = if (!savedLon.isNaN()) savedLon else 2.4
                        val initialZoom = if (!savedZoom.isNaN()) savedZoom else 6.0
                        controller.setZoom(initialZoom)
                        controller.setCenter(GeoPoint(initialLat, initialLon))

                        fun notifyViewportChangedIfNeeded() {
                            if (!isViewportScoped) return
                            val bbox = boundingBox ?: return
                            val prevN = lastFetchedViewport[0]
                            val prevE = lastFetchedViewport[1]
                            val prevS = lastFetchedViewport[2]
                            val prevW = lastFetchedViewport[3]
                            val prevZ = lastFetchedViewport[4]
                            if (prevN.isNaN()) {
                                viewportVersion++
                                return
                            }
                            val latSpan = kotlin.math.abs(prevN - prevS).coerceAtLeast(1e-4)
                            val lonSpan = kotlin.math.abs(prevE - prevW).coerceAtLeast(1e-4)
                            val movedEnough =
                                kotlin.math.abs(bbox.latNorth - prevN) > latSpan * 0.03 ||
                                kotlin.math.abs(bbox.latSouth - prevS) > latSpan * 0.03 ||
                                kotlin.math.abs(bbox.lonEast - prevE) > lonSpan * 0.03 ||
                                kotlin.math.abs(bbox.lonWest - prevW) > lonSpan * 0.03 ||
                                kotlin.math.abs(zoomLevelDouble - prevZ) > 0.15
                            if (movedEnough) {
                                viewportVersion++
                            }
                        }

                        addMapListener(object : MapListener {
                            override fun onScroll(event: ScrollEvent?): Boolean {
                                mapCenter?.let {
                                    savedLat = it.latitude
                                    savedLon = it.longitude
                                    if (kotlin.math.abs(it.latitude - scaleLatState.doubleValue) >= 0.25) {
                                        scaleLatState.doubleValue = it.latitude
                                    }
                                }
                                notifyViewportChangedIfNeeded()
                                return false
                            }

                            override fun onZoom(event: ZoomEvent?): Boolean {
                                val z = event?.zoomLevel ?: zoomLevelDouble
                                savedZoom = z
                                if (kotlin.math.abs(z - scaleZoomState.doubleValue) >= 0.05) {
                                    scaleZoomState.doubleValue = z
                                }
                                notifyViewportChangedIfNeeded()
                                return false
                            }
                        })

                        val locOverlay = ChangesLocationOverlay(
                            FusedMyLocationProvider(ctx),
                            this,
                            primaryColorArgb
                        ).apply {
                            val hasLoc = ContextCompat.checkSelfPermission(
                                ctx,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED ||
                                ContextCompat.checkSelfPermission(
                                    ctx,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                            if (hasLoc) {
                                enableMyLocation()
                            }
                        }
                        overlays.add(fhOverlay)
                        overlays.add(locOverlay)
                        locationOverlayRef = locOverlay
                        mapViewRef = this
                    }
                },
                update = { view ->
                    mapViewRef = view
                    var shouldInvalidateMap = false
                    if (effectiveProvider == 4 && mapFiles.isNotEmpty()) {
                        if (view.tileProvider !is MapsForgeTileProvider) {
                            runCatching {
                                view.tileProvider = MapsForgeTileProvider(
                                    SimpleRegisterReceiver(context),
                                    MapsForgeTileSource.createFromFiles(mapFiles),
                                    null
                                )
                                shouldInvalidateMap = true
                            }
                        }
                    } else {
                        val targetSource = getTargetTileSource(effectiveProvider, ignStyle)
                        if (view.tileProvider is MapsForgeTileProvider) {
                            runCatching { (view.tileProvider as? MapsForgeTileProvider)?.detach() }
                            view.tileProvider = PersistentMapTileProvider(context, targetSource)
                            view.setTileSource(targetSource)
                            shouldInvalidateMap = true
                        } else if (view.tileProvider.tileSource.name() != targetSource.name()) {
                            view.setTileSource(targetSource)
                            shouldInvalidateMap = true
                        }
                    }

                    if (lastTilesColorFilterMap[0] !== view || lastTilesColorFilterInverted[0] != shouldInvertColors) {
                        view.overlayManager.tilesOverlay.setColorFilter(
                            if (shouldInvertColors) MapUtils.getInvertFilter() else null
                        )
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

            // En-tête + barre rapide des opérateurs FH
            val uploadBannerBottom = fr.geotower.ui.components.LocalGeoTowerUploadBannerBottom.current
            val headerTopModifier = if (uploadBannerBottom > 0.dp) {
                Modifier.padding(top = uploadBannerBottom + sizing.spacing(12.dp))
            } else {
                Modifier.statusBarsPadding().padding(top = sizing.spacing(8.dp))
            }
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .then(headerTopModifier)
                    .padding(horizontal = sizing.spacing(12.dp))
                    .padding(bottom = sizing.spacing(8.dp)),
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    fr.geotower.ui.components.LocalLiquidGlassBackdrop provides fhMapBackdrop
                ) {
                fr.geotower.ui.components.LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    fallbackTonalElevation = 4.dp,
                    fallbackShadowElevation = 4.dp,
                    glassShadowElevation = 6.dp,
                    useLiveBackdrop = true
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = sizing.spacing(6.dp), vertical = sizing.spacing(6.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { safeBackNavigation.navigateBack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.appstrings_back)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.fh_map_title),
                                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = when {
                                    isLoading -> stringResource(R.string.fh_map_loading)
                                    errorMessage != null -> errorMessage!!
                                    !hasFhTable -> stringResource(R.string.fh_map_no_table)
                                    else -> {
                                        val vis = numberFormat.format(filteredLinks.size)
                                        val tot = numberFormat.format(preparedLinks.size)
                                        stringResource(R.string.fh_map_subtitle_counts, vis, tot, activeOperatorCount, operatorBuckets.size)
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    color = if (errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    val url = RemoteFeatureFlags.fhMapWebUrlOrNull() ?: DEFAULT_CARTE_FH_WEB_URL
                                    uriHandler.openUri(url)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = stringResource(R.string.fh_map_open_web)
                                )
                            }
                            IconButton(
                                onClick = { showExportDialog = true },
                                enabled = filteredLinks.isNotEmpty()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = stringResource(R.string.fh_map_export)
                                )
                            }
                            IconButton(onClick = { refreshTrigger++ }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.fh_map_loading)
                                )
                            }
                            IconButton(onClick = { showOperatorSheet = true }) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = stringResource(R.string.fh_map_filter_operators),
                                    tint = if (excludedOperatorIds.isNotEmpty() || selectedDistanceFilter != FhDistanceFilter.ALL) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                        if (isLoading) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                            )
                        }
                    }
                }
                }

                // Barre horizontale rapide pour activer/désactiver les opérateurs FH en 1 clic
                if (operatorBuckets.isNotEmpty()) {
                    val glassMode = AppConfig.glassEffectMode
                    val isGlassMode = glassMode == fr.geotower.utils.GlassEffectMode.LIQUID_GLASS ||
                        glassMode == fr.geotower.utils.GlassEffectMode.FROSTED
                    val chipOpacity = AppConfig.floatingUiOpacityProgress
                    val chipContainerColor = when (glassMode) {
                        fr.geotower.utils.GlassEffectMode.LIQUID_GLASS ->
                            MaterialTheme.colorScheme.surface.copy(alpha = (0.48f + 0.40f * chipOpacity).coerceIn(0f, 0.94f))
                        fr.geotower.utils.GlassEffectMode.FROSTED ->
                            MaterialTheme.colorScheme.surface.copy(alpha = (0.64f + 0.28f * chipOpacity).coerceIn(0f, 0.94f))
                        fr.geotower.utils.GlassEffectMode.OFF ->
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    }
                    val chipSelectedContainerColor = if (isGlassMode) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = (0.72f + 0.22f * chipOpacity).coerceIn(0f, 0.96f))
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(sizing.spacing(6.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val allSelected = excludedOperatorIds.isEmpty()
                        FilterChip(
                            selected = allSelected,
                            onClick = {
                                if (allSelected) {
                                    updateExcludedOperators(operatorBuckets.map { it.id }.toSet())
                                } else {
                                    updateExcludedOperators(emptySet())
                                }
                            },
                            label = {
                                Text(
                                    text = "Tous (${numberFormat.format(preparedLinks.size)})",
                                    fontWeight = if (allSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = chipContainerColor,
                                selectedContainerColor = chipSelectedContainerColor
                            ),
                            border = if (isGlassMode) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = allSelected,
                                    borderColor = AppConfig.floatingUiBorderColor(),
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.dp
                                )
                            } else {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = allSelected
                                )
                            }
                        )

                        operatorBuckets.forEach { bucket ->
                            val isSelected = bucket.id !in excludedOperatorIds
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val next = if (isSelected) {
                                        excludedOperatorIds + bucket.id
                                    } else {
                                        excludedOperatorIds - bucket.id
                                    }
                                    updateExcludedOperators(next)
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(bucket.colorInt))
                                    )
                                },
                                label = {
                                    Text(
                                        text = "${bucket.label} (${numberFormat.format(bucket.count)})",
                                        maxLines = 1
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = chipContainerColor,
                                    selectedContainerColor = chipSelectedContainerColor
                                ),
                                border = if (isGlassMode) {
                                    FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = AppConfig.floatingUiBorderColor(),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                        borderWidth = 1.dp,
                                        selectedBorderWidth = 1.dp
                                    )
                                } else {
                                    FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Message si aucune liaison FH disponible ou erreur
            if (!isLoading && (preparedLinks.isEmpty() || errorMessage != null)) {
                androidx.compose.runtime.CompositionLocalProvider(
                    fr.geotower.ui.components.LocalLiquidGlassBackdrop provides fhMapBackdrop
                ) {
                    fr.geotower.ui.components.LiquidGlassSurface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        shape = CardDefaults.shape,
                        fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(4.dp),
                        glassShadowElevation = 6.dp,
                        useLiveBackdrop = true
                    ) {
                        Column(
                            modifier = Modifier.padding(sizing.spacing(20.dp)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                        ) {
                            Text(
                                text = when {
                                    errorMessage != null -> errorMessage!!
                                    !hasFhTable -> stringResource(R.string.fh_map_no_table)
                                    isViewportScoped -> stringResource(R.string.fh_map_live_zoom_title)
                                    else -> stringResource(R.string.fh_map_empty_area)
                                },
                                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    !hasFhTable -> stringResource(R.string.fh_map_no_table_hint)
                                    isViewportScoped -> stringResource(R.string.fh_map_live_zoom_desc)
                                    else -> stringResource(R.string.fh_map_empty_area_hint)
                                },
                                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!hasFhTable) {
                                Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
                                Button(onClick = { navController.navigate("settings?section=db_mobile_fr") }) {
                                    Text(text = stringResource(R.string.database_download_antennas))
                                }
                            }
                        }
                    }
                }
            }

            // Boutons flottants de contrôle de la carte (Zoom en HAUT, Localisation en BAS) identiques à la carte principale
            val navRailStartPadding = fr.geotower.ui.components.LocalGeoTowerNavRailStartPadding.current
            val navRailEndPadding = fr.geotower.ui.components.LocalGeoTowerNavRailEndPadding.current
            val bottomControlsPadding = fr.geotower.ui.components.geoTowerBottomContentPadding(
                defaultBottomPadding = sizing.spacing(24.dp),
                bottomBarExtraPadding = sizing.spacing(12.dp)
            )
            val bottomControlsBadgePadding = fr.geotower.ui.components.geoTowerBottomContentPadding(
                defaultBottomPadding = sizing.spacing(16.dp),
                bottomBarExtraPadding = sizing.spacing(12.dp)
            )

            val mapControlButtonDiameter = sizing.component(52.dp)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = sizing.spacing(16.dp) + navRailEndPadding,
                        bottom = bottomControlsPadding
                    ),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
            ) {
                val zoomControlShape = RoundedCornerShape(mapControlButtonDiameter / 2f)
                androidx.compose.runtime.CompositionLocalProvider(
                    fr.geotower.ui.components.LocalLiquidGlassBackdrop provides fhMapBackdrop
                ) {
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
                                    fhMapOsmZoom = (fhMapOsmZoom + 1.0).coerceAtMost(21.0)
                                    fhMapRecenterTrigger++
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
                                    fhMapOsmZoom = (fhMapOsmZoom - 1.0).coerceAtLeast(2.0)
                                    fhMapRecenterTrigger++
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

                fr.geotower.ui.components.LiquidGlassSurface(
                    shape = CircleShape,
                    fallbackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = AppConfig.floatingUiAlpha),
                    fallbackContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    fallbackShadowElevation = AppConfig.floatingUiShadowElevation(6.dp),
                    fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                    glassContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    glassShadowElevation = 6.dp,
                    useLiveBackdrop = true,
                    modifier = Modifier.size(mapControlButtonDiameter)
                ) {
                    Surface(
                        onClick = {
                            if (useMapLibre) {
                                val myLoc = fhMapUserLocation
                                if (myLoc != null) {
                                    fhMapLat = myLoc.latitude
                                    fhMapLon = myLoc.longitude
                                    fhMapOsmZoom = 14.0
                                } else {
                                    fhMapLat = prefs.getFloat("last_map_lat", 46.603354f).toDouble()
                                    fhMapLon = prefs.getFloat("last_map_lon", 1.888334f).toDouble()
                                    fhMapOsmZoom = 11.0
                                }
                                fhMapRecenterTrigger++
                            } else {
                                mapViewRef?.let { map ->
                                    val myLoc = locationOverlayRef?.myLocation
                                    if (myLoc != null) {
                                        map.controller.animateTo(myLoc)
                                        map.controller.setZoom(14.0)
                                    } else {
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
                        modifier = Modifier.fillMaxSize()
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

            // Échelle et crédits en bas à gauche (dans un scope dédié pour ne pas recomposer la carte au scroll)
            androidx.compose.runtime.CompositionLocalProvider(
                fr.geotower.ui.components.LocalLiquidGlassBackdrop provides fhMapBackdrop
            ) {
                FhScaleAndAttributionBadge(
                    scaleZoomState = scaleZoomState,
                    scaleLatState = scaleLatState,
                    effectiveProvider = effectiveProvider,
                    ignStyle = ignStyle,
                    showScale = showScale,
                    showAttribution = showAttribution,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(
                            start = sizing.spacing(16.dp) + navRailStartPadding,
                            bottom = bottomControlsBadgePadding
                        )
                )
            }

            // Fiche du trait FH sélectionné
            selectedLink?.let { prepared ->
                val link = prepared.link
                val currentLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: Locale.ROOT
                val distText = if (link.distanceM >= 1000) {
                    String.format(currentLocale, "%.2f km", link.distanceM / 1000.0)
                } else {
                    "${link.distanceM} m"
                }
                val azAB = link.azimutAb.roundToInt()
                val azBA = (azAB + 180) % 360

                androidx.compose.runtime.CompositionLocalProvider(
                    fr.geotower.ui.components.LocalLiquidGlassBackdrop provides fhMapBackdrop
                ) {
                    fr.geotower.ui.components.LiquidGlassSurface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(
                                start = sizing.spacing(12.dp) + navRailStartPadding,
                                end = sizing.spacing(72.dp) + navRailEndPadding,
                                bottom = bottomControlsPadding
                            ),
                        shape = RoundedCornerShape(20.dp),
                        fallbackColor = MaterialTheme.colorScheme.surface,
                        fallbackBorder = BorderStroke(1.dp, AppConfig.floatingUiBorderColor()),
                        fallbackShadowElevation = AppConfig.floatingUiShadowElevation(8.dp),
                        glassShadowElevation = 8.dp,
                        useLiveBackdrop = true
                    ) {
                        Column(
                            modifier = Modifier.padding(sizing.spacing(14.dp)),
                            verticalArrangement = Arrangement.spacedBy(sizing.spacing(8.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(prepared.colorInt))
                                )
                                Text(
                                    text = stringResource(
                                        R.string.fh_dialog_title,
                                        if (prepared.operatorId == FhOperatorResolver.OTHER_OPERATOR_ID) stringResource(R.string.fh_map_other_operators) else prepared.operatorLabel
                                    ),
                                    style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { selectedLink = null },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.appstrings_close))
                                }
                            }

                            Text(
                                text = stringResource(R.string.fh_map_distance_azimuth, distText, azAB, azBA),
                                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        mapViewRef?.controller?.animateTo(
                                            GeoPoint(link.latA, link.lonA),
                                            13.5,
                                            500L
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(stringResource(R.string.fh_map_center_a, link.idAnfrA), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        mapViewRef?.controller?.animateTo(
                                            GeoPoint(link.latB, link.lonB),
                                            13.5,
                                            500L
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(stringResource(R.string.fh_map_center_b, link.idAnfrB), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        prefs.edit()
                                            .putFloat("clicked_lat", link.latA.toFloat())
                                            .putFloat("clicked_lon", link.lonA.toFloat())
                                            .apply()
                                        navController.navigate("site_detail/${Uri.encode(link.idAnfrA)}") {
                                            launchSingleTop = true
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(stringResource(R.string.fh_map_sheet_a), maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        prefs.edit()
                                            .putFloat("clicked_lat", link.latB.toFloat())
                                            .putFloat("clicked_lon", link.lonB.toFloat())
                                            .apply()
                                        navController.navigate("site_detail/${Uri.encode(link.idAnfrB)}") {
                                            launchSingleTop = true
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(stringResource(R.string.fh_map_sheet_b), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOperatorSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var searchQuery by rememberSaveable { mutableStateOf("") }
        val hasNonMajor = remember(operatorBuckets) { operatorBuckets.any { !it.isMajorMobile } }
        val displayedBuckets = remember(operatorBuckets, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) {
                operatorBuckets
            } else {
                operatorBuckets.filter { it.label.contains(q, ignoreCase = true) }
            }
        }

        fr.geotower.ui.components.GeoTowerModalBottomSheet(
            onDismissRequest = { showOperatorSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sizing.spacing(16.dp))
                    .padding(bottom = sizing.spacing(24.dp)),
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))
            ) {
                Text(
                    text = stringResource(R.string.fh_map_filter_operators),
                    style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(
                        R.string.fh_map_links_shown_count,
                        numberFormat.format(filteredLinks.size),
                        numberFormat.format(preparedLinks.size)
                    ),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FhDistanceFilter.entries.forEach { distFilter ->
                        FilterChip(
                            selected = selectedDistanceFilter == distFilter,
                            onClick = { selectedDistanceFilter = distFilter },
                            label = { Text(stringResource(distFilter.labelRes), maxLines = 1) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { updateExcludedOperators(emptySet()) }) {
                        Text(stringResource(R.string.fh_map_select_all))
                    }
                    OutlinedButton(
                        onClick = {
                            updateExcludedOperators(operatorBuckets.map { it.id }.toSet())
                        }
                    ) {
                        Text(stringResource(R.string.fh_map_hide_all))
                    }
                    if (hasNonMajor) {
                        OutlinedButton(
                            onClick = {
                                updateExcludedOperators(
                                    operatorBuckets.filterNot { it.isMajorMobile }.map { it.id }.toSet()
                                )
                            }
                        ) {
                            Text(stringResource(R.string.fh_map_four_mobile_operators))
                        }
                    }
                }

                if (operatorBuckets.size > 6) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        placeholder = { Text(stringResource(R.string.fh_map_search_operator_hint)) }
                    )
                }

                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    items(displayedBuckets, key = { it.id }) { bucket ->
                        val isChecked = bucket.id !in excludedOperatorIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = if (isChecked) {
                                        excludedOperatorIds + bucket.id
                                    } else {
                                        excludedOperatorIds - bucket.id
                                    }
                                    updateExcludedOperators(next)
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    val next = if (checked) {
                                        excludedOperatorIds - bucket.id
                                    } else {
                                        excludedOperatorIds + bucket.id
                                    }
                                    updateExcludedOperators(next)
                                }
                            )
                            Spacer(modifier = Modifier.width(sizing.spacing(6.dp)))
                            Box(
                                modifier = Modifier
                                    .size(sizing.component(14.dp))
                                    .clip(CircleShape)
                                    .background(Color(bucket.colorInt))
                            )
                            Spacer(modifier = Modifier.width(sizing.spacing(10.dp)))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (bucket.id == FhOperatorResolver.OTHER_OPERATOR_ID) stringResource(R.string.fh_map_other_operators) else bucket.label,
                                    style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.fh_map_links_count, numberFormat.format(bucket.count)),
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    updateExcludedOperators(
                                        operatorBuckets.map { it.id }.toSet() - bucket.id
                                    )
                                }
                            ) {
                                Text(stringResource(R.string.fh_map_only))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text(stringResource(R.string.fh_map_export)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FhExportFormat.entries.forEach { format ->
                        OutlinedButton(
                            onClick = {
                                showExportDialog = false
                                shareFhLinks(context, filteredLinks, format)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(format.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text(stringResource(R.string.appstrings_cancel))
                }
            }
        )
    }
}

private enum class FhDistanceFilter(val labelRes: Int) {
    ALL(R.string.fh_map_distance_all),
    UNDER_5KM(R.string.fh_map_distance_under_5km),
    BETWEEN_5_20KM(R.string.fh_map_distance_5_20km),
    OVER_20KM(R.string.fh_map_distance_over_20km);

    fun matches(distanceM: Int): Boolean = when (this) {
        ALL -> true
        UNDER_5KM -> distanceM < 5_000
        BETWEEN_5_20KM -> distanceM in 5_000..20_000
        OVER_20KM -> distanceM > 20_000
    }
}

private enum class FhExportFormat(val label: String, val extension: String, val mimeType: String) {
    GEOJSON("GeoJSON", "geojson", "application/geo+json"),
    CSV("CSV", "csv", "text/csv"),
    GPX("GPX", "gpx", "application/gpx+xml")
}

private fun shareFhLinks(
    context: android.content.Context,
    links: List<FhPreparedLink>,
    format: FhExportFormat
) {
    if (links.isEmpty()) return
    runCatching {
        val content = when (format) {
            FhExportFormat.GEOJSON -> {
                val features = org.json.JSONArray()
                links.forEach { item ->
                    val l = item.link
                    val coords = org.json.JSONArray().apply {
                        put(org.json.JSONArray().put(l.lonA).put(l.latA))
                        put(org.json.JSONArray().put(l.lonB).put(l.latB))
                    }
                    features.put(
                        org.json.JSONObject().apply {
                            put("type", "Feature")
                            put("geometry", org.json.JSONObject().apply {
                                put("type", "LineString")
                                put("coordinates", coords)
                            })
                            put("properties", org.json.JSONObject().apply {
                                put("operator", item.operatorLabel)
                                put("idAnfrA", l.idAnfrA)
                                put("idAnfrB", l.idAnfrB)
                                put("distanceM", l.distanceM)
                                put("azimutAb", l.azimutAb)
                            })
                        }
                    )
                }
                org.json.JSONObject().apply {
                    put("type", "FeatureCollection")
                    put("features", features)
                }.toString(2)
            }
            FhExportFormat.CSV -> {
                val sb = StringBuilder("operator,id_anfr_a,lat_a,lon_a,id_anfr_b,lat_b,lon_b,distance_m,azimut_ab\n")
                links.forEach { item ->
                    val l = item.link
                    val op = "\"${item.operatorLabel.replace("\"", "\"\"")}\""
                    sb.append("$op,${l.idAnfrA},${l.latA},${l.lonA},${l.idAnfrB},${l.latB},${l.lonB},${l.distanceM},${l.azimutAb}\n")
                }
                sb.toString()
            }
            FhExportFormat.GPX -> {
                val sb = StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<gpx version=\"1.1\" creator=\"GeoTower\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
                links.forEach { item ->
                    val l = item.link
                    val name = "${item.operatorLabel} (${l.idAnfrA} - ${l.idAnfrB})"
                        .replace("&", "&amp;")
                        .replace("<", "&lt;")
                        .replace(">", "&gt;")
                    sb.append("  <trk>\n    <name>$name</name>\n    <trkseg>\n")
                    sb.append("      <trkpt lat=\"${l.latA}\" lon=\"${l.lonA}\"/>\n")
                    sb.append("      <trkpt lat=\"${l.latB}\" lon=\"${l.lonB}\"/>\n")
                    sb.append("    </trkseg>\n  </trk>\n")
                }
                sb.append("</gpx>\n")
                sb.toString()
            }
        }
        val dir = File(context.cacheDir, "fh_export").apply { mkdirs() }
        val file = File(dir, "geotower_fh_links.${format.extension}")
        file.writeText(content, Charsets.UTF_8)
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(android.content.Intent.EXTRA_SUBJECT, file.name)
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            android.content.Intent.createChooser(intent, context.getString(R.string.fh_map_export))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.onFailure { err ->
        fr.geotower.utils.AppLogger.w("FhMapScreen", "FH share failed", err)
        android.widget.Toast.makeText(
            context,
            err.localizedMessage ?: context.getString(R.string.appstrings_error),
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }
}

@Composable
private fun FhScaleAndAttributionBadge(
    scaleZoomState: androidx.compose.runtime.DoubleState,
    scaleLatState: androidx.compose.runtime.DoubleState,
    effectiveProvider: Int,
    ignStyle: Int,
    showScale: Boolean,
    showAttribution: Boolean,
    modifier: Modifier = Modifier
) {
    MapScaleAndAttribution(
        zoom = scaleZoomState.doubleValue,
        latitude = scaleLatState.doubleValue,
        effectiveProvider = effectiveProvider,
        ignStyle = ignStyle,
        showScale = showScale,
        showAttribution = showAttribution,
        modifier = modifier
    )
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
