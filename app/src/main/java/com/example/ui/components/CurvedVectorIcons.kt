package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Modern soft-curved vector icons using Bézier curves, rounded joins, and rounded caps.
 */

@Composable
fun CurvedShuffleIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = (w * 0.076f).coerceIn(1.4.dp.toPx(), 2.4.dp.toPx())
        val strokeStyle = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // 1. Smooth S-curve from top-left to bottom-right
        val path1 = Path().apply {
            moveTo(w * 0.12f, h * 0.30f)
            lineTo(w * 0.26f, h * 0.30f)
            cubicTo(
                w * 0.44f, h * 0.30f,
                w * 0.56f, h * 0.70f,
                w * 0.74f, h * 0.70f
            )
            lineTo(w * 0.84f, h * 0.70f)
        }
        drawPath(path1, color = tint, style = strokeStyle)

        // Arrowhead on bottom-right path (smaller, delicate, non-overriding rounded wings)
        val arrow1 = Path().apply {
            moveTo(w * 0.74f, h * 0.58f)
            lineTo(w * 0.85f, h * 0.70f)
            lineTo(w * 0.74f, h * 0.82f)
        }
        drawPath(arrow1, color = tint.copy(alpha = 1f), style = strokeStyle)

        // 2. Smooth S-curve from bottom-left to top-right
        val path2 = Path().apply {
            moveTo(w * 0.12f, h * 0.70f)
            lineTo(w * 0.26f, h * 0.70f)
            cubicTo(
                w * 0.44f, h * 0.70f,
                w * 0.56f, h * 0.30f,
                w * 0.74f, h * 0.30f
            )
            lineTo(w * 0.84f, h * 0.30f)
        }
        drawPath(path2, color = tint.copy(alpha = 1f), style = strokeStyle)

        // Arrowhead on top-right path (smaller, delicate, non-overriding rounded wings)
        val arrow2 = Path().apply {
            moveTo(w * 0.74f, h * 0.18f)
            lineTo(w * 0.85f, h * 0.30f)
            lineTo(w * 0.74f, h * 0.42f)
        }
        drawPath(arrow2, color = tint.copy(alpha = 1f), style = strokeStyle)
    }
}

@Composable
fun CircularRepeatIcon(
    tint: Color = Color.White,
    isRepeatOne: Boolean = false,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val radius = (minOf(w, h) / 2f) * 0.70f
        val strokeWidth = (w * 0.072f).coerceIn(1.4.dp.toPx(), 2.3.dp.toPx())
        val strokeStyle = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val arcRect = androidx.compose.ui.geometry.Rect(
            left = cx - radius,
            top = cy - radius,
            right = cx + radius,
            bottom = cy + radius
        )

        // Arrowhead dimension proportions calibrated for sleek circular loop
        val arrowLen = (radius * 0.38f).coerceAtLeast(strokeWidth * 3.0f)
        val arrowHalfW = (radius * 0.24f).coerceAtLeast(strokeWidth * 1.9f)

        // 1. Top arc (clockwise from 200° to 335°, sweeping 135°)
        drawArc(
            color = tint,
            startAngle = 200f,
            sweepAngle = 135f,
            useCenter = false,
            topLeft = arcRect.topLeft,
            size = arcRect.size,
            style = strokeStyle
        )

        // Arrowhead on top arc attached seamlessly at the 335° circumference break
        val radTop = Math.toRadians(335.0)
        val endXTop = (cx + radius * Math.cos(radTop)).toFloat()
        val endYTop = (cy + radius * Math.sin(radTop)).toFloat()
        val txTop = (-Math.sin(radTop)).toFloat()
        val tyTop = (Math.cos(radTop)).toFloat()
        val nxTop = (Math.cos(radTop)).toFloat()
        val nyTop = (Math.sin(radTop)).toFloat()

        val outerTopX = endXTop + arrowHalfW * nxTop
        val outerTopY = endYTop + arrowHalfW * nyTop
        val innerTopX = endXTop - arrowHalfW * nxTop
        val innerTopY = endYTop - arrowHalfW * nyTop
        val tipTopX = endXTop + arrowLen * txTop
        val tipTopY = endYTop + arrowLen * tyTop

        val arrowTop = Path().apply {
            moveTo(outerTopX, outerTopY)
            lineTo(tipTopX, tipTopY)
            lineTo(innerTopX, innerTopY)
            close()
        }
        drawPath(arrowTop, color = tint, style = androidx.compose.ui.graphics.drawscope.Fill)
        drawPath(arrowTop, color = tint, style = strokeStyle)

        // 2. Bottom arc (clockwise from 20° to 155°, sweeping 135°)
        drawArc(
            color = tint,
            startAngle = 20f,
            sweepAngle = 135f,
            useCenter = false,
            topLeft = arcRect.topLeft,
            size = arcRect.size,
            style = strokeStyle
        )

        // Arrowhead on bottom arc attached seamlessly at the 155° circumference break
        val radBottom = Math.toRadians(155.0)
        val endXBottom = (cx + radius * Math.cos(radBottom)).toFloat()
        val endYBottom = (cy + radius * Math.sin(radBottom)).toFloat()
        val txBottom = (-Math.sin(radBottom)).toFloat()
        val tyBottom = (Math.cos(radBottom)).toFloat()
        val nxBottom = (Math.cos(radBottom)).toFloat()
        val nyBottom = (Math.sin(radBottom)).toFloat()

        val outerBottomX = endXBottom + arrowHalfW * nxBottom
        val outerBottomY = endYBottom + arrowHalfW * nyBottom
        val innerBottomX = endXBottom - arrowHalfW * nxBottom
        val innerBottomY = endYBottom - arrowHalfW * nyBottom
        val tipBottomX = endXBottom + arrowLen * txBottom
        val tipBottomY = endYBottom + arrowLen * tyBottom

        val arrowBottom = Path().apply {
            moveTo(outerBottomX, outerBottomY)
            lineTo(tipBottomX, tipBottomY)
            lineTo(innerBottomX, innerBottomY)
            close()
        }
        drawPath(arrowBottom, color = tint, style = androidx.compose.ui.graphics.drawscope.Fill)
        drawPath(arrowBottom, color = tint, style = strokeStyle)

        // Centered "1" when repeat one is active
        if (isRepeatOne) {
            val numStroke = Stroke(
                width = strokeWidth * 0.95f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val onePath = Path().apply {
                moveTo(cx - radius * 0.22f, cy - radius * 0.16f)
                lineTo(cx, cy - radius * 0.40f)
                lineTo(cx, cy + radius * 0.42f)
            }
            drawPath(onePath, color = tint, style = numStroke)
        }
    }
}

@Composable
fun CurvedRepeatIcon(
    tint: Color = Color.White,
    isRepeatOne: Boolean = false,
    modifier: Modifier = Modifier.size(24.dp)
) {
    CircularRepeatIcon(
        tint = tint,
        isRepeatOne = isRepeatOne,
        modifier = modifier
    )
}
