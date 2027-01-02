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
    isWide: Boolean, theme: Int, onTheme: (Int) -> Unit, oneUi: Boolean, onOneUi: (Boolean) -> Unit, blur: Boolean, onBlur: (Boolean) -> Unit, logo: Int, onIcon: () -> Unit, onLogoDrawing: () -> Unit, logoMaterialWavesEnabled: Boolean, onLogoMaterialWavesChange: (Boolean) -> Unit, op: String, onOp: () -> Unit, lang: String, onLang: () -> Unit,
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
    scrollValueProvider: () -> Int = { 0 },
    scrollMaxValueProvider: () -> Int = { 0 },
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
        SectionApparence(theme, onTheme, oneUi, onOneUi, blur, onBlur, logo, onIcon, onLogoDrawing, logoMaterialWavesEnabled, onLogoMaterialWavesChange, shape, border, bubbleColor, useOneUi, safeClick, onColorPaletteClick, onNavModeClick = onNavModeClick, isWide = isWide)
    }
    Spacer(Modifier.height(sizing.spacing(32.dp)))
    Column(modifier = mappingSectionModifier.fillMaxWidth()) {
        SectionCartographie(
            map, onMap, ign, onIgn, shape, border, bubbleColor, useOneUi, safeClick,
            offlineMapsModifier = offlineMapsSectionModifier,
            viewportTop = viewportTop,
            viewportBottom = viewportBottom,
            scrollValueProvider = scrollValueProvider,
            scrollMaxValueProvider = scrollMaxValueProvider,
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
    theme: Int, onTheme: (Int) -> Unit,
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
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
    scrollValueProvider: () -> Int = { 0 },
    scrollMaxValueProvider: () -> Int = { 0 },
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
            scrollValueProvider = scrollValueProvider,
            scrollMaxValueProvider = scrollMaxValueProvider,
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
internal fun WidgetFormatPickerSheet(
    useOneUi: Boolean,
    onPick: (Class<*>) -> Unit,
    onDismiss: () -> Unit
) {
    val themeMode by AppConfig.themeMode
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemInDarkTheme())
    val sheetBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow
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
    val showLocalBuildCard = generatesInstead && buildEligibility.eligible
    val canTriggerLocalBuild = showLocalBuildCard && RemoteFeatureFlags.isLocalDbBuildAllowed()
    val featureFlags by RemoteFeatureFlags.config
    val sectionRefreshKey = refreshState?.refreshKey ?: 0
    val workManager = remember(context) { androidx.work.WorkManager.getInstance(context) }
    val bulkWorkInfos by workManager
        .getWorkInfosForUniqueWorkFlow(DatabaseBulkUpdate.UNIQUE_WORK_NAME)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val taggedDbDownloadWorkInfos by workManager
        .getWorkInfosByTagFlow(DownloadNotificationCenter.DATABASE_DOWNLOADS_WORK_TAG)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val localBuildWorkInfos by workManager
        .getWorkInfosForUniqueWorkFlow(fr.geotower.data.workers.LocalDbBuildWorker.UNIQUE_WORK_NAME)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allDbDownloadWorkInfos = remember(bulkWorkInfos, taggedDbDownloadWorkInfos) {
        (bulkWorkInfos + taggedDbDownloadWorkInfos).distinctBy { it.id }
    }
    val isBulkUpdateRunning = bulkWorkInfos.any { workInfo -> !workInfo.state.isFinished }
    val isAnyDownloadRunning = allDbDownloadWorkInfos.any { workInfo -> !workInfo.state.isFinished }
    val isLocalBuildRunning = localBuildWorkInfos.any { workInfo -> !workInfo.state.isFinished }
    val isAnyBulkActionRunning = isAnyDownloadRunning || isLocalBuildRunning
    var isCheckingBulkUpdates by remember { mutableStateOf(false) }
    var queuedBulkUpdateTargets by remember {
        mutableStateOf<List<DatabaseBulkUpdate.TargetAction>>(emptyList())
    }
    var localBuildMobileNeeded by remember { mutableStateOf(false) }
    var localBuildRadioNeeded by remember { mutableStateOf(false) }
    var localBuildHasMissing by remember { mutableStateOf(false) }
    var localBuildHasUpdate by remember { mutableStateOf(false) }
    var allDatabasesUpToDate by remember { mutableStateOf<Boolean?>(null) }
    var hasMissingDatabases by remember { mutableStateOf(false) }
    var hasDatabaseUpdates by remember { mutableStateOf(false) }
    var bulkUpdateCheckRequest by remember { mutableIntStateOf(0) }
    var hadRunningBulkUpdate by remember { mutableStateOf(isAnyDownloadRunning) }
    val localBuildNeeded = canTriggerLocalBuild && (localBuildMobileNeeded || localBuildRadioNeeded)

    suspend fun applyBulkCheckResult(
        result: DatabaseBulkUpdate.AvailableUpdatesResult,
        mobileNeeded: Boolean = localBuildMobileNeeded,
        radioNeeded: Boolean = localBuildRadioNeeded,
        localMissing: Boolean = localBuildHasMissing,
        localUpdate: Boolean = localBuildHasUpdate
    ) {
        val anyLocalNeeded = canTriggerLocalBuild && (mobileNeeded || radioNeeded)
        val allowManualMaxModeBuild = canTriggerLocalBuild && AppConfig.blockServerDatabase() && !anyLocalNeeded
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
            allDatabasesUpToDate = when {
                anyLocalNeeded -> false
                allowManualMaxModeBuild -> null
                else -> result.isComplete && result.targets.isEmpty()
            }
            hasMissingDatabases = result.hasMissingDatabases || (canTriggerLocalBuild && localMissing)
            hasDatabaseUpdates = result.hasDatabaseUpdates || (canTriggerLocalBuild && localUpdate)
            queuedBulkUpdateTargets = result.targetActions
        }
    }

    suspend fun checkBulkUpdates() {
        isCheckingBulkUpdates = true
        allDatabasesUpToDate = null
        var mobileNeeded = false
        var radioNeeded = false
        var localMissing = false
        var localUpdate = false
        if (canTriggerLocalBuild) {
            val activeCountry = fr.geotower.data.db.DatabaseCountryStore.getActive(context)
            val isFr = activeCountry == fr.geotower.data.db.DatabaseCountry.FR
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val localMobileVersion = fr.geotower.data.db.GeoTowerDatabaseValidator
                    .getInstalledDatabaseVersion(context, activeCountry)
                val localRadioVersion = if (isFr) {
                    fr.geotower.data.db.RadioDatabaseValidator.getInstalledDatabaseVersion(context)
                } else {
                    null
                }
                val mobileMissing = localMobileVersion == null
                val radioMissing = false
                var mobileOutdated = false
                var radioOutdated = false
                if (!AppConfig.blockServerDatabase()) {
                    if (!mobileMissing) {
                        val remoteMobile = fr.geotower.data.api.DatabaseDownloader
                            .getLatestDatabaseUpdateInfo(country = activeCountry)
                        if (remoteMobile != null) {
                            mobileOutdated = fr.geotower.data.api.DatabaseDownloader
                                .isRemoteDatabaseUpdateAvailable(context, remoteMobile, localMobileVersion, activeCountry)
                        }
                    }
                }
                mobileNeeded = mobileMissing || mobileOutdated
                radioNeeded = radioMissing || radioOutdated
                localMissing = mobileMissing || radioMissing
                localUpdate = mobileOutdated || radioOutdated
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                localBuildMobileNeeded = mobileNeeded
                localBuildRadioNeeded = radioNeeded
                localBuildHasMissing = localMissing
                localBuildHasUpdate = localUpdate
            }
        } else {
            localBuildMobileNeeded = false
            localBuildRadioNeeded = false
            localBuildHasMissing = false
            localBuildHasUpdate = false
        }
        val result = DatabaseBulkUpdate.checkAvailableUpdates(context, workManager) { partialResult ->
            applyBulkCheckResult(partialResult, mobileNeeded, radioNeeded, localMissing, localUpdate)
        }
        applyBulkCheckResult(result, mobileNeeded, radioNeeded, localMissing, localUpdate)
        isCheckingBulkUpdates = false
    }

    fun workTagFor(target: DatabaseBulkUpdate.Target): String = when (target) {
        DatabaseBulkUpdate.Target.MOBILE -> DatabaseDownloadWorker.WORK_TAG
        DatabaseBulkUpdate.Target.RADIO -> RadioDatabaseDownloadWorker.WORK_TAG
        DatabaseBulkUpdate.Target.ENB -> EnbDatabaseDownloadWorker.WORK_TAG
    }

    val activeCountry = fr.geotower.data.db.DatabaseCountryStore.getActive(context)

    fun countryFromTags(tags: Set<String>): fr.geotower.data.db.DatabaseCountry? =
        fr.geotower.data.db.DatabaseCountry.entries.firstOrNull { country ->
            DatabaseDownloadWorker.countryTag(country) in tags
        }

    fun matchesTargetAction(
        workInfo: androidx.work.WorkInfo,
        targetAction: DatabaseBulkUpdate.TargetAction
    ): Boolean {
        if (workTagFor(targetAction.target) !in workInfo.tags) return false
        if (targetAction.target != DatabaseBulkUpdate.Target.MOBILE) return true
        val expectedCountry = targetAction.country ?: return true
        val workCountry = countryFromTags(workInfo.tags)
        return (workCountry ?: activeCountry) == expectedCountry
    }

    @Composable
    fun labelFor(targetAction: DatabaseBulkUpdate.TargetAction): String = when (targetAction.target) {
        DatabaseBulkUpdate.Target.MOBILE -> when (targetAction.country) {
            fr.geotower.data.db.DatabaseCountry.FR -> stringResource(R.string.db_version_mobile_france)
            fr.geotower.data.db.DatabaseCountry.CA -> stringResource(R.string.db_version_mobile_canada)
            null -> stringResource(R.string.notification_history_type_db_mobile)
        }
        DatabaseBulkUpdate.Target.RADIO -> stringResource(R.string.notification_history_type_db_radio)
        DatabaseBulkUpdate.Target.ENB -> stringResource(R.string.notification_history_type_db_enb)
    }

    // Une réouverture de la page doit aussi retrouver les bases d'une file créée avant la
    // navigation : les WorkInfo restent la source de vérité tant que le travail n'est pas terminé.
    // Cela inclut aussi les téléchargements démarrés depuis une carte individuelle.
    val activeMobileWorks = allDbDownloadWorkInfos.filter { workInfo ->
        workTagFor(DatabaseBulkUpdate.Target.MOBILE) in workInfo.tags && !workInfo.state.isFinished
    }.groupBy { workInfo ->
        countryFromTags(workInfo.tags) ?: activeCountry
    }.values.mapNotNull { countryWorks ->
        countryWorks.firstOrNull { it.state == androidx.work.WorkInfo.State.RUNNING }
            ?: countryWorks.firstOrNull()
    }
    val activeOtherWorks = listOf(
        DatabaseBulkUpdate.Target.RADIO,
        DatabaseBulkUpdate.Target.ENB
    ).mapNotNull { target ->
        allDbDownloadWorkInfos.firstOrNull { workInfo ->
            workTagFor(target) in workInfo.tags && workInfo.state == androidx.work.WorkInfo.State.RUNNING
        } ?: allDbDownloadWorkInfos.firstOrNull { workInfo ->
            workTagFor(target) in workInfo.tags && !workInfo.state.isFinished
        }
    }
    val activeBulkUpdateTargets = (activeMobileWorks + activeOtherWorks).map { workInfo ->
        val target = when {
            workTagFor(DatabaseBulkUpdate.Target.MOBILE) in workInfo.tags -> DatabaseBulkUpdate.Target.MOBILE
            workTagFor(DatabaseBulkUpdate.Target.RADIO) in workInfo.tags -> DatabaseBulkUpdate.Target.RADIO
            else -> DatabaseBulkUpdate.Target.ENB
        }
        val country = if (target == DatabaseBulkUpdate.Target.MOBILE) {
            countryFromTags(workInfo.tags) ?: activeCountry
        } else {
            null
        }
        val action = if (DatabaseBulkUpdate.actionTag(DatabaseBulkUpdate.Action.DOWNLOAD) in workInfo.tags) {
            DatabaseBulkUpdate.Action.DOWNLOAD
        } else if (DatabaseBulkUpdate.actionTag(DatabaseBulkUpdate.Action.UPDATE) in workInfo.tags) {
            DatabaseBulkUpdate.Action.UPDATE
        } else {
            val isInstalled = when (target) {
                DatabaseBulkUpdate.Target.MOBILE ->
                    fr.geotower.data.db.GeoTowerDatabaseValidator.getInstalledDatabaseVersion(
                        context,
                        country ?: activeCountry
                    ) != null
                DatabaseBulkUpdate.Target.RADIO ->
                    fr.geotower.data.db.RadioDatabaseValidator.getInstalledDatabaseVersion(context) != null
                DatabaseBulkUpdate.Target.ENB ->
                    fr.geotower.data.db.EnbDatabaseValidator.getInstalledDatabaseVersion(context) != null
            }
            if (isInstalled) DatabaseBulkUpdate.Action.UPDATE else DatabaseBulkUpdate.Action.DOWNLOAD
        }
        DatabaseBulkUpdate.TargetAction(target, action, country)
    }
    val displayedBulkUpdateTargets = (queuedBulkUpdateTargets + activeBulkUpdateTargets)
        .distinctBy { targetAction ->
            targetAction.target to if (targetAction.target == DatabaseBulkUpdate.Target.MOBILE) {
                targetAction.country ?: activeCountry
            } else {
                null
            }
        }

    val updateAllButtonBusy = isCheckingBulkUpdates || isAnyBulkActionRunning
    // Les cartes individuelles vérifient chacune leur propre version distante. Elles doivent
    // rester actionnables pendant que la vérification groupée termine, sinon une base déjà
    // identifiée par sa carte resterait inutilement bloquée.
    val disableIndividualDownloads = isBulkUpdateRunning
    val updateAllButtonContainerTarget = when {
        isAnyBulkActionRunning -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        !localBuildNeeded && allDatabasesUpToDate == true -> MaterialTheme.colorScheme.surfaceVariant
        updateAllButtonBusy -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.primary
    }
    val updateAllButtonContentTarget = when {
        isAnyBulkActionRunning -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        !localBuildNeeded && allDatabasesUpToDate == true -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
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
        // en retard. En mode génération locale, il lance aussi la génération de la base — et les
        // bases téléchargeables restantes (ex. eNB) partent en parallèle dans WorkManager.
        if (showMobileCard || showRadioCard || showEnbCard || showLocalBuildCard) {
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
                                var startedAny = false
                                val shouldStartLocalBuild = canTriggerLocalBuild &&
                                    !isLocalBuildRunning &&
                                    (localBuildNeeded || (AppConfig.blockServerDatabase() && detectedTargets.isEmpty()))
                                if (shouldStartLocalBuild) {
                                    val activeCountry = fr.geotower.data.db.DatabaseCountryStore.getActive(context)
                                    val mobilePack = if (localBuildNeeded) localBuildMobileNeeded else true
                                    val radioPack = if (localBuildNeeded) {
                                        localBuildRadioNeeded
                                    } else {
                                        activeCountry == fr.geotower.data.db.DatabaseCountry.FR
                                    }
                                    fr.geotower.data.workers.OperationPauseStore.clear(
                                        context,
                                        fr.geotower.data.workers.OperationPauseStore.LOCAL_DB_BUILD
                                    )
                                    fr.geotower.data.workers.LocalDbBuildWorker.enqueue(
                                        workManager,
                                        mobile = mobilePack,
                                        radio = radioPack,
                                        country = activeCountry
                                    )
                                    startedAny = true
                                }
                                if (detectedTargets.isNotEmpty()) {
                                    DatabaseBulkUpdate.enqueueDetailed(workManager, detectedTargets)
                                    startedAny = true
                                }
                                if (!startedAny) {
                                    queuedBulkUpdateTargets = emptyList()
                                    scope.launch {
                                        fr.geotower.data.api.DownloadManifestRepository.clearCache()
                                        checkBulkUpdates()
                                    }
                                }
                            }
                        },
                        enabled = !isAnyBulkActionRunning && (
                            localBuildNeeded ||
                                (canTriggerLocalBuild && AppConfig.blockServerDatabase()) ||
                                (allDatabasesUpToDate != true &&
                                    (!isCheckingBulkUpdates || queuedBulkUpdateTargets.isNotEmpty()))
                            ),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = sizing.component(50.dp)),
                        shape = RoundedCornerShape(sizing.component(12.dp)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = updateAllButtonContainerColor,
                            contentColor = updateAllButtonContentColor,
                            disabledContainerColor = updateAllButtonContainerColor,
                            disabledContentColor = updateAllButtonContentColor
                        )
                    ) {
                        if (isAnyBulkActionRunning || (isCheckingBulkUpdates && queuedBulkUpdateTargets.isEmpty() && !localBuildNeeded)) {
                            CircularWavyProgressIndicator(
                                modifier = Modifier.size(sizing.component(20.dp)),
                                color = updateAllButtonContentColor
                            )
                        } else {
                            Icon(
                                imageVector = if (!localBuildNeeded && allDatabasesUpToDate == true) Icons.Default.CheckCircle else Icons.Default.CloudDownload,
                                contentDescription = null
                            )
                        }
                        Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                        Text(
                            text = when {
                                isAnyBulkActionRunning -> stringResource(R.string.database_update_all_running)
                                !localBuildNeeded && allDatabasesUpToDate == true -> stringResource(R.string.database_update_all_none)
                                hasMissingDatabases && hasDatabaseUpdates ->
                                    stringResource(R.string.database_download_and_update_all_action)
                                hasMissingDatabases -> stringResource(R.string.database_download_all_action)
                                isCheckingBulkUpdates && queuedBulkUpdateTargets.isEmpty() && !localBuildNeeded ->
                                    stringResource(R.string.database_update_all_checking)
                                else -> stringResource(R.string.database_update_all_action)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isCheckingBulkUpdates || isAnyBulkActionRunning) {
                        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    if (displayedBulkUpdateTargets.isNotEmpty() || localBuildNeeded || isLocalBuildRunning) {
                        Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
                        Text(
                            text = stringResource(R.string.database_update_all_queue_title),
                            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                            fontWeight = FontWeight.Bold
                        )
                        if (localBuildNeeded || isLocalBuildRunning) {
                            val localBuildInfo = localBuildWorkInfos.firstOrNull { !it.state.isFinished }
                            val localBuildProgress = (localBuildInfo?.progress?.getInt(
                                fr.geotower.data.workers.LocalDbBuildWorker.KEY_PROGRESS,
                                0
                            ) ?: 0).coerceIn(0, 100)
                            val localBuildStatus = when (localBuildInfo?.state) {
                                androidx.work.WorkInfo.State.RUNNING ->
                                    stringResource(R.string.database_update_all_download_progress, localBuildProgress)
                                androidx.work.WorkInfo.State.ENQUEUED,
                                androidx.work.WorkInfo.State.BLOCKED ->
                                    stringResource(R.string.database_update_all_download_waiting)
                                else -> if (localBuildHasMissing) {
                                    stringResource(R.string.database_update_all_download_ready)
                                } else {
                                    stringResource(R.string.database_update_all_update_ready)
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = sizing.spacing(8.dp))
                            ) {
                                Text(
                                    text = stringResource(R.string.appstrings_local_build_title),
                                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (localBuildHasMissing) {
                                        stringResource(R.string.database_update_all_download_type)
                                    } else {
                                        stringResource(R.string.database_update_all_update_type)
                                    },
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = localBuildStatus,
                                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (localBuildInfo != null) {
                                    LinearWavyProgressIndicator(
                                        progress = { localBuildProgress / 100f },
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
                        displayedBulkUpdateTargets.forEach { targetAction ->
                            val target = targetAction.target
                            // Les WorkInfo terminés peuvent rester dans l'historique WorkManager.
                            // Ils ne doivent pas être associés à une nouvelle base détectée comme
                            // manquante ou obsolète, sinon elle apparaît à tort comme terminée.
                            val workInfo = allDbDownloadWorkInfos.firstOrNull { info ->
                                matchesTargetAction(info, targetAction) && info.state == androidx.work.WorkInfo.State.RUNNING
                            } ?: allDbDownloadWorkInfos.firstOrNull { info ->
                                matchesTargetAction(info, targetAction) && !info.state.isFinished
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
                                    text = labelFor(targetAction),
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
            val defaultCountry by fr.geotower.data.db.DatabaseCountryStore.defaultCountryState
            val orderedCountries = if (defaultCountry == fr.geotower.data.db.DatabaseCountry.CA) {
                listOf(fr.geotower.data.db.DatabaseCountry.CA, fr.geotower.data.db.DatabaseCountry.FR)
            } else {
                listOf(fr.geotower.data.db.DatabaseCountry.FR, fr.geotower.data.db.DatabaseCountry.CA)
            }
            orderedCountries.forEach { country ->
                val isCa = country == fr.geotower.data.db.DatabaseCountry.CA
                val anchor = if (isCa) ANCHOR_DB_MOBILE_CA else ANCHOR_DB_MOBILE
                val titleSuffix = if (isCa) " (Canada — ISDE)" else " (France — ANFR)"
                Box(modifier = cardAnchor(anchor).fillMaxWidth()) {
                    fr.geotower.ui.components.DatabaseDownloadCard(
                        useOneUi = useOneUi,
                        shape = shape,
                        border = border,
                        bubbleColor = bubbleColor,
                        title = "${stringResource(R.string.settings_database_online_title)}$titleSuffix",
                        refreshState = refreshState,
                        disableDownloadAction = disableIndividualDownloads,
                        country = country
                    )
                }

                Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
            }
        }

        // Base v11 unifiée : les données Radio/TV/FH/Privé sont incluses dans geotower_fr.db.
        // La carte RadioDatabaseDownloadCard séparée n'est plus affichée.

        // Génération locale : affichée uniquement quand le cran choisi génère la base localement
        // (et que l'appareil est éligible). Placée AU-DESSUS des cartes eNB et sites en panne pour
        // rester en tête des actions de données. En source serveur, elle est masquée.
        if (showLocalBuildCard) {
            Box(modifier = cardAnchor(ANCHOR_DB_LOCAL_BUILD).fillMaxWidth()) {
                fr.geotower.ui.components.LocalDbBuildCard(
                    useOneUi = useOneUi,
                    shape = shape,
                    border = border,
                    bubbleColor = bubbleColor,
                    refreshState = refreshState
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
        }
    }

}

