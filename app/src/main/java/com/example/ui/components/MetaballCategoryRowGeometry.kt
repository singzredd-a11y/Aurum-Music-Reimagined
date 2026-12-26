package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import kotlin.math.pow

/**
 * Analytical 2D viscoelastic metaball geometry solver for the floating Library button morphing
 * ("giving birth") into a full-width single-row set of 5 generously sized Library category capsules
 * (Songs, Artists, Albums, Playlists, and Folders) while the Library orb itself glides smoothly
 * downward directly beneath the Songs capsule (and returns smoothly back to top-left on collapse).
 *
 * Pre-allocates and mutates reusable [Path] instances in place so 60Hz-120Hz animations
 * incur zero per-frame object allocations and preserve crisp Liquid Glass outlines.
 */
internal class MetaballCategoryRowGeometry {

    val combinedPath = Path()
    private val pillScratchPath = Path()
    private val bridgeScratchPath = Path()
    private val unionScratchPath = Path()

    val slotLeftPx = FloatArray(TAB_COUNT)
    val slotRightPx = FloatArray(TAB_COUNT)
    val slotCenterXPx = FloatArray(TAB_COUNT)
    val slotWidthPx = FloatArray(TAB_COUNT)

    // Current animated centers & widths exposed for label/touch alignment
    val currentCenterXPx = FloatArray(TAB_COUNT)
    val currentHalfWidthPx = FloatArray(TAB_COUNT)
    val currentHalfHeightPx = FloatArray(TAB_COUNT)

    var anchorCenterXPx: Float = 0f
        private set
    var anchorCenterYPx: Float = 0f
        private set
    var anchorRadiusPx: Float = 0f
        private set
    var boundingLeftPx: Float = 0f
        private set
    var boundingRightPx: Float = 0f
        private set
    var hasVisiblePills: Boolean = false
        private set

    companion object {
        const val TAB_COUNT = 5

        // Proportional width weights matched to label lengths ("Songs", "Artists", "Albums", "Playlists", "Folders")
        // spanning the entire row width once the Library button glides beneath "Songs".
        val CATEGORY_WIDTH_WEIGHTS = floatArrayOf(
            0.94f, // Songs
            1.04f, // Artists
            1.12f, // Albums
            1.36f, // Playlists
            1.12f  // Folders
        )

        fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
            if (edge0 == edge1) return if (x >= edge1) 1f else 0f
            val u = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
            return u * u * (3f - 2f * u)
        }

        fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
    }

    /**
     * Updates slot layout metrics and mutates [combinedPath] in place for the current staggered
     * pill progresses [pillProgress] (`0f..1f` for each of the 5 categories) and [anchorDescentProgress]
     * (`0f` = top-left resting position, `1f` = nested smoothly underneath the Songs capsule).
     */
    fun update(
        widthPx: Float,
        heightPx: Float,
        density: Float,
        pillProgress: FloatArray,
        anchorDescentProgress: Float = pillProgress[0]
    ) {
        if (widthPx <= 1f || heightPx <= 1f) return

        val cy = heightPx * 0.5f

        var maxP = 0f
        for (i in 0 until TAB_COUNT) {
            val p = pillProgress[i].coerceIn(0f, 1f)
            if (p > maxP) maxP = p
        }

        // Full-width single-row capsule slots across [0 .. widthPx] for generous, balanced pill sizing
        val pillGapPx = 5f * density
        val totalGaps = pillGapPx * (TAB_COUNT - 1)
        val availableForPills = (widthPx - totalGaps).coerceAtLeast(TAB_COUNT * 40f * density)

        var totalWeight = 0f
        for (w in CATEGORY_WIDTH_WEIGHTS) totalWeight += w

        var cursorX = 0f
        for (i in 0 until TAB_COUNT) {
            val w = availableForPills * (CATEGORY_WIDTH_WEIGHTS[i] / totalWeight)
            slotLeftPx[i] = cursorX
            slotRightPx[i] = cursorX + w
            slotWidthPx[i] = w
            slotCenterXPx[i] = cursorX + w * 0.5f
            cursorX += w + pillGapPx
        }

        // Floating Library orb (matches 50dp artwork size) glides down smoothly directly below "Songs"
        val relaxedRadius = (heightPx * 0.5f).coerceAtMost(25f * density)
        val verticalGapPx = 8f * density
        val descentT = smoothstep(0f, 1f, anchorDescentProgress.coerceIn(0f, 1f))
        val targetAnchorCenterX = slotCenterXPx[0].coerceAtLeast(relaxedRadius)
        val targetAnchorCenterY = heightPx + verticalGapPx + relaxedRadius

        anchorRadiusPx = relaxedRadius
        anchorCenterXPx = lerp(relaxedRadius, targetAnchorCenterX, descentT)
        anchorCenterYPx = lerp(cy, targetAnchorCenterY, descentT)

        combinedPath.reset()
        hasVisiblePills = maxP > 0.004f

        if (!hasVisiblePills) {
            for (i in 0 until TAB_COUNT) {
                currentCenterXPx[i] = anchorCenterXPx
                currentHalfWidthPx[i] = relaxedRadius * 0.72f
                currentHalfHeightPx[i] = relaxedRadius * 0.72f
            }
            boundingLeftPx = (anchorCenterXPx - anchorRadiusPx).coerceAtLeast(0f)
            boundingRightPx = anchorCenterXPx + anchorRadiusPx
            return
        }

        var minLeft = widthPx
        var maxRight = 0f
        val targetPillHalfH = (22f * density).coerceAtMost(heightPx * 0.46f)
        var prevRightEdge = slotLeftPx[0]

        for (i in 0 until TAB_COUNT) {
            val p = pillProgress[i].coerceIn(0f, 1f)
            if (p <= 0.002f) {
                val seedX = if (i == 0) relaxedRadius else currentCenterXPx[i - 1]
                currentCenterXPx[i] = seedX
                currentHalfWidthPx[i] = relaxedRadius * 0.68f
                currentHalfHeightPx[i] = targetPillHalfH * 0.75f
                continue
            }

            // Emerge cleanly rightward from anchor origin / previous pill into full-width slot
            val glideT = smoothstep(0.0f, 0.90f, p)
            val widthMorphT = smoothstep(0.06f, 0.78f, p)
            val heightMorphT = smoothstep(0.04f, 0.52f, p)

            val originX = if (i == 0) relaxedRadius else slotCenterXPx[i - 1]
            val cx = lerp(originX, slotCenterXPx[i], glideT)
            val hw = lerp(relaxedRadius * 0.68f, slotWidthPx[i] * 0.5f, widthMorphT)
            val hh = lerp(relaxedRadius * 0.72f, targetPillHalfH, heightMorphT)
            val cr = minOf(hw, hh)

            currentCenterXPx[i] = cx
            currentHalfWidthPx[i] = hw
            currentHalfHeightPx[i] = hh

            val left = cx - hw
            val right = cx + hw
            if (left < minLeft) minLeft = left
            if (right > maxRight) maxRight = right

            pillScratchPath.reset()
            pillScratchPath.addRoundRect(
                RoundRect(
                    rect = Rect(left, cy - hh, right, cy + hh),
                    cornerRadius = CornerRadius(cr, cr)
                )
            )

            if (combinedPath.isEmpty) {
                combinedPath.addPath(pillScratchPath)
            } else {
                unionScratchPath.reset()
                if (unionScratchPath.op(combinedPath, pillScratchPath, PathOperation.Union)) {
                    combinedPath.reset()
                    combinedPath.addPath(unionScratchPath)
                } else {
                    combinedPath.addPath(pillScratchPath)
                }
            }

            // Viscoelastic "giving birth" neck bridge while emerging from parent pill
            if (i > 0) {
                val bridgeEnv = smoothstep(0.04f, 0.24f, p) * (1f - smoothstep(0.46f, 0.74f, p))
                val gapFromParent = left - prevRightEdge
                if (bridgeEnv > 0.01f && gapFromParent > -hw * 0.25f && gapFromParent < 24f * density) {
                    val bridgeLeft = (prevRightEdge - 3f * density).coerceAtLeast(slotLeftPx[0])
                    val bridgeRight = (left + 3f * density).coerceAtMost(right)
                    if (bridgeRight > bridgeLeft + 1f) {
                        val span = bridgeRight - bridgeLeft
                        val midX = (bridgeLeft + bridgeRight) * 0.5f
                        val shoulderHalfH = minOf(currentHalfHeightPx[i - 1], hh) * 0.86f
                        val neckHalfH = (shoulderHalfH * 0.58f * bridgeEnv.pow(0.95f))
                            .coerceAtLeast(0.5f * density)

                        bridgeScratchPath.reset()
                        bridgeScratchPath.moveTo(bridgeLeft, cy - shoulderHalfH)
                        bridgeScratchPath.cubicTo(
                            bridgeLeft + span * 0.34f, cy - shoulderHalfH * 0.85f,
                            midX - span * 0.28f, cy - neckHalfH,
                            midX, cy - neckHalfH
                        )
                        bridgeScratchPath.cubicTo(
                            midX + span * 0.28f, cy - neckHalfH,
                            bridgeRight - span * 0.34f, cy - shoulderHalfH * 0.85f,
                            bridgeRight, cy - shoulderHalfH
                        )
                        bridgeScratchPath.lineTo(bridgeRight, cy + shoulderHalfH)
                        bridgeScratchPath.cubicTo(
                            bridgeRight - span * 0.34f, cy + shoulderHalfH * 0.85f,
                            midX + span * 0.28f, cy + neckHalfH,
                            midX, cy + neckHalfH
                        )
                        bridgeScratchPath.cubicTo(
                            midX - span * 0.28f, cy + neckHalfH,
                            bridgeLeft + span * 0.34f, cy + shoulderHalfH * 0.85f,
                            bridgeLeft, cy + shoulderHalfH
                        )
                        bridgeScratchPath.close()

                        unionScratchPath.reset()
                        if (unionScratchPath.op(combinedPath, bridgeScratchPath, PathOperation.Union)) {
                            combinedPath.reset()
                            combinedPath.addPath(unionScratchPath)
                        }
                    }
                }
            }

            prevRightEdge = right
        }

        boundingLeftPx = minLeft.coerceAtLeast(0f)
        boundingRightPx = maxRight.coerceAtLeast(boundingLeftPx + 1f)
    }
}

