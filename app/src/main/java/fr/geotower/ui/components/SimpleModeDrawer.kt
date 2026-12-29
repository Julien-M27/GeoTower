package fr.geotower.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import fr.geotower.ui.screens.changes.CHANGES_MAP_ROUTE
import fr.geotower.ui.screens.fh.FH_MAP_ROUTE
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.ToggleOff
import androidx.compose.material3.Badge
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.content.Context
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import fr.geotower.data.notifications.NotificationHistoryStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import fr.geotower.R
import fr.geotower.data.api.AppUpdateState
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.services.LiveTrackingController
import fr.geotower.ui.screens.home.HomeMenuSlot
import fr.geotower.ui.screens.home.rememberHomeMenuReorderState
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppIconManager
import fr.geotower.utils.AppLogoDrawingResources
import fr.geotower.utils.GlassEffectMode
import fr.geotower.utils.LocationReadiness
import fr.geotower.utils.PreferenceStores
import fr.geotower.utils.SimpleDrawerPrefs
import fr.geotower.utils.rememberLocationReadinessState
import kotlinx.coroutines.launch

/**
 * Tiroir latéral du mode simplifié.
 *
 * Il remplace l'accueil, qui n'existe plus dans ce mode : la carte est la racine du backstack et
 * ce tiroir est le seul chemin vers les autres pages. Il n'enveloppe donc QUE la carte — le poser
 * autour de tout le NavHost donnerait un tiroir sur des écrans qui ont déjà leur bouton retour.
 *
 * [gesturesEnabled] est volontairement faux : un balayage depuis le bord entre en conflit avec le
 * déplacement de la carte.
 */
/**
 * Largeur du tiroir, en proportion de l'écran plutôt qu'en valeur fixe : sur un grand écran une
 * largeur fixe paraît étriquée, sur un petit elle ne laisse plus voir la carte derrière.
 *
 * Le plancher vaut 300dp — la largeur pour laquelle le titre « GeoTower » tient sur une ligne même
 * avec le curseur de taille d'interface au maximum — et le plafond reprend les 360dp de Material.
 * Sur le plus petit téléphone courant (360dp), le plancher laisse encore 60dp de carte visible,
 * au-dessus des 56dp minimum recommandés.
 */
private const val SIMPLE_MODE_DRAWER_WIDTH_RATIO = 0.75f
private val SIMPLE_MODE_DRAWER_MIN_WIDTH = 300.dp
private val SIMPLE_MODE_DRAWER_MAX_WIDTH = 360.dp

@Composable
private fun rememberSimpleModeDrawerWidth(): Dp {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    return (screenWidthDp * SIMPLE_MODE_DRAWER_WIDTH_RATIO).dp
        .coerceIn(SIMPLE_MODE_DRAWER_MIN_WIDTH, SIMPLE_MODE_DRAWER_MAX_WIDTH)
}

@Composable
fun SimpleModeDrawer(
    navController: NavController,
    drawerState: DrawerState,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalGeoTowerUiStyle.current.isDark
    val glassMode = AppConfig.glassEffectMode
    val isGlassEnabled = glassMode != GlassEffectMode.OFF
    val baseSheetColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val sheetColor = if (isGlassEnabled) {
        val alpha = if (glassMode == GlassEffectMode.LIQUID_GLASS) {
            0.84f + 0.12f * AppConfig.floatingUiOpacityProgress
        } else {
            0.90f + 0.08f * AppConfig.floatingUiOpacityProgress
        }
        baseSheetColor.copy(alpha = alpha)
    } else {
        baseSheetColor
    }
    val glassRimBrush = if (isGlassEnabled) {
        liquidGlassOuterRimBrush(
            isDark = isDark,
            alphaScale = if (glassMode == GlassEffectMode.LIQUID_GLASS) 0.7f else 0.45f
        )
    } else {
        null
    }
    val drawerShape = DrawerDefaults.shape

    // Le worker quotidien n'est pas planifié quand les notifications de mise à jour sont coupées :
    // l'ouverture du tiroir sert de déclencheur de secours (TTL géré par AppUpdateState).
    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            AppUpdateState.refreshIfStale(context)
        }
    }

    val drawerOvershootGuardWidth = 32.dp

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Fermé : aucun geste, un balayage depuis le bord entrerait en conflit avec le déplacement
        // de la carte. Ouvert : gestes actifs — c'est ce qui rend le voile cliquable, Material3
        // ne branche la fermeture au clic sur le voile que si gesturesEnabled est vrai.
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            ModalDrawerSheet(
                drawerShape = drawerShape,
                drawerContainerColor = sheetColor,
                modifier = Modifier
                    .width(rememberSimpleModeDrawerWidth())
                    // Avec MotionScheme.expressive(), l'ouverture du tiroir utilise un ressort
                    // qui dépasse légèrement vers la droite (overshoot) avant de se caler.
                    // Sans extension vers la gauche, ce rebond décolle le tiroir du bord de l'écran
                    // et crée un jour/interstice visible. En prolongeant le fond de 32dp vers la
                    // gauche hors des limites du composant (sans clipping), le bord reste opaque.
                    .graphicsLayer { clip = false }
                    .drawBehind {
                        val guardPx = drawerOvershootGuardWidth.toPx()
                        drawRect(
                            color = sheetColor,
                            topLeft = androidx.compose.ui.geometry.Offset(-guardPx, 0f),
                            size = androidx.compose.ui.geometry.Size(guardPx, size.height)
                        )
                    }
                    .then(
                        if (glassRimBrush != null) {
                            Modifier.border(
                                border = BorderStroke(0.85.dp, glassRimBrush),
                                shape = drawerShape
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                SimpleModeDrawerContent(
                    navController = navController,
                    onCloseDrawer = { scope.launch { drawerState.close() } }
                )
            }
        },
        content = content
    )
}

@Composable
private fun SimpleModeDrawerContent(
    navController: NavController,
    onCloseDrawer: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scrollState = rememberScrollState()
    val safeClick = rememberSafeClick()

    val newerRelease by AppUpdateState.newerRelease

    // Quitter : on coupe le suivi en direct (donc la notification live) avant de fermer l'app.
    // L'Activity vient de LocalActivity et non d'un cast de LocalContext : le GeoTowerLocaleProvider
    // remplace LocalContext par un createConfigurationContext() qui n'a plus l'Activity dans sa
    // chaîne — le cast renverrait null dès qu'une langue est forcée.
    val activity = LocalActivity.current
    val onQuit: () -> Unit = {
        LiveTrackingController.stop(context)
        activity?.finishAndRemoveTask()
    }

    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }
    val simpleDrawerOrder by AppConfig.simpleDrawerOrder
    val longPressReorder by AppConfig.simpleDrawerLongPressReorder
    val locationReadiness by rememberLocationReadinessState()
    val isLocationReady = locationReadiness == LocationReadiness.Ready
    val showEmitters = AppConfig.simpleDrawerShowEmitters.value && isLocationReady
    val showMap by AppConfig.simpleDrawerShowMap
    val showTrips by AppConfig.simpleDrawerShowTrips
    val showStats by AppConfig.simpleDrawerShowStats
    val showChangesMap = AppConfig.simpleDrawerShowChangesMap.value && !AppConfig.blockCommunityAndUpdates()
    val showFhMap by AppConfig.simpleDrawerShowFhMap
    val showNotifications by AppConfig.simpleDrawerShowNotifications
    val showHelp by AppConfig.simpleDrawerShowHelp
    val showQuit by AppConfig.simpleDrawerShowQuit
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var unreadNotifications by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentRoute) {
        unreadNotifications = withContext(Dispatchers.IO) {
            NotificationHistoryStore.unreadCount(context)
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    unreadNotifications = withContext(Dispatchers.IO) {
                        NotificationHistoryStore.unreadCount(context)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val buttons = remember(
        simpleDrawerOrder,
        showEmitters,
        showMap,
        showTrips,
        showStats,
        showChangesMap,
        showFhMap,
        showNotifications,
        unreadNotifications,
        showHelp,
        showQuit,
        currentRoute
    ) {
        val list = mutableListOf<SimpleDrawerButtonEntry>()
        simpleDrawerOrder.forEach { itemId ->
            when (itemId) {
                "emitters" -> {
                    if (showEmitters && RemoteFeatureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.NEARBY)) {
                        val isCurrent = currentRoute?.startsWith("emitters") == true
                        list.add(SimpleDrawerButtonEntry("emitters") {
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.MyLocation, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_near_antennas)) },
                                selected = isCurrent,
                                onClick = {
                                    safeClick {
                                        onCloseDrawer()
                                        if (!isCurrent) {
                                            navController.navigate("emitters") { launchSingleTop = true }
                                        }
                                    }
                                }
                            )
                        })
                    }
                }
                "map" -> {
                    if (showMap && RemoteFeatureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.MAP)) {
                        val isCurrent = currentRoute?.startsWith("map") == true || currentRoute == null
                        list.add(SimpleDrawerButtonEntry("map") {
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Map, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_map)) },
                                selected = isCurrent,
                                onClick = {
                                    safeClick {
                                        onCloseDrawer()
                                        if (!isCurrent) {
                                            navController.navigate("map") { launchSingleTop = true }
                                        }
                                    }
                                }
                            )
                        })
                    }
                }
                "trips" -> {
                    if (showTrips && RemoteFeatureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.TRIPS)) {
                        val isCurrent = currentRoute?.startsWith("trips") == true
                        list.add(SimpleDrawerButtonEntry("trips") {
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Route, contentDescription = null) },
                                label = { Text(stringResource(R.string.trips_title)) },
                                selected = isCurrent,
                                onClick = {
                                    safeClick {
                                        onCloseDrawer()
                                        if (!isCurrent) {
                                            navController.navigate("trips") { launchSingleTop = true }
                                        }
                                    }
                                }
                            )
                        })
                    }
                }
                "stats" -> {
                    if (showStats && RemoteFeatureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS)) {
                        val isCurrent = currentRoute?.startsWith("stats") == true
                        list.add(SimpleDrawerButtonEntry("stats") {
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_statistics)) },
                                selected = isCurrent,
                                onClick = {
                                    safeClick {
                                        onCloseDrawer()
                                        if (!isCurrent) {
                                            navController.navigate("stats") { launchSingleTop = true }
                                        }
                                    }
                                }
                            )
                        })
                    }
                }
                "changes_map" -> {
                    if (showChangesMap) {
                        list.add(SimpleDrawerButtonEntry("changes_map") {
                            val isChanges = currentRoute?.startsWith(CHANGES_MAP_ROUTE) == true
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.NewReleases, contentDescription = null) },
                                label = { Text(stringResource(R.string.drawer_changes_map)) },
                                selected = isChanges,
                                onClick = {
                                    safeClick {
                                        onCloseDrawer()
                                        if (!isChanges) {
                                            navController.navigate(CHANGES_MAP_ROUTE) { launchSingleTop = true }
                                        }
                                    }
                                }
                            )
                        })
                    }
                }
                "fh_map" -> {
                    if (showFhMap) {
                        list.add(SimpleDrawerButtonEntry("fh_map") {
                            val isFhMap = currentRoute?.startsWith(FH_MAP_ROUTE) == true
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Timeline, contentDescription = null) },
                                label = { Text(stringResource(R.string.drawer_fh_map)) },
                                selected = isFhMap,
                                onClick = {
                                    safeClick {
                                        onCloseDrawer()
                                        if (!isFhMap) {
                                            navController.navigate(FH_MAP_ROUTE) { launchSingleTop = true }
                                        }
                                    }
                                }
                            )
                        })
                    }
                }
                "notifications" -> {
                    if (showNotifications) {
                        list.add(SimpleDrawerButtonEntry("notifications") {
                            val isNotifications = currentRoute?.startsWith("notification_history") == true
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                                label = { Text(stringResource(R.string.notification_history_title)) },
                                badge = if (unreadNotifications > 0) {
                                    {
                                        Badge {
                                            Text(if (unreadNotifications > 99) "99+" else unreadNotifications.toString())
                                        }
                                    }
                                } else {
                                    null
                                },
                                selected = isNotifications,
                                onClick = {
                                    safeClick {
                                        onCloseDrawer()
                                        if (!isNotifications) {
                                            navController.navigate("notification_history") { launchSingleTop = true }
                                        }
                                    }
                                }
                            )
                        })
                    }
                }
                "settings" -> {
                    if (RemoteFeatureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SETTINGS)) {
                        val isCurrent = currentRoute?.startsWith("settings") == true
                        list.add(SimpleDrawerButtonEntry("settings") {
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_settings)) },
                                selected = isCurrent,
                                onClick = {
                                    safeClick {
                                        onCloseDrawer()
                                        if (!isCurrent) {
                                            navController.navigate("settings") { launchSingleTop = true }
                                        }
                                    }
                                }
                            )
                        })
                    }
                }
                "help" -> {
                    if (showHelp && RemoteFeatureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.HELP)) {
                        val isCurrent = currentRoute?.startsWith("help") == true
                        list.add(SimpleDrawerButtonEntry("help") {
                            NavigationDrawerItem(
                                icon = { Icon(Icons.AutoMirrored.Filled.Help, contentDescription = null) },
                                label = { Text(stringResource(R.string.nav_help)) },
                                selected = isCurrent,
                                onClick = {
                                    safeClick {
                                        onCloseDrawer()
                                        if (!isCurrent) {
                                            navController.navigate("help") { launchSingleTop = true }
                                        }
                                    }
                                }
                            )
                        })
                    }
                }
                "simple_mode_disable" -> {
                    list.add(SimpleDrawerButtonEntry("simple_mode_disable") {
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    Icons.Default.ToggleOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.simple_mode_disable),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            selected = false,
                            onClick = {
                                safeClick {
                                    AppConfig.setSimpleMode(context, false)
                                    onCloseDrawer()
                                    navController.navigate(AppConfig.homeRoute(context)) {
                                        launchSingleTop = true
                                        popUpTo(navController.graph.id) { inclusive = true }
                                    }
                                }
                            }
                        )
                    })
                }
                "quit" -> {
                    if (showQuit) {
                        list.add(SimpleDrawerButtonEntry("quit") {
                            NavigationDrawerItem(
                                icon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(R.string.appstrings_home_quit_app),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                selected = false,
                                onClick = { safeClick { onQuit() } }
                            )
                        })
                    }
                }
            }
        }
        list
    }

    val reorderEnabled = longPressReorder && buttons.size > 1
    val reorderState = rememberHomeMenuReorderState(buttons.map { it.id }) { visibleOrder ->
        AppConfig.setSimpleDrawerOrder(prefs, SimpleDrawerPrefs.reorderVisible(simpleDrawerOrder, visibleOrder))
    }

    // Trois zones franches : en-tête fixe en haut, pages centrées dans l'espace restant, pied
    // ancré en bas. Sans le centrage, la liste se collait sous le titre et laissait un grand vide
    // au-dessus du pied — c'est le trou qui rendait le tiroir bancal.
    Column(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // --- La feuille gère déjà la barre d'état : une petite marge suffit avant le titre. ---
        Spacer(Modifier.height(sizing.spacing(8.dp)))

        // --- Bandeau de mise à jour : une alerte, elle passe avant tout le reste. ---
        newerRelease?.let { release ->
            Surface(
                onClick = {
                    safeClick {
                        onCloseDrawer()
                        runCatching { uriHandler.openUri(release.downloadUrl) }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(8.dp)),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(sizing.spacing(16.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdateAlt,
                        contentDescription = null,
                        modifier = Modifier.size(sizing.component(24.dp))
                    )
                    Spacer(Modifier.width(sizing.spacing(12.dp)))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.simple_mode_update_banner_title),
                            style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.simple_mode_update_banner_desc, release.versionName),
                            style = sizing.textStyle(MaterialTheme.typography.bodySmall)
                        )
                    }
                }
            }
            Spacer(Modifier.height(sizing.spacing(8.dp)))
        }

        // --- En-tête : le nom en grand, même style que l'accueil (displayLarge, gras, primaire).
        // 52sp et non les 64sp de l'accueil : le tiroir est plus étroit que l'écran, et `maxLines`
        // garantit que « GeoTower » ne passe jamais à la ligne, même à 120 % de taille d'interface.
        Text(
            text = "GeoTower",
            style = sizing.textStyle(MaterialTheme.typography.displayLarge),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            // 46sp : « GeoTower » doit tenir sur une ligne dans les 300dp du tiroir, même avec le
            // curseur de taille d'interface poussé au maximum.
            fontSize = sizing.text(46.sp),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(8.dp))
        )
    }

    // --- Pages, centrées dans l'espace laissé entre l'en-tête et le pied ---
    // `heightIn(min = maxHeight)` : la colonne occupe au moins la hauteur visible, sinon
    // `Arrangement.Center` n'aurait aucun effet dans un contenu défilant (l'arrangement porte sur
    // la hauteur du contenu, pas sur celle de la fenêtre). Au-delà, elle défile normalement.
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
        val availableHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = availableHeight)
                // Flou au défilement, comme tout conteneur défilant de l'app. Posé AVANT
                // verticalScroll : il délave la bande haute/basse du hublot, pas le contenu.
                .geoTowerFadingEdge(scrollState, requireScrollableContent = true)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.Center
        ) {
            buttons.forEach { entry ->
                key(entry.id) {
                    HomeMenuSlot(
                        state = reorderState,
                        id = entry.id,
                        enabled = reorderEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(NavigationDrawerItemDefaults.ItemPadding),
                        shape = CircleShape
                    ) {
                        entry.content()
                    }
                }
            }
        }
    }

    // --- Pied ancré en bas du tiroir : logo puis version ---
    val logoResId by AppIconManager.currentIconRes
    val logoDrawingChoice by AppConfig.appLogoDrawingChoice
    val isDark = LocalGeoTowerUiStyle.current.isDark
    val displayLogoResId = AppLogoDrawingResources.resolve(logoDrawingChoice, logoResId, isDark)
    val txtVersion = stringResource(R.string.appstrings_version)
    val txtUnknown = stringResource(R.string.appstrings_unknown)
    val appVersion = remember(txtVersion, txtUnknown) {
        runCatching {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            "$txtVersion ${packageInfo.versionName}"
        }.getOrDefault("$txtVersion $txtUnknown")
    }

    LaunchedEffect(Unit) {
        if (logoResId == 0) AppIconManager.getLogoResId(context)
    }

    // Séparateur en retrait, aligné sur les pastilles des pages : pleine largeur, il coupait le
    // tiroir en deux alors que rien d'autre ne touche les bords.
    HorizontalDivider(
        modifier = Modifier
            .padding(horizontal = sizing.spacing(28.dp))
            .padding(bottom = sizing.spacing(4.dp))
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sizing.spacing(24.dp))
            .padding(bottom = sizing.spacing(4.dp))
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (displayLogoResId != 0) {
            AppLogoImage(
                resId = displayLogoResId,
                modifier = Modifier
                    .size(sizing.component(180.dp))
                    .clip(RoundedCornerShape(sizing.component(36.dp)))
            )
            Spacer(Modifier.height(sizing.spacing(4.dp)))
        }

        // « À propos » entre le logo et la version, comme sur l'accueil (cf. AboutSection).
        if (RemoteFeatureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.ABOUT)) {
            TextButton(
                onClick = {
                    safeClick {
                        onCloseDrawer()
                        navController.navigate("about") { launchSingleTop = true }
                    }
                }
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Text(
                    text = stringResource(R.string.nav_about),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = sizing.text(18.sp)
                )
            }
        }

        // Le nom n'est plus répété ici : il est en grand en tête du tiroir.
        Text(
            text = appVersion,
            style = sizing.textStyle(MaterialTheme.typography.labelSmall),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
    }
}

private data class SimpleDrawerButtonEntry(
    val id: String,
    val content: @Composable () -> Unit
)
