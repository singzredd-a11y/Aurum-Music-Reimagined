package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Lightweight, GPU-friendly shimmer brush used by skeleton loaders before initial
 * library content resolves. Uses a single infinite transition per loader block with
 * zero artificial delays so real content replaces it on the very first loaded frame.
 */
@Composable
fun rememberSkeletonShimmerBrush(reducedMotion: Boolean = false): Brush {
    if (reducedMotion) {
        return Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    }

    val transition = rememberInfiniteTransition(label = "skeletonShimmer")
    val translateX by transition.animateFloat(
        initialValue = -320f,
        targetValue = 980f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeletonShimmerX"
    )

    return Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.055f),
            Color.White.copy(alpha = 0.145f),
            Color.White.copy(alpha = 0.055f)
        ),
        start = Offset(translateX, 0f),
        end = Offset(translateX + 360f, 180f)
    )
}

/**
 * Home tab skeleton layout mirroring the Recently Added carousel, Jump Back In shelf,
 * and Made For You track rows so the transition to real tracks has zero layout jump.
 */
@Composable
fun HomeSkeletonLoader(
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shimmer = rememberSkeletonShimmerBrush(reducedMotion)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Recently Added hero carousel skeleton
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(shimmer)
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Shelf heading skeleton ("Jump back in")
        Box(
            modifier = Modifier
                .width(156.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(shimmer)
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Horizontal shelf cards skeleton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(shimmer)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmer)
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmer)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // "Made for you" heading skeleton
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(148.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(shimmer)
            )
            Box(
                modifier = Modifier
                    .width(62.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmer)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(4) {
                TrackRowSkeletonPlaceholder(shimmer = shimmer)
            }
        }
    }
}

/**
 * Song row skeleton matching [TrackItemRow] with rounded-square thumbnail geometry.
 */
@Composable
fun TrackRowSkeletonPlaceholder(
    shimmer: Brush,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(shimmer)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(16.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmer)
            )
            Spacer(modifier = Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.46f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmer)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmer)
        )
    }
}
