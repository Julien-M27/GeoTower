@file:OptIn(ExperimentalMaterial3Api::class)
package fr.geotower.ui.screens.settings
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.provider.Settings
import android.widget.ImageView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import fr.geotower.MainActivity
import fr.geotower.utils.PreferenceProfileManager
import fr.geotower.utils.findActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import fr.geotower.ui.components.AppLogoImage
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import fr.geotower.R
import fr.geotower.data.AnfrRepository
import fr.geotower.data.api.ApiEndpoints
import fr.geotower.data.api.ApiServer
import fr.geotower.data.api.ApiServerMode
import fr.geotower.data.workers.DownloadNotificationCenter
import fr.geotower.data.workers.DatabaseBulkUpdate
import fr.geotower.data.workers.DatabaseDownloadWorker
import fr.geotower.data.workers.EnbDatabaseDownloadWorker
import fr.geotower.data.workers.RadioDatabaseDownloadWorker
import fr.geotower.data.workers.UpdateCheckScheduler
import fr.geotower.ui.screens.stats.DEPARTMENT_STATS_ROUTE
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppLocale
import fr.geotower.utils.AppLogoDrawingResources
import fr.geotower.utils.AppUiMode
import fr.geotower.utils.AppIconManager
import fr.geotower.utils.HomePrefs
import fr.geotower.utils.LiveTrackingPrefs
import fr.geotower.utils.MapDisplayPrefs
import fr.geotower.utils.PageScrollPrefs
import fr.geotower.utils.PowerProfile
import fr.geotower.utils.PreferenceStores
import fr.geotower.data.build.LocalBuildCapability
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Place
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import fr.geotower.data.config.RemoteFeatureFlags
import fr.geotower.data.community.CommunityDataPreferences
import fr.geotower.ui.navigation.ROOT_FALLBACK_ROUTE
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import fr.geotower.ui.components.ApiServerModeDialog
import fr.geotower.ui.components.ApiServerPingDialog
import fr.geotower.ui.components.apiServerModeLabelRes
import fr.geotower.ui.components.applyApiServerMode
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.GeoTowerPullToRefreshBox
import fr.geotower.ui.components.DatabaseRefreshState
import fr.geotower.ui.components.DatabaseRefreshTimeout
import fr.geotower.ui.components.DatabaseSectionRefreshButton
import fr.geotower.ui.components.rememberDatabaseRefreshIndicator
import fr.geotower.ui.components.rememberDatabaseRefreshState
import fr.geotower.ui.components.SafeClick
import fr.geotower.ui.components.colorPaletteFadingEdge
import fr.geotower.ui.components.DialogDestructiveButton
import fr.geotower.ui.components.DialogNeutralButton
import fr.geotower.ui.components.MiniMapViewMode
import fr.geotower.ui.components.appLogoDrawingChoiceDescription
import fr.geotower.ui.components.appLogoDrawingChoiceName
import fr.geotower.ui.components.appLogoDrawingFamilyName
import fr.geotower.ui.components.PageScrollEdgeButtons
import fr.geotower.ui.components.GeoTowerFadingEdgeHeight
import fr.geotower.ui.components.geoTowerFadingEdge
import fr.geotower.ui.components.isGeoTowerFadingEdgeActive
import fr.geotower.ui.components.oneUiActionButtonShape
import fr.geotower.ui.components.pageScrollbar
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.ui.components.settingsPopupFadingEdge
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo
import fr.geotower.ui.adaptive.adaptiveReadableWidth
import fr.geotower.services.LiveTrackingController
import fr.geotower.utils.AppDistribution
import fr.geotower.utils.OperatorLogos
import fr.geotower.utils.SharePrefs
import fr.geotower.utils.SitePagePrefs
import fr.geotower.utils.SupportPagePrefs
import fr.geotower.utils.ThroughputPrefs
import fr.geotower.utils.WidgetPrefs
import fr.geotower.widget.WidgetUpdateScheduler
import kotlin.math.roundToInt

// Ordre des sections de réglages : sert d'index à la barre latérale des tablettes, à l'accueil
// par sections des téléphones, aux ancres de défilement et à l'index de recherche.
internal const val SECTION_APPEARANCE = SettingsSectionIds.APPEARANCE
internal const val SECTION_MAPPING = SettingsSectionIds.MAPPING
internal const val SECTION_PREFERENCES = SettingsSectionIds.GENERAL
internal const val SECTION_PAGES = SettingsSectionIds.PAGES
internal const val SECTION_BACKGROUND = SettingsSectionIds.TRACKING
internal const val SECTION_SYSTEM = SettingsSectionIds.SYSTEM
internal const val SECTION_DATABASE = SettingsSectionIds.DATA
internal const val SECTION_COUNT = SettingsSectionIds.COUNT

// Ancres fines de la section « Base de données » : valeurs possibles du paramètre `section` des
// liens profonds `geotower://settings?section=…` émis par les notifications de téléchargement
// (DatabaseDownloadWorker, RadioDatabaseDownloadWorker, EnbDatabaseDownloadWorker,
// LocalDbBuildWorker, UpdateCheckWorker). Chaque identifiant amène pile sur SA carte, alors que
// `section=database` s'arrête au titre de la section. `db_outages` n'est émis par aucun worker
// (les pannes se téléchargent depuis la carte elle-même), il reste une cible de lien valable.
internal const val ANCHOR_DB_MOBILE = "db_mobile"
internal const val ANCHOR_DB_MOBILE_CA = "db_mobile_ca"
internal const val ANCHOR_DB_RADIO = "db_radio"
internal const val ANCHOR_DB_ENB = "db_enb"
internal const val ANCHOR_DB_OUTAGES = "db_outages"
internal const val ANCHOR_DB_LOCAL_BUILD = "db_local_build"
internal const val ANCHOR_DB_APP_UPDATE = "app_update"
internal const val ANCHOR_DB_APP_UPDATE_ALT = "db_app_update"
private val DATABASE_CARD_ANCHORS = listOf(
    ANCHOR_DB_MOBILE,
    ANCHOR_DB_MOBILE_CA,
    ANCHOR_DB_RADIO,
    ANCHOR_DB_ENB,
    ANCHOR_DB_OUTAGES,
    ANCHOR_DB_LOCAL_BUILD,
    ANCHOR_DB_APP_UPDATE,
    ANCHOR_DB_APP_UPDATE_ALT
)

private data class SettingsSectionBounds(
    val top: Float = Float.NaN,
    val height: Int = 0
) {
    val bottom: Float
        get() = top + height
    val isValid: Boolean
        get() = !top.isNaN() && height > 0
}

private sealed interface SettingsAnchorTarget {
    data class Section(val sectionId: Int) : SettingsAnchorTarget
    data class DatabaseCard(val anchor: String) : SettingsAnchorTarget
    data class OfflineMaps(val targetFilename: String?) : SettingsAnchorTarget
}

internal fun resetSettingsToDefaultsAndRestart(context: Context, prefs: SharedPreferences) {
    val appContext = context.applicationContext

    LiveTrackingController.stop(appContext)
    AppIconManager.setIcon(appContext, 0)

    SiteSpeedtestsPagePreferences.putDefaults(
        prefs.edit()
            .clear()
            .putBoolean("isFirstRun", false)
            .putBoolean("is_blur_enabled", true)
    ).apply()
    appContext.getSharedPreferences("geotower_prefs", Context.MODE_PRIVATE).edit().clear().apply()
    fr.geotower.data.build.LocalBuildSourceStore.reset(appContext)
    appContext.getSharedPreferences(fr.geotower.data.outages.OutageLocalConfig.PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .remove(fr.geotower.data.outages.OutageLocalConfig.KEY_FREQUENCY_HOURS)
        .remove(fr.geotower.data.outages.OutageLocalConfig.KEY_BACKGROUND)
        .remove(fr.geotower.data.outages.OutageLocalConfig.KEY_SOURCE_MODE)
        .remove(AppConfig.PREF_OUTAGE_SOURCE_MODE)
        .apply()
    AppConfig.isBlurEnabled.value = true
    CommunityDataPreferences.reset(prefs)

    PreferenceProfileManager.ensureProfiles(appContext)
    PreferenceProfileManager.refreshRuntimePreferences(appContext)

    UpdateCheckScheduler.reconcile(appContext)
    fr.geotower.data.workers.OutageBackgroundScheduler.reconcile(appContext)

    // Ne replanifie la tâche de localisation que si un widget est réellement posé.
    if (WidgetUpdateScheduler.hasAnyWidget(appContext)) {
        WidgetUpdateScheduler.schedulePeriodicUpdate(appContext, WidgetPrefs.DEFAULT_SYNC_MINUTES)
    } else {
        WidgetUpdateScheduler.cancelPeriodicUpdateIfNoWidgetsRemain(appContext)
    }

    val launchIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        ?: Intent(appContext, MainActivity::class.java)
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    appContext.startActivity(launchIntent)

    val hostActivity = context.findActivity()
    hostActivity?.finishAffinity()
}

private fun isBackgroundLocationGranted(context: Context): Boolean {
    return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    } else {
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
}

private enum class SettingsSidePane {
    Diagnostic,
    NetworkLog,
    DatabaseViewer,
    DatabaseViewerInfo,
    LocalMode,
    PhotosFavorites,
    PhotoReports,
    Histories,
    Backup,
    HiddenSites
}

@Composable
fun SettingsScreen(
    navController: NavController,
     repository: AnfrRepository,
    initialSection: String? = null,
    targetOfflineMapFilename: String? = null,
    initialProfileData: String? = null
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val colorPaletteScrollState = rememberScrollState()
    val sectionBringIntoViewRequesters = remember { List(SECTION_COUNT) { BringIntoViewRequester() } }
    val sectionRootPositions = remember { mutableStateMapOf<Int, Float>() }
    val sectionBounds = remember { mutableStateMapOf<Int, SettingsSectionBounds>() }
    var scrollViewportTop by remember { mutableFloatStateOf(0f) }
    var scrollViewportBottom by remember { mutableFloatStateOf(0f) }
    var offlineMapsBounds by remember { mutableStateOf(SettingsSectionBounds()) }
    val offlineMapsTargetFilename = targetOfflineMapFilename?.takeIf { it.isNotBlank() }
    var offlineMapsTargetBounds by remember(offlineMapsTargetFilename) { mutableStateOf(SettingsSectionBounds()) }
    val databaseBringIntoViewRequester = sectionBringIntoViewRequesters[SECTION_DATABASE]
    val offlineMapsBringIntoViewRequester = remember { BringIntoViewRequester() }
    // Cibles fines des cartes de la section base de donnees (base mobile, base radio, base eNB,
    // sites en panne,
    // generation locale) : la notif d'un telechargement doit arriver precisement sur SA carte, pas
    // au titre de la section.
    val initialDatabaseCardAnchor = when (initialSection) {
        "db_mobile_fr" -> ANCHOR_DB_MOBILE
        "db_mobile_ca" -> ANCHOR_DB_MOBILE_CA
        ANCHOR_DB_APP_UPDATE_ALT -> ANCHOR_DB_APP_UPDATE
        else -> initialSection?.takeIf { it in DATABASE_CARD_ANCHORS }
    }
    val databaseCardRequesters = remember { DATABASE_CARD_ANCHORS.associateWith { BringIntoViewRequester() } }
    val databaseCardBounds = remember { mutableStateMapOf<String, SettingsSectionBounds>() }
    // Verrou d'ancre actif tant que l'utilisateur n'a pas repris la main sur le défilement :
    // si des éléments au-dessus se déploient, chargent ou grandissent, la cible reste à sa place.
    var lockedAnchorTarget by remember { mutableStateOf<SettingsAnchorTarget?>(null) }
    // Le lien profond n'ouvre sa section qu'une fois : au retour d'un sous-écran, on garde la
    // section réellement consultée par l'utilisateur.
    var hasAppliedInitialSection by rememberSaveable(initialSection) { mutableStateOf(false) }

    var themeMode by AppConfig.themeMode
    var logoMaterialWavesEnabled by AppConfig.isLogoMaterialWavesEnabled
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    val featureFlags by RemoteFeatureFlags.config
    val uiStyle = LocalGeoTowerUiStyle.current
    var showUnitSheet by remember { mutableStateOf(false) }
    var showDefaultCountrySheet by remember { mutableStateOf(false) }
    var showTechOrderSheet by remember { mutableStateOf(false) }
    var showNavModeSheet by remember { mutableStateOf(false) }
    var showColorPalettePage by rememberSaveable { mutableStateOf(false) }
    // Actualisation de la section « Base de données » : les quatre cartes relisent la base installée
    // et réinterrogent le manifeste. Deux déclencheurs selon le mode d'affichage — bouton sur le
    // titre en page unique, tirage vers le bas quand la section occupe la page à elle seule.
    val databaseRefreshState = rememberDatabaseRefreshState()
    val databaseRefreshVisible = rememberDatabaseRefreshIndicator(databaseRefreshState)
    DatabaseRefreshTimeout(databaseRefreshState)
    var settingsSearchQuery by rememberSaveable { mutableStateOf("") }
    var pendingSearchScrollSection by remember { mutableStateOf<Int?>(null) }

    fun updateOneUi(enabled: Boolean) {
        val mode = AppUiMode.fromOneUiEnabled(enabled)
        AppConfig.uiMode.value = mode
        prefs.edit().putString(AppConfig.PREF_UI_MODE, mode.storageKey).apply()
    }

    val useOneUi = uiStyle.useOneUi
    val isDark = uiStyle.isDark
    val sizing = uiStyle.sizing
    val cardShape = uiStyle.cardShape
    val cardBorder = uiStyle.cardBorder
    val bubbleBaseColor = uiStyle.bubbleColor
    val mainBgColor = uiStyle.backgroundColor

    val packageInfo = remember { try { context.packageManager.getPackageInfo(context.packageName, 0) } catch (e: Exception) { null } }
    val versionName = packageInfo?.versionName ?: "1.0.0"
    val adaptiveInfoForSplit = LocalGeoTowerAdaptiveInfo.current
    val isWideScreen = adaptiveInfoForSplit.supportsSplitPane ||
        minOf(configuration.screenWidthDp, configuration.screenHeightDp) >= 600
    val splitDisplay = AppConfig.splitDisplayEnabled(
        style = AppConfig.effectiveDisplayStyle(),
        smallestDimensionDp = minOf(configuration.screenWidthDp, configuration.screenHeightDp)
    )
    var activeSidePane by rememberSaveable { mutableStateOf<SettingsSidePane?>(null) }
    val isSidePaneActive = activeSidePane != null && splitDisplay
    val preferredLeftFraction = if (adaptiveInfoForSplit.isBookPosture || adaptiveInfoForSplit.isSeparatingFold) {
        adaptiveInfoForSplit.preferredLeftPaneFraction(0.5f)
    } else {
        0.5f
    }
    val leftPaneWidthFraction by animateFloatAsState(
        targetValue = if (isSidePaneActive) preferredLeftFraction else 1f,
        animationSpec = tween(durationMillis = 400, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "settings_split_anim"
    )
    LaunchedEffect(splitDisplay) {
        if (!splitDisplay) activeSidePane = null
    }
    val openSidePane: (SettingsSidePane, String) -> Unit = { pane, route ->
        if (splitDisplay) {
            activeSidePane = pane
        } else {
            navController.navigate(route)
        }
    }
    val openDiagnostic: () -> Unit = { openSidePane(SettingsSidePane.Diagnostic, "diagnostic") }

    val safeClick = rememberSafeClick()
    val safeBackNavigation = rememberSafeBackNavigation(navController, fallbackRoute = ROOT_FALLBACK_ROUTE)

    // Accueil des réglages par sections (un bouton par section) au lieu de la longue page unique :
    // `openedSection` = null → on est sur l'accueil, sinon la section occupe la page.
    //   • téléphone : piloté par `settings_sections_mode` (bouton de la barre du haut) ;
    //   • grand écran (Fold déplié, tablette) : c'est le mode « pages » (nav_mode ≠ 0) qui ouvre
    //     le même accueil, la barre latérale restant un raccourci direct vers les sections.
    val navMode = AppConfig.navMode.intValue
    val settingsSectionsMode by AppConfig.settingsSectionsMode
    val usePhoneSections = !isWideScreen && settingsSectionsMode
    val useWideSections = isWideScreen && navMode != 0
    val useSectionsHome = usePhoneSections || useWideSections
    // rememberSaveable : partir sur un sous-écran (Provenance des données, Diagnostic, Historiques…) ou
    // tourner l'appareil détruit la composition. Avec un simple `remember`, le retour retombait sur
    // l'accueil des sections au lieu de la section d'où l'on venait.
    var openedSection by rememberSaveable { mutableStateOf<Int?>(null) }
    // Section « active » de la barre latérale en défilement continu (nav_mode = 0) : elle suit le
    // défilement, alors qu'en accueil par sections c'est `openedSection` qui fait foi.
    var activeSectionIndex by rememberSaveable { mutableIntStateOf(0) }
    var pendingWidgetAddAfterBgLocation by rememberSaveable { mutableStateOf(false) }
    var triggerBgDisclosure by remember { mutableStateOf(false) }
    var showWidgetPickerSheet by remember { mutableStateOf(false) }
    var isBgLocationGranted by remember {
        mutableStateOf(isBackgroundLocationGranted(context))
    }

    fun openSection(section: Int?) {
        lockedAnchorTarget = null
        openedSection = section
        if (section != null) activeSectionIndex = section
        if (section != SECTION_SYSTEM && section != SECTION_BACKGROUND) {
            pendingWidgetAddAfterBgLocation = false
            triggerBgDisclosure = false
        }
        scope.launch { scrollState.scrollTo(0) }
    }

    fun setSettingsSectionsMode(enabled: Boolean) {
        AppConfig.settingsSectionsMode.value = enabled
        prefs.edit().putBoolean(AppConfig.PREF_SETTINGS_SECTIONS_MODE, enabled).apply()
        openSection(null)
    }

    fun setNavMode(mode: Int) {
        AppConfig.navMode.intValue = mode
        prefs.edit().putInt(AppConfig.PREF_NAV_MODE, mode).apply()
        // Passage en « pages » : on ramène sur l'accueil des sections, c'est là qu'on arrive
        // désormais en ouvrant les réglages sur grand écran.
        openSection(null)
    }

    // Un seul cran par appui sur « retour », dans cet ordre :
    //   palette de couleurs → recherche → section ouverte → sortie de l'écran.
    // Les conditions sont mutuellement exclusives : on ne dépend pas de l'ordre d'enregistrement
    // des BackHandler dans le dispatcher (LIFO), qui est un détail d'implémentation.
    val isSectionOpen = useSectionsHome && openedSection != null
    val isSearchActive = settingsSearchQuery.isNotBlank()

    BackHandler(enabled = !isSidePaneActive && showColorPalettePage) {
        showColorPalettePage = false
    }

    // Recherche active : le retour efface d'abord la recherche au lieu de quitter l'écran.
    BackHandler(enabled = !isSidePaneActive && !showColorPalettePage && isSearchActive) {
        settingsSearchQuery = ""
    }

    // Accueil par sections : le retour remonte d'abord à la liste des sections.
    BackHandler(enabled = !isSidePaneActive && !showColorPalettePage && !isSearchActive && isSectionOpen) {
        openSection(null)
    }

    BackHandler(
        enabled = !isSidePaneActive && !showColorPalettePage && !isSearchActive && !isSectionOpen &&
            !safeBackNavigation.isLocked
    ) {
        safeBackNavigation.navigateBack()
    }

    var isBlurEnabled by AppConfig.isBlurEnabled
    var mapProvider by AppConfig.mapProvider
    var ignStyle by AppConfig.ignStyle
    var defaultOperator by AppConfig.defaultOperator

    // Une seule section à l'écran : section ouverte depuis l'accueil par sections (téléphone comme
    // grand écran en mode « pages »). Sinon tout est empilé sur une page.
    val showsSingleSection = isSectionOpen

    // Recherche : actions de navigation déclenchées depuis un résultat.
    fun searchScrollTo(section: Int) {
        settingsSearchQuery = ""
        activeSectionIndex = section
        // Accueil par sections : on ouvre directement la section, il n'y a rien à faire défiler.
        if (useSectionsHome) openSection(section) else pendingSearchScrollSection = section
    }
    // Ouvrir un réglage depuis la recherche positionne aussi la section : en refermant la fenêtre
    // (ou en revenant du sous-écran), on retombe sur la section du réglage, pas sur l'accueil.
    fun searchOpen(section: Int?, action: () -> Unit) {
        settingsSearchQuery = ""
        if (section != null) {
            activeSectionIndex = section
            if (useSectionsHome) openSection(section)
        }
        action()
    }

    // Flou au défilement : les bandes du haut et du bas sont délavées (voir geoTowerFadingEdge).
    // On vise donc SOUS la bande du haut, sinon le titre de la carte ciblée arrive illisible.
    val fadeInsetPx = if (isGeoTowerFadingEdgeActive()) {
        with(LocalDensity.current) { GeoTowerFadingEdgeHeight.toPx() }
    } else {
        0f
    }

    fun isDisplayedAsMuchAsPossible(bounds: SettingsSectionBounds): Boolean {
        if (bounds.top.isNaN() || bounds.height <= 0 || scrollViewportBottom <= scrollViewportTop) return false

        // Zone réellement lisible : le viewport moins les bandes estompées. Le fondu du haut
        // n'existe qu'une fois qu'on a défilé, celui du bas tant qu'il reste du contenu.
        val readableTop = scrollViewportTop + if (scrollState.value > 0) fadeInsetPx else 0f
        val readableBottom = scrollViewportBottom -
            if (scrollState.value < scrollState.maxValue) fadeInsetPx else 0f
        if (readableBottom <= readableTop) return false

        val viewportHeight = readableBottom - readableTop
        val visibleTop = maxOf(bounds.top, readableTop)
        val visibleBottom = minOf(bounds.bottom, readableBottom)
        val visibleHeight = (visibleBottom - visibleTop).coerceAtLeast(0f)
        val maxVisibleHeight = minOf(bounds.height.toFloat(), viewportHeight)

        return visibleHeight >= maxVisibleHeight - 2f
    }

    // Détecte tout défilement lancé par l'utilisateur (tactile, molette, pavé tactile) afin de
    // libérer immédiatement le verrou d'ancre sans jamais lutter contre lui.
    val anchorUnlockNestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && kotlin.math.abs(available.y) > 0f) {
                    lockedAnchorTarget = null
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(scrollState, lockedAnchorTarget != null) {
        if (lockedAnchorTarget == null) return@LaunchedEffect
        scrollState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                lockedAnchorTarget = null
            }
        }
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            lockedAnchorTarget = null
            // Le contenu défilant quitte la composition pendant la recherche :
            // on efface les anciennes positions pour éviter tout défilement vers une ancre périmée.
            sectionRootPositions.clear()
            sectionBounds.clear()
            databaseCardBounds.clear()
            offlineMapsBounds = SettingsSectionBounds()
        }
    }

    LaunchedEffect(initialSection) {
        if (hasAppliedInitialSection) return@LaunchedEffect
        hasAppliedInitialSection = true
        val deepLinkTarget = SettingsSectionIds.forDeepLink(initialSection)
        if (deepLinkTarget != null || initialDatabaseCardAnchor != null) {
            // Les cartes hors ligne vivent dans Cartographie ; les liens historiques de données
            // restent valables même si le titre visible de la section change.
            val target = deepLinkTarget ?: SECTION_DATABASE
            activeSectionIndex = target
            if (useSectionsHome) openedSection = target
            lockedAnchorTarget = when {
                initialDatabaseCardAnchor != null -> SettingsAnchorTarget.DatabaseCard(initialDatabaseCardAnchor)
                initialSection == "database" -> SettingsAnchorTarget.Section(SECTION_DATABASE)
                initialSection == "offline_maps" -> SettingsAnchorTarget.OfflineMaps(offlineMapsTargetFilename)
                !useSectionsHome && target != SECTION_APPEARANCE -> SettingsAnchorTarget.Section(target)
                else -> null
            }
        }
    }

    // Verrou d'ancre unifié (section, carte de base de données, cartes hors ligne) :
    // 1) attend que la cible soit mesurée et la ramène sous la bande de fondu ;
    // 2) maintient ensuite sa position à l'identique si des éléments au-dessus se déploient,
    //    chargent ou grandissent, jusqu'à ce que l'utilisateur défile ou change de section.
    LaunchedEffect(lockedAnchorTarget, scrollState, fadeInsetPx, showsSingleSection) {
        val target = lockedAnchorTarget ?: return@LaunchedEffect
        if (showsSingleSection && target is SettingsAnchorTarget.Section) {
            lockedAnchorTarget = null
            return@LaunchedEffect
        }

        fun resolveAnchorTop(): Float? = when (target) {
            is SettingsAnchorTarget.Section -> sectionRootPositions[target.sectionId]
            is SettingsAnchorTarget.DatabaseCard -> databaseCardBounds[target.anchor]?.top
            is SettingsAnchorTarget.OfflineMaps -> {
                if (target.targetFilename != null && offlineMapsTargetBounds.isValid) {
                    offlineMapsTargetBounds.top
                } else {
                    offlineMapsBounds.top.takeIf { !it.isNaN() }
                }
            }
        }

        var hasInitiallyAligned = false
        snapshotFlow {
            Triple(resolveAnchorTop() ?: Float.NaN, scrollViewportTop, scrollState.maxValue)
        }.collect { (anchorTop, viewportTop, maxValue) ->
            if (anchorTop.isNaN() || viewportTop.isNaN() || scrollViewportBottom <= viewportTop) {
                return@collect
            }
            if (maxValue <= 0) return@collect

            val desiredTop = viewportTop + fadeInsetPx
            val delta = anchorTop - desiredTop
            if (!hasInitiallyAligned) {
                val desiredScroll = (scrollState.value + delta.roundToInt()).coerceIn(0, maxValue)
                if (desiredScroll != scrollState.value) {
                    scrollState.animateScrollTo(desiredScroll)
                }
                hasInitiallyAligned = true
                val settledTop = resolveAnchorTop() ?: return@collect
                val settledDelta = settledTop - (scrollViewportTop + fadeInsetPx)
                if (kotlin.math.abs(settledDelta) >= 1f) {
                    val settledScroll = (scrollState.value + settledDelta.roundToInt())
                        .coerceIn(0, scrollState.maxValue)
                    if (settledScroll != scrollState.value) {
                        scrollState.scrollTo(settledScroll)
                    }
                }
                return@collect
            }

            if (kotlin.math.abs(delta) >= 1f) {
                val nextScroll = (scrollState.value + delta.roundToInt()).coerceIn(0, maxValue)
                if (nextScroll != scrollState.value) {
                    scrollState.scrollTo(nextScroll)
                }
            }
        }
    }

    // Recherche : une fois la recherche fermée, on défile vers la section du paramètre choisi
    // et on la verrouille tant que l'utilisateur n'a pas repris le défilement.
    LaunchedEffect(pendingSearchScrollSection) {
        val target = pendingSearchScrollSection ?: return@LaunchedEffect
        if (showsSingleSection) {
            lockedAnchorTarget = null
            scrollState.animateScrollTo(0)
        } else {
            lockedAnchorTarget = SettingsAnchorTarget.Section(target)
        }
        pendingSearchScrollSection = null
    }

    val appLanguage by AppConfig.appLanguage
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showOperatorSheet by remember { mutableStateOf(false) }
    var showIconSheet by remember { mutableStateOf(false) }
    var showLogoDrawingSheet by remember { mutableStateOf(false) }


    // --- VARIABLES POUR LE PARTAGE ---
    var showShareSelectorSheet by remember { mutableStateOf(false) } // LE NOUVEAU SOUS-MENU
    var showSharePrefsSheet by remember { mutableStateOf(false) } // Fenêtre Antenne
    var showSupportSharePrefsSheet by remember { mutableStateOf(false) } // Fenêtre Pylône
    var showMapSharePrefsSheet by remember { mutableStateOf(false) } // ✅ AJOUT : Fenêtre Carte
    var showGlobalResetDialog by remember { mutableStateOf(false) }

    // ✅ AJOUT : Variables de la Carte
    var shareMapAzimuths by remember { mutableStateOf(SharePrefs.mapAzimuths.read(prefs)) }
    var shareMapSpeedometer by remember { mutableStateOf(SharePrefs.mapSpeedometer.read(prefs)) }
    var shareMapScale by remember { mutableStateOf(SharePrefs.mapScale.read(prefs)) }
    var shareMapAttribution by remember { mutableStateOf(SharePrefs.mapAttribution.read(prefs)) }
    var shareMapQrEnabled by remember { mutableStateOf(SharePrefs.mapQrEnabled.read(prefs)) }
    var shareMapConfidential by remember { mutableStateOf(SharePrefs.mapConfidential.read(prefs)) }

    // 1. Variables de l'Antenne (Site)
    var shareMapEnabled by remember { mutableStateOf(SharePrefs.siteMapEnabled.read(prefs)) }
    var shareElevationProfileEnabled by remember { mutableStateOf(SharePrefs.siteElevationProfileEnabled.read(prefs)) }
    var shareSupportEnabled by remember { mutableStateOf(SharePrefs.siteSupportEnabled.read(prefs)) }
    var sharePhotosEnabled by remember { mutableStateOf(SharePrefs.sitePhotosEnabled.read(prefs)) }
    var shareIdsEnabled by remember { mutableStateOf(SharePrefs.siteIdsEnabled.read(prefs)) }
    var shareDatesEnabled by remember { mutableStateOf(SharePrefs.siteDatesEnabled.read(prefs)) }
    var shareAddressEnabled by remember { mutableStateOf(SharePrefs.siteAddressEnabled.read(prefs)) }
    var shareSpeedtestEnabled by remember { mutableStateOf(SharePrefs.siteSpeedtestEnabled.read(prefs)) } // 🚨 NEW
    var shareThroughputEnabled by remember { mutableStateOf(SharePrefs.siteThroughputEnabled.read(prefs)) }
    var shareFreqEnabled by remember { mutableStateOf(SharePrefs.siteFrequencyEnabled.read(prefs)) }
    var shareConfidentialEnabled by remember { mutableStateOf(SharePrefs.siteConfidentialEnabled.read(prefs)) }
    var shareSiteQrEnabled by remember { mutableStateOf(SharePrefs.siteQrEnabled.read(prefs)) }
    var shareSupQrEnabled by remember { mutableStateOf(SharePrefs.supportQrEnabled.read(prefs)) }
    var shareSplitImageEnabled by remember { mutableStateOf(SharePrefs.siteSplitImageEnabled.read(prefs)) } // ✅ NOUVELLE VARIABLE
    var shareOrder by remember {
        mutableStateOf(SharePrefs.siteOrder(prefs))
    }

    // 2. Variables du Pylône (Support) - SEULEMENT 3 BLOCS !
    var shareSupMapEnabled by remember { mutableStateOf(SharePrefs.supportMapEnabled.read(prefs)) }
    var shareSupSupportEnabled by remember { mutableStateOf(SharePrefs.supportDetailsEnabled.read(prefs)) }
    var shareSupPhotosEnabled by remember { mutableStateOf(SharePrefs.supportPhotosEnabled.read(prefs)) }
    var shareSupOperatorsEnabled by remember { mutableStateOf(SharePrefs.supportOperatorsEnabled.read(prefs)) }
    var shareSupConfidentialEnabled by remember { mutableStateOf(SharePrefs.supportConfidentialEnabled.read(prefs)) }
    var shareSupOrder by remember { mutableStateOf(SharePrefs.supportOrder(prefs)) }

    // --- VARIABLES POUR LA VISIBILITÉ DES PAGES ---
    var showNearbyPage by AppConfig.showNearbyPage
    var showMapPage by AppConfig.showMapPage
    var showCompassPage by AppConfig.showCompassPage
    var showStatsPage by AppConfig.showStatsPage

    var showMapScale by remember { mutableStateOf(prefs.getBoolean("show_map_scale", true)) }
    var showMapAttribution by remember { mutableStateOf(prefs.getBoolean("show_map_attribution", true)) }
    var showMapSpeedometer by remember { mutableStateOf(MapDisplayPrefs.showSpeedometer.read(prefs)) }
    var measureReconnectOnDelete by remember { mutableStateOf(MapDisplayPrefs.measureReconnectOnDelete.read(prefs)) }
    var routePreferShortest by AppConfig.routePreferShortest
    var showMapSettingsSheet by remember { mutableStateOf(false) }
    var showMapLocation by remember { mutableStateOf(prefs.getBoolean("show_map_location", true)) }
    var showMapLocationMarker by AppConfig.showMapLocationMarker
    var showMapAzimuths by AppConfig.showAzimuths
    var showMapAzimuthsCone by AppConfig.showAzimuthsCone
    var keepMapAzimuthsWhenZoomedOut by AppConfig.keepAzimuthsWhenZoomedOut
    var showMapZoom by remember { mutableStateOf(prefs.getBoolean("show_map_zoom", true)) }
    var showMapToolbox by remember { mutableStateOf(prefs.getBoolean("show_map_toolbox", true)) }
    var showMapCompass by remember { mutableStateOf(prefs.getBoolean("show_map_compass", true)) }
    var mapRotationEnabled by AppConfig.mapRotationEnabled
    var mapFollowOrientation by AppConfig.mapFollowOrientation

    var showStatsSettingsSheet by remember { mutableStateOf(false) }
    var showDepartmentStatsSettingsSheet by remember { mutableStateOf(false) }
    var showAboutPageSettingsSheet by remember { mutableStateOf(false) }
    var showChangelogSettingsSheet by remember { mutableStateOf(false) }
    var showCompassSettingsSheet by remember { mutableStateOf(false) }
    var compassOrder by remember { mutableStateOf(prefs.getString("compass_order", "location,gps,accuracy")!!.split(",")) }
    var showCompassLocation by remember { mutableStateOf(prefs.getBoolean("show_compass_location", true)) }
    var showCompassGps by remember { mutableStateOf(prefs.getBoolean("show_compass_gps", true)) }
    var showCompassAccuracy by remember { mutableStateOf(prefs.getBoolean("show_compass_accuracy", true)) }

    // --- Variables d'état pour le Pylône et l'Antenne ---
    var showSupportSettingsSheet by remember { mutableStateOf(false) }
    var showSiteSettingsSheet by remember { mutableStateOf(false) }
    var showFrequencyReferenceSettingsSheet by remember { mutableStateOf(false) }
    var showSupportMiniMapSettingsSheet by remember { mutableStateOf(false) }
    var showSupportOperatorsSettingsSheet by remember { mutableStateOf(false) }
    var showSiteMiniMapSettingsSheet by remember { mutableStateOf(false) }
    var showSiteStatusSettingsSheet by remember { mutableStateOf(false) }
    var showSiteElevationProfileSettingsSheet by remember { mutableStateOf(false) }
    var showPhotosSettingsSheet by remember { mutableStateOf(false) }

    var pageSupportOrder by remember { mutableStateOf(SupportPagePrefs.order(prefs)) }
    var pageSupportMap by remember { mutableStateOf(SupportPagePrefs.map.read(prefs)) }
    var pageSupportDetails by remember { mutableStateOf(SupportPagePrefs.details.read(prefs)) }
    var pageSupportPhotos by remember { mutableStateOf(SupportPagePrefs.photos.read(prefs)) }
    var pageSupportOpenMap by remember { mutableStateOf(SupportPagePrefs.openMap.read(prefs)) }
    var pageSupportNav by remember { mutableStateOf(SupportPagePrefs.nav.read(prefs)) }
    var pageSupportShare by remember { mutableStateOf(SupportPagePrefs.share.read(prefs)) }
    var pageSupportOperators by remember { mutableStateOf(SupportPagePrefs.operators.read(prefs)) }
    var pageSupportOperatorsMobile by remember { mutableStateOf(SupportPagePrefs.operatorsMobile.read(prefs)) }
    var pageSupportOperatorsNonMobile by remember { mutableStateOf(SupportPagePrefs.operatorsNonMobile.read(prefs)) }
    var pageSupportMiniMapMode by remember { mutableStateOf(MiniMapViewMode.fromStorageKey(prefs.getString(SupportPagePrefs.MINI_MAP_MODE, null))) }

    // --- Variables d'état pour l'Antenne (Site) ---
    var pageSiteOrder by remember {
        mutableStateOf(SitePagePrefs.order(prefs))
    }
    var pageSiteOperator by remember { mutableStateOf(SitePagePrefs.operator.read(prefs)) }
    var pageSiteBearing by remember { mutableStateOf(SitePagePrefs.read(prefs, SitePagePrefs.bearing)) }
    var pageSiteHeight by remember { mutableStateOf(SitePagePrefs.read(prefs, SitePagePrefs.height)) }
    var pageSiteMap by remember { mutableStateOf(SitePagePrefs.map.read(prefs)) }
    var pageSiteSupportDetails by remember { mutableStateOf(SitePagePrefs.supportDetails.read(prefs)) }
    var pageSitePanelHeights by remember { mutableStateOf(SitePagePrefs.panelHeights.read(prefs)) }
    var pageSiteIds by remember { mutableStateOf(SitePagePrefs.ids.read(prefs)) }
    var pageSiteNetworkIds by remember { mutableStateOf(SitePagePrefs.networkIds.read(prefs)) }
    var pageSiteOpenMap by remember { mutableStateOf(SitePagePrefs.openMap.read(prefs)) }
    var pageSiteElevationProfile by remember { mutableStateOf(SitePagePrefs.elevationProfile.read(prefs)) }
    var pageSiteThroughputCalculator by remember { mutableStateOf(SitePagePrefs.throughputCalculator.read(prefs)) }
    var pageSiteTheoreticalCoverage by remember { mutableStateOf(SitePagePrefs.theoreticalCoverage.read(prefs)) }
    var pageSiteNav by remember { mutableStateOf(SitePagePrefs.nav.read(prefs)) }
    var pageSiteShare by remember { mutableStateOf(SitePagePrefs.share.read(prefs)) }
    var pageSiteDates by remember { mutableStateOf(SitePagePrefs.dates.read(prefs)) }
    var pageSiteAddress by remember { mutableStateOf(SitePagePrefs.address.read(prefs)) }
    var pageSiteStatusVoice by remember { mutableStateOf(SitePagePrefs.statusVoice.read(prefs)) }
    var pageSiteStatusData by remember { mutableStateOf(SitePagePrefs.statusData.read(prefs)) }
    var pageSiteElevationProfileStandard by remember { mutableStateOf(SitePagePrefs.elevationProfileStandard.read(prefs)) }
    var pageSiteElevationProfileFh by remember { mutableStateOf(SitePagePrefs.elevationProfileFh.read(prefs)) }
    var pageSiteFreqs by remember { mutableStateOf(SitePagePrefs.freqs.read(prefs)) }
    var pageSiteLinks by remember { mutableStateOf(SitePagePrefs.links.read(prefs)) }
    var pageSiteMiniMapMode by remember { mutableStateOf(MiniMapViewMode.fromStorageKey(prefs.getString(SitePagePrefs.MINI_MAP_MODE, null))) }
    var pageFrequencyReferenceSortOrder by remember {
        mutableStateOf(FrequencyReferencePagePreferences.read(prefs))
    }
    var pageFrequencyReferenceTechnologyOrder by remember {
        mutableStateOf(FrequencyReferencePagePreferences.readTechnologyOrder(prefs))
    }
    var pageFrequencyReferenceVisibleTechnologies by remember {
        mutableStateOf(FrequencyReferencePagePreferences.readVisibleTechnologies(prefs))
    }
    var pageThroughputOrder by remember {
        mutableStateOf(ThroughputPrefs.blockOrder(prefs))
    }
    var pageThroughputHeader by remember { mutableStateOf(prefs.getBoolean(ThroughputPrefs.BLOCK_HEADER_VISIBLE, true)) }
    var pageThroughputSummary by remember { mutableStateOf(prefs.getBoolean(ThroughputPrefs.BLOCK_SUMMARY_VISIBLE, true)) }
    var pageThroughputCone by remember { mutableStateOf(prefs.getBoolean(ThroughputPrefs.BLOCK_CONE_VISIBLE, true)) }
    var pageThroughputControls by remember { mutableStateOf(prefs.getBoolean(ThroughputPrefs.BLOCK_CONTROLS_VISIBLE, true)) }
    var pageThroughputBands by remember { mutableStateOf(prefs.getBoolean(ThroughputPrefs.BLOCK_BANDS_VISIBLE, true)) }
    var pageThroughputAssumptions by remember { mutableStateOf(prefs.getBoolean(ThroughputPrefs.BLOCK_ASSUMPTIONS_VISIBLE, true)) }

    var showCoverageDefaultsSheet by remember { mutableStateOf(false) }
    var showElevationDefaultsSheet by remember { mutableStateOf(false) }
    var showMapFiltersDefaultsSheet by remember { mutableStateOf(false) }
    var showPreferenceProfilesSheet by rememberSaveable(initialSection, initialProfileData) {
        mutableStateOf(initialSection == "preference_profiles" || !initialProfileData.isNullOrBlank())
    }
    var showFrequenciesSheet by remember { mutableStateOf(false) }
    var showCommunityDataSheet by remember { mutableStateOf(false) }
    var communityDataSettingsFeatureId by remember { mutableStateOf<String?>(null) }
    var communityDataReturnTarget by remember { mutableStateOf<String?>(null) }
    var photosSettingsReturnTarget by remember { mutableStateOf("site") }
    var showExternalLinksSheet by remember { mutableStateOf(false) }
    var showStartupPageSheet by remember { mutableStateOf(false) }
    var showThroughputCalculatorSettingsSheet by remember { mutableStateOf(false) }
    var showThroughputCalculationDefaultsSheet by remember { mutableStateOf(false) }
    var showSpeedtestsSettingsSheet by remember { mutableStateOf(false) }
    // On préparera les autres (showHomeSettingsSheet, etc.) dans la prochaine étape

    // La sauvegarde de la page de démarrage
    var startupPage by remember { mutableStateOf(HomePrefs.startupPage(prefs)) }
    var showHomeSettingsSheet by remember { mutableStateOf(false) }
    var showMoreSettingsSheet by remember { mutableStateOf(false) }
    var showBottomNavSettingsSheet by remember { mutableStateOf(false) }
    var showSimpleDrawerSettingsSheet by remember { mutableStateOf(false) }
    // Ordre partagé avec la page d'accueil, qui se réordonne aussi par appui long : chacun doit
    // voir tout de suite ce que l'autre a déplacé, d'où l'état commun plutôt qu'une copie locale.
    val pagesOrder by AppConfig.pagesOrder
    val moreOrder by AppConfig.moreOrder
    val bottomNavTabs by AppConfig.bottomNavTabs
    val simpleDrawerOrder by AppConfig.simpleDrawerOrder
    var showNearbySettingsSheet by remember { mutableStateOf(false) }
    var pageSpeedtestsFilterMajorEnb by remember { mutableStateOf(prefs.getBoolean(SiteSpeedtestsPagePreferences.FILTER_MAJOR_ENB, SiteSpeedtestsPagePreferences.DEFAULT_FILTER_MAJOR_ENB)) }
    var pageSpeedtestsIncludeMissingEnb by remember { mutableStateOf(prefs.getBoolean(SiteSpeedtestsPagePreferences.INCLUDE_MISSING_ENB, SiteSpeedtestsPagePreferences.DEFAULT_INCLUDE_MISSING_ENB)) }
    var pageSpeedtestsShowCount by remember { mutableStateOf(prefs.getBoolean(SiteSpeedtestsPagePreferences.SHOW_COUNT, SiteSpeedtestsPagePreferences.DEFAULT_SHOW_COUNT)) }
    var pageSpeedtestsShowRadio by remember { mutableStateOf(prefs.getBoolean(SiteSpeedtestsPagePreferences.SHOW_RADIO, SiteSpeedtestsPagePreferences.DEFAULT_SHOW_RADIO)) }
    var pageSpeedtestsShowNetwork by remember { mutableStateOf(prefs.getBoolean(SiteSpeedtestsPagePreferences.SHOW_NETWORK, SiteSpeedtestsPagePreferences.DEFAULT_SHOW_NETWORK)) }
    var pageSpeedtestsShowCoordinates by remember { mutableStateOf(prefs.getBoolean(SiteSpeedtestsPagePreferences.SHOW_COORDINATES, SiteSpeedtestsPagePreferences.DEFAULT_SHOW_COORDINATES)) }
    var pageSpeedtestsBestMetric by remember {
        mutableStateOf(
            SiteSpeedtestsPagePreferences.normalizeSortMetric(
                prefs.getString(SiteSpeedtestsPagePreferences.BEST_METRIC, SiteSpeedtestsPagePreferences.DEFAULT_BEST_METRIC)
            )
        )
    }
    var pageSpeedtestsSortMetric by remember {
        mutableStateOf(
            SiteSpeedtestsPagePreferences.normalizeSortMetric(
                prefs.getString(SiteSpeedtestsPagePreferences.SORT_METRIC, SiteSpeedtestsPagePreferences.DEFAULT_SORT_METRIC)
            )
        )
    }
    var pageSpeedtestsSortDescending by remember { mutableStateOf(prefs.getBoolean(SiteSpeedtestsPagePreferences.SORT_DESCENDING, SiteSpeedtestsPagePreferences.DEFAULT_SORT_DESCENDING)) }
    var nearbyOrder by remember { mutableStateOf(prefs.getString("nearby_order", "search,sites")!!.split(",")) }
    var showSearchBar by remember { mutableStateOf(prefs.getBoolean("show_search_bar", true)) }
    var showSearchSuggestions by remember { mutableStateOf(prefs.getBoolean("show_search_suggestions", true)) }
    var showNearbySites by remember { mutableStateOf(prefs.getBoolean("show_nearby_sites", true)) }

    LaunchedEffect(Unit) {
        AppConfig.uiScalePercent.intValue = AppConfig.readUiScalePercent(prefs)
        showNearbyPage = HomePrefs.showNearbyPage.read(prefs)
        showMapPage = HomePrefs.showMapPage.read(prefs)
        showCompassPage = HomePrefs.showCompassPage.read(prefs)
        showStatsPage = HomePrefs.showStatsPage.read(prefs)
    }

    val logoResId by AppIconManager.currentIconRes

    fun updateSharedPhotosVisibility(visible: Boolean) {
        pageSupportPhotos = visible
        AppConfig.siteShowPhotos.value = visible
        prefs.edit()
            .putBoolean(SupportPagePrefs.photos.key, visible)
            .putBoolean(SitePagePrefs.photos.key, visible)
            .apply()
    }

    fun resetSpeedtestsSettings() {
        SiteSpeedtestsPagePreferences.reset(prefs)
        pageSpeedtestsFilterMajorEnb = SiteSpeedtestsPagePreferences.DEFAULT_FILTER_MAJOR_ENB
        pageSpeedtestsIncludeMissingEnb = SiteSpeedtestsPagePreferences.DEFAULT_INCLUDE_MISSING_ENB
        pageSpeedtestsShowCount = SiteSpeedtestsPagePreferences.DEFAULT_SHOW_COUNT
        pageSpeedtestsShowRadio = SiteSpeedtestsPagePreferences.DEFAULT_SHOW_RADIO
        pageSpeedtestsShowNetwork = SiteSpeedtestsPagePreferences.DEFAULT_SHOW_NETWORK
        pageSpeedtestsShowCoordinates = SiteSpeedtestsPagePreferences.DEFAULT_SHOW_COORDINATES
        pageSpeedtestsBestMetric = SiteSpeedtestsPagePreferences.DEFAULT_BEST_METRIC
        pageSpeedtestsSortMetric = SiteSpeedtestsPagePreferences.DEFAULT_SORT_METRIC
        pageSpeedtestsSortDescending = SiteSpeedtestsPagePreferences.DEFAULT_SORT_DESCENDING
    }

    var hasAppliedInitialSectionSheet by rememberSaveable(initialSection) { mutableStateOf(false) }
    LaunchedEffect(initialSection) {
        if (hasAppliedInitialSectionSheet) return@LaunchedEffect
        hasAppliedInitialSectionSheet = true
        when (initialSection) {
            // Roue dentée d'une page : on se pose sur la section « Pages », d'où la feuille est
            // issue, pour que la refermer laisse sous les yeux les réglages des pages voisines.
            // Section fermée par le drapeau distant : on retombe sur Préférences, comme avant,
            // plutôt que d'ouvrir une section qui n'est rendue nulle part.
            "nearby", "map", "compass", "support", "site", "frequency_reference", "throughput" -> {
                kotlinx.coroutines.delay(300)
                val anchorSection = if (featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.PAGES_CUSTOMIZATION)) {
                    SECTION_PAGES
                } else {
                    SECTION_PREFERENCES
                }
                activeSectionIndex = anchorSection
                if (useSectionsHome) {
                    openedSection = anchorSection
                } else if (navMode == 0 || !isWideScreen) {
                    lockedAnchorTarget = SettingsAnchorTarget.Section(anchorSection)
                }
                when (initialSection) {
                    "nearby" -> showNearbySettingsSheet = true
                    "map" -> showMapSettingsSheet = true
                    "compass" -> showCompassSettingsSheet = true
                    "support" -> showSupportSettingsSheet = true
                    "site" -> showSiteSettingsSheet = true
                    "frequency_reference" -> showFrequencyReferenceSettingsSheet = true
                    "throughput" -> showThroughputCalculatorSettingsSheet = true
                }
            }
            "garmin", "garmin_companion" -> {
                kotlinx.coroutines.delay(200)
                activeSectionIndex = SECTION_SYSTEM
                if (useSectionsHome) {
                    openedSection = SECTION_SYSTEM
                } else if (navMode == 0 || !isWideScreen) {
                    lockedAnchorTarget = SettingsAnchorTarget.Section(SECTION_SYSTEM)
                }
            }
        }
    }

    val handleBgLocationGranted: () -> Unit = {
        isBgLocationGranted = true
        if (pendingWidgetAddAfterBgLocation) {
            pendingWidgetAddAfterBgLocation = false
            triggerBgDisclosure = false
            if (useSectionsHome) {
                openSection(SECTION_BACKGROUND)
            } else {
                activeSectionIndex = SECTION_BACKGROUND
                lockedAnchorTarget = SettingsAnchorTarget.Section(SECTION_BACKGROUND)
            }
            showWidgetPickerSheet = true
        }
    }

    val onAddWidgetClick: () -> Unit = {
        if (isBackgroundLocationGranted(context)) {
            showWidgetPickerSheet = true
        } else {
            pendingWidgetAddAfterBgLocation = true
            triggerBgDisclosure = true
            if (useSectionsHome) {
                openSection(SECTION_SYSTEM)
            } else {
                activeSectionIndex = SECTION_SYSTEM
                lockedAnchorTarget = SettingsAnchorTarget.Section(SECTION_SYSTEM)
            }
        }
    }

    val settingsLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(settingsLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val granted = isBackgroundLocationGranted(context)
                isBgLocationGranted = granted
                if (granted && pendingWidgetAddAfterBgLocation) {
                    handleBgLocationGranted()
                }
            }
        }
        settingsLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { settingsLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // ⚠️ Cette liste est INDEXÉE par le numéro de section (`menuItems[section]` plus bas) : son
    // ordre doit rester celui des constantes SECTION_*. Une section fermée par un drapeau distant
    // y reste donc présente — c'est `visibleMenuItems` qui la retire de l'affichage.
    val menuItems = listOf(
        Triple(stringResource(R.string.settings_section_appearance), Icons.Outlined.Palette, SECTION_APPEARANCE),
        Triple(stringResource(R.string.settings_section_mapping), Icons.Outlined.Map, SECTION_MAPPING),
        Triple(stringResource(R.string.settings_section_preferences), Icons.Outlined.Tune, SECTION_PREFERENCES),
        Triple(stringResource(R.string.settings_pages_customization_title), Icons.Outlined.Edit, SECTION_PAGES),
        Triple(stringResource(R.string.settings_section_background), Icons.Outlined.Notifications, SECTION_BACKGROUND),
        Triple(stringResource(R.string.settings_section_system), Icons.Outlined.Settings, SECTION_SYSTEM),
        Triple(stringResource(R.string.settings_section_database), Icons.Outlined.Storage, SECTION_DATABASE)
    )
    val pagesCustomizationEnabled = featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.PAGES_CUSTOMIZATION)
    val visibleMenuItems = menuItems.filter { it.third != SECTION_PAGES || pagesCustomizationEnabled }

    // Les boutons de la section « Pages ». Ils n'ont plus qu'à ouvrir leur feuille : la section
    // reste affichée dessous, il n'y a plus de feuille parente à refermer puis à rouvrir.
    val pagesSectionActions = PagesSectionActions(
        onStartupPage = { safeClick { showStartupPageSheet = true } },
        onHome = { safeClick { showHomeSettingsSheet = true } },
        onMore = { safeClick { showMoreSettingsSheet = true } },
        onBottomNav = { safeClick { showBottomNavSettingsSheet = true } },
        onSimpleDrawer = { safeClick { showSimpleDrawerSettingsSheet = true } },
        onNearby = { safeClick { showNearbySettingsSheet = true } },
        onMap = { safeClick { showMapSettingsSheet = true } },
        onCompass = { safeClick { showCompassSettingsSheet = true } },
        onStats = { safeClick { showStatsSettingsSheet = true } },
        onDepartmentStats = { safeClick { showDepartmentStatsSettingsSheet = true } },
        onAbout = { safeClick { showAboutPageSettingsSheet = true } },
        onChangelogs = { safeClick { showChangelogSettingsSheet = true } },
        onSupport = { safeClick { showSupportSettingsSheet = true } },
        onSite = { safeClick { showSiteSettingsSheet = true } },
        onFrequencyReference = { safeClick { showFrequencyReferenceSettingsSheet = true } },
        onSpeedtests = { safeClick { showSpeedtestsSettingsSheet = true } },
        onTheoreticalCoverage = { safeClick { showCoverageDefaultsSheet = true } },
        onElevationProfile = { safeClick { showElevationDefaultsSheet = true } },
        onThroughputCalculator = { safeClick { showThroughputCalculatorSettingsSheet = true } }
    )
    val sectionBoundsSnapshot = sectionBounds.toMap()
    val databaseBounds = sectionBoundsSnapshot[SECTION_DATABASE] ?: SettingsSectionBounds()
    val sectionAnchorModifiers = sectionBringIntoViewRequesters.mapIndexed { index, requester ->
        Modifier
            .bringIntoViewRequester(requester)
            .onGloballyPositioned { coordinates ->
                val top = coordinates.positionInRoot().y
                sectionRootPositions[index] = top
                sectionBounds[index] = SettingsSectionBounds(top = top, height = coordinates.size.height)
            }
    }
    // Ancres fines de la section base de données : réutilisées par l'affichage par sections
    // (téléphone) pour que les notifications gardent leur défilement précis.
    val offlineMapsAnchorModifier = Modifier
        .bringIntoViewRequester(offlineMapsBringIntoViewRequester)
        .onGloballyPositioned { coordinates ->
            offlineMapsBounds = SettingsSectionBounds(
                top = coordinates.positionInRoot().y,
                height = coordinates.size.height
            )
        }
    val databaseCardAnchorModifiers = DATABASE_CARD_ANCHORS.associateWith { anchor ->
        Modifier
            .bringIntoViewRequester(databaseCardRequesters.getValue(anchor))
            .onGloballyPositioned { coordinates ->
                databaseCardBounds[anchor] = SettingsSectionBounds(
                    top = coordinates.positionInRoot().y,
                    height = coordinates.size.height
                )
            }
    }

    // Recherche : index de tous les paramètres trouvables depuis la barre de recherche.
    val resources = androidx.compose.ui.platform.LocalResources.current
    val settingsSearchEntries = remember(featureFlags, appLanguage, isWideScreen, resources) {
        buildList {
            fun entry(title: String, keywords: String, section: Int, openAction: (() -> Unit)? = null) {
                val meta = menuItems[section]
                add(
                    SettingsSearchEntry(
                        title = title,
                        keywords = keywords,
                        sectionLabel = meta.first,
                        icon = meta.second,
                        onClick = { if (openAction != null) searchOpen(section, openAction) else searchScrollTo(section) }
                    )
                )
            }

            // Entrée qui n'appartient à aucune section (elle vit sur l'accueil des réglages) :
            // on l'étiquette simplement « Paramètres » au lieu d'une section trompeuse.
            fun directEntry(title: String, keywords: String, icon: ImageVector, action: () -> Unit) {
                add(
                    SettingsSearchEntry(
                        title = title,
                        keywords = keywords,
                        sectionLabel = resources.getString(R.string.nav_settings),
                        icon = icon,
                        onClick = { searchOpen(null, action) }
                    )
                )
            }

            // --- Apparence ---
            entry(resources.getString(R.string.appearance_theme_title), "theme thème clair sombre systeme dark light mode nuit jour couleur apparence", SECTION_APPEARANCE)
            entry(resources.getString(R.string.settings_nav_mode_title), "mode navigation barre selection onglets bas accueil standard", SECTION_APPEARANCE) { showNavModeSheet = true }
            if (useOneUi) {
                entry(resources.getString(R.string.settings_bottom_nav_opacity_title), "transparence flou blur opacite barre navigation bas selection one ui", SECTION_APPEARANCE)
            }
            entry(resources.getString(R.string.appstrings_color_palette_title), "palette couleur color accent teinte material", SECTION_APPEARANCE) { showColorPalettePage = true }
            entry(resources.getString(R.string.appearance_one_ui_title), "one ui oneui samsung style interface bulle", SECTION_APPEARANCE)
            entry(resources.getString(R.string.appearance_scroll_blur_title), "flou blur defilement transparence effet", SECTION_APPEARANCE)
            entry(resources.getString(R.string.appearance_app_icon_title), "icone icon launcher logo application accueil", SECTION_APPEARANCE) { showIconSheet = true }
            entry(resources.getString(R.string.appearance_in_app_logo_title), "logo dessin drawing application interne", SECTION_APPEARANCE) { showLogoDrawingSheet = true }
            entry(resources.getString(R.string.appearance_logo_material_waves_title), "logo accent couleur waves material palette theme geotower georadio fun", SECTION_APPEARANCE)
            entry(resources.getString(R.string.appearance_menu_size_title), "taille menu size police texte echelle zoom", SECTION_APPEARANCE)
            if (isWideScreen) {
                entry(resources.getString(R.string.settings_display_style_title), "affichage display plein ecran split divise tablette", SECTION_APPEARANCE)
            }

            // --- Cartographie ---
            entry(resources.getString(R.string.settings_section_mapping), "carte map fond fournisseur ign osm topo provider tuiles", SECTION_MAPPING)
            entry(resources.getString(R.string.mapping_style_title), "style carte clair sombre satellite couleur", SECTION_MAPPING)
            entry(resources.getString(R.string.appstrings_map_smooth_location_option), "repere position gps fluide glissement lissage", SECTION_MAPPING)
            entry(resources.getString(R.string.settings_map_location_zoom_title), "zoom niveau localisation position recentrage bouton gps echelle", SECTION_MAPPING)
            entry(resources.getString(R.string.map_clustering_strength_title), "cluster clustering densite regroupement antennes marqueurs force puissance intensite", SECTION_MAPPING)
            entry(resources.getString(R.string.appstrings_offline_maps_title), "cartes hors ligne offline maps telechargement tuiles mapsforge", SECTION_MAPPING)

            // --- Préférences ---
            entry(resources.getString(R.string.settings_default_country_title), "pays country france canada defaut carte", SECTION_PREFERENCES) { showDefaultCountrySheet = true }
            entry(resources.getString(R.string.settings_default_operator), "operateur operator orange sfr free bouygues rogers bell telus videotron freedom sasktel canada sim defaut", SECTION_PREFERENCES) { showOperatorSheet = true }
            entry(resources.getString(R.string.settings_app_language), "langue language francais anglais traduction locale", SECTION_PREFERENCES) { showLanguageSheet = true }
            entry(resources.getString(R.string.settings_units_title), "unites units distance vitesse metre km mesure imperial", SECTION_PREFERENCES) { showUnitSheet = true }
            entry(resources.getString(R.string.settings_tech_order_title), "ordre tri technologies frequences 5g 4g 3g 2g croissant decroissant", SECTION_PREFERENCES) { showTechOrderSheet = true }
            if (featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.EXTERNAL_LINKS_SETTINGS)) {
                entry(resources.getString(R.string.settings_external_links_title), "liens externes links cartoradio sites web", SECTION_PREFERENCES) { showExternalLinksSheet = true }
            }
            if (featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.SHARE_SETTINGS)) {
                entry(resources.getString(R.string.settings_default_share_content_title), "partage share image contenu carte antenne support", SECTION_PREFERENCES) { showShareSelectorSheet = true }
            }

            // --- Pages ---
            // Une entrée PAR page, et non plus une seule pour toute la personnalisation : taper
            // « boussole » ou « azimut » doit tomber sur le réglage, pas sur un menu à fouiller.
            if (pagesCustomizationEnabled) {
                entry(resources.getString(R.string.settings_pages_customization_title), "pages personnalisation blocs reorganiser masquer astuces bulle rappel appui long defilement", SECTION_PAGES)
                if (!AppConfig.simpleModeActive()) {
                    entry(resources.getString(R.string.appstrings_startup_page_settings), "demarrage startup page ouverture lancement", SECTION_PAGES) { showStartupPageSheet = true }
                    if (!AppConfig.isBottomNavActive()) {
                        entry(resources.getString(R.string.appstrings_page_home_settings), "accueil home menu ordre pages bouton aide reorganiser appui long", SECTION_PAGES) { showHomeSettingsSheet = true }
                    } else {
                        entry(resources.getString(R.string.settings_page_more_title), "plus menu ordre pages reorganiser appui long", SECTION_PAGES) { showMoreSettingsSheet = true }
                        entry(resources.getString(R.string.settings_page_bottom_nav_title), "barre navigation onglets ordre bas", SECTION_PAGES) { showBottomNavSettingsSheet = true }
                    }
                } else {
                    entry(resources.getString(R.string.settings_page_simple_drawer_title), "volet lateral tiroir drawer mode simplifie ordre boutons reorganiser appui long", SECTION_PAGES) { showSimpleDrawerSettingsSheet = true }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.NEARBY)) {
                    entry(resources.getString(R.string.appstrings_page_nearby_settings), "proximite nearby recherche suggestions rayon distance", SECTION_PAGES) { showNearbySettingsSheet = true }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.MAP)) {
                    entry(resources.getString(R.string.appstrings_page_map_settings), "carte map marqueur azimut cone boite a outils filtres position echelle boussole vitesse", SECTION_PAGES) { showMapSettingsSheet = true }
                }
                if (AppConfig.hasCompass.value && featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.COMPASS)) {
                    entry(resources.getString(R.string.appstrings_page_compass_settings), "boussole compass azimut cap precision gps blocs", SECTION_PAGES) { showCompassSettingsSheet = true }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.STATS)) {
                    entry(resources.getString(R.string.appstrings_stats_title), "statistiques stats blocs frequences graphiques affichage", SECTION_PAGES) { showStatsSettingsSheet = true }
                    entry(resources.getString(R.string.department_stats_title), "departement department statistiques blocs autorisations", SECTION_PAGES) { showDepartmentStatsSettingsSheet = true }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.ABOUT)) {
                    entry(resources.getString(R.string.appstrings_about), "a propos about parties sections ordre visibilite defilant defilement scrolling une a la fois", SECTION_PAGES) { showAboutPageSettingsSheet = true }
                    entry(resources.getString(R.string.appstrings_changelogs_history_title), "changelog changelogs historique versions evolutions mises a jour notes statistiques scroll aides", SECTION_PAGES) { showChangelogSettingsSheet = true }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SUPPORT_DETAIL)) {
                    entry(resources.getString(R.string.appstrings_page_support_settings), "support pylone fiche blocs mini carte photos operateurs", SECTION_PAGES) { showSupportSettingsSheet = true }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.SITE_DETAIL)) {
                    val siteEntryTitle = if (AppConfig.simpleModeActive()) {
                        resources.getString(R.string.appstrings_page_site_embedded_settings)
                    } else {
                        resources.getString(R.string.appstrings_page_site_settings)
                    }
                    entry(siteEntryTitle, "site antenne fiche operateur blocs frequences photos speedtest hauteur azimut", SECTION_PAGES) { showSiteSettingsSheet = true }
                    if (featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SITE_FREQUENCIES)) {
                        entry(
                            resources.getString(R.string.appstrings_frequency_reference_title),
                            "frequences bandes frequency reference spectre mhz ghz 2g 3g 4g 5g france international ordre tri",
                            SECTION_PAGES
                        ) { showFrequencyReferenceSettingsSheet = true }
                    }
                    entry(resources.getString(R.string.appstrings_page_speedtests_settings), "speedtests debits mesures filtres tri enb", SECTION_PAGES) { showSpeedtestsSettingsSheet = true }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.THEORETICAL_COVERAGE)) {
                    entry(resources.getString(R.string.appstrings_coverage_button), "couverture theorique coverage lobe propagation portee", SECTION_PAGES) { showCoverageDefaultsSheet = true }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.ELEVATION_PROFILE)) {
                    entry(resources.getString(R.string.appstrings_elevation_profile_title), "profil altimetrique elevation terrain batiments obstacles relief", SECTION_PAGES) { showElevationDefaultsSheet = true }
                }
                if (featureFlags.isScreenEnabled(RemoteFeatureFlags.Screens.THROUGHPUT_CALCULATOR)) {
                    entry(resources.getString(R.string.appstrings_throughput_calculator_title), "calculateur debit throughput blocs hypotheses bandes", SECTION_PAGES) { showThroughputCalculatorSettingsSheet = true }
                }
            }

            // --- Notifications et arrière-plan ---
            entry(resources.getString(R.string.appstrings_app_notifications_title), "notifications app autoriser permission activer couper toutes", SECTION_BACKGROUND)
            entry(resources.getString(R.string.appstrings_update_notif_setting_title), "notification mise a jour update base donnees alerte", SECTION_BACKGROUND)
            entry(resources.getString(R.string.appstrings_live_notification_title), "notification live suivi temps reel antenne direct", SECTION_BACKGROUND)
            entry(resources.getString(R.string.appstrings_live_location_accuracy_title), "precision gps position live exactitude", SECTION_BACKGROUND)
            entry(
                resources.getString(R.string.appstrings_low_power_title),
                "faible consommation economie batterie eco energie basse performance low power mode",
                SettingsSectionIds.forSearchEntry(SettingsSearchEntryId.LOW_POWER)
            )
            entry(resources.getString(R.string.appstrings_widget_refresh_title), "widget frequence rafraichissement synchronisation accueil", SECTION_BACKGROUND)

            // --- Système ---
            entry(resources.getString(R.string.appstrings_manage_permissions), "permissions autorisations systeme application acces", SECTION_SYSTEM)
            entry(resources.getString(R.string.appstrings_bg_location_perm_title), "position arriere plan background localisation permission autorisation", SECTION_SYSTEM)
            entry(
                resources.getString(R.string.appstrings_diagnostic_api_dialog_title),
                "serveur server miroir mirror principal secours bascule api hote host reseau geotower cajejuma",
                SettingsSectionIds.forSearchEntry(SettingsSearchEntryId.API_SERVER)
            )
            entry(resources.getString(R.string.appstrings_diagnostic_title), "diagnostic logs debogage info journal probleme", SECTION_SYSTEM) { openDiagnostic() }

            // --- Base de données ---
            entry(resources.getString(R.string.settings_section_database), "base de donnees database telechargement anfr isde ised canada support antenne", SECTION_DATABASE)
            entry(
                resources.getString(R.string.appstrings_about_download_app_title),
                "mettre a jour application play store telecharger version mise a jour app store",
                SECTION_DATABASE
            )
            entry(resources.getString(R.string.appstrings_radio_data_title), "radio donnees frequences base anfr", SECTION_DATABASE)
            // Pannes : la carte de la section télécharge le fichier serveur, ou lance la génération
            // locale selon le niveau de traitement local — les deux vocabulaires mènent donc ici.
            entry(resources.getString(R.string.outage_download_title), "pannes sites hs telecharger actualiser generer copie hors ligne serveur coupures", SECTION_DATABASE)
            // La page a été rebaptisée « Provenance des données » : on garde son ancien nom dans les
            // mots-clés, pour qui la cherche encore sous « traitement local ».
            entry(resources.getString(R.string.local_mode_settings_title), "provenance origine source des donnees serveur appareil traitement local autonomie hors ligne generation", SECTION_DATABASE) { openSidePane(SettingsSidePane.LocalMode, "local_mode") }
            // Les pannes n'ont pas de page dédiée : leurs réglages d'exécution (fréquence,
            // arrière-plan, mise à jour immédiate) s'affichent DANS cette section, sous la carte
            // des sites en panne, dès que le cran les récupère sur l'appareil. La recherche mène
            // donc à la section, plus à la page « Provenance des données » qui ne porte que le choix.
            entry(resources.getString(R.string.outage_local_settings_title), "coupures pannes source sites hs operateurs frequence arriere plan", SECTION_DATABASE)

            // --- Entrées directes (hors section) ---
            // Le mode simplifié vit en tête des réglages : le résultat referme la recherche (et la
            // section ouverte) pour ramener sur la page où sa carte est visible.
            if (featureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIMPLE_MODE_ENABLED)) {
                directEntry(
                    resources.getString(R.string.settings_simple_mode_title),
                    "mode simplifie simple carte demarrage tiroir menu lateral debutant epure",
                    Icons.Outlined.Tune
                ) { openSection(null) }
            }
            if (!AppConfig.blockCommunityAndUpdates()) {
                directEntry(
                    resources.getString(R.string.photos_favorites_title),
                    "photos favorites galerie images preferees",
                    Icons.Default.PhotoLibrary
                ) { openSidePane(SettingsSidePane.PhotosFavorites, "photos_favorites") }
                directEntry(
                    resources.getString(R.string.photo_reports_title),
                    "signalements signaler photos signalquest moderation retrait",
                    Icons.Default.Flag
                ) { openSidePane(SettingsSidePane.PhotoReports, "photo_reports") }
            }
            // Les deux journaux locaux sont derrière un bouton commun : la recherche garde leurs
            // deux vocabulaires, mais mène à la page qui les regroupe.
            directEntry(
                resources.getString(R.string.histories_title),
                "historiques historique envoi photos signalquest upload signalements signalement partages partage export pdf sites supports genere notifications notification journal alertes rappels",
                Icons.Default.History
            ) { openSidePane(SettingsSidePane.Histories, "histories") }
            directEntry(
                resources.getString(R.string.department_stats_title),
                "statistiques departement departements supports stations antennes densite habitants km2 population",
                Icons.Default.BarChart
            ) { navController.navigate(DEPARTMENT_STATS_ROUTE) }
            directEntry(
                resources.getString(R.string.backup_title),
                "sauvegarde backup restauration restaurer export exporter import importer transfert changer telephone migration donnees historiques fusion",
                Icons.Outlined.Backup
            ) { openSidePane(SettingsSidePane.Backup, "backup") }
            directEntry(
                resources.getString(R.string.hidden_sites_title),
                "sites masques cachés cache retrait operateur antenne retablir restaurer",
                Icons.Outlined.VisibilityOff
            ) { openSidePane(SettingsSidePane.HiddenSites, "hidden_sites") }
            directEntry(
                resources.getString(R.string.preference_profiles_title),
                "profil profils profiles preferences sauvegarde configuration",
                Icons.Outlined.Bookmarks
            ) { showPreferenceProfilesSheet = true }
        }
    }

    if (isWideScreen && navMode == 0) {
        LaunchedEffect(
            scrollState,
            visibleMenuItems,
            scrollViewportTop
        ) {
            androidx.compose.runtime.snapshotFlow {
                Triple(
                    Triple(scrollState.value, scrollState.maxValue, scrollState.canScrollForward),
                    sectionRootPositions.toMap(),
                    scrollViewportTop
                )
            }.collect { (scrollMetrics, roots, viewportTop) ->
                val (_, maxValue, canScrollForward) = scrollMetrics
                if (visibleMenuItems.isNotEmpty() && roots.size >= visibleMenuItems.size) {
                    val activationLine = viewportTop + 24f
                    val databaseSectionIndex = visibleMenuItems.last().third
                    val regularSectionIndices = visibleMenuItems.dropLast(1).map { it.third }.toSet()
                    // La dernière section est difficile à « activer » au défilement : on l'autorise
                    // quand on y arrive par un lien profond.
                    val allowDatabaseSelectionBeforeEnd =
                        initialSection == "database" || initialDatabaseCardAnchor != null
                    val selectableSectionRoots = roots.filterKeys {
                        it in regularSectionIndices || (allowDatabaseSelectionBeforeEnd && it == databaseSectionIndex)
                    }
                    val isAtScrollEnd = maxValue > 0 && !canScrollForward
                    val nextSection = if (isAtScrollEnd) {
                        databaseSectionIndex
                    } else {
                        selectableSectionRoots.entries
                            .filter { it.value <= activationLine }
                            .maxByOrNull { it.value }
                            ?.key
                            ?: selectableSectionRoots.minByOrNull { it.value }?.key
                    }
                    if (nextSection != null) activeSectionIndex = nextSection
                }
            }
        }
    }

    LaunchedEffect(
        databaseBounds,
        scrollViewportTop,
        scrollViewportBottom,
        activeSectionIndex,
        openedSection,
        navMode,
        isWideScreen
    ) {
        val isDatabasePageOpen = useSectionsHome && openedSection == SECTION_DATABASE
        if (isDatabasePageOpen || isDisplayedAsMuchAsPossible(databaseBounds)) {
            DownloadNotificationCenter.clearDatabaseSectionNotifications(context)
        }
    }

    Scaffold(
        containerColor = mainBgColor,
        // L'écran est déjà posé dans un `Box(padding(innerPadding))` du NavHost, donc DÉJÀ décalé
        // sous la barre d'état. Sans ça, le Scaffold sans barre supérieure (grand écran) rajoute
        // l'inset une seconde fois : la hauteur de la barre d'état — celle de l'encoche sur un
        // Fold, ~40 dp — était comptée deux fois. Avec une barre supérieure (téléphone), le padding
        // vaut la hauteur de la barre et ne change pas.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!isWideScreen) {
                // On remet la vraie barre supérieure pour les téléphones !
                if (showColorPalettePage) {
                    fr.geotower.ui.components.ColorPaletteTopBar(onBack = { showColorPalettePage = false })
                } else {
                    val phoneOpenSection = openedSection?.takeIf { usePhoneSections }
                    GeoTowerBackTopBar(
                        title = phoneOpenSection?.let { menuItems[it].first }
                            ?: stringResource(R.string.nav_settings),
                        // Même échelle que le retour système : recherche, puis section, puis sortie.
                        onBack = {
                            when {
                                isSearchActive -> settingsSearchQuery = ""
                                phoneOpenSection != null -> openSection(null)
                                else -> safeBackNavigation.navigateBack()
                            }
                        },
                        backgroundColor = MaterialTheme.colorScheme.background,
                        actions = {
                            // Bascule « un bouton par section » ↔ « tout sur une page ».
                            IconButton(
                                onClick = {
                                    safeClick("settings_sections_mode") {
                                        setSettingsSectionsMode(!settingsSectionsMode)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (settingsSectionsMode) {
                                        Icons.Outlined.ViewAgenda
                                    } else {
                                        Icons.Outlined.Dashboard
                                    },
                                    contentDescription = stringResource(R.string.settings_navigation_mode_title),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        // 🚀 NOUVEL AFFICHAGE QUI UTILISE LE COMPOSANT COMMUN
        if (showColorPalettePage) {
            Column(
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize()
                    .background(mainBgColor)
            ) {
                if (isWideScreen) {
                    fr.geotower.ui.components.ColorPaletteTopBar(onBack = { showColorPalettePage = false })
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .colorPaletteFadingEdge(colorPaletteScrollState)
                        .verticalScroll(colorPaletteScrollState)
                        .padding(horizontal = if (isWideScreen) sizing.spacing(48.dp) else sizing.spacing(24.dp))
                        .navigationBarsPadding()
                ) {
                    fr.geotower.ui.components.ColorPalettePickerContent(
                        modifier = Modifier.padding(top = sizing.spacing(16.dp), bottom = sizing.spacing(48.dp)),
                        useOneUi = useOneUi,
                        bubbleColor = bubbleBaseColor
                    )
                }
            }
        } else {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth(leftPaneWidthFraction).fillMaxHeight()) {
        fr.geotower.ui.components.ResponsiveDualPaneLayout(
            // 🚨 CORRECTION 1 : On utilise uniquement le padding du haut
            modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
            isSidebarAllowed = !isSidePaneActive,
            // ✅ AJOUT : onCloseSidebar
            sidebar = { width, onCloseSidebar ->
                // Seul le contenu de la barre latérale doit défiler : les actions retour/menu
                // restent toujours accessibles en haut du volet.
                val sidebarScrollState = rememberScrollState()
                Row(modifier = Modifier.width(width).fillMaxHeight().background(mainBgColor)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                // Comme sur téléphone : la recherche se referme avant de quitter,
                                // et en mode pages on revient d'abord à l'accueil des sections.
                                onClick = {
                                    when {
                                        isSearchActive -> settingsSearchQuery = ""
                                        useWideSections && openedSection != null -> openSection(null)
                                        else -> safeBackNavigation.navigateBack()
                                    }
                                },
                                enabled = isSearchActive || (useWideSections && openedSection != null) || !safeBackNavigation.isLocked,
                                modifier = Modifier.padding(start = sizing.spacing(8.dp))
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                            }
                            IconButton(
                                onClick = onCloseSidebar,
                                modifier = Modifier.padding(end = sizing.spacing(8.dp))
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        Spacer(Modifier.height(sizing.spacing(8.dp)))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                // Le fondu bas signale les entrées cachées sans ajouter un
                                // contrôle visuel permanent dans ce volet de navigation.
                                .geoTowerFadingEdge(sidebarScrollState, requireScrollableContent = true)
                                .verticalScroll(sidebarScrollState)
                                .padding(bottom = sizing.spacing(16.dp) + fr.geotower.ui.components.geoTowerBottomContentPadding())
                        ) {
                            // Mode « pages » : première entrée = l'accueil des sections, sur lequel on
                            // arrive en ouvrant les réglages. Sans elle, la barre latérale n'offrirait
                            // aucun moyen d'y revenir une fois une section ouverte.
                            if (useWideSections) {
                                NavigationMenuItem(
                                    stringResource(R.string.settings_sections_home_title),
                                    Icons.Outlined.Dashboard,
                                    openedSection == null,
                                    isDark
                                ) {
                                    openSection(null)
                                }
                                Spacer(Modifier.height(sizing.spacing(8.dp)))
                            }
                            visibleMenuItems.forEach { (title, icon, index) ->
                                val isSelected = if (useWideSections) openedSection == index else activeSectionIndex == index
                                NavigationMenuItem(title, icon, isSelected, isDark) {
                                    if (isSearchActive) settingsSearchQuery = ""
                                    activeSectionIndex = index
                                    if (navMode == 0) {
                                        lockedAnchorTarget = SettingsAnchorTarget.Section(index)
                                    } else {
                                        // Mode « pages » : la nouvelle section remplace l'ancienne (ou
                                        // l'accueil), on repart de son début (sinon on hérite du
                                        // défilement précédent).
                                        openSection(index)
                                    }
                                }
                            }
                            Spacer(Modifier.height(sizing.spacing(8.dp)))
                            HorizontalDivider(modifier = Modifier.padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(8.dp)), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            // Entrées directes : une galerie et un méta-réglage, pas des sections.
                            if (!AppConfig.blockCommunityAndUpdates()) {
                                NavigationMenuItem(stringResource(R.string.photos_favorites_title), Icons.Default.PhotoLibrary, false, isDark) {
                                    safeClick { openSidePane(SettingsSidePane.PhotosFavorites, "photos_favorites") }
                                }
                                Spacer(Modifier.height(sizing.spacing(8.dp)))
                                NavigationMenuItem(stringResource(R.string.photo_reports_title), Icons.Default.Flag, false, isDark) {
                                    safeClick { openSidePane(SettingsSidePane.PhotoReports, "photo_reports") }
                                }
                                Spacer(Modifier.height(sizing.spacing(8.dp)))
                            }
                            NavigationMenuItem(stringResource(R.string.histories_title), Icons.Default.History, false, isDark) {
                                safeClick { openSidePane(SettingsSidePane.Histories, "histories") }
                            }
                            Spacer(Modifier.height(sizing.spacing(8.dp)))
                            NavigationMenuItem(stringResource(R.string.backup_title), Icons.Outlined.Backup, false, isDark) {
                                safeClick { openSidePane(SettingsSidePane.Backup, "backup") }
                            }
                            Spacer(Modifier.height(sizing.spacing(8.dp)))
                            NavigationMenuItem(stringResource(R.string.hidden_sites_title), Icons.Outlined.VisibilityOff, false, isDark) {
                                safeClick { openSidePane(SettingsSidePane.HiddenSites, "hidden_sites") }
                            }
                            Spacer(Modifier.height(sizing.spacing(8.dp)))
                            NavigationMenuItem(stringResource(R.string.preference_profiles_title), Icons.Outlined.Bookmarks, false, isDark) {
                                safeClick { showPreferenceProfilesSheet = true }
                            }
                            Spacer(Modifier.height(sizing.spacing(8.dp)))
                            NavigationMenuItem(stringResource(R.string.nav_about), Icons.Outlined.Info, false, isDark) {
                                safeClick {
                                    val currentDestinationId = navController.currentDestination?.id
                                    navController.navigate("about") {
                                        launchSingleTop = true
                                        if (currentDestinationId != null) {
                                            popUpTo(currentDestinationId) {
                                                inclusive = true
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(sizing.spacing(8.dp)))
                            NavigationMenuItem(title = stringResource(R.string.settings_reset), icon = Icons.Default.Refresh, isSelected = false, isDark = isDark) {
                                safeClick { showGlobalResetDialog = true }
                            }
                            Spacer(Modifier.weight(1f))
                            Text("${stringResource(R.string.common_version)} $versionName", style = sizing.textStyle(MaterialTheme.typography.labelSmall), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(16.dp)), textAlign = TextAlign.Center)
                        }
                    }
                    VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            },
            content = { isExpanded, isSidebarVisible, onToggleSidebar ->
                Column(modifier = Modifier.fillMaxSize().background(mainBgColor)) {

                    // --- EN-TÊTE TABLETTE (Apparaît quand le menu latéral est replié) ---
                    if (isExpanded) {
                        // Section ouverte depuis l'accueil : l'en-tête prend son nom et gagne une
                        // flèche de retour, exactement comme la barre du haut d'un téléphone.
                        val wideOpenSection = openedSection?.takeIf { useWideSections }
                        // Marges volontairement serrées : la bande de titre est déjà repoussée sous
                        // la barre d'état (et sous l'encoche du Fold, plus haute), et sa hauteur est
                        // imposée par les boutons. Chaque dp rendu ici est du contenu visible.
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(4.dp), bottom = sizing.spacing(8.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedVisibility(visible = !isSidebarVisible && !isSidePaneActive, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
                                IconButton(onClick = onToggleSidebar, modifier = Modifier.padding(start = sizing.spacing(8.dp))) {
                                    Icon(Icons.Default.Menu, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            AnimatedVisibility(visible = isSidePaneActive && wideOpenSection == null, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
                                IconButton(
                                    onClick = { safeBackNavigation.navigateBack() },
                                    enabled = !safeBackNavigation.isLocked,
                                    modifier = Modifier.padding(start = sizing.spacing(8.dp))
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.appstrings_back),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            AnimatedVisibility(visible = wideOpenSection != null, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
                                IconButton(onClick = { openSection(null) }, modifier = Modifier.padding(start = sizing.spacing(8.dp))) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.settings_sections_home_title),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            // Contrepoids du bouton de bascule posé à droite : sans lui le titre
                            // serait décentré de la moitié de sa largeur.
                            if (!isSidePaneActive) {
                                Spacer(Modifier.width(sizing.component(56.dp)))
                            }
                            Text(
                                text = wideOpenSection?.let { menuItems[it].first } ?: stringResource(R.string.nav_settings),
                                style = sizing.textStyle(MaterialTheme.typography.headlineSmall),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center
                            )
                            AnimatedVisibility(visible = !isSidebarVisible && !isSidePaneActive) { Spacer(Modifier.width(sizing.component(56.dp))) }
                            AnimatedVisibility(visible = wideOpenSection != null) { Spacer(Modifier.width(sizing.component(56.dp))) }
                            // Bascule « accueil par sections » ↔ « tout sur une page », pendant
                            // exact du bouton de la barre du haut des téléphones.
                            IconButton(
                                onClick = {
                                    safeClick("settings_nav_mode") {
                                        setNavMode(if (useWideSections) 0 else 1)
                                    }
                                },
                                modifier = Modifier.padding(end = sizing.spacing(8.dp))
                            ) {
                                Icon(
                                    imageVector = if (useWideSections) {
                                        Icons.Outlined.ViewAgenda
                                    } else {
                                        Icons.Outlined.Dashboard
                                    },
                                    contentDescription = stringResource(R.string.settings_navigation_mode_title),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // --- CONTENU DÉFILANT DES PARAMÈTRES ---
                    Box(modifier = Modifier.fillMaxSize()) {
                    // Modes d'affichage, décidés ici puis réutilisés tels quels par les branches
                    // plus bas : la condition du tirage vers le bas doit suivre EXACTEMENT ce qui
                    // est réellement rendu, sinon le geste survit à un changement de mode.
                    val isSectionsHome = useSectionsHome && openedSection == null
                    val isAllInOnePage = !usePhoneSections && (navMode == 0 || !isExpanded)
                    val openSectionIndex =
                        if (useSectionsHome) openedSection ?: SECTION_APPEARANCE else activeSectionIndex
                    // Le tirage n'a de sens que si la section « Base de données » occupe la page à
                    // elle seule : ailleurs elle n'est pas en haut du défilement, et c'est le bouton
                    // posé sur son titre qui l'actualise.
                    val databaseSectionAlone = settingsSearchQuery.isBlank() && !isSectionsHome &&
                        !isAllInOnePage && openSectionIndex == SECTION_DATABASE
                    GeoTowerPullToRefreshBox(
                        isRefreshing = databaseSectionAlone && databaseRefreshVisible,
                        onRefresh = { databaseRefreshState.refresh() },
                        enabled = databaseSectionAlone,
                        modifier = Modifier.fillMaxSize()
                    ) {
                    Box(
                        modifier = Modifier.fillMaxSize()
                            .nestedScroll(anchorUnlockNestedScrollConnection)
                            .onGloballyPositioned { coordinates ->
                                scrollViewportTop = coordinates.positionInRoot().y
                                scrollViewportBottom = scrollViewportTop + coordinates.size.height
                            }
                            // Le défilement vaut pour TOUS les modes : en « pages » sur grand écran
                            // (Fold déplié) une section peut dépasser la hauteur d'écran, et sans
                            // défilement le bas était simplement inatteignable.
                            .geoTowerFadingEdge(scrollState)
                            .pageScrollbar(PageScrollPrefs.SETTINGS, scrollState) {
                                lockedAnchorTarget = null
                            }
                            .verticalScroll(scrollState)
                            .padding(
                                start = if (isExpanded) sizing.spacing(48.dp) else sizing.spacing(24.dp),
                                end = if (isExpanded) sizing.spacing(48.dp) else sizing.spacing(24.dp),
                                bottom = fr.geotower.ui.components.geoTowerBottomContentPadding()
                            ),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().adaptiveReadableWidth()
                        ) {
                            SettingsSearchBar(
                                query = settingsSearchQuery,
                                onQueryChange = { settingsSearchQuery = it },
                                shape = cardShape,
                                border = cardBorder,
                                bubbleColor = bubbleBaseColor,
                                useOneUi = useOneUi
                            )
                            Spacer(Modifier.height(sizing.spacing(20.dp)))

                            // Le mode simplifié change toute la navigation de l'app : il est en
                            // tête des réglages, au-dessus des sections, et non enterré dans
                            // « Apparence ». Masqué pendant une recherche (les résultats prennent
                            // la page) et sur une section ouverte (il n'appartient à aucune).
                            if (
                                settingsSearchQuery.isBlank() &&
                                !isSectionOpen &&
                                RemoteFeatureFlags.isFeatureEnabled(RemoteFeatureFlags.Features.SIMPLE_MODE_ENABLED)
                            ) {
                                val simpleModeEnabled by AppConfig.simpleMode
                                PreferenceSwitchCard(
                                    title = stringResource(R.string.settings_simple_mode_title),
                                    desc = stringResource(R.string.settings_simple_mode_desc),
                                    checked = simpleModeEnabled,
                                    onCheckedChange = { enabled ->
                                        AppConfig.setSimpleMode(context, enabled)
                                        // Le mode change la RACINE de la navigation, et celle-ci est
                                        // figée au lancement de l'app : sans reconstruction, le
                                        // retour depuis les réglages retombait sur l'accueil, page
                                        // qui n'existe plus en mode simplifié. On repose donc la
                                        // bonne racine, puis les réglages par-dessus pour laisser
                                        // l'utilisateur là où il est.
                                        navController.navigate(AppConfig.homeRoute(context)) {
                                            popUpTo(navController.graph.id) { inclusive = true }
                                        }
                                        navController.navigate("settings")
                                    },
                                    shape = cardShape,
                                    border = cardBorder,
                                    bubbleColor = bubbleBaseColor,
                                    useOneUi = useOneUi
                                )
                                Spacer(Modifier.height(sizing.spacing(20.dp)))
                            }

                            if (settingsSearchQuery.isBlank() && !isSectionOpen) {
                                val isBottomNav = AppConfig.isBottomNavActive()
                                val useSideNavLabel = LocalGeoTowerAdaptiveInfo.current.supportsSplitPane
                                PreferenceActionCard(
                                    title = stringResource(R.string.settings_nav_mode_title),
                                    desc = if (isBottomNav) {
                                        stringResource(
                                            if (useSideNavLabel) R.string.settings_nav_mode_side_bar
                                            else R.string.settings_nav_mode_bottom_bar
                                        )
                                    } else {
                                        stringResource(R.string.settings_nav_mode_standard)
                                    },
                                    onClick = { showNavModeSheet = true },
                                    icon = Icons.Default.UnfoldMore,
                                    shape = cardShape,
                                    border = cardBorder,
                                    bubbleColor = bubbleBaseColor,
                                    useOneUi = useOneUi,
                                    safeClick = safeClick
                                )
                                Spacer(Modifier.height(sizing.spacing(20.dp)))
                            }

                            if (settingsSearchQuery.isNotBlank()) {
                                SettingsSearchResults(
                                    query = settingsSearchQuery,
                                    entries = settingsSearchEntries,
                                    shape = cardShape,
                                    border = cardBorder,
                                    bubbleColor = bubbleBaseColor,
                                    useOneUi = useOneUi
                                )
                            } else {
                            if (isSectionsHome) {
                                // Accueil des réglages : un bouton par section. Le raccourci
                                // « tout sur une page » vise le réglage du mode courant — la
                                // bascule par sections sur téléphone, le mode de navigation
                                // (nav_mode) sur grand écran.
                                SettingsSectionsHome(
                                    sections = visibleMenuItems,
                                    onSectionClick = { openSection(it) },
                                    onShowAll = { if (useWideSections) setNavMode(0) else setSettingsSectionsMode(false) },
                                    onPhotosFavorites = { openSidePane(SettingsSidePane.PhotosFavorites, "photos_favorites") },
                                    onPhotoReports = { openSidePane(SettingsSidePane.PhotoReports, "photo_reports") },
                                    onHistories = { openSidePane(SettingsSidePane.Histories, "histories") },
                                    onBackup = { openSidePane(SettingsSidePane.Backup, "backup") },
                                    onHiddenSites = { openSidePane(SettingsSidePane.HiddenSites, "hidden_sites") },
                                    onPreferenceProfiles = { showPreferenceProfilesSheet = true },
                                    shape = cardShape,
                                    border = cardBorder,
                                    bubbleColor = bubbleBaseColor,
                                    useOneUi = useOneUi,
                                    safeClick = safeClick
                                )
                            } else if (isAllInOnePage) {
                                AllSettingsContent(
                                    isWide = isExpanded,
                                    theme = themeMode,
                                    onTheme = {
                                        themeMode = it
                                        prefs.edit().putInt("theme_mode", it).apply()
                                        AppConfig.syncSystemNightMode(context, prefs, it)
                                    },
                                    oneUi = useOneUi,
                                    onOneUi = ::updateOneUi,
                                    blur = isBlurEnabled,
                                    onBlur = { isBlurEnabled = it; prefs.edit().putBoolean("is_blur_enabled", it).apply() },
                                    logo = logoResId,
                                    onIcon = { showIconSheet = true },
                                    onLogoDrawing = { showLogoDrawingSheet = true },
                                    logoMaterialWavesEnabled = logoMaterialWavesEnabled,
                                    onLogoMaterialWavesChange = { AppConfig.setLogoMaterialWaves(prefs, it) },
                                    op = defaultOperator,
                                    onOp = { showOperatorSheet = true },
                                    lang = appLanguage,
                                    onLang = { showLanguageSheet = true },
                                    onUnitSettings = { showUnitSheet = true },
                                    onDefaultCountry = { showDefaultCountrySheet = true },
                                    onTechOrderSettings = { showTechOrderSheet = true },
                                    pagesActions = pagesSectionActions,
                                    showPagesSection = pagesCustomizationEnabled,
                                    onExternalLinks = { showExternalLinksSheet = true },
                                    onSharePrefs = { showShareSelectorSheet = true },
                                    onPreferenceProfiles = { showPreferenceProfilesSheet = true },
                                    map = mapProvider,
                                    onMap = { mapProvider = it; prefs.edit().putInt("map_provider", it).apply() },
                                    ign = ignStyle,
                                    onIgn = { ignStyle = it; prefs.edit().putInt("ign_style", it).apply() },
                                    ctx = context,
                                    shape = cardShape,
                                    border = cardBorder,
                                    bubbleColor = bubbleBaseColor,
                                    useOneUi = useOneUi,
                                    safeClick = safeClick,
                                    onColorPaletteClick = { showColorPalettePage = true },
                                    onNavModeClick = { showNavModeSheet = true },
                                    repository = repository,
                                    scope = scope,
                                    appearanceSectionModifier = sectionAnchorModifiers[SECTION_APPEARANCE],
                                    mappingSectionModifier = sectionAnchorModifiers[SECTION_MAPPING],
                                    preferencesSectionModifier = sectionAnchorModifiers[SECTION_PREFERENCES],
                                    pagesSectionModifier = sectionAnchorModifiers[SECTION_PAGES],
                                    backgroundSectionModifier = sectionAnchorModifiers[SECTION_BACKGROUND],
                                    systemSectionModifier = sectionAnchorModifiers[SECTION_SYSTEM],
                                    databaseSectionModifier = sectionAnchorModifiers[SECTION_DATABASE],
                                    offlineMapsSectionModifier = offlineMapsAnchorModifier,
                                    viewportTop = scrollViewportTop,
                                    viewportBottom = scrollViewportBottom,
                                    scrollValueProvider = { scrollState.value },
                                    scrollMaxValueProvider = { scrollState.maxValue },
                                    targetMapFilename = offlineMapsTargetFilename,
                                    onTargetMapPositioned = { top, height -> offlineMapsTargetBounds = SettingsSectionBounds(top = top, height = height) },
                                    onOpenDiagnostic = { openDiagnostic() },
                                    onOpenNetworkLog = { openSidePane(SettingsSidePane.NetworkLog, "network_log") },
                                    onPhotosFavorites = { openSidePane(SettingsSidePane.PhotosFavorites, "photos_favorites") },
                                    onPhotoReports = { openSidePane(SettingsSidePane.PhotoReports, "photo_reports") },
                                    onHistories = { openSidePane(SettingsSidePane.Histories, "histories") },
                                    onBackup = { openSidePane(SettingsSidePane.Backup, "backup") },
                                    onHiddenSites = { openSidePane(SettingsSidePane.HiddenSites, "hidden_sites") },
                                    onLocalMode = { openSidePane(SettingsSidePane.LocalMode, "local_mode") },
                                    onOpenDatabaseViewer = { openSidePane(SettingsSidePane.DatabaseViewer, "database_viewer") },
                                    databaseCardModifiers = databaseCardAnchorModifiers,
                                    databaseRefreshState = databaseRefreshState,
                                    initialOpenDisclosure = initialSection == "background_disclosure",
                                    initialOpenGarminDialog = initialSection == "garmin" || initialSection == "garmin_companion",
                                    openDisclosure = triggerBgDisclosure,
                                    onDisclosureDismissed = {
                                        triggerBgDisclosure = false
                                        pendingWidgetAddAfterBgLocation = false
                                    },
                                    onDisclosureAccepted = {
                                        triggerBgDisclosure = false
                                    },
                                    onBgLocationGranted = handleBgLocationGranted,
                                    onAddWidgetClick = onAddWidgetClick
                                )
                                run {
                                    // Passage à l'accueil par sections : pendant du bouton de la
                                    // barre du haut sur téléphone, du mode « pages » sur grand
                                    // écran (sinon le réglage n'est atteignable que depuis la
                                    // carte « Mode de navigation » d'Apparence).
                                    Spacer(Modifier.height(sizing.spacing(8.dp)))
                                    TextButton(
                                        onClick = { if (isExpanded) setNavMode(1) else setSettingsSectionsMode(true) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Dashboard,
                                            contentDescription = null,
                                            modifier = Modifier.size(sizing.component(20.dp))
                                        )
                                        Spacer(Modifier.width(sizing.spacing(8.dp)))
                                        Text(
                                            text = stringResource(R.string.settings_navigation_pages_desc),
                                            style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                // Une seule section : mode « pages » des grands écrans, ou section
                                // ouverte depuis l'accueil par sections d'un téléphone.
                                when (openSectionIndex) {
                                    SECTION_APPEARANCE -> SectionApparence(
                                        themeMode,
                                        {
                                            themeMode = it
                                            prefs.edit().putInt("theme_mode", it).apply()
                                            AppConfig.syncSystemNightMode(context, prefs, it)
                                        },
                                        useOneUi,
                                        ::updateOneUi,
                                        isBlurEnabled,
                                        { isBlurEnabled = it; prefs.edit().putBoolean("is_blur_enabled", it).apply() },
                                        logoResId,
                                        { showIconSheet = true },
                                        { showLogoDrawingSheet = true },
                                        logoMaterialWavesEnabled,
                                        { AppConfig.setLogoMaterialWaves(prefs, it) },
                                        cardShape,
                                        cardBorder,
                                        bubbleBaseColor,
                                        useOneUi,
                                        safeClick,
                                        { showColorPalettePage = true },
                                        onNavModeClick = { showNavModeSheet = true },
                                        isWide = isExpanded
                                    )
                                    SECTION_MAPPING -> SectionCartographie(
                                        mapProvider,
                                        { mapProvider = it; prefs.edit().putInt("map_provider", it).apply() },
                                        ignStyle,
                                        { ignStyle = it; prefs.edit().putInt("ign_style", it).apply() },
                                        cardShape,
                                        cardBorder,
                                        bubbleBaseColor,
                                        useOneUi,
                                        safeClick,
                                        offlineMapsModifier = offlineMapsAnchorModifier,
                                        viewportTop = scrollViewportTop,
                                        viewportBottom = scrollViewportBottom,
                                        scrollValueProvider = { scrollState.value },
                                        scrollMaxValueProvider = { scrollState.maxValue },
                                        targetMapFilename = offlineMapsTargetFilename,
                                        onTargetMapPositioned = { top, height ->
                                            offlineMapsTargetBounds = SettingsSectionBounds(top = top, height = height)
                                        }
                                    )
                                    SECTION_PREFERENCES -> SectionPreferences(
                                        defaultOperator,
                                        { showOperatorSheet = true },
                                        appLanguage,
                                        { showLanguageSheet = true },
                                        { showUnitSheet = true },
                                        { showTechOrderSheet = true },
                                        { showExternalLinksSheet = true },
                                        { showShareSelectorSheet = true },
                                        cardShape,
                                        cardBorder,
                                        bubbleBaseColor,
                                        useOneUi,
                                        safeClick,
                                        onDefaultCountry = { showDefaultCountrySheet = true }
                                    )
                                    SECTION_PAGES -> SectionPages(
                                        actions = pagesSectionActions,
                                        shape = cardShape,
                                        border = cardBorder,
                                        bubbleColor = bubbleBaseColor,
                                        useOneUi = useOneUi,
                                        safeClick = safeClick
                                    )
                                    SECTION_BACKGROUND -> SectionNotifications(
                                        defaultOperator,
                                        cardShape,
                                        cardBorder,
                                        bubbleBaseColor,
                                        useOneUi,
                                        safeClick,
                                        onAddWidgetClick = onAddWidgetClick
                                    )
                                    SECTION_SYSTEM -> SectionSysteme(
                                        context,
                                        cardShape,
                                        border = cardBorder,
                                        bubbleColor = bubbleBaseColor,
                                        useOneUi = useOneUi,
                                        safeClick = safeClick,
                                        onOpenDiagnostic = { openDiagnostic() },
                                        onOpenNetworkLog = { openSidePane(SettingsSidePane.NetworkLog, "network_log") },
                                        initialOpenDisclosure = initialSection == "background_disclosure",
                                        initialOpenGarminDialog = initialSection == "garmin" || initialSection == "garmin_companion",
                                        openDisclosure = triggerBgDisclosure,
                                        onDisclosureDismissed = {
                                            triggerBgDisclosure = false
                                            pendingWidgetAddAfterBgLocation = false
                                        },
                                        onDisclosureAccepted = {
                                            triggerBgDisclosure = false
                                        },
                                        onBgLocationGranted = handleBgLocationGranted
                                    )
                                    SECTION_DATABASE -> SectionDatabase(
                                        cardShape,
                                        bubbleBaseColor,
                                        useOneUi,
                                        repository,
                                        scope,
                                        context,
                                        modifier = sectionAnchorModifiers[SECTION_DATABASE],
                                        onLocalMode = { openSidePane(SettingsSidePane.LocalMode, "local_mode") },
                                        onOpenDatabaseViewer = { openSidePane(SettingsSidePane.DatabaseViewer, "database_viewer") },
                                        safeClick = safeClick,
                                        databaseCardModifiers = databaseCardAnchorModifiers,
                                        refreshState = databaseRefreshState
                                        // Pas de bouton ici : la section est seule sur la page,
                                        // le tirage vers le bas la couvre.
                                    )
                                }
                            }
                            }
                            Spacer(Modifier.height(sizing.spacing(48.dp)))
                        }
                    }
                    }
                    // Le contenu défile dans tous les modes : les aides au défilement suivent.
                    PageScrollEdgeButtons(PageScrollPrefs.SETTINGS, scrollState)
                    }
                }
            }
        )
            }
            fr.geotower.ui.screens.emitters.AnimatedSplitPane(visible = isSidePaneActive) {
                Box(modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding())) {
                    when (activeSidePane) {
                        SettingsSidePane.Diagnostic -> fr.geotower.ui.screens.diagnostic.DiagnosticScreen(
                            navController = navController,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null }
                        )
                        SettingsSidePane.NetworkLog -> fr.geotower.ui.screens.diagnostic.NetworkLogScreen(
                            navController = navController,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null }
                        )
                        SettingsSidePane.DatabaseViewer -> DatabaseViewerScreen(
                            navController = navController,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null },
                            onOpenInfo = { activeSidePane = SettingsSidePane.DatabaseViewerInfo }
                        )
                        SettingsSidePane.DatabaseViewerInfo -> DatabaseViewerInfoScreen(
                            navController = navController,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = SettingsSidePane.DatabaseViewer }
                        )
                        SettingsSidePane.LocalMode -> LocalModeScreen(
                            navController = navController,
                            repository = repository,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null }
                        )
                        SettingsSidePane.PhotosFavorites -> PhotosFavoritesScreen(
                            navController = navController,
                            repository = repository,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null }
                        )
                        SettingsSidePane.PhotoReports -> PhotoReportsScreen(
                            navController = navController,
                            repository = repository,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null }
                        )
                        SettingsSidePane.Histories -> HistoriesScreen(
                            onNavigateBack = { activeSidePane = null },
                            onOpenPhotoUploadHistory = { navController.navigate("histories?pane=photo_upload_history") },
                            onOpenPhotoReports = { navController.navigate("histories?pane=photo_reports") },
                            onOpenShareHistory = { navController.navigate("histories?pane=share_history") },
                            onOpenNotificationHistory = { navController.navigate("histories?pane=notification_history") },
                            onOpenTripHistory = { navController.navigate("histories?pane=trip_history") }
                        )
                        SettingsSidePane.Backup -> BackupScreen(
                            navController = navController,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null }
                        )
                        SettingsSidePane.HiddenSites -> HiddenSitesScreen(
                            navController = navController,
                            repository = repository,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null }
                        )
                        null -> Unit
                    }
                }
            }
        }
        }

        if (showIconSheet) {
            IconSheet(
                onDismiss = { showIconSheet = false },
                currentIconRes = logoResId,
                onToggle = { choix -> AppIconManager.setIcon(context, choix) },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                safeClick = safeClick
            )
        };
        if (showLogoDrawingSheet) {
            LogoDrawingSheet(
                onDismiss = { showLogoDrawingSheet = false },
                currentChoice = AppConfig.appLogoDrawingChoice.value,
                activeIconRes = logoResId,
                isDark = isDark,
                onSelect = { choice ->
                    val normalized = AppLogoDrawingResources.normalize(choice)
                    AppConfig.appLogoDrawingChoice.value = normalized
                    prefs.edit().putString(AppLogoDrawingResources.PREF_KEY, normalized).apply()
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor,
                safeClick = safeClick
            )
        }
        if (showOperatorSheet) {
            fr.geotower.ui.components.OperatorSheet(
                defaultOperator,
                { selectedOperator ->
                    defaultOperator = selectedOperator
                    prefs.edit().putString("default_operator", selectedOperator).apply()
                    // La notif live ne dépend plus d'un opérateur : on la relance pour qu'elle
                    // suive soit l'opérateur choisi, soit l'antenne la plus proche si « Aucun ».
                    if (AppConfig.enableLiveTracking.value) {
                        LiveTrackingController.startIfEligible(context)
                    }
                },
                { showOperatorSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showLanguageSheet) {
            fr.geotower.ui.components.LanguageSheet(
                current = appLanguage,
                onSelect = { nouvelleLangue ->
                    AppLocale.setUserSelectedLanguage(activity ?: context, nouvelleLangue)
                },
                onDismiss = { showLanguageSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        // Les feuilles des pages s'ouvrent par-dessus la section « Pages », qui reste affichée
        // dessous : leur bouton retour n'a plus qu'à les refermer.
        if (showCoverageDefaultsSheet) {
            CoverageSettingsSheet(
                onDismiss = { showCoverageDefaultsSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                onBack = { safeClick { showCoverageDefaultsSheet = false } }
            )
        }

        if (showElevationDefaultsSheet) {
            ElevationProfileSettingsSheet(
                onDismiss = { showElevationDefaultsSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                onBack = { safeClick { showElevationDefaultsSheet = false } }
            )
        }

        if (showMapFiltersDefaultsSheet) {
            MapFiltersDefaultsSheet(
                onDismiss = { showMapFiltersDefaultsSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                onBack = { safeClick { showMapFiltersDefaultsSheet = false; showMapSettingsSheet = true } }
            )
        }

        // ✅ AJOUT : Fenêtre des Unités
        if (showPreferenceProfilesSheet) {
            PreferenceProfilesSheet(
                onDismiss = { showPreferenceProfilesSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                initialProfileData = initialProfileData
            )
        }

        if (showUnitSheet) {
            fr.geotower.ui.components.UnitSettingsSheet(
                onDismiss = { showUnitSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showDefaultCountrySheet) {
            fr.geotower.ui.components.DefaultCountrySettingsSheet(
                onDismiss = { showDefaultCountrySheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showTechOrderSheet) {
            fr.geotower.ui.screens.settings.TechOrderSettingsSheet(
                onDismiss = { showTechOrderSheet = false },
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showNavModeSheet) {
            val navModeScrollState = rememberScrollState()
            val isBottomNav = AppConfig.isBottomNavActive()
            val navModeSheetBg = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
            fr.geotower.ui.components.GeoTowerModalBottomSheet(
                onDismissRequest = { showNavModeSheet = false },
                containerColor = navModeSheetBg
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .settingsPopupFadingEdge(navModeScrollState)
                        .verticalScroll(navModeScrollState)
                        .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp))
                ) {
                    Text(
                        text = stringResource(R.string.settings_nav_mode_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = sizing.spacing(16.dp))
                    )

                    val targetSectionRoute = if (!useSectionsHome || openedSection != null) {
                        SettingsSectionIds.deepLinkName(openedSection ?: activeSectionIndex)
                            ?.let { "settings?section=$it" }
                            ?: "settings"
                    } else {
                        "settings"
                    }

                    NavigationModeOption(
                        title = stringResource(R.string.settings_nav_mode_standard),
                        desc = stringResource(R.string.settings_nav_mode_standard_desc),
                        isSelected = !isBottomNav,
                        useOneUi = useOneUi,
                        onClick = {
                            showNavModeSheet = false
                            AppConfig.setAppNavMode(context, AppConfig.APP_NAV_MODE_STANDARD)
                            navController.navigate("home") {
                                popUpTo(navController.graph.id) { inclusive = true }
                            }
                            navController.navigate(targetSectionRoute)
                        }
                    )

                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

                    val useSideNavLabel = LocalGeoTowerAdaptiveInfo.current.supportsSplitPane
                    val actualNavTabs = remember(bottomNavTabs) {
                        val configured = bottomNavTabs.mapNotNull { fr.geotower.ui.components.BottomNavTab.fromId(it) }
                        if (configured.isEmpty()) {
                            listOf(
                                fr.geotower.ui.components.BottomNavTab.NEARBY,
                                fr.geotower.ui.components.BottomNavTab.MAP,
                                fr.geotower.ui.components.BottomNavTab.TRIPS,
                                fr.geotower.ui.components.BottomNavTab.STATS,
                                fr.geotower.ui.components.BottomNavTab.MORE
                            )
                        } else {
                            configured + fr.geotower.ui.components.BottomNavTab.MORE
                        }
                    }
                    val actualNavTabLabels = actualNavTabs.map { stringResource(it.labelRes) }.joinToString(", ")
                    NavigationModeOption(
                        title = stringResource(
                            if (useSideNavLabel) R.string.settings_nav_mode_side_bar
                            else R.string.settings_nav_mode_bottom_bar
                        ),
                        desc = stringResource(
                            if (useSideNavLabel) R.string.settings_nav_mode_side_bar_desc_dynamic
                            else R.string.settings_nav_mode_bottom_bar_desc_dynamic,
                            actualNavTabs.size,
                            actualNavTabLabels
                        ),
                        isSelected = isBottomNav,
                        useOneUi = useOneUi,
                        onClick = {
                            showNavModeSheet = false
                            AppConfig.setAppNavMode(context, AppConfig.APP_NAV_MODE_BOTTOM_BAR)
                            navController.navigate("more") {
                                popUpTo(navController.graph.id) { inclusive = true }
                            }
                            navController.navigate(targetSectionRoute)
                        }
                    )
                }
            }
        }

        // ✅ AJOUT : Fenêtre des Fréquences
        if (showFrequenciesSheet) {
            fr.geotower.ui.screens.settings.SiteFreqFiltersSheet(
                onDismiss = { showFrequenciesSheet = false },
                allowCountrySwitch = true,
                onBack = {
                    // ✅ 3. LOGIQUE DE RETOUR
                    showFrequenciesSheet = false
                    showSiteSettingsSheet = true
                }
            )
        }

        // ✅ AJOUT : Fenêtre des Photos & Schémas
        if (showPhotosSettingsSheet && featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.PHOTO_SETTINGS)) {
            fr.geotower.ui.screens.settings.SitePhotosSettingsSheet(
                onDismiss = { showPhotosSettingsSheet = false },
                onBack = {
                    showPhotosSettingsSheet = false
                    when (photosSettingsReturnTarget) {
                        "support" -> showSupportSettingsSheet = true
                        else -> showSiteSettingsSheet = true
                    }
                },
                photosVisible = AppConfig.siteShowPhotos.value,
                onPhotosVisibilityChange = ::updateSharedPhotosVisibility,
                onOpenCommunityDataSettings = {
                    showPhotosSettingsSheet = false
                    communityDataSettingsFeatureId = CommunityDataPreferences.FEATURE_PHOTOS
                    communityDataReturnTarget = "photos"
                    showCommunityDataSheet = true
                }
            )
        }

        if (showStartupPageSheet) {
            StartupPageSelectionSheet(
                currentStartupPage = startupPage,
                onPageSelected = { newPage ->
                    startupPage = newPage
                    prefs.edit().putString(HomePrefs.STARTUP_PAGE, newPage).apply()
                },
                onDismiss = { showStartupPageSheet = false },
                onBack = { safeClick { showStartupPageSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showThroughputCalculatorSettingsSheet) {
            ThroughputCalculatorSettingsSheet(
                showThroughputCalculator = pageSiteThroughputCalculator,
                onThroughputCalculatorChange = {
                    pageSiteThroughputCalculator = it
                    prefs.edit().putBoolean(SitePagePrefs.throughputCalculator.key, it).apply()
                },
                throughputOrder = pageThroughputOrder,
                onThroughputOrderChange = {
                    val normalized = ThroughputPrefs.normalizeBlockOrder(it)
                    pageThroughputOrder = normalized
                    prefs.edit().putString(ThroughputPrefs.BLOCK_ORDER, normalized.joinToString(",")).apply()
                },
                showHeader = pageThroughputHeader,
                onHeaderChange = {
                    pageThroughputHeader = it
                    prefs.edit().putBoolean(ThroughputPrefs.BLOCK_HEADER_VISIBLE, it).apply()
                },
                showSummary = pageThroughputSummary,
                onSummaryChange = {
                    pageThroughputSummary = it
                    prefs.edit().putBoolean(ThroughputPrefs.BLOCK_SUMMARY_VISIBLE, it).apply()
                },
                showCone = pageThroughputCone,
                onConeChange = {
                    pageThroughputCone = it
                    prefs.edit().putBoolean(ThroughputPrefs.BLOCK_CONE_VISIBLE, it).apply()
                },
                showControls = pageThroughputControls,
                onControlsChange = {
                    pageThroughputControls = it
                    prefs.edit().putBoolean(ThroughputPrefs.BLOCK_CONTROLS_VISIBLE, it).apply()
                },
                showBands = pageThroughputBands,
                onBandsChange = {
                    pageThroughputBands = it
                    prefs.edit().putBoolean(ThroughputPrefs.BLOCK_BANDS_VISIBLE, it).apply()
                },
                showAssumptions = pageThroughputAssumptions,
                onAssumptionsChange = {
                    pageThroughputAssumptions = it
                    prefs.edit().putBoolean(ThroughputPrefs.BLOCK_ASSUMPTIONS_VISIBLE, it).apply()
                },
                onOpenCalculationDefaults = {
                    showThroughputCalculatorSettingsSheet = false
                    showThroughputCalculationDefaultsSheet = true
                },
                onDismiss = { showThroughputCalculatorSettingsSheet = false },
                onBack = { safeClick { showThroughputCalculatorSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showThroughputCalculationDefaultsSheet) {
            ThroughputCalculationDefaultsSheet(
                onDismiss = { showThroughputCalculationDefaultsSheet = false },
                onBack = {
                    safeClick {
                        showThroughputCalculationDefaultsSheet = false
                        showThroughputCalculatorSettingsSheet = true
                    }
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        // --- NOUVEAU MENU DES PAGES (AJOUTÉ ICI) ---
        // --- SOUS-MENU : PAGE D'ACCUEIL ---
        if (showHomeSettingsSheet) {
            HomeSettingsSheet(
                pagesOrder = pagesOrder,
                onOrderChange = { newOrder -> AppConfig.setPagesOrder(prefs, newOrder) },
                showNearby = showNearbyPage,
                onNearbyChange = {
                    showNearbyPage = it; prefs.edit().putBoolean("show_nearby_page", it).apply()
                },
                showMap = showMapPage,
                onMapChange = {
                    showMapPage = it; prefs.edit().putBoolean("show_map_page", it).apply()
                },
                showCompass = showCompassPage,
                onCompassChange = {
                    showCompassPage = it; prefs.edit().putBoolean("show_compass_page", it).apply()
                },
                showStats = showStatsPage,
                onStatsChange = {
                    showStatsPage = it; prefs.edit().putBoolean("show_stats_page", it).apply()
                },
                onDismiss = { showHomeSettingsSheet = false },
                onBack = { safeClick { showHomeSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        // --- SOUS-MENU : MENU PLUS (MODE BARRE DE NAVIGATION) ---
        if (showMoreSettingsSheet) {
            MoreSettingsSheet(
                moreOrder = moreOrder,
                onOrderChange = { newOrder -> AppConfig.setMoreOrder(prefs, newOrder) },
                onDismiss = { showMoreSettingsSheet = false },
                onBack = { safeClick { showMoreSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        // --- SOUS-MENU : BARRE DE NAVIGATION INFÉRIEURE ---
        if (showBottomNavSettingsSheet) {
            BottomNavSettingsSheet(
                tabs = bottomNavTabs,
                onTabsChange = { newTabs -> AppConfig.setBottomNavTabs(prefs, newTabs) },
                onDismiss = { showBottomNavSettingsSheet = false },
                onBack = { safeClick { showBottomNavSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        // --- SOUS-MENU : VOLET LATÉRAL (MODE SIMPLIFIÉ) ---
        if (showSimpleDrawerSettingsSheet) {
            SimpleDrawerSettingsSheet(
                drawerOrder = simpleDrawerOrder,
                onOrderChange = { newOrder -> AppConfig.setSimpleDrawerOrder(prefs, newOrder) },
                onDismiss = { showSimpleDrawerSettingsSheet = false },
                onBack = { safeClick { showSimpleDrawerSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        // --- SOUS-MENU : ANTENNES À PROXIMITÉ ---
        if (showNearbySettingsSheet) {
            NearbySettingsSheet(
                nearbyOrder = nearbyOrder,
                onOrderChange = { newOrder ->
                    nearbyOrder = newOrder
                    prefs.edit().putString("nearby_order", newOrder.joinToString(",")).apply()
                },
                showSearch = showSearchBar,
                onSearchChange = {
                    showSearchBar = it; prefs.edit().putBoolean("show_search_bar", it).apply()
                },
                showSuggestions = showSearchSuggestions,
                onSuggestionsChange = {
                    showSearchSuggestions = it; prefs.edit().putBoolean("show_search_suggestions", it).apply()
                },
                showSites = showNearbySites,
                onSitesChange = {
                    showNearbySites = it; prefs.edit().putBoolean("show_nearby_sites", it).apply()
                },
                onDismiss = { showNearbySettingsSheet = false },
                onBack = { safeClick { showNearbySettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        // --- SOUS-MENU : CARTE DES ANTENNES ---
        if (showMapSettingsSheet) {
            MapSettingsSheet(
                showLocation = showMapLocation,
                onLocationChange = {
                    showMapLocation = it; prefs.edit().putBoolean("show_map_location", it).apply()
                },
                showLocationMarker = showMapLocationMarker,
                onLocationMarkerChange = {
                    showMapLocationMarker = it; prefs.edit().putBoolean(AppConfig.PREF_SHOW_MAP_LOCATION_MARKER, it).apply()
                },
                showAzimuths = showMapAzimuths,
                onAzimuthsChange = {
                    showMapAzimuths = it; prefs.edit().putBoolean(AppConfig.PREF_SHOW_AZIMUTH_LINES, it).apply()
                },
                keepAzimuthsWhenZoomedOut = keepMapAzimuthsWhenZoomedOut,
                onKeepAzimuthsWhenZoomedOutChange = {
                    keepMapAzimuthsWhenZoomedOut = it
                    prefs.edit().putBoolean(AppConfig.PREF_KEEP_AZIMUTHS_WHEN_ZOOMED_OUT, it).apply()
                },
                showAzimuthsCone = showMapAzimuthsCone,
                onAzimuthsConeChange = {
                    showMapAzimuthsCone = it; prefs.edit().putBoolean(AppConfig.PREF_SHOW_AZIMUTH_CONES, it).apply()
                },
                showZoom = showMapZoom,
                onZoomChange = {
                    showMapZoom = it; prefs.edit().putBoolean("show_map_zoom", it).apply()
                },
                showToolbox = showMapToolbox,
                onToolboxChange = {
                    showMapToolbox = it; prefs.edit().putBoolean("show_map_toolbox", it).apply()
                },
                showCompass = showMapCompass,
                onCompassChange = {
                    showMapCompass = it; prefs.edit().putBoolean("show_map_compass", it).apply()
                },
                mapRotation = mapRotationEnabled,
                onMapRotationChange = {
                    mapRotationEnabled = it; prefs.edit().putBoolean(AppConfig.PREF_MAP_ROTATION_ENABLED, it).apply()
                },
                followOrientation = mapFollowOrientation,
                onFollowOrientationChange = {
                    mapFollowOrientation = it; prefs.edit().putBoolean(AppConfig.PREF_MAP_FOLLOW_ORIENTATION, it).apply()
                },
                // --- NOUVELLES OPTIONS ---
                showScale = showMapScale,
                onScaleChange = {
                    showMapScale = it; prefs.edit().putBoolean("show_map_scale", it).apply()
                },
                showAttribution = showMapAttribution,
                onAttributionChange = {
                    showMapAttribution = it; prefs.edit().putBoolean("show_map_attribution", it)
                    .apply()
                },

                showSpeedometer = showMapSpeedometer,
                onSpeedometerChange = {
                    showMapSpeedometer = it
                    AppConfig.showSpeedometer.value = it
                    prefs.edit().putBoolean(MapDisplayPrefs.showSpeedometer.key, it).apply()
                },

                measureReconnectOnDelete = measureReconnectOnDelete,
                onMeasureReconnectChange = {
                    measureReconnectOnDelete = it
                    AppConfig.measureReconnectOnDelete.value = it
                    prefs.edit().putBoolean(MapDisplayPrefs.measureReconnectOnDelete.key, it).apply()
                },

                routePreferShortest = routePreferShortest,
                onRoutePreferShortestChange = {
                    // Délégué sur AppConfig.routePreferShortest : l'affectation met à jour l'état
                    // partagé, il ne reste que la persistance.
                    routePreferShortest = it
                    prefs.edit().putBoolean(MapDisplayPrefs.routePreferShortest.key, it).apply()
                },

                onDismiss = { showMapSettingsSheet = false },
                onBack = { safeClick { showMapSettingsSheet = false } },
                onFiltersClick = { safeClick { showMapSettingsSheet = false; showMapFiltersDefaultsSheet = true } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        // --- SOUS-MENU : BOUSSOLE ---
        if (showCompassSettingsSheet) {
            CompassSettingsSheet(
                compassOrder = compassOrder,
                onOrderChange = { newOrder ->
                    compassOrder = newOrder
                    prefs.edit().putString("compass_order", newOrder.joinToString(",")).apply()
                },
                showLocation = showCompassLocation,
                onLocationChange = {
                    showCompassLocation = it; prefs.edit().putBoolean("show_compass_location", it)
                    .apply()
                },
                showGps = showCompassGps,
                onGpsChange = {
                    showCompassGps = it; prefs.edit().putBoolean("show_compass_gps", it).apply()
                },
                showAccuracy = showCompassAccuracy,
                onAccuracyChange = {
                    showCompassAccuracy = it; prefs.edit().putBoolean("show_compass_accuracy", it)
                    .apply()
                },
                onDismiss = { showCompassSettingsSheet = false },
                onBack = { safeClick { showCompassSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        // --- NOUVELLES FENÊTRES ---
        if (showStatsSettingsSheet) {
            StatsSettingsSheet(
                onDismiss = { showStatsSettingsSheet = false },
                onBack = { safeClick { showStatsSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showDepartmentStatsSettingsSheet) {
            DepartmentStatsSettingsSheet(
                onDismiss = { showDepartmentStatsSettingsSheet = false },
                onBack = { safeClick { showDepartmentStatsSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        // --- SOUS-MENU : PAGE À PROPOS ---
        if (showAboutPageSettingsSheet) {
            AboutPageSettingsSheet(
                onDismiss = { showAboutPageSettingsSheet = false },
                onBack = { safeClick { showAboutPageSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        // --- SOUS-MENU : PAGE HISTORIQUE DES CHANGELOGS ---
        if (showChangelogSettingsSheet) {
            ChangelogPageSettingsSheet(
                onDismiss = { showChangelogSettingsSheet = false },
                onBack = { safeClick { showChangelogSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showSupportSettingsSheet) {
            SupportSettingsSheet(
                supportOrder = pageSupportOrder, onOrderChange = { pageSupportOrder = it; prefs.edit().putString(SupportPagePrefs.ORDER, it.joinToString(",")).apply() },
                showMap = pageSupportMap, onMapChange = { pageSupportMap = it; prefs.edit().putBoolean(SupportPagePrefs.map.key, it).apply() },
                showDetails = pageSupportDetails, onDetailsChange = { pageSupportDetails = it; prefs.edit().putBoolean(SupportPagePrefs.details.key, it).apply() },
                showPhotos = AppConfig.siteShowPhotos.value, onPhotosChange = ::updateSharedPhotosVisibility,
                showOpenMap = pageSupportOpenMap, onOpenMapChange = { pageSupportOpenMap = it; prefs.edit().putBoolean(SupportPagePrefs.openMap.key, it).apply() },
                showNav = pageSupportNav, onNavChange = { pageSupportNav = it; prefs.edit().putBoolean(SupportPagePrefs.nav.key, it).apply() },
                showShare = pageSupportShare, onShareChange = { pageSupportShare = it; prefs.edit().putBoolean(SupportPagePrefs.share.key, it).apply() },
                showOperators = pageSupportOperators, onOperatorsChange = { pageSupportOperators = it; prefs.edit().putBoolean(SupportPagePrefs.operators.key, it).apply() },
                onOpenMiniMapSettings = {
                    showSupportSettingsSheet = false
                    showSupportMiniMapSettingsSheet = true
                },
                onOpenPhotosSettings = {
                    photosSettingsReturnTarget = "support"
                    showSupportSettingsSheet = false
                    showPhotosSettingsSheet = true
                },
                onOpenOperatorsSettings = {
                    showSupportSettingsSheet = false
                    showSupportOperatorsSettingsSheet = true
                },
                onDismiss = { showSupportSettingsSheet = false },
                onBack = { safeClick { showSupportSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        // En mode simplifié, la fiche site autonome n'est plus atteignable (site_detail est réécrite
        // vers le pylône) : régler ses clés ne changerait rien à l'écran. Ce sont les sections
        // opérateur dépliées qu'il faut piloter, et elles ont leurs propres clés.
        if (showSiteSettingsSheet && AppConfig.simpleModeActive()) {
            EmbeddedSiteBlocksSettingsSheet(
                onDismiss = { showSiteSettingsSheet = false },
                onBack = { safeClick { showSiteSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        } else if (showSiteSettingsSheet) {
            SiteSettingsSheet(
                siteOrder = pageSiteOrder, onOrderChange = { pageSiteOrder = it; prefs.edit().putString(SitePagePrefs.ORDER, it.joinToString(",")).apply() },
                showOperator = pageSiteOperator, onOperatorChange = { pageSiteOperator = it; prefs.edit().putBoolean(SitePagePrefs.operator.key, it).apply() },
                showBearing = pageSiteBearing, onBearingChange = { pageSiteBearing = it; prefs.edit().putBoolean(SitePagePrefs.bearing.key, it).apply() },
                showHeight = pageSiteHeight, onHeightChange = { pageSiteHeight = it; prefs.edit().putBoolean(SitePagePrefs.height.key, it).apply() },
                showMap = pageSiteMap, onMapChange = { pageSiteMap = it; prefs.edit().putBoolean(SitePagePrefs.map.key, it).apply() },
                showSupportDetails = pageSiteSupportDetails, onSupportDetailsChange = { pageSiteSupportDetails = it; prefs.edit().putBoolean(SitePagePrefs.supportDetails.key, it).apply() },
                showPhotos = AppConfig.siteShowPhotos.value, onPhotosChange = ::updateSharedPhotosVisibility,
                showPanelHeights = pageSitePanelHeights, onPanelHeightsChange = { pageSitePanelHeights = it; prefs.edit().putBoolean(SitePagePrefs.panelHeights.key, it).apply() },
                showIds = pageSiteIds, onIdsChange = { pageSiteIds = it; prefs.edit().putBoolean(SitePagePrefs.ids.key, it).apply() },
                showNetworkIds = pageSiteNetworkIds, onNetworkIdsChange = { pageSiteNetworkIds = it; prefs.edit().putBoolean(SitePagePrefs.networkIds.key, it).apply() },
                showOpenMap = pageSiteOpenMap, onOpenMapChange = { pageSiteOpenMap = it; prefs.edit().putBoolean(SitePagePrefs.openMap.key, it).apply() },
                showElevationProfile = pageSiteElevationProfile, onElevationProfileChange = { pageSiteElevationProfile = it; prefs.edit().putBoolean(SitePagePrefs.elevationProfile.key, it).apply() },
                showThroughputCalculator = pageSiteThroughputCalculator, onThroughputCalculatorChange = { pageSiteThroughputCalculator = it; prefs.edit().putBoolean(SitePagePrefs.throughputCalculator.key, it).apply() },
                showTheoreticalCoverage = pageSiteTheoreticalCoverage, onTheoreticalCoverageChange = { pageSiteTheoreticalCoverage = it; prefs.edit().putBoolean(SitePagePrefs.theoreticalCoverage.key, it).apply() },
                showNav = pageSiteNav, onNavChange = { pageSiteNav = it; prefs.edit().putBoolean(SitePagePrefs.nav.key, it).apply() },
                showShare = pageSiteShare, onShareChange = { pageSiteShare = it; prefs.edit().putBoolean(SitePagePrefs.share.key, it).apply() },
                showDates = pageSiteDates, onDatesChange = { pageSiteDates = it; prefs.edit().putBoolean(SitePagePrefs.dates.key, it).apply() },
                showAddress = pageSiteAddress, onAddressChange = { pageSiteAddress = it; prefs.edit().putBoolean(SitePagePrefs.address.key, it).apply() },
                showStatus = AppConfig.siteShowStatus.value, onStatusChange = { AppConfig.siteShowStatus.value = it; prefs.edit().putBoolean("site_show_status", it).apply() }, // 🚨 AJOUT DU STATUT
                showStatusVoice = pageSiteStatusVoice, onStatusVoiceChange = { pageSiteStatusVoice = it; prefs.edit().putBoolean(SitePagePrefs.statusVoice.key, it).apply() },
                showStatusData = pageSiteStatusData, onStatusDataChange = { pageSiteStatusData = it; prefs.edit().putBoolean(SitePagePrefs.statusData.key, it).apply() },
                showSpeedtest = AppConfig.siteShowSpeedtest.value, onSpeedtestChange = { AppConfig.siteShowSpeedtest.value = it; prefs.edit().putBoolean("site_show_speedtest", it).apply() }, // 🚨 NEW
                showFreqs = pageSiteFreqs, onFreqsChange = { pageSiteFreqs = it; prefs.edit().putBoolean(SitePagePrefs.freqs.key, it).apply() },
                showLinks = pageSiteLinks, onLinksChange = { pageSiteLinks = it; prefs.edit().putBoolean(SitePagePrefs.links.key, it).apply() },
                onOpenMiniMapSettings = {
                    showSiteSettingsSheet = false
                    showSiteMiniMapSettingsSheet = true
                },
                onOpenFrequencies = {
                    showSiteSettingsSheet = false
                    showFrequenciesSheet = true
                },
                onOpenPhotosSettings = {
                    photosSettingsReturnTarget = "site"
                    showSiteSettingsSheet = false
                    showPhotosSettingsSheet = true
                },
                onOpenSpeedtestSettings = {
                    communityDataSettingsFeatureId = CommunityDataPreferences.FEATURE_SPEEDTEST
                    communityDataReturnTarget = "site"
                    showSiteSettingsSheet = false
                    showCommunityDataSheet = true
                },
                onOpenStatusSettings = {
                    showSiteSettingsSheet = false
                    showSiteStatusSettingsSheet = true
                },
                onOpenElevationProfileSettings = {
                    showSiteSettingsSheet = false
                    showSiteElevationProfileSettingsSheet = true
                },
                onDismiss = { showSiteSettingsSheet = false },
                onBack = { safeClick { showSiteSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        if (showFrequencyReferenceSettingsSheet) {
            FrequencyReferenceSettingsSheet(
                sortOrder = pageFrequencyReferenceSortOrder,
                onSortOrderChange = {
                    val normalized = FrequencyReferencePagePreferences.normalizeSortOrder(it)
                    pageFrequencyReferenceSortOrder = normalized
                    FrequencyReferencePagePreferences.write(prefs, normalized)
                },
                onReset = {
                    pageFrequencyReferenceSortOrder = FrequencyReferencePagePreferences.DEFAULT_SORT_ORDER
                    pageFrequencyReferenceTechnologyOrder = FrequencyReferencePagePreferences.DEFAULT_TECHNOLOGY_ORDER
                    pageFrequencyReferenceVisibleTechnologies = FrequencyReferencePagePreferences.TECHNOLOGY_IDS.toSet()
                    FrequencyReferencePagePreferences.reset(prefs)
                },
                technologyOrder = pageFrequencyReferenceTechnologyOrder,
                visibleTechnologies = pageFrequencyReferenceVisibleTechnologies,
                onTechnologyOrderChange = { newOrder ->
                    val normalized = FrequencyReferencePagePreferences.normalizeTechnologyOrder(newOrder)
                    pageFrequencyReferenceTechnologyOrder = normalized
                    FrequencyReferencePagePreferences.writeTechnologyOrder(prefs, normalized)
                },
                onTechnologyVisibilityChange = { technologyId, visible ->
                    pageFrequencyReferenceVisibleTechnologies = pageFrequencyReferenceVisibleTechnologies.toMutableSet().apply {
                        if (visible) add(technologyId) else remove(technologyId)
                    }
                    FrequencyReferencePagePreferences.writeTechnologyVisibility(prefs, technologyId, visible)
                },
                onDismiss = { showFrequencyReferenceSettingsSheet = false },
                onBack = { safeClick { showFrequencyReferenceSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showSiteElevationProfileSettingsSheet) {
            SiteElevationProfileButtonsSettingsSheet(
                showStandard = pageSiteElevationProfileStandard,
                onStandardChange = {
                    pageSiteElevationProfileStandard = it
                    prefs.edit().putBoolean(SitePagePrefs.elevationProfileStandard.key, it).apply()
                },
                showFh = pageSiteElevationProfileFh,
                onFhChange = {
                    pageSiteElevationProfileFh = it
                    prefs.edit().putBoolean(SitePagePrefs.elevationProfileFh.key, it).apply()
                },
                onDismiss = { showSiteElevationProfileSettingsSheet = false },
                onBack = {
                    showSiteElevationProfileSettingsSheet = false
                    showSiteSettingsSheet = true
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showSiteStatusSettingsSheet) {
            SiteStatusRowsSettingsSheet(
                showVoice = pageSiteStatusVoice,
                onVoiceChange = {
                    pageSiteStatusVoice = it
                    prefs.edit().putBoolean(SitePagePrefs.statusVoice.key, it).apply()
                },
                showData = pageSiteStatusData,
                onDataChange = {
                    pageSiteStatusData = it
                    prefs.edit().putBoolean(SitePagePrefs.statusData.key, it).apply()
                },
                onDismiss = { showSiteStatusSettingsSheet = false },
                onBack = {
                    showSiteStatusSettingsSheet = false
                    showSiteSettingsSheet = true
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        if (showSpeedtestsSettingsSheet) {
            SiteSpeedtestsSettingsSheet(
                filterMajorEnb = pageSpeedtestsFilterMajorEnb,
                onFilterMajorEnbChange = {
                    pageSpeedtestsFilterMajorEnb = it
                    prefs.edit().putBoolean(SiteSpeedtestsPagePreferences.FILTER_MAJOR_ENB, it).apply()
                },
                includeMissingEnb = pageSpeedtestsIncludeMissingEnb,
                onIncludeMissingEnbChange = {
                    pageSpeedtestsIncludeMissingEnb = it
                    prefs.edit().putBoolean(SiteSpeedtestsPagePreferences.INCLUDE_MISSING_ENB, it).apply()
                },
                showSpeedtestsCount = pageSpeedtestsShowCount,
                onShowSpeedtestsCountChange = {
                    pageSpeedtestsShowCount = it
                    prefs.edit().putBoolean(SiteSpeedtestsPagePreferences.SHOW_COUNT, it).apply()
                },
                showRadioDetails = pageSpeedtestsShowRadio,
                onShowRadioDetailsChange = {
                    pageSpeedtestsShowRadio = it
                    prefs.edit().putBoolean(SiteSpeedtestsPagePreferences.SHOW_RADIO, it).apply()
                },
                showNetworkDetails = pageSpeedtestsShowNetwork,
                onShowNetworkDetailsChange = {
                    pageSpeedtestsShowNetwork = it
                    prefs.edit().putBoolean(SiteSpeedtestsPagePreferences.SHOW_NETWORK, it).apply()
                },
                showCoordinates = pageSpeedtestsShowCoordinates,
                onShowCoordinatesChange = {
                    pageSpeedtestsShowCoordinates = it
                    prefs.edit().putBoolean(SiteSpeedtestsPagePreferences.SHOW_COORDINATES, it).apply()
                },
                bestMetric = pageSpeedtestsBestMetric,
                onBestMetricChange = {
                    val normalizedMetric = SiteSpeedtestsPagePreferences.normalizeSortMetric(it)
                    pageSpeedtestsBestMetric = normalizedMetric
                    prefs.edit().putString(SiteSpeedtestsPagePreferences.BEST_METRIC, normalizedMetric).apply()
                },
                sortMetric = pageSpeedtestsSortMetric,
                onSortMetricChange = {
                    val normalizedMetric = SiteSpeedtestsPagePreferences.normalizeSortMetric(it)
                    pageSpeedtestsSortMetric = normalizedMetric
                    prefs.edit().putString(SiteSpeedtestsPagePreferences.SORT_METRIC, normalizedMetric).apply()
                },
                sortDescending = pageSpeedtestsSortDescending,
                onSortDescendingChange = {
                    pageSpeedtestsSortDescending = it
                    prefs.edit().putBoolean(SiteSpeedtestsPagePreferences.SORT_DESCENDING, it).apply()
                },
                onReset = ::resetSpeedtestsSettings,
                onDismiss = { showSpeedtestsSettingsSheet = false },
                onBack = { safeClick { showSpeedtestsSettingsSheet = false } },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        // --- SOUS-MENU OPÉRATEURS (SUPPORT) ---
        if (showSupportOperatorsSettingsSheet) {
            SupportOperatorsSettingsSheet(
                showOperators = pageSupportOperators,
                onOperatorsChange = {
                    pageSupportOperators = it
                    prefs.edit().putBoolean(SupportPagePrefs.operators.key, it).apply()
                },
                showMobileOperators = pageSupportOperatorsMobile,
                onMobileOperatorsChange = {
                    pageSupportOperatorsMobile = it
                    prefs.edit().putBoolean(SupportPagePrefs.operatorsMobile.key, it).apply()
                },
                showNonMobileOperators = pageSupportOperatorsNonMobile,
                onNonMobileOperatorsChange = {
                    pageSupportOperatorsNonMobile = it
                    prefs.edit().putBoolean(SupportPagePrefs.operatorsNonMobile.key, it).apply()
                },
                onDismiss = { showSupportOperatorsSettingsSheet = false },
                onBack = {
                    safeClick {
                        showSupportOperatorsSettingsSheet = false
                        showSupportSettingsSheet = true
                    }
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        // --- SOUS-MENU MINI-CARTE ---
        if (showSupportMiniMapSettingsSheet) {
            MiniMapSettingsSheet(
                selectedMode = pageSupportMiniMapMode,
                onModeChange = {
                    pageSupportMiniMapMode = it
                    prefs.edit().putString(SupportPagePrefs.MINI_MAP_MODE, it.storageKey).apply()
                },
                onDismiss = { showSupportMiniMapSettingsSheet = false },
                onBack = {
                    safeClick {
                        showSupportMiniMapSettingsSheet = false
                        showSupportSettingsSheet = true
                    }
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        if (showSiteMiniMapSettingsSheet) {
            MiniMapSettingsSheet(
                selectedMode = pageSiteMiniMapMode,
                onModeChange = {
                    pageSiteMiniMapMode = it
                    prefs.edit().putString(SitePagePrefs.MINI_MAP_MODE, it.storageKey).apply()
                },
                onDismiss = { showSiteMiniMapSettingsSheet = false },
                onBack = {
                    safeClick {
                        showSiteMiniMapSettingsSheet = false
                        showSiteSettingsSheet = true
                    }
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }

        // --- MENU DES PRÉFÉRENCES DE PARTAGE ---
        // --- SOUS-MENU DE SÉLECTION DU PARTAGE ---
        if (showShareSelectorSheet && featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.SHARE_SETTINGS)) {
            val sheetBgColor2 =
                if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
            val shareSelectorScrollState = rememberScrollState()
            fr.geotower.ui.components.GeoTowerModalBottomSheet(
                onDismissRequest = { showShareSelectorSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = sheetBgColor2
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .settingsPopupFadingEdge(shareSelectorScrollState)
                        .verticalScroll(shareSelectorScrollState)
                        .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(16.dp), end = sizing.spacing(16.dp))
                ) {
                    Text(
                        stringResource(R.string.settings_default_share_content_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                            .padding(bottom = sizing.spacing(24.dp))
                    )

                    // ✅ AJOUT DU BOUTON CARTE
                    NavigationMenuItem(
                        title = stringResource(R.string.appstrings_share_map_details_title), // "Carte"
                        icon = Icons.Outlined.Map,
                        isSelected = false,
                        isDark = isDark
                    ) {
                        safeClick {
                            showShareSelectorSheet = false
                            showMapSharePrefsSheet = true
                        }
                    }
                    Spacer(Modifier.height(sizing.spacing(12.dp)))

                    NavigationMenuItem(
                        title = stringResource(R.string.appstrings_share_support_details_title),
                        icon = Icons.Default.VerticalAlignTop,
                        isSelected = false,
                        isDark = isDark
                    ) {
                        safeClick {
                            showShareSelectorSheet = false
                            showSupportSharePrefsSheet = true
                        }
                    }
                    Spacer(Modifier.height(sizing.spacing(12.dp)))
                    NavigationMenuItem(
                        title = stringResource(R.string.appstrings_share_site_details_title),
                        icon = Icons.Default.WifiTethering,
                        isSelected = false,
                        isDark = isDark
                    ) {
                        safeClick {
                            showShareSelectorSheet = false
                            showSharePrefsSheet = true
                        }
                    }
                }
            }
        }

        // --- MENU PRÉFÉRENCES PARTAGE PYLÔNE (SUPPORT) ---
        if (showSupportSharePrefsSheet && featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.SHARE_SETTINGS)) {
            SupportSharePreferencesSheet(
                shareOrder = shareSupOrder,
                onOrderChange = { newOrder ->
                    shareSupOrder = newOrder; prefs.edit()
                    .putString(SharePrefs.SUPPORT_ORDER, newOrder.joinToString(",")).apply()
                },
                mapEnabled = shareSupMapEnabled,
                onMapChange = {
                    shareSupMapEnabled = it; prefs.edit().putBoolean(SharePrefs.supportMapEnabled.key, it)
                    .apply()
                },
                supportEnabled = shareSupSupportEnabled,
                onSupportChange = {
                    shareSupSupportEnabled = it; prefs.edit()
                    .putBoolean(SharePrefs.supportDetailsEnabled.key, it).apply()
                },
                photosEnabled = shareSupPhotosEnabled,
                onPhotosChange = {
                    shareSupPhotosEnabled = it; prefs.edit()
                    .putBoolean(SharePrefs.supportPhotosEnabled.key, it).apply()
                },
                operatorsEnabled = shareSupOperatorsEnabled,
                onOperatorsChange = {
                    shareSupOperatorsEnabled = it; prefs.edit()
                    .putBoolean(SharePrefs.supportOperatorsEnabled.key, it).apply()
                },
                qrEnabled = shareSupQrEnabled,
                onQrChange = { shareSupQrEnabled = it; prefs.edit().putBoolean(SharePrefs.supportQrEnabled.key, it).apply() },
                confidentialEnabled = shareSupConfidentialEnabled,
                onConfidentialChange = {
                    shareSupConfidentialEnabled = it; prefs.edit()
                    .putBoolean(SharePrefs.supportConfidentialEnabled.key, it).apply()
                },
                onDismiss = { showSupportSharePrefsSheet = false },
                onBack = {
                    safeClick {
                        showSupportSharePrefsSheet = false; showShareSelectorSheet = true
                    }
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
        if (showCommunityDataSheet && featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.COMMUNITY_DATA_SETTINGS)) {
            CommunityDataSettingsSheet(
                onDismiss = {
                    showCommunityDataSheet = false
                    val returnTarget = communityDataReturnTarget
                    communityDataSettingsFeatureId = null
                    communityDataReturnTarget = null
                    when (returnTarget) {
                        "photos" -> showPhotosSettingsSheet = true
                        "site" -> showSiteSettingsSheet = true
                    }
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                featureId = communityDataSettingsFeatureId
            )
        }
        if (showExternalLinksSheet && featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.EXTERNAL_LINKS_SETTINGS)) {
            ExternalLinksSettingsSheet(
                onDismiss = { showExternalLinksSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi
            )
        }
        if (showSharePrefsSheet && featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.SHARE_SETTINGS)) {
            SharePreferencesSheet(
                shareOrder = shareOrder,
                onOrderChange = { newOrder ->
                    shareOrder = newOrder
                    prefs.edit().putString(SharePrefs.SITE_ORDER, newOrder.joinToString(",")).apply()
                },
                mapEnabled = shareMapEnabled,
                onMapChange = {
                    shareMapEnabled = it; prefs.edit().putBoolean(SharePrefs.siteMapEnabled.key, it).apply()
                },
                elevationProfileEnabled = shareElevationProfileEnabled,
                onElevationProfileChange = {
                    shareElevationProfileEnabled = it; prefs.edit().putBoolean(SharePrefs.siteElevationProfileEnabled.key, it).apply()
                },
                supportEnabled = shareSupportEnabled,
                onSupportChange = {
                    shareSupportEnabled = it; prefs.edit().putBoolean(SharePrefs.siteSupportEnabled.key, it)
                    .apply()
                },
                photosEnabled = sharePhotosEnabled,
                onPhotosChange = {
                    sharePhotosEnabled = it; prefs.edit().putBoolean(SharePrefs.sitePhotosEnabled.key, it).apply()
                },
                idsEnabled = shareIdsEnabled,
                onIdsChange = {
                    shareIdsEnabled = it; prefs.edit().putBoolean(SharePrefs.siteIdsEnabled.key, it).apply()
                },
                datesEnabled = shareDatesEnabled,
                onDatesChange = {
                    shareDatesEnabled = it; prefs.edit().putBoolean(SharePrefs.siteDatesEnabled.key, it)
                    .apply()
                },
                addressEnabled = shareAddressEnabled,
                onAddressChange = {
                    shareAddressEnabled = it; prefs.edit().putBoolean(SharePrefs.siteAddressEnabled.key, it).apply()
                },
                statusEnabled = AppConfig.shareSiteStatus.value,
                onStatusChange = {
                    AppConfig.shareSiteStatus.value = it; prefs.edit().putBoolean("share_site_status", it).apply()
                },
                speedtestEnabled = shareSpeedtestEnabled, // 🚨 NEW
                onSpeedtestChange = {
                    shareSpeedtestEnabled = it; prefs.edit().putBoolean(SharePrefs.siteSpeedtestEnabled.key, it).apply()
                },
                throughputEnabled = shareThroughputEnabled,
                onThroughputChange = {
                    shareThroughputEnabled = it; prefs.edit().putBoolean(SharePrefs.siteThroughputEnabled.key, it).apply()
                },
                freqEnabled = shareFreqEnabled,
                onFreqChange = {
                    shareFreqEnabled = it; prefs.edit().putBoolean(SharePrefs.siteFrequencyEnabled.key, it).apply()
                },
                qrEnabled = shareSiteQrEnabled,
                onQrChange = { shareSiteQrEnabled = it; prefs.edit().putBoolean(SharePrefs.siteQrEnabled.key, it).apply() },

                // ✅ AJOUT DES DEUX PARAMÈTRES MANQUANTS ICI :
                splitImageEnabled = shareSplitImageEnabled,
                onSplitImageChange = {
                    shareSplitImageEnabled = it; prefs.edit().putBoolean(SharePrefs.siteSplitImageEnabled.key, it).apply()
                },

                confidentialEnabled = shareConfidentialEnabled,
                onConfidentialChange = {
                    shareConfidentialEnabled = it; prefs.edit()
                    .putBoolean(SharePrefs.siteConfidentialEnabled.key, it).apply()
                },
                onDismiss = { showSharePrefsSheet = false },
                onBack = {
                    safeClick {
                        showSharePrefsSheet = false; showShareSelectorSheet = true
                    }
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                useOneUi = useOneUi,
                bubbleColor = bubbleBaseColor
            )
        }
    }
    // ✅ AJOUT : FENÊTRE DES PRÉFÉRENCES DE PARTAGE DE LA CARTE
    if (showMapSharePrefsSheet && featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.SHARE_SETTINGS)) {
        MapSharePreferencesSheet(
            // ✅ On change 'compass' par 'azimuths'
            azimuthsEnabled = shareMapAzimuths,
            onAzimuthsChange = {
                shareMapAzimuths = it; prefs.edit().putBoolean(SharePrefs.mapAzimuths.key, it).apply()
                AppConfig.shareMapAzimuths.value = it // Met à jour l'état global
            },
            speedometerEnabled = shareMapSpeedometer,
            onSpeedometerChange = {
                shareMapSpeedometer = it; prefs.edit().putBoolean(SharePrefs.mapSpeedometer.key, it).apply()
                AppConfig.shareMapSpeedometer.value = it
            },
            scaleEnabled = shareMapScale,
            onScaleChange = {
                shareMapScale = it; prefs.edit().putBoolean(SharePrefs.mapScale.key, it).apply()
                AppConfig.shareMapScale.value = it
            },
            attributionEnabled = shareMapAttribution,
            onAttributionChange = {
                shareMapAttribution = it; prefs.edit().putBoolean(SharePrefs.mapAttribution.key, it).apply()
                AppConfig.shareMapAttribution.value = it
            },
            qrEnabled = shareMapQrEnabled,
            onQrChange = {
                shareMapQrEnabled = it; prefs.edit().putBoolean(SharePrefs.mapQrEnabled.key, it).apply()
            },
            statusEnabled = AppConfig.shareSiteStatus.value, // 🚨 C'EST ICI QU'IL MANQUAIT LES VARIABLES !
            onStatusChange = {
                AppConfig.shareSiteStatus.value = it; prefs.edit().putBoolean("share_site_status", it).apply()
            },
            confidentialEnabled = shareMapConfidential,
            onConfidentialChange = {
                shareMapConfidential = it; prefs.edit().putBoolean(SharePrefs.mapConfidential.key, it).apply()
                AppConfig.shareMapConfidential.value = it
            },
            onDismiss = { showMapSharePrefsSheet = false },
            onBack = {
                safeClick {
                    showMapSharePrefsSheet = false; showShareSelectorSheet = true
                }
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            useOneUi = useOneUi,
            bubbleColor = bubbleBaseColor
        )
    }
    // --- POP-UP DE RÉINITIALISATION GLOBALE (DEPUIS LE MENU LATÉRAL) ---
    if (showGlobalResetDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showGlobalResetDialog = false },
            title = { Text(text = stringResource(R.string.settings_reset_warning_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.settings_reset_warning_desc)) },
            shape = cardShape,
            containerColor = MaterialTheme.colorScheme.surface,
            dismissButton = {
                DialogDestructiveButton(
                    text = stringResource(R.string.common_yes),
                    onClick = {
                        showGlobalResetDialog = false

                        resetSettingsToDefaultsAndRestart(context, prefs)
                    }
                )
            },
            confirmButton = {
                DialogNeutralButton(text = stringResource(R.string.common_no), onClick = { showGlobalResetDialog = false })
            }
        )
    }

    if (showWidgetPickerSheet) {
        WidgetFormatPickerSheet(
            useOneUi = useOneUi,
            onPick = { receiver ->
                fr.geotower.widget.WidgetUpdateScheduler.requestPinWidget(context, receiver)
                showWidgetPickerSheet = false
            },
            onDismiss = { showWidgetPickerSheet = false }
        )
    }
}

