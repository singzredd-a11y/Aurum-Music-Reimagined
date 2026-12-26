package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CapsuleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 10.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    label: String? = null
) {
    var isDragging by remember { mutableStateOf(false) }

    val animatedThumbSize by animateDpAsState(
        targetValue = if (isDragging) 22.dp else 14.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "thumbExpansion"
    )

    val animatedTrackHeight by animateDpAsState(
        targetValue = if (isDragging) height + 2.dp else height,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "trackExpansion"
    )

    val rangeSpan = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / rangeSpan).coerceIn(0f, 1f)

    // Generous touch target container (36dp height) hosting the sleek capsule progress bar
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val newFraction = (offset.x / size.width).coerceIn(0f, 1f)
                        val newVal = valueRange.start + newFraction * rangeSpan
                        onValueChange(newVal)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val newFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                        val newVal = valueRange.start + newFraction * rangeSpan
                        onValueChange(newVal)
                    }
                )
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        isDragging = true
                        tryAwaitRelease()
                        isDragging = false
                    },
                    onTap = { offset ->
                        val newFraction = (offset.x / size.width).coerceIn(0f, 1f)
                        val newVal = valueRange.start + newFraction * rangeSpan
                        onValueChange(newVal)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val thumbSizePx = with(LocalDensity.current) { animatedThumbSize.toPx() }
        val activeWidth = (fraction * widthPx).coerceAtLeast(0f)

        // Background Track Capsule (sleek thickness)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedTrackHeight)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .border(
                    width = 0.8.dp,
                    color = Color.White.copy(alpha = 0.18f),
                    shape = CircleShape
                )
        )

        // Filled Active Track Capsule
        if (activeWidth > 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(animatedTrackHeight)
                    .clip(CircleShape)
                    .background(
                        if (enabled) {
                            Brush.horizontalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.80f),
                                    accentColor
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                colors = listOf(Color.Gray.copy(alpha = 0.4f), Color.Gray.copy(alpha = 0.5f))
                            )
                        }
                    )
            )
        }

        // Sleek subtle thumb indicator gliding along the track with spring expansion
        val thumbOffsetXDp = with(LocalDensity.current) {
            (fraction * (widthPx - thumbSizePx)).coerceAtLeast(0f).toDp()
        }

        Box(
            modifier = Modifier
                .offset(x = thumbOffsetXDp)
                .size(animatedThumbSize)
                .shadow(
                    elevation = if (isDragging) 8.dp else 2.dp,
                    shape = CircleShape,
                    ambientColor = if (isDragging) accentColor else Color.Black,
                    spotColor = if (isDragging) accentColor else Color.Black
                )
                .clip(CircleShape)
                .background(if (enabled) Color.White else Color.LightGray)
                .border(
                    width = if (isDragging) 2.5.dp else 1.5.dp,
                    color = if (enabled) accentColor else Color.Gray,
                    shape = CircleShape
                )
        )
    }
}

