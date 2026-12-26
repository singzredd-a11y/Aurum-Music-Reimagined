package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.TrackEntity
import com.example.ui.components.MetaballNavGeometry.Companion.lerp
import com.example.ui.components.MetaballNavGeometry.Companion.smoothstep
import com.example.ui.glass.LiquidGlassMiniPlayer
import com.example.ui.glass.LiquidGlassNavigationBar
import com.example.ui.theme.ExtractedColors
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/**
 * Apple Music-inspired adaptive floating mini-player + viscoelastic metaball bottom navigation dock
 * backed by the custom Liquid Glass material system ([LiquidGlassNavigationBar] and [LiquidGlassMiniPlayer]).
 *
 * - Expanded state (progress = 0): Full-width 54.dp floating mini-player (Artwork, Title, Artist,
 *   Play/Pause, Next) positioned cleanly above the 54.dp floating BottomCapsuleNav
 *   (Home, Library, Settings + detached 54.dp Search orb).
 * - Collapsed state (progress = 1): Viscoelastic metaball separation leaves an independent 54.dp
 *   Home circular capsule on the left, compact 54.dp Mini-Player capsule (Artwork, Title, Artist,
 *   Play/Pause) in the centre, and an independent 54.dp Search circular capsule on the right.
 */
@Composable
fun AdaptiveBottomDock(
    collapseProgress: Float,
    isActivelyScrolling: Boolean,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onOpenPlayer: () -> Unit,
    showMiniPlayer: Boolean,
    palette: ExtractedColors? = null,
    activeIconColor: Color? = null,
    navBgColor: Color? = null,
    bounceTrigger: Any? = null,
    modifier: Modifier = Modifier,
    positionMsFlow: StateFlow<Long>? = null,
    durationMsFlow: StateFlow<Long>? = null
) {
    val density = LocalDensity.current

    val effectiveTarget = if (showMiniPlayer && track != null) collapseProgress.coerceIn(0f, 1f) else 0f
    val animProgress = remember { Animatable(effectiveTarget) }

    LaunchedEffect(effectiveTarget, isActivelyScrolling) {
        if (isActivelyScrolling && effectiveTarget in 0.01f..0.99f) {
            // Responsive 1:1 thumb tracking while scrubbing
            animProgress.animateTo(
                targetValue = effectiveTarget,
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = 560f
                )
            )
        } else {
            // Signature viscoelastic spring with subtle organic overshoot and liquid settle
            animProgress.animateTo(
                targetValue = effectiveTarget,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 215f
                )
            )
        }
    }

    val navHeightDp = 64.dp
    val miniHeightDp = 64.dp
    val expandedMiniGapDp = 8.dp
    val orbGapDp = 10.dp
    val totalDockHeightDp = if (showMiniPlayer && track != null) {
        miniHeightDp + expandedMiniGapDp + navHeightDp
    } else {
        navHeightDp
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp)
            .height(totalDockHeightDp)
    ) {
        val innerWidthPx = constraints.maxWidth.toFloat()
        val navHeightPx = with(density) { navHeightDp.toPx() }
        val miniHeightPx = with(density) { miniHeightDp.toPx() }
        val expandedGapPx = with(density) { expandedMiniGapDp.toPx() }
        val orbGapPx = with(density) { orbGapDp.toPx() }
        val totalHeightPx = constraints.maxHeight.toFloat()

        val p = animProgress.value
        val t = p.coerceIn(0f, 1f)
        val overshoot = p - t
        val navTopYPx = (totalHeightPx - navHeightPx).coerceAtLeast(0f)

        // 1. BOTTOM NAVIGATION METABALL LIQUID GLASS LAYER (zIndex = 0)
        LiquidGlassNavigationBar(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            widthPx = innerWidthPx,
            navHeightDp = navHeightDp,
            orbGapDp = orbGapDp,
            rawProgress = p,
            activeIconColor = activeIconColor,
            navBgColor = navBgColor,
            bounceTrigger = bounceTrigger,
            modifier = Modifier
                .offset { IntOffset(0, navTopYPx.roundToInt()) }
                .width(with(density) { innerWidthPx.toDp() })
                .height(navHeightDp)
                .zIndex(0f)
        )

        // 2. FLOATING ADAPTIVE MINI-PLAYER LIQUID GLASS CAPSULE (zIndex = 1)
        if (showMiniPlayer && track != null) {
            val widthProgress = (smoothstep(0.04f, 0.78f, t) + overshoot * 0.03f)
            val diveProgress = (smoothstep(0.36f, 0.96f, t) + overshoot * 0.04f)

            val collapsedMiniWidthPx = (innerWidthPx - 2f * navHeightPx - 2f * orbGapPx)
                .coerceAtLeast(with(density) { 140.dp.toPx() })
            val currentMiniWidthPx = lerp(innerWidthPx, collapsedMiniWidthPx, widthProgress)
                .coerceIn(collapsedMiniWidthPx * 0.94f, innerWidthPx)

            val expandedTopY = 0f
            val collapsedTopY = (miniHeightPx + expandedGapPx) + ((navHeightPx - miniHeightPx) * 0.5f)
            val currentTopYPx = lerp(expandedTopY, collapsedTopY, diveProgress)
            val currentLeftXPx = (innerWidthPx - currentMiniWidthPx) * 0.5f

            val secondaryControlsFraction = (1f - smoothstep(0.06f, 0.52f, t)).coerceIn(0f, 1f)
            val waveformFraction = (1f - smoothstep(0.00f, 0.36f, t)).coerceIn(0f, 1f)

            LiquidGlassMiniPlayer(
                track = track,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onOpenPlayer = onOpenPlayer,
                palette = palette,
                positionMsFlow = positionMsFlow,
                durationMsFlow = durationMsFlow,
                widthFractionProgress = widthProgress,
                secondaryControlsFraction = secondaryControlsFraction,
                waveformFraction = waveformFraction,
                modifier = Modifier
                    .offset { IntOffset(currentLeftXPx.roundToInt(), currentTopYPx.roundToInt()) }
                    .width(with(density) { currentMiniWidthPx.toDp() })
                    .height(miniHeightDp)
                    .zIndex(1f)
                    .testTag("adaptive_mini_player")
            )
        }
    }
}

/**
 * Apple Music iOS-style Play (softly rounded solid triangle) and Pause (two balanced rounded bars).
 */
@Composable
internal fun IosMiniPlayPauseIcon(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .size(20.dp)
            .semantics { contentDescription = if (isPlaying) "Pause" else "Play" }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val playPath = buildRoundedRightTrianglePath(
                    leftX = w * 0.22f,
                    rightX = w * 0.84f,
                    topY = h * 0.14f,
                    bottomY = h * 0.86f,
                    cornerTrim = 0.14f
                )
                val barW = w * 0.22f
                val barH = h * 0.70f
                val topY = (h - barH) * 0.5f
                val gap = w * 0.16f
                val leftX = (w - (2f * barW + gap)) * 0.5f
                val rightX = leftX + barW + gap
                val corner = CornerRadius(barW * 0.34f, barW * 0.34f)

                onDrawBehind {
                    if (isPlaying) {
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(leftX, topY),
                            size = Size(barW, barH),
                            cornerRadius = corner
                        )
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(rightX, topY),
                            size = Size(barW, barH),
                            cornerRadius = corner
                        )
                    } else {
                        drawPath(path = playPath, color = tint)
                    }
                }
            }
    )
}

/**
 * Apple Music iOS-style Next / Forward icon: dual kissing rounded triangles (▶▶),
 * matching the exact geometry in the attached iOS mini-player reference.
 */
@Composable
internal fun IosMiniNextIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .size(22.dp)
            .semantics { contentDescription = "Next Track" }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val topY = h * 0.19f
                val bottomY = h * 0.81f
                val triWidth = w * 0.43f

                val first = buildRoundedRightTrianglePath(
                    leftX = w * 0.08f,
                    rightX = w * 0.08f + triWidth,
                    topY = topY,
                    bottomY = bottomY,
                    cornerTrim = 0.15f
                )
                val second = buildRoundedRightTrianglePath(
                    leftX = w * 0.49f,
                    rightX = w * 0.49f + triWidth,
                    topY = topY,
                    bottomY = bottomY,
                    cornerTrim = 0.15f
                )
                onDrawBehind {
                    drawPath(path = first, color = tint)
                    drawPath(path = second, color = tint)
                }
            }
    )
}

private fun buildRoundedRightTrianglePath(
    leftX: Float,
    rightX: Float,
    topY: Float,
    bottomY: Float,
    cornerTrim: Float
): Path {
    val midY = (topY + bottomY) * 0.5f
    val vx = floatArrayOf(leftX, rightX, leftX)
    val vy = floatArrayOf(topY, midY, bottomY)

    return Path().apply {
        for (i in 0 until 3) {
            val prev = (i + 2) % 3
            val next = (i + 1) % 3
            val inX = vx[i] + (vx[prev] - vx[i]) * cornerTrim
            val inY = vy[i] + (vy[prev] - vy[i]) * cornerTrim
            val outX = vx[i] + (vx[next] - vx[i]) * cornerTrim
            val outY = vy[i] + (vy[next] - vy[i]) * cornerTrim

            if (i == 0) moveTo(inX, inY) else lineTo(inX, inY)
            quadraticTo(vx[i], vy[i], outX, outY)
        }
        close()
    }
}
