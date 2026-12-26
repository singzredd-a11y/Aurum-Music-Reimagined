package com.example.ui.components

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Analytical 2D viscoelastic metaball geometry solver for the adaptive bottom navigation bar.
 *
 * Pre-allocates and mutates reusable [Path] instances in place so 60Hz–120Hz frame updates
 * incur minimal allocations and render crisp vector Liquid Glass curves on API 24+.
 */
internal class MetaballNavGeometry {

    val primaryPath = Path()
    val secondaryPath = Path()
    private val scratchUnionPath = Path()

    var hasSecondaryPath: Boolean = true
        private set

    var isSeparated: Boolean = false
        private set

    var homeCenterX: Float = 0f
        private set

    var searchCenterX: Float = 0f
        private set

    var dropletRadiusPx: Float = 0f
        private set

    var dropletOffsetXPx: Float = 0f
        private set

    companion object {
        const val SNAP_THRESHOLD = 0.52f
        private const val ORB_SETTLE_PROGRESS = 0.76f
        private const val KAPPA = 0.55228475f

        fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
            if (edge0 == edge1) return if (x >= edge1) 1f else 0f
            val u = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
            return u * u * (3f - 2f * u)
        }

        fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
    }

    fun update(
        widthPx: Float,
        heightPx: Float,
        gapPx: Float,
        density: Float,
        rawProgress: Float
    ) {
        if (widthPx <= 1f || heightPx <= 1f) return

        val r = heightPx * 0.5f
        val cy = r
        val t = rawProgress.coerceIn(0f, 1f)

        // Elastic tension envelope peaks briefly during separation and decays cleanly to zero
        // before the mini-player dives between the detached Home and Search orbs.
        val tensionEnv = if (t < 0.66f) {
            sin(PI.toFloat() * smoothstep(0.02f, 0.66f, t))
        } else {
            0f
        }
        val pullDp = 10.5f * density * tensionEnv

        val cxHome = (r + pullDp).coerceIn(r, widthPx * 0.42f)
        val cxSearch = ((widthPx - r) - pullDp).coerceIn(widthPx * 0.58f, widthPx - r)

        homeCenterX = cxHome
        searchCenterX = cxSearch

        // Volume-conserving viscoelastic elongation only during active mid-transition stretch;
        // strictly 1:1 (rx == ry == r) once settled in collapsed state.
        val elongate = 0.12f * tensionEnv
        val rxLobe = r * (1f + elongate).coerceIn(0.92f, 1.16f)
        val ryLobe = r * (1f - elongate * 0.38f).coerceIn(0.92f, 1.04f)

        if (t < SNAP_THRESHOLD) {
            isSeparated = false
            dropletRadiusPx = 0f

            // 1. Right side merges smoothly across the 10dp Search orb gap only once morph begins (t > 0.02)
            val rightMergeT = smoothstep(0.02f, 0.22f, t)
            val expandedRightCapCenter = (widthPx - 2f * r - gapPx - r).coerceAtLeast(cxHome + r)
            val cxRightEnd = lerp(expandedRightCapCenter, cxSearch, rightMergeT)

            // 2. Center waist pinches inward organically during t in 0.12..SNAP_THRESHOLD
            val pinchT = smoothstep(0.12f, SNAP_THRESHOLD, t)
            val waistHalfH = (r * (1f - pinchT).pow(1.45f)).coerceAtLeast(0.45f * density)

            buildContinuousHourglassPath(
                out = primaryPath,
                cxLeft = cxHome,
                cxRight = cxRightEnd,
                cy = cy,
                rxLeft = rxLobe,
                ryLeft = ryLobe,
                rxRight = if (rightMergeT >= 0.99f) rxLobe else r,
                ryRight = if (rightMergeT >= 0.99f) ryLobe else r,
                waistHalfH = waistHalfH,
                pinchT = pinchT
            )

            if (rightMergeT < 0.995f) {
                val searchNoseLen = if (rightMergeT > 0.02f) rightMergeT * (gapPx * 0.85f) else 0f
                val searchTipFraction = if (rightMergeT > 0.02f) {
                    lerp(1.0f, 0.58f, smoothstep(0.02f, 0.16f, rightMergeT))
                } else {
                    1.0f
                }
                buildTeardropOrbPath(
                    out = secondaryPath,
                    cx = cxSearch,
                    cy = cy,
                    rx = r,
                    ry = r,
                    noseLengthPx = searchNoseLen,
                    pointingRight = false,
                    tipRadiusFraction = searchTipFraction
                )

                if (rightMergeT > 0.02f) {
                    scratchUnionPath.reset()
                    if (scratchUnionPath.op(primaryPath, secondaryPath, PathOperation.Union)) {
                        primaryPath.reset()
                        primaryPath.addPath(scratchUnionPath)
                        hasSecondaryPath = false
                    } else {
                        hasSecondaryPath = true
                    }
                } else {
                    hasSecondaryPath = true
                }
            } else {
                hasSecondaryPath = false
            }
        } else {
            // Detached Regime: brief snap-off recoil completes by ORB_SETTLE_PROGRESS (0.76),
            // leaving Home and Search as 100% exact circular orbs with zero engulfing.
            isSeparated = true
            hasSecondaryPath = true

            val snapWindow = ((t - SNAP_THRESHOLD) / (ORB_SETTLE_PROGRESS - SNAP_THRESHOLD)).coerceIn(0f, 1f)
            val noseDecay = (1f - snapWindow).pow(2.0f)
            val wobble = sin(snapWindow * 2.0f * PI.toFloat()) *
                exp(-snapWindow * 4.5f) * (2.6f * density) * (1f - snapWindow)
            val noseLen = ((18f * density) * noseDecay + wobble).coerceAtLeast(0f)
            val tipFraction = lerp(0.22f, 1.0f, smoothstep(0.0f, 0.75f, snapWindow))

            buildTeardropOrbPath(
                out = primaryPath,
                cx = cxHome,
                cy = cy,
                rx = rxLobe,
                ry = ryLobe,
                noseLengthPx = noseLen,
                pointingRight = true,
                tipRadiusFraction = tipFraction
            )

            buildTeardropOrbPath(
                out = secondaryPath,
                cx = cxSearch,
                cy = cy,
                rx = rxLobe,
                ry = ryLobe,
                noseLengthPx = noseLen,
                pointingRight = false,
                tipRadiusFraction = tipFraction
            )

            // Transient surface-tension micro-droplet in the parted gap right after pinch-off
            if (snapWindow < 0.48f) {
                val beadEnv = sin((snapWindow / 0.48f) * PI.toFloat()).coerceIn(0f, 1f)
                dropletRadiusPx = 2.6f * density * beadEnv
                dropletOffsetXPx = (snapWindow - 0.24f) * 10f * density
            } else {
                dropletRadiusPx = 0f
            }
        }
    }

    private fun buildContinuousHourglassPath(
        out: Path,
        cxLeft: Float,
        cxRight: Float,
        cy: Float,
        rxLeft: Float,
        ryLeft: Float,
        rxRight: Float,
        ryRight: Float,
        waistHalfH: Float,
        pinchT: Float
    ) {
        out.reset()
        val safeCxRight = cxRight.coerceAtLeast(cxLeft + 2f)
        val midX = (cxLeft + safeCxRight) * 0.5f

        // Shoulder attachment angle shifts smoothly from 90 deg (flat capsule top) down to 40 deg as neck thins
        val attachAngle = (PI.toFloat() * 0.5f) - (50f * PI.toFloat() / 180f) * pinchT
        val cosA = cos(attachAngle)
        val sinA = sin(attachAngle)

        val attachLX = cxLeft + rxLeft * cosA
        val attachLYTop = cy - ryLeft * sinA
        val attachLYBottom = cy + ryLeft * sinA

        val attachRX = safeCxRight - rxRight * cosA
        val attachRYTop = cy - ryRight * sinA
        val attachRYBottom = cy + ryRight * sinA

        val safeAttachLX = attachLX.coerceAtMost(midX - 0.5f)
        val safeAttachRX = attachRX.coerceAtLeast(midX + 0.5f)

        val maxAttachHalfH = minOf(ryLeft, ryRight) * sinA
        val safeWaistHalfH = waistHalfH.coerceIn(0.45f, maxAttachHalfH.coerceAtLeast(0.45f))
        val waistTopY = cy - safeWaistHalfH
        val waistBottomY = cy + safeWaistHalfH

        // Start at top pole of Left lobe -> Left semicircle -> Bottom pole
        out.moveTo(cxLeft, cy - ryLeft)
        out.cubicTo(
            cxLeft - rxLeft * KAPPA, cy - ryLeft,
            cxLeft - rxLeft, cy - ryLeft * KAPPA,
            cxLeft - rxLeft, cy
        )
        out.cubicTo(
            cxLeft - rxLeft, cy + ryLeft * KAPPA,
            cxLeft - rxLeft * KAPPA, cy + ryLeft,
            cxLeft, cy + ryLeft
        )

        // Bottom-right shoulder arc of Left lobe when pinched
        if (pinchT > 0.005f) {
            val shoulderCtrl = (ryLeft * (1f - sinA) * 0.65f).coerceAtLeast(1f)
            out.cubicTo(
                cxLeft + rxLeft * cosA * 0.48f, cy + ryLeft,
                safeAttachLX - shoulderCtrl * 0.35f, attachLYBottom + shoulderCtrl * 0.25f,
                safeAttachLX, attachLYBottom
            )
        }

        // Bottom viscoelastic bridge: Left shoulder -> Center waist -> Right shoulder
        val spanLeft = (midX - safeAttachLX).coerceAtLeast(1f)
        val spanRight = (safeAttachRX - midX).coerceAtLeast(1f)

        val tanLeftX = rxLeft * sinA
        val tanLeftY = ryLeft * cosA
        val tanLenL = kotlin.math.sqrt(tanLeftX * tanLeftX + tanLeftY * tanLeftY).coerceAtLeast(1f)
        val dirLX = tanLeftX / tanLenL
        val dirLY = tanLeftY / tanLenL

        val cpLOutX = (safeAttachLX + dirLX * spanLeft * 0.38f).coerceIn(minOf(safeAttachLX, midX), maxOf(safeAttachLX, midX))
        val cpLOutY = (attachLYBottom - dirLY * spanLeft * 0.38f).coerceIn(minOf(waistBottomY, attachLYBottom), maxOf(waistBottomY, attachLYBottom))
        out.cubicTo(
            cpLOutX, cpLOutY,
            midX - spanLeft * 0.44f, waistBottomY,
            midX, waistBottomY
        )

        val tanRightX = rxRight * sinA
        val tanRightY = ryRight * cosA
        val tanLenR = kotlin.math.sqrt(tanRightX * tanRightX + tanRightY * tanRightY).coerceAtLeast(1f)
        val dirRX = tanRightX / tanLenR
        val dirRY = tanRightY / tanLenR

        val cpRInX = (safeAttachRX - dirRX * spanRight * 0.38f).coerceIn(minOf(midX, safeAttachRX), maxOf(midX, safeAttachRX))
        val cpRInY = (attachRYBottom - dirRY * spanRight * 0.38f).coerceIn(minOf(waistBottomY, attachRYBottom), maxOf(waistBottomY, attachRYBottom))
        out.cubicTo(
            midX + spanRight * 0.44f, waistBottomY,
            cpRInX, cpRInY,
            safeAttachRX, attachRYBottom
        )

        // Bottom-left shoulder arc to bottom pole of Right lobe
        if (pinchT > 0.005f) {
            val shoulderCtrl = (ryRight * (1f - sinA) * 0.65f).coerceAtLeast(1f)
            out.cubicTo(
                safeAttachRX + shoulderCtrl * 0.35f, attachRYBottom + shoulderCtrl * 0.25f,
                safeCxRight - rxRight * cosA * 0.48f, cy + ryRight,
                safeCxRight, cy + ryRight
            )
        }

        // Right semicircle: Bottom pole -> Right pole -> Top pole
        out.cubicTo(
            safeCxRight + rxRight * KAPPA, cy + ryRight,
            safeCxRight + rxRight, cy + ryRight * KAPPA,
            safeCxRight + rxRight, cy
        )
        out.cubicTo(
            safeCxRight + rxRight, cy - ryRight * KAPPA,
            safeCxRight + rxRight * KAPPA, cy - ryRight,
            safeCxRight, cy - ryRight
        )

        // Top-left shoulder of Right lobe
        if (pinchT > 0.005f) {
            val shoulderCtrl = (ryRight * (1f - sinA) * 0.65f).coerceAtLeast(1f)
            out.cubicTo(
                safeCxRight - rxRight * cosA * 0.48f, cy - ryRight,
                safeAttachRX + shoulderCtrl * 0.35f, attachRYTop - shoulderCtrl * 0.25f,
                safeAttachRX, attachRYTop
            )
        }

        // Top viscoelastic bridge: Right shoulder -> Center waist -> Left shoulder
        val cpRTopOutX = (safeAttachRX - dirRX * spanRight * 0.38f).coerceIn(minOf(midX, safeAttachRX), maxOf(midX, safeAttachRX))
        val cpRTopOutY = (attachRYTop + dirRY * spanRight * 0.38f).coerceIn(minOf(attachRYTop, waistTopY), maxOf(attachRYTop, waistTopY))
        out.cubicTo(
            cpRTopOutX, cpRTopOutY,
            midX + spanRight * 0.44f, waistTopY,
            midX, waistTopY
        )

        val cpLTopInX = (safeAttachLX + dirLX * spanLeft * 0.38f).coerceIn(minOf(safeAttachLX, midX), maxOf(safeAttachLX, midX))
        val cpLTopInY = (attachLYTop + dirLY * spanLeft * 0.38f).coerceIn(minOf(attachLYTop, waistTopY), maxOf(attachLYTop, waistTopY))
        out.cubicTo(
            midX - spanLeft * 0.44f, waistTopY,
            cpLTopInX, cpLTopInY,
            safeAttachLX, attachLYTop
        )

        // Return smoothly to Left top pole
        if (pinchT > 0.005f) {
            val shoulderCtrl = (ryLeft * (1f - sinA) * 0.65f).coerceAtLeast(1f)
            out.cubicTo(
                safeAttachLX - shoulderCtrl * 0.35f, attachLYTop - shoulderCtrl * 0.25f,
                cxLeft + rxLeft * cosA * 0.48f, cy - ryLeft,
                cxLeft, cy - ryLeft
            )
        }

        out.close()
    }

    /**
     * Draws an exact Kappa Bezier ellipse/circle when [noseLengthPx] == 0,
     * smoothly morphing into an elastic teardrop with a facing liquid beak when [noseLengthPx] > 0.
     */
    private fun buildTeardropOrbPath(
        out: Path,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        noseLengthPx: Float,
        pointingRight: Boolean,
        tipRadiusFraction: Float
    ) {
        out.reset()
        if (noseLengthPx <= 0.05f && tipRadiusFraction >= 0.995f) {
            out.addOval(androidx.compose.ui.geometry.Rect(cx - rx, cy - ry, cx + rx, cy + ry))
            return
        }
        val tipKappa = KAPPA * tipRadiusFraction.coerceIn(0.18f, 1f)

        if (pointingRight) {
            val tipX = cx + rx + noseLengthPx
            // Top pole -> Left -> Bottom pole (perfect round back side)
            out.moveTo(cx, cy - ry)
            out.cubicTo(
                cx - rx * KAPPA, cy - ry,
                cx - rx, cy - ry * KAPPA,
                cx - rx, cy
            )
            out.cubicTo(
                cx - rx, cy + ry * KAPPA,
                cx - rx * KAPPA, cy + ry,
                cx, cy + ry
            )
            // Bottom pole -> Right teardrop tip -> Top pole
            out.cubicTo(
                cx + (rx + noseLengthPx * 0.45f) * KAPPA, cy + ry,
                tipX, cy + ry * tipKappa,
                tipX, cy
            )
            out.cubicTo(
                tipX, cy - ry * tipKappa,
                cx + (rx + noseLengthPx * 0.45f) * KAPPA, cy - ry,
                cx, cy - ry
            )
        } else {
            val tipX = cx - rx - noseLengthPx
            // Top pole -> Left teardrop tip -> Bottom pole
            out.moveTo(cx, cy - ry)
            out.cubicTo(
                cx - (rx + noseLengthPx * 0.45f) * KAPPA, cy - ry,
                tipX, cy - ry * tipKappa,
                tipX, cy
            )
            out.cubicTo(
                tipX, cy + ry * tipKappa,
                cx - (rx + noseLengthPx * 0.45f) * KAPPA, cy + ry,
                cx, cy + ry
            )
            // Bottom pole -> Right -> Top pole (perfect round back side)
            out.cubicTo(
                cx + rx * KAPPA, cy + ry,
                cx + rx, cy + ry * KAPPA,
                cx + rx, cy
            )
            out.cubicTo(
                cx + rx, cy - ry * KAPPA,
                cx + rx * KAPPA, cy - ry,
                cx, cy - ry
            )
        }
        out.close()
    }
}
