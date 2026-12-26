package fr.geotower.ui.screens.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import fr.geotower.R
import fr.geotower.ui.components.LiquidGlassSurface
import fr.geotower.ui.components.isLiquidGlassEnabled
import fr.geotower.ui.components.isPointInsideShape
import fr.geotower.ui.theme.GeoTowerUiSizing
import fr.geotower.ui.theme.LocalGeoTowerUiStyle

/** Les quatre coins possibles du bouton « Aides », tels qu'ils sont enregistrés. */
private const val TOP_START = "top_start"
private const val TOP_END = "top_end"
private const val BOTTOM_START = "bottom_start"
private const val BOTTOM_END = "bottom_end"

internal val homeHelpCorners = listOf(TOP_START, TOP_END, BOTTOM_START, BOTTOM_END)

/** Taille standard d'un FloatingActionButton Material 3, partagée avec les cibles du glissé. */
private val HOME_HELP_FAB_SIZE = 56.dp

/** Pas vertical entre deux boutons empilés dans un même coin (56.dp de bouton + 16.dp d'écart). */
internal val HOME_HELP_STACK_STEP = 72.dp

internal fun homeHelpStackOffset(slotIndex: Int): Dp =
    HOME_HELP_STACK_STEP * slotIndex.coerceAtLeast(0)

/**
 * Déplacement du bouton « Aides » par appui long, entre ses quatre coins.
 *
 * Il ne se déplace pas comme les éléments du menu, et pour une raison de fond : il n'a que quatre
 * emplacements, et changer son alignement en plein geste le repose ailleurs dans la page —
 * autrement dit le détruit et le recrée, emportant le glissé avec lui.
 *
 * Il reste donc à sa place dans la mise en page, n'est déplacé qu'à l'écran, et le réglage n'est
 * écrit qu'au relâchement. Les quatre cibles apparaissent pendant le geste ([HomeHelpCornerTargets])
 * et celle qui prendra le bouton s'allume : le coin retenu est celui du quart de page où se trouve
 * le doigt, pas une pastille à viser.
 */
@Stable
class HomeHelpDragState internal constructor() {
    var isDragging: Boolean by mutableStateOf(false)
        private set

    /** Coin qui prendra le bouton au relâchement ; nul si le doigt est sorti de la page. */
    var hoveredCorner: String? by mutableStateOf(null)
        private set
    var hoveredSlotIndex: Int by mutableStateOf(0)
        private set

    private var dragOffset: Offset by mutableStateOf(Offset.Zero)

    /** Zone d'accueil et emplacement du bouton, en coordonnées racine. */
    private var contentBounds: Rect = Rect.Zero
    private var slot: Rect = Rect.Zero
    private var grabPoint: Offset = Offset.Zero

    private var isRtl: Boolean = false
    private var haptic: HapticFeedback? = null
    private var onDrop: (String) -> Unit = {}
    private var onDropSlot: ((String, Int) -> Unit)? = null
    private var occupiedCountsProvider: () -> Map<String, Int> = { emptyMap() }
    private var ownCornerProvider: () -> String = { "" }
    private var allowedCorners: List<String> = homeHelpCorners

    internal fun update(
        isRtl: Boolean,
        haptic: HapticFeedback,
        onDrop: (String) -> Unit,
        onDropSlot: ((String, Int) -> Unit)? = null,
        occupiedCountsProvider: () -> Map<String, Int> = { emptyMap() },
        ownCornerProvider: () -> String = { "" },
        allowedCorners: List<String> = homeHelpCorners
    ) {
        this.isRtl = isRtl
        this.haptic = haptic
        this.onDrop = onDrop
        this.onDropSlot = onDropSlot
        this.occupiedCountsProvider = occupiedCountsProvider
        this.ownCornerProvider = ownCornerProvider
        this.allowedCorners = allowedCorners
    }

    internal fun onContentPositioned(coordinates: LayoutCoordinates) {
        contentBounds = Rect(coordinates.positionInRoot(), coordinates.size.toSize())
    }

    internal fun onSlotPositioned(coordinates: LayoutCoordinates) {
        slot = Rect(coordinates.positionInRoot(), coordinates.size.toSize())
    }

    /** Décalage à appliquer au rendu du bouton pour qu'il suive le doigt. */
    fun dragTranslation(): Offset = if (isDragging) dragOffset else Offset.Zero

    fun slotSize(): Size = slot.size

    internal fun startDrag(position: Offset): Boolean {
        if (contentBounds.isEmpty) return false
        grabPoint = position
        dragOffset = Offset.Zero
        val point = slot.topLeft + position
        hoveredCorner = cornerFor(point)
        hoveredSlotIndex = slotIndexFor(point, hoveredCorner)
        isDragging = true
        haptic?.performHapticFeedback(HapticFeedbackType.LongPress)
        return true
    }

    internal fun onDrag(position: Offset) {
        if (!isDragging) return
        // L'emplacement du bouton, lui, ne bouge pas : le réglage n'est écrit qu'au relâchement.
        dragOffset = position - grabPoint

        val point = slot.topLeft + position
        val corner = cornerFor(point)
        val slotIndex = slotIndexFor(point, corner)
        if (corner != hoveredCorner || slotIndex != hoveredSlotIndex) {
            hoveredCorner = corner
            hoveredSlotIndex = slotIndex
            if (corner != null) haptic?.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }

    internal fun endDrag() {
        val corner = hoveredCorner
        val slotIndex = hoveredSlotIndex
        isDragging = false
        hoveredCorner = null
        hoveredSlotIndex = 0
        dragOffset = Offset.Zero
        if (corner != null) {
            val slotCallback = onDropSlot
            if (slotCallback != null) {
                slotCallback(corner, slotIndex)
            } else {
                onDrop(corner)
            }
        }
    }

    private fun slotIndexFor(point: Offset, corner: String?): Int {
        if (corner == null || contentBounds.isEmpty) return 0
        val occupied = occupiedCountsProvider()[corner] ?: 0
        if (occupied <= 0) return 0
        val totalSlots = occupied + 1
        val distFromEdge = if (corner.startsWith("bottom")) {
            (contentBounds.bottom - point.y).coerceAtLeast(0f)
        } else {
            (point.y - contentBounds.top).coerceAtLeast(0f)
        }
        val stepPx = (contentBounds.height * 0.11f).coerceAtLeast(120f)
        val rawIndex = (distFromEdge / stepPx).toInt()
        return rawIndex.coerceIn(0, totalSlots - 1)
    }

    private fun cornerFor(point: Offset): String? {
        if (contentBounds.isEmpty || !contentBounds.contains(point)) return null
        val onLeft = point.x < contentBounds.center.x
        val hasBottom = allowedCorners.any { it.startsWith("bottom") }
        val onTop = if (hasBottom) point.y < contentBounds.center.y else true
        val atStart = if (isRtl) !onLeft else onLeft
        val candidate = when {
            onTop && atStart -> TOP_START
            onTop -> TOP_END
            atStart -> BOTTOM_START
            else -> BOTTOM_END
        }
        return candidate.takeIf { it in allowedCorners }
    }
}

@Composable
fun rememberHomeHelpDragState(
    occupiedCountsProvider: () -> Map<String, Int> = { emptyMap() },
    ownCornerProvider: () -> String = { "" },
    allowedCorners: List<String> = homeHelpCorners,
    onDropSlot: ((String, Int) -> Unit)? = null,
    onDrop: (String) -> Unit = {}
): HomeHelpDragState {
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return remember { HomeHelpDragState() }.also { state ->
        state.update(isRtl, haptic, onDrop, onDropSlot, occupiedCountsProvider, ownCornerProvider, allowedCorners)
    }
}

/**
 * Le bouton « Aides », déplaçable ou non.
 *
 * Comme pour les éléments du menu, la couche qui mesure et qui écoute n'est pas celle qui bouge :
 * mesurer le bouton déjà translaté reviendrait à le poursuivre.
 */
@Composable
fun HomeHelpFab(
    state: HomeHelpDragState?,
    draggable: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.AutoMirrored.Filled.Help,
    label: String = stringResource(R.string.appstrings_home_help_settings)
) {

    val useGlass = isLiquidGlassEnabled(LocalGeoTowerUiStyle.current.useOneUi)
    val glassContentColor = MaterialTheme.colorScheme.onSurface
    val fabShape = if (useGlass) CircleShape else FloatingActionButtonDefaults.shape

    val fabContent: @Composable (Modifier) -> Unit = { innerModifier ->
        if (useGlass) {
            LiquidGlassSurface(
                modifier = innerModifier
                    .size(HOME_HELP_FAB_SIZE)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onClick),
                shape = CircleShape,
                glassContentColor = glassContentColor,
                glassShadowElevation = 8.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        } else {
            FloatingActionButton(
                onClick = onClick,
                containerColor = containerColor,
                contentColor = contentColor,
                shape = fabShape,
                modifier = innerModifier
            ) {
                Icon(icon, contentDescription = label)
            }
        }
    }

    if (state == null || !draggable) {
        fabContent(modifier)
        return
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { state.onSlotPositioned(it) }
            .then(state.dragModifier(fabShape))
    ) {
        fabContent(
            Modifier.graphicsLayer {
                val translation = state.dragTranslation()
                translationX = translation.x
                translationY = translation.y
                val lifted = state.isDragging
                scaleX = if (lifted) DRAG_SCALE else 1f
                scaleY = if (lifted) DRAG_SCALE else 1f
                alpha = if (lifted) DRAG_ALPHA else 1f
            }
        )
    }
}

@Composable
private fun HomeHelpDragState.dragModifier(shape: Shape): Modifier {
    val state = this
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val currentShape = androidx.compose.runtime.rememberUpdatedState(shape)
    val currentDensity = androidx.compose.runtime.rememberUpdatedState(density)
    val currentLayoutDirection = androidx.compose.runtime.rememberUpdatedState(layoutDirection)
    // Mémorisé pour les mêmes raisons que le menu : une lambda recréée peut faire repartir
    // `pointerInput` en plein geste. Rien de périmé n'est capturé, tout est relu dans l'état.
    val gesture: suspend PointerInputScope.() -> Unit = remember(state) {
        {
            detectLongPressDrag(
                onStart = { position -> state.startDrag(position) },
                onDrag = { position -> state.onDrag(position) },
                onFinish = { state.endDrag() },
                canStart = { position ->
                    isPointInsideShape(
                        point = position,
                        size = state.slotSize(),
                        shape = currentShape.value,
                        density = currentDensity.value,
                        layoutDirection = currentLayoutDirection.value
                    )
                }
            )
        }
    }
    return Modifier.pointerInput(key1 = state, block = gesture)
}

/**
 * Les quatre coins où le bouton peut atterrir, montrés pendant le geste.
 *
 * À poser en premier dans la boîte de la page : les pastilles se dessinent alors sous tout le
 * reste, donc sous le bouton qu'on est en train de déplacer.
 */
@Composable
fun BoxScope.HomeHelpCornerTargets(
    state: HomeHelpDragState,
    icon: ImageVector = Icons.AutoMirrored.Filled.Help,
    occupiedCorner: String? = null,
    occupiedCornerCounts: Map<String, Int> = emptyMap(),
    ownCornerAtBottomWhenDragging: String? = null,
    corners: List<String> = homeHelpCorners,
    bottomInset: Dp = 0.dp
) {
    val uiStyle = LocalGeoTowerUiStyle.current
    val sizing = uiStyle.sizing
    val useGlass = isLiquidGlassEnabled(uiStyle.useOneUi)
    val visibility by animateFloatAsState(if (state.isDragging) 1f else 0f, label = "helpTargets")
    if (visibility <= 0.01f) return

    val restingColor = if (useGlass && uiStyle.isDark) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    val activeColor = MaterialTheme.colorScheme.primary
    val activeContainer = MaterialTheme.colorScheme.primaryContainer
    val targetShape = if (useGlass) CircleShape else FloatingActionButtonDefaults.shape

    corners.forEach { corner ->
        val occupiedCount = occupiedCornerCounts[corner] ?: if (occupiedCorner == corner) 1 else 0
        val slotCount = (occupiedCount + 1).coerceAtLeast(1)

        for (slotIndex in 0 until slotCount) {
            val hovered = state.hoveredCorner == corner && state.hoveredSlotIndex == slotIndex
            val stackOffset = homeHelpStackOffset(slotIndex)
            val baseModifier = Modifier
                .align(homeHelpAlignment(corner))
                .padding(homeHelpCornerPadding(corner, sizing, bottomInset))
                .padding(
                    bottom = if (corner.startsWith("bottom")) stackOffset else 0.dp,
                    top = if (corner.startsWith("top")) stackOffset else 0.dp
                )
                .graphicsLayer {
                    alpha = visibility
                }
                .size(HOME_HELP_FAB_SIZE)

            if (useGlass && hovered) {
                LiquidGlassSurface(
                    modifier = baseModifier
                        .border(width = 2.dp, color = activeColor.copy(alpha = 0.85f), shape = targetShape),
                    shape = targetShape,
                    glassContentColor = activeColor,
                    glassShadowElevation = 6.dp
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = activeColor,
                        modifier = Modifier
                            .size(24.dp)
                            .align(Alignment.Center)
                    )
                }
            } else {
                Box(
                    modifier = baseModifier
                        .background(
                            color = when {
                                hovered -> activeContainer
                                useGlass && uiStyle.isDark -> Color.White.copy(alpha = 0.12f)
                                useGlass -> Color.White.copy(alpha = 0.42f)
                                else -> restingColor.copy(alpha = 0.10f)
                            },
                            shape = targetShape
                        )
                        .border(
                            width = if (hovered) 2.dp else 1.dp,
                            color = when {
                                hovered -> activeColor
                                useGlass && uiStyle.isDark -> Color.White.copy(alpha = 0.35f)
                                useGlass -> Color.White.copy(alpha = 0.75f)
                                else -> restingColor.copy(alpha = 0.35f)
                            },
                            shape = targetShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (hovered) activeColor else restingColor.copy(alpha = if (useGlass) 0.65f else 0.45f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

internal fun homeHelpAlignment(corner: String): Alignment = when (corner) {
    TOP_START -> Alignment.TopStart
    TOP_END -> Alignment.TopEnd
    BOTTOM_START -> Alignment.BottomStart
    else -> Alignment.BottomEnd
}

/**
 * Écart au bord, partagé par le vrai bouton et par les cibles du glissé — les DEUX coins du haut
 * descendent sous les boutons qui les occupent déjà : « Quitter » à droite, « Notifications » à
 * gauche. Le cas ne visait que TOP_END tant que le coin gauche était libre.
 *
 * [bottomInset] permet d'ajouter la hauteur de la barre système sur les écrans dont le conteneur
 * racine n'est pas déjà décalé en bas (ex. `HomeScreen` où `screenPadding.bottom == 0.dp`).
 * Sur `MoreScreen`, le conteneur applique déjà `geoTowerBottomContentPadding()`, il reste à `0.dp`.
 */
internal fun homeHelpCornerPadding(
    corner: String,
    sizing: GeoTowerUiSizing,
    bottomInset: Dp = 0.dp
): PaddingValues = when {
    corner.startsWith("bottom") -> PaddingValues(
        start = sizing.spacing(20.dp),
        top = sizing.spacing(20.dp),
        end = sizing.spacing(20.dp),
        bottom = sizing.spacing(32.dp) + bottomInset
    )
    corner.startsWith("top") -> PaddingValues(
        start = sizing.spacing(20.dp),
        top = sizing.spacing(72.dp),
        end = sizing.spacing(20.dp),
        bottom = sizing.spacing(20.dp)
    )
    else -> PaddingValues(sizing.spacing(20.dp))
}
