package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Custom iOS-like double arrowed Skip Next / Skip Previous icon for Fluid Wave Player style.
 * Features an inner arrow intersecting the outer arrow with a thread-thin space at the point of intersection.
 * Minimal, stylish, modern look that maintains Material You dynamic color tinting.
 */
@Composable
fun FluidThickRoundedSkipIcon(
    isNext: Boolean,
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(44.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val centerY = h / 2f

        // Sizing ratios calibrated for modern iOS media control ergonomics
        val iconH = (h * 0.50f).coerceAtLeast(16.dp.toPx())
        val iconW = (w * 0.58f).coerceAtLeast(20.dp.toPx())

        val strokeR = 1.6.dp.toPx()
        val visibleGap = 3.7.dp.toPx() // Subtly increased hairline space for crisp, refined intersection seam
        val xGap = visibleGap + strokeR * 2.2f

        val startX = (w - iconW) / 2f
        val endX = startX + iconW

        // Coordinate transformation for horizontal mirroring between Next and Previous
        val tx = if (isNext) { x: Float -> x } else { x: Float -> w - x }

        val halfH = iconH / 2f
        val topY = centerY - halfH
        val bottomY = centerY + halfH

        // Arrow 1: Inner trailing arrow (pointing in the direction of playback)
        val arrowDepth = iconW * 0.52f
        val x1_back = startX
        val x1_tip = startX + arrowDepth

        val innerArrowPath = Path().apply {
            moveTo(tx(x1_back), topY)
            lineTo(tx(x1_tip), centerY)
            lineTo(tx(x1_back), bottomY)
            close()
        }

        // Arrow 2: Outer leading arrow (chevron that intersects the inner arrow with a thread-thin gap)
        val x2_notch = x1_tip + xGap
        val x2_notchTop = x1_back + xGap
        val x2_tip = endX
        val x2_frontTop = x2_tip - (x2_notch - x2_notchTop)

        val outerArrowPath = Path().apply {
            moveTo(tx(x2_notchTop), topY)
            lineTo(tx(x2_frontTop), topY)
            lineTo(tx(x2_tip), centerY)
            lineTo(tx(x2_frontTop), bottomY)
            lineTo(tx(x2_notchTop), bottomY)
            lineTo(tx(x2_notch), centerY)
            close()
        }

        // Draw Inner Arrow with smooth rounded corners
        drawPath(path = innerArrowPath, color = tint, style = Fill)
        drawPath(
            path = innerArrowPath,
            color = tint,
            style = Stroke(
                width = strokeR * 2f,
                join = StrokeJoin.Round,
                cap = StrokeCap.Round
            )
        )

        // Draw Outer Intersecting Arrow with matching rounded corners
        drawPath(path = outerArrowPath, color = tint, style = Fill)
        drawPath(
            path = outerArrowPath,
            color = tint,
            style = Stroke(
                width = strokeR * 2f,
                join = StrokeJoin.Round,
                cap = StrokeCap.Round
            )
        )
    }
}

/**
 * Custom thick, rounded triangular Play icon for Fluid Wave Player style.
 * Features generous thickness, gentle rounded apexes, and balanced optical centering.
 */
@Composable
fun FluidThickPlayIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(38.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val triW = w * 0.60f
        val triH = h * 0.66f
        val centerY = h / 2f

        val startX = (w - triW) / 2f + 2.dp.toPx()
        val triLeft = startX
        val triRight = startX + triW
        val triTop = centerY - triH / 2f
        val triBottom = centerY + triH / 2f

        val strokeWidthPx = (w * 0.12f).coerceIn(4.dp.toPx(), 7.dp.toPx())

        val path = Path().apply {
            moveTo(triLeft, triTop)
            lineTo(triRight, centerY)
            lineTo(triLeft, triBottom)
            close()
        }

        drawPath(path = path, color = tint, style = Fill)
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = strokeWidthPx,
                join = StrokeJoin.Round,
                cap = StrokeCap.Round
            )
        )
    }
}
