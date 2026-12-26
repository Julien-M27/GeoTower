package fr.geotower.ui.screens.stats

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import fr.geotower.data.AnfrRepository
import fr.geotower.data.RadioRepository
import fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo
import fr.geotower.ui.screens.changes.CHANGES_MAP_ROUTE
import fr.geotower.ui.screens.changes.ChangesMapScreen
import fr.geotower.ui.screens.emitters.AnimatedSplitPane
import fr.geotower.ui.screens.map.MapSupportWrapperScreen
import fr.geotower.ui.screens.map.MapViewModel
import fr.geotower.utils.AppConfig
import fr.geotower.utils.MapFilterDefaults

@Composable
private fun splitDisplayEnabled(): Boolean {
    val configuration = LocalConfiguration.current
    return AppConfig.splitDisplayEnabled(
        style = AppConfig.effectiveDisplayStyle(),
        smallestDimensionDp = minOf(configuration.screenWidthDp, configuration.screenHeightDp)
    )
}

/**
 * Enveloppe [StatisticsScreen] pour les grands écrans (tablette, fold déplié).
 * Quand l'utilisateur clique sur la carte des évolutions ou sur une colonne de statistique,
 * la page des statistiques se réduit sur la gauche (50%) et la carte s'ouvre dans un
 * volet latéral animé sur la droite (50%).
 */
@Composable
fun StatisticsWrapperScreen(
    navController: NavController,
    repository: AnfrRepository,
    radioRepository: RadioRepository,
    mapViewModel: MapViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val splitDisplay = splitDisplayEnabled()
    val adaptiveInfo = LocalGeoTowerAdaptiveInfo.current
    val preferredLeftFraction = if (adaptiveInfo.isBookPosture || adaptiveInfo.isSeparatingFold) {
        adaptiveInfo.preferredLeftPaneFraction(0.5f)
    } else {
        0.5f
    }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE) }
    var isChangesMapSplitOpen by rememberSaveable { mutableStateOf(false) }
    var activeStatsFilterId by rememberSaveable { mutableStateOf<String?>(null) }
    var isDepartmentStatsOpen by rememberSaveable { mutableStateOf(false) }
    var selectedDeptCode by rememberSaveable { mutableStateOf<String?>(null) }
    var activeDeptAdminArea by rememberSaveable { mutableStateOf<String?>(null) }

    val isChangesSplitActive = splitDisplay && isChangesMapSplitOpen
    val isStatsSplitActive = splitDisplay && !activeStatsFilterId.isNullOrBlank()
    val isDeptSplitActive = splitDisplay && isDepartmentStatsOpen
    val isSplitActive = isChangesSplitActive || isStatsSplitActive || isDeptSplitActive
    val leftWidthFraction by animateFloatAsState(
        targetValue = if (isSplitActive) preferredLeftFraction else 1f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "stats_split_anim"
    )
    val layoutDirection = LocalLayoutDirection.current

    fun closeStatsSplit() {
        val currentId = activeStatsFilterId
        activeStatsFilterId = null
        if (!currentId.isNullOrBlank()) {
            MapFilterDefaults.endTemporarySession(currentId, prefs)
        }
    }

    fun closeDeptSplit() {
        activeDeptAdminArea = null
        selectedDeptCode = null
        isDepartmentStatsOpen = false
    }

    DisposableEffect(Unit) {
        onDispose {
            val currentId = activeStatsFilterId
            if (!currentId.isNullOrBlank()) {
                MapFilterDefaults.endTemporarySession(currentId, prefs)
            }
        }
    }

    BackHandler(enabled = isSplitActive) {
        when {
            !activeDeptAdminArea.isNullOrBlank() -> activeDeptAdminArea = null
            selectedDeptCode != null -> selectedDeptCode = null
            isDepartmentStatsOpen -> isDepartmentStatsOpen = false
            else -> {
                isChangesMapSplitOpen = false
                closeStatsSplit()
            }
        }
    }

    val isDeptMapRight = isDeptSplitActive && !activeDeptAdminArea.isNullOrBlank()
    val isDeptDetailRight = isDeptSplitActive && !isDeptMapRight && selectedDeptCode != null
    val isDeptListRight = isDeptSplitActive && !isDeptMapRight && !isDeptDetailRight

    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth(leftWidthFraction)
                .fillMaxHeight()
                .padding(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    top = contentPadding.calculateTopPadding(),
                    end = if (isSplitActive) 0.dp else contentPadding.calculateEndPadding(layoutDirection),
                    bottom = contentPadding.calculateBottomPadding()
                )
        ) {
            when {
                isDeptMapRight && selectedDeptCode != null -> {
                    DepartmentStatDetailScreen(
                        navController = navController,
                        repository = repository,
                        deptCode = selectedDeptCode!!,
                        onOpenDepartmentMap = { code -> activeDeptAdminArea = adminAreaRouteArg(fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value, code) },
                        onBackOverride = {
                            activeDeptAdminArea = null
                            selectedDeptCode = null
                        }
                    )
                }
                isDeptMapRight -> {
                    DepartmentStatsScreen(
                        navController = navController,
                        repository = repository,
                        selectedDeptCode = selectedDeptCode,
                        onSelectDepartment = { code ->
                            activeDeptAdminArea = null
                            selectedDeptCode = code
                        },
                        onOpenDepartmentMap = { code ->
                            selectedDeptCode = null
                            activeDeptAdminArea = adminAreaRouteArg(fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value, code)
                        },
                        onBackOverride = { closeDeptSplit() }
                    )
                }
                isDeptDetailRight -> {
                    DepartmentStatsScreen(
                        navController = navController,
                        repository = repository,
                        selectedDeptCode = selectedDeptCode,
                        onSelectDepartment = { code ->
                            activeDeptAdminArea = null
                            selectedDeptCode = code
                        },
                        onOpenDepartmentMap = { code ->
                            selectedDeptCode = code
                            activeDeptAdminArea = adminAreaRouteArg(fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value, code)
                        },
                        onBackOverride = { closeDeptSplit() }
                    )
                }
                else -> {
                    StatisticsScreen(
                        navController = navController,
                        repository = repository,
                        onOpenChangesMap = {
                            if (splitDisplay) {
                                closeStatsSplit()
                                closeDeptSplit()
                                isChangesMapSplitOpen = !isChangesMapSplitOpen
                            } else {
                                navController.navigate(CHANGES_MAP_ROUTE)
                            }
                        },
                        isChangesMapOpen = isChangesSplitActive,
                        isDepartmentStatsOpen = isDeptSplitActive,
                        onOpenStatsMap = if (splitDisplay) {
                            { newSessionId ->
                                val previousId = activeStatsFilterId
                                isChangesMapSplitOpen = false
                                closeDeptSplit()
                                activeStatsFilterId = newSessionId
                                if (!previousId.isNullOrBlank() && previousId != newSessionId) {
                                    MapFilterDefaults.endTemporarySession(previousId, prefs)
                                }
                            }
                        } else {
                            null
                        },
                        onOpenDepartmentStats = if (splitDisplay) {
                            {
                                isChangesMapSplitOpen = false
                                closeStatsSplit()
                                activeDeptAdminArea = null
                                selectedDeptCode = null
                                isDepartmentStatsOpen = !isDepartmentStatsOpen
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        AnimatedSplitPane(visible = isChangesSplitActive) {
            ChangesMapScreen(
                navController = navController,
                isSplitScreen = true,
                onCloseSplitScreen = { isChangesMapSplitOpen = false },
                onOpenSupportDetail = { supId ->
                    navController.navigate("support_detail/$supId")
                }
            )
        }

        AnimatedSplitPane(visible = isStatsSplitActive) {
            val statsId = activeStatsFilterId
            if (!statsId.isNullOrBlank()) {
                MapSupportWrapperScreen(
                    navController = navController,
                    viewModel = mapViewModel,
                    repository = repository,
                    radioRepository = radioRepository,
                    statsFilterId = statsId,
                    onCloseSplitScreen = { closeStatsSplit() }
                )
            }
        }

        AnimatedSplitPane(visible = isDeptListRight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = contentPadding.calculateTopPadding(),
                        end = contentPadding.calculateEndPadding(layoutDirection),
                        bottom = contentPadding.calculateBottomPadding()
                    )
            ) {
                DepartmentStatsScreen(
                    navController = navController,
                    repository = repository,
                    selectedDeptCode = selectedDeptCode,
                    onSelectDepartment = { code ->
                        activeDeptAdminArea = null
                        selectedDeptCode = code
                    },
                    onOpenDepartmentMap = { code ->
                        selectedDeptCode = null
                        activeDeptAdminArea = adminAreaRouteArg(fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value, code)
                    },
                    onBackOverride = { isDepartmentStatsOpen = false }
                )
            }
        }

        AnimatedSplitPane(visible = isDeptDetailRight) {
            val deptCode = selectedDeptCode
            if (deptCode != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = contentPadding.calculateTopPadding(),
                            end = contentPadding.calculateEndPadding(layoutDirection),
                            bottom = contentPadding.calculateBottomPadding()
                        )
                ) {
                    DepartmentStatDetailScreen(
                        navController = navController,
                        repository = repository,
                        deptCode = deptCode,
                        onOpenDepartmentMap = { code -> activeDeptAdminArea = adminAreaRouteArg(fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value, code) },
                        onBackOverride = { selectedDeptCode = null }
                    )
                }
            }
        }

        AnimatedSplitPane(visible = isDeptMapRight) {
            val area = activeDeptAdminArea
            if (!area.isNullOrBlank()) {
                MapSupportWrapperScreen(
                    navController = navController,
                    viewModel = mapViewModel,
                    repository = repository,
                    radioRepository = radioRepository,
                    adminArea = area,
                    onCloseSplitScreen = { activeDeptAdminArea = null }
                )
            }
        }
    }
}

/**
 * Enveloppe [FrequencyStatsDetailScreen] pour ouvrir la carte des statistiques en volet
 * latéral sur grand écran (tablette, fold déplié).
 */
@Composable
fun FrequencyStatsWrapperScreen(
    navController: NavController,
    repository: AnfrRepository,
    radioRepository: RadioRepository,
    mapViewModel: MapViewModel,
    tech: String,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    StatsSplitPaneHost(
        navController = navController,
        repository = repository,
        radioRepository = radioRepository,
        mapViewModel = mapViewModel,
        contentPadding = contentPadding
    ) { _, _, onOpenStatsMap ->
        FrequencyStatsDetailScreen(
            navController = navController,
            repository = repository,
            tech = tech,
            onOpenStatsMap = onOpenStatsMap
        )
    }
}

@Composable
private fun StatsSplitPaneHost(
    navController: NavController,
    repository: AnfrRepository,
    radioRepository: RadioRepository,
    mapViewModel: MapViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable (
        onOpenChangesMap: () -> Unit,
        isChangesMapOpen: Boolean,
        onOpenStatsMap: ((String) -> Unit)?
    ) -> Unit
) {
    val splitDisplay = splitDisplayEnabled()
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(fr.geotower.utils.PreferenceStores.APP, Context.MODE_PRIVATE) }
    var isChangesMapSplitOpen by rememberSaveable { mutableStateOf(false) }
    var activeStatsFilterId by rememberSaveable { mutableStateOf<String?>(null) }

    val isChangesSplitActive = splitDisplay && isChangesMapSplitOpen
    val isStatsSplitActive = splitDisplay && !activeStatsFilterId.isNullOrBlank()
    val isSplitActive = isChangesSplitActive || isStatsSplitActive
    val leftWidthFraction by animateFloatAsState(
        targetValue = if (isSplitActive) 0.5f else 1f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "stats_split_anim"
    )
    val layoutDirection = LocalLayoutDirection.current

    fun closeStatsSplit() {
        val currentId = activeStatsFilterId
        activeStatsFilterId = null
        if (!currentId.isNullOrBlank()) {
            MapFilterDefaults.endTemporarySession(currentId, prefs)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val currentId = activeStatsFilterId
            if (!currentId.isNullOrBlank()) {
                MapFilterDefaults.endTemporarySession(currentId, prefs)
            }
        }
    }

    BackHandler(enabled = isSplitActive) {
        isChangesMapSplitOpen = false
        closeStatsSplit()
    }

    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth(leftWidthFraction)
                .fillMaxHeight()
                .padding(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    top = contentPadding.calculateTopPadding(),
                    end = if (isSplitActive) 0.dp else contentPadding.calculateEndPadding(layoutDirection),
                    bottom = contentPadding.calculateBottomPadding()
                )
        ) {
            content(
                {
                    if (splitDisplay) {
                        closeStatsSplit()
                        isChangesMapSplitOpen = !isChangesMapSplitOpen
                    } else {
                        navController.navigate(CHANGES_MAP_ROUTE)
                    }
                },
                isChangesSplitActive,
                if (splitDisplay) {
                    { newSessionId ->
                        val previousId = activeStatsFilterId
                        isChangesMapSplitOpen = false
                        activeStatsFilterId = newSessionId
                        if (!previousId.isNullOrBlank() && previousId != newSessionId) {
                            MapFilterDefaults.endTemporarySession(previousId, prefs)
                        }
                    }
                } else {
                    null
                }
            )
        }

        AnimatedSplitPane(visible = isChangesSplitActive) {
            ChangesMapScreen(
                navController = navController,
                isSplitScreen = true,
                onCloseSplitScreen = { isChangesMapSplitOpen = false },
                onOpenSupportDetail = { supId ->
                    navController.navigate("support_detail/$supId")
                }
            )
        }

        AnimatedSplitPane(visible = isStatsSplitActive) {
            val statsId = activeStatsFilterId
            if (!statsId.isNullOrBlank()) {
                MapSupportWrapperScreen(
                    navController = navController,
                    viewModel = mapViewModel,
                    repository = repository,
                    radioRepository = radioRepository,
                    statsFilterId = statsId,
                    onCloseSplitScreen = { closeStatsSplit() }
                )
            }
        }
    }
}

/**
 * Enveloppe [DepartmentStatsScreen] pour les grands écrans (tablette, fold déplié) :
 * la liste reste à gauche et la fiche du département ou la carte filtrée s'ouvre à droite.
 */
@Composable
fun DepartmentStatsWrapperScreen(
    navController: NavController,
    repository: AnfrRepository,
    radioRepository: RadioRepository,
    mapViewModel: MapViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val splitDisplay = splitDisplayEnabled()
    val adaptiveInfo = LocalGeoTowerAdaptiveInfo.current
    val preferredLeftFraction = if (adaptiveInfo.isBookPosture || adaptiveInfo.isSeparatingFold) {
        adaptiveInfo.preferredLeftPaneFraction(0.5f)
    } else {
        0.5f
    }
    var selectedDeptCode by rememberSaveable { mutableStateOf<String?>(null) }
    var activeAdminArea by rememberSaveable { mutableStateOf<String?>(null) }

    val isDeptDetailSplitActive = splitDisplay && selectedDeptCode != null && activeAdminArea.isNullOrBlank()
    val isMapSplitActive = splitDisplay && !activeAdminArea.isNullOrBlank()
    val isSplitActive = isDeptDetailSplitActive || isMapSplitActive
    val leftWidthFraction by animateFloatAsState(
        targetValue = if (isSplitActive) preferredLeftFraction else 1f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "dept_stats_split_anim"
    )
    val layoutDirection = LocalLayoutDirection.current

    BackHandler(enabled = isSplitActive) {
        if (!activeAdminArea.isNullOrBlank()) {
            activeAdminArea = null
        } else {
            selectedDeptCode = null
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth(leftWidthFraction)
                .fillMaxHeight()
                .padding(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    top = contentPadding.calculateTopPadding(),
                    end = if (isSplitActive) 0.dp else contentPadding.calculateEndPadding(layoutDirection),
                    bottom = contentPadding.calculateBottomPadding()
                )
        ) {
            DepartmentStatsScreen(
                navController = navController,
                repository = repository,
                selectedDeptCode = if (isSplitActive) selectedDeptCode else null,
                onSelectDepartment = if (splitDisplay) {
                    { deptCode ->
                        activeAdminArea = null
                        selectedDeptCode = deptCode
                    }
                } else {
                    null
                },
                onOpenDepartmentMap = if (splitDisplay) {
                    { deptCode ->
                        selectedDeptCode = deptCode
                        activeAdminArea = adminAreaRouteArg(fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value, deptCode)
                    }
                } else {
                    null
                }
            )
        }

        AnimatedSplitPane(visible = isDeptDetailSplitActive) {
            val deptCode = selectedDeptCode
            if (deptCode != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = contentPadding.calculateTopPadding(),
                            end = contentPadding.calculateEndPadding(layoutDirection),
                            bottom = contentPadding.calculateBottomPadding()
                        )
                ) {
                    DepartmentStatDetailScreen(
                        navController = navController,
                        repository = repository,
                        deptCode = deptCode,
                        onOpenDepartmentMap = { code ->
                            activeAdminArea = adminAreaRouteArg(fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value, code)
                        },
                        onBackOverride = {
                            selectedDeptCode = null
                        }
                    )
                }
            }
        }

        AnimatedSplitPane(visible = isMapSplitActive) {
            val area = activeAdminArea
            if (!area.isNullOrBlank()) {
                MapSupportWrapperScreen(
                    navController = navController,
                    viewModel = mapViewModel,
                    repository = repository,
                    radioRepository = radioRepository,
                    adminArea = area,
                    onCloseSplitScreen = { activeAdminArea = null }
                )
            }
        }
    }
}

/**
 * Enveloppe [DepartmentStatDetailScreen] pour ouvrir la carte filtrée sur le département
 * en volet latéral sur grand écran (tablette, fold déplié).
 */
@Composable
fun DepartmentStatDetailWrapperScreen(
    navController: NavController,
    repository: AnfrRepository,
    radioRepository: RadioRepository,
    mapViewModel: MapViewModel,
    deptCode: String,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val splitDisplay = splitDisplayEnabled()
    val adaptiveInfo = LocalGeoTowerAdaptiveInfo.current
    val preferredLeftFraction = if (adaptiveInfo.isBookPosture || adaptiveInfo.isSeparatingFold) {
        adaptiveInfo.preferredLeftPaneFraction(0.5f)
    } else {
        0.5f
    }
    var activeAdminArea by rememberSaveable { mutableStateOf<String?>(null) }

    val isMapSplitActive = splitDisplay && !activeAdminArea.isNullOrBlank()
    val leftWidthFraction by animateFloatAsState(
        targetValue = if (isMapSplitActive) preferredLeftFraction else 1f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "dept_detail_split_anim"
    )
    val layoutDirection = LocalLayoutDirection.current

    BackHandler(enabled = isMapSplitActive) {
        activeAdminArea = null
    }

    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth(leftWidthFraction)
                .fillMaxHeight()
                .padding(
                    start = contentPadding.calculateStartPadding(layoutDirection),
                    top = contentPadding.calculateTopPadding(),
                    end = if (isMapSplitActive) 0.dp else contentPadding.calculateEndPadding(layoutDirection),
                    bottom = contentPadding.calculateBottomPadding()
                )
        ) {
            DepartmentStatDetailScreen(
                navController = navController,
                repository = repository,
                deptCode = deptCode,
                onOpenDepartmentMap = if (splitDisplay) {
                    { code ->
                        activeAdminArea = adminAreaRouteArg(fr.geotower.data.db.DatabaseCountryStore.activeCountryState.value, code)
                    }
                } else {
                    null
                }
            )
        }

        AnimatedSplitPane(visible = isMapSplitActive) {
            val area = activeAdminArea
            if (!area.isNullOrBlank()) {
                MapSupportWrapperScreen(
                    navController = navController,
                    viewModel = mapViewModel,
                    repository = repository,
                    radioRepository = radioRepository,
                    adminArea = area,
                    onCloseSplitScreen = { activeAdminArea = null }
                )
            }
        }
    }
}
