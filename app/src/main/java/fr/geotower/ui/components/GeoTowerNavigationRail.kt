package fr.geotower.ui.components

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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.mutableIntStateOf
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
    val effectiveBarAlpha = AppConfig.floatingUiAlpha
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
    val selectedContentColor = if (isDark) Color.White else Color(0xFF141416)
    val unselectedContentColor = if (isDark) Color(0xFFE2E2E8) else Color(0xFF28292E)

    val railWidth = sizing.component(68.dp)
    val itemHeight = sizing.component(60.dp)
    val uniformMargin = sizing.spacing(4.dp)
    val targetRailHeight = itemHeight * tabs.size + uniformMargin * 2

    var dragPreviewTab by remember { mutableStateOf<BottomNavTab?>(null) }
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
            shape = RoundedCornerShape(railWidth / 2),
            color = railContainerBg,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = sizing.component(4.dp * opacity),
            tonalElevation = if (opacity < 1f) 0.dp else 4.dp
        ) {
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
                            onNavigate(tab.route)
                            dragPreviewTab = null
                            onDragPreviewChange(null)
                        },
                        haptic = haptic,
                        onDragPreview = { tab ->
                            dragPreviewTab = tab
                            onDragPreviewChange(tab)
                        }
                    )
            ) {
                val tabCount = tabs.size.coerceAtLeast(1)
                val tabHeight = maxHeight / tabCount
                val activeIndex = tabs.indexOf(displayTab)

                if (activeIndex >= 0) {
                    val targetOffset = tabHeight * activeIndex
                    val animatedOffset by animateDpAsState(
                        targetValue = targetOffset,
                        animationSpec = if (PowerProfile.isEcoPlus) snap() else spring(
                            dampingRatio = 0.85f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "oneui_rail_slide"
                    )

                    val pillScale = remember { Animatable(1f) }
                    var previousIndex by remember { mutableIntStateOf(activeIndex) }
                    var isInitialized by remember { mutableStateOf(false) }

                    LaunchedEffect(activeIndex) {
                        if (!isInitialized) {
                            isInitialized = true
                            previousIndex = activeIndex
                            return@LaunchedEffect
                        }
                        if (PowerProfile.isEcoPlus) {
                            pillScale.snapTo(1f)
                            previousIndex = activeIndex
                            return@LaunchedEffect
                        }
                        if (activeIndex != previousIndex) {
                            previousIndex = activeIndex
                            pillScale.animateTo(
                                targetValue = 0.84f,
                                animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing)
                            )
                            pillScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.72f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .offset(y = animatedOffset)
                            .fillMaxWidth()
                            .height(tabHeight)
                            .graphicsLayer {
                                scaleX = pillScale.value
                                scaleY = pillScale.value
                            }
                            .clip(CircleShape)
                            .background(activeItemBgColor)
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
                            animationSpec = if (PowerProfile.isEcoPlus) snap() else spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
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
                                onNavigate(tab.route)
                                dragPreviewTab = null
                                onDragPreviewChange(null)
                            },
                            haptic = haptic,
                            onDragPreview = { tab ->
                                dragPreviewTab = tab
                                onDragPreviewChange(tab)
                            }
                        )
                ) {
                    val tabCount = tabs.size.coerceAtLeast(1)
                    val tabHeight = maxHeight / tabCount
                    val activeIndex = tabs.indexOf(displayTab)

                    if (activeIndex >= 0) {
                        val targetOffsetY = tabHeight * activeIndex + (tabHeight - indicatorHeight) / 2f
                        val animatedOffsetY by animateDpAsState(
                            targetValue = targetOffsetY,
                            animationSpec = if (PowerProfile.isEcoPlus) snap() else spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "standard_rail_slide"
                        )
                        val indicatorLeft = (maxWidth - indicatorWidth) / 2

                        Box(
                            modifier = Modifier
                                .offset(x = indicatorLeft, y = animatedOffsetY)
                                .width(indicatorWidth)
                                .height(indicatorHeight)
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
                            val contentColor = if (isSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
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
    onDragPreview: (BottomNavTab?) -> Unit = {}
): Modifier {
    val currentTabs by rememberUpdatedState(tabs)
    val currentActiveTab by rememberUpdatedState(activeTab)
    val currentOnCommitTab by rememberUpdatedState(onCommitTab)
    val currentHaptic by rememberUpdatedState(haptic)
    val currentOnDragPreview by rememberUpdatedState(onDragPreview)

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
                if (!committed) {
                    currentOnDragPreview(null)
                }
            }
        }
    }
}
