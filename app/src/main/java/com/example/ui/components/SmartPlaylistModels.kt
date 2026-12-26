package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.example.data.model.TrackEntity
import com.example.ui.theme.AppFontFamily
import kotlin.math.absoluteValue

const val SMART_TOP_TRACKS_ID = "smart_top_tracks"
const val SMART_UNPLAYED_ID = "smart_unplayed"
const val SMART_RECENTLY_ADDED_ID = "smart_recently_added"

@Immutable
data class SmartPlaylistDef(
    val id: String,
    val title: String,
    val eyebrow: String,
    val emptyTitle: String,
    val emptySubtitle: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val lightAccent: Color,
    val icon: ImageVector
)

val SmartAutoPlaylists: List<SmartPlaylistDef> = listOf(
    SmartPlaylistDef(
        id = SMART_TOP_TRACKS_ID,
        title = "Top Tracks",
        eyebrow = "SMART AUTO-PLAYLIST",
        emptyTitle = "No top tracks yet",
        emptySubtitle = "Play a few songs and your most-listened favorites will appear here automatically.",
        primaryColor = Color(0xFFE11D48),
        secondaryColor = Color(0xFF4C0519),
        lightAccent = Color(0xFFFDA4AF),
        icon = Icons.Rounded.TrendingUp
    ),
    SmartPlaylistDef(
        id = SMART_UNPLAYED_ID,
        title = "Unplayed",
        eyebrow = "REDISCOVER LIBRARY",
        emptyTitle = "Everything played",
        emptySubtitle = "You've listened to every song in your library. Newly added tracks will show up here.",
        primaryColor = Color(0xFFDC2626),
        secondaryColor = Color(0xFF450A0A),
        lightAccent = Color(0xFFFCA5A5),
        icon = Icons.Rounded.AutoAwesome
    ),
    SmartPlaylistDef(
        id = SMART_RECENTLY_ADDED_ID,
        title = "Recently Added",
        eyebrow = "FRESH IMPORTS",
        emptyTitle = "Library is empty",
        emptySubtitle = "Import or scan audio files to see your newest additions here.",
        primaryColor = Color(0xFFBE123C),
        secondaryColor = Color(0xFF3B0718),
        lightAccent = Color(0xFFFB7185),
        icon = Icons.Rounded.Schedule
    )
)

fun isSmartPlaylistId(playlistId: String): Boolean =
    playlistId == SMART_TOP_TRACKS_ID ||
        playlistId == SMART_UNPLAYED_ID ||
        playlistId == SMART_RECENTLY_ADDED_ID

fun getSmartPlaylistDef(playlistId: String): SmartPlaylistDef? =
    SmartAutoPlaylists.find { it.id == playlistId }

fun resolveSmartPlaylistTracks(
    playlistId: String,
    tracks: List<TrackEntity>
): List<TrackEntity> = when (playlistId) {
    SMART_TOP_TRACKS_ID -> tracks
        .filter { it.playCount > 0 }
        .sortedWith(compareByDescending<TrackEntity> { it.playCount }.thenByDescending { it.lastPlayedAt ?: 0L })
        .take(50)
    SMART_UNPLAYED_ID -> tracks
        .filter { it.playCount == 0 }
        .sortedByDescending { it.addedAt }
    SMART_RECENTLY_ADDED_ID -> tracks
        .sortedByDescending { it.addedAt }
        .take(50)
    else -> emptyList()
}

const val GENRE_CHIP_ALL = "All"

/**
 * Extracts only real genre filter chips from library metadata ordered by track count.
 * "All" and "Favorites" chips are intentionally omitted from the top of the Song Library.
 */
fun extractAvailableGenreChips(tracks: List<TrackEntity>): List<String> {
    if (tracks.isEmpty()) return emptyList()
    return tracks
        .mapNotNull { it.genre?.trim()?.takeIf { g -> g.isNotEmpty() && !g.equals("unknown", ignoreCase = true) } }
        .groupingBy { it.lowercase() }
        .fold(initialValue = "" to 0) { acc, raw ->
            val label = acc.first.ifEmpty { raw }
            label to (acc.second + 1)
        }
        .values
        .sortedByDescending { it.second }
        .take(10)
        .map { it.first }
}

fun filterTracksByGenreChip(
    tracks: List<TrackEntity>,
    chip: String
): List<TrackEntity> = when (chip) {
    GENRE_CHIP_ALL -> tracks
    else -> tracks.filter { it.genre?.trim()?.equals(chip, ignoreCase = true) == true }
}

/**
 * Interactive stacked carousel of Smart Mix cards with a rich reddish curved-gradient palette,
 * subtle fan-stack depth, glowing specular curves, and quick play actions.
 */
@Composable
fun SmartAutoPlaylistsRow(
    tracks: List<TrackEntity>,
    onOpenSmartPlaylist: (String) -> Unit,
    onPlaySmartPlaylist: (List<TrackEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    val resolvedMap = remember(tracks) {
        SmartAutoPlaylists.associate { def ->
            def.id to resolveSmartPlaylistTracks(def.id, tracks)
        }
    }
    val pagerState = rememberPagerState(pageCount = { SmartAutoPlaylists.size })

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Smart Mixes",
                fontFamily = AppFontFamily,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.94f)
            )
            Text(
                text = "${pagerState.currentPage + 1} / ${SmartAutoPlaylists.size}",
                fontFamily = AppFontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFFB7185).copy(alpha = 0.90f)
            )
        }

        // Stacked deck container with reddish curve depth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .testTag("smart_playlists_row"),
            contentAlignment = Alignment.Center
        ) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 18.dp),
                pageSpacing = (-28).dp,
                beyondViewportPageCount = 2,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val def = SmartAutoPlaylists[page]
                val list = resolvedMap[def.id].orEmpty()
                val lead = list.firstOrNull { !it.artworkPath.isNullOrBlank() || !it.contentUri.isNullOrBlank() }
                val countLabel = if (list.size == 1) "1 song" else "${list.size} songs"

                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                val absOffset = pageOffset.absoluteValue.coerceIn(0f, 2f)
                val cardScale = lerp(1f, 0.87f, absOffset.coerceIn(0f, 1f))
                val cardAlpha = lerp(1f, 0.62f, absOffset.coerceIn(0f, 1f))
                val cardRotation = (-pageOffset * 3.8f).coerceIn(-7f, 7f)
                val cardTranslationY = absOffset * 18f

                // Distinct reddish curve tones across the 3 stacked cards
                val curveColors = remember(page) {
                    when (page) {
                        0 -> listOf(Color(0xFFEF4444), Color(0xFFB91C1C), Color(0xFF450A0A), Color(0xFF1A0508))
                        1 -> listOf(Color(0xFFE11D48), Color(0xFF9F1239), Color(0xFF4C0519), Color(0xFF18040A))
                        else -> listOf(Color(0xFFF43F5E), Color(0xFFBE123C), Color(0xFF3F0718), Color(0xFF170409))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                        .zIndex(10f - absOffset)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                            alpha = cardAlpha
                            rotationZ = cardRotation
                            translationY = cardTranslationY
                        }
                        .shadow(
                            elevation = if (absOffset < 0.2f) 18.dp else 8.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = curveColors[0],
                            spotColor = curveColors[1]
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(curveColors[1], curveColors[2], curveColors[3])
                            )
                        )
                        .clickable { onOpenSmartPlaylist(def.id) }
                        .testTag("smart_playlist_card_${def.id}")
                ) {
                    // Sweeping reddish curved ribbons for stacked visual depth
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        val upperCurve = Path().apply {
                            moveTo(0f, h * 0.58f)
                            cubicTo(w * 0.28f, h * 0.14f, w * 0.68f, h * 0.88f, w, h * 0.24f)
                            lineTo(w, 0f)
                            lineTo(0f, 0f)
                            close()
                        }
                        drawPath(
                            path = upperCurve,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    curveColors[0].copy(alpha = 0.42f),
                                    curveColors[1].copy(alpha = 0.16f)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(w, h)
                            )
                        )

                        val lowerArc = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, h * 0.78f)
                            cubicTo(w * 0.35f, h * 0.42f, w * 0.66f, h * 1.05f, w, h * 0.52f)
                            lineTo(w, h)
                            close()
                        }
                        drawPath(
                            path = lowerArc,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFFFB7185).copy(alpha = 0.24f),
                                    curveColors[0].copy(alpha = 0.34f),
                                    Color.Transparent
                                )
                            )
                        )

                        // Luminous radial crest in top-right corner
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFDA4AF).copy(alpha = 0.34f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.86f, h * 0.16f),
                                radius = w * 0.45f
                            ),
                            center = Offset(w * 0.86f, h * 0.16f),
                            radius = w * 0.45f
                        )
                    }

                    // Crisp curved border highlight
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFECDD3).copy(alpha = 0.52f),
                                        curveColors[0].copy(alpha = 0.28f),
                                        Color.White.copy(alpha = 0.08f)
                                    )
                                ),
                                shape = RoundedCornerShape(26.dp)
                            )
                    )

                    // Foreground content
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black, spotColor = Color.Black)
                                .clip(RoundedCornerShape(18.dp))
                                .background(curveColors[2].copy(alpha = 0.9f))
                                .border(0.9.dp, Color(0xFFFECDD3).copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (lead != null) {
                                ArtworkImage(
                                    artworkPath = lead.artworkPath,
                                    fallbackFilePath = lead.filePath,
                                    fallbackContentUri = lead.contentUri,
                                    size = 66.dp,
                                    cornerRadius = 18.dp
                                )
                            } else {
                                Icon(
                                    imageVector = def.icon,
                                    contentDescription = def.title,
                                    tint = Color(0xFFFECDD3),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = def.icon,
                                    contentDescription = null,
                                    tint = Color(0xFFFDA4AF),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = def.eyebrow,
                                    fontFamily = AppFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = Color(0xFFFECDD3).copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = def.title,
                                fontFamily = AppFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = countLabel,
                                fontFamily = AppFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1
                            )
                        }

                        if (list.isNotEmpty()) {
                            IconButton(
                                onClick = { onPlaySmartPlaylist(list) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("smart_playlist_play_${def.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f))
                                        .border(0.9.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play ${def.title}",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sleek reddish pill pagination dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(SmartAutoPlaylists.size) { index ->
                val active = pagerState.currentPage == index
                val dotWidth by animateDpAsState(
                    targetValue = if (active) 20.dp else 6.dp,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    label = "smartDotWidth"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (active) Color(0xFFFB7185) else Color.White.copy(alpha = 0.24f),
                    animationSpec = tween(220),
                    label = "smartDotColor"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(6.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

@Composable
fun LibraryGenreChipRow(
    chips: List<String>,
    selectedChip: String,
    accentColor: Color,
    lightAccent: Color,
    onSelectChip: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (chips.isEmpty()) return

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("library_genre_chip_row")
    ) {
        items(chips, key = { it }, contentType = { "genre_chip" }) { chip ->
            val selected = chip == selectedChip
            val bgColor by animateColorAsState(
                targetValue = if (selected) accentColor.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.07f),
                animationSpec = tween(200),
                label = "genreChipBg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) lightAccent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                animationSpec = tween(200),
                label = "genreChipBorder"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                animationSpec = tween(200),
                label = "genreChipText"
            )

            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clickable {
                        onSelectChip(if (selected) GENRE_CHIP_ALL else chip)
                    }
                    .padding(vertical = 6.dp)
                    .testTag("genre_chip_${chip.lowercase().replace(' ', '_')}"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(bgColor)
                        .border(0.8.dp, borderColor, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = chip,
                        fontFamily = AppFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
