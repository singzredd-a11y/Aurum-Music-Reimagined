package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Fast vertical scrollbar with automatic fade-out and drag support for rapid navigation.
 */
@Composable
fun FastVerticalScrollBar(
    listState: LazyListState,
    totalItemCount: Int,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    if (totalItemCount <= 6) return

    val coroutineScope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(listState.isScrollInProgress, isDragging) {
        if (listState.isScrollInProgress || isDragging) {
            isVisible = true
        } else {
            delay(1200)
            isVisible = false
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = if (isVisible) 150 else 400),
        label = "scrollBarAlpha"
    )

    if (alpha <= 0.01f && !isVisible) return

    val layoutInfo = listState.layoutInfo
    val visibleItems = layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
    val maxScrollIndex = (totalItemCount - visibleItems).coerceAtLeast(1)
    val scrollFraction = (listState.firstVisibleItemIndex.toFloat() / maxScrollIndex).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(28.dp)
            .alpha(alpha)
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        val density = LocalDensity.current
        val totalHeightPx = constraints.maxHeight.toFloat()
        val thumbHeightDp = 48.dp
        val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
        val maxTravelPx = (totalHeightPx - thumbHeightPx).coerceAtLeast(1f)

        val thumbOffsetY = scrollFraction * maxTravelPx

        fun scrollToFraction(fraction: Float) {
            val targetIdx = (fraction.coerceIn(0f, 1f) * (totalItemCount - 1)).toInt()
            coroutineScope.launch {
                listState.scrollToItem(targetIdx)
            }
        }

        // Invisible touch track for quick tapping
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(28.dp)
                .pointerInput(totalItemCount) {
                    detectTapGestures { offset ->
                        val fraction = (offset.y / totalHeightPx).coerceIn(0f, 1f)
                        scrollToFraction(fraction)
                    }
                }
                .pointerInput(totalItemCount) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val fraction = (offset.y / totalHeightPx).coerceIn(0f, 1f)
                            scrollToFraction(fraction)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onDrag = { change, _ ->
                            change.consume()
                            val fraction = (change.position.y / totalHeightPx).coerceIn(0f, 1f)
                            scrollToFraction(fraction)
                        }
                    )
                }
        )

        // Pill thumb indicator
        Box(
            modifier = Modifier
                .offset { IntOffset(0, thumbOffsetY.toInt()) }
                .size(width = if (isDragging) 6.dp else 4.dp, height = thumbHeightDp)
                .shadow(elevation = if (isDragging) 6.dp else 2.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(
                    if (isDragging) Brush.verticalGradient(
                        listOf(accentColor, accentColor.copy(alpha = 0.8f))
                    )
                    else Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.50f))
                    )
                )
        )
    }
}
