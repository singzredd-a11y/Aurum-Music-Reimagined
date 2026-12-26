package com.example.ui.components.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity
import com.example.data.model.trackIds
import com.example.ui.glass.LocalLiquidGlassEnabled
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ExtractedColors

@Composable
internal fun ModernFavoritesSpotlightCard(
    favorites: List<TrackEntity>,
    onOpenFavorites: () -> Unit,
    onPlayFavorites: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
    val rosePrimary = Color(0xFFE11D48)
    val roseLight = Color(0xFFFB7185)
    val totalDurationMs = remember(favorites) { favorites.sumOf { it.durationMs.coerceAtLeast(0L) } }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f),
        label = "favSpotlightScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = if (isLiquidGlassEnabled) {
                        listOf(
                            rosePrimary.copy(alpha = 0.24f),
                            Color(0xFF1A1019).copy(alpha = 0.84f),
                            Color(0xFF12151E).copy(alpha = 0.82f)
                        )
                    } else {
                        listOf(
                            Color(0xFF2B111C),
                            Color(0xFF1B1219),
                            Color(0xFF141722)
                        )
                    }
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        roseLight.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .testTag("playlists_favorites_card")
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = roseLight.copy(alpha = 0.24f)),
                onClick = onOpenFavorites
            )
            .padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(64.dp)) {
            PlaylistCoverArtwork(
                tracks = favorites,
                isFavorites = true,
                accentColor = rosePrimary,
                lightAccent = roseLight,
                size = 64.dp,
                cornerRadius = 18.dp
            )
            if (favorites.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(rosePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "COLLECTION",
                fontFamily = AppFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = roseLight.copy(alpha = 0.90f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Favorites",
                fontFamily = AppFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val subtitle = if (favorites.isEmpty()) {
                "Tap heart on songs you love"
            } else {
                val word = if (favorites.size == 1) "song" else "songs"
                "${favorites.size} $word  \u2022  ${formatPlaylistTotalDuration(totalDurationMs)}"
            }
            Text(
                text = subtitle,
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontFamily = AppFontFamily,
                fontSize = 12.5.sp,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (favorites.isNotEmpty()) {
            IconButton(
                onClick = onPlayFavorites,
                modifier = Modifier.testTag("playlists_favorites_play_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(rosePrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play Favorites",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        } else {
            IconButton(onClick = onOpenFavorites) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open Favorites",
                    tint = Color.White.copy(alpha = 0.55f)
                )
            }
        }
    }
}

@Composable
internal fun ModernPlaylistsSectionHeader(
    playlistCount: Int,
    accentColor: Color,
    lightAccent: Color,
    onCreateNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentContent = remember(accentColor) {
        if (ColorUtils.calculateLuminance(accentColor.toArgb()) > 0.52) Color(0xFF111318) else Color.White
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Your Playlists",
                fontFamily = AppFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$playlistCount",
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontFamily = AppFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = lightAccent
                )
            }
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(accentColor)
                .testTag("playlists_new_button")
                .clickable(role = Role.Button, onClick = onCreateNew)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create New Playlist",
                    tint = accentContent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "New",
                    fontFamily = AppFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentContent
                )
            }
        }
    }
}

@Composable
internal fun ModernEmptyPlaylistsCard(
    accentColor: Color,
    lightAccent: Color,
    onCreateNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentContent = remember(accentColor) {
        if (ColorUtils.calculateLuminance(accentColor.toArgb()) > 0.52) Color(0xFF111318) else Color.White
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(0.8.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .testTag("playlists_empty_card"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.QueueMusic,
                contentDescription = null,
                tint = lightAccent,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Curate your first mix",
            fontFamily = AppFontFamily,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Group tracks by mood, genre, or workout with artwork collages built automatically.",
            fontFamily = AppFontFamily,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.58f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = onCreateNew,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = accentContent
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Create Playlist", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun ModernPlaylistGridCard(
    playlist: PlaylistEntity,
    playlistTracks: List<TrackEntity>,
    palette: ExtractedColors,
    onOpenPlaylist: () -> Unit,
    onPlayPlaylist: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalDurationMs = remember(playlistTracks) { playlistTracks.sumOf { it.durationMs.coerceAtLeast(0L) } }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f),
        label = "playlistGridCardScale"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.8.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(22.dp))
            .testTag("playlist_card_${playlist.id}")
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = palette.lightAccent.copy(alpha = 0.22f)),
                onClick = onOpenPlaylist
            )
            .padding(8.dp)
    ) {
        // 1:1 Cover Stage (Collage / Hero / Emblem) + Floating Count & Quick-Play Orb
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .border(0.6.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
        ) {
            PlaylistCoverArtwork(
                tracks = playlistTracks,
                isFavorites = false,
                accentColor = palette.primary,
                lightAccent = palette.lightAccent,
                size = 180.dp,
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxSize()
            )

            // Subtle dark bottom scrim for badge contrast
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.56f))
                        )
                    )
            )

            // Top-left frosted track count pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0C0E14).copy(alpha = 0.72f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                val word = if (playlistTracks.size == 1) "song" else "songs"
                Text(
                    text = "${playlistTracks.size} $word",
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontFamily = AppFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }

            // Bottom-right quick play orb (48.dp touch target)
            if (playlistTracks.isNotEmpty()) {
                IconButton(
                    onClick = onPlayPlaylist,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .testTag("playlist_quick_play_${playlist.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0E1118).copy(alpha = 0.78f))
                            .border(0.9.dp, palette.lightAccent.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${playlist.name}",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Editorial Footer: Title, Duration & Options Menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    fontFamily = AppFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = if (playlistTracks.isEmpty()) "Empty playlist" else formatPlaylistTotalDuration(totalDurationMs),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontFamily = AppFontFamily,
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.58f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("playlist_menu_${playlist.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options for ${playlist.name}",
                    tint = Color.White.copy(alpha = 0.70f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
