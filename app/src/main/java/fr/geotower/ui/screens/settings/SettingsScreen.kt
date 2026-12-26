@file:OptIn(ExperimentalMaterial3Api::class)
package fr.geotower.ui.screens.settings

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
private const val SECTION_APPEARANCE = SettingsSectionIds.APPEARANCE
private const val SECTION_MAPPING = SettingsSectionIds.MAPPING
private const val SECTION_PREFERENCES = SettingsSectionIds.GENERAL
private const val SECTION_PAGES = SettingsSectionIds.PAGES
private const val SECTION_BACKGROUND = SettingsSectionIds.TRACKING
private const val SECTION_SYSTEM = SettingsSectionIds.SYSTEM
private const val SECTION_DATABASE = SettingsSectionIds.DATA
private const val SECTION_COUNT = SettingsSectionIds.COUNT

// Ancres fines de la section « Base de données » : valeurs possibles du paramètre `section` des
// liens profonds `geotower://settings?section=…` émis par les notifications de téléchargement
// (DatabaseDownloadWorker, RadioDatabaseDownloadWorker, EnbDatabaseDownloadWorker,
// LocalDbBuildWorker, UpdateCheckWorker). Chaque identifiant amène pile sur SA carte, alors que
// `section=database` s'arrête au titre de la section. `db_outages` n'est émis par aucun worker
// (les pannes se téléchargent depuis la carte elle-même), il reste une cible de lien valable.
private const val ANCHOR_DB_MOBILE = "db_mobile"
private const val ANCHOR_DB_MOBILE_CA = "db_mobile_ca"
private const val ANCHOR_DB_RADIO = "db_radio"
private const val ANCHOR_DB_ENB = "db_enb"
private const val ANCHOR_DB_OUTAGES = "db_outages"
private const val ANCHOR_DB_LOCAL_BUILD = "db_local_build"
private const val ANCHOR_DB_APP_UPDATE = "app_update"
private const val ANCHOR_DB_APP_UPDATE_ALT = "db_app_update"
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

private fun resetSettingsToDefaultsAndRestart(context: Context, prefs: SharedPreferences) {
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
    AppConfig.isBlurEnabled.value = true
    CommunityDataPreferences.reset(prefs)

    PreferenceProfileManager.ensureProfiles(appContext)
    PreferenceProfileManager.refreshRuntimePreferences(appContext)

    UpdateCheckScheduler.reconcile(appContext)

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
    var hasPrimedOfflineMapsTargetScroll by remember(initialSection, offlineMapsTargetFilename) { mutableStateOf(false) }
    val databaseBringIntoViewRequester = sectionBringIntoViewRequesters[SECTION_DATABASE]
    val offlineMapsBringIntoViewRequester = remember { BringIntoViewRequester() }
    // Les cibles de défilement d'un lien profond sont à usage unique et SURVIVENT à un aller-retour
    // vers un sous-écran (rememberSaveable) : sinon, revenir de « Provenance des données » relançait le
    // défilement vers la section base de données comme si on rouvrait la notification.
    var shouldBringDatabaseIntoView by rememberSaveable(initialSection) { mutableStateOf(initialSection == "database") }
    var shouldBringOfflineMapsIntoView by rememberSaveable(initialSection) { mutableStateOf(initialSection == "offline_maps") }
    // Cibles fines des cartes de la section base de donnees (base mobile, base radio, base eNB,
    // sites en panne,
    // generation locale) : la notif d'un telechargement doit arriver precisement sur SA carte, pas
    // au titre de la section.
    val initialDatabaseCardAnchor = when (initialSection) {
        "db_mobile_fr" -> ANCHOR_DB_MOBILE
        "db_mobile_ca" -> ANCHOR_DB_MOBILE_CA
        else -> initialSection?.takeIf { it in DATABASE_CARD_ANCHORS }
    }
    val databaseCardRequesters = remember { DATABASE_CARD_ANCHORS.associateWith { BringIntoViewRequester() } }
    val databaseCardBounds = remember { mutableStateMapOf<String, SettingsSectionBounds>() }
    var pendingDatabaseCardAnchor by rememberSaveable(initialSection) { mutableStateOf(initialDatabaseCardAnchor) }
    // Le lien profond n'ouvre sa section qu'une fois : au retour d'un sous-écran, on garde la
    // section réellement consultée par l'utilisateur.
    var hasAppliedInitialSection by rememberSaveable(initialSection) { mutableStateOf(false) }

    var themeMode by AppConfig.themeMode
    var isOledMode by AppConfig.isOledMode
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
    val isWideScreen = minOf(configuration.screenWidthDp, configuration.screenHeightDp) >= 600
    val splitDisplay = AppConfig.splitDisplayEnabled(
        style = AppConfig.effectiveDisplayStyle(),
        smallestDimensionDp = minOf(configuration.screenWidthDp, configuration.screenHeightDp)
    )
    var activeSidePane by rememberSaveable { mutableStateOf<SettingsSidePane?>(null) }
    val isSidePaneActive = activeSidePane != null && splitDisplay
    val adaptiveInfoForSplit = LocalGeoTowerAdaptiveInfo.current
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
    // ✅ NOUVEAU : Auto-scroll vers la section demandée (ex: database)
    suspend fun alignAnchorToViewportTop(anchorRootY: Float?) {
        if (anchorRootY == null || anchorRootY.isNaN() || scrollState.maxValue <= 0) return
        val target = (scrollState.value + (anchorRootY - scrollViewportTop - fadeInsetPx).roundToInt())
            .coerceIn(0, scrollState.maxValue)
        scrollState.animateScrollTo(target)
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
            shouldBringDatabaseIntoView = initialSection == "database"
            shouldBringOfflineMapsIntoView = initialSection == "offline_maps"
            pendingDatabaseCardAnchor = initialDatabaseCardAnchor
        }
    }

    // Les défilements ciblés valent pour TOUS les modes d'affichage (page unique, accueil par
    // sections des téléphones, pages des grands écrans/Fold) : le contenu est défilable partout.
    LaunchedEffect(shouldBringDatabaseIntoView, scrollState.maxValue) {
        if (shouldBringDatabaseIntoView && scrollState.maxValue > 0) {
            kotlinx.coroutines.delay(120)
            databaseBringIntoViewRequester.bringIntoView()
            kotlinx.coroutines.delay(80)
            alignAnchorToViewportTop(sectionRootPositions[SECTION_DATABASE])
            kotlinx.coroutines.delay(250)
            alignAnchorToViewportTop(sectionRootPositions[SECTION_DATABASE])
            shouldBringDatabaseIntoView = false
        }
    }

    // Scroll fin vers UNE carte de la section base de donnees (celle du telechargement en cours) :
    // on attend que la carte visee soit mesuree (bounds.isValid) avant d'aligner.
    val pendingDatabaseCardBounds = pendingDatabaseCardAnchor?.let { databaseCardBounds[it] }
    LaunchedEffect(
        pendingDatabaseCardAnchor,
        scrollState.maxValue,
        pendingDatabaseCardBounds?.isValid
    ) {
        val anchor = pendingDatabaseCardAnchor ?: return@LaunchedEffect
        val isMeasured = pendingDatabaseCardBounds?.isValid == true
        if (isMeasured && scrollState.maxValue > 0) {
            kotlinx.coroutines.delay(120)
            databaseCardRequesters[anchor]?.bringIntoView()
            kotlinx.coroutines.delay(80)
            alignAnchorToViewportTop(databaseCardBounds[anchor]?.top)
            kotlinx.coroutines.delay(250)
            alignAnchorToViewportTop(databaseCardBounds[anchor]?.top)
            pendingDatabaseCardAnchor = null
        }
    }

    LaunchedEffect(
        shouldBringOfflineMapsIntoView,
        scrollState.maxValue,
        offlineMapsTargetFilename,
        offlineMapsBounds.isValid,
        offlineMapsTargetBounds.isValid,
        hasPrimedOfflineMapsTargetScroll
    ) {
        if (shouldBringOfflineMapsIntoView && scrollState.maxValue > 0) {
            val hasTargetMap = offlineMapsTargetFilename != null
            val hasTargetBounds = offlineMapsTargetBounds.isValid
            if (hasTargetMap && !hasTargetBounds && hasPrimedOfflineMapsTargetScroll) return@LaunchedEffect

            val targetBounds = if (hasTargetMap && hasTargetBounds) {
                offlineMapsTargetBounds
            } else {
                offlineMapsBounds
            }
            if (!targetBounds.isValid) return@LaunchedEffect

            kotlinx.coroutines.delay(120)
            offlineMapsBringIntoViewRequester.bringIntoView()
            kotlinx.coroutines.delay(80)
            alignAnchorToViewportTop(targetBounds.top)
            kotlinx.coroutines.delay(250)
            alignAnchorToViewportTop(targetBounds.top)

            if (hasTargetMap && !hasTargetBounds) {
                hasPrimedOfflineMapsTargetScroll = true
            } else {
                shouldBringOfflineMapsIntoView = false
            }
        }
    }

    // Recherche : une fois la recherche fermée, on défile vers la section du paramètre choisi
    // (on attend que le contenu normal soit recomposé et mesuré).
    LaunchedEffect(pendingSearchScrollSection, scrollState.maxValue) {
        val target = pendingSearchScrollSection ?: return@LaunchedEffect
        if (showsSingleSection) {
            // La section demandée occupe déjà toute la page : rien à chercher, on remonte en haut.
            scrollState.animateScrollTo(0)
            pendingSearchScrollSection = null
            return@LaunchedEffect
        }
        var tries = 0
        while (tries < 25 && (scrollState.maxValue <= 0 || sectionRootPositions[target] == null)) {
            kotlinx.coroutines.delay(40)
            tries++
        }
        sectionBringIntoViewRequesters[target].bringIntoView()
        kotlinx.coroutines.delay(80)
        alignAnchorToViewportTop(sectionRootPositions[target])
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
    var showSiteMiniMapSettingsSheet by remember { mutableStateOf(false) }
    var showSiteStatusSettingsSheet by remember { mutableStateOf(false) }
    var showPhotosSettingsSheet by remember { mutableStateOf(false) }

    var pageSupportOrder by remember { mutableStateOf(SupportPagePrefs.order(prefs)) }
    var pageSupportMap by remember { mutableStateOf(SupportPagePrefs.map.read(prefs)) }
    var pageSupportDetails by remember { mutableStateOf(SupportPagePrefs.details.read(prefs)) }
    var pageSupportPhotos by remember { mutableStateOf(SupportPagePrefs.photos.read(prefs)) }
    var pageSupportOpenMap by remember { mutableStateOf(SupportPagePrefs.openMap.read(prefs)) }
    var pageSupportNav by remember { mutableStateOf(SupportPagePrefs.nav.read(prefs)) }
    var pageSupportShare by remember { mutableStateOf(SupportPagePrefs.share.read(prefs)) }
    var pageSupportOperators by remember { mutableStateOf(SupportPagePrefs.operators.read(prefs)) }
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

    LaunchedEffect(initialSection) {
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
                    sectionBringIntoViewRequesters[anchorSection].bringIntoView()
                    kotlinx.coroutines.delay(80)
                    alignAnchorToViewportTop(sectionRootPositions[anchorSection])
                }
                when (initialSection) {
                    "nearby" -> showNearbySettingsSheet = true
                    "map" -> showMapSettingsSheet = true
                    "compass" -> showCompassSettingsSheet = true
                    "support" -> showSupportSettingsSheet = true
                    "site" -> showSiteSettingsSheet = true
                    "frequency_reference" -> showFrequencyReferenceSettingsSheet = true
                    "throughput" -> showThroughputCalculatorSettingsSheet = true
                    "preference_profiles" -> showPreferenceProfilesSheet = true
                }
            }
            "garmin", "garmin_companion" -> {
                kotlinx.coroutines.delay(200)
                activeSectionIndex = SECTION_SYSTEM
                if (useSectionsHome) {
                    openedSection = SECTION_SYSTEM
                } else if (navMode == 0 || !isWideScreen) {
                    sectionBringIntoViewRequesters[SECTION_SYSTEM].bringIntoView()
                    kotlinx.coroutines.delay(80)
                    alignAnchorToViewportTop(sectionRootPositions[SECTION_SYSTEM])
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
                scope.launch {
                    sectionBringIntoViewRequesters[SECTION_BACKGROUND].bringIntoView()
                    kotlinx.coroutines.delay(80)
                    alignAnchorToViewportTop(sectionRootPositions[SECTION_BACKGROUND])
                }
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
                scope.launch {
                    sectionBringIntoViewRequesters[SECTION_SYSTEM].bringIntoView()
                    kotlinx.coroutines.delay(80)
                    alignAnchorToViewportTop(sectionRootPositions[SECTION_SYSTEM])
                }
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
    val sectionRootSnapshot = sectionRootPositions.toMap()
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
            entry(resources.getString(R.string.appearance_oled_title), "oled noir pur black amoled sombre economie", SECTION_APPEARANCE)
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
            scrollState.value,
            scrollState.maxValue,
            sectionRootSnapshot,
            scrollViewportTop
        ) {
            if (sectionRootSnapshot.size >= menuItems.size) {
                val activationLine = scrollViewportTop + 24f
                val databaseSectionIndex = menuItems.last().third
                val regularSectionIndices = menuItems.dropLast(1).map { it.third }.toSet()
                // La dernière section est difficile à « activer » au défilement : on l'autorise
                // quand on y arrive par un lien profond.
                val allowDatabaseSelectionBeforeEnd =
                    initialSection == "database" || initialDatabaseCardAnchor != null
                val selectableSectionRoots = sectionRootSnapshot.filterKeys {
                    it in regularSectionIndices || (allowDatabaseSelectionBeforeEnd && it == databaseSectionIndex)
                }
                val isAtScrollEnd = scrollState.maxValue > 0 && !scrollState.canScrollForward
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
                                // Comme sur téléphone : la recherche se referme avant de quitter.
                                onClick = {
                                    if (isSearchActive) settingsSearchQuery = "" else safeBackNavigation.navigateBack()
                                },
                                enabled = isSearchActive || !safeBackNavigation.isLocked,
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
                                    activeSectionIndex = index
                                    if (navMode == 0) {
                                        scope.launch {
                                            sectionBringIntoViewRequesters[index].bringIntoView()
                                            kotlinx.coroutines.delay(80)
                                            alignAnchorToViewportTop(sectionRootPositions[index])
                                        }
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
                            NavigationMenuItem(stringResource(R.string.photos_favorites_title), Icons.Default.PhotoLibrary, false, isDark) {
                                safeClick { openSidePane(SettingsSidePane.PhotosFavorites, "photos_favorites") }
                            }
                            Spacer(Modifier.height(sizing.spacing(8.dp)))
                            NavigationMenuItem(stringResource(R.string.photo_reports_title), Icons.Default.Flag, false, isDark) {
                                safeClick { openSidePane(SettingsSidePane.PhotoReports, "photo_reports") }
                            }
                            Spacer(Modifier.height(sizing.spacing(8.dp)))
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
                            .onGloballyPositioned { coordinates ->
                                scrollViewportTop = coordinates.positionInRoot().y
                                scrollViewportBottom = scrollViewportTop + coordinates.size.height
                            }
                            // Le défilement vaut pour TOUS les modes : en « pages » sur grand écran
                            // (Fold déplié) une section peut dépasser la hauteur d'écran, et sans
                            // défilement le bas était simplement inatteignable.
                            .geoTowerFadingEdge(scrollState)
                            .pageScrollbar(PageScrollPrefs.SETTINGS, scrollState)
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
                                        navController.navigate(AppConfig.homeRoute()) {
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
                                    oled = isOledMode,
                                    onOled = { isOledMode = it; prefs.edit().putBoolean("is_oled_mode", it).apply() },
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
                                    scrollValue = scrollState.value,
                                    scrollMaxValue = scrollState.maxValue,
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
                                        isOledMode,
                                        { isOledMode = it; prefs.edit().putBoolean("is_oled_mode", it).apply() },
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
                                        scrollValue = scrollState.value,
                                        scrollMaxValue = scrollState.maxValue,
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
            val navModeSheetBg = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
                if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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

// ============================================================
// SECTIONS & HELPERS UI
// ============================================================

@Composable
fun SectionTitle(title: String) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Text(
        text = title,
        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
        fontWeight = FontWeight.Bold,
        // On utilise primary tout court, Android gérera le mode clair/sombre tout seul !
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp))
    )
}

@Composable
fun AllSettingsContent(
    isWide: Boolean, theme: Int, onTheme: (Int) -> Unit, oled: Boolean, onOled: (Boolean) -> Unit, oneUi: Boolean, onOneUi: (Boolean) -> Unit, blur: Boolean, onBlur: (Boolean) -> Unit, logo: Int, onIcon: () -> Unit, onLogoDrawing: () -> Unit, logoMaterialWavesEnabled: Boolean, onLogoMaterialWavesChange: (Boolean) -> Unit, op: String, onOp: () -> Unit, lang: String, onLang: () -> Unit,
    onUnitSettings: () -> Unit,
    onTechOrderSettings: () -> Unit = {},
    pagesActions: PagesSectionActions,
    showPagesSection: Boolean,
    onExternalLinks: () -> Unit,
    onSharePrefs: () -> Unit,
    onPreferenceProfiles: () -> Unit,
    map: Int,
    onMap: (Int) -> Unit,
    ign: Int,
    onIgn: (Int) -> Unit,
    ctx: Context,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick,
    onColorPaletteClick: () -> Unit,
    onNavModeClick: () -> Unit = {},
    repository: AnfrRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    appearanceSectionModifier: Modifier = Modifier,
    mappingSectionModifier: Modifier = Modifier,
    preferencesSectionModifier: Modifier = Modifier,
    pagesSectionModifier: Modifier = Modifier,
    backgroundSectionModifier: Modifier = Modifier,
    systemSectionModifier: Modifier = Modifier,
    databaseSectionModifier: Modifier = Modifier,
    offlineMapsSectionModifier: Modifier = Modifier,
    viewportTop: Float = Float.NaN,
    viewportBottom: Float = Float.NaN,
    scrollValue: Int = 0,
    scrollMaxValue: Int = 0,
    targetMapFilename: String? = null,
    onTargetMapPositioned: (Float, Int) -> Unit = { _, _ -> },
    onOpenDiagnostic: () -> Unit = {},
    onOpenNetworkLog: () -> Unit = {},
    onPhotosFavorites: () -> Unit = {},
    onPhotoReports: () -> Unit = {},
    onHistories: () -> Unit = {},
    onBackup: () -> Unit = {},
    onHiddenSites: () -> Unit = {},
    onLocalMode: () -> Unit = {},
    onOpenDatabaseViewer: () -> Unit = {},
    databaseCardModifiers: Map<String, Modifier> = emptyMap(),
    databaseRefreshState: DatabaseRefreshState? = null,
    initialOpenDisclosure: Boolean = false,
    initialOpenGarminDialog: Boolean = false,
    openDisclosure: Boolean = false,
    onDisclosureDismissed: () -> Unit = {},
    onDisclosureAccepted: () -> Unit = {},
    onBgLocationGranted: () -> Unit = {},
    onAddWidgetClick: () -> Unit = {},
    onDefaultCountry: () -> Unit = {}
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(modifier = appearanceSectionModifier.fillMaxWidth()) {
        SectionApparence(theme, onTheme, oled, onOled, oneUi, onOneUi, blur, onBlur, logo, onIcon, onLogoDrawing, logoMaterialWavesEnabled, onLogoMaterialWavesChange, shape, border, bubbleColor, useOneUi, safeClick, onColorPaletteClick, onNavModeClick = onNavModeClick, isWide = isWide)
    }
    Spacer(Modifier.height(sizing.spacing(32.dp)))
    Column(modifier = mappingSectionModifier.fillMaxWidth()) {
        SectionCartographie(
            map, onMap, ign, onIgn, shape, border, bubbleColor, useOneUi, safeClick,
            offlineMapsModifier = offlineMapsSectionModifier,
            viewportTop = viewportTop,
            viewportBottom = viewportBottom,
            scrollValue = scrollValue,
            scrollMaxValue = scrollMaxValue,
            targetMapFilename = targetMapFilename,
            onTargetMapPositioned = onTargetMapPositioned
        )
    }
    Spacer(Modifier.height(sizing.spacing(32.dp)))
    Column(modifier = preferencesSectionModifier.fillMaxWidth()) {
        SectionPreferences(op, onOp, lang, onLang, onUnitSettings, onTechOrderSettings, onExternalLinks, onSharePrefs, shape, border, bubbleColor, useOneUi, safeClick, onDefaultCountry = onDefaultCountry)
    }
    Spacer(Modifier.height(sizing.spacing(32.dp)))
    if (showPagesSection) {
        Column(modifier = pagesSectionModifier.fillMaxWidth()) {
            SectionPages(pagesActions, shape, border, bubbleColor, useOneUi, safeClick)
        }
        Spacer(Modifier.height(sizing.spacing(32.dp)))
    }
    Column(modifier = backgroundSectionModifier.fillMaxWidth()) {
        SectionNotifications(op, shape, border, bubbleColor, useOneUi, safeClick, onAddWidgetClick = onAddWidgetClick)
    }
    Spacer(Modifier.height(sizing.spacing(32.dp)))
    Column(modifier = systemSectionModifier.fillMaxWidth()) {
        SectionSysteme(
            ctx, shape, border, bubbleColor, useOneUi, safeClick, onOpenDiagnostic,
            onOpenNetworkLog = onOpenNetworkLog,
            initialOpenDisclosure = initialOpenDisclosure,
            initialOpenGarminDialog = initialOpenGarminDialog,
            openDisclosure = openDisclosure,
            onDisclosureDismissed = onDisclosureDismissed,
            onDisclosureAccepted = onDisclosureAccepted,
            onBgLocationGranted = onBgLocationGranted
        )
    }
    Spacer(Modifier.height(sizing.spacing(32.dp)))
    SectionDatabase(
        shape,
        bubbleColor,
        useOneUi,
        repository,
        scope,
        ctx,
        databaseSectionModifier,
        onLocalMode = onLocalMode,
        onOpenDatabaseViewer = onOpenDatabaseViewer,
        safeClick = safeClick,
        databaseCardModifiers = databaseCardModifiers,
        refreshState = databaseRefreshState,
        // Page unique : la section est noyée au milieu du défilement, seul un bouton peut l'actualiser.
        showRefreshButton = true
    )
    Spacer(Modifier.height(sizing.spacing(32.dp)))
    SettingsDirectEntries(
        onPhotosFavorites = onPhotosFavorites,
        onPhotoReports = onPhotoReports,
        onHistories = onHistories,
        onBackup = onBackup,
        onHiddenSites = onHiddenSites,
        onPreferenceProfiles = onPreferenceProfiles,
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi,
        safeClick = safeClick
    )
    // Les grands écrans ont déjà la réinitialisation dans leur barre latérale.
    if (!isWide) {
        SettingsResetButton(shape = shape, modifier = Modifier.padding(top = sizing.spacing(24.dp)))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionApparence(
    theme: Int, onTheme: (Int) -> Unit, oled: Boolean, onOled: (Boolean) -> Unit,
    oneUi: Boolean, onOneUi: (Boolean) -> Unit, blur: Boolean, onBlur: (Boolean) -> Unit,
    logo: Int, onIcon: () -> Unit, onLogoDrawing: () -> Unit,
    logoMaterialWavesEnabled: Boolean, onLogoMaterialWavesChange: (Boolean) -> Unit,
    shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, safeClick: SafeClick,
    onColorPaletteClick: () -> Unit,
    onNavModeClick: () -> Unit = {},
    // Grand écran : la réinitialisation est déjà dans la barre latérale, on ne la répète pas ici.
    isWide: Boolean = false
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, android.content.Context.MODE_PRIVATE)
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val uiScalePercent by AppConfig.uiScalePercent
    val logoDrawingChoice by AppConfig.appLogoDrawingChoice
    val isDark = LocalGeoTowerUiStyle.current.isDark
    val isOledMode by AppConfig.isOledMode
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val logoDrawingRes = AppLogoDrawingResources.resolve(logoDrawingChoice, logo, isDark)
    // État partagé, pas la préférence brute : sans choix explicite on est en AUTO, et cette carte
    // n'est visible que sur grand écran — donc AUTO s'y lit « Fractionné », ce qui est bien ce que
    // l'utilisateur a sous les yeux.
    val isFullScreenStyle = AppConfig.displayStyle.intValue == AppConfig.DISPLAY_STYLE_FULL_SCREEN
    var showDisplayStylesSheet by remember { mutableStateOf(false) }

    SectionTitle(stringResource(R.string.settings_section_appearance))

    val liquidGlassEnabled by AppConfig.bottomNavLiquidGlass
    val glassEffectMode = AppConfig.glassEffectMode
    fr.geotower.ui.components.AppearanceOptionsBlock(
        themeMode = theme, onThemeChange = onTheme,
        isOled = oled, onOledChange = onOled,
        useOneUi = oneUi, onOneUiChange = onOneUi,
        liquidGlassEnabled = liquidGlassEnabled,
        onLiquidGlassChange = { AppConfig.setBottomNavLiquidGlass(prefs, it) },
        isBlur = blur, onBlurChange = onBlur,
        glassEffectMode = glassEffectMode,
        onGlassEffectModeChange = { AppConfig.setGlassEffectMode(prefs, it) },
        uiScalePercent = uiScalePercent,
        onUiScalePercentChange = { newPercent ->
            AppConfig.uiScalePercent.intValue = newPercent
            prefs.edit().putInt(AppConfig.PREF_UI_SCALE_PERCENT, newPercent).apply()
        },
        appIconRes = logo,
        onAppIconClick = onIcon,
        appLogoDrawingChoice = logoDrawingChoice,
        appLogoDrawingRes = logoDrawingRes,
        onAppLogoDrawingClick = onLogoDrawing,
        logoMaterialWavesEnabled = logoMaterialWavesEnabled,
        onLogoMaterialWavesChange = onLogoMaterialWavesChange,
        onColorPaletteClick = onColorPaletteClick,
        shape = shape, border = border, bubbleColor = bubbleColor, safeClick = safeClick
    )

    val showSplashScreen by AppConfig.showSplashScreen
    Spacer(Modifier.height(sizing.spacing(12.dp)))
    PreferenceSwitchCard(
        title = stringResource(R.string.appearance_splash_screen_title),
        desc = stringResource(R.string.appearance_splash_screen_desc),
        checked = showSplashScreen,
        onCheckedChange = { enabled ->
            safeClick("appearance_splash_screen") {
                AppConfig.setShowSplashScreen(prefs, enabled)
            }
        },
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi
    )

    // Le mode simplifié n'est plus ici : il change toute la navigation de l'app, il est donc
    // présenté en tête des réglages (cf. SimpleModeSettingsCard), au-dessus des sections.

    // Plus de carte « Mode de navigation » ici : le même réglage (nav_mode) se change déjà d'un
    // appui depuis l'en-tête des grands écrans et depuis le bouton de bas de page unique, exactement
    // comme le bouton de la barre du haut sur téléphone. Trois entrées pour un interrupteur, c'était
    // deux de trop.

    Spacer(Modifier.height(sizing.spacing(12.dp)))
    val navModeCardBg = if (useOneUi) bubbleColor else Color.Transparent
    Surface(
        onClick = { safeClick("nav_mode_sheet") { onNavModeClick() } },
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        border = border,
        color = navModeCardBg
    ) {
        Row(
            modifier = Modifier.padding(sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.settings_nav_mode_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold
                )
                val useSideNavLabel = LocalGeoTowerAdaptiveInfo.current.supportsSplitPane
                Text(
                    if (AppConfig.isBottomNavActive()) {
                        stringResource(
                            if (useSideNavLabel) R.string.settings_nav_mode_side_bar
                            else R.string.settings_nav_mode_bottom_bar
                        )
                    } else {
                        stringResource(R.string.settings_nav_mode_standard)
                    },
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Default.UnfoldMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (AppConfig.isBottomNavActive()) {
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        fr.geotower.ui.components.BottomNavOpacityCard(
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi
        )
    }

    // Style d'affichage plein écran / fractionné : uniquement sur grand écran réel — c'est le même
    // seuil qui décide de l'affichage lui-même, donc le réglage n'apparaît que là où il agit.
    if (AppConfig.isLargeScreenDimension(minOf(configuration.screenWidthDp, configuration.screenHeightDp))) {
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        val cardBg = if (useOneUi) bubbleColor else Color.Transparent
        Surface(onClick = { safeClick("display_styles_sheet") { showDisplayStylesSheet = true } }, modifier = Modifier.fillMaxWidth(), shape = shape, border = border, color = cardBg) {
            Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_display_style_title), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                    Text(if (isFullScreenStyle) stringResource(R.string.settings_display_fullscreen_title) else stringResource(R.string.settings_display_split_title), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Default.UnfoldMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (showDisplayStylesSheet) {
            val displayStylesScrollState = rememberScrollState()
            fr.geotower.ui.components.GeoTowerModalBottomSheet(
                onDismissRequest = { showDisplayStylesSheet = false },
                containerColor = sheetBgColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .settingsPopupFadingEdge(displayStylesScrollState)
                        .verticalScroll(displayStylesScrollState)
                        .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp))
                ) {
                    Text(
                        text = stringResource(R.string.settings_display_style_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = sizing.spacing(16.dp))
                    )

                    NavigationModeOption(
                        title = stringResource(R.string.settings_display_fullscreen_title),
                        desc = stringResource(R.string.settings_display_fullscreen_desc),
                        isSelected = isFullScreenStyle,
                        useOneUi = useOneUi,
                        onClick = {
                            prefs.edit().putInt(AppConfig.PREF_DISPLAY_STYLE, AppConfig.DISPLAY_STYLE_FULL_SCREEN).apply()
                            AppConfig.displayStyle.intValue = AppConfig.DISPLAY_STYLE_FULL_SCREEN
                            showDisplayStylesSheet = false
                        }
                    )

                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

                    NavigationModeOption(
                        title = stringResource(R.string.settings_display_split_title),
                        desc = stringResource(R.string.settings_display_split_desc),
                        isSelected = !isFullScreenStyle,
                        useOneUi = useOneUi,
                        onClick = {
                            prefs.edit().putInt(AppConfig.PREF_DISPLAY_STYLE, AppConfig.DISPLAY_STYLE_SPLIT).apply()
                            AppConfig.displayStyle.intValue = AppConfig.DISPLAY_STYLE_SPLIT
                            showDisplayStylesSheet = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SectionCartographie(
    map: Int, onMap: (Int) -> Unit, ign: Int, onIgn: (Int) -> Unit,
    shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, safeClick: SafeClick,
    offlineMapsModifier: Modifier = Modifier,
    viewportTop: Float = Float.NaN,
    viewportBottom: Float = Float.NaN,
    scrollValue: Int = 0,
    scrollMaxValue: Int = 0,
    targetMapFilename: String? = null,
    onTargetMapPositioned: (Float, Int) -> Unit = { _, _ -> }
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    SectionTitle(stringResource(R.string.settings_section_mapping))

    fr.geotower.ui.components.MappingOptionsBlock(
        mapProvider = map,
        onMapProviderChange = onMap,
        ignStyle = ign,
        onIgnStyleChange = onIgn,
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi,
        safeClick = safeClick
    )

    val mappingPrefs = LocalContext.current.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)

    if (AppConfig.supports3DMap.value) {
        // Style de la carte 3D (Bâtiments & Relief) - masqué si OpenGL ES 3.0 non supporté
        Spacer(Modifier.height(sizing.spacing(16.dp)))
        var map3dStyleId by remember {
            mutableIntStateOf(mappingPrefs.getInt("map_3d_style_id", -1))
        }
        val selected3d = if (map3dStyleId != -1) map3dStyleId else if (ign == 1) 1 else 0

        Text(
            text = stringResource(R.string.appstrings_map_3d_style_title),
            style = sizing.textStyle(MaterialTheme.typography.labelLarge),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(sizing.spacing(8.dp)))
        Column(verticalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp))) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsOptionCard(
                    label = stringResource(R.string.appstrings_map_3d_style_liberty),
                    icon = Icons.Default.WbSunny,
                    isSelected = selected3d == 0,
                    onClick = {
                        safeClick("mapping_3d_style_liberty") {
                            map3dStyleId = 0
                            mappingPrefs.edit().putInt("map_3d_style_id", 0).apply()
                            onIgn(0)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )
                SettingsOptionCard(
                    label = stringResource(R.string.appstrings_map_3d_style_dark),
                    icon = Icons.Default.NightsStay,
                    isSelected = selected3d == 1,
                    onClick = {
                        safeClick("mapping_3d_style_dark") {
                            map3dStyleId = 1
                            mappingPrefs.edit().putInt("map_3d_style_id", 1).apply()
                            onIgn(1)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(sizing.spacing(10.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsOptionCard(
                    label = stringResource(R.string.appstrings_map_3d_style_positron),
                    icon = Icons.Default.Public,
                    isSelected = selected3d == 2,
                    onClick = {
                        safeClick("mapping_3d_style_positron") {
                            map3dStyleId = 2
                            mappingPrefs.edit().putInt("map_3d_style_id", 2).apply()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )
                SettingsOptionCard(
                    label = stringResource(R.string.appstrings_map_3d_style_bright),
                    icon = Icons.Default.Layers,
                    isSelected = selected3d == 3,
                    onClick = {
                        safeClick("mapping_3d_style_bright") {
                            map3dStyleId = 3
                            mappingPrefs.edit().putInt("map_3d_style_id", 3).apply()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    useOneUi = useOneUi
                )
            }
        }
    }

    // Comportement du repère de position. Il vit ici plutôt que dans la personnalisation des pages,
    // qui ne parle que d'éléments à montrer ou masquer, alors que c'est un réglage de rendu.
    Spacer(Modifier.height(sizing.spacing(16.dp)))
    var smoothMapLocation by AppConfig.smoothMapLocation
    // Mode faible conso : le lissage est forcé OFF → on montre l'interrupteur éteint et grisé.
    PreferenceSwitchCard(
        title = stringResource(R.string.appstrings_map_smooth_location_option),
        desc = stringResource(R.string.appstrings_map_smooth_location_desc),
        checked = smoothMapLocation && !PowerProfile.isEco,
        onCheckedChange = {
            smoothMapLocation = it
            mappingPrefs.edit().putBoolean(AppConfig.PREF_SMOOTH_MAP_LOCATION, it).apply()
        },
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi,
        enabled = !PowerProfile.isEco
    )

    // Zoom du recentrage sur la position : même famille que le réglage ci-dessus (comment la carte
    // se comporte vis-à-vis de « moi »), donc juste en dessous.
    Spacer(Modifier.height(sizing.spacing(16.dp)))
    val mapLocationZoom by AppConfig.mapLocationZoom
    fr.geotower.ui.components.MapLocationZoomCard(
        zoomLevel = mapLocationZoom,
        onZoomLevelChange = { newZoom ->
            AppConfig.mapLocationZoom.intValue = newZoom
            mappingPrefs.edit().putInt(AppConfig.PREF_MAP_LOCATION_ZOOM, newZoom).apply()
        },
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi
    )

    // Densité de regroupement des antennes (clustering)
    Spacer(Modifier.height(sizing.spacing(16.dp)))
    fr.geotower.ui.components.MapClusterStrengthCard(
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi
    )

    // Les cartes hors ligne sont un fond de carte téléchargé : elles vivent ici, pas dans la
    // section base de données (qui parle des antennes ANFR).
    Spacer(Modifier.height(sizing.spacing(16.dp)))
    Box(modifier = offlineMapsModifier.fillMaxWidth()) {
        fr.geotower.ui.components.MapDownloadCard(
            useOneUi = useOneUi,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            viewportTop = viewportTop,
            viewportBottom = viewportBottom,
            scrollValue = scrollValue,
            scrollMaxValue = scrollMaxValue,
            targetMapFilename = targetMapFilename,
            onTargetMapPositioned = onTargetMapPositioned
        )
    }
}

@Composable
fun SectionPreferences(
    op: String, onOp: () -> Unit, lang: String, onLang: () -> Unit,
    onUnitSettings: () -> Unit,
    onTechOrderSettings: () -> Unit = {},
    onExternalLinks: () -> Unit,
    onSharePrefs: () -> Unit,
    shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, safeClick: SafeClick,
    onDefaultCountry: () -> Unit = {}
) {
    val featureFlags by RemoteFeatureFlags.config
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val context = LocalContext.current
    val defaultCountry by remember {
        fr.geotower.data.db.DatabaseCountryStore.getDefault(context)
        fr.geotower.data.db.DatabaseCountryStore.defaultCountryState
    }

    SectionTitle(stringResource(R.string.settings_section_preferences))

    fr.geotower.ui.components.DefaultCountryPreferenceCard(
        defaultCountry = defaultCountry,
        onClick = onDefaultCountry,
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi,
        safeClick = safeClick,
        clickId = "settings_default_country"
    )
    Spacer(Modifier.height(sizing.spacing(12.dp)))

    PreferenceOperatorCard(stringResource(R.string.settings_default_operator), op, onOp, shape, border, bubbleColor, useOneUi, safeClick)
    Spacer(Modifier.height(sizing.spacing(12.dp)))

    PreferenceLanguageCard(stringResource(R.string.settings_app_language), lang, onLang, shape, border, bubbleColor, useOneUi, safeClick)
    Spacer(Modifier.height(sizing.spacing(12.dp)))

    PreferenceActionCard(
        title = stringResource(R.string.settings_units_title),
        desc = stringResource(R.string.settings_units_desc),
        onClick = onUnitSettings,
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi,
        safeClick = safeClick,
        icon = Icons.Default.Straighten
    )
    Spacer(Modifier.height(sizing.spacing(12.dp)))

    PreferenceActionCard(
        title = stringResource(R.string.settings_tech_order_title),
        desc = stringResource(R.string.settings_tech_order_desc),
        onClick = onTechOrderSettings,
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi,
        safeClick = safeClick,
        icon = Icons.Default.FilterList
    )

    if (featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.EXTERNAL_LINKS_SETTINGS)) {
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        PreferenceActionCard(
            title = stringResource(R.string.settings_external_links_title),
            desc = stringResource(R.string.settings_external_links_desc),
            onClick = onExternalLinks,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Default.Language
        )
    }
    if (featureFlags.isMenuEnabled(RemoteFeatureFlags.Menus.SHARE_SETTINGS)) {
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        PreferenceActionCard(
            title = stringResource(R.string.settings_default_share_content_title),
            desc = stringResource(R.string.settings_default_share_content_desc),
            onClick = onSharePrefs,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Default.Share
        )
    }
}

/**
 * Tout ce qui vit hors de l'application : notifications de mise à jour de la base, notification
 * live et sa précision GPS, rafraîchissement du widget et activité en arrière-plan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionNotifications(
    op: String,
    shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, safeClick: SafeClick,
    onAddWidgetClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    val sizing = LocalGeoTowerUiStyle.current.sizing

    var widgetFrequency by remember {
        mutableIntStateOf(WidgetPrefs.syncFrequencyMinutes(prefs))
    }
    var liveLocationIntervalSeconds by remember {
        mutableIntStateOf(LiveTrackingPrefs.locationUpdateIntervalSeconds(prefs))
    }
    var liveLocationPriority by remember {
        mutableIntStateOf(LiveTrackingPrefs.locationPriority(prefs))
    }

    // Présence d'au moins un widget GeoTower posé : conditionne l'activation du curseur de fréquence
    // (réévaluée à chaque retour au premier plan, l'utilisateur pouvant ajouter/retirer un widget entre-temps).
    var hasWidgetInstalled by remember {
        mutableStateOf(fr.geotower.widget.WidgetUpdateScheduler.hasAnyWidget(context))
    }
    val widgetLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(widgetLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasWidgetInstalled = fr.geotower.widget.WidgetUpdateScheduler.hasAnyWidget(context)
            }
        }
        widgetLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { widgetLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Demande de POST_NOTIFICATIONS par un launcher et non par un cast de LocalContext en Activity :
    // GeoTowerLocaleProvider remplace LocalContext par un contexte localisé, le cast serait null et
    // la boîte de dialogue système ne s'ouvrirait jamais. Le réglage reste tel que choisi : sans la
    // permission l'app se contente de ne rien afficher.
    val notificationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    val requestNotificationPermission: () -> Unit = {
        if (!fr.geotower.utils.AppNotifications.hasPermission(context)) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    SectionTitle(stringResource(R.string.settings_section_background))

    // --- INTERRUPTEUR MAÎTRE DES NOTIFICATIONS ---
    // Séparé du suivi live : on peut recevoir toutes les notifications de l'app (base, mises à jour,
    // pannes, rapport PDF, envois de photos, cartes hors ligne) sans lancer le tracking GPS.
    val appNotifsEnabled by fr.geotower.utils.AppConfig.enableAppNotifications

    PreferenceSwitchCard(
        title = stringResource(R.string.appstrings_app_notifications_title),
        desc = stringResource(R.string.appstrings_app_notifications_desc),
        checked = appNotifsEnabled,
        onCheckedChange = { isChecked ->
            fr.geotower.utils.AppNotifications.setEnabled(context, isChecked)

            // Demande la permission sur Android 13+ si on active : c'est ce réglage qui porte
            // désormais l'autorisation de notifier, plus la notification live.
            if (isChecked) requestNotificationPermission()
        },
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi
    )
    Spacer(Modifier.height(sizing.spacing(12.dp)))

    // --- NOTIFICATIONS DE MISE À JOUR DE LA BASE ---
    // Sous-réglage : sans l'interrupteur maître, il ne pourrait rien afficher.
    val updateNotifsEnabled by fr.geotower.utils.AppConfig.enableUpdateNotifications

    if (appNotifsEnabled) {
        PreferenceSwitchCard(
            title = stringResource(R.string.appstrings_update_notif_setting_title),
            desc = stringResource(R.string.appstrings_update_notif_setting_desc),
            checked = updateNotifsEnabled,
            onCheckedChange = { isChecked ->
                fr.geotower.utils.AppConfig.enableUpdateNotifications.value = isChecked
                prefs.edit().putBoolean("enable_update_notifications", isChecked).apply()
                UpdateCheckScheduler.onNotificationsPreferenceChanged(context, isChecked)

                // Demande la permission sur Android 13+ si on active
                if (isChecked) requestNotificationPermission()
            },
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
    }

    // --- SUIVI LIVE (tracking seul) ---
    // Placé juste sous les interrupteurs de notifications : c'est le réglage le plus consulté de la
    // section, il ne doit pas se retrouver derrière le bloc « faible consommation ».
    // Ce réglage ne pilote que le service de suivi : les autres notifications de l'app dépendent de
    // l'interrupteur maître ci-dessus, et la permission POST_NOTIFICATIONS ne décide plus que de la
    // visibilité de la notification live — le suivi tourne sans elle.
    val liveTrackingEnabled by AppConfig.enableLiveTracking
    val isOperatorSelected = op != "Aucun"

    val startLiveTracking: () -> Unit = {
        if (LiveTrackingController.setEnabled(context, true) == LiveTrackingController.StartResult.Started &&
            LiveTrackingController.shouldOpenPromotedNotificationSettings(context)
        ) {
            LiveTrackingController.openPromotedNotificationSettings(context)
        }
    }
    // La permission est proposée pour que la notification live soit visible, puis le suivi démarre
    // dans tous les cas : refuser l'affichage n'est pas refuser le suivi.
    val liveTrackingPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { startLiveTracking() }

    fr.geotower.ui.components.LiveNotificationCard(
        title = stringResource(R.string.appstrings_live_notification_title),
        desc = if (isOperatorSelected) stringResource(R.string.appstrings_live_notification_desc) else stringResource(R.string.appstrings_live_notification_desc_nearest),
        checked = liveTrackingEnabled,
        onCheckedChange = { isChecked ->
            if (!isChecked) {
                LiveTrackingController.setEnabled(context, false)
            } else if (
                android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                LiveTrackingController.notificationPermissionMissing(context)
            ) {
                // Le suivi démarrera dans le callback du launcher, accord ou pas.
                liveTrackingPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else {
                startLiveTracking()
            }
        },
        enabled = true,
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi
    )

    if (liveTrackingEnabled) {
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        // Mode faible conso : le slider suit la valeur imposée par le niveau (grisé tant qu'il pilote).
        val intervalFloor = fr.geotower.utils.PowerProfile.liveIntervalFloorSeconds
        val intervalImposedByEco = intervalFloor > 0
        val effectiveInterval = if (intervalImposedByEco) maxOf(liveLocationIntervalSeconds, intervalFloor) else liveLocationIntervalSeconds
        fr.geotower.ui.components.CustomSliderCard(
            title = stringResource(R.string.appstrings_live_location_refresh_title),
            currentValue = effectiveInterval,
            enabled = !intervalImposedByEco,
            steps = LiveTrackingPrefs.LOCATION_UPDATE_INTERVAL_OPTIONS_SECONDS,
            labels = LiveTrackingPrefs.LOCATION_UPDATE_INTERVAL_OPTIONS_SECONDS.map { "$it s" },
            onValueChange = { newIntervalSeconds ->
                val normalizedIntervalSeconds =
                    LiveTrackingPrefs.normalizeLocationUpdateIntervalSeconds(newIntervalSeconds)
                liveLocationIntervalSeconds = normalizedIntervalSeconds
                prefs.edit()
                    .putInt(
                        LiveTrackingPrefs.LOCATION_UPDATE_INTERVAL_SECONDS,
                        normalizedIntervalSeconds
                    )
                    .apply()
                LiveTrackingController.refreshLocationSettings(context)
            },
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            footerText = stringResource(R.string.appstrings_live_location_refresh_footer)
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        val priorityLabels = listOf(
            stringResource(R.string.appstrings_live_location_accuracy_low),
            stringResource(R.string.appstrings_live_location_accuracy_balanced),
            stringResource(R.string.appstrings_live_location_accuracy_high)
        )
        // Mode faible conso : impose au moins BALANCED → le slider se cale dessus (grisé), sauf réglage plus économe.
        val priorityImposedByEco = fr.geotower.utils.PowerProfile.gpsBalanced
        val effectivePriority = if (priorityImposedByEco) maxOf(liveLocationPriority, LiveTrackingPrefs.PRIORITY_BALANCED_POWER_ACCURACY) else liveLocationPriority
        fr.geotower.ui.components.CustomSliderCard(
            title = stringResource(R.string.appstrings_live_location_accuracy_title),
            currentValue = effectivePriority,
            enabled = !priorityImposedByEco,
            steps = LiveTrackingPrefs.LOCATION_PRIORITY_OPTIONS,
            labels = priorityLabels,
            onValueChange = { newPriority ->
                val normalizedPriority =
                    LiveTrackingPrefs.normalizeLocationPriority(newPriority)
                liveLocationPriority = normalizedPriority
                prefs.edit()
                    .putInt(LiveTrackingPrefs.LOCATION_PRIORITY, normalizedPriority)
                    .apply()
                LiveTrackingController.refreshLocationSettings(context)
            },
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            footerText = stringResource(R.string.appstrings_live_location_accuracy_footer)
        )
    }
    Spacer(Modifier.height(sizing.spacing(12.dp)))

    // --- CURSEUR PARTAGÉ (Nettoyé des < 30 min) ---
    fr.geotower.ui.components.CustomSliderCard(
        title = stringResource(R.string.appstrings_widget_refresh_title),
        currentValue = widgetFrequency,
        steps = listOf(30, 45, 60, 120, 240, 480, 720, 1440),
        labels = listOf("30 min", "45 min", "1 h", "2 h", "4 h", "8 h", "12 h", "24 h"),
        onValueChange = { newFreq ->
            if (!hasWidgetInstalled) return@CustomSliderCard
            widgetFrequency = newFreq
            prefs.edit().putInt(WidgetPrefs.SYNC_FREQUENCY_MINUTES, newFreq).apply()

            // Mettre à jour le WorkManager instantanément avec la nouvelle fréquence
            WidgetUpdateScheduler.schedulePeriodicUpdate(context, newFreq)
        },
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi,
        enabled = hasWidgetInstalled,
        footerText = if (hasWidgetInstalled) {
            stringResource(R.string.appstrings_widget_refresh_warning)
        } else {
            stringResource(R.string.appstrings_widget_refresh_disabled_no_widget)
        }
    )

    // Bouton « Ajouter un widget » : visible uniquement quand aucun widget n'est posé
    // et que le launcher sait épingler (One UI, etc.). Il déclenche la boîte de dialogue système.
    val canPinWidget = remember { fr.geotower.widget.WidgetUpdateScheduler.canPinWidget(context) }
    if (!hasWidgetInstalled && canPinWidget) {
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        PreferenceActionCard(
            title = stringResource(R.string.appstrings_widget_add_button_title),
            desc = stringResource(R.string.appstrings_widget_add_button_desc),
            onClick = onAddWidgetClick,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Default.Add
        )
    }
}

/** Format de widget proposé à l'épinglage : libellé, taille et receiver cible. */
private data class WidgetFormatOption(
    val labelRes: Int,
    val sizeRes: Int,
    val receiver: Class<*>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetFormatPickerSheet(
    useOneUi: Boolean,
    onPick: (Class<*>) -> Unit,
    onDismiss: () -> Unit
) {
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val sizing = LocalGeoTowerUiStyle.current.sizing

    val formats = listOf(
        WidgetFormatOption(R.string.antenna_widget_label, R.string.appstrings_widget_size_compact, fr.geotower.widget.AntennaWidgetReceiver::class.java),
        WidgetFormatOption(R.string.antenna_widget_label, R.string.appstrings_widget_size_medium, fr.geotower.widget.AntennaWidgetMediumReceiver::class.java),
        WidgetFormatOption(R.string.antenna_widget_label, R.string.appstrings_widget_size_large, fr.geotower.widget.AntennaWidgetLargeReceiver::class.java),
        WidgetFormatOption(R.string.antenna_map_widget_label, R.string.appstrings_widget_size_medium, fr.geotower.widget.AntennaMapWidgetReceiver::class.java)
    )

    fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = onDismiss, containerColor = sheetBgColor) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp))
        ) {
            Text(
                text = stringResource(R.string.appstrings_widget_add_button_title),
                style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = sizing.spacing(16.dp))
            )
            formats.forEachIndexed { index, format ->
                if (index > 0) Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                val cardBg = if (useOneUi) MaterialTheme.colorScheme.surface else Color.Transparent
                val cardBorder = if (useOneUi) null else BorderStroke(sizing.component(1.dp), MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Surface(
                    onClick = { onPick(format.receiver) },
                    shape = if (useOneUi) RoundedCornerShape(sizing.component(22.dp)) else RoundedCornerShape(sizing.component(12.dp)),
                    border = cardBorder,
                    color = cardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(format.labelRes), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                            Text(stringResource(format.sizeRes), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                        Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(sizing.component(22.dp)))
                    }
                }
            }
        }
    }
}

@Composable
private fun LowPowerSettingsCard(
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val lowPowerLevel by AppConfig.lowPowerLevel
    val lowPowerFollowSystem by AppConfig.lowPowerFollowSystem
    // Le niveau effectif inclut l'économie d'énergie Android si l'utilisateur a choisi de la suivre.
    val effectiveLowPowerLevel = PowerProfile.level

    fun applyLowPowerLevel(newLevel: Int) {
        AppConfig.lowPowerLevel.intValue = newLevel
        prefs.edit().putInt(AppConfig.PREF_LOW_POWER_LEVEL, newLevel).apply()
        LiveTrackingController.refreshLocationSettings(context)
    }

    Surface(
        shape = shape,
        border = border,
        color = if (useOneUi) bubbleColor else Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(sizing.spacing(16.dp))) {
            Text(
                stringResource(R.string.appstrings_low_power_title),
                style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.Bold
            )
            Text(
                stringResource(R.string.appstrings_low_power_desc),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
            NavigationModeOption(
                title = stringResource(R.string.appstrings_low_power_level_normal),
                desc = stringResource(R.string.appstrings_low_power_level_normal_desc),
                isSelected = effectiveLowPowerLevel == PowerProfile.LEVEL_NORMAL,
                useOneUi = useOneUi,
                onClick = { applyLowPowerLevel(PowerProfile.LEVEL_NORMAL) }
            )
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            NavigationModeOption(
                title = stringResource(R.string.appstrings_low_power_level_eco),
                desc = stringResource(R.string.appstrings_low_power_level_eco_desc),
                isSelected = effectiveLowPowerLevel == PowerProfile.LEVEL_ECO,
                useOneUi = useOneUi,
                onClick = { applyLowPowerLevel(PowerProfile.LEVEL_ECO) }
            )
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            NavigationModeOption(
                title = stringResource(R.string.appstrings_low_power_level_ecoplus),
                desc = stringResource(R.string.appstrings_low_power_level_ecoplus_desc),
                isSelected = effectiveLowPowerLevel == PowerProfile.LEVEL_ECO_PLUS,
                useOneUi = useOneUi,
                onClick = { applyLowPowerLevel(PowerProfile.LEVEL_ECO_PLUS) }
            )
            if (effectiveLowPowerLevel > lowPowerLevel) {
                Spacer(Modifier.height(sizing.spacing(8.dp)))
                Text(
                    stringResource(R.string.appstrings_low_power_forced_by_system),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
    Spacer(Modifier.height(sizing.spacing(12.dp)))

    PreferenceSwitchCard(
        title = stringResource(R.string.appstrings_low_power_follow_system_title),
        desc = stringResource(R.string.appstrings_low_power_follow_system_desc),
        checked = lowPowerFollowSystem,
        onCheckedChange = { isChecked ->
            AppConfig.lowPowerFollowSystem.value = isChecked
            prefs.edit().putBoolean(AppConfig.PREF_LOW_POWER_FOLLOW_SYSTEM, isChecked).apply()
            LiveTrackingController.refreshLocationSettings(context)
        },
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi
    )
}

@Composable
fun SectionSysteme(
    ctx: Context,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick,
    onOpenDiagnostic: () -> Unit = {},
    onOpenNetworkLog: () -> Unit = {},
    initialOpenDisclosure: Boolean = false,
    initialOpenGarminDialog: Boolean = false,
    openDisclosure: Boolean = false,
    onDisclosureDismissed: () -> Unit = {},
    onDisclosureAccepted: () -> Unit = {},
    onBgLocationGranted: () -> Unit = {}
) {
    SectionTitle(stringResource(R.string.settings_section_system));
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    Surface(onClick = { safeClick("system_app_details_settings") { runCatching { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = Uri.fromParts("package", ctx.packageName, null); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }) } } }, shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(sizing.component(24.dp)))
            Spacer(Modifier.width(sizing.spacing(16.dp)))
            Column {
                Text(stringResource(R.string.appstrings_manage_permissions), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.appstrings_permissions_desc), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    Spacer(Modifier.height(sizing.spacing(12.dp)))

    // --- AUTORISATION DE POSITION EN ARRIÈRE-PLAN ---
    // Même sujet que « Gérer les permissions » juste au-dessus : la carte n'apparaît que si
    // l'autorisation manque encore, et disparaît en douceur dès qu'elle est accordée.
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        val prefs = ctx.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)

        // L'état qui permet à l'interface de se mettre à jour toute seule
        var isBgLocationGranted by remember {
            mutableStateOf(
                androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.ACCESS_BACKGROUND_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
            )
        }

        val bgLocationLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
            onResult = { isGranted ->
                isBgLocationGranted = isGranted
                if (isGranted) {
                    onBgLocationGranted()
                }
            }
        )
        val backgroundPermissionLabel = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            runCatching { ctx.packageManager.backgroundPermissionOptionLabel.toString() }.getOrNull()
        } else {
            null
        }

        // Divulgation « bien visible » exigée par Google Play : elle doit précéder TOUTE demande de
        // localisation en arrière-plan, et n'être franchie que par une action explicite. La carte
        // ne déclenche donc plus la demande directement, elle ouvre ce dialogue.
        var showBgDisclosure by remember { mutableStateOf(initialOpenDisclosure || openDisclosure) }
        LaunchedEffect(openDisclosure) {
            if (openDisclosure) showBgDisclosure = true
        }

        fun requestBackgroundLocation() {
            // Trouver la VRAIE activité (on déballe le contexte de Compose pour réparer
            // le bug de redirection).
            var currentContext: Context = ctx
            while (currentContext is android.content.ContextWrapper && currentContext !is android.app.Activity) {
                currentContext = currentContext.baseContext
            }
            val activity = currentContext as? android.app.Activity
            val hasFineLocation = androidx.core.content.ContextCompat.checkSelfPermission(
                ctx,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val hasCoarseLocation = androidx.core.content.ContextCompat.checkSelfPermission(
                ctx,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            if (!hasFineLocation && !hasCoarseLocation) {
                activity?.requestPermissions(
                    arrayOf(
                        android.Manifest.permission.ACCESS_FINE_LOCATION,
                        android.Manifest.permission.ACCESS_COARSE_LOCATION
                    ),
                    1005
                )
                return
            }

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", ctx.packageName, null)
                    // FLAG_ACTIVITY_NEW_TASK : LocalContext est le contexte localisé (LocaleProvider),
                    // pas une Activity → sans ce flag, l'ouverture des réglages échoue silencieusement sur OnePlus.
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { ctx.startActivity(intent) }
                return
            }

            // Analyser l'état de la permission
            val shouldShowRationale = activity?.shouldShowRequestPermissionRationale(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION) ?: false
            val alreadyAsked = prefs.getBoolean("bg_loc_asked", false)

            // Si on a déjà demandé, que l'OS refuse d'afficher l'alerte, ET qu'on a bien trouvé l'activité
            if (alreadyAsked && !shouldShowRationale && activity != null) {
                // Plan B : le blocage est total (« Ne plus demander » coché), on ouvre les paramètres globaux
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", ctx.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) // idem : contexte localisé sans Activity
                }
                ctx.startActivity(intent)
            } else {
                // Plan A : ouvre le sous-menu « Position » d'Android
                prefs.edit().putBoolean("bg_loc_asked", true).apply()
                bgLocationLauncher.launch(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            }
        }

        if (showBgDisclosure) {
            fr.geotower.ui.components.GeoTowerAlertDialog(
                onDismissRequest = {
                    showBgDisclosure = false
                    onDisclosureDismissed()
                },
                properties = androidx.compose.ui.window.DialogProperties(dismissOnClickOutside = false),
                icon = { Icon(Icons.Default.Place, contentDescription = null) },
                title = { Text(stringResource(R.string.bg_location_disclosure_title)) },
                text = {
                    Text(
                        buildString {
                            append(stringResource(R.string.bg_location_disclosure_body))
                            if (!backgroundPermissionLabel.isNullOrBlank()) {
                                append("\n\n")
                                append(
                                    stringResource(
                                        R.string.bg_location_disclosure_option,
                                        backgroundPermissionLabel
                                    )
                                )
                            }
                        }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showBgDisclosure = false
                        onDisclosureAccepted()
                        requestBackgroundLocation()
                    }) { Text(stringResource(R.string.bg_location_disclosure_accept)) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showBgDisclosure = false
                        onDisclosureDismissed()
                    }) {
                        Text(stringResource(R.string.bg_location_disclosure_deny))
                    }
                }
            )
        }

        // On écoute le retour sur l'application pour revérifier la permission instantanément
        val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    val wasGranted = isBgLocationGranted
                    isBgLocationGranted = androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.ACCESS_BACKGROUND_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (!wasGranted && isBgLocationGranted) {
                        onBgLocationGranted()
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = !isBgLocationGranted,
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically()
        ) {
            Column {
                val errorContainerColor = MaterialTheme.colorScheme.errorContainer
                val onErrorContainerColor = MaterialTheme.colorScheme.onErrorContainer
                PreferenceActionCard(
                    title = stringResource(R.string.appstrings_bg_location_perm_title),
                    desc = buildString {
                        append(stringResource(R.string.appstrings_bg_location_perm_desc))
                        if (!backgroundPermissionLabel.isNullOrBlank()) {
                            append('\n')
                            append(stringResource(R.string.appstrings_bg_location_perm_option_hint, backgroundPermissionLabel))
                        }
                    },
                    // La divulgation passe d'abord : c'est elle qui déclenche la demande système.
                    onClick = { showBgDisclosure = true },
                    shape = shape,
                    border = border,
                    bubbleColor = errorContainerColor,
                    containerColor = errorContainerColor,
                    contentColor = onErrorContainerColor,
                    useOneUi = useOneUi,
                    safeClick = safeClick,
                    icon = Icons.Default.Place
                )
                Spacer(Modifier.height(sizing.spacing(12.dp)))
            }
        }
    }

    Spacer(Modifier.height(sizing.spacing(12.dp)))
    LowPowerSettingsCard(shape, border, bubbleColor, useOneUi)

    Spacer(Modifier.height(sizing.spacing(12.dp)))

    var networkLogRetentionDays by remember {
        mutableIntStateOf(fr.geotower.data.netlog.NetworkLogStore.getRetentionDays(ctx))
    }

    fr.geotower.ui.components.CustomSliderCard(
        title = stringResource(R.string.network_log_retention_title),
        currentValue = networkLogRetentionDays,
        steps = fr.geotower.data.netlog.NetworkLogStore.RETENTION_OPTIONS_DAYS,
        labels = listOf(
            stringResource(R.string.network_log_duration_1_day),
            stringResource(R.string.network_log_duration_7_days),
            stringResource(R.string.network_log_duration_15_days),
            stringResource(R.string.network_log_duration_30_days),
            stringResource(R.string.network_log_duration_3_months),
            stringResource(R.string.network_log_duration_6_months),
            stringResource(R.string.network_log_duration_12_months),
            stringResource(R.string.network_log_duration_always)
        ),
        onValueChange = { newDays ->
            networkLogRetentionDays = newDays
            fr.geotower.data.netlog.NetworkLogStore.setRetentionDays(ctx, newDays)
        },
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi,
        footerText = stringResource(R.string.network_log_retention_footer)
    )

    Spacer(Modifier.height(sizing.spacing(12.dp)))

    Surface(
        onClick = { safeClick("system_network_log") { onOpenNetworkLog() } },
        shape = shape,
        border = border,
        color = cardBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(sizing.component(24.dp)))
            Spacer(Modifier.width(sizing.spacing(16.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.network_log_title), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.network_log_desc), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    Spacer(Modifier.height(sizing.spacing(12.dp)))

    Surface(
        onClick = { safeClick("system_diagnostic") { onOpenDiagnostic() } },
        shape = shape,
        border = border,
        color = cardBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(sizing.component(24.dp)))
            Spacer(Modifier.width(sizing.spacing(16.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.appstrings_diagnostic_title), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.appstrings_diagnostic_desc), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    Spacer(Modifier.height(sizing.spacing(12.dp)))

    GarminSettingsCard(
        shape = shape,
        border = border,
        bubbleColor = bubbleColor,
        useOneUi = useOneUi,
        initialOpenDialog = initialOpenGarminDialog
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SectionDatabase(
    shape: Shape,
    bubbleColor: Color,
    useOneUi: Boolean,
    repository: AnfrRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context,
    modifier: Modifier = Modifier,
    onLocalMode: () -> Unit = {},
    onOpenDatabaseViewer: () -> Unit = {},
    safeClick: SafeClick,
    databaseCardModifiers: Map<String, Modifier> = emptyMap(),
    refreshState: DatabaseRefreshState? = null,
    showRefreshButton: Boolean = false
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val uriHandler = LocalUriHandler.current
    fun cardAnchor(anchor: String): Modifier = databaseCardModifiers[anchor] ?: Modifier

    // On génère la bordure si on n'est pas en OneUI
    val border = if (useOneUi) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

    // --- Ce que le cran de traitement local rend possible ici ---
    // Mêmes prédicats que le réseau et que le tuto : la base est générée sur l'appareil
    // (téléchargements mobile/radio sans objet), et le cran maximal coupe la base eNB/gNB pour
    // tout le monde. Voir [AppConfig.blockServerDatabase].
    val generatesInstead = AppConfig.dbForcedLocal()
    val serverDataCutOff = AppConfig.blockCommunityAndUpdates()
    val buildEligibility = remember { LocalBuildCapability.evaluate(context) }
    // Dès qu'un cran génère la base sur un appareil qui en est capable, les deux cartes partent —
    // installées ou non. Le téléchargement y est bloqué (cf. AppConfig.dbForcedLocal) : ce qu'elles
    // montraient encore, c'était la base du serveur et un bouton mort, alors que la mise à jour se
    // joue désormais sur la carte de génération locale, juste en dessous.
    // Elles gardaient auparavant leur place tant qu'une base était installée, pour l'inventaire
    // (version, date, nombre de lignes) et surtout pour leur bouton Supprimer. Rien n'est effacé
    // au passage : le fichier reste sur l'appareil, et sa carte — donc son bouton Supprimer —
    // revient dès qu'on choisit une autre provenance, ce que dit le texte sous la liste.
    // Un appareil INÉLIGIBLE à la génération garde mobile + radio à TOUS les crans, cran maximal
    // compris : `generatesInstead` y est faux parce que ses bases continuent d'être téléchargées
    // (cf. AppConfig.blockServerDatabase), et une carte qui télécharge encore n'a aucune raison de
    // disparaître.
    val showMobileCard = !generatesInstead
    val showRadioCard = !generatesInstead
    val showEnbCard = !serverDataCutOff
    val featureFlags by RemoteFeatureFlags.config
    val sectionRefreshKey = refreshState?.refreshKey ?: 0
    val workManager = remember(context) { androidx.work.WorkManager.getInstance(context) }
    val bulkWorkInfos by workManager
        .getWorkInfosForUniqueWorkFlow(DatabaseBulkUpdate.UNIQUE_WORK_NAME)
        .collectAsState(initial = emptyList())
    val taggedDbDownloadWorkInfos by workManager
        .getWorkInfosByTagFlow(DownloadNotificationCenter.DATABASE_DOWNLOADS_WORK_TAG)
        .collectAsState(initial = emptyList())
    val allDbDownloadWorkInfos = remember(bulkWorkInfos, taggedDbDownloadWorkInfos) {
        (bulkWorkInfos + taggedDbDownloadWorkInfos).distinctBy { it.id }
    }
    val isBulkUpdateRunning = bulkWorkInfos.any { workInfo -> !workInfo.state.isFinished }
    val isAnyDownloadRunning = allDbDownloadWorkInfos.any { workInfo -> !workInfo.state.isFinished }
    var isCheckingBulkUpdates by remember { mutableStateOf(false) }
    var queuedBulkUpdateTargets by remember {
        mutableStateOf<List<DatabaseBulkUpdate.TargetAction>>(emptyList())
    }
    var allDatabasesUpToDate by remember { mutableStateOf<Boolean?>(null) }
    var hasMissingDatabases by remember { mutableStateOf(false) }
    var hasDatabaseUpdates by remember { mutableStateOf(false) }
    var bulkUpdateCheckRequest by remember { mutableIntStateOf(0) }
    var hadRunningBulkUpdate by remember { mutableStateOf(isAnyDownloadRunning) }

    suspend fun applyBulkCheckResult(result: DatabaseBulkUpdate.AvailableUpdatesResult) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
            allDatabasesUpToDate = result.isComplete && result.targets.isEmpty()
            hasMissingDatabases = result.hasMissingDatabases
            hasDatabaseUpdates = result.hasDatabaseUpdates
            queuedBulkUpdateTargets = result.targetActions
        }
    }

    suspend fun checkBulkUpdates() {
        isCheckingBulkUpdates = true
        allDatabasesUpToDate = null
        val result = DatabaseBulkUpdate.checkAvailableUpdates(context, workManager) { partialResult ->
            applyBulkCheckResult(partialResult)
        }
        applyBulkCheckResult(result)
        isCheckingBulkUpdates = false
    }

    fun workTagFor(target: DatabaseBulkUpdate.Target): String = when (target) {
        DatabaseBulkUpdate.Target.MOBILE -> DatabaseDownloadWorker.WORK_TAG
        DatabaseBulkUpdate.Target.RADIO -> RadioDatabaseDownloadWorker.WORK_TAG
        DatabaseBulkUpdate.Target.ENB -> EnbDatabaseDownloadWorker.WORK_TAG
    }

    @Composable
    fun labelFor(target: DatabaseBulkUpdate.Target): String = when (target) {
        DatabaseBulkUpdate.Target.MOBILE -> stringResource(R.string.notification_history_type_db_mobile)
        DatabaseBulkUpdate.Target.RADIO -> stringResource(R.string.notification_history_type_db_radio)
        DatabaseBulkUpdate.Target.ENB -> stringResource(R.string.notification_history_type_db_enb)
    }

    // Une réouverture de la page doit aussi retrouver les bases d'une file créée avant la
    // navigation : les WorkInfo restent la source de vérité tant que le travail n'est pas terminé.
    // Cela inclut aussi les téléchargements démarrés depuis une carte individuelle.
    val activeBulkUpdateTargets = listOf(
        DatabaseBulkUpdate.Target.MOBILE,
        DatabaseBulkUpdate.Target.RADIO,
        DatabaseBulkUpdate.Target.ENB
    ).mapNotNull { target ->
        allDbDownloadWorkInfos.firstOrNull { workInfo ->
            workTagFor(target) in workInfo.tags && workInfo.state == androidx.work.WorkInfo.State.RUNNING
        } ?: allDbDownloadWorkInfos.firstOrNull { workInfo ->
            workTagFor(target) in workInfo.tags && !workInfo.state.isFinished
        }
    }.map { workInfo ->
        val target = when {
            workTagFor(DatabaseBulkUpdate.Target.MOBILE) in workInfo.tags -> DatabaseBulkUpdate.Target.MOBILE
            workTagFor(DatabaseBulkUpdate.Target.RADIO) in workInfo.tags -> DatabaseBulkUpdate.Target.RADIO
            else -> DatabaseBulkUpdate.Target.ENB
        }
        val action = if (DatabaseBulkUpdate.actionTag(DatabaseBulkUpdate.Action.DOWNLOAD) in workInfo.tags) {
            DatabaseBulkUpdate.Action.DOWNLOAD
        } else if (DatabaseBulkUpdate.actionTag(DatabaseBulkUpdate.Action.UPDATE) in workInfo.tags) {
            DatabaseBulkUpdate.Action.UPDATE
        } else {
            val isInstalled = when (target) {
                DatabaseBulkUpdate.Target.MOBILE ->
                    fr.geotower.data.db.GeoTowerDatabaseValidator.getInstalledDatabaseVersion(context) != null
                DatabaseBulkUpdate.Target.RADIO ->
                    fr.geotower.data.db.RadioDatabaseValidator.getInstalledDatabaseVersion(context) != null
                DatabaseBulkUpdate.Target.ENB ->
                    fr.geotower.data.db.EnbDatabaseValidator.getInstalledDatabaseVersion(context) != null
            }
            if (isInstalled) DatabaseBulkUpdate.Action.UPDATE else DatabaseBulkUpdate.Action.DOWNLOAD
        }
        DatabaseBulkUpdate.TargetAction(target, action)
    }
    val displayedBulkUpdateTargets = (queuedBulkUpdateTargets + activeBulkUpdateTargets)
        .distinctBy { targetAction -> targetAction.target }

    val updateAllButtonBusy = isCheckingBulkUpdates || isAnyDownloadRunning
    // Les cartes individuelles vérifient chacune leur propre version distante. Elles doivent
    // rester actionnables pendant que la vérification groupée termine, sinon une base déjà
    // identifiée par sa carte resterait inutilement bloquée.
    val disableIndividualDownloads = isBulkUpdateRunning
    val updateAllButtonContainerTarget = when {
        isAnyDownloadRunning -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        allDatabasesUpToDate == true -> MaterialTheme.colorScheme.surfaceVariant
        updateAllButtonBusy -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.primary
    }
    val updateAllButtonContentTarget = when {
        isAnyDownloadRunning -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        allDatabasesUpToDate == true -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        updateAllButtonBusy -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        else -> MaterialTheme.colorScheme.onPrimary
    }
    val updateAllButtonContainerColor by animateColorAsState(
        targetValue = updateAllButtonContainerTarget,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>(),
        label = "database-update-all-container"
    )
    val updateAllButtonContentColor by animateColorAsState(
        targetValue = updateAllButtonContentTarget,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>(),
        label = "database-update-all-content"
    )

    // Vérification initiale à l'ouverture de la page, puis à chaque actualisation de la section.
    // Un résultat incomplet (réseau indisponible ou manifeste invalide) ne doit pas être présenté
    // comme « tout est à jour » : le bouton reste alors disponible pour permettre un nouvel essai.
    LaunchedEffect(sectionRefreshKey, featureFlags, showMobileCard, showRadioCard, showEnbCard, bulkUpdateCheckRequest) {
        if (sectionRefreshKey > 0) {
            fr.geotower.data.api.DownloadManifestRepository.clearCache()
        }
        if (!showMobileCard && !showRadioCard && !showEnbCard) {
            allDatabasesUpToDate = null
            return@LaunchedEffect
        }
        if (isBulkUpdateRunning || isAnyDownloadRunning) {
            allDatabasesUpToDate = null
            return@LaunchedEffect
        }

        checkBulkUpdates()
    }

    // Une file créée pendant la vérification ou un téléchargement individuel ne l'interrompt pas.
    // Quand il se termine, on relance une vérification pour refléter les versions effectivement installées.
    LaunchedEffect(isAnyDownloadRunning) {
        if (isAnyDownloadRunning) {
            hadRunningBulkUpdate = true
        } else if (hadRunningBulkUpdate) {
            hadRunningBulkUpdate = false
            bulkUpdateCheckRequest++
        }
    }

    // 🚀 LA CARTE DE LA BASE DE DONNÉES (Existante)
    Column(modifier = modifier.fillMaxWidth()) {
        // Page unique : la section n'est pas en haut du défilement, le tirage vers le bas ne peut
        // pas la viser — d'où le bouton posé sur son titre. Quand la section occupe la page à elle
        // seule, c'est le tirage Material qui prend le relais (voir SettingsScreen).
        if (showRefreshButton && refreshState != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_section_database),
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                DatabaseSectionRefreshButton(state = refreshState, onSafeClick = safeClick)
            }
        } else {
            SectionTitle(stringResource(R.string.settings_section_database))
        }

        PreferenceActionCard(
            title = stringResource(R.string.database_viewer_title),
            desc = stringResource(R.string.database_viewer_desc),
            onClick = onOpenDatabaseViewer,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Outlined.Storage,
        )

        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

        // Le serveur sélectionné détermine la provenance des données téléchargées et peut
        // basculer entre le serveur principal et son miroir : il appartient donc à cette section,
        // pas aux réglages Android.
        val apiServerMode = ApiEndpoints.mode.value
        val apiServerActive = ApiEndpoints.activeServer.value
        var showApiServerDialog by remember { mutableStateOf(false) }
        var showApiServerPingDialog by remember { mutableStateOf(false) }
        Surface(
            onClick = { safeClick("data_api_server") { showApiServerDialog = true } },
            shape = shape,
            border = border,
            color = if (useOneUi) bubbleColor else Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(sizing.spacing(16.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Dns,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(sizing.component(24.dp))
                )
                Spacer(Modifier.width(sizing.spacing(16.dp)))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.appstrings_diagnostic_api_dialog_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.settings_api_server_desc),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${stringResource(apiServerModeLabelRes(apiServerMode))} · ${apiServerActive.host}",
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                FilledTonalButton(
                    onClick = { safeClick("data_api_server_ping") { showApiServerPingDialog = true } },
                    shape = RoundedCornerShape(sizing.component(10.dp)),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = sizing.spacing(12.dp),
                        vertical = sizing.spacing(6.dp)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.NetworkCheck,
                        contentDescription = null,
                        modifier = Modifier.size(sizing.component(16.dp))
                    )
                    Spacer(modifier = Modifier.width(sizing.spacing(4.dp)))
                    Text(
                        text = stringResource(R.string.appstrings_diagnostic_action_ping_api_server),
                        style = sizing.textStyle(MaterialTheme.typography.labelMedium)
                    )
                }
            }
        }

        if (showApiServerDialog) {
            ApiServerModeDialog(
                currentMode = apiServerMode,
                onDismiss = { showApiServerDialog = false },
                onSelect = { selectedMode ->
                    showApiServerDialog = false
                    applyApiServerMode(context, scope, selectedMode)
                }
            )
        }

        if (showApiServerPingDialog) {
            ApiServerPingDialog(
                initialServer = apiServerActive,
                onDismiss = { showApiServerPingDialog = false }
            )
        }

        Spacer(Modifier.height(sizing.spacing(12.dp)))

        // Provenance des données : un SEUL écran décide d'où viennent la base ET les sites en panne
        // (le niveau de traitement local). Il ouvre la section parce qu'il commande tout ce qui
        // suit : selon le niveau choisi, des cartes de téléchargement disparaissent ou sont
        // remplacées par la génération sur l'appareil. En bas de section, ce choix se lisait comme
        // une option annexe, découverte après avoir cherché en vain la carte qu'il avait masquée.
        PreferenceActionCard(
            title = stringResource(R.string.local_mode_settings_title),
            desc = stringResource(R.string.local_mode_settings_desc),
            onClick = onLocalMode,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick
        )

        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

        val appUpdateAnchor = databaseCardModifiers[ANCHOR_DB_APP_UPDATE]
            ?: databaseCardModifiers[ANCHOR_DB_APP_UPDATE_ALT]
            ?: Modifier
        Box(modifier = appUpdateAnchor.fillMaxWidth()) {
            PreferenceActionCard(
                title = stringResource(R.string.appstrings_about_download_app_title),
                desc = stringResource(R.string.appstrings_about_download_app_desc),
                onClick = { AppDistribution.openUpdateLink(context, uriHandler) },
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi,
                safeClick = safeClick,
                icon = Icons.Outlined.Download
            )
        }

        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

        // Un seul appui cherche les versions distantes puis enfile uniquement les bases réellement
        // en retard. La chaine est sequentielle : pas de concurrence entre les gros fichiers.
        if (showMobileCard || showRadioCard || showEnbCard) {
            Surface(
                shape = shape,
                border = border,
                color = if (useOneUi) bubbleColor else Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
                    Text(
                        text = stringResource(R.string.database_update_all_title),
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(sizing.spacing(4.dp)))
                    Text(
                        text = stringResource(R.string.database_update_all_desc),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                    Button(
                        onClick = {
                            safeClick("database_update_all") {
                                val detectedTargets = queuedBulkUpdateTargets
                                if (detectedTargets.isNotEmpty()) {
                                    DatabaseBulkUpdate.enqueueDetailed(workManager, detectedTargets)
                                } else {
                                    queuedBulkUpdateTargets = emptyList()
                                    scope.launch {
                                        fr.geotower.data.api.DownloadManifestRepository.clearCache()
                                        checkBulkUpdates()
                                    }
                                }
                            }
                        },
                        enabled = !isAnyDownloadRunning && allDatabasesUpToDate != true &&
                            (!isCheckingBulkUpdates || queuedBulkUpdateTargets.isNotEmpty()),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = sizing.component(50.dp)),
                        shape = RoundedCornerShape(sizing.component(12.dp)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = updateAllButtonContainerColor,
                            contentColor = updateAllButtonContentColor,
                            disabledContainerColor = updateAllButtonContainerColor,
                            disabledContentColor = updateAllButtonContentColor
                        )
                    ) {
                        if (isAnyDownloadRunning || (isCheckingBulkUpdates && queuedBulkUpdateTargets.isEmpty())) {
                            CircularWavyProgressIndicator(
                                modifier = Modifier.size(sizing.component(20.dp)),
                                color = updateAllButtonContentColor
                            )
                        } else {
                            Icon(
                                imageVector = if (allDatabasesUpToDate == true) Icons.Default.CheckCircle else Icons.Default.CloudDownload,
                                contentDescription = null
                            )
                        }
                        Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                        Text(
                            text = when {
                                isAnyDownloadRunning -> stringResource(R.string.database_update_all_running)
                                allDatabasesUpToDate == true -> stringResource(R.string.database_update_all_none)
                                hasMissingDatabases && hasDatabaseUpdates ->
                                    stringResource(R.string.database_download_and_update_all_action)
                                hasMissingDatabases -> stringResource(R.string.database_download_all_action)
                                isCheckingBulkUpdates && queuedBulkUpdateTargets.isEmpty() ->
                                    stringResource(R.string.database_update_all_checking)
                                else -> stringResource(R.string.database_update_all_action)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isCheckingBulkUpdates || isAnyDownloadRunning) {
                        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    if (displayedBulkUpdateTargets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                        Text(
                            text = stringResource(R.string.database_update_all_queue_title),
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                            fontWeight = FontWeight.Bold
                        )
                        displayedBulkUpdateTargets.forEach { targetAction ->
                            val target = targetAction.target
                            // Les WorkInfo terminés peuvent rester dans l'historique WorkManager.
                            // Ils ne doivent pas être associés à une nouvelle base détectée comme
                            // manquante ou obsolète, sinon elle apparaît à tort comme terminée.
                            val workInfo = allDbDownloadWorkInfos.firstOrNull { info ->
                                workTagFor(target) in info.tags && info.state == androidx.work.WorkInfo.State.RUNNING
                            } ?: allDbDownloadWorkInfos.firstOrNull { info ->
                                workTagFor(target) in info.tags && !info.state.isFinished
                            }
                            val progress = (workInfo?.progress?.getInt(
                                when (target) {
                                    DatabaseBulkUpdate.Target.MOBILE -> DatabaseDownloadWorker.KEY_PROGRESS
                                    DatabaseBulkUpdate.Target.RADIO -> RadioDatabaseDownloadWorker.KEY_PROGRESS
                                    DatabaseBulkUpdate.Target.ENB -> EnbDatabaseDownloadWorker.KEY_PROGRESS
                                },
                                0
                            ) ?: 0).coerceIn(0, 100)
                            val status = when (workInfo?.state) {
                                androidx.work.WorkInfo.State.RUNNING ->
                                    stringResource(R.string.database_update_all_download_progress, progress)
                                androidx.work.WorkInfo.State.ENQUEUED,
                                androidx.work.WorkInfo.State.BLOCKED ->
                                    stringResource(R.string.database_update_all_download_waiting)
                                androidx.work.WorkInfo.State.SUCCEEDED ->
                                    stringResource(R.string.database_update_all_download_completed)
                                androidx.work.WorkInfo.State.FAILED,
                                androidx.work.WorkInfo.State.CANCELLED ->
                                    stringResource(R.string.database_update_all_download_failed)
                                else -> when (targetAction.action) {
                                    DatabaseBulkUpdate.Action.DOWNLOAD ->
                                        stringResource(R.string.database_update_all_download_ready)
                                    DatabaseBulkUpdate.Action.UPDATE ->
                                        stringResource(R.string.database_update_all_update_ready)
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = sizing.spacing(8.dp))
                            ) {
                                Text(
                                    text = labelFor(target),
                                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = when (targetAction.action) {
                                        DatabaseBulkUpdate.Action.DOWNLOAD ->
                                            stringResource(R.string.database_update_all_download_type)
                                        DatabaseBulkUpdate.Action.UPDATE ->
                                            stringResource(R.string.database_update_all_update_type)
                                    },
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = status,
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (workInfo != null && (workInfo.state == androidx.work.WorkInfo.State.RUNNING ||
                                    workInfo.state == androidx.work.WorkInfo.State.ENQUEUED ||
                                    workInfo.state == androidx.work.WorkInfo.State.BLOCKED
                                )) {
                                    LinearWavyProgressIndicator(
                                        progress = { progress / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = sizing.spacing(4.dp))
                                            .height(sizing.component(8.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
        }

        if (showMobileCard) {
            Box(modifier = cardAnchor(ANCHOR_DB_MOBILE).fillMaxWidth()) {
                fr.geotower.ui.components.DatabaseDownloadCard(
                    useOneUi = useOneUi,
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    title = "${stringResource(R.string.settings_database_online_title)} (France — ANFR)",
                    refreshState = refreshState,
                    disableDownloadAction = disableIndividualDownloads,
                    country = fr.geotower.data.db.DatabaseCountry.FR
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
        }

        if (showMobileCard) {
            Box(modifier = cardAnchor(ANCHOR_DB_MOBILE_CA).fillMaxWidth()) {
                fr.geotower.ui.components.DatabaseDownloadCard(
                    useOneUi = useOneUi,
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    title = "${stringResource(R.string.settings_database_online_title)} (Canada — ISDE)",
                    refreshState = refreshState,
                    disableDownloadAction = disableIndividualDownloads,
                    country = fr.geotower.data.db.DatabaseCountry.CA
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
        }

        if (showRadioCard) {
            Box(modifier = cardAnchor(ANCHOR_DB_RADIO).fillMaxWidth()) {
                fr.geotower.ui.components.RadioDatabaseDownloadCard(
                    useOneUi = useOneUi,
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    refreshState = refreshState,
                    disableDownloadAction = disableIndividualDownloads
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
        }

        // Identifiants eNB/gNB : donnée du partenaire eNB-Analytics, pas de l'ANFR — d'où
        // l'attribution portée par la carte elle-même.
        if (showEnbCard) {
            Box(modifier = cardAnchor(ANCHOR_DB_ENB).fillMaxWidth()) {
                fr.geotower.ui.components.EnbDatabaseDownloadCard(
                    useOneUi = useOneUi,
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    refreshState = refreshState,
                    disableDownloadAction = disableIndividualDownloads
                )
            }

            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
        }

        // Ce que le cran a retiré de cette section : sans cette ligne, une carte manquante passe
        // pour un bug — d'autant qu'ici, contrairement au tuto, l'utilisateur vient souvent
        // chercher une carte précise. La carte eNB encore là = on n'est pas au cran maximal : ce
        // qui manque alors ne peut venir que de la génération locale.
        if (!showMobileCard || !showRadioCard || !showEnbCard) {
            Text(
                text = if (showEnbCard) {
                    stringResource(R.string.settings_database_hidden_by_local_build)
                } else {
                    stringResource(R.string.settings_database_hidden_by_max_autonomy)
                },
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp))
            )
        }

        run {
            // Sites en panne : fichier national du serveur, conservé sur l'appareil pour l'afficher
            // hors ligne. Il vit ici, avec les autres données téléchargées, plutôt que dans l'écran
            // Traitement local qui ne porte que la source ALTERNATIVE (récupération sur l'appareil).
            Box(modifier = cardAnchor(ANCHOR_DB_OUTAGES).fillMaxWidth()) {
                fr.geotower.ui.components.OutageDownloadCard(
                    repository = repository,
                    useOneUi = useOneUi,
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    onSafeClick = safeClick,
                    refreshState = refreshState
                )
            }

            // Réglages d'exécution des pannes récupérées sur l'appareil (fréquence, arrière-plan, mise
            // à jour immédiate) : ils vivent SOUS la carte qu'ils pilotent, et non plus sur la page du
            // cran de traitement local, qui ne porte que le choix.
            if (AppConfig.outagesLocal()) {
                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                OutageLocalControls()
            }

            // Génération locale : masquée sur un appareil qui ne peut pas la lancer (RAM/stockage).
            // Une carte dont l'action ne s'activera jamais n'apprend rien ici ; l'explication chiffrée
            // est sur la page « Provenance des données », où le choix se fait (LocalBuildIneligibleCard).
            if (buildEligibility.eligible) {
                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

                Box(modifier = cardAnchor(ANCHOR_DB_LOCAL_BUILD).fillMaxWidth()) {
                    fr.geotower.ui.components.LocalDbBuildCard(
                        useOneUi = useOneUi,
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        refreshState = refreshState
                    )
                }
            }
        }
    }

}

/**
 * Réinitialisation globale des réglages. Elle ne dépend d'aucune section : sur téléphone en page
 * unique elle clôt la liste, ailleurs elle vit à côté de la navigation (barre latérale des
 * tablettes, accueil par sections).
 */
@Composable
private fun SettingsResetButton(shape: Shape, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE)
    val sizing = LocalGeoTowerUiStyle.current.sizing
    var showResetDialog by remember { mutableStateOf(false) }

    TextButton(onClick = { showResetDialog = true }, modifier = modifier.fillMaxWidth()) {
        Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.width(sizing.spacing(8.dp)))
        Text(text = stringResource(R.string.settings_reset), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
    }

    if (showResetDialog) {
        fr.geotower.ui.components.GeoTowerAlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(text = stringResource(R.string.settings_reset_warning_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.settings_reset_warning_desc)) },
            shape = shape,
            containerColor = MaterialTheme.colorScheme.surface,
            dismissButton = {
                DialogDestructiveButton(text = stringResource(R.string.common_yes), onClick = {
                    showResetDialog = false
                    resetSettingsToDefaultsAndRestart(context, prefs)
                })
            },
            confirmButton = {
                DialogNeutralButton(text = stringResource(R.string.common_no), onClick = { showResetDialog = false })
            }
        )
    }
}

@Composable
fun SettingsOptionCard(label: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier, shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val paleBgColor = if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val paleTextColor = if (isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer

    val finalColor = if (isSelected) paleBgColor else (if (useOneUi) bubbleColor else Color.Transparent)
    val contentColor = if (isSelected) paleTextColor else MaterialTheme.colorScheme.onSurface

    Surface(onClick = onClick, modifier = modifier.height(sizing.component(80.dp)), shape = shape, border = if (isSelected) null else border, color = finalColor) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(sizing.component(24.dp)))
            Spacer(Modifier.height(sizing.spacing(8.dp)))
            Text(label, style = sizing.textStyle(MaterialTheme.typography.labelMedium), color = contentColor)
        }
    }
}

@Composable
fun PreferenceSwitchCard(title: String, desc: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, enabled: Boolean = true) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    // Toujours primary !
    val accentColor = MaterialTheme.colorScheme.primary
    val textAlpha = if (enabled) 1f else 0.38f

    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    Surface(shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(sizing.spacing(16.dp)), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface.copy(alpha = textAlpha))
                Text(desc, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = textAlpha))
            }
            // La colonne prend tout le reste de la largeur : sans cet écart, une description
            // longue (mode simplifié) se coupe au ras de la piste de l'interrupteur.
            Spacer(Modifier.width(sizing.spacing(12.dp)))
            fr.geotower.ui.components.GeoTowerSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                useOneUi = useOneUi,
                checkedColor = accentColor
            )
        }
    }
}

@Composable
fun PreferenceActionCard(
    title: String,
    desc: String,
    onClick: () -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick,
    icon: ImageVector? = null,
    containerColor: Color? = null,
    contentColor: Color? = null
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = containerColor ?: if (useOneUi) bubbleColor else Color.Transparent
    val defaultTextColor = contentColor ?: Color.Unspecified
    val secondaryTextColor = contentColor?.copy(alpha = 0.85f) ?: MaterialTheme.colorScheme.onSurfaceVariant
    val iconTint = contentColor ?: MaterialTheme.colorScheme.onSurfaceVariant
    Surface(onClick = { safeClick("preference_action_$title") { onClick() } }, shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {

            // ✅ LE TEXTE RESTE À GAUCHE (Prend toute la place dispo grâce au weight)
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    color = defaultTextColor
                )
                if (desc.isNotEmpty()) {
                    Text(
                        text = desc,
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = secondaryTextColor
                    )
                }
            }

            // ✅ AJOUT DE L'ICÔNE ICI (À droite du texte, avant la flèche)
            if (icon != null) {
                Spacer(modifier = Modifier.width(sizing.spacing(12.dp))) // Espace avec le texte
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(sizing.component(22.dp)) // Légèrement plus petite pour l'équilibre
                )
            }

            // ✅ LA FLÈCHE RESTE TOUT À DROITE
            Spacer(modifier = Modifier.width(sizing.spacing(8.dp))) // Espace avec l'icône
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = iconTint, modifier = Modifier.size(sizing.component(24.dp)))
        }
    }
}

@Composable
fun PreferenceOperatorCard(title: String, operator: String, onClick: () -> Unit, shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, safeClick: SafeClick) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val logoRes = OperatorLogos.drawableRes(operator)
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    Surface(onClick = { safeClick("preference_operator_$title") { onClick() } }, shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(if (operator == "Aucun") stringResource(R.string.common_select) else stringResource(R.string.common_current_value, operator), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (logoRes != null) {
                    Image(painterResource(logoRes), contentDescription = null, modifier = Modifier.size(sizing.component(32.dp)).clip(RoundedCornerShape(sizing.component(6.dp))))
                    Spacer(Modifier.width(sizing.spacing(12.dp)))
                } else {
                    // ✅ AJOUT DE L'ICÔNE PAR DÉFAUT ICI (Si aucun opérateur n'est choisi)
                    Icon(
                        imageVector = Icons.Default.SimCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(sizing.component(24.dp))
                    )
                    Spacer(Modifier.width(sizing.spacing(12.dp)))
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(sizing.component(24.dp)))
            }
        }
    }
}

@Composable
fun PreferenceLanguageCard(title: String, language: String, onClick: () -> Unit, shape: Shape, border: BorderStroke?, bubbleColor: Color, useOneUi: Boolean, safeClick: SafeClick) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent

    val flag = AppLocale.languageFlag(language)
    val displayLanguage = stringResource(AppLocale.languageDisplayNameRes(language))

    Surface(onClick = { safeClick("preference_language_$title") { onClick() } }, shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.common_current_value, displayLanguage), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // L'EMOJI REMPLACE L'ICÔNE PLANÈTE
                Box(
                    modifier = Modifier.size(sizing.component(32.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = flag, fontSize = sizing.text(24.sp))
                }
                Spacer(Modifier.width(sizing.spacing(8.dp)))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(sizing.component(24.dp)))
            }
        }
    }
}

private fun iconPreviewResource(iconRes: Int): Int {
    return when (iconRes) {
        R.mipmap.ic_launcher_georadio -> R.mipmap.ic_launcher_georadio_foreground
        R.mipmap.ic_launcher_funny -> R.mipmap.ic_launcher_funny_foreground
        else -> R.mipmap.ic_launcher_geotower_foreground
    }
}

@Composable
private fun LauncherIconPreview(iconRes: Int, modifier: Modifier = Modifier) {
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    DrawableImage(if (isDark) iconPreviewResource(iconRes) else iconRes, modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogoDrawingSheet(
    onDismiss: () -> Unit,
    currentChoice: String,
    activeIconRes: Int,
    isDark: Boolean,
    onSelect: (String) -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    bubbleColor: Color,
    safeClick: SafeClick
) {
    val normalizedCurrent = AppLogoDrawingResources.normalize(currentChoice)
    val options = remember { AppLogoDrawingResources.choices }
    val scrollState = rememberScrollState()
    val sheetBgColor = if (useOneUi) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface
    val sizing = LocalGeoTowerUiStyle.current.sizing

    fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = sheetBgColor) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(start = sizing.spacing(24.dp), end = sizing.spacing(24.dp), bottom = sizing.spacing(40.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.appstrings_app_logo_drawing_title),
                style = sizing.textStyle(MaterialTheme.typography.titleLarge),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = sizing.spacing(8.dp))
            )
            Text(
                stringResource(R.string.appstrings_app_logo_drawing_subtitle),
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = sizing.spacing(20.dp))
            )

            options.forEach { choice ->
                val family = AppLogoDrawingResources.family(choice)
                val previousChoice = options.getOrNull(options.indexOf(choice) - 1)
                val previousFamily = previousChoice?.let { AppLogoDrawingResources.family(it) }
                if (family != null && family != previousFamily) {
                    Text(
                        text = appLogoDrawingFamilyName(family),
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(12.dp), bottom = sizing.spacing(8.dp))
                    )
                }

                LogoDrawingOptionRow(
                    choice = choice,
                    activeIconRes = activeIconRes,
                    isDark = isDark,
                    isSelected = normalizedCurrent == choice,
                    useOneUi = useOneUi,
                    bubbleColor = bubbleColor,
                    onClick = {
                        safeClick("logo_drawing_$choice") {
                            onSelect(choice)
                        }
                    }
                )
                Spacer(Modifier.height(sizing.spacing(8.dp)))
            }
        }
    }
}

@Composable
private fun LogoDrawingOptionRow(
    choice: String,
    activeIconRes: Int,
    isDark: Boolean,
    isSelected: Boolean,
    useOneUi: Boolean,
    bubbleColor: Color,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val previewRes = AppLogoDrawingResources.resolve(choice, activeIconRes, isDark)
    val cardColor = if (useOneUi) bubbleColor else Color.Transparent
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (useOneUi) sizing.component(22.dp) else sizing.component(12.dp)),
        color = cardColor,
        border = BorderStroke(sizing.component(if (isSelected) 2.dp else 1.dp), borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(14.dp), vertical = sizing.spacing(10.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLogoImage(
                resId = previewRes,
                modifier = Modifier.size(sizing.component(52.dp))
            )
            Spacer(Modifier.width(sizing.spacing(14.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appLogoDrawingChoiceName(choice),
                    style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
                Text(
                    text = appLogoDrawingChoiceDescription(choice),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioButton(selected = isSelected, onClick = onClick)
        }
    }
}

@Composable
fun NavigationMenuItem(title: String, icon: ImageVector, isSelected: Boolean, isDark: Boolean, onClick: () -> Unit) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    // 1. On utilise le beau bleu dynamique pour l'élément sélectionné
    val activeColor = MaterialTheme.colorScheme.primary
    // 2. On utilise le gris par défaut d'Android pour les éléments inactifs
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    // 3. Fond légèrement bleuté (15% d'opacité) si sélectionné, sinon transparent
    val bgColor = if (isSelected) activeColor.copy(alpha = 0.15f) else Color.Transparent

    // 4. Couleur du texte et de l'icône
    val contentColor = if (isSelected) activeColor else inactiveColor

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(4.dp)),
        shape = RoundedCornerShape(sizing.component(12.dp)),
        color = bgColor
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(sizing.component(24.dp)))
            Spacer(Modifier.width(sizing.spacing(16.dp)))
            Text(
                text = title,
                style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

@Composable
internal fun NavigationModeOption(
    title: String,
    desc: String,
    isSelected: Boolean,
    useOneUi: Boolean,
    // ✅ NOUVEAU PARAMÈTRE : trailingIcon
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    // Option fermée sur cet appareil : ni cliquable, ni pastille réactive, et l'ensemble estompé.
    // Elle reste AFFICHÉE (et cochée si c'est le choix en cours) : la masquer laisserait croire
    // qu'elle n'existe pas, alors qu'elle est seulement hors de portée du matériel.
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val optionClick = if (enabled) onClick else ({ })
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        useOneUi -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    val border = if (!useOneUi && isSelected) BorderStroke(sizing.component(1.dp), MaterialTheme.colorScheme.primary) else null
    val optionShape = if (useOneUi) RoundedCornerShape(sizing.component(22.dp)) else RoundedCornerShape(sizing.component(12.dp))
    val selectedTextColor = if (useOneUi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer
    val selectedDescColor = if (useOneUi) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)

    Surface(
        onClick = optionClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = optionShape,
        color = bgColor,
        border = border
    ) {
        Row(
            modifier = Modifier
                .alpha(if (enabled) 1f else 0.38f)
                .padding(sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold, color = if (isSelected) selectedTextColor else MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(sizing.spacing(2.dp)))
                Text(desc, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = if (isSelected) selectedDescColor else MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // ✅ NOUVELLE LOGIQUE : Affichage de l'icône descriptive
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    // Légèrement transparent si non sélectionné, coloré si sélectionné
                    tint = if (isSelected) selectedTextColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    // Espacement avant la coche si sélectionné, sinon aligné à droite
                    modifier = Modifier.padding(end = sizing.spacing(8.dp)).size(sizing.component(20.dp))
                )
            }

            if (useOneUi) {
                fr.geotower.ui.components.OneUiRadioButton(isSelected, optionClick)
            } else {
                RadioButton(
                    selected = isSelected,
                    onClick = optionClick,
                    enabled = enabled,
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconSheet(
    onDismiss: () -> Unit,
    currentIconRes: Int,
    onToggle: (Int) -> Unit,
    sheetState: SheetState,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    // 1. On détermine l'index initial (0, 1 ou 2) en fonction de l'image actuellement active
    val initialIndex = when (currentIconRes) {
        R.mipmap.ic_launcher_georadio -> 1
        R.mipmap.ic_launcher_funny -> 2
        else -> 0
    }

    // 2. On crée une variable temporaire pour stocker le clic avant la validation
    var tempIconIndex by remember { mutableIntStateOf(initialIndex) }

    // --- AJOUTS POUR OLED ---
    val themeMode by AppConfig.themeMode
    val isOledMode by AppConfig.isOledMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark && isOledMode) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
    val scrollState = rememberScrollState()
    val sizing = LocalGeoTowerUiStyle.current.sizing

    fun chooseIcon(index: Int) {
        safeClick("launcher_icon_$index") {
            tempIconIndex = index
            onToggle(index)
            onDismiss()
        }
    }

    fr.geotower.ui.components.GeoTowerModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = sheetBgColor) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .settingsPopupFadingEdge(scrollState)
                .verticalScroll(scrollState)
                .padding(bottom = sizing.spacing(48.dp), start = sizing.spacing(24.dp), end = sizing.spacing(24.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.appstrings_app_icon), style = sizing.textStyle(MaterialTheme.typography.titleLarge), fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = sizing.spacing(32.dp)))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {

                // --- LOGO 1 (Classique) : Index 0 ---
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(onClick = { chooseIcon(0) }, shape = RoundedCornerShape(sizing.component(22.dp)), color = Color.Transparent, modifier = Modifier.size(sizing.component(70.dp))) { LauncherIconPreview(R.mipmap.ic_launcher_geotower, Modifier.fillMaxSize()) }
                    Spacer(Modifier.height(sizing.spacing(12.dp)))
                    val isSelected = tempIconIndex == 0
                    if(useOneUi) fr.geotower.ui.components.OneUiRadioButton(isSelected) { chooseIcon(0) } else RadioButton(selected = isSelected, onClick = { chooseIcon(0) })
                }

                // --- LOGO 2 (Radio) : Index 1 ---
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(onClick = { chooseIcon(1) }, shape = RoundedCornerShape(sizing.component(22.dp)), color = Color.Transparent, modifier = Modifier.size(sizing.component(70.dp))) { LauncherIconPreview(R.mipmap.ic_launcher_georadio, Modifier.fillMaxSize()) }
                    Spacer(Modifier.height(sizing.spacing(12.dp)))
                    val isSelected = tempIconIndex == 1
                    if(useOneUi) fr.geotower.ui.components.OneUiRadioButton(isSelected) { chooseIcon(1) } else RadioButton(selected = isSelected, onClick = { chooseIcon(1) })
                }

                // --- LOGO 3 (Funny) : Index 2 ---
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(onClick = { chooseIcon(2) }, shape = RoundedCornerShape(sizing.component(22.dp)), color = Color.Transparent, modifier = Modifier.size(sizing.component(70.dp))) { LauncherIconPreview(R.mipmap.ic_launcher_funny, Modifier.fillMaxSize()) }
                    Spacer(Modifier.height(sizing.spacing(12.dp)))
                    val isSelected = tempIconIndex == 2
                    if(useOneUi) fr.geotower.ui.components.OneUiRadioButton(isSelected) { chooseIcon(2) } else RadioButton(selected = isSelected, onClick = { chooseIcon(2) })
                }
            }
        }
    }
}


/**
 * Entrées qui ne sont pas des réglages d'une section : deux journaux (photos favorites, historique
 * des partages), la sauvegarde des données, et un méta-réglage qui sauvegarde tous les autres
 * (profils). Rendues à l'identique sur l'accueil par sections et en fin de page unique ; la barre
 * latérale des tablettes a ses propres lignes.
 */
@Composable
private fun SettingsDirectEntries(
    onPhotosFavorites: () -> Unit,
    onPhotoReports: () -> Unit,
    onHistories: () -> Unit,
    onBackup: () -> Unit,
    onHiddenSites: () -> Unit,
    onPreferenceProfiles: () -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(modifier = Modifier.fillMaxWidth()) {
        PreferenceActionCard(
            title = stringResource(R.string.photos_favorites_title),
            desc = stringResource(R.string.photos_favorites_desc),
            onClick = onPhotosFavorites,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Default.PhotoLibrary
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        PreferenceActionCard(
            title = stringResource(R.string.photo_reports_title),
            desc = stringResource(R.string.photo_reports_desc),
            onClick = onPhotoReports,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Default.Flag
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        // Un seul bouton pour les deux journaux locaux (envois de photos et partages) : la page
        // « Historiques » les propose côte à côte.
        PreferenceActionCard(
            title = stringResource(R.string.histories_title),
            desc = stringResource(R.string.histories_desc),
            onClick = onHistories,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Default.History
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        // Voisine des journaux, parce que c'est eux qu'elle emporte en premier.
        PreferenceActionCard(
            title = stringResource(R.string.backup_title),
            desc = stringResource(R.string.backup_settings_entry_desc),
            onClick = onBackup,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Outlined.Backup
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        PreferenceActionCard(
            title = stringResource(R.string.hidden_sites_title),
            desc = stringResource(R.string.hidden_sites_settings_desc),
            onClick = onHiddenSites,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick,
            icon = Icons.Outlined.VisibilityOff
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        PreferenceActionCard(
            title = stringResource(R.string.preference_profiles_title),
            desc = stringResource(R.string.preference_profiles_card_desc),
            onClick = onPreferenceProfiles,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick
        )
    }
}

/**
 * Accueil des réglages sur téléphone : un bouton par section plutôt que la longue page unique.
 * La bascule « tout sur une page » est dans la barre du haut et au bas de cet accueil.
 */
@Composable
private fun SettingsSectionsHome(
    sections: List<Triple<String, ImageVector, Int>>,
    onSectionClick: (Int) -> Unit,
    onShowAll: () -> Unit,
    onPhotosFavorites: () -> Unit,
    onPhotoReports: () -> Unit,
    onHistories: () -> Unit,
    onBackup: () -> Unit,
    onHiddenSites: () -> Unit,
    onPreferenceProfiles: () -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_sections_home_subtitle),
            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp))
        )
        sections.forEach { (title, icon, index) ->
            SettingsSectionsHomeCard(
                title = title,
                desc = settingsSectionDescription(index),
                icon = icon,
                onClick = { onSectionClick(index) },
                shape = shape,
                border = border,
                bubbleColor = bubbleColor,
                useOneUi = useOneUi,
                safeClick = safeClick
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = sizing.spacing(4.dp)),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
        Spacer(Modifier.height(sizing.spacing(12.dp)))
        SettingsDirectEntries(
            onPhotosFavorites = onPhotosFavorites,
            onPhotoReports = onPhotoReports,
            onHistories = onHistories,
            onBackup = onBackup,
            onHiddenSites = onHiddenSites,
            onPreferenceProfiles = onPreferenceProfiles,
            shape = shape,
            border = border,
            bubbleColor = bubbleColor,
            useOneUi = useOneUi,
            safeClick = safeClick
        )
        Spacer(Modifier.height(sizing.spacing(8.dp)))
        TextButton(onClick = onShowAll, modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = Icons.Outlined.ViewAgenda,
                contentDescription = null,
                modifier = Modifier.size(sizing.component(20.dp))
            )
            Spacer(Modifier.width(sizing.spacing(8.dp)))
            Text(
                text = stringResource(R.string.settings_navigation_scroll_desc),
                style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                fontWeight = FontWeight.Bold
            )
        }
        SettingsResetButton(shape = shape)
    }
}

/** Résumé de ce que contient chaque section, affiché sous son nom sur l'accueil des réglages. */
@Composable
private fun settingsSectionDescription(section: Int): String = when (section) {
    SECTION_APPEARANCE -> stringResource(R.string.settings_hub_appearance_desc)
    SECTION_MAPPING -> stringResource(R.string.settings_hub_mapping_desc)
    SECTION_PREFERENCES -> stringResource(R.string.settings_hub_preferences_desc)
    SECTION_PAGES -> stringResource(R.string.settings_hub_pages_desc)
    SECTION_BACKGROUND -> stringResource(R.string.settings_hub_background_desc)
    SECTION_SYSTEM -> stringResource(R.string.settings_hub_system_desc)
    else -> stringResource(R.string.settings_hub_database_desc)
}

@Composable
private fun SettingsSectionsHomeCard(
    title: String,
    desc: String,
    icon: ImageVector,
    onClick: () -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    Surface(
        onClick = { safeClick("settings_section_$title") { onClick() } },
        shape = shape,
        border = border,
        color = cardBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(sizing.component(26.dp))
            )
            Spacer(Modifier.width(sizing.spacing(16.dp)))
            Column(Modifier.weight(1f)) {
                Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(
                    text = desc,
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(sizing.spacing(8.dp)))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(sizing.component(24.dp))
            )
        }
    }
}

@Composable
fun DrawableImage(resId: Int, modifier: Modifier = Modifier) { AndroidView({ ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } }, modifier, { view -> view.setImageResource(resId) }) }

// ============================================================
// 🔎 RECHERCHE DE PARAMÈTRES
// ============================================================

/** Une entrée indexée pour la barre de recherche des réglages. */
private class SettingsSearchEntry(
    val title: String,
    val keywords: String,
    val sectionLabel: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

/** Normalise une chaîne pour la recherche : minuscules + suppression des accents. */
private fun normalizeForSearch(input: String): String {
    val decomposed = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{Mn}+"), "").lowercase()
}

@Composable
fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    Surface(shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(sizing.component(22.dp))
            )
            Spacer(Modifier.width(sizing.spacing(12.dp)))
            Box(modifier = Modifier.weight(1f).padding(vertical = sizing.spacing(16.dp))) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_search_placeholder),
                        style = sizing.textStyle(MaterialTheme.typography.bodyLarge),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = sizing.textStyle(MaterialTheme.typography.bodyLarge)
                        .copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AnimatedVisibility(visible = query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(sizing.component(36.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(sizing.component(20.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSearchResults(
    query: String,
    entries: List<SettingsSearchEntry>,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val tokens = normalizeForSearch(query).split(' ').filter { it.isNotBlank() }
    val results = if (tokens.isEmpty()) {
        emptyList()
    } else {
        entries.filter { entry ->
            val haystack = normalizeForSearch("${entry.title} ${entry.keywords} ${entry.sectionLabel}")
            tokens.all { haystack.contains(it) }
        }
    }

    if (results.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(48.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(sizing.component(40.dp))
            )
            Spacer(Modifier.height(sizing.spacing(12.dp)))
            Text(
                text = stringResource(R.string.settings_search_no_results),
                style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp))
        ) {
            results.forEach { entry ->
                SettingsSearchResultRow(entry, shape, border, bubbleColor, useOneUi)
            }
        }
    }
}

@Composable
private fun SettingsSearchResultRow(
    entry: SettingsSearchEntry,
    shape: Shape,
    border: BorderStroke?,
    bubbleColor: Color,
    useOneUi: Boolean
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    Surface(onClick = entry.onClick, shape = shape, border = border, color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = entry.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(sizing.component(24.dp))
            )
            Spacer(Modifier.width(sizing.spacing(16.dp)))
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = entry.sectionLabel,
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(sizing.spacing(8.dp)))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(sizing.component(24.dp))
            )
        }
    }
}
