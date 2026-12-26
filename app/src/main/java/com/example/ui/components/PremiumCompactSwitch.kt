package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Premium Modern Compact Toggle Switch with smooth physics and tactile aesthetic.
 */
@Composable
fun PremiumCompactSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeTrackColor: Color = MaterialTheme.colorScheme.primary,
    inactiveTrackColor: Color = Color.White.copy(alpha = 0.16f),
    thumbColor: Color = Color.White,
    width: Dp = 40.dp,
    height: Dp = 22.dp,
    thumbSize: Dp = 16.dp
) {
    val trackBg by animateColorAsState(
        targetValue = if (checked) activeTrackColor else inactiveTrackColor,
        animationSpec = tween(durationMillis = 200),
        label = "switchTrackBg"
    )

    val sidePadding = ((height - thumbSize) / 2f).coerceAtLeast(1.5.dp)

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) (width - thumbSize - sidePadding) else sidePadding,
        animationSpec = tween(durationMillis = 200),
        label = "switchThumbOffset"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(height / 2f))
            .background(trackBg)
            .clickable(
                enabled = enabled && onCheckedChange != null,
                interactionSource = interactionSource,
                indication = null
            ) {
                onCheckedChange?.invoke(!checked)
            }
            .padding(vertical = (height - thumbSize) / 2f),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .shadow(elevation = if (checked) 3.dp else 1.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(if (enabled) thumbColor else thumbColor.copy(alpha = 0.5f))
        )
    }
}
