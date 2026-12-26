package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.glass.LiquidGlassModalOverlay
import com.example.ui.glass.LiquidGlassMorphAnchor
import com.example.ui.glass.LocalLiquidGlassPopupContrast
import com.example.ui.theme.AppFontFamily

/**
 * Shared Sleep Timer dialog powered by AudioPlaybackService.
 * Uses Liquid Glass when enabled and falls back to Material You dark surface when disabled.
 */
@Composable
fun SleepTimerDialog(
    remainingSeconds: Int?,
    endOfTrackEnabled: Boolean,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onSelectMinutes: (Int) -> Unit,
    onToggleEndOfTrack: (Boolean) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val isActive = (remainingSeconds != null && remainingSeconds > 0) || endOfTrackEnabled
    val formattedRemaining = remainingSeconds?.takeIf { it > 0 }?.let { sec ->
        val m = sec / 60
        val s = sec % 60
        String.format(java.util.Locale.US, "%d:%02d", m, s)
    }

    LiquidGlassModalOverlay(
        onDismissRequest = onDismiss,
        anchor = LiquidGlassMorphAnchor.Center,
        cornerRadius = 28.dp,
        accentColor = accentColor,
        fallbackContainerColor = Color(0xFF161922),
        cardModifier = Modifier
            .fillMaxWidth(0.92f)
            .testTag("sleep_timer_dialog")
    ) { requestDismiss ->
        val c = LocalLiquidGlassPopupContrast.current
        val resolvedAccent = c.readableAccent(accentColor)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(resolvedAccent.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isActive) Icons.Rounded.Bedtime else Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = resolvedAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Sleep Timer",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = AppFontFamily,
                                color = c.primaryText
                            )
                            Text(
                                text = when {
                                    endOfTrackEnabled -> "Pauses when current song ends"
                                    formattedRemaining != null -> "Fading out in $formattedRemaining"
                                    else -> "Smooth 5-second fade-out"
                                },
                                fontSize = 12.sp,
                                fontFamily = AppFontFamily,
                                color = if (isActive) resolvedAccent else c.secondaryText
                            )
                        }
                    }

                    IconButton(onClick = requestDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = c.closeIconTint
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // End of current track option
                Surface(
                    onClick = {
                        onToggleEndOfTrack(!endOfTrackEnabled)
                        requestDismiss()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (endOfTrackEnabled) resolvedAccent.copy(alpha = 0.20f) else c.subtleSurface,
                    border = BorderStroke(
                        1.dp,
                        if (endOfTrackEnabled) resolvedAccent.copy(alpha = 0.60f) else c.subtleBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sleep_timer_end_of_track")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = if (endOfTrackEnabled) resolvedAccent else c.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "End of current track",
                                fontSize = 14.sp,
                                fontWeight = if (endOfTrackEnabled) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = AppFontFamily,
                                color = c.primaryText
                            )
                        }
                        if (endOfTrackEnabled) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = resolvedAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Preset minute options
                val presets = listOf(15, 30, 45, 60)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { minutes ->
                                val isSelected = !endOfTrackEnabled &&
                                    remainingSeconds != null &&
                                    remainingSeconds in ((minutes - 1) * 60 + 1)..(minutes * 60)
                                Surface(
                                    onClick = {
                                        onSelectMinutes(minutes)
                                        requestDismiss()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) resolvedAccent.copy(alpha = 0.22f) else c.subtleSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) resolvedAccent.copy(alpha = 0.62f) else c.subtleBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sleep_timer_${minutes}m")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$minutes min",
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontFamily = AppFontFamily,
                                            color = if (isSelected) resolvedAccent else c.primaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isActive) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                onCancel()
                                requestDismiss()
                            },
                            modifier = Modifier.testTag("sleep_timer_cancel_button")
                        ) {
                            Text(
                                text = "Turn Off Timer",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEF5350)
                            )
                        }
                    }
                }
        }
    }
}
