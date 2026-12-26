package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.data.model.TrackEntity
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ExtractedColors
import com.example.ui.theme.MaterialYouColorExtractor

private val TrackRowPillShape = RoundedCornerShape(32.dp)
private val CircularArtworkRowPadding = PaddingValues(start = 0.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
private val StandardArtworkRowPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)

internal fun resolveTrackRowTitleColor(
    isActive: Boolean,
    cachedColors: ExtractedColors?,
    fallbackAccent: Color
): Color {
    if (!isActive) return Color(0xFFF8FAFC)
    val raw = cachedColors?.primary ?: fallbackAccent
    val lum = ColorUtils.calculateLuminance(raw.toArgb())
    if (lum >= 0.16) return raw
    val lightCandidate = cachedColors?.lightAccent
    if (lightCandidate != null && ColorUtils.calculateLuminance(lightCandidate.toArgb()) >= 0.16) {
        return lightCandidate
    }
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(raw.toArgb(), hsl)
    hsl[2] = hsl[2].coerceAtLeast(0.66f)
    return Color(ColorUtils.HSLToColor(hsl))
}

internal fun resolveTrackRowSubtitleColor(isActive: Boolean): Color =
    if (isActive) Color(0xFFCBD5E1) else Color(0xFF94A3B8)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackItemRow(
    track: TrackEntity,
    isActive: Boolean,
    isPlaying: Boolean,
    selectMode: Boolean,
    isSelected: Boolean,
    onTrackClick: () -> Unit,
    onTrackLongClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCircularArtwork: Boolean = false,
    isHighlighted: Boolean = false,
    contentPadding: PaddingValues = if (isCircularArtwork) CircularArtworkRowPadding else StandardArtworkRowPadding
) {
    val targetBgColor = when {
        isHighlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        selectMode && isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        else -> Color.Transparent
    }

    val backgroundColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = tween(durationMillis = 350),
        label = "rowBg"
    )

    val rowBorderModifier = if (isHighlighted) {
        Modifier.border(
            width = 1.2.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            shape = TrackRowPillShape
        )
    } else if (isActive) {
        Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            shape = TrackRowPillShape
        )
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(TrackRowPillShape)
            .then(rowBorderModifier)
            .background(backgroundColor)
            .combinedClickable(
                onClick = onTrackClick,
                onLongClick = onTrackLongClick
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectMode) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
        }

        ArtworkImage(
            artworkPath = track.artworkPath,
            fallbackFilePath = track.filePath,
            fallbackContentUri = track.contentUri,
            size = 50.dp,
            cornerRadius = if (isCircularArtwork) 25.dp else 14.dp
        )

        Spacer(modifier = Modifier.width(14.dp))

        val cachedColors = if (isActive) {
            MaterialYouColorExtractor.getCached(
                track.title,
                track.artworkPath,
                track.filePath ?: track.contentUri
            )
        } else {
            null
        }
        val trackMatchedPrimary = resolveTrackRowTitleColor(
            isActive = isActive,
            cachedColors = cachedColors,
            fallbackAccent = MaterialTheme.colorScheme.primary
        )
        val animatedTitleColor by animateColorAsState(
            targetValue = trackMatchedPrimary,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "trackTitleColorAnim"
        )
        val animatedSubtitleColor by animateColorAsState(
            targetValue = resolveTrackRowSubtitleColor(isActive = isActive),
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            label = "trackSubtitleColorAnim"
        )

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = track.title,
                fontSize = 17.5.sp,
                lineHeight = 21.sp,
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.1).sp,
                color = animatedTitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val subtitleText = remember(track.artist, track.album) {
                "${track.artist} \u2022 ${track.album}"
            }
            Text(
                text = subtitleText,
                fontSize = 14.5.sp,
                lineHeight = 18.sp,
                fontFamily = AppFontFamily,
                letterSpacing = 0.sp,
                color = animatedSubtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (isActive) {
            MiniWaveformVisualizer(
                isPlaying = isPlaying,
                color = animatedTitleColor,
                height = 14.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        val durationFormatted = remember(track.durationMs) { formatMsToTime(track.durationMs) }
        Text(
            text = durationFormatted,
            fontSize = 13.5.sp,
            fontFamily = AppFontFamily,
            color = Color(0xFF94A3B8).copy(alpha = 0.78f)
        )

        if (!selectMode) {
            IconButton(
                onClick = onMenuClick
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

fun formatMsToTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = (ms / 1000L).toInt()
    val min = totalSec / 60
    val sec = totalSec % 60
    return if (sec < 10) "$min:0$sec" else "$min:$sec"
}
