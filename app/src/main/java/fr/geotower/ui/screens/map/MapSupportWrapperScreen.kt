package fr.geotower.ui.screens.map
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import fr.geotower.data.AnfrRepository
import fr.geotower.data.RadioRepository
import fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo
import fr.geotower.ui.components.NavRailVisibilityState
import fr.geotower.ui.components.LocalPaneWidthFraction
import fr.geotower.ui.screens.emitters.AnimatedSplitPane
import fr.geotower.ui.screens.emitters.ElevationProfilePane
import fr.geotower.ui.screens.emitters.FrequencyReferencePane
import fr.geotower.ui.screens.emitters.SiteDetailPane
import fr.geotower.ui.screens.emitters.SiteDetailSidePane
import fr.geotower.ui.screens.emitters.SupportSiteWrapperScreen
import fr.geotower.ui.screens.emitters.TheoreticalCoveragePane
import fr.geotower.ui.screens.emitters.ThroughputCalculatorPane
import fr.geotower.ui.screens.settings.MapFiltersDefaultsContent
import fr.geotower.ui.screens.settings.MapSettingsContent
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapDisplayPrefs
import fr.geotower.utils.PreferenceStores

@Composable
private fun splitDisplayEnabled(): Boolean {
    val configuration = LocalConfiguration.current
    return AppConfig.splitDisplayEnabled(
        style = AppConfig.effectiveDisplayStyle(),
        smallestDimensionDp = minOf(configuration.screenWidthDp, configuration.screenHeightDp)
    )
}

/**
 * Enveloppe [MapScreen] pour les grands écrans (tablette, fold déplié).
 * Quand l'utilisateur clique sur un site sur la carte, la carte se réduit sur la gauche
 * et la fiche du support s'ouvre dans un volet latéral sur la droite.
 */
@Composable
fun MapSupportWrapperScreen(
    navController: NavController,
    viewModel: MapViewModel,
    repository: AnfrRepository,
    radioRepository: RadioRepository,
    photoDraftId: String? = null,
    plannedTripId: String? = null,
    plannedTripMode: String? = null,
    focusLat: Double? = null,
    focusLon: Double? = null,
    compareSlot: String? = null,
    statsFilterId: String? = null,
    adminArea: String? = null,
    onOpenSimpleModeMenu: (() -> Unit)? = null,
    onCloseSplitScreen: (() -> Unit)? = null
) {
    val splitDisplay = splitDisplayEnabled()
    val adaptiveInfo = LocalGeoTowerAdaptiveInfo.current
    val targetRightPaneFraction = if (adaptiveInfo.isBookPosture || adaptiveInfo.isSeparatingFold) {
        (1f - adaptiveInfo.preferredLeftPaneFraction(0.5f)).coerceIn(0.35f, 0.65f)
    } else {
        0.5f
    }
    var selectedSupportId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSupportOperatorKey by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSiteId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSidePane by rememberSaveable { mutableStateOf<SiteDetailSidePane?>(null) }
    var selectedFhPeerId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFhPeerLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var selectedFhPeerLon by rememberSaveable { mutableStateOf<Double?>(null) }
    var showFiltersPane by rememberSaveable { mutableStateOf(false) }
    var showPageSettingsPane by rememberSaveable { mutableStateOf(false) }
    var showFiltersDefaultsInSettingsPane by rememberSaveable { mutableStateOf(false) }
    var lastSplitWasFilters by remember { mutableStateOf(false) }
    var lastSplitWasPageSettings by remember { mutableStateOf(false) }
    var lastSplitSupportId by remember { mutableStateOf<String?>(null) }
    var lastSplitSupportOperatorKey by remember { mutableStateOf<String?>(null) }
    var lastSplitSiteId by remember { mutableStateOf<String?>(null) }
    var lastSplitSidePane by remember { mutableStateOf<SiteDetailSidePane?>(null) }

    LaunchedEffect(
        showFiltersPane,
        showPageSettingsPane,
        selectedSupportId,
        selectedSupportOperatorKey,
        selectedSiteId,
        selectedSidePane
    ) {
        when {
            showPageSettingsPane -> {
                lastSplitWasPageSettings = true
                lastSplitWasFilters = false
            }
            showFiltersPane -> {
                lastSplitWasFilters = true
                lastSplitWasPageSettings = false
            }
            selectedSupportId != null -> {
                lastSplitWasFilters = false
                lastSplitWasPageSettings = false
                lastSplitSupportId = selectedSupportId
                lastSplitSupportOperatorKey = selectedSupportOperatorKey
                lastSplitSiteId = selectedSiteId
                lastSplitSidePane = selectedSidePane
            }
        }
    }

    val isSplitActive = splitDisplay && (selectedSupportId != null || showFiltersPane || showPageSettingsPane)
    DisposableEffect(isSplitActive) {
        NavRailVisibilityState.hiddenForSplitPane.value = isSplitActive
        onDispose {
            NavRailVisibilityState.hiddenForSplitPane.value = false
        }
    }
    val rightPaneFraction by animateFloatAsState(
        targetValue = if (isSplitActive) targetRightPaneFraction else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "map_support_split_anim"
    )

    fun closeSupportSelection() {
        selectedSupportId = null
        selectedSupportOperatorKey = null
        selectedSiteId = null
        selectedSidePane = null
        lastSplitWasFilters = false
        lastSplitWasPageSettings = false
    }

    // Gestion du bouton retour quand le volet latéral est ouvert
    BackHandler(enabled = isSplitActive) {
        when {
            showFiltersDefaultsInSettingsPane -> showFiltersDefaultsInSettingsPane = false
            showPageSettingsPane -> showPageSettingsPane = false
            showFiltersPane -> showFiltersPane = false
            selectedSidePane != null -> selectedSidePane = null
            selectedSiteId != null -> selectedSiteId = null
            else -> closeSupportSelection()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalPaneWidthFraction provides (1f - rightPaneFraction)) {
            MapScreen(
                navController = navController,
                viewModel = viewModel,
                photoDraftId = photoDraftId,
                plannedTripId = plannedTripId,
                plannedTripMode = plannedTripMode,
                focusLat = focusLat,
                focusLon = focusLon,
                compareSlot = compareSlot,
                statsFilterId = statsFilterId,
                adminArea = adminArea,
                onOpenSimpleModeMenu = onOpenSimpleModeMenu,
                onCloseSplitScreen = onCloseSplitScreen,
                onSupportClick = { supportId, operatorKey, _, _ ->
                    if (!compareSlot.isNullOrBlank()) {
                        false
                    } else if (splitDisplay) {
                        showFiltersPane = false
                        showPageSettingsPane = false
                        showFiltersDefaultsInSettingsPane = false
                        selectedSupportId = supportId
                        selectedSupportOperatorKey = operatorKey
                        selectedSiteId = null
                        selectedSidePane = null
                        true
                    } else {
                        false
                    }
                },
                onFilterClick = {
                    if (splitDisplay) {
                        showPageSettingsPane = false
                        showFiltersDefaultsInSettingsPane = false
                        showFiltersPane = !showFiltersPane
                        true
                    } else {
                        false
                    }
                },
                onPageSettingsClick = {
                    if (splitDisplay) {
                        showFiltersPane = false
                        showFiltersDefaultsInSettingsPane = false
                        showPageSettingsPane = !showPageSettingsPane
                        true
                    } else {
                        false
                    }
                },
                splitRightFraction = rightPaneFraction,
                targetSplitRightFraction = if (isSplitActive) targetRightPaneFraction else 0f
            )
        }

        AnimatedSplitPane(
            visible = isSplitActive,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(targetRightPaneFraction)
                .fillMaxHeight()
        ) {
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val alignedTopPadding = (statusBarTop - 8.dp).coerceAtLeast(44.dp)
            if (showPageSettingsPane || (selectedSupportId == null && !showFiltersPane && lastSplitWasPageSettings)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(top = alignedTopPadding)
                ) {
                    MapPageSettingsSidePane(
                        showFiltersDefaults = showFiltersDefaultsInSettingsPane,
                        onShowFiltersDefaultsChange = { showFiltersDefaultsInSettingsPane = it },
                        onDismiss = {
                            showFiltersDefaultsInSettingsPane = false
                            showPageSettingsPane = false
                        }
                    )
                }
                return@AnimatedSplitPane
            }
            if (showFiltersPane || (selectedSupportId == null && lastSplitWasFilters)) {
                val viewportCenter by viewModel.viewportCenter.collectAsStateWithLifecycle()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(top = alignedTopPadding)
                ) {
                    MapFiltersSidePane(
                        onDismiss = { showFiltersPane = false },
                        onOpenFhMap = {
                            showFiltersPane = false
                            navController.navigate(fr.geotower.ui.screens.fh.FH_MAP_ROUTE) {
                                launchSingleTop = true
                            }
                        },
                        mapCenterLat = viewportCenter?.first,
                        mapCenterLon = viewportCenter?.second
                    )
                }
                return@AnimatedSplitPane
            }
            val supportId = selectedSupportId ?: lastSplitSupportId ?: return@AnimatedSplitPane
            val supportOperatorKey = if (selectedSupportId != null) selectedSupportOperatorKey else lastSplitSupportOperatorKey
            val siteId = if (selectedSupportId != null) selectedSiteId else lastSplitSiteId
            val sidePane = if (selectedSupportId != null) selectedSidePane else lastSplitSidePane
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(top = alignedTopPadding)
            ) {
                when {
                    siteId != null && sidePane == SiteDetailSidePane.ElevationProfile -> ElevationProfilePane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        peerId = selectedFhPeerId,
                        peerLat = selectedFhPeerLat,
                        peerLon = selectedFhPeerLon,
                        onClose = { selectedSidePane = null }
                    )
                    siteId != null && sidePane == SiteDetailSidePane.ThroughputCalculator -> ThroughputCalculatorPane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        onClose = { selectedSidePane = null }
                    )
                    siteId != null && sidePane == SiteDetailSidePane.TheoreticalCoverage -> TheoreticalCoveragePane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        onClose = { selectedSidePane = null }
                    )
                    siteId != null && sidePane == SiteDetailSidePane.FrequencyReference -> FrequencyReferencePane(
                        navController = navController,
                        onClose = { selectedSidePane = null }
                    )
                    siteId != null -> SiteDetailPane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        applyMapFilters = true,
                        onClose = {
                            selectedSiteId = null
                            selectedSidePane = null
                        },
                        onOpenElevation = {
                            selectedFhPeerId = null
                            selectedFhPeerLat = null
                            selectedFhPeerLon = null
                            selectedSidePane = SiteDetailSidePane.ElevationProfile
                        },
                        onOpenElevationFh = { _, peerId, peerLat, peerLon ->
                            selectedFhPeerId = peerId
                            selectedFhPeerLat = peerLat
                            selectedFhPeerLon = peerLon
                            selectedSidePane = SiteDetailSidePane.ElevationProfile
                        },
                        onOpenThroughput = { selectedSidePane = SiteDetailSidePane.ThroughputCalculator },
                        onOpenCoverage = { selectedSidePane = SiteDetailSidePane.TheoreticalCoverage },
                        onOpenFrequencyReference = { selectedSidePane = SiteDetailSidePane.FrequencyReference }
                    )
                    else -> SupportSiteWrapperScreen(
                        navController = navController,
                        repository = repository,
                        radioRepository = radioRepository,
                        supportId = supportId,
                        highlightedOperatorKey = supportOperatorKey,
                        applyMapFilters = true,
                        photoDraftId = photoDraftId,
                        isSplitScreen = true,
                        onCloseSplitScreen = { closeSupportSelection() },
                        onOpenAntennaInHost = { antennaId ->
                            selectedSiteId = antennaId
                            selectedSidePane = null
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MapPageSettingsSidePane(
    showFiltersDefaults: Boolean,
    onShowFiltersDefaultsChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(PreferenceStores.APP, android.content.Context.MODE_PRIVATE)
    }
    val uiStyle = LocalGeoTowerUiStyle.current

    var showLocationBtn by remember { mutableStateOf(prefs.getBoolean("show_map_location", true)) }
    var showZoomBtns by remember { mutableStateOf(prefs.getBoolean("show_map_zoom", true)) }
    var showToolbox by remember { mutableStateOf(prefs.getBoolean("show_map_toolbox", true)) }
    var showCompass by remember { mutableStateOf(prefs.getBoolean("show_map_compass", true)) }
    var showScale by remember { mutableStateOf(prefs.getBoolean("show_map_scale", true)) }
    var showAttribution by remember { mutableStateOf(prefs.getBoolean("show_map_attribution", true)) }

    if (showFiltersDefaults) {
        MapFiltersDefaultsContent(
            onBack = { onShowFiltersDefaultsChange(false) }
        )
    } else {
        MapSettingsContent(
            showLocation = showLocationBtn,
            onLocationChange = {
                showLocationBtn = it
                prefs.edit().putBoolean("show_map_location", it).apply()
            },
            showLocationMarker = AppConfig.showMapLocationMarker.value,
            onLocationMarkerChange = {
                AppConfig.showMapLocationMarker.value = it
                prefs.edit().putBoolean(AppConfig.PREF_SHOW_MAP_LOCATION_MARKER, it).apply()
            },
            showAzimuths = AppConfig.showAzimuths.value,
            onAzimuthsChange = {
                AppConfig.showAzimuths.value = it
                prefs.edit().putBoolean(AppConfig.PREF_SHOW_AZIMUTH_LINES, it).apply()
            },
            keepAzimuthsWhenZoomedOut = AppConfig.keepAzimuthsWhenZoomedOut.value,
            onKeepAzimuthsWhenZoomedOutChange = {
                AppConfig.keepAzimuthsWhenZoomedOut.value = it
                prefs.edit().putBoolean(AppConfig.PREF_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT, it).apply()
            },
            showAzimuthsCone = AppConfig.showAzimuthsCone.value,
            onAzimuthsConeChange = {
                AppConfig.showAzimuthsCone.value = it
                prefs.edit().putBoolean(AppConfig.PREF_SHOW_AZIMUTH_CONES, it).apply()
            },
            showFhLinks = AppConfig.showFhLinks.value,
            onFhLinksChange = {
                AppConfig.showFhLinks.value = it
                prefs.edit().putBoolean("show_fh_links", it).apply()
            },
            showZoom = showZoomBtns,
            onZoomChange = {
                showZoomBtns = it
                prefs.edit().putBoolean("show_map_zoom", it).apply()
            },
            showToolbox = showToolbox,
            onToolboxChange = {
                showToolbox = it
                prefs.edit().putBoolean("show_map_toolbox", it).apply()
            },
            showCompass = showCompass,
            onCompassChange = {
                showCompass = it
                prefs.edit().putBoolean("show_map_compass", it).apply()
            },
            mapRotation = AppConfig.mapRotationEnabled.value,
            onMapRotationChange = {
                AppConfig.mapRotationEnabled.value = it
                prefs.edit().putBoolean(AppConfig.PREF_MAP_ROTATION_ENABLED, it).apply()
            },
            followOrientation = AppConfig.mapFollowOrientation.value,
            onFollowOrientationChange = {
                AppConfig.mapFollowOrientation.value = it
                prefs.edit().putBoolean(AppConfig.PREF_MAP_FOLLOW_ORIENTATION, it).apply()
            },
            showScale = showScale,
            onScaleChange = {
                showScale = it
                prefs.edit().putBoolean("show_map_scale", it).apply()
            },
            showAttribution = showAttribution,
            onAttributionChange = {
                showAttribution = it
                prefs.edit().putBoolean("show_map_attribution", it).apply()
            },
            showSpeedometer = AppConfig.showSpeedometer.value,
            onSpeedometerChange = {
                AppConfig.showSpeedometer.value = it
                prefs.edit().putBoolean(MapDisplayPrefs.showSpeedometer.key, it).apply()
            },
            measureReconnectOnDelete = AppConfig.measureReconnectOnDelete.value,
            onMeasureReconnectChange = {
                AppConfig.measureReconnectOnDelete.value = it
                prefs.edit().putBoolean(MapDisplayPrefs.measureReconnectOnDelete.key, it).apply()
            },
            routePreferShortest = AppConfig.routePreferShortest.value,
            onRoutePreferShortestChange = {
                AppConfig.routePreferShortest.value = it
                prefs.edit().putBoolean(MapDisplayPrefs.routePreferShortest.key, it).apply()
            },
            onBack = onDismiss,
            onFiltersClick = { onShowFiltersDefaultsChange(true) },
            useOneUi = uiStyle.useOneUi,
            bubbleColor = uiStyle.bubbleColor,
            isSidePane = true
        )
    }
}
