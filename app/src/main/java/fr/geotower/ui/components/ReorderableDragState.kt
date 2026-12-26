package fr.geotower.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import fr.geotower.ui.screens.home.DRAG_ALPHA
import fr.geotower.ui.screens.home.DRAG_SCALE
import fr.geotower.ui.screens.home.detectLongPressDrag
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Verrou local permettant à une feuille modale (`ModalBottomSheet`) de bloquer son propre geste
 * de fermeture tant qu'un élément interne est en cours de glisser-déposer.
 */
@Stable
class SheetDragLockState {
    var activeDragCount by mutableIntStateOf(0)
        private set

    val isLocked: Boolean
        get() = activeDragCount > 0

    internal fun onDragStarted() {
        activeDragCount++
    }

    internal fun onDragEnded() {
        activeDragCount = (activeDragCount - 1).coerceAtLeast(0)
    }
}

val LocalSheetDragLock = compositionLocalOf<SheetDragLockState?> { null }

@Composable
fun rememberSheetDragLock(): SheetDragLockState = remember { SheetDragLockState() }

internal fun isPointInsideShape(
    point: Offset,
    size: Size,
    shape: Shape,
    density: Density,
    layoutDirection: LayoutDirection
): Boolean {
    if (size.width <= 0f || size.height <= 0f) return false
    if (point.x < 0f || point.y < 0f || point.x > size.width || point.y > size.height) return false
    return when (val outline = shape.createOutline(size, layoutDirection, density)) {
        is Outline.Rectangle -> outline.rect.contains(point)
        is Outline.Rounded -> {
            val rrect = outline.roundRect
            if (!Rect(rrect.left, rrect.top, rrect.right, rrect.bottom).contains(point)) return false
            fun inCorner(cx: Float, cy: Float, rx: Float, ry: Float): Boolean {
                if (rx <= 0f || ry <= 0f) return true
                val dx = (point.x - cx) / rx
                val dy = (point.y - cy) / ry
                return dx * dx + dy * dy <= 1f
            }
            val tl = rrect.topLeftCornerRadius
            if (point.x < rrect.left + tl.x && point.y < rrect.top + tl.y) {
                return inCorner(rrect.left + tl.x, rrect.top + tl.y, tl.x, tl.y)
            }
            val tr = rrect.topRightCornerRadius
            if (point.x > rrect.right - tr.x && point.y < rrect.top + tr.y) {
                return inCorner(rrect.right - tr.x, rrect.top + tr.y, tr.x, tr.y)
            }
            val bl = rrect.bottomLeftCornerRadius
            if (point.x < rrect.left + bl.x && point.y > rrect.bottom - bl.y) {
                return inCorner(rrect.left + bl.x, rrect.bottom - bl.y, bl.x, bl.y)
            }
            val br = rrect.bottomRightCornerRadius
            if (point.x > rrect.right - br.x && point.y > rrect.bottom - br.y) {
                return inCorner(rrect.right - br.x, rrect.bottom - br.y, br.x, br.y)
            }
            true
        }
        is Outline.Generic -> outline.path.getBounds().contains(point)
    }
}

@Stable
class ReorderableDragState<T> internal constructor(
    items: List<T>,
    stepPx: Float,
    onOrderChange: (List<T>) -> Unit
) {
    private var items: List<T> = items
    private var stepPx: Float = stepPx
    private var onOrderChange: (List<T>) -> Unit = onOrderChange
    private var haptic: HapticFeedback? = null
    private var animationScope: CoroutineScope? = null
    private var dragLock: SheetDragLockState? = null
    private var lockHeld = false
    private var density: Density? = null
    private var layoutDirection: LayoutDirection = LayoutDirection.Ltr

    /** Emplacements au repos, en coordonnées racine (jamais transformés). */
    private val slots = mutableStateMapOf<T, Rect>()
    /** Forme de contour de chaque emplacement, pour un hit-test fidèle aux arrondis. */
    private val slotShapes = mutableMapOf<T, Shape>()

    /** Décalages visuels transitoires (glissement des voisins et retombée après relâchement). */
    private val slideOffsets = mutableStateMapOf<T, Offset>()
    private val slideJobs = mutableMapOf<T, Job>()

    var draggedItem: T? by mutableStateOf<T?>(null)
        private set

    /** Élément qui finit de se poser après le relâchement : il reste au-dessus des voisins. */
    private var settlingItem: T? by mutableStateOf<T?>(null)

    var dragOffset: Float by mutableFloatStateOf(0f)
        private set

    private var grabSlot: Rect = Rect.Zero
    private var grabPointY: Float = 0f
    private var containerOrigin: Offset = Offset.Zero
    private var usingContainerGesture = false
    internal var hasContainerGesture by mutableStateOf(false)
        internal set

    /** Empêche plusieurs échanges sur des emplacements périmés dans la même image. */
    private var awaitingRelayout = false

    internal fun update(
        items: List<T>,
        stepPx: Float,
        haptic: HapticFeedback,
        animationScope: CoroutineScope,
        dragLock: SheetDragLockState?,
        density: Density,
        layoutDirection: LayoutDirection,
        onOrderChange: (List<T>) -> Unit
    ) {
        this.items = items
        this.stepPx = stepPx
        this.haptic = haptic
        this.animationScope = animationScope
        this.density = density
        this.layoutDirection = layoutDirection
        if (this.dragLock !== dragLock) {
            releaseDragLock()
            this.dragLock = dragLock
        }
        this.onOrderChange = onOrderChange
    }

    internal fun setSlotShape(item: T, shape: Shape) {
        slotShapes[item] = shape
    }

    internal fun isPointInSlotShape(item: T, localPoint: Offset): Boolean {
        val slot = slots[item] ?: return false
        val shape = slotShapes[item] ?: RectangleShape
        val d = density ?: return localPoint.x in 0f..slot.width && localPoint.y in 0f..slot.height
        return isPointInsideShape(localPoint, slot.size, shape, d, layoutDirection)
    }

    internal fun releaseDragLock() {
        if (lockHeld) {
            dragLock?.onDragEnded()
            lockHeld = false
        }
    }

    fun isDragged(item: T): Boolean = draggedItem == item

    fun isElevated(item: T): Boolean = draggedItem == item || settlingItem == item

    fun offsetFor(item: T): Float = if (isDragged(item)) dragTranslation(item).y else slideOffset(item).y

    fun slideOffset(item: T): Offset = slideOffsets[item] ?: Offset.Zero

    /** Translation verticale à appliquer au rendu de [item] pour qu'il reste collé au doigt. */
    fun dragTranslation(item: T): Offset {
        if (!isDragged(item)) return Offset.Zero
        val slot = slots[item] ?: return Offset(0f, dragOffset)
        return Offset(0f, grabSlot.top + dragOffset - slot.top)
    }

    private fun animateSlideToZero(item: T, startOffset: Offset, isSettle: Boolean = false) {
        slideJobs.remove(item)?.cancel()
        if (startOffset == Offset.Zero) {
            slideOffsets.remove(item)
            if (isSettle && settlingItem == item) settlingItem = null
            return
        }
        val scope = animationScope ?: run {
            slideOffsets.remove(item)
            if (isSettle && settlingItem == item) settlingItem = null
            return
        }
        slideOffsets[item] = startOffset
        if (isSettle) settlingItem = item
        val job = scope.launch {
            try {
                animate(
                    initialValue = 1f,
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { fraction, _ ->
                    slideOffsets[item] = startOffset * fraction
                }
            } finally {
                if (slideJobs[item] === coroutineContext[Job]) {
                    slideOffsets.remove(item)
                    slideJobs.remove(item)
                    if (isSettle && settlingItem == item) settlingItem = null
                }
            }
        }
        slideJobs[item] = job
    }

    internal fun onSlotPositioned(item: T, coordinates: LayoutCoordinates) {
        val rect = Rect(coordinates.positionInRoot(), coordinates.size.toSize())
        val previous = slots[item]
        if (previous != rect) {
            slots[item] = rect
            if (
                previous != null &&
                !previous.isEmpty &&
                previous.topLeft != rect.topLeft &&
                draggedItem != null &&
                draggedItem != item
            ) {
                val delta = Offset(0f, previous.top - rect.top)
                val currentShift = slideOffsets[item] ?: Offset.Zero
                animateSlideToZero(item, currentShift + delta)
            }
        }
        awaitingRelayout = false
    }

    internal fun onContainerPositioned(coordinates: LayoutCoordinates) {
        containerOrigin = coordinates.positionInRoot()
    }

    internal fun startDragFromContainer(
        position: Offset,
        canStartItem: (T, Offset) -> Boolean
    ): Boolean {
        if (items.size < 2) return false
        val rootPoint = containerOrigin + position
        val item = items.firstOrNull { candidate ->
            slots[candidate]?.contains(rootPoint) == true
        } ?: return false
        val slot = slots[item] ?: return false
        val localPoint = rootPoint - slot.topLeft
        if (!isPointInSlotShape(item, localPoint)) return false
        if (!canStartItem(item, localPoint)) return false

        slideJobs.remove(item)?.cancel()
        slideOffsets.remove(item)
        if (settlingItem == item) settlingItem = null
        grabSlot = slot
        grabPointY = rootPoint.y
        usingContainerGesture = true
        dragOffset = 0f
        awaitingRelayout = false
        draggedItem = item
        if (!lockHeld) {
            dragLock?.onDragStarted()
            lockHeld = true
        }
        haptic?.performHapticFeedback(HapticFeedbackType.LongPress)
        return true
    }

    internal fun onDragFromContainer(position: Offset) {
        val item = draggedItem ?: return
        if (awaitingRelayout) return
        val slot = slots[item] ?: return

        dragOffset = (containerOrigin.y + position.y) - grabPointY
        maybeSwapDraggedItem(item, slot)
    }

    internal fun startDrag(item: T, position: Offset): Boolean {
        if (items.size < 2) return false
        val slot = slots[item] ?: return false
        if (!isPointInSlotShape(item, position)) return false
        slideJobs.remove(item)?.cancel()
        slideOffsets.remove(item)
        if (settlingItem == item) settlingItem = null
        grabSlot = slot
        grabPointY = slot.top + position.y
        usingContainerGesture = false
        dragOffset = 0f
        awaitingRelayout = false
        draggedItem = item
        if (!lockHeld) {
            dragLock?.onDragStarted()
            lockHeld = true
        }
        haptic?.performHapticFeedback(HapticFeedbackType.LongPress)
        return true
    }

    internal fun onDrag(position: Offset) {
        val item = draggedItem ?: return
        if (awaitingRelayout) return
        val slot = slots[item] ?: return

        dragOffset = slot.top + position.y - grabPointY
        maybeSwapDraggedItem(item, slot)
    }

    private fun maybeSwapDraggedItem(item: T, slot: Rect) {
        val centerY = grabSlot.top + dragOffset + slot.height / 2f
        val from = items.indexOf(item)
        if (from < 0) return
        // On exige que le centre franchisse le milieu de la cible dans le sens du déplacement :
        // évite les va-et-vient quand les lignes ont des hauteurs différentes.
        val targetItem = items.firstOrNull { candidate ->
            if (candidate == item) return@firstOrNull false
            val target = slots[candidate] ?: return@firstOrNull false
            if (centerY !in target.top..target.bottom) return@firstOrNull false
            val to = items.indexOf(candidate)
            if (to < 0 || to == from) return@firstOrNull false
            if (to > from) centerY > target.center.y else centerY < target.center.y
        } ?: return
        val to = items.indexOf(targetItem)
        if (to < 0 || from == to) return

        val reordered = items.toMutableList().apply { add(to, removeAt(from)) }
        items = reordered
        awaitingRelayout = true
        haptic?.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onOrderChange(reordered)
    }

    internal fun endDrag() {
        val item = draggedItem
        val releaseOffset = if (item != null) dragTranslation(item) else Offset.Zero
        draggedItem = null
        dragOffset = 0f
        usingContainerGesture = false
        awaitingRelayout = false
        releaseDragLock()
        if (item != null) {
            animateSlideToZero(item, releaseOffset, isSettle = true)
        }
    }

    fun dragModifier(item: T): Modifier = Modifier.pointerInput(item) {
        detectDragGesturesAfterLongPress(
            onDragStart = {
                draggedItem = item
                dragOffset = 0f
            },
            onDrag = { change, dragAmount ->
                change.consume()
                dragOffset += dragAmount.y

                val currentItems = items
                val currentIndex = currentItems.indexOf(item)
                if (currentIndex < 0 || stepPx <= 0f) return@detectDragGesturesAfterLongPress

                var newIndex = currentIndex
                while (dragOffset > stepPx * 0.5f && newIndex < currentItems.size - 1) {
                    dragOffset -= stepPx
                    newIndex++
                }
                while (dragOffset < -stepPx * 0.5f && newIndex > 0) {
                    dragOffset += stepPx
                    newIndex--
                }

                if (newIndex != currentIndex) {
                    val newItems = currentItems.toMutableList()
                    val movedItem = newItems.removeAt(currentIndex)
                    newItems.add(newIndex, movedItem)
                    onOrderChange(newItems)
                }
            },
            onDragEnd = { clearDrag() },
            onDragCancel = { clearDrag() }
        )
    }

    private fun clearDrag() {
        draggedItem = null
        dragOffset = 0f
    }
}

@Composable
fun <T> rememberReorderableDragState(
    items: List<T>,
    itemHeight: Dp,
    itemSpacing: Dp = 0.dp,
    onOrderChange: (List<T>) -> Unit
): ReorderableDragState<T> {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val stepPx = with(density) { (itemHeight + itemSpacing).toPx() }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dragLock = LocalSheetDragLock.current
    val state = remember {
        ReorderableDragState(items, stepPx, onOrderChange)
    }.also {
        it.update(items, stepPx, haptic, scope, dragLock, density, layoutDirection, onOrderChange)
    }
    DisposableEffect(state) {
        onDispose { state.releaseDragLock() }
    }
    return state
}

/**
 * Pose le détecteur de glisser-déposer sur le conteneur parent (ex. `Column`) plutôt que sur
 * chaque enfant `key(item)` : lorsqu'un enfant est déplacé dans la `Column`, son `LayoutNode`
 * peut être détaché/réattaché, ce qui interrompait le geste après le tout premier échange.
 * Le conteneur parent ne bouge jamais, le geste reste donc actif jusqu'au relâchement.
 */
@Composable
fun <T> Modifier.reorderableContainer(
    state: ReorderableDragState<T>,
    canStartItem: (T, Offset) -> Boolean = { _, _ -> true }
): Modifier {
    val currentCanStart = androidx.compose.runtime.rememberUpdatedState(canStartItem)
    DisposableEffect(state) {
        state.hasContainerGesture = true
        onDispose { state.hasContainerGesture = false }
    }
    val gesture: suspend PointerInputScope.() -> Unit = remember(state) {
        {
            detectLongPressDrag(
                onStart = { position ->
                    state.startDragFromContainer(position) { item, localPoint ->
                        currentCanStart.value(item, localPoint)
                    }
                },
                onDrag = { position -> state.onDragFromContainer(position) },
                onFinish = { state.endDrag() }
            )
        }
    }
    return this
        .onGloballyPositioned { state.onContainerPositioned(it) }
        .pointerInput(key1 = state, block = gesture)
}

@Composable
fun <T> rememberReorderableDragGesture(
    state: ReorderableDragState<T>,
    item: T,
    canStart: (Offset) -> Boolean = { true }
): Modifier {
    val currentCanStart = androidx.compose.runtime.rememberUpdatedState(canStart)
    val gesture: suspend PointerInputScope.() -> Unit = remember(state, item) {
        {
            detectLongPressDrag(
                onStart = { position -> state.startDrag(item, position) },
                onDrag = { position -> state.onDrag(position) },
                onFinish = { state.endDrag() },
                canStart = { position -> currentCanStart.value(position) }
            )
        }
    }
    return Modifier.pointerInput(key1 = item, block = gesture)
}

/**
 * Emplacement réordonnable calqué sur `HomeMenuSlot` de l'écran d'accueil :
 * - le `Box` extérieur n'est jamais translaté (mesure des vrais emplacements + geste mémorisé
 *   en passe Initial pour ne jamais interrompre un glissé à la première recomposition) ;
 * - le `Box` intérieur porte la translation, l'échelle, la transparence et l'élévation avec
 *   les mêmes animations à ressort que sur la page d'accueil.
 */
@Composable
fun <T> ReorderableItemSlot(
    state: ReorderableDragState<T>,
    item: T,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    attachGestureToSlot: Boolean = true,
    canStartDrag: (Offset) -> Boolean = { true },
    content: @Composable (isDragged: Boolean) -> Unit
) {
    state.setSlotShape(item, shape)
    val lifted = state.isDragged(item)
    val scale by animateFloatAsState(
        targetValue = if (lifted) DRAG_SCALE else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "reorderScale_$item"
    )
    val alpha by animateFloatAsState(
        targetValue = if (lifted) DRAG_ALPHA else 1f,
        label = "reorderAlpha_$item"
    )
    val gestureModifier = if (attachGestureToSlot && !state.hasContainerGesture) {
        rememberReorderableDragGesture(state, item, canStartDrag)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .zIndex(if (state.isElevated(item)) 10f else 0f)
            .onGloballyPositioned { state.onSlotPositioned(item, it) }
            .then(gestureModifier)
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                val translation = if (state.isDragged(item)) state.dragTranslation(item) else state.slideOffset(item)
                translationY = translation.y
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
        ) {
            content(lifted)
        }
    }
}
