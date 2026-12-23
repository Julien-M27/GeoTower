package fr.geotower.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val AUTO_SCROLL_THRESHOLD = 64.dp
private const val AUTO_SCROLL_MAX_STEP_DP = 18f
private const val AUTO_SCROLL_FRAME_DELAY_MS = 16L

private fun computeRangeSelection(
    orderedIds: List<String>,
    initialSelectedIds: Set<String>,
    startIndex: Int,
    currentIndex: Int,
    addToSelection: Boolean
): List<String> {
    val from = minOf(startIndex, currentIndex).coerceIn(0, orderedIds.lastIndex)
    val to = maxOf(startIndex, currentIndex).coerceIn(0, orderedIds.lastIndex)
    val result = initialSelectedIds.toMutableSet()
    for (i in from..to) {
        val id = orderedIds[i]
        if (addToSelection) {
            result.add(id)
        } else {
            result.remove(id)
        }
    }
    return orderedIds.filter { it in result }
}

private fun computeAutoScrollSpeed(
    pointerY: Float,
    viewportHeight: Float,
    thresholdPx: Float,
    maxStepPx: Float
): Float {
    if (viewportHeight <= 0f || thresholdPx <= 0f) return 0f
    return when {
        pointerY < thresholdPx -> {
            val fraction = ((thresholdPx - pointerY) / thresholdPx).coerceIn(0f, 1f)
            -maxStepPx * fraction
        }
        pointerY > viewportHeight - thresholdPx -> {
            val fraction = ((pointerY - (viewportHeight - thresholdPx)) / thresholdPx).coerceIn(0f, 1f)
            maxStepPx * fraction
        }
        else -> 0f
    }
}

/**
 * Permet de sélectionner (ou désélectionner) plusieurs éléments d'une [LazyColumn]
 * par appui long suivi d'un glissement vertical, avec défilement automatique aux bords.
 *
 * Les lignes doivent utiliser `clickable` (sans `onLongClick`) pour ne pas intercepter
 * l'appui long géré ici.
 */
@Composable
fun Modifier.lazyListDragToSelect(
    listState: LazyListState,
    orderedIds: List<String>,
    selectedIds: List<String>,
    onSelectionChange: (List<String>) -> Unit,
    enabled: Boolean = true
): Modifier {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { AUTO_SCROLL_THRESHOLD.toPx() }
    val maxStepPx = with(density) { AUTO_SCROLL_MAX_STEP_DP.dp.toPx() }

    val currentOrderedIds by rememberUpdatedState(orderedIds)
    val currentSelectedIds by rememberUpdatedState(selectedIds)
    val currentOnSelectionChange by rememberUpdatedState(onSelectionChange)

    var autoScrollSpeed by remember { mutableFloatStateOf(0f) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragLastIndex by remember { mutableIntStateOf(-1) }
    var dragInitialSelection by remember { mutableStateOf<Set<String>>(emptySet()) }
    var dragAddMode by remember { mutableStateOf(true) }
    var dragPointerY by remember { mutableFloatStateOf(0f) }

    fun findHitIndex(localY: Float): Int {
        val ids = currentOrderedIds
        if (ids.isEmpty()) return -1
        val indexById = ids.withIndex().associate { (idx, id) -> id to idx }
        val visibleItems = listState.layoutInfo.visibleItemsInfo
        // Correspondance exacte sur un élément sélectionnable visible.
        val yInViewport = localY + listState.layoutInfo.viewportStartOffset
        for (info in visibleItems) {
            val id = info.key as? String ?: continue
            val itemIndex = indexById[id] ?: continue
            if (yInViewport >= info.offset && yInViewport <= info.offset + info.size) {
                return itemIndex
            }
        }
        // Fallback : élément sélectionnable visible le plus proche (utile entre deux lignes / sur un en-tête de jour).
        var closestIndex = -1
        var closestDistance = Float.MAX_VALUE
        for (info in visibleItems) {
            val id = info.key as? String ?: continue
            val itemIndex = indexById[id] ?: continue
            val center = info.offset + info.size / 2f
            val dist = kotlin.math.abs(yInViewport - center)
            if (dist < closestDistance) {
                closestDistance = dist
                closestIndex = itemIndex
            }
        }
        return closestIndex
    }

    fun applyDragAt(pointerY: Float) {
        val startIdx = dragStartIndex
        val ids = currentOrderedIds
        if (startIdx < 0 || startIdx >= ids.size) return
        val hitIdx = findHitIndex(pointerY)
        if (hitIdx < 0 || hitIdx == dragLastIndex) return
        dragLastIndex = hitIdx
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        currentOnSelectionChange(
            computeRangeSelection(
                orderedIds = ids,
                initialSelectedIds = dragInitialSelection,
                startIndex = startIdx,
                currentIndex = hitIdx,
                addToSelection = dragAddMode
            )
        )
    }

    LaunchedEffect(autoScrollSpeed, dragStartIndex) {
        while (isActive && dragStartIndex >= 0 && autoScrollSpeed != 0f) {
            val scrolled = listState.scrollBy(autoScrollSpeed)
            if (scrolled != 0f) {
                applyDragAt(dragPointerY)
            }
            delay(AUTO_SCROLL_FRAME_DELAY_MS)
        }
    }

    if (!enabled) return this

    return this.pointerInput(listState) {
        detectDragGesturesAfterLongPress(
            onDragStart = { offset: Offset ->
                val ids = currentOrderedIds
                val hitIdx = findHitIndex(offset.y)
                if (hitIdx < 0 || hitIdx >= ids.size) return@detectDragGesturesAfterLongPress
                val initial = currentSelectedIds.toSet()
                val addMode = ids[hitIdx] !in initial
                dragStartIndex = hitIdx
                dragLastIndex = hitIdx
                dragInitialSelection = initial
                dragAddMode = addMode
                dragPointerY = offset.y
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnSelectionChange(
                    computeRangeSelection(
                        orderedIds = ids,
                        initialSelectedIds = initial,
                        startIndex = hitIdx,
                        currentIndex = hitIdx,
                        addToSelection = addMode
                    )
                )
            },
            onDrag = { change, _ ->
                if (dragStartIndex < 0) return@detectDragGesturesAfterLongPress
                change.consume()
                val y = change.position.y
                dragPointerY = y
                applyDragAt(y)
                val viewportHeight = listState.layoutInfo.viewportSize.height.toFloat()
                autoScrollSpeed = computeAutoScrollSpeed(y, viewportHeight, thresholdPx, maxStepPx)
            },
            onDragEnd = {
                dragStartIndex = -1
                dragLastIndex = -1
                autoScrollSpeed = 0f
            },
            onDragCancel = {
                dragStartIndex = -1
                dragLastIndex = -1
                autoScrollSpeed = 0f
            }
        )
    }
}

/**
 * État utilisé avec [scrollDragToSelect] et [dragSelectItem] pour la sélection par
 * appui long + glissement dans une [androidx.compose.foundation.layout.Column] défilable.
 */
class ScrollDragSelectState {
    internal val itemBoundsInRoot = mutableStateMapOf<String, Rect>()
    internal var containerTopInRoot by mutableFloatStateOf(0f)
    internal var containerHeight by mutableFloatStateOf(0f)
}

@Composable
fun rememberScrollDragSelectState(): ScrollDragSelectState = remember { ScrollDragSelectState() }

fun Modifier.dragSelectItem(
    id: String,
    state: ScrollDragSelectState
): Modifier = this.onGloballyPositioned { coords ->
    state.itemBoundsInRoot[id] = coords.boundsInRoot()
}

@Composable
fun Modifier.scrollDragToSelect(
    scrollState: ScrollState,
    dragState: ScrollDragSelectState,
    orderedIds: List<String>,
    selectedIds: List<String>,
    onSelectionChange: (List<String>) -> Unit,
    enabled: Boolean = true
): Modifier {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { AUTO_SCROLL_THRESHOLD.toPx() }
    val maxStepPx = with(density) { AUTO_SCROLL_MAX_STEP_DP.dp.toPx() }

    val currentOrderedIds by rememberUpdatedState(orderedIds)
    val currentSelectedIds by rememberUpdatedState(selectedIds)
    val currentOnSelectionChange by rememberUpdatedState(onSelectionChange)

    var autoScrollSpeed by remember { mutableFloatStateOf(0f) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragLastIndex by remember { mutableIntStateOf(-1) }
    var dragInitialSelection by remember { mutableStateOf<Set<String>>(emptySet()) }
    var dragAddMode by remember { mutableStateOf(true) }
    var dragPointerViewportY by remember { mutableFloatStateOf(0f) }

    fun findHitIndex(viewportY: Float): Int {
        val ids = currentOrderedIds
        if (ids.isEmpty()) return -1
        val rootY = dragState.containerTopInRoot + viewportY
        for (i in ids.indices) {
            val rect = dragState.itemBoundsInRoot[ids[i]] ?: continue
            if (rootY >= rect.top && rootY <= rect.bottom) return i
        }
        var closestIndex = -1
        var closestDistance = Float.MAX_VALUE
        for (i in ids.indices) {
            val rect = dragState.itemBoundsInRoot[ids[i]] ?: continue
            val center = (rect.top + rect.bottom) / 2f
            val dist = kotlin.math.abs(rootY - center)
            if (dist < closestDistance) {
                closestDistance = dist
                closestIndex = i
            }
        }
        return closestIndex
    }

    fun applyDragAt(viewportY: Float) {
        val startIdx = dragStartIndex
        val ids = currentOrderedIds
        if (startIdx < 0 || startIdx >= ids.size) return
        val hitIdx = findHitIndex(viewportY)
        if (hitIdx < 0 || hitIdx == dragLastIndex) return
        dragLastIndex = hitIdx
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        currentOnSelectionChange(
            computeRangeSelection(
                orderedIds = ids,
                initialSelectedIds = dragInitialSelection,
                startIndex = startIdx,
                currentIndex = hitIdx,
                addToSelection = dragAddMode
            )
        )
    }

    LaunchedEffect(autoScrollSpeed, dragStartIndex) {
        while (isActive && dragStartIndex >= 0 && autoScrollSpeed != 0f) {
            val scrolled = scrollState.scrollBy(autoScrollSpeed)
            if (scrolled != 0f) {
                applyDragAt(dragPointerViewportY)
            }
            delay(AUTO_SCROLL_FRAME_DELAY_MS)
        }
    }

    if (!enabled) return this

    return this
        .onGloballyPositioned { coords ->
            val bounds = coords.boundsInRoot()
            dragState.containerTopInRoot = bounds.top
            dragState.containerHeight = bounds.height
        }
        .pointerInput(scrollState, dragState) {
            detectDragGesturesAfterLongPress(
                onDragStart = { offset: Offset ->
                    val ids = currentOrderedIds
                    val hitIdx = findHitIndex(offset.y)
                    if (hitIdx < 0 || hitIdx >= ids.size) return@detectDragGesturesAfterLongPress
                    val initial = currentSelectedIds.toSet()
                    val addMode = ids[hitIdx] !in initial
                    dragStartIndex = hitIdx
                    dragLastIndex = hitIdx
                    dragInitialSelection = initial
                    dragAddMode = addMode
                    dragPointerViewportY = offset.y
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentOnSelectionChange(
                        computeRangeSelection(
                            orderedIds = ids,
                            initialSelectedIds = initial,
                            startIndex = hitIdx,
                            currentIndex = hitIdx,
                            addToSelection = addMode
                        )
                    )
                },
                onDrag = { change, _ ->
                    if (dragStartIndex < 0) return@detectDragGesturesAfterLongPress
                    change.consume()
                    val y = change.position.y
                    dragPointerViewportY = y
                    applyDragAt(y)
                    autoScrollSpeed = computeAutoScrollSpeed(
                        pointerY = y,
                        viewportHeight = dragState.containerHeight,
                        thresholdPx = thresholdPx,
                        maxStepPx = maxStepPx
                    )
                },
                onDragEnd = {
                    dragStartIndex = -1
                    dragLastIndex = -1
                    autoScrollSpeed = 0f
                },
                onDragCancel = {
                    dragStartIndex = -1
                    dragLastIndex = -1
                    autoScrollSpeed = 0f
                }
            )
        }
}
