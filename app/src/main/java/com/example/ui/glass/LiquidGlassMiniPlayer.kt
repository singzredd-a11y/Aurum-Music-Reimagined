package com.example.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.data.model.TrackEntity
import com.example.ui.components.ArtworkImage
import com.example.ui.components.IosMiniNextIcon
import com.example.ui.components.IosMiniPlayPauseIcon
import com.example.ui.components.MetaballNavGeometry.Companion.lerp
import com.example.ui.components.MiniWaveformVisualizer
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ColorExtractor
import com.example.ui.theme.ExtractedColors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlin.math.abs

/**
 * Reusable Liquid Glass floating mini-player capsule built on [LiquidGlassCapsule].
 * Refracts live scrolling backdrop content through a curved optical meniscus while preserving
 * artwork spin, progress indicator, waveform visualizer, swipe gestures, and iOS media controls.
 */
@Composable
fun LiquidGlassMiniPlayer(
    track: TrackEntity,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    palette: ExtractedColors? = null,
    widthFractionProgress: Float = 0f,
    secondaryControlsFraction: Float = 1f,
    waveformFraction: Float = 1f,
    backdropState: LiquidGlassBackdropState? = LocalLiquidGlassBackdrop.current,
    positionMsFlow: StateFlow<Long>? = null,
    durationMsFlow: StateFlow<Long>? = null
) {
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
    val dynamicPalette = palette ?: remember(track.id, track.artworkPath) {
        ColorExtractor.extractFromArtwork(track.artworkPath)
    }
    val primaryColor = dynamicPalette.primary
    val lightAccentColor = dynamicPalette.lightAccent
    val m3Primary = MaterialTheme.colorScheme.primary
    val m3PrimaryContainer = MaterialTheme.colorScheme.primaryContainer

    val miniBgSurface = remember(dynamicPalette, isLiquidGlassEnabled, m3Primary, m3PrimaryContainer) {
        if (!isLiquidGlassEnabled) {
            materialYouDarkAccentSurface(
                accentColor = lerpColor(primaryColor, m3Primary, 0.28f),
                baseSurfaceColor = lerpColor(dynamicPalette.miniPlayer, m3PrimaryContainer, 0.30f)
            )
        } else {
            val bg = dynamicPalette.miniPlayer
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(bg.toArgb(), hsl)
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(
                        hsl[0],
                        (hsl[1] * 0.72f).coerceIn(0.20f, 0.62f),
                        (hsl[2] * 0.44f).coerceIn(0.08f, 0.16f)
                    )
                )
            )
        }
    }

    val isLightMiniSurface = !isLiquidGlassEnabled && ColorUtils.calculateLuminance(miniBgSurface.toArgb()) > 0.48
    val primaryContentColor = if (isLightMiniSurface) Color(0xFF1C1B1F) else Color.White
    val secondaryContentColor = if (isLightMiniSurface) Color(0xFF1C1B1F).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.80f)
    val trackBgColor = if (isLightMiniSurface) Color(0xFF1C1B1F).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.22f)

    val miniGlassStyle = remember(miniBgSurface, lightAccentColor) {
        LiquidGlassDefaults.miniPlayerStyle(
            tintColor = miniBgSurface,
            accentColor = lightAccentColor
        )
    }

    val progressiveGradient = remember(primaryColor, primaryContentColor) {
        Brush.horizontalGradient(
            colors = listOf(primaryColor, primaryContentColor.copy(alpha = 0.92f))
        )
    }

    val artworkRotation = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isActive) {
                val target = artworkRotation.value + 360f
                artworkRotation.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 15000, easing = LinearEasing)
                )
            }
        } else {
            artworkRotation.stop()
        }
    }

    var totalDragX by remember { mutableFloatStateOf(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }

    LiquidGlassCapsule(
        style = miniGlassStyle,
        backdropState = backdropState,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .pointerInput(track.id) {
                    detectTapGestures(onTap = { onOpenPlayer() })
                }
                .pointerInput(track.id) {
                    detectDragGestures(
                        onDragStart = {
                            totalDragX = 0f
                            totalDragY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDragX += dragAmount.x
                            totalDragY += dragAmount.y
                            if (totalDragY < -35f && abs(totalDragY) > abs(totalDragX)) {
                                onOpenPlayer()
                                totalDragY = 0f
                            }
                        },
                        onDragEnd = {
                            if (totalDragX < -50f) {
                                onNext()
                            } else if (totalDragX > 50f) {
                                onPrevious()
                            }
                            totalDragX = 0f
                            totalDragY = 0f
                        },
                        onDragCancel = {
                            totalDragX = 0f
                            totalDragY = 0f
                        }
                    )
                }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer { rotationZ = artworkRotation.value % 360f }
                    .clip(CircleShape)
            ) {
                ArtworkImage(
                    artworkPath = track.artworkPath,
                    fallbackFilePath = track.filePath,
                    fallbackContentUri = track.contentUri,
                    size = 44.dp,
                    cornerRadius = 22.dp
                )
            }

            Spacer(modifier = Modifier.width(lerp(10f, 8f, widthFractionProgress.coerceIn(0f, 1f)).dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = track.title,
                    color = primaryContentColor,
                    fontFamily = AppFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.1).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    color = secondaryContentColor,
                    fontFamily = AppFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 14.5.sp,
                    letterSpacing = 0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                MiniPlayerProgressBar(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    positionMsFlow = positionMsFlow,
                    durationMsFlow = durationMsFlow,
                    trackBgColor = trackBgColor,
                    progressiveGradient = progressiveGradient
                )
            }

            if (waveformFraction > 0.02f) {
                val wfWidth = (18f * waveformFraction).dp
                val wfSpacer = (6f * waveformFraction).dp
                Spacer(modifier = Modifier.width(wfSpacer))
                Box(
                    modifier = Modifier
                        .width(wfWidth)
                        .graphicsLayer {
                            alpha = waveformFraction
                            scaleX = 0.5f + 0.5f * waveformFraction
                            scaleY = 0.5f + 0.5f * waveformFraction
                        },
                    contentAlignment = Alignment.Center
                ) {
                    MiniWaveformVisualizer(
                        isPlaying = isPlaying,
                        color = lightAccentColor,
                        height = 13.dp,
                        barWidth = 2.5.dp,
                        barCount = 3
                    )
                }
            }

            Spacer(modifier = Modifier.width(lerp(6f, 4f, widthFractionProgress.coerceIn(0f, 1f)).dp))

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .testTag("adaptive_mini_play_pause_button")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 22.dp, color = Color.White.copy(alpha = 0.22f)),
                        role = Role.Button,
                        onClick = onTogglePlayPause
                    ),
                contentAlignment = Alignment.Center
            ) {
                IosMiniPlayPauseIcon(
                    isPlaying = isPlaying,
                    tint = primaryContentColor.copy(alpha = 0.96f),
                    modifier = Modifier.size(22.dp)
                )
            }

            if (secondaryControlsFraction > 0.02f) {
                Spacer(modifier = Modifier.width((4f * secondaryControlsFraction).dp))
                Box(
                    modifier = Modifier
                        .width((38f * secondaryControlsFraction).dp)
                        .height(40.dp)
                        .clip(CircleShape)
                        .graphicsLayer {
                            alpha = secondaryControlsFraction
                            val sc = 0.45f + 0.55f * secondaryControlsFraction
                            scaleX = sc
                            scaleY = sc
                        }
                        .testTag("adaptive_mini_next_button")
                        .then(
                            if (secondaryControlsFraction > 0.35f) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, radius = 22.dp, color = primaryContentColor.copy(alpha = 0.22f)),
                                    role = Role.Button,
                                    onClick = onNext
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IosMiniNextIcon(
                        tint = primaryContentColor.copy(alpha = 0.94f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerProgressBar(
    positionMs: Long,
    durationMs: Long,
    positionMsFlow: StateFlow<Long>?,
    durationMsFlow: StateFlow<Long>?,
    trackBgColor: Color,
    progressiveGradient: Brush
) {
    val activePos = positionMsFlow?.collectAsState()?.value ?: positionMs
    val activeDur = durationMsFlow?.collectAsState()?.value ?: durationMs
    val progress = if (activeDur > 0L) (activePos.toFloat() / activeDur.toFloat()).coerceIn(0f, 1f) else 0f

    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .drawBehind {
                val radius = size.height * 0.5f
                val corner = CornerRadius(radius, radius)
                drawRoundRect(
                    color = trackBgColor,
                    size = size,
                    cornerRadius = corner
                )
                if (progress > 0f && size.width > 0f) {
                    drawRoundRect(
                        brush = progressiveGradient,
                        size = Size(width = size.width * progress, height = size.height),
                        cornerRadius = corner
                    )
                }
            }
    )
}
