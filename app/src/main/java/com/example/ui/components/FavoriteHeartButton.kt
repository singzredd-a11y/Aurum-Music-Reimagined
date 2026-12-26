package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin

private val WheelSpinEasing = CubicBezierEasing(0.20f, 0.92f, 0.28f, 1.0f)
private val FillBloomEasing = CubicBezierEasing(0.22f, 0.92f, 0.32f, 1.0f)

internal fun computeStarWheelSpinTarget(currentAngle: Float, willBeFavorite: Boolean): Float {
    val nearestRevolution = round(currentAngle / 360f)
    val baseTarget = if (willBeFavorite) (nearestRevolution + 1f) * 360f else (nearestRevolution - 1f) * 360f
    return if (willBeFavorite) {
        if (baseTarget - currentAngle < 180f) baseTarget + 360f else baseTarget
    } else {
        if (currentAngle - baseTarget < 180f) baseTarget - 360f else baseTarget
    }
}

private fun buildRoundedStarPathPx(
    centerX: Float,
    centerY: Float,
    outerR: Float,
    innerR: Float
): Path {
    val ptsX = FloatArray(10)
    val ptsY = FloatArray(10)
    for (i in 0 until 10) {
        val angle = -PI / 2.0 + i * (PI / 5.0)
        val rad = if (i % 2 == 0) outerR else innerR
        ptsX[i] = centerX + (cos(angle) * rad).toFloat()
        ptsY[i] = centerY + (sin(angle) * rad).toFloat()
    }

    val inX = FloatArray(10)
    val inY = FloatArray(10)
    val outX = FloatArray(10)
    val outY = FloatArray(10)
    for (i in 0 until 10) {
        val prev = (i + 9) % 10
        val next = (i + 1) % 10
        val cornerTrim = if (i % 2 == 0) 0.18f else 0.22f
        inX[i] = ptsX[i] + (ptsX[prev] - ptsX[i]) * cornerTrim
        inY[i] = ptsY[i] + (ptsY[prev] - ptsY[i]) * cornerTrim
        outX[i] = ptsX[i] + (ptsX[next] - ptsX[i]) * cornerTrim
        outY[i] = ptsY[i] + (ptsY[next] - ptsY[i]) * cornerTrim
    }

    return Path().apply {
        moveTo(inX[0], inY[0])
        for (i in 0 until 10) {
            quadraticTo(ptsX[i], ptsY[i], outX[i], outY[i])
            val next = (i + 1) % 10
            lineTo(inX[next], inY[next])
        }
        close()
    }
}

private fun buildStarSpecularPathPx(
    centerX: Float,
    centerY: Float,
    outerR: Float
): Path = Path().apply {
    moveTo(centerX - 0.10f * outerR, centerY - 0.72f * outerR)
    quadraticTo(
        centerX - 0.22f * outerR, centerY - 0.40f * outerR,
        centerX - 0.62f * outerR, centerY - 0.26f * outerR
    )
    quadraticTo(
        centerX - 0.34f * outerR, centerY - 0.18f * outerR,
        centerX - 0.16f * outerR, centerY - 0.34f * outerR
    )
    quadraticTo(
        centerX - 0.08f * outerR, centerY - 0.52f * outerR,
        centerX - 0.10f * outerR, centerY - 0.72f * outerR
    )
    close()
}

/**
 * Hardware-accelerated Favorite Star Button with decoupled layers:
 * 1. Stationary Circular Orb Container (strictly clipped to [CircleShape]) containing the glass backing,
 *    hairline rim, and a soft Material You radial color glow halo strictly contained INSIDE the orb.
 * 2. Independent Star Icon layer driven via GPU [graphicsLayer] (`rotationZ`, `scaleX`, `scaleY`),
 *    eliminating Canvas path re-tessellation jitter for silky-smooth wheel spin physics:
 *    - Clockwise (+360°) when adding to favorites
 *    - Anticlockwise (-360°) when removing from favorites
 */
@Composable
fun NowPlayingFavoriteHeartButton(
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    activeColor: Color = Color(0xFFFF2A55),
    inactiveColor: Color = Color.White.copy(alpha = 0.88f)
) {
    val currentToggle by rememberUpdatedState(onToggleFavorite)
    val scope = rememberCoroutineScope()

    val spinAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(1f) }
    val fillAnim = remember { Animatable(if (isFavorite) 1f else 0f) }
    val glowAnim = remember { Animatable(if (isFavorite) 1f else 0f) }

    var spinJob by remember { mutableStateOf<Job?>(null) }
    var scaleJob by remember { mutableStateOf<Job?>(null) }
    var fillJob by remember { mutableStateOf<Job?>(null) }
    var glowJob by remember { mutableStateOf<Job?>(null) }
    var lastDrivenFavorite by remember { mutableStateOf(isFavorite) }

    LaunchedEffect(isFavorite) {
        if (lastDrivenFavorite != isFavorite) {
            lastDrivenFavorite = isFavorite
            fillJob?.cancel()
            fillJob = launch {
                fillAnim.animateTo(
                    targetValue = if (isFavorite) 1f else 0f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            }
            glowJob?.cancel()
            glowJob = launch {
                glowAnim.animateTo(
                    targetValue = if (isFavorite) 1f else 0f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    fun triggerWheelSpinToggle(willBeFavorite: Boolean) {
        lastDrivenFavorite = willBeFavorite

        spinJob?.cancel()
        spinJob = scope.launch {
            val targetAngle = computeStarWheelSpinTarget(spinAnim.value, willBeFavorite)
            spinAnim.animateTo(
                targetValue = targetAngle,
                animationSpec = tween(
                    durationMillis = if (willBeFavorite) 440 else 400,
                    easing = WheelSpinEasing
                )
            )
        }

        scaleJob?.cancel()
        scaleJob = scope.launch {
            if (willBeFavorite) {
                scaleAnim.animateTo(
                    targetValue = 1.07f,
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                )
                scaleAnim.animateTo(
                    targetValue = 1.0f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessLow)
                )
            } else {
                scaleAnim.animateTo(
                    targetValue = 0.94f,
                    animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                )
                scaleAnim.animateTo(
                    targetValue = 1.0f,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessLow)
                )
            }
        }

        fillJob?.cancel()
        fillJob = scope.launch {
            fillAnim.animateTo(
                targetValue = if (willBeFavorite) 1f else 0f,
                animationSpec = tween(
                    durationMillis = if (willBeFavorite) 300 else 220,
                    easing = FillBloomEasing
                )
            )
        }

        glowJob?.cancel()
        glowJob = scope.launch {
            glowAnim.animateTo(
                targetValue = if (willBeFavorite) 1f else 0f,
                animationSpec = tween(
                    durationMillis = if (willBeFavorite) 340 else 240,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val isLightInactive = remember(inactiveColor) {
        ColorUtils.calculateLuminance(inactiveColor.toArgb()) < 0.45
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                role = Role.Button
                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites"
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    val nextFav = !isFavorite
                    triggerWheelSpinToggle(nextFav)
                    currentToggle()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Element 1: Stationary Circular Orb Container with strictly interior Material You glow halo
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .drawWithCache {
                    val cx = this.size.width * 0.5f
                    val cy = this.size.height * 0.5f
                    val orbRadius = minOf(this.size.width, this.size.height) * 0.5f
                    val center = Offset(cx, cy)
                    val borderStroke = Stroke(width = 0.75.dp.toPx())
                    val borderRadius = (orbRadius - 0.375.dp.toPx()).coerceAtLeast(1f)

                    // Soft radial Material You halo strictly bounded inside the orb perimeter (radius <= orbRadius)
                    val interiorGlowBrush = Brush.radialGradient(
                        0.00f to activeColor.copy(alpha = 0.52f),
                        0.38f to activeColor.copy(alpha = 0.30f),
                        0.72f to activeColor.copy(alpha = 0.12f),
                        0.92f to activeColor.copy(alpha = 0.03f),
                        1.00f to Color.Transparent,
                        center = center,
                        radius = (orbRadius * 0.98f).coerceAtLeast(1f)
                    )

                    onDrawBehind {
                        val fill = fillAnim.value.coerceIn(0f, 1f)
                        val glow = glowAnim.value.coerceIn(0f, 1f)

                        val baseBgAlpha = if (isLightInactive) 0.08f else 0.06f
                        val bgAlpha = baseBgAlpha + (0.14f - baseBgAlpha) * fill
                        val baseBorderAlpha = if (isLightInactive) 0.14f else 0.10f
                        val borderAlpha = baseBorderAlpha + (0.16f - baseBorderAlpha) * fill

                        // 1A. Translucent circular orb backing
                        drawCircle(
                            color = lerpColor(inactiveColor, activeColor, fill * 0.85f).copy(alpha = bgAlpha),
                            radius = orbRadius,
                            center = center
                        )

                        // 1B. Soft Material You color glow strictly contained inside the orb
                        if (glow > 0.004f) {
                            drawCircle(
                                brush = interiorGlowBrush,
                                radius = orbRadius * 0.98f,
                                center = center,
                                alpha = glow
                            )
                        }

                        // 1C. Crisp hairline circular orb border
                        drawCircle(
                            color = lerpColor(inactiveColor, activeColor, fill * 0.65f).copy(alpha = borderAlpha),
                            radius = borderRadius,
                            center = center,
                            style = borderStroke
                        )
                    }
                }
                .testTag("favorite_orb_container")
        )

        // Element 2: Independent Hardware-Accelerated Spinning Star Layer
        Spacer(
            modifier = Modifier
                .offset(y = iconSize * 0.035f)
                .size(iconSize * 1.08f)
                .graphicsLayer {
                    rotationZ = spinAnim.value
                    val s = scaleAnim.value
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin.Center
                }
                .drawWithCache {
                    val cx = this.size.width * 0.5f
                    val cy = this.size.height * 0.5f
                    val outerR = minOf(this.size.width, this.size.height) * 0.5f
                    val innerR = outerR * 0.45f
                    val starPath = buildRoundedStarPathPx(cx, cy, outerR, innerR)
                    val specularPath = buildStarSpecularPathPx(cx, cy, outerR)
                    val outlineStroke = Stroke(
                        width = outerR * 0.145f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )

                    onDrawBehind {
                        val fill = fillAnim.value.coerceIn(0f, 1f)
                        val outlineAlpha = (1f - fill * 0.92f).coerceIn(0.08f, 1f)
                        val outlineColor = lerpColor(inactiveColor, activeColor, fill)

                        drawPath(
                            path = starPath,
                            color = outlineColor.copy(alpha = outlineColor.alpha * outlineAlpha),
                            style = outlineStroke
                        )

                        if (fill > 0.008f) {
                            drawPath(
                                path = starPath,
                                color = activeColor.copy(alpha = fill)
                            )
                            if (fill > 0.25f) {
                                drawPath(
                                    path = specularPath,
                                    color = Color.White.copy(alpha = 0.26f * ((fill - 0.25f) / 0.75f))
                                )
                            }
                        }
                    }
                }
                .testTag("favorite_star_icon")
        )
    }
}

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * f,
        green = start.green + (end.green - start.green) * f,
        blue = start.blue + (end.blue - start.blue) * f,
        alpha = start.alpha + (end.alpha - start.alpha) * f
    )
}
