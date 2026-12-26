package com.example.ui.components

import android.Manifest
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity
import androidx.compose.ui.platform.testTag
import com.example.ui.glass.LiquidGlassAlertDialog
import com.example.ui.glass.LiquidGlassBackdropState
import com.example.ui.glass.LiquidGlassModalOverlay
import com.example.ui.glass.LiquidGlassMorphAnchor
import com.example.ui.glass.LocalLiquidGlassBackdrop
import com.example.ui.glass.LocalLiquidGlassEnabled
import com.example.ui.glass.LocalLiquidGlassPopupContrast
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ExtractedPalette
import com.example.ui.theme.MaterialYouColorExtractor
import com.example.ui.theme.rememberMaterialYouArtworkColors
import com.liquidglass.LiquidGlassStyle as EngineGlassStyle
import com.liquidglass.LiquidGlassSurface as EngineLiquidGlassSurface
import com.liquidglass.LocalLiquidGlassScene
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackActionsSheet(
    track: TrackEntity,
    playlists: List<PlaylistEntity>,
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onCreateNewPlaylist: (String) -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenArtist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveTags: (TrackEntity) -> Unit,
    onDeleteTrack: () -> Unit,
    palette: ExtractedPalette? = null,
    isCurrentTrack: Boolean = false,
    onPlayNext: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    onOpenSpeedPitch: (() -> Unit)? = null,
    onOpenLyrics: (() -> Unit)? = null,
    currentTheme: String = "aurum",
    onSelectTheme: ((String) -> Unit)? = null,
    onOpenPlayerStyles: (() -> Unit)? = null,
    isPlaying: Boolean = false,
    positionMs: Long = 0L,
    durationMs: Long = 0L,
    onTogglePlayPause: (() -> Unit)? = null,
    onSeek: ((Long) -> Unit)? = null,
    backdropState: LiquidGlassBackdropState? = LocalLiquidGlassBackdrop.current,
    sleepTimerRemainingSec: Int? = null,
    sleepTimerEndOfTrack: Boolean = false,
    onStartSleepTimer: ((Int) -> Unit)? = null,
    onToggleSleepTimerEndOfTrack: ((Boolean) -> Unit)? = null,
    onCancelSleepTimer: (() -> Unit)? = null
) {
    val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
    var showTagEditor by remember { mutableStateOf(false) }
    var showFileInfo by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPlayerStylesDialog by remember { mutableStateOf(false) }
    var showSearchArtistDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    val hasActiveSubDialog = showTagEditor ||
        showFileInfo ||
        showPlaylistPicker ||
        showDeleteConfirm ||
        showPlayerStylesDialog ||
        showSearchArtistDialog ||
        showSleepTimerDialog
    val dismissAllSubDialogsAndSheet: () -> Unit = {
        showTagEditor = false
        showFileInfo = false
        showPlaylistPicker = false
        showDeleteConfirm = false
        showPlayerStylesDialog = false
        showSearchArtistDialog = false
        showSleepTimerDialog = false
        onDismiss()
    }
    val context = androidx.compose.ui.platform.LocalContext.current

    // Dynamic Material You gradient background: Extract colors for the selected track
    val extractedTrackPalette = rememberMaterialYouArtworkColors(
        artworkUrl = track.artworkPath,
        songTitle = track.title,
        fallbackKey = track.filePath ?: track.contentUri
    )

    val rawPrimary = if (isCurrentTrack && palette != null) {
        palette.primaryColor
    } else {
        extractedTrackPalette.primary
    }

    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(rawPrimary.toArgb(), hsl)
    val hue = hsl[0]
    val sat = hsl[1]
    val light = hsl[2]
    val r = (rawPrimary.red * 255).toInt()
    val g = (rawPrimary.green * 255).toInt()
    val b = (rawPrimary.blue * 255).toInt()
    val maxDiff = maxOf(abs(r - g), abs(g - b), abs(r - b))

    val isWhiteOrNearWhite = (light >= 0.70f && sat <= 0.30f) || (light >= 0.82f) || (if (isCurrentTrack && palette != null) palette.isPale else false)
    val isGreyOrCharcoal = (sat <= 0.12f) || (light <= 0.15f && sat <= 0.20f) || (maxDiff <= 24)
    val isNeutralArtwork = isWhiteOrNearWhite || isGreyOrCharcoal || (sat <= 0.12f)

    val topColor = when {
        isNeutralArtwork -> {
            // Refined dark charcoal/slate top for neutral-colored artworks (black, white, and grey)
            Color(0xFF20232A)
        }
        else -> {
            // Matching rich darker green, darker blue, rich pink, dark red, cinnamon, chocolate/mocha or vibrant color gradient
            val richSat = (sat * 1.18f + 0.08f).coerceIn(0.40f, 1.0f)
            val richLight = light.coerceIn(0.16f, 0.52f)
            Color(ColorUtils.HSLToColor(floatArrayOf(hue, richSat, richLight)))
        }
    }
    val bottomColor = if (isNeutralArtwork) Color(0xFF0F1116) else Color.Black

    val animatedTopColor by androidx.compose.animation.animateColorAsState(
        targetValue = topColor,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 450, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "sheetGradTop"
    )
    val animatedBottomColor by androidx.compose.animation.animateColorAsState(
        targetValue = bottomColor,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 450, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "sheetGradBottom"
    )

    val sheetGradient = Brush.verticalGradient(listOf(animatedTopColor, animatedBottomColor))

    val menuContent: @Composable (requestDismiss: () -> Unit) -> Unit = { requestDismiss ->
        val glassContrast = if (isLiquidGlassEnabled) {
            LocalLiquidGlassPopupContrast.current
        } else {
            com.example.ui.glass.LiquidGlassPopupContrast.LightInk
        }
        val headerTitleColor = glassContrast.primaryText
        val headerSubtitleColor = if (glassContrast.isDarkContent) glassContrast.secondaryText else Color.White.copy(alpha = 0.75f)
        val optionTextColor = glassContrast.primaryText
        val optionBgColor = if (isLiquidGlassEnabled) glassContrast.subtleSurface else Color.White.copy(alpha = 0.09f)
        val optionBorderColor = if (isLiquidGlassEnabled) glassContrast.subtleBorder else null
        val handleBarColor = if (isLiquidGlassEnabled) glassContrast.handleBar else Color.White.copy(alpha = 0.30f)

        CompositionLocalProvider(LocalContentColor provides headerTitleColor) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!isLiquidGlassEnabled) {
                            Modifier
                                .clip(RoundedCornerShape(26.dp))
                                .background(sheetGradient)
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Drag handle pill
                Box(
                    modifier = Modifier
                        .size(width = 38.dp, height = 4.5.dp)
                        .clip(CircleShape)
                        .background(handleBarColor)
                        .align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Header: Circular Artwork Thumbnail (tapping prompts "Search Artist") + Title + Subtitle + Share + Close
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .clickable { showSearchArtistDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        ArtworkImage(
                            artworkPath = track.artworkPath,
                            fallbackFilePath = track.filePath,
                            fallbackContentUri = track.contentUri,
                            size = 54.dp,
                            cornerRadius = 27.dp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                            color = headerTitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val subtitleText = if (track.album.isNotBlank() && track.album != track.title) {
                            "${track.artist.ifBlank { "Unknown Artist" }} \u2014 ${track.album}"
                        } else {
                            "${track.artist.ifBlank { "Unknown Artist" }} \u2014 ${track.title}"
                        }
                        Text(
                            text = subtitleText,
                            fontSize = 13.5.sp,
                            lineHeight = 17.sp,
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.25.sp,
                            color = headerSubtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                if (track.contentUri != null) {
                                    type = "audio/*"
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(track.contentUri))
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Listening to \"${track.title}\" by ${track.artist.ifBlank { "Unknown Artist" }}"
                                    )
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                } else {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Listening to \"${track.title}\" by ${track.artist.ifBlank { "Unknown Artist" }}"
                                    )
                                }
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Track"))
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("track_actions_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Share",
                            tint = headerTitleColor.copy(alpha = 0.86f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = requestDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("track_actions_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = headerTitleColor.copy(alpha = 0.80f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Row 1: Play | Play next
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionGridItem(
                        icon = Icons.Rounded.PlayArrow,
                        label = "Play",
                        tint = optionTextColor,
                        customBg = optionBgColor,
                        borderColor = optionBorderColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("track_actions_play_button"),
                        onClick = {
                            onPlay()
                            onDismiss()
                        }
                    )
                    ActionGridItem(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = "Play next",
                        tint = optionTextColor,
                        customBg = optionBgColor,
                        borderColor = optionBorderColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("track_actions_play_next_button"),
                        onClick = {
                            onPlayNext?.invoke() ?: onPlay()
                            onDismiss()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(9.dp))

                // Row 2: Add to playlist | Open album
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionGridItem(
                        icon = Icons.Rounded.PlaylistAdd,
                        label = "Add to playlist",
                        tint = optionTextColor,
                        customBg = optionBgColor,
                        borderColor = optionBorderColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("track_actions_add_playlist_button"),
                        onClick = { showPlaylistPicker = true }
                    )
                    ActionGridItem(
                        icon = Icons.Rounded.Album,
                        label = "Open album",
                        tint = optionTextColor,
                        customBg = optionBgColor,
                        borderColor = optionBorderColor,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onOpenAlbum()
                            onDismiss()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(9.dp))

                // Row 3: Open artist | Add to favorites
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionGridItem(
                        icon = Icons.Rounded.Person,
                        label = "Open artist",
                        tint = optionTextColor,
                        customBg = optionBgColor,
                        borderColor = optionBorderColor,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onOpenArtist()
                            onDismiss()
                        }
                    )
                    ActionGridItem(
                        icon = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        label = if (track.isFavorite) "Favorited" else "Add to favorites",
                        tint = if (track.isFavorite) Color(0xFFEF4444) else optionTextColor,
                        isHighlighted = track.isFavorite,
                        highlightBg = Color(0xFFEF4444).copy(alpha = 0.22f),
                        customBg = optionBgColor,
                        borderColor = optionBorderColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("track_actions_favorite_button"),
                        onClick = {
                            onToggleFavorite()
                            onDismiss()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(9.dp))

                // Row 4: Edit tags | File info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionGridItem(
                        icon = Icons.Rounded.Edit,
                        label = "Edit tags",
                        tint = optionTextColor,
                        customBg = optionBgColor,
                        borderColor = optionBorderColor,
                        customIcon = {
                            IosEditSquareIcon(
                                tint = optionTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        onClick = { showTagEditor = true }
                    )
                    ActionGridItem(
                        icon = Icons.Rounded.Info,
                        label = "File info",
                        tint = optionTextColor,
                        customBg = optionBgColor,
                        borderColor = optionBorderColor,
                        modifier = Modifier.weight(1f),
                        onClick = { showFileInfo = true }
                    )
                }

                Spacer(modifier = Modifier.height(9.dp))

                // Row 5: Lyrics | Delete song
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionGridItem(
                        icon = Icons.Rounded.MusicNote,
                        label = "Lyrics",
                        tint = optionTextColor,
                        customBg = optionBgColor,
                        borderColor = optionBorderColor,
                        customIcon = {
                            LyricsSpeechBubbleIcon(
                                tint = optionTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("track_actions_lyrics_button"),
                        onClick = {
                            onOpenLyrics?.invoke()
                            onDismiss()
                        }
                    )
                    ActionGridItem(
                        icon = Icons.Rounded.Delete,
                        label = "Delete song",
                        tint = Color(0xFFEF5350),
                        customBg = optionBgColor,
                        borderColor = optionBorderColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("track_actions_delete_button"),
                        onClick = { showDeleteConfirm = true }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Footer Split: Player Styles | Settings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(optionBgColor)
                            .then(
                                if (optionBorderColor != null) Modifier.border(BorderStroke(0.6.dp, optionBorderColor), CircleShape)
                                else Modifier
                            )
                            .clickable {
                                if (onOpenPlayerStyles != null) {
                                    onOpenPlayerStyles()
                                    onDismiss()
                                } else {
                                    showPlayerStylesDialog = true
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ColorLens,
                            contentDescription = "Player Styles",
                            tint = optionTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Player Styles",
                            fontSize = 14.5.sp,
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 0.35.sp,
                            color = optionTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(optionBgColor)
                            .then(
                                if (optionBorderColor != null) Modifier.border(BorderStroke(0.6.dp, optionBorderColor), CircleShape)
                                else Modifier
                            )
                            .clickable {
                                onOpenSettings?.invoke()
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Settings",
                            tint = optionTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Settings",
                            fontSize = 14.5.sp,
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 0.35.sp,
                            color = optionTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    // Only show the primary TrackActionsSheet when no secondary popup is open,
    // guaranteeing that no popup window ever stacks on top of another.
    if (!hasActiveSubDialog) {
        if (isLiquidGlassEnabled) {
            LiquidGlassModalOverlay(
                onDismissRequest = onDismiss,
                anchor = LiquidGlassMorphAnchor.Bottom,
                cornerRadius = 28.dp,
                tintColor = null,
                accentColor = if (isNeutralArtwork) Color(0xFFCBD5E1) else extractedTrackPalette.lightAccent,
                fallbackBrush = sheetGradient,
                enableSwipeDismiss = true,
                scrimAlpha = 0.44f,
                cardModifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) { requestDismiss ->
                menuContent(requestDismiss)
            }
        } else {
            ModalBottomSheet(
                onDismissRequest = onDismiss,
                sheetState = sheetState,
                containerColor = Color.Transparent,
                scrimColor = Color.Black.copy(alpha = 0.70f),
                dragHandle = null
            ) {
                menuContent(onDismiss)
            }
        }
    }

    if (showTagEditor) {
        TagEditorDialog(
            track = track,
            onDismiss = dismissAllSubDialogsAndSheet,
            onSave = { updated ->
                onSaveTags(updated)
                dismissAllSubDialogsAndSheet()
            }
        )
    }

    if (showFileInfo) {
        FileInfoDialog(
            track = track,
            accentColor = if (isNeutralArtwork) Color(0xFFCBD5E1) else extractedTrackPalette.lightAccent,
            tintColor = if (isNeutralArtwork) Color(0xFF14161F) else animatedTopColor,
            onDismiss = dismissAllSubDialogsAndSheet
        )
    }

    if (showPlaylistPicker) {
        PlaylistPickerSheet(
            playlists = playlists,
            accentColor = if (isNeutralArtwork) Color(0xFFCBD5E1) else extractedTrackPalette.lightAccent,
            tintColor = if (isNeutralArtwork) Color(0xFF14161F) else animatedTopColor,
            onDismiss = dismissAllSubDialogsAndSheet,
            onSelectPlaylist = { playlistId ->
                onAddToPlaylist(playlistId)
                dismissAllSubDialogsAndSheet()
            },
            onCreateNewPlaylist = { name ->
                onCreateNewPlaylist(name)
                dismissAllSubDialogsAndSheet()
            }
        )
    }

    if (showDeleteConfirm) {
        LiquidGlassAlertDialog(
            onDismissRequest = dismissAllSubDialogsAndSheet,
            modifier = Modifier.fillMaxWidth(0.92f),
            fallbackContainerColor = Color(0xFF1E222A),
            tintColor = Color(0xFF1E1416),
            accentColor = Color(0xFFEF5350),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                val c = LocalLiquidGlassPopupContrast.current
                Text("Delete Song", color = c.primaryText, fontWeight = FontWeight.Bold)
            },
            text = {
                val c = LocalLiquidGlassPopupContrast.current
                Text(
                    "Are you sure you want to delete \"${track.title}\"? This will remove it from your library and device storage.",
                    color = if (c.isDarkContent) c.secondaryText else Color.White.copy(alpha = 0.85f)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTrack()
                        dismissAllSubDialogsAndSheet()
                    }
                ) {
                    Text("Delete", color = Color(0xFFEF5350), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                val c = LocalLiquidGlassPopupContrast.current
                TextButton(onClick = dismissAllSubDialogsAndSheet) {
                    Text("Cancel", color = c.primaryText)
                }
            }
        )
    }


    if (showPlayerStylesDialog) {
        PlayerStylesDialog(
            currentTheme = currentTheme,
            onSelectTheme = { selected ->
                onSelectTheme?.invoke(selected)
                dismissAllSubDialogsAndSheet()
            },
            onDismiss = dismissAllSubDialogsAndSheet
        )
    }

    if (showSearchArtistDialog) {
        val artistName = track.artist.ifBlank { track.title }
        LiquidGlassAlertDialog(
            onDismissRequest = dismissAllSubDialogsAndSheet,
            fallbackContainerColor = Color(0xFF1E222A),
            accentColor = rawPrimary,
            titleContentColor = Color.White,
            textContentColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                val c = LocalLiquidGlassPopupContrast.current
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(c.iconButtonBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = c.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Search Artist",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.primaryText
                        )
                        Text(
                            text = artistName,
                            fontSize = 13.sp,
                            color = c.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Option 1: Find on YouTube
                    SearchArtistOptionRow(
                        title = "Find on Youtube",
                        subtitle = "Search videos & tracks on YouTube",
                        icon = Icons.Rounded.PlayCircle,
                        accentColor = Color(0xFFFF0000),
                        onClick = {
                            showSearchArtistDialog = false
                            val encoded = Uri.encode(artistName)
                            val webUri = Uri.parse("https://www.youtube.com/results?search_query=$encoded")
                            val appIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                                setPackage("com.google.android.youtube")
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            try {
                                context.startActivity(appIntent)
                            } catch (_: Exception) {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, webUri).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    })
                                } catch (_: Exception) {}
                            }
                        }
                    )

                    // Option 2: Find on Spotify
                    SearchArtistOptionRow(
                        title = "Find on Spotify",
                        subtitle = "Explore artist profile on Spotify",
                        icon = Icons.Rounded.GraphicEq,
                        accentColor = Color(0xFF1DB954),
                        onClick = {
                            showSearchArtistDialog = false
                            val encoded = Uri.encode(artistName)
                            val spotifyUri = Uri.parse("spotify:search:$encoded")
                            val webUri = Uri.parse("https://open.spotify.com/search/$encoded")
                            val appIntent = Intent(Intent.ACTION_VIEW, spotifyUri).apply {
                                setPackage("com.spotify.music")
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            try {
                                context.startActivity(appIntent)
                            } catch (_: Exception) {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, spotifyUri).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    })
                                } catch (_: Exception) {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, webUri).apply {
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                        })
                                    } catch (_: Exception) {}
                                }
                            }
                        }
                    )

                    // Option 3: Find on YouTube Music
                    SearchArtistOptionRow(
                        title = "Find on Youtube Music",
                        subtitle = "Stream albums & tracks on YouTube Music",
                        icon = Icons.Rounded.MusicNote,
                        accentColor = Color(0xFFFF4E45),
                        onClick = {
                            showSearchArtistDialog = false
                            val encoded = Uri.encode(artistName)
                            val webUri = Uri.parse("https://music.youtube.com/search?q=$encoded")
                            val appIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                                setPackage("com.google.android.apps.youtube.music")
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            try {
                                context.startActivity(appIntent)
                            } catch (_: Exception) {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, webUri).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    })
                                } catch (_: Exception) {}
                            }
                        }
                    )

                    // Option 4: Find on Google
                    SearchArtistOptionRow(
                        title = "Find on Google",
                        subtitle = "Search artist web profile, songs & bio",
                        icon = Icons.Rounded.Search,
                        accentColor = Color(0xFF4285F4),
                        onClick = {
                            showSearchArtistDialog = false
                            val encoded = Uri.encode("$artistName artist music")
                            val webUri = Uri.parse("https://www.google.com/search?q=$encoded")
                            val googleSearchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                                putExtra(SearchManager.QUERY, "$artistName artist music")
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            try {
                                context.startActivity(googleSearchIntent)
                            } catch (_: Exception) {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, webUri).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    })
                                } catch (_: Exception) {}
                            }
                        }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                val c = LocalLiquidGlassPopupContrast.current
                TextButton(onClick = dismissAllSubDialogsAndSheet) {
                    Text(
                        "Close",
                        color = if (c.isDarkContent) c.primaryText else Color.White.copy(alpha = 0.85f),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}

@Composable
private fun SearchArtistOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    val c = LocalLiquidGlassPopupContrast.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.subtleSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = c.primaryText
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = c.secondaryText
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = c.mutedText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ActionGridItem(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    isHighlighted: Boolean = false,
    highlightBg: Color = Color.Transparent,
    customBg: Color = Color.White.copy(alpha = 0.08f),
    borderColor: Color? = null,
    modifier: Modifier = Modifier,
    customIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val bg = if (isHighlighted) highlightBg else customBg
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .then(
                if (isHighlighted) Modifier.border(BorderStroke(1.2.dp, tint.copy(alpha = 0.60f)), CircleShape)
                else if (borderColor != null) Modifier.border(BorderStroke(0.6.dp, borderColor), CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (customIcon != null) {
            customIcon()
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontFamily = AppFontFamily,
            fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Light,
            letterSpacing = 0.35.sp,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FileInfoDialog(
    track: TrackEntity,
    onDismiss: () -> Unit,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    tintColor: Color? = null
) {
    LiquidGlassAlertDialog(
        onDismissRequest = onDismiss,
        tintColor = tintColor,
        accentColor = accentColor,
        fallbackContainerColor = Color(0xFF1E222A),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            val c = LocalLiquidGlassPopupContrast.current
            val resolvedAccent = c.readableAccent(accentColor)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(resolvedAccent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = resolvedAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text("File Info", color = c.primaryText, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoRow("File Name", track.fileName)
                InfoRow("Title", track.title)
                InfoRow("Artist", track.artist)
                InfoRow("Album", track.album)
                InfoRow("Genre", track.genre ?: "N/A")
                InfoRow("Year", track.year ?: "N/A")
                InfoRow("Format / Mime", track.mime)
                InfoRow("Duration", formatMsToTime(track.durationMs))
                InfoRow("Size", formatFileSize(track.size))
                InfoRow("Plays", track.playCount.toString())
                InfoRow("Path", track.filePath ?: track.contentUri ?: "Unknown")
            }
        },
        confirmButton = {
            val c = LocalLiquidGlassPopupContrast.current
            TextButton(onClick = onDismiss) {
                Text("Close", color = c.readableAccent(accentColor), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    val c = LocalLiquidGlassPopupContrast.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = c.secondaryText,
            modifier = Modifier.width(88.dp)
        )
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.primaryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun PlaylistPickerSheet(
    playlists: List<PlaylistEntity>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreateNewPlaylist: (String) -> Unit,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    tintColor: Color? = null
) {
    var newPlaylistName by remember { mutableStateOf("") }
    var isCreating by remember { mutableStateOf(false) }

    LiquidGlassAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.92f),
        tintColor = tintColor,
        accentColor = accentColor,
        fallbackContainerColor = Color(0xFF1E222A),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            val c = LocalLiquidGlassPopupContrast.current
            val resolvedAccent = c.readableAccent(accentColor)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(resolvedAccent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAdd,
                        contentDescription = null,
                        tint = resolvedAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = if (isCreating) "Create New Playlist" else "Add to Playlist",
                    color = c.primaryText,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            val c = LocalLiquidGlassPopupContrast.current
            val resolvedAccent = c.readableAccent(accentColor)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isCreating) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(resolvedAccent.copy(alpha = 0.18f))
                            .border(0.8.dp, resolvedAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable(onClick = { isCreating = true })
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistAdd,
                            contentDescription = "Create new playlist",
                            tint = resolvedAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Create New Playlist",
                            color = c.primaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    playlists.forEach { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.subtleSurface)
                                .border(0.6.dp, c.subtleBorder, RoundedCornerShape(14.dp))
                                .clickable { onSelectPlaylist(playlist.id) }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = c.secondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = playlist.name,
                                color = c.primaryText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = c.mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text("Playlist Name", color = c.secondaryText) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (isCreating) {
                val c = LocalLiquidGlassPopupContrast.current
                TextButton(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreateNewPlaylist(newPlaylistName.trim())
                        }
                    }
                ) {
                    Text("Create", color = c.readableAccent(accentColor), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            val c = LocalLiquidGlassPopupContrast.current
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = if (c.isDarkContent) c.primaryText else Color.White.copy(alpha = 0.85f))
            }
        }
    )
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format("%.1f MB", mb)
}

/**
 * Apple iOS-style edit icon (`square.and.pencil`): a rounded square with an open
 * top-right corner and a diagonal rounded pen dipping toward the center.
 */
@Composable
fun IosEditSquareIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.088f
        val strokeStyle = Stroke(
            width = strokeW,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val left = w * 0.14f
        val right = w * 0.78f
        val top = h * 0.24f
        val bottom = h * 0.86f
        val r = w * 0.16f

        // Open-corner rounded square frame
        val boxPath = Path().apply {
            // Start near top-right gap on top edge, sweep counter-clockwise to right edge gap
            moveTo(w * 0.56f, top)
            lineTo(left + r, top)
            quadraticTo(left, top, left, top + r)
            lineTo(left, bottom - r)
            quadraticTo(left, bottom, left + r, bottom)
            lineTo(right - r, bottom)
            quadraticTo(right, bottom, right, bottom - r)
            lineTo(right, h * 0.46f)
        }
        drawPath(path = boxPath, color = tint, style = strokeStyle)

        // Diagonal iOS pencil dipping from top-right into the square
        val tip = Offset(w * 0.455f, h * 0.545f)
        val bodyEnd = Offset(w * 0.84f, h * 0.16f)
        val dx = bodyEnd.x - tip.x
        val dy = bodyEnd.y - tip.y
        val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val ux = dx / len
        val uy = dy / len
        // Unit perpendicular vector
        val px = -uy
        val py = ux
        val halfThick = w * 0.072f

        val neck = Offset(tip.x + ux * (len * 0.24f), tip.y + uy * (len * 0.24f))
        val penPath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(neck.x + px * halfThick, neck.y + py * halfThick)
            lineTo(bodyEnd.x + px * halfThick, bodyEnd.y + py * halfThick)
            // Rounded eraser cap arc approximated via smooth quadratic curve
            quadraticTo(
                bodyEnd.x + ux * (halfThick * 1.15f),
                bodyEnd.y + uy * (halfThick * 1.15f),
                bodyEnd.x - px * halfThick,
                bodyEnd.y - py * halfThick
            )
            lineTo(neck.x - px * halfThick, neck.y - py * halfThick)
            close()
        }
        drawPath(path = penPath, color = tint, style = strokeStyle)
    }
}

@Composable
private fun IosTrackQuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(0.6.dp, border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontFamily = AppFontFamily,
            fontWeight = FontWeight.Medium,
            color = tint.copy(alpha = 0.94f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IosTrackMenuRow(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingBadge: String? = null,
    showChevron: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(15.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            fontFamily = AppFontFamily,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingBadge.isNullOrBlank()) {
            Text(
                text = trailingBadge,
                fontSize = 12.sp,
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = iconTint,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.34f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

