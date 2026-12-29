package fr.geotower.ui.screens.more

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import fr.geotower.ui.screens.fh.FH_MAP_ROUTE
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import fr.geotower.BuildConfig
import fr.geotower.R
import fr.geotower.data.notifications.NotificationHistoryStore
import fr.geotower.services.LiveTrackingController
import fr.geotower.ui.components.AppLogoImage
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.ui.screens.home.AboutSection
import fr.geotower.ui.screens.home.HomeAboutLink
import fr.geotower.ui.screens.home.HomeHelpCornerTargets
import fr.geotower.ui.screens.home.HomeHelpFab
import fr.geotower.ui.screens.home.HomeMenuSlot
import fr.geotower.ui.screens.home.HomeNotificationsButton
import fr.geotower.ui.screens.home.HomeQuitButton
import fr.geotower.ui.screens.home.MenuButton
import fr.geotower.ui.screens.home.homeHelpAlignment
import fr.geotower.ui.screens.home.homeHelpCornerPadding
import fr.geotower.ui.screens.home.homeHelpStackOffset
import fr.geotower.ui.screens.home.homeMenuButtonShape
import fr.geotower.ui.screens.home.rememberHomeHelpDragState
import fr.geotower.ui.screens.home.rememberHomeMenuReorderState
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppIconManager
import fr.geotower.utils.AppLogoDrawingResources
import fr.geotower.utils.HomePrefs
import fr.geotower.utils.LocationReadiness
import fr.geotower.utils.OperatorLogos
import fr.geotower.utils.PreferenceStores
import fr.geotower.utils.rememberLocationReadinessState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class MoreMenuEntry(
    val id: String,
    val shape: Shape = RectangleShape,
    val slotModifier: Modifier = Modifier,
    val content: @Composable () -> Unit
)

@Composable
fun MoreScreen(navController: NavController) {
    val uiStyle = LocalGeoTowerUiStyle.current
    val sizing = uiStyle.sizing
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    val safeBackNavigation = rememberSafeBackNavigation(navController)
    val safeClick = rememberSafeClick()
    val scope = rememberCoroutineScope()
    val activity = LocalActivity.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        if (!AppConfig.isBottomNavActive()) {
            navController.navigate("home") {
                popUpTo("more") { inclusive = true }
            }
        }
    }

    BackHandler(enabled = !safeBackNavigation.isLocked) {
        safeBackNavigation.navigateBack()
    }

    val onQuit: () -> Unit = {
        safeClick {
            LiveTrackingController.stop(context)
            activity?.finishAndRemoveTask()
        }
    }

    var unreadNotifications by remember { mutableStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    val count = withContext(Dispatchers.IO) {
                        NotificationHistoryStore.unreadCount(context)
                    }
                    unreadNotifications = count
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val buttonBgColor = if (uiStyle.useOneUi) {
        uiStyle.bubbleColor
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    val paleColor = if (uiStyle.isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val onPaleColor = if (uiStyle.isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer

    val moreOrder by AppConfig.moreOrder
    val showLogo by AppConfig.moreShowLogo
    val showAbout by AppConfig.moreShowAbout
    val showHelp by AppConfig.moreShowHelp
    val showCompass by AppConfig.moreShowCompass
    val locationReadiness by rememberLocationReadinessState()
    val isLocationReady = locationReadiness == LocationReadiness.Ready
    val showNearby = AppConfig.moreShowNearby.value && isLocationReady
    val showMap by AppConfig.moreShowMap
    val showTrips by AppConfig.moreShowTrips
    val showFhMap by AppConfig.moreShowFhMap
    val showStats by AppConfig.moreShowStats
    val showSpeedtestFab = prefs.getBoolean("show_home_speedtests", true)
    val showUploadQueueFab = prefs.getBoolean("show_home_upload_queue", true) && !AppConfig.blockCommunityAndUpdates()
    val reorderEnabled = AppConfig.moreLongPressReorder.value

    val helpButtonPosition by AppConfig.homeHelpPosition
    val helpButtonAlignment = homeHelpAlignment(helpButtonPosition)
    val helpButtonPadding = homeHelpCornerPadding(helpButtonPosition, sizing)
    val speedtestButtonPosition by AppConfig.homeSpeedtestPosition
    val speedtestButtonAlignment = homeHelpAlignment(speedtestButtonPosition)
    val speedtestButtonPadding = homeHelpCornerPadding(speedtestButtonPosition, sizing)
    val uploadQueueButtonPosition by AppConfig.homeUploadQueuePosition
    val uploadQueueButtonAlignment = homeHelpAlignment(uploadQueueButtonPosition)
    val uploadQueueButtonPadding = homeHelpCornerPadding(uploadQueueButtonPosition, sizing)

    var cornerStackOrder by remember {
        val saved = prefs.getString("home_corner_stack_order", "help,speedtests,upload_queue")
            .orEmpty()
            .split(",")
            .filter { it in setOf("help", "speedtests", "upload_queue") }
        val normalized = (saved + listOf("help", "speedtests", "upload_queue")).distinct()
        mutableStateOf(normalized)
    }
    var lastDroppedCornerButtonId by remember { mutableStateOf<String?>(null) }

    val occupiedForHelp = buildMap<String, Int> {
        if (showSpeedtestFab) put(speedtestButtonPosition, (get(speedtestButtonPosition) ?: 0) + 1)
        if (showUploadQueueFab) put(uploadQueueButtonPosition, (get(uploadQueueButtonPosition) ?: 0) + 1)
    }
    val occupiedForSpeedtest = buildMap<String, Int> {
        if (showHelp) put(helpButtonPosition, (get(helpButtonPosition) ?: 0) + 1)
        if (showUploadQueueFab) put(uploadQueueButtonPosition, (get(uploadQueueButtonPosition) ?: 0) + 1)
    }
    val occupiedForUploadQueue = buildMap<String, Int> {
        if (showHelp) put(helpButtonPosition, (get(helpButtonPosition) ?: 0) + 1)
        if (showSpeedtestFab) put(speedtestButtonPosition, (get(speedtestButtonPosition) ?: 0) + 1)
    }

    fun moveCornerButtonToSlot(id: String, targetCorner: String, targetSlotIndex: Int) {
        val othersInTarget = cornerStackOrder.filter { otherId ->
            otherId != id && when (otherId) {
                "help" -> showHelp && helpButtonPosition == targetCorner
                "speedtests" -> showSpeedtestFab && speedtestButtonPosition == targetCorner
                "upload_queue" -> showUploadQueueFab && uploadQueueButtonPosition == targetCorner
                else -> false
            }
        }
        val rest = cornerStackOrder.filter { it != id }
        val next = if (othersInTarget.isEmpty()) {
            rest + id
        } else {
            val clamped = targetSlotIndex.coerceIn(0, othersInTarget.size)
            val reorderedTarget = othersInTarget.toMutableList().apply { add(clamped, id) }
            val targetSet = reorderedTarget.toSet()
            cornerStackOrder.filter { it !in targetSet } + reorderedTarget
        }
        lastDroppedCornerButtonId = id
        cornerStackOrder = next
        prefs.edit().putString("home_corner_stack_order", next.joinToString(",")).apply()
    }

    val helpDragState = rememberHomeHelpDragState(
        occupiedCountsProvider = { occupiedForHelp },
        ownCornerProvider = { helpButtonPosition },
        onDropSlot = { corner, slotIndex ->
            moveCornerButtonToSlot("help", corner, slotIndex)
            AppConfig.setHomeHelpPosition(prefs, corner)
        }
    )
    val speedtestDragState = rememberHomeHelpDragState(
        occupiedCountsProvider = { occupiedForSpeedtest },
        ownCornerProvider = { speedtestButtonPosition },
        onDropSlot = { corner, slotIndex ->
            moveCornerButtonToSlot("speedtests", corner, slotIndex)
            AppConfig.setHomeSpeedtestPosition(prefs, corner)
        }
    )
    val uploadQueueDragState = rememberHomeHelpDragState(
        occupiedCountsProvider = { occupiedForUploadQueue },
        ownCornerProvider = { uploadQueueButtonPosition },
        onDropSlot = { corner, slotIndex ->
            moveCornerButtonToSlot("upload_queue", corner, slotIndex)
            AppConfig.setHomeUploadQueuePosition(prefs, corner)
        }
    )
    val canDragHelpButton = AppConfig.moreLongPressReorder.value

    val logoResId by AppIconManager.currentIconRes
    val homeLogoChoice = prefs.getString("home_logo_choice", "app") ?: "app"
    val appLogoDrawingChoice by AppConfig.appLogoDrawingChoice
    val appLogoDrawingResId = AppLogoDrawingResources.resolve(appLogoDrawingChoice, logoResId, uiStyle.isDark)
    val displayLogoResId = if (homeLogoChoice == "app") {
        appLogoDrawingResId
    } else {
        OperatorLogos.homeLogoChoiceRes(homeLogoChoice, appLogoDrawingResId)
    }

    val versionText = stringResource(R.string.common_version)
    val appVersion = "$versionText ${BuildConfig.VERSION_NAME}"

    val entries = mutableListOf<MoreMenuEntry>()
    val menuButtonShape = homeMenuButtonShape(sizing, uiStyle.useOneUi)
    val logoShape = RoundedCornerShape(24.dp)
    val aboutLinkShape = ButtonDefaults.textShape

    moreOrder.forEach { pageId ->
        when (pageId) {
            "logo" -> {
                if (showLogo) {
                    entries.add(
                        MoreMenuEntry(
                            id = pageId,
                            shape = logoShape,
                            slotModifier = Modifier.padding(vertical = sizing.spacing(8.dp))
                        ) {
                            AppLogoImage(
                                resId = displayLogoResId,
                                modifier = Modifier
                                    .size(sizing.component(150.dp))
                                    .clip(logoShape)
                            )
                        }
                    )
                }
            }
            "settings" -> {
                entries.add(MoreMenuEntry(pageId, shape = menuButtonShape) {
                    MenuButton(
                        text = stringResource(R.string.nav_settings),
                        icon = Icons.Default.Settings,
                        color = buttonBgColor,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        useOneUi = uiStyle.useOneUi,
                        fillWidth = true,
                        onClick = { navController.navigate("settings") }
                    )
                })
            }
            "about" -> {
                if (showAbout) {
                    entries.add(MoreMenuEntry(pageId, shape = aboutLinkShape) {
                        HomeAboutLink(fillWidth = false) {
                            navController.navigate("about")
                        }
                    })
                }
            }
            "fh_map" -> {
                if (showFhMap) {
                    entries.add(MoreMenuEntry(pageId, shape = menuButtonShape) {
                        MenuButton(
                            text = stringResource(R.string.fh_map_title),
                            icon = Icons.Default.Timeline,
                            color = buttonBgColor,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            useOneUi = uiStyle.useOneUi,
                            fillWidth = true,
                            onClick = { navController.navigate(FH_MAP_ROUTE) { launchSingleTop = true } }
                        )
                    })
                }
            }
            "compass" -> {
                if (showCompass && AppConfig.hasCompass.value) {
                    entries.add(MoreMenuEntry(pageId, shape = menuButtonShape) {
                        MenuButton(
                            text = stringResource(R.string.nav_compass),
                            icon = Icons.Default.Explore,
                            color = buttonBgColor,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            useOneUi = uiStyle.useOneUi,
                            fillWidth = true,
                            onClick = { navController.navigate("compass") }
                        )
                    })
                }
            }
            "nearby" -> {
                if (showNearby) {
                    entries.add(MoreMenuEntry(pageId, shape = menuButtonShape) {
                        MenuButton(
                            text = stringResource(R.string.bottom_nav_nearby),
                            icon = Icons.Default.MyLocation,
                            color = buttonBgColor,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            useOneUi = uiStyle.useOneUi,
                            fillWidth = true,
                            onClick = { navController.navigate("emitters") }
                        )
                    })
                }
            }
            "map" -> {
                if (showMap) {
                    entries.add(MoreMenuEntry(pageId, shape = menuButtonShape) {
                        MenuButton(
                            text = stringResource(R.string.bottom_nav_map),
                            icon = Icons.Default.Map,
                            color = buttonBgColor,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            useOneUi = uiStyle.useOneUi,
                            fillWidth = true,
                            onClick = { navController.navigate("map") }
                        )
                    })
                }
            }
            "trips" -> {
                if (showTrips) {
                    entries.add(MoreMenuEntry(pageId, shape = menuButtonShape) {
                        MenuButton(
                            text = stringResource(R.string.bottom_nav_trips),
                            icon = Icons.Default.Route,
                            color = buttonBgColor,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            useOneUi = uiStyle.useOneUi,
                            fillWidth = true,
                            onClick = { navController.navigate("trips") }
                        )
                    })
                }
            }
            "stats" -> {
                if (showStats) {
                    entries.add(MoreMenuEntry(pageId, shape = menuButtonShape) {
                        MenuButton(
                            text = stringResource(R.string.bottom_nav_stats),
                            icon = Icons.Default.BarChart,
                            color = buttonBgColor,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            useOneUi = uiStyle.useOneUi,
                            fillWidth = true,
                            onClick = { navController.navigate("stats") }
                        )
                    })
                }
            }
        }
    }

    val reorderState = rememberHomeMenuReorderState(entries.map { it.id }) { visibleOrder ->
        AppConfig.setMoreOrder(prefs, HomePrefs.reorderVisible(moreOrder, visibleOrder))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                bottom = fr.geotower.ui.components.geoTowerBottomContentPadding(
                    defaultBottomPadding = sizing.spacing(24.dp),
                    bottomBarExtraPadding = sizing.spacing(16.dp)
                )
            )
    ) {
        fr.geotower.ui.components.HomeStatusBanners(navController = navController)

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onGloballyPositioned {
                    helpDragState.onContentPositioned(it)
                    speedtestDragState.onContentPositioned(it)
                    uploadQueueDragState.onContentPositioned(it)
                }
        ) {
            val minHeight = maxHeight

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    GeoTowerBackTopBar(
                        modifier = Modifier.padding(top = sizing.spacing(4.dp)),
                        title = stringResource(R.string.bottom_nav_more),
                        onBack = { safeBackNavigation.navigateBack() },
                        showBackButton = false,
                        backgroundColor = MaterialTheme.colorScheme.background,
                        navigationIcon = {
                            HomeNotificationsButton(
                                unreadCount = unreadNotifications,
                                onClick = {
                                    safeClick {
                                        navController.navigate("notification_history") { launchSingleTop = true }
                                    }
                                }
                            )
                        },
                        actions = {
                            val showQuitButton by AppConfig.homeShowQuitButton
                            if (showQuitButton) {
                                HomeQuitButton(onClick = onQuit)
                            }
                        }
                    )
                },
                containerColor = MaterialTheme.colorScheme.background
            ) { innerPadding ->
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = innerPadding.calculateTopPadding())
                        .padding(horizontal = sizing.spacing(20.dp), vertical = sizing.spacing(16.dp))
                        .heightIn(min = (minHeight - innerPadding.calculateTopPadding() - sizing.spacing(32.dp)).coerceAtLeast(0.dp))
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.weight(1f))

                    Column(
                        modifier = Modifier
                            .widthIn(max = 500.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(sizing.spacing(16.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        entries.forEach { entry ->
                            key(entry.id) {
                                HomeMenuSlot(
                                    state = reorderState,
                                    id = entry.id,
                                    enabled = reorderEnabled && entries.size > 1,
                                    modifier = entry.slotModifier,
                                    shape = entry.shape
                                ) {
                                    entry.content()
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    AboutSection(version = appVersion)
                    Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                }
            }

            HomeHelpCornerTargets(
                state = helpDragState,
                occupiedCornerCounts = occupiedForHelp
            )
            HomeHelpCornerTargets(
                state = speedtestDragState,
                icon = Icons.Default.Speed,
                occupiedCornerCounts = occupiedForSpeedtest
            )
            HomeHelpCornerTargets(
                state = uploadQueueDragState,
                icon = Icons.Default.CloudUpload,
                occupiedCornerCounts = occupiedForUploadQueue
            )

            val activeDragId = when {
                helpDragState.isDragging -> "help"
                speedtestDragState.isDragging -> "speedtests"
                uploadQueueDragState.isDragging -> "upload_queue"
                else -> null
            }
            val activeDragCorner = when (activeDragId) {
                "help" -> helpDragState.hoveredCorner
                "speedtests" -> speedtestDragState.hoveredCorner
                "upload_queue" -> uploadQueueDragState.hoveredCorner
                else -> null
            }
            val activeDragSlot = when (activeDragId) {
                "help" -> helpDragState.hoveredSlotIndex
                "speedtests" -> speedtestDragState.hoveredSlotIndex
                "upload_queue" -> uploadQueueDragState.hoveredSlotIndex
                else -> 0
            }

            @Composable
            fun animatedStackOffsetFor(id: String, corner: String): Dp {
                val visibleInCorner = cornerStackOrder.filter { itemId ->
                    itemId != activeDragId && when (itemId) {
                        "help" -> showHelp && helpButtonPosition == corner
                        "speedtests" -> showSpeedtestFab && speedtestButtonPosition == corner
                        "upload_queue" -> showUploadQueueFab && uploadQueueButtonPosition == corner
                        else -> false
                    }
                }
                val targetOffsetDp = if (id == activeDragId) {
                    val currentVisible = cornerStackOrder.filter { itemId ->
                        when (itemId) {
                            "help" -> showHelp && helpButtonPosition == corner
                            "speedtests" -> showSpeedtestFab && speedtestButtonPosition == corner
                            "upload_queue" -> showUploadQueueFab && uploadQueueButtonPosition == corner
                            else -> false
                        }
                    }
                    homeHelpStackOffset(currentVisible.indexOf(id))
                } else {
                    val baseIndex = visibleInCorner.indexOf(id).coerceAtLeast(0)
                    val pushed = if (activeDragId != null && activeDragCorner == corner && baseIndex >= activeDragSlot) 1 else 0
                    homeHelpStackOffset(baseIndex + pushed)
                }
                return androidx.compose.animation.core.animateDpAsState(
                    targetValue = targetOffsetDp,
                    animationSpec = if (activeDragId == null && id == lastDroppedCornerButtonId) {
                        // Au relâchement, les autres boutons se sont déjà écartés pendant le geste :
                        // le bouton déposé se pose directement sur sa cible sans re-rebondir depuis son ancien rang.
                        androidx.compose.animation.core.snap()
                    } else {
                        androidx.compose.animation.core.spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                        )
                    },
                    label = "moreCornerRepulsion_$id"
                ).value.coerceAtLeast(0.dp)
            }

            if (showHelp) {
                val helpOffset = animatedStackOffsetFor("help", helpButtonPosition)
                HomeHelpFab(
                    state = helpDragState,
                    draggable = canDragHelpButton,
                    containerColor = paleColor,
                    contentColor = onPaleColor,
                    onClick = { safeClick { navController.navigate("help") { launchSingleTop = true } } },
                    modifier = Modifier
                        .align(helpButtonAlignment)
                        .padding(helpButtonPadding)
                        .padding(
                            bottom = if (helpButtonPosition.startsWith("bottom")) helpOffset else 0.dp,
                            top = if (helpButtonPosition.startsWith("top")) helpOffset else 0.dp
                        )
                        .zIndex(if (helpDragState.isDragging) 3f else 2f)
                )
            }

            if (showSpeedtestFab) {
                val speedtestOffset = animatedStackOffsetFor("speedtests", speedtestButtonPosition)
                HomeHelpFab(
                    state = speedtestDragState,
                    draggable = canDragHelpButton,
                    containerColor = paleColor,
                    contentColor = onPaleColor,
                    onClick = { safeClick { navController.navigate("speedtests") { launchSingleTop = true } } },
                    icon = Icons.Default.Speed,
                    label = stringResource(R.string.speedtests_title),
                    modifier = Modifier
                        .align(speedtestButtonAlignment)
                        .padding(speedtestButtonPadding)
                        .padding(
                            bottom = if (speedtestButtonPosition.startsWith("bottom")) speedtestOffset else 0.dp,
                            top = if (speedtestButtonPosition.startsWith("top")) speedtestOffset else 0.dp
                        )
                        .zIndex(if (speedtestDragState.isDragging) 3f else 2f)
                )
            }

            if (showUploadQueueFab) {
                val uploadQueueOffset = animatedStackOffsetFor("upload_queue", uploadQueueButtonPosition)
                HomeHelpFab(
                    state = uploadQueueDragState,
                    draggable = canDragHelpButton,
                    containerColor = paleColor,
                    contentColor = onPaleColor,
                    onClick = { safeClick { navController.navigate("upload_queue") { launchSingleTop = true } } },
                    icon = Icons.Default.CloudUpload,
                    label = stringResource(R.string.upload_queue_title),
                    modifier = Modifier
                        .align(uploadQueueButtonAlignment)
                        .padding(uploadQueueButtonPadding)
                        .padding(
                            bottom = if (uploadQueueButtonPosition.startsWith("bottom")) uploadQueueOffset else 0.dp,
                            top = if (uploadQueueButtonPosition.startsWith("top")) uploadQueueOffset else 0.dp
                        )
                        .zIndex(if (uploadQueueDragState.isDragging) 3f else 2f)
                )
            }
        }
    }
}
