@file:OptIn(ExperimentalMaterial3Api::class)
package fr.geotower.ui.screens.about

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.ImageView
import androidx.compose.ui.platform.UriHandler
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavController
import fr.geotower.data.api.LiveDatabaseDataset
import fr.geotower.data.api.LiveDatabaseStatus
import fr.geotower.data.outages.OutageLocalConfig
import fr.geotower.data.outages.OutageServerInfo
import fr.geotower.ui.components.DatabaseRefreshMembership
import fr.geotower.ui.components.DatabaseRefreshTimeout
import fr.geotower.ui.components.DatabaseSectionRefreshButton
import fr.geotower.data.api.ApiEndpoints
import fr.geotower.data.api.ApiServer
import fr.geotower.ui.components.ApiServerDbVersionInfo
import fr.geotower.ui.components.ApiServersDatabaseVersionsCard
import fr.geotower.ui.components.fetchApiServerDbVersionInfo
import fr.geotower.ui.components.AppLogoImage
import fr.geotower.ui.components.GeoTowerBackTopBar
import fr.geotower.ui.components.SafeClick
import fr.geotower.ui.components.rememberDatabaseRefreshState
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.ui.adaptive.adaptiveReadableWidth
import fr.geotower.utils.AboutPagePrefs
import fr.geotower.utils.AppConfig
import fr.geotower.utils.AppDistribution
import fr.geotower.utils.AppIconManager
import fr.geotower.utils.AppLogoDrawingResources
import fr.geotower.utils.AppLogger
import fr.geotower.utils.LocalizedDateLabels
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.NewReleases as FilledNewReleases
import android.database.sqlite.SQLiteDatabase
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import fr.geotower.ui.components.PageScrollEdgeButtons
import fr.geotower.ui.components.geoTowerFadingEdge
import fr.geotower.ui.components.pageScrollbar
import fr.geotower.ui.components.rememberLocalDbBuildStatus
import fr.geotower.ui.components.rememberSafeClick
import fr.geotower.utils.PageScrollPrefs
import fr.geotower.utils.PreferenceStores
import fr.geotower.ui.navigation.ROOT_FALLBACK_ROUTE
import fr.geotower.ui.navigation.rememberSafeBackNavigation
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import fr.geotower.R

private const val TAG_ABOUT = "GeoTower"

/** Seul participant à l'actualisation de la section « Versions » (cf. DatabaseRefreshMembership). */
private const val VERSIONS_REFRESH_ID = "about_versions"

// Les parties de la page sont désignées par leur indice dans AboutPagePrefs.sections : c'est aussi
// celui de leur ancre de défilement et de leur entrée de menu. Deux d'entre elles sont nommées, le
// suivi du défilement les traitant à part (voir AboutScreen).
private const val VERSIONS_SECTION = 4
private const val DEVELOPMENT_SECTION = 5

private enum class AboutSidePane {
    Diagnostic,
    Histories,
    Terms,
    Changelogs
}

@Composable
fun AboutScreen(navController: NavController) {

    val safeClick = rememberSafeClick()
    val safeBackNavigation = rememberSafeBackNavigation(navController, fallbackRoute = ROOT_FALLBACK_ROUTE)

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val sectionBringIntoViewRequesters = remember { List(AboutPagePrefs.sections.size) { BringIntoViewRequester() } }
    val sectionContentPositions = remember { mutableStateMapOf<Int, Float>() }
    val sectionContentHeights = remember { mutableStateMapOf<Int, Float>() }
    var scrollViewportTop by remember { mutableFloatStateOf(0f) }
    var scrollViewportHeight by remember { mutableFloatStateOf(0f) }

    // --- 1. LECTURE RÉACTIVE DU THÈME (Comme sur l'accueil) ---
    val themeMode by AppConfig.themeMode
    val isSystemDark = isSystemInDarkTheme()
    val isDark = (themeMode == 2) || (themeMode == 0 && isSystemDark)

    // --- 2. CONFIGURATION ONE UI DYNAMIQUE ---
    val useOneUi = AppConfig.useOneUiDesign

    val cardShape = if (useOneUi) RoundedCornerShape(28.dp) else RoundedCornerShape(12.dp)

    // Couleur de fond dynamique pour l'écran
    val mainBgColor = if (isDark) Color.Black else MaterialTheme.colorScheme.background

    // Couleur des bulles/cartes selon le mode (One UI utilise un gris anthracite en sombre)
    val bubbleBaseColor = if (useOneUi) {
        if (isDark) Color(0xFF212121) else MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f) // Style classique
    }

    val sizing = LocalGeoTowerUiStyle.current.sizing

    val txtVersion = stringResource(R.string.appstrings_version)
    val txtUnknown = stringResource(R.string.appstrings_unknown)

    // --- RÉCUPÉRATION DE VERSION ---
    val appVersion = remember(txtVersion, txtUnknown) {
        try {
            val packageManager = context.packageManager
            val packageInfo = packageManager.getPackageInfo(context.packageName, 0)
            "$txtVersion ${packageInfo.versionName}"
        } catch (e: Exception) {
            "$txtVersion $txtUnknown"
        }
    }

    val appTitle = "GeoTower"
    val logoResId by AppIconManager.currentIconRes
    val appLogoDrawingChoice by AppConfig.appLogoDrawingChoice
    val displayLogoResId = AppLogoDrawingResources.resolve(appLogoDrawingChoice, logoResId, isDark)
    val isWideScreen = fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo.current.supportsSplitPane ||
        minOf(configuration.screenWidthDp, configuration.screenHeightDp) >= 600
    val splitDisplay = AppConfig.splitDisplayEnabled(
        style = AppConfig.effectiveDisplayStyle(),
        smallestDimensionDp = minOf(configuration.screenWidthDp, configuration.screenHeightDp)
    )
    var activeSidePane by rememberSaveable { mutableStateOf<AboutSidePane?>(null) }
    val isSidePaneActive = activeSidePane != null && splitDisplay
    val adaptiveInfoForSplit = fr.geotower.ui.adaptive.LocalGeoTowerAdaptiveInfo.current
    val preferredLeftFraction = if (adaptiveInfoForSplit.isBookPosture || adaptiveInfoForSplit.isSeparatingFold) {
        adaptiveInfoForSplit.preferredLeftPaneFraction(0.5f)
    } else {
        0.5f
    }
    val leftPaneWidthFraction by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isSidePaneActive) preferredLeftFraction else 1f,
        animationSpec = tween(durationMillis = 400, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "about_split_anim"
    )
    LaunchedEffect(splitDisplay) {
        if (!splitDisplay) activeSidePane = null
    }
    val openSidePane: (AboutSidePane, String) -> Unit = { pane, route ->
        if (splitDisplay) {
            activeSidePane = pane
        } else {
            navController.navigate(route)
        }
    }
    val openDiagnostic: () -> Unit = { openSidePane(AboutSidePane.Diagnostic, "diagnostic") }

    // Parties retirées depuis « Personnalisation des pages » : elles quittent la page ET son menu
    // latéral, sinon on proposerait d'aller à une section qui n'existe plus.
    val prefs = remember(context) { context.getSharedPreferences(PreferenceStores.APP, Context.MODE_PRIVATE) }
    val visibleSections = remember(prefs) { AboutPagePrefs.visibleSections(prefs) }

    // Toutes les parties d'un bloc, ou une seule à la fois. Ce choix est propre à la page — bascule
    // dans la barre du haut (ou dans l'en-tête sur grand écran), et interrupteur dans
    // « Personnalisation des pages » > « À propos ». Il ne suit PAS le mode de navigation des
    // réglages : les deux pages se règlent chacune de leur côté.
    var isScrollingPage by remember { mutableStateOf(AboutPagePrefs.scrolling.read(prefs)) }

    var activeSectionIndex by remember { mutableIntStateOf(visibleSections.firstOrNull() ?: 0) }
    // Téléphone en « une partie à la fois » : null = accueil des parties, sinon la partie occupe la
    // page. Sur grand écran, c'est la barre latérale qui choisit (`activeSectionIndex`). Saveable :
    // une rotation ne doit pas renvoyer sur l'accueil.
    var openedSection by rememberSaveable { mutableStateOf<Int?>(null) }
    val phoneOpenedSection = openedSection?.takeIf { !isScrollingPage && !isWideScreen && it in visibleSections }

    val menuItems = listOf(
        Triple(stringResource(R.string.appstrings_about_presentation), Icons.Outlined.Info, 0),
        Triple(stringResource(R.string.appstrings_about_new), Icons.Outlined.NewReleases, 1),
        Triple(stringResource(R.string.appstrings_privacy_category), Icons.Outlined.Lock, 2),
        Triple(stringResource(R.string.appstrings_about_sources), Icons.Outlined.Folder, 3),
        Triple(stringResource(R.string.appstrings_about_versions_title), Icons.Outlined.Storage, 4),
        Triple(stringResource(R.string.appstrings_about_dev), Icons.Default.EditNote, 5)
    ).filter { it.third in visibleSections }

    fun openPhoneSection(index: Int?) {
        openedSection = index
        // La barre latérale du grand écran repart de la même partie si l'appareil se déplie.
        if (index != null) activeSectionIndex = index
        scope.launch { scrollState.scrollTo(0) }
    }

    // Même bascule que dans les réglages, mais pour cette page seule. La préférence est écrite tout
    // de suite : sans ça, la page rouvrirait dans l'autre mode au prochain passage.
    fun setScrollingPage(enabled: Boolean) {
        isScrollingPage = enabled
        AboutPagePrefs.scrolling.write(prefs.edit(), enabled).apply()
        openedSection = null
        scope.launch { scrollState.scrollTo(0) }
    }

    // Un cran par appui sur « retour » : refermer la partie ouverte (téléphone), puis quitter.
    BackHandler(enabled = !isSidePaneActive && (phoneOpenedSection != null || !safeBackNavigation.isLocked)) {
        if (phoneOpenedSection != null) openPhoneSection(null) else safeBackNavigation.navigateBack()
    }

    suspend fun alignAnchorToViewportTop(anchorContentY: Float?) {
        if (anchorContentY == null || anchorContentY.isNaN() || scrollState.maxValue <= 0) return
        val target = anchorContentY.roundToInt().coerceIn(0, scrollState.maxValue)
        scrollState.animateScrollTo(target)
    }

    val sectionContentSnapshot = sectionContentPositions.toMap()
    val sectionHeightSnapshot = sectionContentHeights.toMap()
    val sectionAnchorModifiers = sectionBringIntoViewRequesters.mapIndexed { index, requester ->
        Modifier
            .bringIntoViewRequester(requester)
            .onGloballyPositioned { coordinates ->
                sectionContentPositions[index] =
                    coordinates.positionInRoot().y - scrollViewportTop + scrollState.value
                sectionContentHeights[index] = coordinates.size.height.toFloat()
            }
    }

    // La section active doit rester atteignable : masquer celle qui l'était renvoie sur la première
    // partie encore affichée.
    LaunchedEffect(visibleSections) {
        if (activeSectionIndex !in visibleSections) {
            activeSectionIndex = visibleSections.firstOrNull() ?: 0
        }
    }

    // --- LOGIQUE DE SYNCHRONISATION FLUIDE ---
    // Ce suivi ne sert qu'à surligner l'entrée du menu latéral : inutile sans barre latérale.
    if (isScrollingPage && isWideScreen) {
        LaunchedEffect(scrollState.value, sectionContentSnapshot, sectionHeightSnapshot, scrollViewportHeight, visibleSections) {
            if (visibleSections.isEmpty()) return@LaunchedEffect
            val sortedSections = sectionContentSnapshot
                .filterKeys { it in visibleSections }
                .toList()
                .sortedBy { it.second }

            if (sortedSections.size >= menuItems.size && sectionHeightSnapshot.size >= menuItems.size) {
                val viewportHeight = scrollViewportHeight.coerceAtLeast(1f)
                val viewportStart = scrollState.value.toFloat()
                val viewportEnd = viewportStart + viewportHeight
                val focusStart = viewportStart + viewportHeight * 0.18f
                val focusEnd = viewportStart + viewportHeight * 0.82f
                // -1 quand la partie est masquée : aucune position ne porte cet indice, les deux
                // cas particuliers ci-dessous s'éteignent d'eux-mêmes.
                val versionsIndex = if (VERSIONS_SECTION in visibleSections) VERSIONS_SECTION else -1
                val developmentIndex = visibleSections.last()

                fun isSectionFullyVisible(index: Int): Boolean {
                    val sectionStart = sectionContentSnapshot[index]
                    val sectionEnd = sectionStart?.plus(sectionHeightSnapshot[index] ?: 0f)
                    return sectionStart != null &&
                        sectionEnd != null &&
                        sectionStart >= viewportStart - 1f &&
                        sectionEnd <= viewportEnd + 1f
                }

                val isVersionsFullyVisible = isSectionFullyVisible(versionsIndex)
                val isDevelopmentFullyVisible = isSectionFullyVisible(developmentIndex)

                val nextSection = if (scrollState.value <= 2) {
                    sortedSections.first().first
                } else if (isVersionsFullyVisible && (activeSectionIndex < versionsIndex || !isDevelopmentFullyVisible)) {
                    versionsIndex
                } else if (isDevelopmentFullyVisible) {
                    developmentIndex
                } else {
                    sortedSections
                        .mapIndexed { sectionIndex, section ->
                            val sectionStart = section.second
                            val measuredEnd = sectionStart + (sectionHeightSnapshot[section.first] ?: 0f)
                            val nextStart = sortedSections.getOrNull(sectionIndex + 1)?.second
                            val sectionEnd = maxOf(measuredEnd, nextStart ?: measuredEnd)
                            val focusOverlap = (minOf(sectionEnd, focusEnd) - maxOf(sectionStart, focusStart))
                                .coerceAtLeast(0f)
                            val visibleOverlap = (minOf(sectionEnd, viewportEnd) - maxOf(sectionStart, viewportStart))
                                .coerceAtLeast(0f)
                            val titleBonus = if (sectionStart in viewportStart..viewportEnd) viewportHeight * 0.18f else 0f
                            val score = focusOverlap * 2f + visibleOverlap * 0.5f + titleBonus
                            section.first to score
                        }
                        .maxByOrNull { it.second }
                        ?.first
                        ?: activeSectionIndex
                }

                if (activeSectionIndex != nextSection) {
                    activeSectionIndex = nextSection
                }
            } else {
                sectionContentSnapshot
                    .filterKeys { it in visibleSections }
                    .minByOrNull { it.value }
                    ?.key
                    ?.let { activeSectionIndex = it }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (logoResId == 0) AppIconManager.getLogoResId(context)
    }

    Scaffold(
        containerColor = mainBgColor, // Utilisation de la couleur de fond dynamique
        // Même raison que dans les réglages : la route enveloppe déjà l'écran dans le padding du
        // Scaffold racine, donc sans barre supérieure (grand écran) l'inset de la barre d'état
        // était appliqué deux fois.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!isWideScreen) {
                AboutTopBar(
                    title = phoneOpenedSection
                        ?.let { section -> menuItems.firstOrNull { it.third == section }?.first }
                        ?: stringResource(R.string.appstrings_about),
                    onBack = {
                        if (phoneOpenedSection != null) openPhoneSection(null)
                        else safeBackNavigation.navigateBack()
                    },
                    isScrollingPage = isScrollingPage,
                    onToggleScrollingPage = {
                        safeClick("about_scrolling_page") { setScrollingPage(!isScrollingPage) }
                    }
                )
            }
        }
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth(leftPaneWidthFraction).fillMaxHeight()) {
        // 🚀 NOUVEL AFFICHAGE QUI UTILISE LE COMPOSANT COMMUN
        fr.geotower.ui.components.ResponsiveDualPaneLayout(
            // 🚨 CORRECTION 1 : Seulement le topPadding pour passer sous la barre
            modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
            isSidebarAllowed = !isSidePaneActive,
            // ✅ AJOUT : onCloseSidebar
            sidebar = { width, onCloseSidebar ->
                // Même garde que dans les Réglages : la colonne défile, sinon les dernières entrées
                // sont rognées dès que le contenu dépasse (échelle 120 %, traductions longues).
                val sidebarScrollState = rememberScrollState()
                Row(modifier = Modifier.width(width).fillMaxHeight().background(mainBgColor)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(sidebarScrollState)
                            // Même resserrage que l'en-tête du volet de contenu, pour que la ligne
                            // retour/menu et le titre restent sur le même axe.
                            .padding(
                                top = sizing.spacing(4.dp),
                                bottom = sizing.spacing(24.dp) + fr.geotower.ui.components.geoTowerBottomContentPadding()
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { safeBackNavigation.navigateBack() },
                                enabled = !safeBackNavigation.isLocked,
                                modifier = Modifier.padding(start = sizing.spacing(8.dp))
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.appstrings_back), tint = MaterialTheme.colorScheme.onSurface)
                            }
                            // ✅ RETOUR DU BOUTON MENU
                            IconButton(onClick = onCloseSidebar, modifier = Modifier.padding(end = sizing.spacing(8.dp))) {
                                Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.appstrings_close_menu), tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))

                        menuItems.forEach { (title, icon, index) ->
                            AboutNavigationMenuItem(
                                title = title,
                                icon = icon,
                                isSelected = activeSectionIndex == index,
                                isDark = isDark,
                                useOneUi = useOneUi,
                                onClick = {
                                    activeSectionIndex = index
                                    if (isScrollingPage) {
                                        scope.launch {
                                            sectionBringIntoViewRequesters[index].bringIntoView()
                                            kotlinx.coroutines.delay(80)
                                            alignAnchorToViewportTop(sectionContentPositions[index])
                                        }
                                    } else {
                                        // Page non défilante : la nouvelle section remplace
                                        // l'ancienne, on repart de son début (sinon on hérite du
                                        // défilement précédent, possible dans ce mode aussi).
                                        scope.launch { scrollState.scrollTo(0) }
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(8.dp)),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                        AboutNavigationMenuItem(
                            title = stringResource(R.string.appstrings_settings_title),
                            icon = Icons.Outlined.Settings,
                            isSelected = false,
                            isDark = isDark,
                            useOneUi = useOneUi,
                            onClick = {
                                safeClick {
                                    try {
                                        val currentDestinationId = navController.currentDestination?.id
                                        navController.navigate("settings") {
                                            launchSingleTop = true
                                            if (currentDestinationId != null) {
                                                popUpTo(currentDestinationId) {
                                                    inclusive = true
                                                }
                                            }
                                        }
                                    } catch (e: IllegalArgumentException) {
                                        AppLogger.w(TAG_ABOUT, "Settings navigation failed", e)
                                        safeBackNavigation.navigateBack()
                                    }
                                }
                            }
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Text(
                            text = appVersion,
                            style = sizing.textStyle(MaterialTheme.typography.labelSmall),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(16.dp)),
                            textAlign = TextAlign.Center
                        )
                    }
                    VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            },
            content = { isExpanded, isSidebarVisible, onToggleSidebar ->
                Column(modifier = Modifier.fillMaxSize().background(mainBgColor)) {

                    // --- EN-TÊTE TABLETTE ---
                    if (isExpanded) {
                        // Marges serrées, comme dans les réglages : la bande est déjà repoussée
                        // sous la barre d'état et sa hauteur est imposée par les boutons.
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(4.dp), bottom = sizing.spacing(8.dp)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedVisibility(
                                visible = !isSidebarVisible && !isSidePaneActive,
                                enter = fadeIn(animationSpec = tween(300)) + expandHorizontally(),
                                exit = fadeOut(animationSpec = tween(200)) + shrinkHorizontally()
                            ) {
                                IconButton(
                                    onClick = onToggleSidebar,
                                    modifier = Modifier.padding(start = sizing.spacing(8.dp))
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.appstrings_open_menu), tint = MaterialTheme.colorScheme.onSurface)
                                }
                            }

                            AnimatedVisibility(
                                visible = isSidePaneActive,
                                enter = fadeIn(animationSpec = tween(300)) + expandHorizontally(),
                                exit = fadeOut(animationSpec = tween(200)) + shrinkHorizontally()
                            ) {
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

                            AnimatedVisibility(
                                visible = isSidebarVisible,
                                enter = fadeIn(animationSpec = tween(300)) + expandHorizontally(),
                                exit = fadeOut(animationSpec = tween(200)) + shrinkHorizontally()
                            ) {
                                // La bascule de droite est toujours là : sans le bouton de menu, il
                                // faut la même largeur à gauche pour garder le titre centré.
                                Spacer(modifier = Modifier.width(sizing.spacing(56.dp)))
                            }

                            Text(
                                text = stringResource(R.string.appstrings_about),
                                style = sizing.textStyle(MaterialTheme.typography.headlineSmall),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center
                            )

                            AboutScrollingModeButton(
                                isScrollingPage = isScrollingPage,
                                onClick = {
                                    safeClick("about_scrolling_page") { setScrollingPage(!isScrollingPage) }
                                },
                                modifier = Modifier.padding(end = sizing.spacing(8.dp))
                            )
                        }
                    }

                    // --- CONTENU DE LA PAGE ---
                    Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { coordinates ->
                                scrollViewportTop = coordinates.positionInRoot().y
                                scrollViewportHeight = coordinates.size.height.toFloat()
                            }
                            // Le défilement vaut pour TOUS les modes : même en « une partie à la
                            // fois », une section (Nouveautés, Sources…) peut dépasser la hauteur
                            // d'écran, et sans défilement son bas serait inatteignable.
                            .geoTowerFadingEdge(scrollState)
                            .pageScrollbar(PageScrollPrefs.ABOUT, scrollState)
                            .verticalScroll(scrollState)
                            .padding(
                                start = sizing.spacing(if (isExpanded) 48.dp else 24.dp),
                                end = sizing.spacing(if (isExpanded) 48.dp else 24.dp),
                                bottom = fr.geotower.ui.components.geoTowerBottomContentPadding()
                            ),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (isScrollingPage) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth().adaptiveReadableWidth()
                            ) {
                                AllAboutContent(
                                    appTitle = appTitle,
                                    appVersion = appVersion,
                                    logoResId = displayLogoResId,
                                    cardShape = cardShape,
                                    bubbleColor = bubbleBaseColor,
                                    visibleSections = visibleSections,
                                    sectionModifiers = sectionAnchorModifiers,
                                    onOpenHistories = {
                                        openSidePane(AboutSidePane.Histories, "histories")
                                    },
                                    onOpenDiagnostic = {
                                        openDiagnostic()
                                    },
                                    onOpenTerms = {
                                        openSidePane(AboutSidePane.Terms, "terms")
                                    },
                                    onOpenChangelogs = {
                                        openSidePane(AboutSidePane.Changelogs, "changelogs")
                                    }
                                )
                                Spacer(modifier = Modifier.height(sizing.spacing(60.dp)))
                            }
                        } else if (isExpanded) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (activeSectionIndex in visibleSections) {
                                    AboutSectionContent(
                                        section = activeSectionIndex,
                                        appTitle = appTitle,
                                        appVersion = appVersion,
                                        logoResId = displayLogoResId,
                                        cardShape = cardShape,
                                        bubbleColor = bubbleBaseColor,
                                        onOpenHistories = { openSidePane(AboutSidePane.Histories, "histories") },
                                        onOpenDiagnostic = { openDiagnostic() },
                                        onOpenTerms = { openSidePane(AboutSidePane.Terms, "terms") },
                                        onOpenChangelogs = { openSidePane(AboutSidePane.Changelogs, "changelogs") }
                                    )
                                }
                            }
                        } else {
                            // Téléphone : pas de barre latérale, donc l'accueil des parties tient ce
                            // rôle, et la partie choisie occupe ensuite la page.
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (phoneOpenedSection == null) {
                                    AboutSectionsHome(
                                        sections = menuItems,
                                        onSectionClick = { openPhoneSection(it) },
                                        onShowAll = { setScrollingPage(true) },
                                        cardShape = cardShape,
                                        bubbleColor = bubbleBaseColor,
                                        useOneUi = useOneUi,
                                        safeClick = safeClick
                                    )
                                } else {
                                    AboutSectionContent(
                                        section = phoneOpenedSection,
                                        appTitle = appTitle,
                                        appVersion = appVersion,
                                        logoResId = displayLogoResId,
                                        cardShape = cardShape,
                                        bubbleColor = bubbleBaseColor,
                                        onOpenHistories = { openSidePane(AboutSidePane.Histories, "histories") },
                                        onOpenDiagnostic = { openDiagnostic() },
                                        onOpenTerms = { openSidePane(AboutSidePane.Terms, "terms") },
                                        onOpenChangelogs = { openSidePane(AboutSidePane.Changelogs, "changelogs") }
                                    )
                                }
                                Spacer(modifier = Modifier.height(sizing.spacing(60.dp)))
                            }
                        }
                    }
                    // Le contenu défile dans tous les modes : les aides au défilement suivent.
                    PageScrollEdgeButtons(PageScrollPrefs.ABOUT, scrollState)
                    }
                }
            }
        )
            }
            fr.geotower.ui.screens.emitters.AnimatedSplitPane(visible = isSidePaneActive) {
                Box(modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding())) {
                    when (activeSidePane) {
                        AboutSidePane.Diagnostic -> fr.geotower.ui.screens.diagnostic.DiagnosticScreen(
                            navController = navController,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null }
                        )
                        AboutSidePane.Histories -> fr.geotower.ui.screens.settings.HistoriesScreen(
                            onNavigateBack = { activeSidePane = null },
                            onOpenPhotoUploadHistory = { navController.navigate("histories?pane=photo_upload_history") },
                            onOpenPhotoReports = { navController.navigate("histories?pane=photo_reports") },
                            onOpenShareHistory = { navController.navigate("histories?pane=share_history") },
                            onOpenNotificationHistory = { navController.navigate("histories?pane=notification_history") },
                            onOpenTripHistory = { navController.navigate("histories?pane=trip_history") }
                        )
                        AboutSidePane.Terms -> fr.geotower.ui.screens.terms.TermsScreen(
                            navController = navController,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null }
                        )
                        AboutSidePane.Changelogs -> ChangelogHistoryScreen(
                            navController = navController,
                            isSplitScreen = true,
                            onCloseSplitScreen = { activeSidePane = null }
                        )
                        null -> Unit
                    }
                }
            }
        }
    }
}

// ============================================================
// COMPOSANT MENU DE NAVIGATION (FOLD)
// ============================================================

@Composable
fun AboutNavigationMenuItem(title: String, icon: ImageVector, isSelected: Boolean, isDark: Boolean, useOneUi: Boolean, onClick: () -> Unit) {
    // Si One UI est activé, on utilise la couleur primaire en fond comme pour les switchs
    val bgColor = if (isSelected) {
        if (useOneUi) MaterialTheme.colorScheme.primaryContainer else {
            if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f)
        }
    } else Color.Transparent

    val contentColor = if (isSelected) {
        if (useOneUi) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
    } else {
        if (isDark) Color.White.copy(alpha = 0.7f) else Color.Black.copy(alpha = 0.7f)
    }

    val shape = if (useOneUi) RoundedCornerShape(16.dp) else RoundedCornerShape(12.dp)
    val sizing = LocalGeoTowerUiStyle.current.sizing

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(4.dp)),
        shape = shape,
        color = bgColor
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = contentColor, modifier = Modifier.size(sizing.component(24.dp)))
            Spacer(modifier = Modifier.width(sizing.spacing(16.dp)))
            Text(title, style = sizing.textStyle(MaterialTheme.typography.bodyLarge), fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = contentColor)
        }
    }
}

@Composable
fun AboutTopBar(
    title: String,
    onBack: () -> Unit,
    isScrollingPage: Boolean,
    onToggleScrollingPage: () -> Unit
) {
    GeoTowerBackTopBar(
        title = title,
        onBack = onBack,
        actions = {
            AboutScrollingModeButton(isScrollingPage = isScrollingPage, onClick = onToggleScrollingPage)
        }
    )
}

/**
 * Bascule « toutes les parties à la suite » ↔ « une partie à la fois », comme celle des réglages :
 * l'icône montre le mode vers lequel on part, pas celui où l'on est.
 */
@Composable
private fun AboutScrollingModeButton(
    isScrollingPage: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = if (isScrollingPage) Icons.Outlined.Dashboard else Icons.Outlined.ViewAgenda,
            contentDescription = stringResource(R.string.appstrings_about_scrolling_title),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Accueil des parties sur téléphone, quand la page n'est pas défilante : un bouton par partie, puis
 * la partie choisie occupe la page. C'est le pendant de la barre latérale du grand écran, qui n'a
 * pas sa place sur un écran étroit.
 */
@Composable
private fun AboutSectionsHome(
    sections: List<Triple<String, ImageVector, Int>>,
    onSectionClick: (Int) -> Unit,
    onShowAll: () -> Unit,
    cardShape: Shape,
    bubbleColor: Color,
    useOneUi: Boolean,
    safeClick: SafeClick
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val cardBg = if (useOneUi) bubbleColor else Color.Transparent
    val cardBorder = if (useOneUi) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

    Column(modifier = Modifier.fillMaxWidth().padding(top = sizing.spacing(8.dp))) {
        sections.forEach { (title, icon, index) ->
            Surface(
                onClick = { safeClick("about_section_$index") { onSectionClick(index) } },
                shape = cardShape,
                border = cardBorder,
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
                    Text(
                        text = title,
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(sizing.component(24.dp))
                    )
                }
            }
            Spacer(Modifier.height(sizing.spacing(12.dp)))
        }
        // Le même raccourci que sur l'accueil des réglages : repasser la page en défilement d'un
        // seul geste, sans aller chercher la bascule de la barre du haut.
        TextButton(onClick = onShowAll, modifier = Modifier.fillMaxWidth()) {
            Icon(
                imageVector = Icons.Outlined.ViewAgenda,
                contentDescription = null,
                modifier = Modifier.size(sizing.component(20.dp))
            )
            Spacer(Modifier.width(sizing.spacing(8.dp)))
            Text(
                text = stringResource(R.string.appstrings_about_scrolling_title),
                style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ============================================================
// CONTENU DES SECTIONS À PROPOS
// ============================================================

/**
 * Toutes les parties de la page à la suite, dans l'ordre de lecture.
 *
 * [visibleSections] porte les indices retenus : une partie masquée n'émet rien, et l'espacement qui
 * la précédait disparaît avec elle — sinon la page garderait des trous là où il n'y a plus rien.
 */
@Composable
fun AllAboutContent(
    appTitle: String,
    appVersion: String,
    logoResId: Int,
    cardShape: Shape,
    bubbleColor: Color,
    visibleSections: List<Int> = AboutPagePrefs.sections.indices.toList(),
    sectionModifiers: List<Modifier> = List(AboutPagePrefs.sections.size) { Modifier },
    onOpenHistories: () -> Unit = {},
    onOpenDiagnostic: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenChangelogs: () -> Unit = {}
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    visibleSections.forEachIndexed { position, section ->
        if (position > 0) {
            // Le développement reste collé aux versions : c'est une signature, pas une section de
            // plus. Toutes les autres gardent leur respiration de 48.dp.
            Spacer(modifier = Modifier.height(sizing.spacing(if (section == DEVELOPMENT_SECTION) 16.dp else 48.dp)))
        }
        Column(
            modifier = sectionModifiers[section].fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AboutSectionContent(
                section = section,
                appTitle = appTitle,
                appVersion = appVersion,
                logoResId = logoResId,
                cardShape = cardShape,
                bubbleColor = bubbleColor,
                onOpenHistories = onOpenHistories,
                onOpenDiagnostic = onOpenDiagnostic,
                onOpenTerms = onOpenTerms,
                onOpenChangelogs = onOpenChangelogs
            )
        }
    }
}

/** Une partie de la page « À propos », désignée par son indice dans [AboutPagePrefs.sections]. */
@Composable
private fun AboutSectionContent(
    section: Int,
    appTitle: String,
    appVersion: String,
    logoResId: Int,
    cardShape: Shape,
    bubbleColor: Color,
    onOpenHistories: () -> Unit,
    onOpenDiagnostic: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenChangelogs: () -> Unit = {}
) {
    when (section) {
        0 -> SectionPresentation(appTitle, appVersion, logoResId)
        1 -> SectionNouveautes(appVersion, cardShape, bubbleColor, onOpenChangelogs)
        2 -> SectionConfidentialite(cardShape, bubbleColor, onOpenHistories, onOpenTerms)
        3 -> SectionSources(cardShape, bubbleColor)
        VERSIONS_SECTION -> SectionVersions(cardShape, bubbleColor, onOpenDiagnostic)
        DEVELOPMENT_SECTION -> SectionDeveloppement()
    }
}

@Composable
fun SectionPresentation(appTitle: String, appVersion: String, logoResId: Int) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    AboutDrawableImage(resId = logoResId, modifier = Modifier.size(sizing.component(150.dp)).padding(top = sizing.spacing(16.dp)))
    Spacer(modifier = Modifier.height(sizing.spacing(16.dp)))
    Text(appTitle, style = sizing.textStyle(MaterialTheme.typography.headlineLarge), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    Text(appVersion, style = sizing.textStyle(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(modifier = Modifier.height(sizing.spacing(32.dp)))
    Text(
        text = stringResource(R.string.appstrings_about_intro),
        textAlign = TextAlign.Center,
        style = sizing.textStyle(MaterialTheme.typography.bodyLarge)
    )
}

@Composable
fun SectionNouveautes(
    appVersion: String,
    cardShape: Shape,
    bubbleColor: Color,
    onOpenChangelogs: () -> Unit = {}
) {
    val releaseNotes = currentReleaseNotes()
    val sizing = LocalGeoTowerUiStyle.current.sizing

    SectionTitle(stringResource(R.string.about_new_for_version, appVersion))
    Card(
        colors = CardDefaults.cardColors(containerColor = if (bubbleColor == Color.Transparent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else bubbleColor),
        shape = cardShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FilledNewReleases, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_latest_changes), style = sizing.textStyle(MaterialTheme.typography.titleSmall), fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

            releaseNotes.sections.forEach { section ->
                Text(section.title, style = sizing.textStyle(MaterialTheme.typography.labelLarge), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = sizing.spacing(8.dp), bottom = sizing.spacing(4.dp)))
                section.entries.forEach { entry ->
                    when (entry) {
                        is ReleaseNoteGroup -> {
                            Text(entry.title, style = sizing.textStyle(MaterialTheme.typography.bodyMedium), fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = sizing.spacing(8.dp), top = sizing.spacing(4.dp), bottom = sizing.spacing(2.dp)))
                            entry.items.forEach { item ->
                                Text("• $item", style = sizing.textStyle(MaterialTheme.typography.bodySmall), modifier = Modifier.padding(start = sizing.spacing(20.dp), top = sizing.spacing(1.dp), bottom = sizing.spacing(1.dp)))
                            }
                        }
                        is ReleaseNoteItem -> Text("• ${entry.text}", style = sizing.textStyle(MaterialTheme.typography.bodyMedium), modifier = Modifier.padding(start = sizing.spacing(8.dp), top = sizing.spacing(2.dp), bottom = sizing.spacing(2.dp)))
                    }
                }
                Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))

            }
        }
    }

    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
    OutlinedCard(
        onClick = onOpenChangelogs,
        shape = cardShape,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(14.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(sizing.component(26.dp))
            )
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.appstrings_changelogs_history_title),
                    style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.appstrings_changelogs_history_desc),
                    style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SectionSources(cardShape: Shape, bubbleColor: Color) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    SectionTitle(stringResource(R.string.appstrings_about_sources))
    val cardColor = if (bubbleColor == Color.Transparent) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else bubbleColor

    // ✅ On initialise le gestionnaire de liens
    val uriHandler = LocalUriHandler.current

    // Le contenu vit dans AboutDataSources.kt : un groupe par usage, dans l'ordre d'affichage.
    val groups = aboutSourceGroups()

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = cardShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
            groups.forEachIndexed { index, group ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(12.dp)), color = MaterialTheme.colorScheme.outlineVariant)
                }
                CreditItem(group.title, group.description)
                if (group.links.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                    group.links.forEach { link ->
                        val url = link.url ?: "https://${link.host}"
                        SourceDataLink(
                            label = link.label,
                            host = link.host,
                            onClick = {
                                try {
                                    uriHandler.openUri(url)
                                } catch (e: Exception) {
                                    AppLogger.w(TAG_ABOUT, "Failed to open link: $url", e)
                                }
                            }
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = sizing.spacing(12.dp)), color = MaterialTheme.colorScheme.outlineVariant)

            // Crédits : inspirations et emprunts, sans lien réseau associé.
            CreditItem(stringResource(R.string.appstrings_src_inspo), stringResource(R.string.appstrings_src_inspo_desc))
        }
    }
}

@Composable
fun SectionDeveloppement() {
    val uriHandler = LocalUriHandler.current
    SectionTitle(stringResource(R.string.appstrings_about_dev))
    ListItem(
        headlineContent = { Text(stringResource(R.string.appstrings_dev_credit)) },
        leadingContent = { Icon(imageVector = Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable {
            try {
                uriHandler.openUri(GEOTOWER_GITHUB_URL)
            } catch (e: Exception) {
                AppLogger.w(TAG_ABOUT, "Failed to open GitHub repository", e)
            }
        }
    )
}

// ============================================================
// UTILITAIRES
// ============================================================

@Composable
private fun SectionTitle(title: String) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Text(title, style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp)))
}

@Composable
private fun CreditItem(title: String, description: String) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column {
        Text(title, style = sizing.textStyle(MaterialTheme.typography.titleSmall), fontWeight = FontWeight.Bold)
        Text(description, style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Un hôte de la section « Sources de données ». [label] est optionnel : sans lui, l'hôte se
 * rattache visuellement au libellé de la ligne précédente (cas des hôtes multiples d'une même
 * source). [onClick] nul = pas de page à ouvrir : l'hôte reste affiché, mais en gris et sans clic,
 * pour ne pas promettre un lien qui n'existe pas.
 */
@Composable
private fun SourceDataLink(label: String?, host: String, onClick: (() -> Unit)?) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = sizing.spacing(4.dp))
    ) {
        if (label != null) {
            Text(
                text = label,
                style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = host,
            style = sizing.textStyle(MaterialTheme.typography.labelSmall),
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AboutDrawableImage(resId: Int, modifier: Modifier = Modifier, contentDescription: String? = null) {
    AppLogoImage(
        resId = resId,
        modifier = modifier,
        contentDescription = contentDescription
    )
}

@Composable
fun SectionVersions(
    cardShape: Shape,
    bubbleColor: Color,
    onOpenDiagnostic: () -> Unit = {}
) {
    val context = LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    var appVersion by remember { mutableStateOf("-") }
    var dbVersion by remember { mutableStateOf("-") }
    var caDbVersion by remember { mutableStateOf("-") }
    var caIsdeDate by remember { mutableStateOf("-") }
    var caZipVersion by remember { mutableStateOf("-") }
    var radioDbVersion by remember { mutableStateOf("-") }
    var enbDbVersion by remember { mutableStateOf("-") }
    var anfrDate by remember { mutableStateOf("-") }
    var quarterlyVersion by remember { mutableStateOf("-") }
    var rawMonthlyVersion by remember { mutableStateOf("-") } // ✅ Changé en "rawMonthlyVersion"
    var hsDate by remember { mutableStateOf("-") }
    // Heure de génération des sites HS : l'appareil la connaît pour une génération locale, le
    // serveur la publie dans les métadonnées du fichier téléchargé. Une seule des deux est > 0 à la
    // fois, celle de la source réellement utilisée.
    var hsLocalGeneratedAt by remember { mutableLongStateOf(0L) }
    var hsServerGeneratedAt by remember { mutableLongStateOf(0L) }
    var hsCount by remember { mutableIntStateOf(-1) }
    var hsBreakdown by remember { mutableStateOf<List<Pair<String, Int>>>(emptyList()) }
    var hsTechBreakdown by remember { mutableStateOf<List<fr.geotower.data.outages.OutageTechRow>>(emptyList()) }
    var hsRefreshTick by remember { mutableIntStateOf(0) }
    // Base EN LIGNE : ses métadonnées sont affichées même lorsqu'une base locale fournit les
    // données à l'application. `liveDbInUse` décrit la source active, tandis que `liveDbDataset`
    // contient les informations comparables publiées par le serveur.
    var liveDbInUse by remember { mutableStateOf(false) }
    var liveDbDataset by remember { mutableStateOf<LiveDatabaseDataset?>(null) }
    var liveDbUnreachable by remember { mutableStateOf(false) }
    var caLiveDbInUse by remember { mutableStateOf(false) }
    var caLiveDbDataset by remember { mutableStateOf<LiveDatabaseDataset?>(null) }
    var caLiveDbUnreachable by remember { mutableStateOf(false) }
    var primaryApiVersions by remember { mutableStateOf(ApiServerDbVersionInfo(ApiServer.PRIMARY, isLoading = true)) }
    var mirrorApiVersions by remember { mutableStateOf(ApiServerDbVersionInfo(ApiServer.MIRROR, isLoading = true)) }
    val activeApiServer by ApiEndpoints.activeServer
    var enbOperatorDates by remember { mutableStateOf<List<fr.geotower.data.db.EnbOperatorDateInfo>?>(null) }
    var enbDatesFromLocal by remember { mutableStateOf(false) }
    var enbDatesUnreachable by remember { mutableStateOf(false) }
    val txtDownloadNewBase = stringResource(R.string.appstrings_about_download_new_database)
    val txtInvalidLocalDatabase = stringResource(R.string.appstrings_invalid_local_database)
    val txtNotInstalled = stringResource(R.string.appstrings_about_database_not_installed)
    val txtVersionTimeAt = stringResource(R.string.appstrings_version_time_at)

    // Actualisation de la section : les versions ne bougent pas toutes seules pendant que la page
    // est ouverte (téléchargement terminé ailleurs, base live régénérée côté serveur). Même
    // mécanique que la section « Base de données » des réglages — animation, anti-clignotement et
    // filet de sécurité compris.
    val refreshState = rememberDatabaseRefreshState()
    DatabaseRefreshMembership(refreshState, VERSIONS_REFRESH_ID)
    DatabaseRefreshTimeout(refreshState)
    val versionsRefreshKey = refreshState.refreshKey

    LaunchedEffect(versionsRefreshKey, txtDownloadNewBase, txtInvalidLocalDatabase, txtNotInstalled, txtVersionTimeAt) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            // 1. Version de l'application
            try {
                val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                appVersion = pInfo.versionName ?: "-"
            } catch (e: Exception) {}

            // 2. Base de données locale France (Extraction Directe)
            try {
                val dbPath = context.getDatabasePath(fr.geotower.data.db.DatabaseCountry.FR.dbFileName)
                val frValidation = if (dbPath.exists()) {
                    fr.geotower.data.db.GeoTowerDatabaseValidator.validateDatabaseFile(dbPath, checkIntegrity = false, expectedCountryCode = "FR")
                } else {
                    null
                }
                if (frValidation?.isValid == true) {
                    val db = android.database.sqlite.SQLiteDatabase.openDatabase(dbPath.absolutePath, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY)

                    // 🚨 Requêtes en "cascade" pour ne pas planter avec l'ancienne BDD
                    val cursor = try {
                        db.rawQuery("SELECT version, date_maj_anfr, zip_version FROM metadata LIMIT 1", null)
                    } catch (e: Exception) {
                        try {
                            db.rawQuery("SELECT version, date_maj_anfr FROM metadata LIMIT 1", null)
                        } catch (e2: Exception) {
                            db.rawQuery("SELECT version FROM metadata LIMIT 1", null)
                        }
                    }

                    if (cursor.moveToFirst()) {
                        // A. Version interne
                        dbVersion = formatAboutDatabaseVersion(cursor.getString(0), txtVersionTimeAt)

                        // B. Date Hebdo (ANFR)
                        if (cursor.columnCount > 1 && !cursor.isNull(1)) {
                            anfrDate = formatAnfrWeeklyDate(cursor.getString(1))
                        }

                        // C. ✅ Version Mensuelle Brute
                        if (cursor.columnCount > 2 && !cursor.isNull(2)) {
                            rawMonthlyVersion = cursor.getString(2) ?: "-"
                        } else {
                            rawMonthlyVersion = txtDownloadNewBase
                        }
                    }
                    quarterlyVersion = readQuarterlyDataVersion(db)
                    cursor.close()
                    db.close()
                } else {
                    dbVersion = if (dbPath.exists()) {
                        txtInvalidLocalDatabase
                    } else {
                        txtNotInstalled
                    }
                    anfrDate = "-"
                    rawMonthlyVersion = "-"
                    quarterlyVersion = "-"
                }
            } catch (e: Exception) {
                quarterlyVersion = "-"
                AppLogger.w(TAG_ABOUT, "Database version info could not be read", e)
            }

            // 2b. Base de données locale Canada (ISDE)
            try {
                val caDbPath = context.getDatabasePath(fr.geotower.data.db.DatabaseCountry.CA.dbFileName)
                val caValidation = if (caDbPath.exists()) {
                    fr.geotower.data.db.GeoTowerDatabaseValidator.validateDatabaseFile(caDbPath, checkIntegrity = false, expectedCountryCode = "CA")
                } else {
                    null
                }
                if (caValidation?.isValid == true) {
                    SQLiteDatabase.openDatabase(caDbPath.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { caDb ->
                        caDb.rawQuery("SELECT version, date_maj_anfr, zip_version FROM metadata LIMIT 1", null).use { cursor ->
                            if (cursor.moveToFirst()) {
                                caDbVersion = formatAboutDatabaseVersion(cursor.getString(0), txtVersionTimeAt)
                                if (cursor.columnCount > 1 && !cursor.isNull(1)) {
                                    caIsdeDate = formatAnfrWeeklyDate(cursor.getString(1))
                                }
                                caZipVersion = if (cursor.columnCount > 2 && !cursor.isNull(2)) {
                                    cursor.getString(2)?.takeIf { it.isNotBlank() } ?: "Site_Data_Extract_FX.zip"
                                } else {
                                    "Site_Data_Extract_FX.zip"
                                }
                            }
                        }
                    }
                } else {
                    caDbVersion = if (caDbPath.exists()) {
                        txtInvalidLocalDatabase
                    } else {
                        txtNotInstalled
                    }
                    caIsdeDate = "-"
                    caZipVersion = "-"
                }
            } catch (e: Exception) {
                caDbVersion = "-"
                caIsdeDate = "-"
                caZipVersion = "-"
                AppLogger.w(TAG_ABOUT, "CA database version info could not be read", e)
            }

            // 3. Données des sites HS (depuis les préférences)
            try {
                val radioDbPath = context.getDatabasePath(fr.geotower.data.db.RadioDatabaseValidator.DB_NAME)
                radioDbVersion = if (radioDbPath.exists()) {
                    val validation = fr.geotower.data.db.RadioDatabaseValidator.validateDatabaseFile(radioDbPath)
                    if (validation.isValid) {
                        SQLiteDatabase.openDatabase(radioDbPath.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { radioDb ->
                            radioDb.rawQuery("SELECT version FROM metadata LIMIT 1", null).use { radioCursor ->
                                if (radioCursor.moveToFirst()) {
                                    formatAboutDatabaseVersion(radioCursor.getString(0), txtVersionTimeAt)
                                } else {
                                    "-"
                                }
                            }
                        }
                    } else {
                        txtInvalidLocalDatabase
                    }
                } else {
                    txtNotInstalled
                }
            } catch (e: Exception) {
                radioDbVersion = "-"
                AppLogger.w(TAG_ABOUT, "Radio database version info could not be read", e)
            }

            // 4. Base des identifiants eNB/gNB (optionnelle, hors Room)
            enbDbVersion = readEnbDatabaseVersion(
                context = context,
                notInstalledLabel = txtNotInstalled,
                invalidLabel = txtInvalidLocalDatabase,
                timeAtLabel = txtVersionTimeAt
            )

            // 5. Base EN LIGNE : on récupère toujours ses métadonnées afin de les afficher, même
            // si une base locale valide est actuellement utilisée par la carte et la recherche.
            liveDbInUse = fr.geotower.data.db.GeoTowerDatabaseValidator
                .getInstalledDatabaseFileStatus(context)
                .state != fr.geotower.data.db.GeoTowerDatabaseValidator.LocalDatabaseState.VALID
            // Une clé non nulle ne peut venir que du bouton : c'est là, et seulement là, qu'il faut
            // passer outre le cache de dix minutes.
            val dataset = LiveDatabaseStatus.datasetForServer(
                activeApiServer,
                forceRefresh = versionsRefreshKey > 0,
                country = fr.geotower.data.db.DatabaseCountry.FR
            )
            liveDbDataset = dataset
            liveDbUnreachable = dataset == null

            val caDbPathForLive = context.getDatabasePath(fr.geotower.data.db.DatabaseCountry.CA.dbFileName)
            caLiveDbInUse = !caDbPathForLive.exists() || !fr.geotower.data.db.GeoTowerDatabaseValidator
                .validateDatabaseFile(caDbPathForLive, checkIntegrity = false, expectedCountryCode = "CA")
                .isValid
            val caDataset = LiveDatabaseStatus.datasetForServer(
                activeApiServer,
                forceRefresh = versionsRefreshKey > 0,
                country = fr.geotower.data.db.DatabaseCountry.CA
            )
            caLiveDbDataset = caDataset
            caLiveDbUnreachable = caDataset == null

            // 6. Dates des fichiers sources eNB (Orange, SFR, Bouygues Telecom, Free Mobile)
            try {
                val localEnbDates = fr.geotower.data.db.EnbDatabaseOperatorCounts.readOperatorDates(context)
                val hasValidDates = localEnbDates?.any { !it.sourceDate.isNullOrBlank() } == true
                if (hasValidDates) {
                    enbOperatorDates = localEnbDates
                    enbDatesFromLocal = true
                    enbDatesUnreachable = false
                } else {
                    val remoteEnbDates = fr.geotower.data.api.EnbDatabaseDownloader.getRemoteOperatorDates(forceRefresh = versionsRefreshKey > 0)
                    if (!remoteEnbDates.isNullOrEmpty()) {
                        enbOperatorDates = remoteEnbDates
                        enbDatesFromLocal = false
                        enbDatesUnreachable = false
                    } else {
                        enbOperatorDates = localEnbDates
                        enbDatesFromLocal = !localEnbDates.isNullOrEmpty()
                        enbDatesUnreachable = localEnbDates.isNullOrEmpty()
                    }
                }
            } catch (e: Exception) {
                AppLogger.w(TAG_ABOUT, "eNB operator dates could not be read", e)
                enbOperatorDates = null
                enbDatesUnreachable = true
            }
            // 7. Versions fournies par chaque serveur API (tableau comparatif)
            try {
                coroutineScope {
                    val pDef = async {
                        fetchApiServerDbVersionInfo(ApiServer.PRIMARY, forceRefresh = versionsRefreshKey > 0)
                    }
                    val mDef = async {
                        fetchApiServerDbVersionInfo(ApiServer.MIRROR, forceRefresh = versionsRefreshKey > 0)
                    }
                    primaryApiVersions = pDef.await()
                    mirrorApiVersions = mDef.await()
                }
            } catch (e: Exception) {
                AppLogger.w(TAG_ABOUT, "API servers database versions could not be fetched", e)
                primaryApiVersions = primaryApiVersions.copy(unreachable = true, isLoading = false)
                mirrorApiVersions = mirrorApiVersions.copy(unreachable = true, isLoading = false)
            }
        }
        refreshState.reportRefreshed(VERSIONS_REFRESH_ID, versionsRefreshKey)
    }

    // Les sites HS, eux, bougent pendant que la page est ouverte : une génération locale peut se
    // terminer (bouton « Générer maintenant », planification en fond, cache expiré côté carte). On
    // relit donc leurs prefs à chaque retour au premier plan, sans refaire les lectures SQLite.
    LifecycleResumeEffect(Unit) {
        hsRefreshTick++
        onPauseOrDispose { }
    }
    LaunchedEffect(hsRefreshTick, versionsRefreshKey) {
        withContext(Dispatchers.IO) {
            val state = readSitesHsState(context)
            hsDate = state.serverDate
            hsLocalGeneratedAt = state.localGeneratedAtMillis
            hsServerGeneratedAt = state.serverGeneratedAtMillis
            hsCount = state.count
            hsBreakdown = state.breakdown
            hsTechBreakdown = state.techBreakdown
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = sizing.spacing(12.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.appstrings_about_versions_title),
            style = sizing.textStyle(MaterialTheme.typography.titleMedium),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        DatabaseSectionRefreshButton(
            state = refreshState,
            contentDescription = stringResource(R.string.appstrings_about_versions_refresh),
            clickKey = "about_versions_refresh"
        )
    }
    val cardColor = if (bubbleColor == Color.Transparent) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else bubbleColor
    val uriHandler = LocalUriHandler.current

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = cardShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(10.dp))) {
            // Sites HS produits sur l'appareil : le libellé l'annonce. Les deux sources portent
            // désormais leur heure de génération (à la minute) ; il ne reste que la date seule
            // quand le fichier serveur ne l'annonce pas.
            val hsGeneratedLocally = hsLocalGeneratedAt > 0L
            val isDailyOutage = !hsGeneratedLocally && AppConfig.outageSourceMode.value == fr.geotower.data.outages.OutageSourceMode.DAILY
            val hsLabel = stringResource(
                if (hsGeneratedLocally) R.string.appstrings_version_hs_local_label
                else R.string.appstrings_version_hs_label
            )
            val hsValue = when {
                isDailyOutage -> when {
                    hsServerGeneratedAt > 0L -> LocalizedDateLabels.formatShortDate(context, hsServerGeneratedAt, AppConfig.appLanguage.value)
                    else -> LocalizedDateLabels.formatVersionDate(context, hsDate, AppConfig.appLanguage.value)
                }
                hsGeneratedLocally ->
                    LocalizedDateLabels.formatVersionDateTime(context, hsLocalGeneratedAt, txtVersionTimeAt)
                hsServerGeneratedAt > 0L ->
                    LocalizedDateLabels.formatVersionDateTime(context, hsServerGeneratedAt, txtVersionTimeAt)
                else -> LocalizedDateLabels.formatVersionDate(context, hsDate, AppConfig.appLanguage.value)
            }

            // Génération locale en cours : la base n'est installée qu'à la fin du build. On dit
            // « génération en cours » au lieu de « non installée » (la lecture SQLite ci-dessus ne
            // peut rien trouver tant que le fichier final n'est pas posé).
            val localBuild = rememberLocalDbBuildStatus()
            val txtGenerating = stringResource(R.string.appstrings_db_generation_in_progress)
            val dbVersionShown =
                if (localBuild.mobileRunning && dbVersion == txtNotInstalled) txtGenerating else dbVersion
            val radioDbVersionShown =
                if (localBuild.radioRunning && radioDbVersion == txtNotInstalled) txtGenerating else radioDbVersion

            val versionRows = buildList {
                add(stringResource(R.string.appstrings_version_app_label) to appVersion)
                add("${stringResource(R.string.appstrings_version_db_label)} (${stringResource(R.string.appstrings_frequency_reference_france_tab)})" to dbVersionShown)
                add("${stringResource(R.string.appstrings_version_db_label)} (${stringResource(R.string.country_name_ca)})" to caDbVersion)
                add("${stringResource(R.string.appstrings_version_radio_db_label)} (${stringResource(R.string.appstrings_frequency_reference_france_tab)})" to radioDbVersionShown)
                add("${stringResource(R.string.appstrings_version_enb_db_label)} (${stringResource(R.string.appstrings_frequency_reference_france_tab)})" to enbDbVersion)
                add("${stringResource(R.string.appstrings_version_weekly_label).replace("\n", " ")} (${stringResource(R.string.appstrings_frequency_reference_france_tab)})" to LocalizedDateLabels.formatWeeklyVersionWithWeekNumber(context, anfrDate))
                add("${stringResource(R.string.appstrings_version_monthly_label).replace("\n", " ")} (${stringResource(R.string.appstrings_frequency_reference_france_tab)})" to LocalizedDateLabels.formatMonthlyVersion(context, rawMonthlyVersion))
                val caSourceFormatted = if (caIsdeDate != "-" && caIsdeDate.isNotBlank()) {
                    LocalizedDateLabels.formatMonthlyVersion(context, caIsdeDate)
                } else if (caZipVersion != "-" && caZipVersion.isNotBlank()) {
                    caZipVersion
                } else {
                    "-"
                }
                add(stringResource(R.string.db_source_monthly_canada) to caSourceFormatted)
                add("${stringResource(R.string.appstrings_version_quarterly_label).replace("\n", " ")} (${stringResource(R.string.appstrings_frequency_reference_france_tab)})" to LocalizedDateLabels.formatQuarterlyVersion(context, quarterlyVersion))
                add("$hsLabel (${stringResource(R.string.appstrings_frequency_reference_france_tab)})" to hsValue)
            }

            versionRows.forEachIndexed { index, row ->
                VersionLine(row.first, row.second)
                if (index < versionRows.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = sizing.spacing(2.dp)),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }

    // Les versions ci-dessus sont celles des fichiers posés sur l'appareil. Les versions fournies
    // par les serveurs API sont affichées dans un tableau comparatif dédié.
    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
    ApiServersDatabaseVersionsCard(
        cardShape = cardShape,
        cardColor = cardColor,
        primaryVersions = primaryApiVersions,
        mirrorVersions = mirrorApiVersions,
        activeServer = activeApiServer,
        timeAtLabel = txtVersionTimeAt
    )

    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
    LiveDatabaseVersionsCard(
        cardShape = cardShape,
        cardColor = cardColor,
        dataset = liveDbDataset,
        isInUse = liveDbInUse,
        unreachable = liveDbUnreachable,
        timeAtLabel = txtVersionTimeAt,
        countrySuffix = "France"
    )

    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
    LiveDatabaseVersionsCard(
        cardShape = cardShape,
        cardColor = cardColor,
        dataset = caLiveDbDataset,
        isInUse = caLiveDbInUse,
        unreachable = caLiveDbUnreachable,
        timeAtLabel = txtVersionTimeAt,
        countrySuffix = "Canada",
        isCanada = true
    )

    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
    EnbDatabaseVersionsCard(
        cardShape = cardShape,
        cardColor = cardColor,
        operatorDates = enbOperatorDates,
        isLocal = enbDatesFromLocal,
        unreachable = enbDatesUnreachable
    )

    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
    OutagesVersionsCard(
        cardShape = cardShape,
        cardColor = cardColor,
        count = hsCount,
        breakdown = hsBreakdown,
        techBreakdown = hsTechBreakdown
    )

    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

    Surface(
        onClick = { AppDistribution.openUpdateLink(context, uriHandler) },
        shape = cardShape,
        color = cardColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Column {
                Text(stringResource(R.string.appstrings_about_download_app_title), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.appstrings_about_download_app_desc), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))

    Surface(
        onClick = onOpenDiagnostic,
        shape = cardShape,
        color = cardColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Column {
                Text(stringResource(R.string.appstrings_diagnostic_title), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.appstrings_diagnostic_desc), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Jeu de données servi par la base EN LIGNE, affiché uniquement quand c'est elle qui alimente
 * l'app. Mêmes lignes que la carte des versions installées (hebdomadaire, mensuel…) : la valeur est
 * comparable, seul l'endroit d'où elle vient change — d'où l'en-tête qui le dit, et le serveur
 * nommé en dernière ligne (principal et miroir construisent leur base chacun de leur côté).
 */
@Composable
private fun LiveDatabaseVersionsCard(
    cardShape: Shape,
    cardColor: Color,
    dataset: LiveDatabaseDataset?,
    isInUse: Boolean,
    unreachable: Boolean,
    timeAtLabel: String,
    countrySuffix: String = "France",
    isCanada: Boolean = false
) {
    val context = LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val uriHandler = LocalUriHandler.current

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = cardShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(12.dp))) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Outlined.Cloud,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(sizing.component(24.dp))
                )
                Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
                Column {
                    Text(
                        "${stringResource(R.string.appstrings_version_live_db_title)} ($countrySuffix)",
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(
                            if (isInUse) R.string.appstrings_version_live_db_active_desc
                            else R.string.appstrings_version_live_db_local_desc
                        ),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = sizing.spacing(8.dp)),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            if (dataset == null) {
                // Tant que le serveur n'a pas répondu, la carte reste : elle annonce déjà d'où
                // viennent les données affichées ailleurs dans l'app, ce qui est l'essentiel.
                Text(
                    stringResource(
                        if (unreachable) R.string.appstrings_version_live_db_unavailable
                        else R.string.database_searching
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = sizing.spacing(4.dp)),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else {
                val publishedAtMillis = LocalizedDateLabels.isoInstantMillis(dataset.generatedAt)
                val quarterlyLabel = stringResource(R.string.appstrings_version_quarterly_label)
                val liveRows = buildList {
                    add(
                        stringResource(R.string.appstrings_version_live_db_label) to
                            formatAboutDatabaseVersion(dataset.offlineDbVersion, timeAtLabel)
                    )
                    if (!isCanada) {
                        add(
                            stringResource(R.string.appstrings_version_weekly_label) to
                                LocalizedDateLabels.formatWeeklyVersionWithWeekNumber(
                                    context,
                                    formatAnfrWeeklyDate(dataset.dateMajAnfr)
                                )
                        )
                    }
                    add(
                        (if (isCanada) stringResource(R.string.db_source_monthly_canada) else stringResource(R.string.appstrings_version_monthly_label)) to
                            run {
                                if (isCanada) {
                                    val candidate = dataset.dateMajAnfr?.takeIf { it.isNotBlank() && it != "Inconnue" }
                                    val formattedCandidate = candidate?.let { LocalizedDateLabels.formatMonthlyVersion(context, it) }
                                    if (!formattedCandidate.isNullOrBlank()) {
                                        formattedCandidate
                                    } else {
                                        val zipRaw = dataset.zipVersion?.takeIf { it.isNotBlank() }
                                        val formattedZip = zipRaw?.let { LocalizedDateLabels.formatMonthlyVersion(context, it) }
                                        if (formattedZip != null && formattedZip != zipRaw) {
                                            formattedZip
                                        } else {
                                            val fallbackDate = dataset.offlineDbVersion?.takeIf { it.isNotBlank() }
                                                ?: dataset.generatedAt?.takeIf { it.isNotBlank() }
                                            fallbackDate?.let { LocalizedDateLabels.formatMonthlyVersion(context, it) }
                                                ?: zipRaw
                                                ?: "-"
                                        }
                                    }
                                } else {
                                    LocalizedDateLabels.formatMonthlyVersion(
                                        context,
                                        dataset.zipVersion?.takeIf { it.isNotBlank() } ?: "-"
                                    )
                                }
                            }
                    )
                    // Ligne absente, et non vide, quand le serveur ne publie pas la version
                    // trimestrielle : la donnée ARCEP (zones blanches, NIDT) est bien servie par la
                    // base en ligne, un « - » laisserait croire le contraire.
                    dataset.quarterlyVersion?.takeIf { it.isNotBlank() }?.let { quarterly ->
                        add(
                            quarterlyLabel to LocalizedDateLabels.formatQuarterlyVersion(
                                context,
                                normalizeQuarterlyVersion(quarterly)
                            )
                        )
                    }
                    add(
                        stringResource(R.string.appstrings_version_live_db_stations_label) to
                            (dataset.stationCount?.takeIf { it > 0 }?.let { "%,d".format(it) } ?: "-")
                    )
                    add(
                        stringResource(R.string.appstrings_version_live_db_published_label) to
                            if (publishedAtMillis > 0L) {
                                LocalizedDateLabels.formatVersionDateTime(context, publishedAtMillis, timeAtLabel)
                            } else {
                                "-"
                            }
                    )
                    add(stringResource(R.string.appstrings_version_live_db_server_label) to dataset.host)
                }

                val serverLabel = stringResource(R.string.appstrings_version_live_db_server_label)
                liveRows.forEachIndexed { index, row ->
                    val isServerRow = row.first == serverLabel && row.second.isNotBlank() && row.second != "-"
                    val onClick = if (isServerRow) {
                        {
                            try {
                                uriHandler.openUri("https://${row.second}/")
                            } catch (e: Exception) {
                                AppLogger.w(TAG_ABOUT, "Failed to open server host URL", e)
                            }
                        }
                    } else null
                    VersionLine(row.first, row.second, onClick = onClick)
                    if (index < liveRows.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = sizing.spacing(2.dp)),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Versions des fichiers sources par opérateur (Orange, SFR, Bouygues Telecom, Free Mobile) utilisés
 * par la base des identifiants eNB / gNB (fournis par le partenaire eNB-Analytics).
 */
@Composable
private fun EnbDatabaseVersionsCard(
    cardShape: Shape,
    cardColor: Color,
    operatorDates: List<fr.geotower.data.db.EnbOperatorDateInfo>?,
    isLocal: Boolean,
    unreachable: Boolean
) {
    val context = LocalContext.current
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val uriHandler = LocalUriHandler.current

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = cardShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(12.dp))) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Default.CellTower,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(sizing.component(24.dp))
                )
                Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
                Column {
                    Text(
                        stringResource(
                            R.string.title_with_country,
                            stringResource(R.string.appstrings_version_enb_card_title),
                            stringResource(R.string.country_name_france)
                        ),
                        style = sizing.textStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(
                            if (isLocal) R.string.appstrings_version_enb_installed_desc
                            else R.string.appstrings_version_enb_server_desc
                        ),
                        style = sizing.textStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = sizing.spacing(8.dp)),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            if (operatorDates == null || (operatorDates.isEmpty() && unreachable)) {
                Text(
                    stringResource(
                        if (unreachable || operatorDates?.isEmpty() == true) R.string.appstrings_version_enb_unavailable
                        else R.string.database_searching
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = sizing.spacing(4.dp)),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else {
                val canonicalOperators = listOf(
                    Triple(stringResource(R.string.appstrings_operator_orange), "20801", "Orange"),
                    Triple(stringResource(R.string.appstrings_operator_sfr), "20810", "SFR"),
                    Triple(stringResource(R.string.appstrings_operator_bouygues), "20820", "Bouygues"),
                    Triple(stringResource(R.string.appstrings_operator_free), "20815", "Free")
                )

                val partnerLabel = stringResource(R.string.appstrings_version_enb_partner_label)
                val freePartnerLabel = stringResource(R.string.appstrings_version_enb_partner_free_label)

                val enbRows = buildList {
                    for ((label, plmn, name) in canonicalOperators) {
                        val dateInfo = operatorDates.firstOrNull { it.plmn == plmn }
                            ?: operatorDates.firstOrNull { it.operator.contains(name, ignoreCase = true) }
                        val rawDate = dateInfo?.sourceDate.orEmpty()
                        val formattedDate = if (rawDate.isNotBlank() && rawDate != "-") {
                            LocalizedDateLabels.formatVersionDate(context, rawDate)
                        } else {
                            "-"
                        }
                        add(label to formattedDate)
                    }

                    // Opérateurs additionnels éventuels
                    val canonicalPlmns = canonicalOperators.map { it.second }.toSet()
                    val canonicalNames = canonicalOperators.map { it.third.lowercase() }
                    operatorDates.filter { op ->
                        op.plmn !in canonicalPlmns && canonicalNames.none { op.operator.lowercase().contains(it) }
                    }.forEach { op ->
                        val formattedDate = op.sourceDate?.takeIf { it.isNotBlank() && it != "-" }?.let {
                            LocalizedDateLabels.formatVersionDate(context, it)
                        } ?: "-"
                        add(op.operator to formattedDate)
                    }

                    // Partenaires sources
                    add(partnerLabel to "eNB-Analytics")
                    add(freePartnerLabel to "RNC Mobile")
                }

                enbRows.forEachIndexed { index, row ->
                    val onClick: (() -> Unit)? = when (row.first) {
                        partnerLabel -> {
                            {
                                try {
                                    uriHandler.openUri(ENB_ANALYTICS_URL)
                                } catch (e: Exception) {
                                    AppLogger.w(TAG_ABOUT, "Failed to open eNB-Analytics URL", e)
                                }
                            }
                        }
                        freePartnerLabel -> {
                            {
                                try {
                                    uriHandler.openUri(RNC_MOBILE_URL)
                                } catch (e: Exception) {
                                    AppLogger.w(TAG_ABOUT, "Failed to open RNC Mobile URL", e)
                                }
                            }
                        }
                        else -> null
                    }

                    VersionLine(row.first, row.second, onClick = onClick)
                    if (index < enbRows.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = sizing.spacing(2.dp)),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}

private const val GEOTOWER_GITHUB_URL =
    "https://github.com/Julien-M27/GeoTower"
private const val ENB_ANALYTICS_URL =
    "https://enb-analytics.fr/"
private const val RNC_MOBILE_URL =
    "https://rncmobile.net/"

private fun readQuarterlyDataVersion(db: SQLiteDatabase): String {
    return try {
        db.rawQuery(
            """
            SELECT source_value
            FROM source_versions
            WHERE source_key = 'quarterly_version'
            LIMIT 1
            """.trimIndent(),
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                normalizeQuarterlyVersion(cursor.getString(0))
            } else {
                "-"
            }
        }
    } catch (e: Exception) {
        "-"
    }
}

/**
 * Ligne « sites HS » : date de la donnée serveur, plus l'horodatage de génération de chaque source
 * (0 pour celle qui n'est pas utilisée).
 */
@Composable
private fun OutagesVersionsCard(
    cardShape: Shape,
    cardColor: Color,
    count: Int,
    breakdown: List<Pair<String, Int>>,
    techBreakdown: List<fr.geotower.data.outages.OutageTechRow>
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = cardShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = sizing.spacing(16.dp), vertical = sizing.spacing(12.dp))) {
            Text(
                text = stringResource(
                    R.string.title_with_country,
                    stringResource(R.string.outage_download_title),
                    stringResource(R.string.country_name_france)
                ),
                style = sizing.textStyle(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
            if (count >= 0) {
                Text(
                    text = stringResource(R.string.outage_download_count, count),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (breakdown.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
                    breakdown.forEachIndexed { index, (operateur, nombre) ->
                        VersionLine(operateur, nombre.toString())
                        if (index < breakdown.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = sizing.spacing(2.dp)),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                        }
                    }
                }
                fr.geotower.ui.components.OutageTechBreakdownTable(
                    rows = techBreakdown,
                    modifier = Modifier.padding(top = sizing.spacing(12.dp))
                )
            } else {
                Text(
                    text = "-",
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class SitesHsState(
    val serverDate: String,
    val serverGeneratedAtMillis: Long,
    val localGeneratedAtMillis: Long,
    val count: Int = -1,
    val breakdown: List<Pair<String, Int>> = emptyList(),
    val techBreakdown: List<fr.geotower.data.outages.OutageTechRow> = emptyList()
)

/**
 * Lit l'état des sites HS (prefs uniquement, donc rejouable à volonté). Les horodatages sont rendus
 * exclusifs par la source réellement active (traitement local, crans « pannes en local ») : afficher l'heure
 * de la génération locale sur une donnée serveur - ou l'inverse - annoncerait une fraîcheur fausse.
 */
private fun readSitesHsState(context: Context): SitesHsState {
    val prefs = context.getSharedPreferences(OutageLocalConfig.PREFS_NAME, Context.MODE_PRIVATE)
    val config = OutageLocalConfig(prefs)
    val generatedLocally = AppConfig.outagesLocal()
    val sourceMode = AppConfig.outageSourceMode.value
    val count = if (generatedLocally) config.getLastGeneratedCount(sourceMode) else OutageServerInfo.count(prefs, sourceMode)
    val breakdown = if (generatedLocally) config.getLastBreakdown(sourceMode) else OutageServerInfo.breakdown(prefs, sourceMode)
    val techBreakdown = if (generatedLocally) config.getLastTechBreakdown(sourceMode) else OutageServerInfo.techBreakdown(prefs, sourceMode)
    return SitesHsState(
        serverDate = OutageServerInfo.lastUpdate(prefs, sourceMode),
        serverGeneratedAtMillis = if (generatedLocally) 0L else OutageServerInfo.generatedAtMillis(prefs, sourceMode),
        localGeneratedAtMillis = if (generatedLocally) config.getLastGeneratedAtMillis(sourceMode) else 0L,
        count = count,
        breakdown = breakdown,
        techBreakdown = techBreakdown
    )
}

/**
 * Ligne « base eNB/gNB » : heure de production du fichier par le serveur (`metadata.generated_at`,
 * en UTC), avec repli sur la date de la version quand la base est trop ancienne pour la porter.
 *
 * Lecture volontairement légère - pas de [fr.geotower.data.db.EnbDatabaseValidator.validateDatabaseFile]
 * ici : son `PRAGMA integrity_check` balaye tout le fichier, ce qui n'a pas sa place à l'ouverture
 * d'une page. Une base illisible se signale d'elle-même par l'exception.
 */
private fun readEnbDatabaseVersion(
    context: Context,
    notInstalledLabel: String,
    invalidLabel: String,
    timeAtLabel: String
): String {
    val dbPath = context.getDatabasePath(fr.geotower.data.db.EnbDatabaseValidator.DB_NAME)
    if (!dbPath.exists()) return notInstalledLabel

    return try {
        SQLiteDatabase.openDatabase(dbPath.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            // `generated_at` n'est pas exigé par le validateur : requête en cascade, comme pour la
            // base mobile, pour rester lisible face à un fichier plus ancien.
            val cursor = try {
                db.rawQuery("SELECT version, generated_at FROM metadata LIMIT 1", null)
            } catch (e: Exception) {
                db.rawQuery("SELECT version FROM metadata LIMIT 1", null)
            }
            cursor.use { c ->
                if (!c.moveToFirst()) {
                    invalidLabel
                } else {
                    val generatedAt = if (c.columnCount > 1 && !c.isNull(1)) {
                        LocalizedDateLabels.isoInstantMillis(c.getString(1))
                    } else {
                        0L
                    }
                    if (generatedAt > 0L) {
                        LocalizedDateLabels.formatVersionDateTime(context, generatedAt, timeAtLabel)
                    } else {
                        // La version eNB est « <date des données>-<digest> » : seule la date en sort.
                        formatAboutDatabaseVersion(c.getString(0), timeAtLabel)
                    }
                }
            }
        }
    } catch (e: Exception) {
        AppLogger.w(TAG_ABOUT, "eNB database version info could not be read", e)
        invalidLabel
    }
}

private fun normalizeQuarterlyVersion(rawValue: String?): String {
    val raw = rawValue?.trim().orEmpty()
    if (raw.isBlank() || raw == "-") return "-"

    val normalized = raw.uppercase()
    Regex("""(20\d{2})[\s_-]*(?:T|Q|TRIM(?:ESTRE)?)[\s_-]*([1-4])""")
        .find(normalized)
        ?.let { return "${it.groupValues[1]}-T${it.groupValues[2]}" }
    Regex("""(?:T|Q|TRIM(?:ESTRE)?)[\s_-]*([1-4])[\s_-]*(20\d{2})""")
        .find(normalized)
        ?.let { return "${it.groupValues[2]}-T${it.groupValues[1]}" }
    Regex("""([1-4])(?:ER|E)?[\s_-]*TRIM(?:ESTRE)?[\s_-]*(20\d{2})""")
        .find(normalized)
        ?.let { return "${it.groupValues[2]}-T${it.groupValues[1]}" }

    return raw
}

/**
 * `date_maj_anfr` (ISO `2026-08-01T…` ou compact `20260801…`) -> `jj/MM/aaaa`, la forme attendue par
 * [LocalizedDateLabels.formatWeeklyVersionWithWeekNumber]. Partagé par la base installée et la base
 * en ligne : les deux lignes doivent se lire pareil pour être comparables.
 */
internal fun formatAnfrWeeklyDate(rawValue: String?): String {
    val raw = rawValue?.trim().orEmpty()
    if (raw.isBlank() || raw == "-") return "-"

    return try {
        val datePart = if (raw.contains("T")) raw.substringBefore("T") else raw
        if (datePart.contains("-")) {
            val dParts = datePart.split("-")
            if (dParts.size >= 3) "${dParts[2]}/${dParts[1]}/${dParts[0]}" else raw
        } else {
            when (datePart.length) {
                13, 8 -> "${datePart.substring(6, 8)}/${datePart.substring(4, 6)}/${datePart.substring(0, 4)}"
                else -> raw
            }
        }
    } catch (e: Exception) {
        raw
    }
}

internal fun formatAboutDatabaseVersion(rawValue: String?, timeAtLabel: String): String {
    val raw = rawValue?.trim().orEmpty()
    if (raw.isBlank()) return "-"

    val dateMatch = Regex("""(20\d{2})\D?(\d{2})\D?(\d{2})""").find(raw) ?: return raw
    val date = "${dateMatch.groupValues[3]}/${dateMatch.groupValues[2]}/${dateMatch.groupValues[1]}"
    val suffix = raw.substring(dateMatch.range.last + 1)

    // Ex. base eNB : « 20261221-8846ab » (date + digest hexadécimal de 6 caractères, pas une heure)
    if (Regex("""^-[0-9a-fA-F]{6,}$""").matches(suffix)) {
        return date
    }

    val timeMatch = Regex("""^(?:\D?(\d{2})\D?(\d{2}))(?:\d{2})?(?:\D|$)""").find(suffix)
    val hour = timeMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
    val minute = timeMatch?.groupValues?.getOrNull(2)?.toIntOrNull()
    return if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
        "$date\n$timeAtLabel ${timeMatch.groupValues[1]}:${timeMatch.groupValues[2]}"
    } else {
        date
    }
}

@Composable
private fun VersionLine(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = sizing.spacing(7.dp)),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(0.52f)
                .padding(end = sizing.spacing(12.dp))
        )
        Text(
            text = value,
            style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.48f)
        )
    }
}

@Composable
fun SectionConfidentialite(
    cardShape: Shape,
    bubbleColor: Color,
    onOpenHistories: () -> Unit = {},
    onOpenTerms: () -> Unit = {}
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    SectionTitle(stringResource(R.string.appstrings_privacy_category))
    val cardColor = if (bubbleColor == Color.Transparent) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else bubbleColor

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = cardShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(sizing.spacing(16.dp))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(sizing.spacing(8.dp)))
                Text(stringResource(R.string.appstrings_your_data_title), style = sizing.textStyle(MaterialTheme.typography.titleSmall), fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(sizing.spacing(8.dp)))
            Text(stringResource(R.string.appstrings_your_data_desc), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
    Surface(
        onClick = onOpenHistories,
        shape = cardShape,
        color = cardColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Column {
                Text(stringResource(R.string.histories_title), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.histories_desc), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    Spacer(modifier = Modifier.height(sizing.spacing(12.dp)))
    Surface(
        onClick = onOpenTerms,
        shape = cardShape,
        color = cardColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(sizing.spacing(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(sizing.spacing(12.dp)))
            Column {
                Text(stringResource(R.string.appstrings_terms_title), style = sizing.textStyle(MaterialTheme.typography.titleMedium), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.appstrings_terms_button_desc), style = sizing.textStyle(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
