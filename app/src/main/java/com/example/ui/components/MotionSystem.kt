package com.example.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Shared Motion System delivering Material 3 Emphasized easing curves,
 * Shared Axis X tab page transitions, Shared Axis depth push/pop transitions,
 * and smooth eased staggered section reveals.
 */
object ParkyMotion {
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
}

fun sharedAxisXTransitionSpec(
    forward: Boolean,
    reducedMotion: Boolean = false
): ContentTransform {
    if (reducedMotion) {
        return ContentTransform(
            targetContentEnter = fadeIn(animationSpec = tween(durationMillis = 150)),
            initialContentExit = fadeOut(animationSpec = tween(durationMillis = 120)),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    val dir = if (forward) 1 else -1
    val enterTransition = fadeIn(
        animationSpec = tween(
            durationMillis = 270,
            delayMillis = 45,
            easing = ParkyMotion.EmphasizedDecelerateEasing
        )
    ) + slideInHorizontally(
        animationSpec = tween(
            durationMillis = 340,
            easing = ParkyMotion.EmphasizedDecelerateEasing
        ),
        initialOffsetX = { fullWidth -> (fullWidth * 0.14f * dir).roundToInt() }
    ) + scaleIn(
        animationSpec = tween(
            durationMillis = 340,
            easing = ParkyMotion.EmphasizedDecelerateEasing
        ),
        initialScale = 0.968f
    )

    val exitTransition = fadeOut(
        animationSpec = tween(
            durationMillis = 160,
            easing = ParkyMotion.EmphasizedAccelerateEasing
        )
    ) + slideOutHorizontally(
        animationSpec = tween(
            durationMillis = 240,
            easing = ParkyMotion.EmphasizedAccelerateEasing
        ),
        targetOffsetX = { fullWidth -> (-fullWidth * 0.10f * dir).roundToInt() }
    ) + scaleOut(
        animationSpec = tween(
            durationMillis = 240,
            easing = ParkyMotion.EmphasizedAccelerateEasing
        ),
        targetScale = 0.976f
    )

    return ContentTransform(
        targetContentEnter = enterTransition,
        initialContentExit = exitTransition,
        targetContentZIndex = 1f,
        sizeTransform = SizeTransform(clip = false)
    )
}

fun sharedAxisDetailTransitionSpec(
    isPushingDetail: Boolean,
    reducedMotion: Boolean = false
): ContentTransform {
    if (reducedMotion) {
        return ContentTransform(
            targetContentEnter = fadeIn(animationSpec = tween(durationMillis = 150)),
            initialContentExit = fadeOut(animationSpec = tween(durationMillis = 120)),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    val dir = if (isPushingDetail) 1 else -1
    val enterTransition = fadeIn(
        animationSpec = tween(
            durationMillis = 280,
            delayMillis = 30,
            easing = ParkyMotion.EmphasizedDecelerateEasing
        )
    ) + slideInHorizontally(
        animationSpec = tween(
            durationMillis = 360,
            easing = ParkyMotion.EmphasizedDecelerateEasing
        ),
        initialOffsetX = { fullWidth -> (fullWidth * 0.10f * dir).roundToInt() }
    ) + scaleIn(
        animationSpec = tween(
            durationMillis = 360,
            easing = ParkyMotion.EmphasizedDecelerateEasing
        ),
        initialScale = if (isPushingDetail) 0.955f else 1.025f
    )

    val exitTransition = fadeOut(
        animationSpec = tween(
            durationMillis = 175,
            easing = ParkyMotion.EmphasizedAccelerateEasing
        )
    ) + slideOutHorizontally(
        animationSpec = tween(
            durationMillis = 250,
            easing = ParkyMotion.EmphasizedAccelerateEasing
        ),
        targetOffsetX = { fullWidth -> (-fullWidth * 0.08f * dir).roundToInt() }
    ) + scaleOut(
        animationSpec = tween(
            durationMillis = 250,
            easing = ParkyMotion.EmphasizedAccelerateEasing
        ),
        targetScale = if (isPushingDetail) 0.97f else 0.955f
    )

    return ContentTransform(
        targetContentEnter = enterTransition,
        initialContentExit = exitTransition,
        targetContentZIndex = if (isPushingDetail) 2f else 1f,
        sizeTransform = SizeTransform(clip = false)
    )
}

/**
 * Smooth ease-out staggered reveal for tab sections, cards, and initial visible list rows.
 * Plays smoothly whenever [triggerKey] changes (e.g. tab visit or sub-category switch).
 */
@Composable
fun SmoothTabStaggerEntrance(
    index: Int,
    triggerKey: Any? = null,
    reducedMotion: Boolean = false,
    maxStaggeredItems: Int = 9,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (reducedMotion || index > maxStaggeredItems) {
        Box(modifier = modifier) {
            content()
        }
        return
    }

    val density = LocalDensity.current
    val initialShiftPx = remember(density) { with(density) { 18.dp.toPx() } }
    val progress = remember(triggerKey) { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        val delayMs = (index * 32L).coerceAtMost(280L)
        if (delayMs > 0L) delay(delayMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 340,
                easing = ParkyMotion.EmphasizedDecelerateEasing
            )
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            val t = progress.value.coerceIn(0f, 1f)
            alpha = t
            translationY = (1f - t) * initialShiftPx
            val scale = 0.972f + 0.028f * t
            scaleX = scale
            scaleY = scale
        }
    ) {
        content()
    }
}
