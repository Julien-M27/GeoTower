package fr.geotower.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import fr.geotower.ui.theme.LocalGeoTowerUiStyle
import fr.geotower.utils.AppConfig
import fr.geotower.utils.LocationReadiness
import fr.geotower.utils.PowerProfile
import fr.geotower.utils.rememberLocationReadinessState

/** Marge de gauche réservée sur les écrans bord à bord (cartes) lorsque la capsule verticale One UI est à gauche. */
val LocalGeoTowerNavRailStartPadding = compositionLocalOf { 0.dp }

/** Marge de droite réservée sur les écrans bord à bord (cartes) lorsque la capsule verticale One UI est à droite. */
val LocalGeoTowerNavRailEndPadding = compositionLocalOf { 0.dp }

/** État partagé permettant de masquer temporairement la barre latérale lorsqu'un volet de détail plein côté est ouvert. */
object NavRailVisibilityState {
    val hiddenForSplitPane = mutableStateOf(false)
}

/**
 * Barre de navigation verticale adaptative pour les écrans moyens/grands (foldables dépliés,
 * tablettes, mode bureau).
 *
 * Alignée visuellement et fonctionnellement sur [GeoTowerBottomNavBar] :
 * - largeur fixe (ne se replie jamais et ne saute pas au clic) ;
 * - couleurs opaques cohérentes avec les thèmes One UI / OLED / Clair / Sombre ;
 * - glissement vertical continu (drag/swipe) avec retour haptique et pastille animée.
 */
@Composable
fun GeoTowerNavigationRail(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onDragPreviewChange: (BottomNavTab?) -> Unit = {},
    isEndSide: Boolean = false,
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
        OneUiFloatingNavRail(
            tabs = tabs,
            activeTab = activeTab,
            onNavigate = onNavigate,
            onDragPreviewChange = onDragPreviewChange,
            isEndSide = isEndSide,
            modifier = modifier
        )
    } else {
        StandardNavRail(
            tabs = tabs,
            activeTab = activeTab,
            onNavigate = onNavigate,
            onDragPreviewChange = onDragPreviewChange,
            isEndSide = isEndSide,
            modifier = modifier
        )
    }
}

@Composable
private fun OneUiFloatingNavRail(
    tabs: List<BottomNavTab>,
    activeTab: BottomNavTab?,
    onNavigate: (String) -> Unit,
    onDragPreviewChange: (BottomNavTab?) -> Unit,
    isEndSide: Boolean,
    modifier: Modifier = Modifier
) {
    val uiStyle = LocalGeoTowerUiStyle.current
    val sizing = uiStyle.sizing
    val isDark = uiStyle.isDark
    val isOled = uiStyle.isOled
    val haptic = LocalHapticFeedback.current

    val opacity = AppConfig.floatingUiOpacityProgress
    val useLiquidGlass = AppConfig.bottomNavLiquidGlass.value
    val backdrop = LocalLiquidGlassBackdrop.current
    val hasLiveBackdrop = useLiquidGlass && backdrop != null && backdrop.isRecordingEnabled && isLiveLiquidGlassSupported()
    val effectiveBarAlpha = AppConfig.floatingUiAlpha
    val glassAlphaScale = 0.72f + 0.28f * opacity
    val density = androidx.compose.ui.platform.LocalDensity.current
    val blurRadiusPx = with(density) { sizing.component(12.dp).toPx() }

    val railContainerBg = when {
        isDark && isOled -> Color(0xFF201F23)
        isDark -> Color(0xFF28272C)
        else -> Color(0xFFF3F4F7)
    }.copy(alpha = effectiveBarAlpha)
    val borderColor = AppConfig.floatingUiBorderColor()
    val activeItemBgColor = if (isDark) {
        Color(0xFF48464E).copy(alpha = (0.55f + 0.45f * opacity).coerceAtMost(1f))
    } else {
        Color(0xFFD6D8E2).copy(alpha = (0.60f + 0.40f * opacity).coerceAtMost(1f))
    }

    val railContainerBrush = liquidGlassOuterBrush(
        isDark = isDark,
        isOled = isOled,
        alphaScale = glassAlphaScale,
        hasLiveBackdrop = hasLiveBackdrop
    )
    val railRimBrush = liquidGlassOuterRimBrush(isDark = isDark, alphaScale = glassAlphaScale)
    val railSheenBrush = liquidGlassInnerSheenBrush(isDark = isDark)
    val pillFillBrush = liquidGlassPillBrush(isDark = isDark, alphaScale = glassAlphaScale)
    val pillRimBrush = liquidGlassPillRimBrush(isDark = isDark)
    val selectedContentColor = if (isDark) Color.White else Color(0xFF141416)
    val unselectedContentColor = if (isDark) Color(0xFFE2E2E8) else Color(0xFF28292E)

    val railWidth = sizing.component(68.dp)
    val itemHeight = sizing.component(60.dp)
    val uniformMargin = sizing.spacing(4.dp)
    val targetRailHeight = itemHeight * tabs.size + uniformMargin * 2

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

    val sideInset = if (isEndSide) WindowInsetsSides.End else WindowInsetsSides.Start
    Box(
        modifier = modifier
            .fillMaxHeight()
            .zIndex(1f)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + sideInset))
            .padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .width(railWidth)
                .height(targetRailHeight),
            shape = if (useLiquidGlass) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(railWidth / 2),
            color = if (useLiquidGlass) Color.Transparent else railContainerBg,
            border = if (useLiquidGlass) null else BorderStroke(1.dp, borderColor),
            shadowElevation = if (useLiquidGlass) 0.dp else sizing.component(4.dp * opacity),
            tonalElevation = if (useLiquidGlass || opacity < 1f) 0.dp else 4.dp
        ) {
            val railShape = RoundedCornerShape(railWidth / 2)
            Box(modifier = Modifier.fillMaxSize()) {
                // Couche 1 : capsule de verre (clippée + ombre douce + flou/réfraction AGSL)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (useLiquidGlass) {
                                Modifier.graphicsLayer {
                                    shadowElevation = sizing.component(10.dp * glassAlphaScale).toPx()
                                    shape = railShape
                                    clip = true
                                }
                            } else {
                                Modifier.clip(railShape)
                            }
                        )
                ) {
                    if (hasLiveBackdrop) {
                        LiquidGlassBackdropLayer(
                            backdrop = backdrop,
                            shape = railShape,
                            blurRadiusPx = blurRadiusPx,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    if (useLiquidGlass) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(railContainerBrush)
                                .background(railSheenBrush)
                                .border(BorderStroke(1.dp, railRimBrush), railShape)
                        )
                    }
                }
                // Couche 2 (non clippée en mode Liquid Glass) : la goutte active peut déborder du rail
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(uniformMargin)
                    .verticalNavDraggable(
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
                        onDragPreview = { tab ->
                            dragPreviewTab = tab
                            onDragPreviewChange(tab)
                        },
                        onDragFractionChange = { fraction ->
                            dragFraction = fraction
                        }
                    )
            ) {
                val tabCount = tabs.size.coerceAtLeast(1)
                val tabHeight = maxHeight / tabCount
                val activeIndex = tabs.indexOf(displayTab)

                if (activeIndex >= 0) {
                    val isEcoPlus = PowerProfile.isEcoPlus
                    val pillIndex = remember { Animatable(activeIndex.toFloat()) }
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
                    val tabHeightPx = with(density) { tabHeight.toPx() }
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
                            .fillMaxWidth()
                            .height(tabHeight)
                            .graphicsLayer {
                                val velocity = pillIndex.velocity
                                val normalizedSpeed = (kotlin.math.abs(velocity) / 10f).coerceIn(0f, 1.35f)
                                if (useLiquidGlass) {
                                    // Goutte Liquid Glass façon Apple iOS 26 : fort étirement fluide et rebond gélatineux
                                    val lift = dragMorph.value
                                    val stretch = if (isEcoPlus) 0f else normalizedSpeed * 0.34f
                                    val bulge = if (isEcoPlus) 0f else normalizedSpeed * 0.16f
                                    translationY = pillIndex.value * tabHeightPx
                                    scaleX = 1f + bulge + lift * 0.34f
                                    scaleY = 1f + stretch + lift * 0.24f
                                    shadowElevation = (lift * 16.dp.toPx() + normalizedSpeed * 8.dp.toPx())
                                    shape = CircleShape
                                } else {
                                    val stretch = if (isEcoPlus) 0f else normalizedSpeed.coerceAtMost(1f) * 0.06f
                                    val squash = if (isEcoPlus) 0f else normalizedSpeed.coerceAtMost(1f) * 0.04f
                                    translationY = pillIndex.value * tabHeightPx
                                    scaleX = 1f - squash
                                    scaleY = 1f + stretch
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

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    tabs.forEach { tab ->
                        val isSelected = displayTab == tab
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                            animationSpec = if (PowerProfile.isEcoPlus) snap() else tween(
                                durationMillis = 180,
                                easing = FastOutSlowInEasing
                            ),
                            label = "oneui_rail_content"
                        )
                        VerticalNavItem(
                            tab = tab,
                            isSelected = isSelected,
                            contentColor = contentColor,
                            onNavigate = onNavigate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun StandardNavRail(
    tabs: List<BottomNavTab>,
    activeTab: BottomNavTab?,
    onNavigate: (String) -> Unit,
    onDragPreviewChange: (BottomNavTab?) -> Unit,
    isEndSide: Boolean,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val haptic = LocalHapticFeedback.current
    val railWidth = sizing.component(76.dp)
    val itemHeight = sizing.component(60.dp)
    val indicatorWidth = sizing.component(48.dp)
    val indicatorHeight = sizing.component(28.dp)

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

    val sideInset = if (isEndSide) WindowInsetsSides.End else WindowInsetsSides.Start
    Surface(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .zIndex(1f),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + sideInset)),
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight * tabs.size)
                        .padding(horizontal = sizing.spacing(4.dp))
                        .verticalNavDraggable(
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
                            onDragPreview = { tab ->
                                dragPreviewTab = tab
                                onDragPreviewChange(tab)
                            },
                            onDragFractionChange = { fraction ->
                                dragFraction = fraction
                            }
                        )
                ) {
                    val tabCount = tabs.size.coerceAtLeast(1)
                    val tabHeight = maxHeight / tabCount
                    val activeIndex = tabs.indexOf(displayTab)

                    if (activeIndex >= 0) {
                        val isEcoPlus = PowerProfile.isEcoPlus
                        val pillIndex = remember { Animatable(activeIndex.toFloat()) }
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
                        val tabHeightPx = with(density) { tabHeight.toPx() }
                        val indicatorTopOffsetPx = with(density) { ((tabHeight - indicatorHeight) / 2f).toPx() }
                        val indicatorLeftPx = with(density) { ((maxWidth - indicatorWidth) / 2).toPx() }

                        Box(
                            modifier = Modifier
                                .width(indicatorWidth)
                                .height(indicatorHeight)
                                .graphicsLayer {
                                    val velocity = pillIndex.velocity
                                    val normalizedSpeed = (kotlin.math.abs(velocity) / 14f).coerceIn(0f, 1f)
                                    val stretch = if (isEcoPlus) 0f else normalizedSpeed * 0.14f
                                    translationX = indicatorLeftPx
                                    translationY = pillIndex.value * tabHeightPx + indicatorTopOffsetPx
                                    scaleY = 1f + stretch
                                }
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        tabs.forEach { tab ->
                            val isSelected = displayTab == tab
                            val contentColor by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = if (PowerProfile.isEcoPlus) snap() else tween(
                                    durationMillis = 180,
                                    easing = FastOutSlowInEasing
                                ),
                                label = "standard_rail_content"
                            )
                            VerticalNavItem(
                                tab = tab,
                                isSelected = isSelected,
                                contentColor = contentColor,
                                onNavigate = onNavigate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                    }
                }
            }

            // Séparateur vertical fin du côté intérieur du rail
            Box(
                modifier = Modifier
                    .align(if (isEndSide) Alignment.CenterStart else Alignment.CenterEnd)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            )
        }
    }
}

@Composable
private fun VerticalNavItem(
    tab: BottomNavTab,
    isSelected: Boolean,
    contentColor: Color,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sizing = LocalGeoTowerUiStyle.current.sizing
    val label = stringResource(tab.labelRes)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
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
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(sizing.component(20.dp))
            )
            Spacer(modifier = Modifier.height(sizing.spacing(2.dp)))
            Text(
                text = label,
                fontSize = sizing.text(9.sp),
                lineHeight = sizing.text(11.sp),
                letterSpacing = (-0.3).sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Gestionnaire de geste vertical fluide pour le rail de navigation :
 * - tap direct sur un onglet ;
 * - glissement vertical continu pour changer d'onglet à la volée avec retour haptique ;
 * - balayage rapide (flick) haut/bas.
 */
@Composable
private fun Modifier.verticalNavDraggable(
    tabs: List<BottomNavTab>,
    activeTab: BottomNavTab?,
    onCommitTab: (BottomNavTab) -> Unit,
    haptic: HapticFeedback,
    onDragPreview: (BottomNavTab?) -> Unit = {},
    onDragFractionChange: (Float?) -> Unit = {}
): Modifier {
    val currentTabs by rememberUpdatedState(tabs)
    val currentActiveTab by rememberUpdatedState(activeTab)
    val currentOnCommitTab by rememberUpdatedState(onCommitTab)
    val currentHaptic by rememberUpdatedState(haptic)
    val currentOnDragPreview by rememberUpdatedState(onDragPreview)
    val currentOnDragFractionChange by rememberUpdatedState(onDragFractionChange)

    return this.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val tabCount = currentTabs.size
            if (tabCount == 0) return@awaitEachGesture

            val tabHeightPx = size.height.toFloat() / tabCount
            val startY = down.position.y
            val startIndex = kotlin.math.floor(startY / tabHeightPx).toInt().coerceIn(0, tabCount - 1)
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
                                val diffY = pointer.position.y - startY
                                val swipeThreshold = viewConfiguration.touchSlop * 1.5f
                                val currentIdx = currentTabs.indexOf(currentActiveTab).coerceAtLeast(0)
                                when {
                                    diffY > swipeThreshold && currentIdx < tabCount - 1 -> currentTabs[currentIdx + 1]
                                    diffY < -swipeThreshold && currentIdx > 0 -> currentTabs[currentIdx - 1]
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

                    val currentY = pointer.position.y
                    val diffY = currentY - startY
                    val diffX = pointer.position.x - down.position.x

                    if (!hasDragged) {
                        val absY = kotlin.math.abs(diffY)
                        val absX = kotlin.math.abs(diffX)
                        if (absY > viewConfiguration.touchSlop && absY > absX) {
                            hasDragged = true
                        }
                    }

                    if (hasDragged) {
                        pointer.consume()
                        val liveTabCount = currentTabs.size
                        if (liveTabCount > 0) {
                            val liveHeightPx = size.height.toFloat() / liveTabCount
                            val fraction = (currentY / liveHeightPx - 0.5f).coerceIn(0f, (liveTabCount - 1).toFloat())
                            currentOnDragFractionChange(fraction)
                            val targetIndex = kotlin.math.floor(currentY / liveHeightPx).toInt().coerceIn(0, liveTabCount - 1)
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
