package fr.geotower.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.geotower.R
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.LocationReadiness
import fr.geotower.utils.PowerProfile
import fr.geotower.utils.rememberLocationReadinessState

val LocalGeoTowerBottomBarPadding = compositionLocalOf { 0.dp }

/**
 * Calcule l'encart inférieur à appliquer sous la barre de navigation (One UI ou Material) :
 * - sur Android 10+ (API 29+), `WindowInsets.tappableElement.bottom > 0` distingue de manière
 *   fiable la navigation 3 boutons / barre des tâches d'une barre gestuelle (y compris One UI),
 *   quelle que soit sa hauteur exacte ;
 * - sur Android 7–9, repli sur `rawBottomPadding > 24.dp`.
 */
@Composable
internal fun resolveBottomNavBarInset(
    maxGestureInset: Dp
): Dp {
    val rawBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tappableBottom = WindowInsets.tappableElement.asPaddingValues().calculateBottomPadding()
    val isTappableNavBar = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        tappableBottom > 0.dp
    } else {
        rawBottomPadding > 24.dp
    }
    return if (isTappableNavBar) {
        rawBottomPadding
    } else {
        (rawBottomPadding * 0.15f).coerceAtMost(maxGestureInset)
    }
}

/**
 * Retourne la marge inférieure à réserver au bas des contenus défilants pour éviter
 * qu'ils ne restent masqués sous la barre de navigation inférieure (ou système).
 */
@Composable
fun geoTowerBottomContentPadding(
    defaultBottomPadding: Dp = 0.dp,
    bottomBarExtraPadding: Dp = defaultBottomPadding
): Dp {
    val bottomBarPadding = LocalGeoTowerBottomBarPadding.current
    val systemNavBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (bottomBarPadding > 0.dp) {
        maxOf(bottomBarPadding, systemNavBarPadding) + bottomBarExtraPadding
    } else {
        systemNavBarPadding + defaultBottomPadding
    }
}

enum class BottomNavTab(
    val id: String,
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
) {
    NEARBY("nearby", "emitters", R.string.bottom_nav_nearby, Icons.Default.MyLocation),
    MAP("map", "map", R.string.bottom_nav_map, Icons.Default.Map),
    TRIPS("trips", "trips", R.string.bottom_nav_trips, Icons.Default.Route),
    FH_MAP("fh_map", "fh_map", R.string.bottom_nav_fh_map, Icons.Default.Timeline),
    SPEEDTESTS("speedtests", "speedtests", R.string.speedtests_title, Icons.Default.Speed),
    COMPASS("compass", "compass", R.string.nav_compass, Icons.Default.Explore),
    STATS("stats", "stats", R.string.bottom_nav_stats, Icons.Default.BarChart),
    SETTINGS("settings", "settings", R.string.nav_settings, Icons.Default.Settings),
    ABOUT("about", "about", R.string.nav_about, Icons.Default.Info),
    HELP("help", "help", R.string.appstrings_help_title, Icons.AutoMirrored.Filled.Help),
    MORE("more", "more", R.string.bottom_nav_more, Icons.Default.MoreHoriz);

    companion object {
        fun fromId(id: String): BottomNavTab? = entries.firstOrNull { it.id == id }
    }
}

@Composable
fun GeoTowerBottomNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onDragPreviewChange: (BottomNavTab?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiStyle = LocalGeoTowerUiStyle.current
    val locationReadiness by rememberLocationReadinessState()
    val isLocationReady = locationReadiness == LocationReadiness.Ready
    val configuredTabs = AppConfig.bottomNavTabs.value.mapNotNull { BottomNavTab.fromId(it) }
    val rawTabs = if (configuredTabs.isEmpty()) {
        listOf(BottomNavTab.NEARBY, BottomNavTab.MAP, BottomNavTab.TRIPS, BottomNavTab.STATS, BottomNavTab.MORE)
    } else {
        configuredTabs + BottomNavTab.MORE
    }
    val tabs = if (isLocationReady) rawTabs else rawTabs.filterNot { it == BottomNavTab.NEARBY }

    val activeTab = tabs.find { tab ->
        if (tab.route == "map") {
            currentRoute?.startsWith("map") == true
        } else {
            currentRoute == tab.route
        }
    }

    if (uiStyle.useOneUi) {
        OneUiFloatingBottomNavBar(
            tabs = tabs,
            activeTab = activeTab,
            onNavigate = onNavigate,
            onDragPreviewChange = onDragPreviewChange,
            modifier = modifier
        )
    } else {
        StandardBottomNavBar(
            tabs = tabs,
            activeTab = activeTab,
            onNavigate = onNavigate,
            onDragPreviewChange = onDragPreviewChange,
            modifier = modifier
        )
    }
}

/**
 * Barre de navigation flottante de type capsule / dock pour le mode One UI (One UI 7).
 * Ratios d'arcs de cercles concentriques strictement respectés (R_inner = R_outer - Marge).
 */
@Composable
private fun OneUiFloatingBottomNavBar(
    tabs: List<BottomNavTab>,
    activeTab: BottomNavTab?,
    onNavigate: (String) -> Unit,
    onDragPreviewChange: (BottomNavTab?) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiStyle = LocalGeoTowerUiStyle.current
    val sizing = uiStyle.sizing
    val isDark = uiStyle.isDark
    val isOled = uiStyle.isOled
    val layoutDirection = LocalLayoutDirection.current
    val haptic = LocalHapticFeedback.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val systemNavBars = WindowInsets.navigationBars.asPaddingValues()
    val bottomInset = resolveBottomNavBarInset(maxGestureInset = 4.dp)

    val leftInset = systemNavBars.calculateLeftPadding(layoutDirection)
    val rightInset = systemNavBars.calculateRightPadding(layoutDirection)

    val opacity = AppConfig.floatingUiOpacityProgress
    val useLiquidGlass = AppConfig.bottomNavLiquidGlass.value
    val backdrop = LocalLiquidGlassBackdrop.current
    val hasLiveBackdrop = useLiquidGlass && backdrop != null && backdrop.isRecordingEnabled && isLiveLiquidGlassSupported()
    val effectiveBarAlpha = AppConfig.floatingUiAlpha
    val glassAlphaScale = 0.72f + 0.28f * opacity
    val density = androidx.compose.ui.platform.LocalDensity.current
    val blurRadiusPx = with(density) { sizing.component(12.dp).toPx() }

    val floatingBarBgColor = when {
        isDark && isOled -> Color(0xFF201F23)
        isDark -> Color(0xFF28272C)
        else -> Color(0xFFF3F4F7)
    }.copy(alpha = effectiveBarAlpha)
    val floatingBarBorderColor = AppConfig.floatingUiBorderColor()

    val barContainerBrush = liquidGlassOuterBrush(
        isDark = isDark,
        isOled = isOled,
        alphaScale = glassAlphaScale,
        hasLiveBackdrop = hasLiveBackdrop
    )
    val barRimBrush = liquidGlassOuterRimBrush(isDark = isDark, alphaScale = glassAlphaScale)
    val barSheenBrush = liquidGlassInnerSheenBrush(isDark = isDark)

    // Géométrie concentrique exacte :
    // Hauteur totale H = 58.dp => Rayon extérieur R_outer = 29.dp.
    // Marge uniforme M = 4.dp sur les 4 côtés.
    // Hauteur intérieure = 50.dp => Rayon intérieur R_inner = 25.dp.
    val barHeight = sizing.component(58.dp)
    val uniformMargin = sizing.spacing(4.dp)

    // En mode One UI, la capsule adapte sa largeur au nombre d'onglets au lieu de s'étirer
    val itemWidth = sizing.component(72.dp)
    val targetBarWidth = itemWidth * tabs.size + uniformMargin * 2
    var dragPreviewTab by remember { mutableStateOf<BottomNavTab?>(null) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var pendingTab by remember { mutableStateOf<BottomNavTab?>(null) }
    LaunchedEffect(activeTab) {
        if (pendingTab != null && activeTab == pendingTab) {
            pendingTab = null
        }
    }
    LaunchedEffect(pendingTab) {
        if (pendingTab != null) {
            kotlinx.coroutines.delay(400L)
            pendingTab = null
        }
    }
    val displayTab = dragPreviewTab ?: pendingTab ?: activeTab
    val animatedBarWidth by animateDpAsState(
        targetValue = targetBarWidth,
        animationSpec = if (PowerProfile.isEcoPlus) snap() else spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "oneui_bar_width"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = sizing.spacing(16.dp) + leftInset,
                end = sizing.spacing(16.dp) + rightInset,
                bottom = bottomInset + sizing.spacing(16.dp),
                top = sizing.spacing(6.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = animatedBarWidth)
                .fillMaxWidth()
                .height(barHeight),
            shape = if (useLiquidGlass) androidx.compose.ui.graphics.RectangleShape else CircleShape,
            color = if (useLiquidGlass) Color.Transparent else floatingBarBgColor,
            border = if (useLiquidGlass) null else BorderStroke(1.dp, floatingBarBorderColor),
            shadowElevation = if (useLiquidGlass) 0.dp else sizing.component(4.dp * opacity),
            tonalElevation = if (useLiquidGlass || opacity < 1f) 0.dp else 4.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Couche 1 : capsule de verre (clippée en pilule + ombre douce + flou/réfraction AGSL)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (useLiquidGlass) {
                                Modifier.graphicsLayer {
                                    shadowElevation = sizing.component(10.dp * glassAlphaScale).toPx()
                                    shape = CircleShape
                                    clip = true
                                }
                            } else {
                                Modifier.clip(CircleShape)
                            }
                        )
                ) {
                    if (hasLiveBackdrop) {
                        LiquidGlassBackdropLayer(
                            backdrop = backdrop,
                            shape = CircleShape,
                            blurRadiusPx = blurRadiusPx,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    if (useLiquidGlass) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(barContainerBrush)
                                .background(barSheenBrush)
                                .border(BorderStroke(1.dp, barRimBrush), CircleShape)
                        )
                    }
                }
                // Couche 2 (non clippée en mode Liquid Glass) : la goutte active peut déborder de la barre
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(uniformMargin)
                    .bottomNavDraggable(
                        tabs = tabs,
                        activeTab = activeTab,
                        onCommitTab = { tab ->
                            if (tab != activeTab) {
                                pendingTab = tab
                            }
                            dragFraction = null
                            onNavigate(tab.route)
                            dragPreviewTab = null
                            onDragPreviewChange(null)
                        },
                        haptic = haptic,
                        isRtl = isRtl,
                        onDragPreview = { tab ->
                            dragPreviewTab = tab
                            onDragPreviewChange(tab)
                        },
                        onDragFractionChange = { fraction ->
                            dragFraction = fraction
                        }
                    )
            ) {
                val tabCount = tabs.size
                val tabWidth = maxWidth / tabCount
                val activeIndex = tabs.indexOf(displayTab)

                val activeItemBgColor = if (isDark) {
                    Color(0xFF48464E).copy(alpha = (0.55f + 0.45f * opacity).coerceAtMost(1f))
                } else {
                    Color(0xFFD6D8E2).copy(alpha = (0.60f + 0.40f * opacity).coerceAtMost(1f))
                }
                val pillFillBrush = liquidGlassPillBrush(isDark = isDark, alphaScale = glassAlphaScale)
                val pillRimBrush = liquidGlassPillRimBrush(isDark = isDark)

                // Animation GPU fluide (translationX + déformation élastique Liquid Glass liée à la vitesse)
                if (activeIndex >= 0) {
                    val isEcoPlus = PowerProfile.isEcoPlus
                    val pillIndex = remember { Animatable(activeIndex.toFloat()) }
                    val directionSign = if (isRtl) -1f else 1f
                    var isDragging by remember { mutableStateOf(false) }

                    LaunchedEffect(activeIndex, dragFraction, isEcoPlus, useLiquidGlass) {
                        val dragTarget = dragFraction
                        if (dragTarget != null) {
                            isDragging = true
                            val clamped = dragTarget.coerceIn(0f, (tabCount - 1).coerceAtLeast(0).toFloat())
                            pillIndex.snapTo(clamped)
                        } else {
                            val target = activeIndex.toFloat()
                            if (isEcoPlus) {
                                pillIndex.snapTo(target)
                            } else {
                                pillIndex.animateTo(
                                    targetValue = target,
                                    animationSpec = if (useLiquidGlass) {
                                        // Physique liquide façon iOS 26 : léger dépassement et rebond de tension de surface
                                        spring(
                                            dampingRatio = if (isDragging) 0.64f else 0.58f,
                                            stiffness = if (isDragging) 360f else 310f
                                        )
                                    } else {
                                        spring(
                                            dampingRatio = if (isDragging) 0.84f else 0.82f,
                                            stiffness = if (isDragging) 480f else 380f
                                        )
                                    }
                                )
                            }
                            isDragging = false
                        }
                    }

                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val tabWidthPx = with(density) { tabWidth.toPx() }
                    val dragMorph = remember { Animatable(0f) }
                    LaunchedEffect(isDragging, useLiquidGlass, isEcoPlus) {
                        val target = if (useLiquidGlass && !isEcoPlus && isDragging) 1f else 0f
                        if (isEcoPlus) {
                            dragMorph.snapTo(target)
                        } else {
                            dragMorph.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = 0.56f,
                                    stiffness = 380f
                                )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(tabWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                val velocity = pillIndex.velocity
                                val normalizedSpeed = (kotlin.math.abs(velocity) / 10f).coerceIn(0f, 1.35f)
                                if (useLiquidGlass) {
                                    // Goutte Liquid Glass façon Apple iOS 26 : fort étirement fluide et rebond gélatineux
                                    val lift = dragMorph.value
                                    val stretch = if (isEcoPlus) 0f else normalizedSpeed * 0.34f
                                    val bulge = if (isEcoPlus) 0f else normalizedSpeed * 0.16f
                                    translationX = pillIndex.value * tabWidthPx * directionSign
                                    scaleX = 1f + stretch + lift * 0.24f
                                    scaleY = 1f + bulge + lift * 0.34f
                                    shadowElevation = (lift * 16.dp.toPx() + normalizedSpeed * 8.dp.toPx())
                                    shape = CircleShape
                                } else {
                                    val stretch = if (isEcoPlus) 0f else normalizedSpeed.coerceAtMost(1f) * 0.06f
                                    val squash = if (isEcoPlus) 0f else normalizedSpeed.coerceAtMost(1f) * 0.04f
                                    translationX = pillIndex.value * tabWidthPx * directionSign
                                    scaleX = 1f + stretch
                                    scaleY = 1f - squash
                                }
                            }
                            .clip(CircleShape)
                            .then(
                                if (useLiquidGlass) {
                                    Modifier
                                        .background(pillFillBrush)
                                        .border(BorderStroke(0.9.dp, pillRimBrush), CircleShape)
                                } else {
                                    Modifier.background(activeItemBgColor)
                                }
                            )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = displayTab == tab
                        OneUiBottomNavItem(
                            tab = tab,
                            isSelected = isSelected,
                            opacity = opacity,
                            onNavigate = onNavigate,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
            }
        }
    }
}

/**
 * Styles partagés d'effet "Liquid Glass" (surface translucide, reflet spéculaire diagonal
 * et lentille active) pour la barre flottante et le rail latéral One UI.
 * Sur Android 12+ (flou GPU) et Android 13+ (réfraction AGSL), le fond s'éclaircit pour
 * laisser transparaître le contenu flouté en temps réel.
 */
internal fun liquidGlassOuterBrush(
    isDark: Boolean,
    isOled: Boolean,
    alphaScale: Float,
    hasLiveBackdrop: Boolean = false
): Brush {
    val topAlpha = (if (hasLiveBackdrop) {
        if (isDark) 0.30f else 0.42f
    } else {
        if (isDark) 0.58f else 0.72f
    }) * alphaScale
    val bottomAlpha = (if (hasLiveBackdrop) {
        if (isDark) 0.46f else 0.58f
    } else {
        if (isDark) 0.78f else 0.86f
    }) * alphaScale
    return when {
        isDark && isOled -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF282730).copy(alpha = topAlpha),
                Color(0xFF141319).copy(alpha = bottomAlpha)
            )
        )
        isDark -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF34333E).copy(alpha = topAlpha),
                Color(0xFF1E1D25).copy(alpha = bottomAlpha)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF).copy(alpha = topAlpha),
                Color(0xFFEEF1F7).copy(alpha = bottomAlpha)
            )
        )
    }
}

internal fun liquidGlassInnerSheenBrush(isDark: Boolean): Brush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = if (isDark) 0.16f else 0.55f),
    0.42f to Color.White.copy(alpha = if (isDark) 0.03f else 0.12f),
    1f to Color.Black.copy(alpha = if (isDark) 0.18f else 0.04f)
)

internal fun liquidGlassOuterRimBrush(isDark: Boolean, alphaScale: Float): Brush = Brush.linearGradient(
    colors = if (isDark) {
        listOf(
            Color.White.copy(alpha = 0.46f * alphaScale),
            Color.White.copy(alpha = 0.10f * alphaScale),
            Color.White.copy(alpha = 0.08f * alphaScale),
            Color.White.copy(alpha = 0.28f * alphaScale)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.92f * alphaScale),
            Color(0xFFCFD6E4).copy(alpha = 0.45f * alphaScale),
            Color(0xFFBFC8DA).copy(alpha = 0.35f * alphaScale),
            Color.White.copy(alpha = 0.78f * alphaScale)
        )
    }
)

internal fun liquidGlassPillBrush(isDark: Boolean, alphaScale: Float): Brush = if (isDark) {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.34f * alphaScale),
            Color.White.copy(alpha = 0.18f * alphaScale),
            Color.White.copy(alpha = 0.12f * alphaScale)
        )
    )
} else {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.96f * alphaScale),
            Color(0xFFF3F6FC).copy(alpha = 0.80f * alphaScale),
            Color(0xFFE5EAF4).copy(alpha = 0.72f * alphaScale)
        )
    )
}

internal fun liquidGlassPillRimBrush(isDark: Boolean): Brush = Brush.verticalGradient(
    colors = if (isDark) {
        listOf(
            Color.White.copy(alpha = 0.68f),
            Color.White.copy(alpha = 0.16f),
            Color.White.copy(alpha = 0.34f)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 1f),
            Color(0xFFD7DEEC).copy(alpha = 0.45f),
            Color.White.copy(alpha = 0.84f)
        )
    }
)

/**
 * Bouton individuel One UI. L'arrière-plan actif est assuré par la pastille de glissement.
 */
@Composable
private fun OneUiBottomNavItem(
    tab: BottomNavTab,
    isSelected: Boolean,
    opacity: Float,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiStyle = LocalGeoTowerUiStyle.current
    val sizing = uiStyle.sizing
    val isDark = uiStyle.isDark

    val selectedContentColor = if (isDark) Color.White else Color(0xFF141416)
    val unselectedContentColor = if (isDark) {
        Color(0xFFE2E2E8)
    } else {
        Color(0xFF28292E)
    }

    val animatedContentColor by animateColorAsState(
        targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
        animationSpec = if (PowerProfile.isEcoPlus) snap() else tween(
            durationMillis = 180,
            easing = FastOutSlowInEasing
        ),
        label = "oneui_tab_content"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .semantics {
                role = Role.Tab
                selected = isSelected
                onClick {
                    onNavigate(tab.route)
                    true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sizing.spacing(2.dp))
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = stringResource(tab.labelRes),
                tint = animatedContentColor,
                modifier = Modifier.size(sizing.component(20.dp))
            )
            Spacer(modifier = Modifier.height(sizing.spacing(2.dp)))
            Text(
                text = stringResource(tab.labelRes),
                fontSize = sizing.text(9.sp),
                lineHeight = sizing.text(12.sp),
                letterSpacing = (-0.3).sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = animatedContentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Barre de navigation classique Material 3 ancrée en bas pour le mode standard.
 * Marges de sécurité latérales et taille de texte ajustée pour éliminer toute coupure aux bords.
 */
@Composable
private fun StandardBottomNavBar(
    tabs: List<BottomNavTab>,
    activeTab: BottomNavTab?,
    onNavigate: (String) -> Unit,
    onDragPreviewChange: (BottomNavTab?) -> Unit,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val layoutDirection = LocalLayoutDirection.current
    val haptic = LocalHapticFeedback.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val systemNavBars = WindowInsets.navigationBars.asPaddingValues()
    val bottomInset = resolveBottomNavBarInset(maxGestureInset = 3.dp)

    val customInsets = WindowInsets(
        left = systemNavBars.calculateLeftPadding(layoutDirection),
        top = 0.dp,
        right = systemNavBars.calculateRightPadding(layoutDirection),
        bottom = bottomInset
    )

    var dragPreviewTab by remember { mutableStateOf<BottomNavTab?>(null) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var pendingTab by remember { mutableStateOf<BottomNavTab?>(null) }
    LaunchedEffect(activeTab) {
        if (pendingTab != null && activeTab == pendingTab) {
            pendingTab = null
        }
    }
    LaunchedEffect(pendingTab) {
        if (pendingTab != null) {
            kotlinx.coroutines.delay(400L)
            pendingTab = null
        }
    }
    val displayTab = dragPreviewTab ?: pendingTab ?: activeTab

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = AppConfig.floatingUiAlpha),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 3.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(customInsets)
                .height(sizing.component(64.dp))
                .padding(horizontal = sizing.spacing(8.dp))
                .bottomNavDraggable(
                    tabs = tabs,
                    activeTab = activeTab,
                    onCommitTab = { tab ->
                        if (tab != activeTab) {
                            pendingTab = tab
                        }
                        dragFraction = null
                        onNavigate(tab.route)
                        dragPreviewTab = null
                        onDragPreviewChange(null)
                    },
                    haptic = haptic,
                    isRtl = isRtl,
                    onDragPreview = { tab ->
                        dragPreviewTab = tab
                        onDragPreviewChange(tab)
                    },
                    onDragFractionChange = { fraction ->
                        dragFraction = fraction
                    }
                )
        ) {
            val tabCount = tabs.size
            val tabWidth = maxWidth / tabCount
            val activeIndex = tabs.indexOf(displayTab)
            val indicatorWidth = sizing.component(48.dp)
            val indicatorHeight = sizing.component(28.dp)
            val indicatorTop = sizing.spacing(8.dp)

            // Animation GPU fluide entre chaque bouton (désactivée en mode éco +)
            if (activeIndex >= 0) {
                val isEcoPlus = PowerProfile.isEcoPlus
                val pillIndex = remember { Animatable(activeIndex.toFloat()) }
                val directionSign = if (isRtl) -1f else 1f
                var isDragging by remember { mutableStateOf(false) }

                LaunchedEffect(activeIndex, dragFraction, isEcoPlus) {
                    val dragTarget = dragFraction
                    if (dragTarget != null) {
                        isDragging = true
                        val clamped = dragTarget.coerceIn(0f, (tabCount - 1).coerceAtLeast(0).toFloat())
                        pillIndex.snapTo(clamped)
                    } else {
                        val target = activeIndex.toFloat()
                        if (isEcoPlus) {
                            pillIndex.snapTo(target)
                        } else {
                            pillIndex.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = if (isDragging) 0.84f else 0.82f,
                                    stiffness = if (isDragging) 480f else 380f
                                )
                            )
                        }
                        isDragging = false
                    }
                }

                val density = androidx.compose.ui.platform.LocalDensity.current
                val tabWidthPx = with(density) { tabWidth.toPx() }
                val indicatorOffsetPx = with(density) { ((tabWidth - indicatorWidth) / 2).toPx() }
                val indicatorTopPx = with(density) { indicatorTop.toPx() }

                Box(
                    modifier = Modifier
                        .width(indicatorWidth)
                        .height(indicatorHeight)
                        .graphicsLayer {
                            val velocity = pillIndex.velocity
                            val normalizedSpeed = (kotlin.math.abs(velocity) / 14f).coerceIn(0f, 1f)
                            val stretch = if (isEcoPlus) 0f else normalizedSpeed * 0.14f
                            translationX = (pillIndex.value * tabWidthPx + indicatorOffsetPx) * directionSign
                            translationY = indicatorTopPx
                            scaleX = 1f + stretch
                        }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = displayTab == tab
                    StandardBottomNavItem(
                        tab = tab,
                        isSelected = isSelected,
                        indicatorWidth = indicatorWidth,
                        indicatorHeight = indicatorHeight,
                        indicatorTop = indicatorTop,
                        onNavigate = onNavigate,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Élément individuel en mode standard : indicateur compact et texte protégé anti-coupure.
 */
@Composable
private fun StandardBottomNavItem(
    tab: BottomNavTab,
    isSelected: Boolean,
    indicatorWidth: Dp,
    indicatorHeight: Dp,
    indicatorTop: Dp,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val isEcoPlus = PowerProfile.isEcoPlus
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = if (isEcoPlus) snap() else tween(
            durationMillis = 180,
            easing = FastOutSlowInEasing
        ),
        label = "standard_tab_icon"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = if (isEcoPlus) snap() else tween(
            durationMillis = 180,
            easing = FastOutSlowInEasing
        ),
        label = "standard_tab_label"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .semantics {
                role = Role.Tab
                selected = isSelected
                onClick {
                    onNavigate(tab.route)
                    true
                }
            }
            .padding(top = indicatorTop, bottom = sizing.spacing(4.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(
            modifier = Modifier
                .height(indicatorHeight)
                .width(indicatorWidth),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = stringResource(tab.labelRes),
                tint = iconColor,
                modifier = Modifier.size(sizing.component(19.dp))
            )
        }
        Spacer(modifier = Modifier.height(sizing.spacing(3.dp)))
        Text(
            text = stringResource(tab.labelRes),
            fontSize = sizing.text(9.sp),
            lineHeight = sizing.text(12.sp),
            letterSpacing = (-0.3).sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Gestionnaire de geste fluide pour la barre de navigation :
 * - Permet de faire glisser son doigt horizontalement sur la barre pour changer de page en continu et à la volée
 * - Déclenche un retour haptique à chaque transition d'onglet franchie
 * - Gère le balayage rapide (swipe / flick)
 * - Maintient le clic / tap direct
 * - Ne s'interrompt jamais pendant le glissement grâce à rememberUpdatedState
 */
@Composable
private fun Modifier.bottomNavDraggable(
    tabs: List<BottomNavTab>,
    activeTab: BottomNavTab?,
    onCommitTab: (BottomNavTab) -> Unit,
    haptic: HapticFeedback,
    isRtl: Boolean,
    onDragPreview: (BottomNavTab?) -> Unit = {},
    onDragFractionChange: (Float?) -> Unit = {}
): Modifier {
    val currentTabs by rememberUpdatedState(tabs)
    val currentActiveTab by rememberUpdatedState(activeTab)
    val currentOnCommitTab by rememberUpdatedState(onCommitTab)
    val currentHaptic by rememberUpdatedState(haptic)
    val currentIsRtl by rememberUpdatedState(isRtl)
    val currentOnDragPreview by rememberUpdatedState(onDragPreview)
    val currentOnDragFractionChange by rememberUpdatedState(onDragFractionChange)

    return this.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val tabCount = currentTabs.size
            if (tabCount == 0) return@awaitEachGesture

            val tabWidthPx = size.width.toFloat() / tabCount
            val startX = down.position.x
            val rawStartIndex = kotlin.math.floor(startX / tabWidthPx).toInt().coerceIn(0, tabCount - 1)
            val startIndex = if (currentIsRtl) (tabCount - 1 - rawStartIndex) else rawStartIndex
            var previewIndex = startIndex
            var previewTab = currentTabs.getOrNull(startIndex)
            var hasDragged = false
            var committed = false

            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val pointer = event.changes.firstOrNull { it.id == down.id } ?: break

                    if (!pointer.pressed) {
                        currentOnDragFractionChange(null)
                        val targetTab = if (!hasDragged) {
                            currentTabs.getOrNull(startIndex)
                        } else {
                            previewTab ?: run {
                                val diffX = pointer.position.x - startX
                                val swipeThreshold = viewConfiguration.touchSlop * 1.5f
                                val forward = if (currentIsRtl) diffX < -swipeThreshold else diffX > swipeThreshold
                                val backward = if (currentIsRtl) diffX > swipeThreshold else diffX < -swipeThreshold
                                val currentIdx = currentTabs.indexOf(currentActiveTab).coerceAtLeast(0)
                                when {
                                    forward && currentIdx < tabCount - 1 -> currentTabs[currentIdx + 1]
                                    backward && currentIdx > 0 -> currentTabs[currentIdx - 1]
                                    else -> null
                                }
                            }
                        }
                        if (targetTab != null) {
                            if (!hasDragged) {
                                currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            committed = true
                            currentOnCommitTab(targetTab)
                        }
                        break
                    }

                    val currentX = pointer.position.x
                    val diffX = currentX - startX
                    val diffY = pointer.position.y - down.position.y

                    if (!hasDragged) {
                        val absX = kotlin.math.abs(diffX)
                        val absY = kotlin.math.abs(diffY)
                        if (absX > viewConfiguration.touchSlop && absX > absY) {
                            hasDragged = true
                        }
                    }

                    if (hasDragged) {
                        pointer.consume()
                        val liveTabCount = currentTabs.size
                        if (liveTabCount > 0) {
                            val liveWidthPx = size.width.toFloat() / liveTabCount
                            val rawFraction = (currentX / liveWidthPx - 0.5f).coerceIn(0f, (liveTabCount - 1).toFloat())
                            val logicalFraction = if (currentIsRtl) ((liveTabCount - 1) - rawFraction) else rawFraction
                            currentOnDragFractionChange(logicalFraction)
                            val rawTargetIndex = kotlin.math.floor(currentX / liveWidthPx).toInt().coerceIn(0, liveTabCount - 1)
                            val targetIndex = if (currentIsRtl) (liveTabCount - 1 - rawTargetIndex) else rawTargetIndex
                            if (targetIndex != previewIndex) {
                                previewIndex = targetIndex
                                previewTab = currentTabs.getOrNull(targetIndex)
                                currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnDragPreview(previewTab)
                            }
                        }
                    }
                }
            } finally {
                currentOnDragFractionChange(null)
                if (!committed) {
                    currentOnDragPreview(null)
                }
            }
        }
    }
}
