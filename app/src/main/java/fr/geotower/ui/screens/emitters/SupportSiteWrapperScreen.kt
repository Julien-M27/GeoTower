package fr.geotower.ui.screens.emitters

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import fr.geotower.R
import fr.geotower.data.AnfrRepository
import fr.geotower.data.RadioRepository
import fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo
import fr.geotower.ui.components.GeoTowerBreadcrumbItem
import fr.geotower.ui.components.GeoTowerSplitNavigationBreadcrumbBar
import fr.geotower.ui.screens.coverage.TheoreticalCoverageScreen
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLogger

internal enum class SiteDetailSidePane {
    ElevationProfile,
    ThroughputCalculator,
    TheoreticalCoverage,
    FrequencyReference
}

/**
 * Ouvre-t-on les fiches en deux volets ? Deux conditions, jamais une seule : le style d'affichage
 * (le mode simplifié impose le plein écran, et sans choix explicite on est en AUTO) ET une fenêtre
 * assez large. La taille est relue à chaque composition, donc plier/déplier ou redimensionner en
 * multi-fenêtre bascule tout seul, sans redémarrage.
 */
@Composable
private fun splitDisplayEnabled(): Boolean {
    val configuration = LocalConfiguration.current
    return AppConfig.splitDisplayEnabled(
        style = AppConfig.effectiveDisplayStyle(),
        smallestDimensionDp = minOf(configuration.screenWidthDp, configuration.screenHeightDp)
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SupportSiteWrapperScreen(
    navController: NavController,
    repository: AnfrRepository,
    radioRepository: RadioRepository,
    supportId: String,
    highlightedOperatorKey: String? = null,
    applyMapFilters: Boolean = false,
    photoDraftId: String? = null,
    isSplitScreen: Boolean = false,
    onCloseSplitScreen: () -> Unit = {},
    // Mode simplifié : opérateur à déplier d'emblée sur la fiche support.
    expandAntennaId: String? = null,
    onOpenAntennaInHost: ((String) -> Unit)? = null
) {
    // Pas de pré-chargement ici : [SupportDetailScreen] résout déjà l'antenne d'ancrage
    // (`selectSupportAnchor`, mêmes règles : coordonnées cliquées → position GPS → première) et
    // réécrit `clicked_lat`/`clicked_lon`. Le refaire ici doublait la requête la plus lourde de
    // l'ouverture d'une fiche et ajoutait un second écran de chargement.
    var selectedSiteId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSidePane by rememberSaveable { mutableStateOf<SiteDetailSidePane?>(null) }
    var selectedFhPeerId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFhPeerLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var selectedFhPeerLon by rememberSaveable { mutableStateOf<Double?>(null) }
    val splitDisplay = splitDisplayEnabled()
    val adaptiveInfo = LocalGeoTowerAdaptiveInfo.current
    val preferredLeftFraction = if (adaptiveInfo.isBookPosture || adaptiveInfo.isSeparatingFold) {
        adaptiveInfo.preferredLeftPaneFraction(0.5f)
    } else {
        0.5f
    }

    val canOpenSiteSplit = splitDisplay && !isSplitScreen
    val isSplitActive = canOpenSiteSplit && selectedSiteId != null
    val isSiteToolSplitActive = isSplitActive && selectedSidePane != null
    val leftWidthFraction by animateFloatAsState(
        targetValue = if (isSplitActive) preferredLeftFraction else 1f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "split_screen_anim"
    )

    fun closeSitePane() {
        selectedSiteId = null
        selectedSidePane = null
        selectedFhPeerId = null
        selectedFhPeerLat = null
        selectedFhPeerLon = null
    }

    fun navigateToParent(route: String) {
        closeSitePane()
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val showGlobalBreadcrumb = !isSplitScreen && isSplitActive
    val effectiveSplitScreen = isSplitScreen || isSplitActive

    Column(modifier = Modifier.fillMaxSize()) {
        if (showGlobalBreadcrumb) {
            val rootItems = splitBreadcrumbRootItems(
                applyMapFilters = applyMapFilters,
                onHome = { navigateToParent("home") },
                onContext = { navigateToParent(if (applyMapFilters) "map" else "emitters") }
            )
            val supportItem = GeoTowerBreadcrumbItem(
                label = stringResource(R.string.appstrings_support_detail_title),
                icon = Icons.Default.VerticalAlignTop,
                onClick = { closeSitePane() },
                key = "support_detail"
            )
            val siteItem = GeoTowerBreadcrumbItem(
                label = stringResource(R.string.appstrings_site_detail_title),
                icon = Icons.Default.Tag,
                onClick = { selectedSidePane = null },
                key = "site_detail"
            )
            val toolItem = when (selectedSidePane) {
                SiteDetailSidePane.ElevationProfile -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_elevation_profile_title),
                    icon = Icons.Default.Terrain,
                    key = "elevation_profile"
                )
                SiteDetailSidePane.ThroughputCalculator -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_throughput_calculator_title),
                    icon = Icons.Default.Speed,
                    key = "throughput_calculator"
                )
                SiteDetailSidePane.TheoreticalCoverage -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_coverage_button),
                    icon = Icons.Default.Map,
                    key = "theoretical_coverage"
                )
                SiteDetailSidePane.FrequencyReference -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_frequency_reference_title),
                    icon = Icons.Default.WifiTethering,
                    key = "frequency_reference"
                )
                null -> null
            }
            GeoTowerSplitNavigationBreadcrumbBar(
                leftItems = rootItems + listOf(supportItem) + if (isSiteToolSplitActive) listOf(siteItem) else emptyList(),
                rightItems = listOfNotNull(toolItem ?: if (isSplitActive) siteItem else null)
            )
        }

        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Box(modifier = Modifier.fillMaxWidth(leftWidthFraction)) {
                if (isSiteToolSplitActive && selectedSiteId != null) {
                    SiteDetailPane(
                        navController = navController,
                        repository = repository,
                        antennaId = selectedSiteId!!,
                        applyMapFilters = applyMapFilters,
                        onClose = { selectedSidePane = null },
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
                } else {
                    SupportDetailScreen(
                        navController = navController,
                        repository = repository,
                        radioRepository = radioRepository,
                        siteId = supportId,
                        highlightedOperatorKey = highlightedOperatorKey,
                        applyMapFilters = applyMapFilters,
                        photoDraftId = photoDraftId,
                        isSplitScreen = effectiveSplitScreen,
                        showBreadcrumb = !effectiveSplitScreen,
                        onCloseSplitScreen = {
                            if (isSplitScreen) onCloseSplitScreen() else closeSitePane()
                        },
                        expandAntennaId = expandAntennaId,
                        onAntennaClick = { id ->
                            if (onOpenAntennaInHost != null) {
                                onOpenAntennaInHost(id)
                            } else if (canOpenSiteSplit) {
                                if (selectedSiteId == id) {
                                    closeSitePane()
                                } else {
                                    selectedSiteId = id
                                    selectedSidePane = null
                                }
                            } else {
                                val route = if (applyMapFilters) {
                                    "site_detail_from_map/${Uri.encode(id)}"
                                } else {
                                    "site_detail/${Uri.encode(id)}"
                                }
                                navController.navigate(route)
                            }
                        }
                    )
                }
            }

            AnimatedSplitPane(visible = isSplitActive) {
                val siteId = selectedSiteId ?: return@AnimatedSplitPane
                when (selectedSidePane) {
                    SiteDetailSidePane.ElevationProfile -> ElevationProfilePane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        peerId = selectedFhPeerId,
                        peerLat = selectedFhPeerLat,
                        peerLon = selectedFhPeerLon,
                        onClose = { selectedSidePane = null }
                    )
                    SiteDetailSidePane.ThroughputCalculator -> ThroughputCalculatorPane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        onClose = { selectedSidePane = null }
                    )
                    SiteDetailSidePane.TheoreticalCoverage -> TheoreticalCoveragePane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        onClose = { selectedSidePane = null }
                    )
                    SiteDetailSidePane.FrequencyReference -> FrequencyReferencePane(
                        navController = navController,
                        onClose = { selectedSidePane = null }
                    )
                    null -> SiteDetailPane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        applyMapFilters = applyMapFilters,
                        onClose = { closeSitePane() },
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
                }
            }
        }
    }
}

@Composable
fun NearEmittersSupportWrapperScreen(
    navController: NavController,
    repository: AnfrRepository,
    radioRepository: RadioRepository
) {
    val splitDisplay = splitDisplayEnabled()
    val adaptiveInfo = LocalGeoTowerAdaptiveInfo.current
    val preferredLeftFraction = if (adaptiveInfo.isBookPosture || adaptiveInfo.isSeparatingFold) {
        adaptiveInfo.preferredLeftPaneFraction(0.5f)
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
    val isSplitActive = splitDisplay && selectedSupportId != null
    val leftWidthFraction by animateFloatAsState(
        targetValue = if (isSplitActive) preferredLeftFraction else 1f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "near_support_split_anim"
    )

    fun closeSupportSelection() {
        selectedSupportId = null
        selectedSupportOperatorKey = null
        selectedSiteId = null
        selectedSidePane = null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isSplitActive) {
            val rootItems = splitBreadcrumbRootItems(
                applyMapFilters = false,
                onHome = {
                    closeSupportSelection()
                    navController.navigate("home") { launchSingleTop = true }
                },
                onContext = { closeSupportSelection() }
            )
            val supportItem = GeoTowerBreadcrumbItem(
                label = stringResource(R.string.appstrings_support_detail_title),
                icon = Icons.Default.VerticalAlignTop,
                onClick = {
                    selectedSiteId = null
                    selectedSidePane = null
                },
                key = "support_detail"
            )
            val siteItem = GeoTowerBreadcrumbItem(
                label = stringResource(R.string.appstrings_site_detail_title),
                icon = Icons.Default.Tag,
                onClick = { selectedSidePane = null },
                key = "site_detail"
            )
            val toolItem = when (selectedSidePane) {
                SiteDetailSidePane.ElevationProfile -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_elevation_profile_title),
                    icon = Icons.Default.Terrain,
                    key = "elevation_profile"
                )
                SiteDetailSidePane.ThroughputCalculator -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_throughput_calculator_title),
                    icon = Icons.Default.Speed,
                    key = "throughput_calculator"
                )
                SiteDetailSidePane.TheoreticalCoverage -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_coverage_button),
                    icon = Icons.Default.Map,
                    key = "theoretical_coverage"
                )
                SiteDetailSidePane.FrequencyReference -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_frequency_reference_title),
                    icon = Icons.Default.WifiTethering,
                    key = "frequency_reference"
                )
                null -> null
            }
            GeoTowerSplitNavigationBreadcrumbBar(
                leftItems = rootItems + when {
                    selectedSidePane != null -> listOf(supportItem, siteItem)
                    selectedSiteId != null -> listOf(supportItem)
                    else -> emptyList()
                },
                rightItems = listOfNotNull(toolItem ?: if (selectedSiteId != null) siteItem else supportItem)
            )
        }

        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Box(modifier = Modifier.fillMaxWidth(leftWidthFraction)) {
                when {
                    selectedSidePane != null && selectedSiteId != null -> SiteDetailPane(
                        navController = navController,
                        repository = repository,
                        antennaId = selectedSiteId!!,
                        onClose = { selectedSidePane = null },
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
                    selectedSiteId != null && selectedSupportId != null -> SupportSiteWrapperScreen(
                        navController = navController,
                        repository = repository,
                        radioRepository = radioRepository,
                        supportId = selectedSupportId!!,
                        highlightedOperatorKey = selectedSupportOperatorKey,
                        isSplitScreen = true,
                        onCloseSplitScreen = {
                            selectedSiteId = null
                            selectedSidePane = null
                        },
                        onOpenAntennaInHost = { antennaId ->
                            selectedSiteId = antennaId
                            selectedSidePane = null
                        }
                    )
                    else -> NearEmittersScreen(
                        navController = navController,
                        repository = repository,
                        radioRepository = radioRepository,
                        onSupportClick = { site, searchedOperatorKey ->
                            val supportId = site.idSupport?.takeIf { it.isNotBlank() } ?: site.id.toString()
                            if (splitDisplay) {
                                if (selectedSupportId == supportId && selectedSiteId == null) {
                                    closeSupportSelection()
                                } else {
                                    selectedSupportId = supportId
                                    selectedSupportOperatorKey = searchedOperatorKey
                                }
                                selectedSiteId = null
                                selectedSidePane = null
                            } else {
                                val highlightedOperatorParam = searchedOperatorKey?.let { "?operator=$it" }.orEmpty()
                                navController.navigate("support_detail/${Uri.encode(supportId)}$highlightedOperatorParam")
                            }
                        }
                    )
                }
            }

            AnimatedSplitPane(visible = isSplitActive) {
                val supportId = selectedSupportId ?: return@AnimatedSplitPane
                val siteId = selectedSiteId
                when {
                    siteId == null -> SupportSiteWrapperScreen(
                        navController = navController,
                        repository = repository,
                        radioRepository = radioRepository,
                        supportId = supportId,
                        highlightedOperatorKey = selectedSupportOperatorKey,
                        isSplitScreen = true,
                        onCloseSplitScreen = {
                            selectedSupportId = null
                            selectedSupportOperatorKey = null
                        },
                        onOpenAntennaInHost = { antennaId ->
                            selectedSiteId = antennaId
                            selectedSidePane = null
                        }
                    )
                    selectedSidePane == SiteDetailSidePane.ElevationProfile -> ElevationProfilePane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        onClose = { selectedSidePane = null }
                    )
                    selectedSidePane == SiteDetailSidePane.ThroughputCalculator -> ThroughputCalculatorPane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        onClose = { selectedSidePane = null }
                    )
                    selectedSidePane == SiteDetailSidePane.TheoreticalCoverage -> TheoreticalCoveragePane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
                        onClose = { selectedSidePane = null }
                    )
                    selectedSidePane == SiteDetailSidePane.FrequencyReference -> FrequencyReferencePane(
                        navController = navController,
                        onClose = { selectedSidePane = null }
                    )
                    else -> SiteDetailPane(
                        navController = navController,
                        repository = repository,
                        antennaId = siteId,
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
                }
            }
        }
    }
}

@Composable
fun SiteDetailToolWrapperScreen(
    navController: NavController,
    repository: AnfrRepository,
    antennaId: String,
    applyMapFilters: Boolean = false
) {
    val splitDisplay = splitDisplayEnabled()
    val adaptiveInfo = LocalGeoTowerAdaptiveInfo.current
    val preferredLeftFraction = if (adaptiveInfo.isBookPosture || adaptiveInfo.isSeparatingFold) {
        adaptiveInfo.preferredLeftPaneFraction(0.5f)
    } else {
        0.5f
    }
    var selectedSidePane by rememberSaveable(antennaId) { mutableStateOf<SiteDetailSidePane?>(null) }
    var selectedFhPeerId by rememberSaveable(antennaId) { mutableStateOf<String?>(null) }
    var selectedFhPeerLat by rememberSaveable(antennaId) { mutableStateOf<Double?>(null) }
    var selectedFhPeerLon by rememberSaveable(antennaId) { mutableStateOf<Double?>(null) }
    val isSplitActive = splitDisplay && selectedSidePane != null
    val siteWidthFraction by animateFloatAsState(
        targetValue = if (isSplitActive) preferredLeftFraction else 1f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "site_tool_split_anim"
    )

    fun navigateToParent(route: String) {
        selectedSidePane = null
        navController.navigate(route) { launchSingleTop = true }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isSplitActive) {
            val siteItem = GeoTowerBreadcrumbItem(
                label = stringResource(R.string.appstrings_site_detail_title),
                icon = Icons.Default.Tag,
                onClick = { selectedSidePane = null },
                key = "site_detail"
            )
            val toolItem = when (selectedSidePane) {
                SiteDetailSidePane.ElevationProfile -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_elevation_profile_title),
                    icon = Icons.Default.Terrain,
                    key = "elevation_profile"
                )
                SiteDetailSidePane.ThroughputCalculator -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_throughput_calculator_title),
                    icon = Icons.Default.Speed,
                    key = "throughput_calculator"
                )
                SiteDetailSidePane.TheoreticalCoverage -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_coverage_button),
                    icon = Icons.Default.Map,
                    key = "theoretical_coverage"
                )
                SiteDetailSidePane.FrequencyReference -> GeoTowerBreadcrumbItem(
                    label = stringResource(R.string.appstrings_frequency_reference_title),
                    icon = Icons.Default.WifiTethering,
                    key = "frequency_reference"
                )
                null -> null
            }
            GeoTowerSplitNavigationBreadcrumbBar(
                leftItems = splitBreadcrumbRootItems(
                    applyMapFilters = applyMapFilters,
                    onHome = { navigateToParent("home") },
                    onContext = { navigateToParent(if (applyMapFilters) "map" else "emitters") }
                ) + siteItem,
                rightItems = listOfNotNull(toolItem)
            )
        }

        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Box(modifier = Modifier.fillMaxWidth(siteWidthFraction)) {
                SiteDetailScreen(
                    navController = navController,
                    repository = repository,
                    antennaId = antennaId,
                    applyMapFilters = applyMapFilters,
                    isSplitScreen = isSplitActive,
                    showBreadcrumb = !isSplitActive,
                    onCloseSplitScreen = { selectedSidePane = null },
                    onOpenElevationProfile = {
                        if (splitDisplay) {
                            selectedFhPeerId = null
                            selectedFhPeerLat = null
                            selectedFhPeerLon = null
                            selectedSidePane = SiteDetailSidePane.ElevationProfile
                        } else navController.navigate("elevation_profile/$it")
                    },
                    onOpenElevationProfileFh = { id, peerId, peerLat, peerLon ->
                        if (splitDisplay) {
                            selectedFhPeerId = peerId
                            selectedFhPeerLat = peerLat
                            selectedFhPeerLon = peerLon
                            selectedSidePane = SiteDetailSidePane.ElevationProfile
                        } else {
                            navController.navigate(
                                "elevation_profile/${Uri.encode(id)}?peerId=${Uri.encode(peerId)}&peerLat=$peerLat&peerLon=$peerLon"
                            )
                        }
                    },
                    onOpenThroughputCalculator = {
                        if (splitDisplay) selectedSidePane = SiteDetailSidePane.ThroughputCalculator
                        else navController.navigate("throughput_calculator/$it")
                    },
                    onOpenTheoreticalCoverage = {
                        if (splitDisplay) selectedSidePane = SiteDetailSidePane.TheoreticalCoverage
                        else navController.navigate("theoretical_coverage/$it")
                    },
                    onOpenFrequencyReference = {
                        if (splitDisplay) selectedSidePane = SiteDetailSidePane.FrequencyReference
                        else navController.navigate(FREQUENCY_REFERENCE_ROUTE) { launchSingleTop = true }
                    }
                )
            }

            AnimatedSplitPane(visible = isSplitActive) {
                when (selectedSidePane) {
                    SiteDetailSidePane.ElevationProfile -> ElevationProfilePane(
                        navController = navController,
                        repository = repository,
                        antennaId = antennaId,
                        peerId = selectedFhPeerId,
                        peerLat = selectedFhPeerLat,
                        peerLon = selectedFhPeerLon,
                        onClose = { selectedSidePane = null }
                    )
                    SiteDetailSidePane.ThroughputCalculator -> ThroughputCalculatorPane(
                        navController = navController,
                        repository = repository,
                        antennaId = antennaId,
                        onClose = { selectedSidePane = null }
                    )
                    SiteDetailSidePane.TheoreticalCoverage -> TheoreticalCoveragePane(
                        navController = navController,
                        repository = repository,
                        antennaId = antennaId,
                        onClose = { selectedSidePane = null }
                    )
                    SiteDetailSidePane.FrequencyReference -> FrequencyReferencePane(
                        navController = navController,
                        onClose = { selectedSidePane = null }
                    )
                    null -> Unit
                }
            }
        }
    }
}

@Composable
private fun splitBreadcrumbRootItems(
    applyMapFilters: Boolean,
    onHome: () -> Unit,
    onContext: () -> Unit
): List<GeoTowerBreadcrumbItem> {
    val items = mutableListOf<GeoTowerBreadcrumbItem>()
    if (!AppConfig.simpleModeActive() && !AppConfig.isBottomNavActive()) {
        items += GeoTowerBreadcrumbItem(
            label = stringResource(R.string.help_topic_title_home),
            icon = Icons.Default.Home,
            onClick = onHome,
            key = "home"
        )
    }
    items += if (applyMapFilters) {
        GeoTowerBreadcrumbItem(
            label = stringResource(R.string.nav_map),
            icon = Icons.Default.Map,
            onClick = onContext,
            key = "map"
        )
    } else {
        GeoTowerBreadcrumbItem(
            label = stringResource(R.string.nav_near_antennas),
            icon = Icons.Default.MyLocation,
            onClick = onContext,
            key = "emitters"
        )
    }
    return items
}

@Composable
internal fun RowScope.AnimatedSplitPane(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedSplitPane(
        visible = visible,
        modifier = Modifier.weight(1f).fillMaxHeight(),
        content = content
    )
}

@Composable
internal fun AnimatedSplitPane(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
        ),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
        ),
        modifier = modifier
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Box(modifier = Modifier.weight(1f).clipToBounds()) {
                content()
            }
        }
    }
}

@Composable
internal fun SiteDetailPane(
    navController: NavController,
    repository: AnfrRepository,
    antennaId: String,
    applyMapFilters: Boolean = false,
    onClose: () -> Unit,
    onOpenElevation: (String) -> Unit,
    onOpenElevationFh: (String, String, Double, Double) -> Unit = { _, _, _, _ -> },
    onOpenThroughput: (String) -> Unit,
    onOpenCoverage: (String) -> Unit,
    onOpenFrequencyReference: () -> Unit = {}
) {
    SiteDetailScreen(
        navController = navController,
        repository = repository,
        antennaId = antennaId,
        applyMapFilters = applyMapFilters,
        isSplitScreen = true,
        showBreadcrumb = false,
        onCloseSplitScreen = onClose,
        onOpenElevationProfile = onOpenElevation,
        onOpenElevationProfileFh = onOpenElevationFh,
        onOpenThroughputCalculator = onOpenThroughput,
        onOpenTheoreticalCoverage = onOpenCoverage,
        onOpenFrequencyReference = onOpenFrequencyReference
    )
}

@Composable
internal fun ElevationProfilePane(
    navController: NavController,
    repository: AnfrRepository,
    antennaId: String,
    peerId: String? = null,
    peerLat: Double? = null,
    peerLon: Double? = null,
    onClose: () -> Unit
) {
    ElevationProfileScreen(
        navController = navController,
        repository = repository,
        antennaId = antennaId,
        isSplitScreen = true,
        showBreadcrumb = false,
        onCloseSplitScreen = onClose,
        peerLat = peerLat,
        peerLon = peerLon,
        peerId = peerId
    )
}

@Composable
internal fun ThroughputCalculatorPane(
    navController: NavController,
    repository: AnfrRepository,
    antennaId: String,
    onClose: () -> Unit
) {
    ThroughputCalculatorScreen(
        navController = navController,
        repository = repository,
        antennaId = antennaId,
        isSplitScreen = true,
        showBreadcrumb = false,
        onCloseSplitScreen = onClose
    )
}

@Composable
internal fun TheoreticalCoveragePane(
    navController: NavController,
    repository: AnfrRepository,
    antennaId: String,
    onClose: () -> Unit
) {
    TheoreticalCoverageScreen(
        navController = navController,
        repository = repository,
        idAnfr = antennaId,
        isSplitScreen = true,
        showBreadcrumb = false,
        onCloseSplitScreen = onClose
    )
}

@Composable
internal fun FrequencyReferencePane(
    navController: NavController,
    onClose: () -> Unit
) {
    FrequencyReferenceScreen(
        navController = navController,
        isSplitScreen = true,
        showBreadcrumb = false,
        onCloseSplitScreen = onClose
    )
}
