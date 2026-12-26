package com.example.ui.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Scroll-driven controller with hysteresis, direction-reversal support, and fling commitment
 * for the Apple Music-inspired adaptive floating mini-player & metaball bottom navigation dock.
 *
 * Units are density-normalized dp so transition behavior is identical across compact and high-DPI screens.
 * - collapseProgress = 0f -> Expanded (Mini-player above full BottomCapsuleNav)
 * - collapseProgress = 1f -> Collapsed (Home orb | Compact Mini-player | Search orb)
 */
class AdaptiveDockScrollController {

    companion object {
        const val SCROLL_RANGE_DP = 132f
        const val HYSTERESIS_DEADZONE_DP = 10f
        const val SNAP_COLLAPSE_THRESHOLD = 0.42f
        const val SNAP_EXPAND_THRESHOLD = 0.58f
        const val FLING_VELOCITY_THRESHOLD_DP_PER_SEC = 360f
    }

    private val _collapseProgress = MutableStateFlow(0f)
    val collapseProgress: StateFlow<Float> = _collapseProgress.asStateFlow()

    private val _isActivelyScrubbing = MutableStateFlow(false)
    val isActivelyScrubbing: StateFlow<Boolean> = _isActivelyScrubbing.asStateFlow()

    private var settledTarget: Float = 0f
    private var deadzoneAccumDp: Float = 0f

    /**
     * Feed vertical scroll delta in dp where:
     * - positive deltaDownDp = user scrolling DOWN list (moving content upward) -> collapses toward 1f
     * - negative deltaDownDp = user scrolling UP list (moving content downward) -> expands toward 0f
     */
    fun onScrollDeltaDp(
        deltaDownDp: Float,
        canCollapse: Boolean,
        isUserInput: Boolean = true
    ) {
        if (!canCollapse) {
            resetExpanded()
            return
        }
        if (abs(deltaDownDp) < 0.05f) return

        val cur = _collapseProgress.value

        // If settled at either endpoint (0f or 1f), require breaking past hysteresis deadzone
        // with active user touch before scrubbing to prevent flickering on small tremors or fling coasting.
        if (!_isActivelyScrubbing.value) {
            if (!isUserInput) return
            if (settledTarget == 0f) {
                if (deltaDownDp > 0f) {
                    deadzoneAccumDp += deltaDownDp
                    if (deadzoneAccumDp < HYSTERESIS_DEADZONE_DP) return
                    val effectiveDelta = deadzoneAccumDp - HYSTERESIS_DEADZONE_DP
                    deadzoneAccumDp = 0f
                    _isActivelyScrubbing.value = true
                    _collapseProgress.value = (cur + effectiveDelta / SCROLL_RANGE_DP).coerceIn(0f, 1f)
                } else {
                    deadzoneAccumDp = 0f
                }
            } else {
                // settledTarget == 1f
                if (deltaDownDp < 0f) {
                    deadzoneAccumDp += -deltaDownDp
                    if (deadzoneAccumDp < HYSTERESIS_DEADZONE_DP) return
                    val effectiveDelta = deadzoneAccumDp - HYSTERESIS_DEADZONE_DP
                    deadzoneAccumDp = 0f
                    _isActivelyScrubbing.value = true
                    _collapseProgress.value = (cur - effectiveDelta / SCROLL_RANGE_DP).coerceIn(0f, 1f)
                } else {
                    deadzoneAccumDp = 0f
                }
            }
            return
        }

        // Actively scrubbing: allow immediate 1:1 progression and instant smooth direction reversal
        val next = (cur + deltaDownDp / SCROLL_RANGE_DP).coerceIn(0f, 1f)
        _collapseProgress.value = next
    }

    /**
     * Handle user fling / finger release with directional hysteresis.
     * - positive velocityDownDpPerSec = fast scroll DOWN -> commit to 1f
     * - negative velocityDownDpPerSec = fast scroll UP -> commit to 0f
     */
    fun onReleaseOrFlingDp(velocityDownDpPerSec: Float, canCollapse: Boolean) {
        if (!canCollapse) {
            resetExpanded()
            return
        }

        val wasScrubbing = _isActivelyScrubbing.value
        _isActivelyScrubbing.value = false
        deadzoneAccumDp = 0f

        val cur = _collapseProgress.value
        val target = when {
            velocityDownDpPerSec >= FLING_VELOCITY_THRESHOLD_DP_PER_SEC -> 1f
            velocityDownDpPerSec <= -FLING_VELOCITY_THRESHOLD_DP_PER_SEC -> 0f
            !wasScrubbing -> settledTarget
            settledTarget == 0f -> if (cur >= SNAP_COLLAPSE_THRESHOLD) 1f else 0f
            else -> if (cur <= SNAP_EXPAND_THRESHOLD) 0f else 1f
        }

        settledTarget = target
        _collapseProgress.value = target
    }

    fun snapExpanded() {
        settledTarget = 0f
        deadzoneAccumDp = 0f
        _isActivelyScrubbing.value = false
        _collapseProgress.value = 0f
    }

    fun resetExpanded() {
        snapExpanded()
    }
}
