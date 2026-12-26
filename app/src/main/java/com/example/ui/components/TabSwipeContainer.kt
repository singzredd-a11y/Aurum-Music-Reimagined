package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

const val MAIN_TAB_COUNT = 4

/**
 * Resolves the destination tab index for a horizontal swipe across main tabs (`0..tabCount-1`),
 * returning `null` if neither distance nor flick velocity qualifies or if swiping beyond bounds.
 */
internal fun resolveTabSwipeTarget(
    currentTab: Int,
    dragDeltaPx: Float,
    velocityPxPerSec: Float,
    containerWidthPx: Float,
    tabCount: Int = MAIN_TAB_COUNT
): Int? {
    val safeWidth = containerWidthPx.coerceAtLeast(360f)
    val distanceThreshold = (safeWidth * 0.20f).coerceIn(110f, 220f)
    val minFlickDistance = 44f
    val velocityThreshold = 480f

    val swipedLeftToNext =
        dragDeltaPx <= -distanceThreshold ||
            (velocityPxPerSec <= -velocityThreshold && dragDeltaPx <= -minFlickDistance)
    val swipedRightToPrev =
        dragDeltaPx >= distanceThreshold ||
            (velocityPxPerSec >= velocityThreshold && dragDeltaPx >= minFlickDistance)

    return when {
        swipedLeftToNext && currentTab < tabCount - 1 -> currentTab + 1
        swipedRightToPrev && currentTab > 0 -> currentTab - 1
        else -> null
    }
}

/**
 * Computes damped GPU parallax offset during horizontal tab dragging, applying tighter
 * asymptotic rubber-banding at boundary tabs (`0` and `tabCount - 1`).
 */
internal fun computeTabDragParallaxOffset(
    dragDeltaPx: Float,
    currentTab: Int,
    maxShiftPx: Float,
    edgeRubberBandPx: Float,
    tabCount: Int = MAIN_TAB_COUNT
): Float {
    if (abs(dragDeltaPx) < 0.5f) return 0f
    val canMoveInDirection =
        (dragDeltaPx < 0f && currentTab < tabCount - 1) ||
            (dragDeltaPx > 0f && currentTab > 0)
    val absDrag = abs(dragDeltaPx)
    return if (canMoveInDirection) {
        val scaled = absDrag * 0.22f
        val damped = maxShiftPx * (scaled / (scaled + maxShiftPx))
        if (dragDeltaPx >= 0f) damped else -damped
    } else {
        val scaled = absDrag * 0.14f
        val damped = edgeRubberBandPx * (scaled / (scaled + edgeRubberBandPx))
        if (dragDeltaPx >= 0f) damped else -damped
    }
}

/**
 * Non-intrusive horizontal tab swipe host that preserves [AnimatedContent] Shared Axis X
 * transitions and staggered content entrances while deferring cleanly to child horizontal
 * carousels, sliders, and LazyRows (via `Main` pass consumption checks).
 */
@Composable
fun TabSwipeHost(
    currentTab: Int,
    enabled: Boolean,
    hapticsEnabled: Boolean,
    onSwitchTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val maxShiftPx = remember(density) { with(density) { 48.dp.toPx() } }
    val edgeRubberBandPx = remember(density) { with(density) { 16.dp.toPx() } }
    var containerWidthPx by remember { mutableFloatStateOf(0f) }

    val previewOffsetPx = remember { Animatable(0f) }

    val latestTab by rememberUpdatedState(currentTab)
    val latestEnabled by rememberUpdatedState(enabled)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestOnSwitchTab by rememberUpdatedState(onSwitchTab)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("main_tab_swipe_host")
            .onSizeChanged { size ->
                val newW = size.width.toFloat()
                if (newW > 0f && newW != containerWidthPx) {
                    containerWidthPx = newW
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!latestEnabled) return@awaitEachGesture

                    val touchSlop = viewConfiguration.touchSlop
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    var totalDx = 0f
                    var totalDy = 0f
                    var lockedHorizontal = false
                    var abortedByChild = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break

                        if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            break
                        }

                        if (!latestEnabled) {
                            abortedByChild = true
                            break
                        }

                        if (!lockedHorizontal) {
                            // If a child carousel, slider, LazyRow, or vertical list already claimed the drag, abort immediately
                            if (change.isConsumed) {
                                abortedByChild = true
                                break
                            }
                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y
                            velocityTracker.addPosition(change.uptimeMillis, change.position)

                            if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx)) {
                                // Vertical scroll intent -> step aside cleanly
                                abortedByChild = true
                                break
                            }

                            if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.3f) {
                                lockedHorizontal = true
                                change.consume()
                                val parallax = computeTabDragParallaxOffset(
                                    dragDeltaPx = totalDx,
                                    currentTab = latestTab,
                                    maxShiftPx = maxShiftPx,
                                    edgeRubberBandPx = edgeRubberBandPx
                                )
                                scope.launch { previewOffsetPx.snapTo(parallax) }
                            }
                        } else {
                            if (change.isConsumed) {
                                abortedByChild = true
                                break
                            }
                            val delta = change.positionChange()
                            totalDx += delta.x
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            change.consume()

                            val parallax = computeTabDragParallaxOffset(
                                dragDeltaPx = totalDx,
                                currentTab = latestTab,
                                maxShiftPx = maxShiftPx,
                                edgeRubberBandPx = edgeRubberBandPx
                            )
                            scope.launch { previewOffsetPx.snapTo(parallax) }
                        }
                    }

                    if (lockedHorizontal && !abortedByChild) {
                        val velocityX = velocityTracker.calculateVelocity().x
                        val targetTab = resolveTabSwipeTarget(
                            currentTab = latestTab,
                            dragDeltaPx = totalDx,
                            velocityPxPerSec = velocityX,
                            containerWidthPx = if (containerWidthPx > 0f) containerWidthPx else size.width.toFloat()
                        )
                        if (targetTab != null && targetTab != latestTab) {
                            if (latestHaptics) {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            scope.launch { previewOffsetPx.snapTo(0f) }
                            latestOnSwitchTab(targetTab)
                        } else {
                            scope.launch {
                                previewOffsetPx.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.78f,
                                        stiffness = 440f
                                    )
                                )
                            }
                        }
                    } else if (previewOffsetPx.value != 0f) {
                        scope.launch { previewOffsetPx.snapTo(0f) }
                    }
                }
            }
            .graphicsLayer {
                translationX = previewOffsetPx.value
            }
    ) {
        content()
    }
}
