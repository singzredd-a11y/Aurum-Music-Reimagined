package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.glass.LiquidGlassNavigationBar

/**
 * Modern floating bottom navigation bar backed by [LiquidGlassNavigationBar]:
 * 1. General capsule navigation bar containing Home, Library, and Settings icons
 *    with a translucent Liquid Glass drop highlight and localized backdrop refraction.
 * 2. Detached floating search orb on the right end side of the navigation bar.
 */
@Composable
fun BottomCapsuleNav(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    activeIconColor: Color? = null,
    activePillColor: Color? = null,
    navBgColor: Color? = null,
    bounceTrigger: Any? = null
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp)
            .height(54.dp)
    ) {
        val innerWidthPx = constraints.maxWidth.toFloat()
        LiquidGlassNavigationBar(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            widthPx = innerWidthPx,
            navHeightDp = 54.dp,
            orbGapDp = 10.dp,
            rawProgress = 0f,
            activeIconColor = activeIconColor ?: activePillColor,
            navBgColor = navBgColor,
            bounceTrigger = bounceTrigger,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun NavTabIcon(
    tabIndex: Int,
    tint: Color,
    isSelected: Boolean = true,
    modifier: Modifier = Modifier
) {
    when (tabIndex) {
        0 -> {
            IosHomeIcon(
                tint = tint,
                isSelected = isSelected,
                modifier = modifier
            )
        }
        1 -> {
            IosLibraryIcon(
                tint = tint,
                isSelected = isSelected,
                modifier = modifier
            )
        }
        2 -> {
            IosGridSettingsIcon(
                tint = tint,
                isSelected = isSelected,
                modifier = modifier
            )
        }
        3 -> {
            SearchMagnifierIcon(
                tint = tint,
                isSelected = isSelected,
                modifier = modifier
            )
        }
    }
}

/**
 * Minimalist rounded Home icon matching the attached design:
 * filled with a centered horizontal capsule cutout when active,
 * clean stroke outline with no inner fill when inactive.
 */
@Composable
private fun IosHomeIcon(
    tint: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .size(22.dp)
            .semantics { contentDescription = "Home" }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val strokeW = w * 0.09f
                val outlineStyle = Stroke(
                    width = strokeW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                val houseOuterPath = Path().apply {
                    // Bottom edge moving clockwise from bottom-left corner tangent
                    moveTo(w * 0.27f, h * 0.90f)
                    // Generous rounded bottom-left corner
                    cubicTo(
                        w * 0.15f, h * 0.90f,
                        w * 0.085f, h * 0.845f,
                        w * 0.085f, h * 0.735f
                    )
                    // Left vertical wall up to eave shoulder
                    lineTo(w * 0.085f, h * 0.455f)
                    // Smooth rounded left eave shoulder into diagonal roof slope
                    cubicTo(
                        w * 0.085f, h * 0.39f,
                        w * 0.11f, h * 0.345f,
                        w * 0.165f, h * 0.30f
                    )
                    // Left roof slope up toward rounded peak
                    lineTo(w * 0.415f, h * 0.125f)
                    // Broadly rounded roof apex
                    cubicTo(
                        w * 0.47f, h * 0.085f,
                        w * 0.53f, h * 0.085f,
                        w * 0.585f, h * 0.125f
                    )
                    // Right roof slope down to right eave shoulder
                    lineTo(w * 0.835f, h * 0.30f)
                    // Smooth rounded right eave shoulder into right wall
                    cubicTo(
                        w * 0.89f, h * 0.345f,
                        w * 0.915f, h * 0.39f,
                        w * 0.915f, h * 0.455f
                    )
                    // Right vertical wall down to base corner
                    lineTo(w * 0.915f, h * 0.735f)
                    // Generous rounded bottom-right corner
                    cubicTo(
                        w * 0.915f, h * 0.845f,
                        w * 0.85f, h * 0.90f,
                        w * 0.73f, h * 0.90f
                    )
                    close()
                }

                // Centered horizontal capsule cutout inside the lower-middle body
                val slotCutoutPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(
                                left = w * 0.31f,
                                top = h * 0.620f,
                                right = w * 0.69f,
                                bottom = h * 0.692f
                            ),
                            cornerRadius = CornerRadius(h * 0.036f, h * 0.036f)
                        )
                    )
                }

                val filledHomePath = Path().apply {
                    op(houseOuterPath, slotCutoutPath, PathOperation.Difference)
                }

                val doorStart = Offset(w * 0.35f, h * 0.66f)
                val doorEnd = Offset(w * 0.65f, h * 0.66f)

                onDrawBehind {
                    if (isSelected) {
                        drawPath(path = filledHomePath, color = tint)
                    } else {
                        drawPath(path = houseOuterPath, color = tint, style = outlineStyle)
                        drawLine(
                            color = tint,
                            start = doorStart,
                            end = doorEnd,
                            strokeWidth = strokeW * 0.92f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
    )
}

/**
 * Minimalist Libraries icon matching the attached design:
 * landscape rounded rectangle topped by a centered floating rounded bar.
 * Outlined with no inner fill when inactive; filled body when active.
 */
@Composable
internal fun IosLibraryIcon(
    tint: Color,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .size(24.dp)
            .semantics { contentDescription = "Library" }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val strokeW = w * 0.095f
                val strokeStyle = Stroke(
                    width = strokeW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                val bodyTopLeft = Offset(w * 0.135f, h * 0.365f)
                val bodySize = Size(w * 0.73f, h * 0.475f)
                val bodyCorner = CornerRadius(w * 0.175f, w * 0.175f)

                val topBarStart = Offset(w * 0.32f, h * 0.195f)
                val topBarEnd = Offset(w * 0.68f, h * 0.195f)

                onDrawBehind {
                    drawLine(
                        color = tint,
                        start = topBarStart,
                        end = topBarEnd,
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    if (isSelected) {
                        drawRoundRect(
                            color = tint,
                            topLeft = bodyTopLeft,
                            size = bodySize,
                            cornerRadius = bodyCorner
                        )
                    } else {
                        drawRoundRect(
                            color = tint,
                            topLeft = bodyTopLeft,
                            size = bodySize,
                            cornerRadius = bodyCorner,
                            style = strokeStyle
                        )
                    }
                }
            }
    )
}

/**
 * Apple Music iOS-style 2x2 rounded-square grid icon used for Settings.
 * Outlined squares when inactive; filled squares when active.
 */
@Composable
private fun IosGridSettingsIcon(
    tint: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .size(22.dp)
            .semantics { contentDescription = "Settings" }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val margin = w * 0.135f
                val gap = w * 0.095f
                val tileW = (w - 2f * margin - gap) * 0.5f
                val tileH = (h - 2f * margin - gap) * 0.5f
                val corner = CornerRadius(tileW * 0.21f, tileH * 0.21f)
                val tileSize = Size(tileW, tileH)
                val outlineStyle = Stroke(
                    width = w * 0.082f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                val col1 = margin
                val col2 = margin + tileW + gap
                val row1 = margin
                val row2 = margin + tileH + gap

                onDrawBehind {
                    if (isSelected) {
                        drawRoundRect(color = tint, topLeft = Offset(col1, row1), size = tileSize, cornerRadius = corner)
                        drawRoundRect(color = tint, topLeft = Offset(col2, row1), size = tileSize, cornerRadius = corner)
                        drawRoundRect(color = tint, topLeft = Offset(col1, row2), size = tileSize, cornerRadius = corner)
                        drawRoundRect(color = tint, topLeft = Offset(col2, row2), size = tileSize, cornerRadius = corner)
                    } else {
                        drawRoundRect(color = tint, topLeft = Offset(col1, row1), size = tileSize, cornerRadius = corner, style = outlineStyle)
                        drawRoundRect(color = tint, topLeft = Offset(col2, row1), size = tileSize, cornerRadius = corner, style = outlineStyle)
                        drawRoundRect(color = tint, topLeft = Offset(col1, row2), size = tileSize, cornerRadius = corner, style = outlineStyle)
                        drawRoundRect(color = tint, topLeft = Offset(col2, row2), size = tileSize, cornerRadius = corner, style = outlineStyle)
                    }
                }
            }
    )
}

@Composable
internal fun SearchMagnifierIcon(
    tint: Color,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier
) {
    val opaqueStrokeTint = tint.copy(alpha = 1f)
    Canvas(
        modifier = modifier
            .size(22.dp)
            .graphicsLayer {
                alpha = tint.alpha
                compositingStrategy = CompositingStrategy.Offscreen
            }
    ) {
        val w = size.width
        val h = size.height
        val strokeW = 2.1.dp.toPx()

        // Generous circular lens ring proportion
        val center = Offset(w * 0.42f, h * 0.42f)
        val radius = w * 0.33f

        if (isSelected) {
            drawCircle(
                color = opaqueStrokeTint,
                radius = radius,
                center = center
            )
        } else {
            drawCircle(
                color = opaqueStrokeTint,
                radius = radius,
                center = center,
                style = Stroke(width = strokeW)
            )
        }

        // Small (very short) handle line in proportion at 100% stroke opacity
        // so the ring and stem blend seamlessly without double-alpha overriding at the junction.
        val cos45 = 0.7071f
        val sin45 = 0.7071f
        val handleStart = Offset(
            x = center.x + radius * cos45,
            y = center.y + radius * sin45
        )
        val handleLength = w * 0.16f
        val handleEnd = Offset(
            x = handleStart.x + handleLength * cos45,
            y = handleStart.y + handleLength * sin45
        )

        drawLine(
            color = opaqueStrokeTint,
            start = handleStart,
            end = handleEnd,
            strokeWidth = if (isSelected) strokeW * 1.15f else strokeW,
            cap = StrokeCap.Round
        )
    }
}
