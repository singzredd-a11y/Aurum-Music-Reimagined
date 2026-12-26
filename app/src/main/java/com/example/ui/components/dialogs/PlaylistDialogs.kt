package com.example.ui.components.dialogs

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.example.ui.glass.LiquidGlassAlertDialog
import com.example.ui.glass.LiquidGlassModalOverlay
import com.example.ui.glass.LiquidGlassMorphAnchor
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import com.example.ui.glass.LiquidGlassBackdropState
import com.example.ui.glass.LocalLiquidGlassBackdrop
import com.example.ui.glass.LocalLiquidGlassEnabled
import com.example.ui.glass.LocalLiquidGlassPopupContrast
import com.liquidglass.LiquidGlassStyle as EngineGlassStyle
import com.liquidglass.LiquidGlassSurface as EngineLiquidGlassSurface
import com.liquidglass.LocalLiquidGlassScene
import kotlinx.coroutines.launch
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity
import com.example.data.model.trackIds
import com.example.ui.components.ArtworkImage
import com.example.ui.components.bounceClick
import java.io.File

/**
 * Sleek Apple iOS-style floating Liquid Glass context menu for a playlist:
 * - Compact rounded header with playlist cover preview, title, count/duration, and close button
 * - 3-tile quick action bar (Play, Shuffle, Add)
 * - Inset hairline-separated action group (Rename, Export M3U, Import songs)
 * - Separated destructive group (Clear playlist, Delete playlist)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistOptionsMenuSheet(
    playlist: PlaylistEntity,
    tracks: List<TrackEntity>,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onAddSongs: () -> Unit,
    onRename: () -> Unit,
    onClear: () -> Unit,
    onDelete: () -> Unit,
    onImport: () -> Unit,
    onDismiss: () -> Unit,
    backdropState: LiquidGlassBackdropState? = LocalLiquidGlassBackdrop.current
) {
    val context = LocalContext.current
    val accentColor = MaterialTheme.colorScheme.primary

    val playlistTracks = remember(playlist.trackIds, tracks) {
        val byId = tracks.associateBy { it.id }
        playlist.trackIds.mapNotNull { byId[it] }
    }
    val leadTrack = remember(playlistTracks) {
        playlistTracks.firstOrNull { !it.artworkPath.isNullOrBlank() } ?: playlistTracks.firstOrNull()
    }
    val totalMinutes = remember(playlistTracks) {
        (playlistTracks.sumOf { it.durationMs.coerceAtLeast(0L) } / 60000L).toInt()
    }
    val subtitleText = remember(playlist.trackIds.size, totalMinutes) {
        val countLabel = if (playlist.trackIds.size == 1) "1 song" else "${playlist.trackIds.size} songs"
        if (totalMinutes > 0) "$countLabel \u2022 $totalMinutes min" else countLabel
    }

    LiquidGlassModalOverlay(
        onDismissRequest = onDismiss,
        anchor = LiquidGlassMorphAnchor.Bottom,
        cornerRadius = 26.dp,
        tintColor = Color(0xFF161922),
        accentColor = accentColor,
        fallbackContainerColor = Color(0xFF1A1D26),
        enableSwipeDismiss = true,
        scrimAlpha = 0.44f,
        cardModifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .padding(bottom = 4.dp)
    ) { requestDismiss ->
        val c = LocalLiquidGlassPopupContrast.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            // Subtle iOS sheet drag handle
            Box(
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(c.handleBar)
                    .align(Alignment.CenterHorizontally)
            )

            // Header preview tile (cover art + name + count/duration + frosted close button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.subtleSurface),
                    contentAlignment = Alignment.Center
                ) {
                    if (leadTrack != null) {
                        ArtworkImage(
                            artworkPath = leadTrack.artworkPath,
                            fallbackFilePath = leadTrack.filePath,
                            fallbackContentUri = leadTrack.contentUri,
                            size = 46.dp,
                            cornerRadius = 12.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = c.secondaryText,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = subtitleText,
                        fontSize = 12.5.sp,
                        color = c.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = requestDismiss) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(c.iconButtonBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = c.closeIconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // iOS Quick Action 3-Tile Row: Play | Shuffle | Add
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IosQuickActionTile(
                    icon = Icons.Rounded.PlayArrow,
                    label = "Play",
                    accentTint = c.primaryText,
                    onClick = onPlayAll,
                    modifier = Modifier.weight(1f)
                )
                IosQuickActionTile(
                    icon = Icons.Rounded.Shuffle,
                    label = "Shuffle",
                    accentTint = c.primaryText,
                    onClick = onShuffle,
                    modifier = Modifier.weight(1f)
                )
                IosQuickActionTile(
                    icon = Icons.Rounded.Add,
                    label = "Add",
                    accentTint = c.primaryText,
                    onClick = onAddSongs,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary Inset Grouped Menu Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.subtleSurface)
                    .border(0.6.dp, c.subtleBorder, RoundedCornerShape(16.dp))
            ) {
                IosMenuActionRow(
                    title = "Rename",
                    icon = Icons.Rounded.Edit,
                    tint = c.primaryText,
                    onClick = onRename
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp),
                    thickness = 0.5.dp,
                    color = c.divider
                )
                IosMenuActionRow(
                    title = "Export M3U",
                    icon = Icons.Rounded.FileDownload,
                    tint = c.primaryText,
                    onClick = {
                        exportPlaylistToM3U(context, playlist, tracks)
                        requestDismiss()
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp),
                    thickness = 0.5.dp,
                    color = c.divider
                )
                IosMenuActionRow(
                    title = "Import songs",
                    icon = Icons.Rounded.FileUpload,
                    tint = c.primaryText,
                    onClick = onImport
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Separated Destructive Inset Group (Apple iOS Clear / Delete semantics)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.subtleSurface)
                    .border(0.6.dp, c.subtleBorder, RoundedCornerShape(16.dp))
            ) {
                IosMenuActionRow(
                    title = "Clear playlist",
                    icon = Icons.Rounded.DeleteSweep,
                    tint = if (c.isDarkContent) Color(0xFFC96A00) else Color(0xFFFF9F0A),
                    onClick = onClear
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 16.dp),
                    thickness = 0.5.dp,
                    color = c.divider
                )
                IosMenuActionRow(
                    title = "Delete playlist",
                    icon = Icons.Rounded.Delete,
                    tint = if (c.isDarkContent) Color(0xFFD70015) else Color(0xFFFF453A),
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun IosQuickActionTile(
    icon: ImageVector,
    label: String,
    accentTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalLiquidGlassPopupContrast.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.subtleSurface)
            .border(0.6.dp, c.subtleBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accentTint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = accentTint,
            maxLines = 1
        )
    }
}

@Composable
private fun IosMenuActionRow(
    title: String,
    icon: ImageVector,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            color = tint
        )
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = tint.copy(alpha = 0.92f),
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun exportPlaylistToM3U(
    context: Context,
    playlist: PlaylistEntity,
    tracks: List<TrackEntity>
) {
    try {
        val sb = StringBuilder()
        sb.append("#EXTM3U\n")
        sb.append("#PLAYLIST:").append(playlist.name).append("\n\n")

        val trackMap = tracks.associateBy { it.id }
        playlist.trackIds.mapNotNull { trackMap[it] }.forEach { t ->
            val durationSec = (t.durationMs / 1000).coerceAtLeast(0)
            sb.append("#EXTINF:").append(durationSec).append(",").append(t.artist).append(" - ").append(t.title).append("\n")
            sb.append(if (!t.filePath.isNullOrBlank()) t.filePath else (t.contentUri ?: "")).append("\n\n")
        }

        val safeName = playlist.name.replace("[^a-zA-Z0-9_ -]".toRegex(), "_")
        val cacheFile = File(context.cacheDir, "$safeName.m3u")
        cacheFile.writeText(sb.toString())

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/x-mpegurl"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$safeName.m3u")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export ${playlist.name} M3U"))
        Toast.makeText(context, "Exported $safeName.m3u", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Could not export playlist: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

/**
 * Confirmation dialog before deleting a playlist.
 */
@Composable
fun DeletePlaylistConfirmDialog(
    playlistName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    LiquidGlassAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.92f),
        title = {
            Text("Delete Playlist", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        },
        text = {
            Text(
                "Are you sure you want to delete \"$playlistName\"? This action cannot be undone.",
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    "Delete",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontSize = 16.sp)
            }
        }
    )
}

/**
 * Confirmation dialog before clearing all songs from a playlist.
 */
@Composable
fun ClearPlaylistConfirmDialog(
    playlistName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    LiquidGlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Clear Playlist", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        },
        text = {
            Text(
                "Are you sure you want to remove all songs from \"$playlistName\"?",
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    "Clear",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontSize = 16.sp)
            }
        }
    )
}

/**
 * Dialog to rename a playlist.
 */
@Composable
fun RenamePlaylistDialog(
    currentName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember { mutableStateOf(currentName) }

    LiquidGlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Rename Playlist", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        },
        text = {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Playlist Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isNotBlank()) {
                        onConfirm(trimmed)
                    }
                },
                enabled = nameInput.isNotBlank()
            ) {
                Text("Rename", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontSize = 16.sp)
            }
        }
    )
}

/**
 * Full dialog allowing the user to add or remove songs from a playlist with search filtering.
 */
@Composable
fun AddSongsToPlaylistDialog(
    playlist: PlaylistEntity,
    allTracks: List<TrackEntity>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<String>>(playlist.trackIds.toSet()) }

    val filteredTracks = remember(allTracks, searchQuery) {
        if (searchQuery.isBlank()) {
            allTracks
        } else {
            allTracks.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.artist.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    LiquidGlassModalOverlay(
        onDismissRequest = onDismiss,
        anchor = LiquidGlassMorphAnchor.Center,
        cornerRadius = 28.dp,
        accentColor = MaterialTheme.colorScheme.primary,
        fallbackContainerColor = Color(0xFF1E1E28),
        cardModifier = Modifier
            .fillMaxWidth(0.92f)
            .fillMaxHeight(0.86f)
    ) { requestDismiss ->
        val c = LocalLiquidGlassPopupContrast.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 16.dp)
        ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add Songs",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.primaryText
                        )
                        Text(
                            text = "${selectedIds.size} songs selected",
                            fontSize = 13.sp,
                            color = c.secondaryText
                        )
                    }
                    IconButton(onClick = requestDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = c.closeIconTint)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search songs or artists...", color = c.mutedText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = c.secondaryText)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = c.secondaryText)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = c.primaryText,
                        unfocusedTextColor = c.primaryText,
                        focusedBorderColor = c.readableAccent(MaterialTheme.colorScheme.primary),
                        unfocusedBorderColor = c.subtleBorder
                    ),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Select All / Deselect All quick row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            selectedIds = selectedIds + filteredTracks.map { it.id }
                        }
                    ) {
                        Text("Select All", fontSize = 13.sp, color = c.readableAccent(MaterialTheme.colorScheme.primary))
                    }

                    TextButton(
                        onClick = {
                            selectedIds = selectedIds - filteredTracks.map { it.id }.toSet()
                        }
                    ) {
                        Text("Clear Matches", fontSize = 13.sp, color = c.readableAccent(MaterialTheme.colorScheme.primary))
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Track List with Checkboxes
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredTracks, key = { it.id }) { track ->
                        val isChecked = selectedIds.contains(track.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedIds = if (isChecked) selectedIds - track.id else selectedIds + track.id
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                artworkPath = track.artworkPath,
                                fallbackFilePath = track.filePath,
                                fallbackContentUri = track.contentUri,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist.ifBlank { "Unknown Artist" },
                                    fontSize = 12.5.sp,
                                    color = c.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) selectedIds + track.id else selectedIds - track.id
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = c.readableAccent(MaterialTheme.colorScheme.primary),
                                    uncheckedColor = c.mutedText
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Action Buttons: Cancel / Done
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = requestDismiss) {
                        Text("Cancel", color = c.secondaryText, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            onSave(selectedIds.toList())
                            requestDismiss()
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Done (${selectedIds.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
        }
    }
}
