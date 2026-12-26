package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val WaveformBarSpacing = 2.dp

@Composable
fun MiniWaveformVisualizer(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    barWidth: Dp = 3.dp,
    height: Dp = 16.dp,
    barCount: Int = 3
) {
    val bar1State: State<Float>
    val bar2State: State<Float>
    val bar3State: State<Float>

    if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "waveform")
        bar1State = infiniteTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 460, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "b1"
        )
        bar2State = infiniteTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "b2"
        )
        bar3State = infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "b3"
        )
    } else {
        bar1State = rememberUpdatedState(0.25f)
        bar2State = rememberUpdatedState(0.25f)
        bar3State = rememberUpdatedState(0.25f)
    }

    val safeBarCount = barCount.coerceAtLeast(1)
    val totalWidth = (barWidth * safeBarCount) + (WaveformBarSpacing * (safeBarCount - 1).coerceAtLeast(0))

    Canvas(
        modifier = modifier
            .width(totalWidth)
            .height(height)
    ) {
        val barWidthPx = barWidth.toPx()
        val gapPx = WaveformBarSpacing.toPx()
        val maxHeightPx = size.height
        val cornerRadius = CornerRadius(barWidthPx * 0.5f, barWidthPx * 0.5f)
        val b1 = bar1State.value
        val b2 = bar2State.value
        val b3 = bar3State.value

        for (i in 0 until safeBarCount) {
            val scale = if (isPlaying) {
                when (i % 3) {
                    0 -> b1
                    1 -> b2
                    else -> b3
                }
            } else {
                0.25f
            }.coerceIn(0.15f, 1f)

            val barHeightPx = maxHeightPx * scale
            val topY = (maxHeightPx - barHeightPx) * 0.5f
            val leftX = i * (barWidthPx + gapPx)
            drawRoundRect(
                color = color,
                topLeft = Offset(leftX, topY),
                size = Size(barWidthPx, barHeightPx),
                cornerRadius = cornerRadius
            )
        }
    }
}

