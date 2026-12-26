package com.example.ui.components.screens

import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.model.TrackEntity
import com.example.ui.MusicViewModel
import com.example.ui.glass.LiquidGlassModalOverlay
import com.example.ui.glass.LiquidGlassMorphAnchor
import com.example.ui.glass.LocalLiquidGlassEnabled
import com.example.ui.glass.LocalLiquidGlassPopupContrast
import com.example.ui.glass.materialYouDarkAccentSurface
import com.example.ui.components.ArtworkImage
import com.example.ui.components.HomeSkeletonLoader
import com.example.ui.components.ProfileCropDialog
import com.example.ui.components.RecentlyAddedCarousel
import com.example.ui.components.SmoothTabStaggerEntrance
import com.example.ui.components.TrackItemRow
import java.io.File

import androidx.compose.foundation.layout.statusBarsPadding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MusicViewModel,
    onOpenTrackMenu: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier,
    tabVisitKey: Any? = null
) {
    val context = LocalContext.current
    val tracks by viewModel.tracks.collectAsState()
    val isInitialTracksLoading by viewModel.isInitialTracksLoading.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val extractedPalette by viewModel.extractedPalette.collectAsState()
    val playAllCapsuleColor = extractedPalette.lightAccent

    var selectedImageUriForCrop by remember { mutableStateOf<Uri?>(null) }
    var showProfileMenuSheet by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUriForCrop = uri
        }
    }

    val galleryFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUriForCrop = uri
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            } catch (e: Exception) {
                galleryFallbackLauncher.launch("image/*")
            }
        } else {
            try {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            } catch (_: Exception) {
                galleryFallbackLauncher.launch("image/*")
            }
        }
    }

    val triggerPickImage: () -> Unit = {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val isAlreadyGranted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        if (isAlreadyGranted || Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            } catch (e: Exception) {
                galleryFallbackLauncher.launch("image/*")
            }
        } else {
            permissionLauncher.launch(permission)
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importUris(uris) { count ->
                // Handled in VM
            }
        }
    }

    val recentlyAdded by viewModel.recentlyAddedTracks.collectAsState()
    val jumpBackIn by viewModel.jumpBackInTracks.collectAsState()
    val madeForYou by viewModel.madeForYouTracks.collectAsState()

    // Avatar Cropper Dialog
    if (selectedImageUriForCrop != null) {
        ProfileCropDialog(
            imageUri = selectedImageUriForCrop!!,
            onDismiss = { selectedImageUriForCrop = null },
            onCroppedSaved = { savedPath ->
                selectedImageUriForCrop = null
                viewModel.updateSettings { it.copy(profilePicturePath = savedPath) }
            }
        )
    }

    // Profile Avatar Action Menu Sheet
    if (showProfileMenuSheet) {
        val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current
        val menuBody: @Composable (requestDismiss: () -> Unit) -> Unit = { requestDismiss ->
            val c = if (isLiquidGlassEnabled) {
                LocalLiquidGlassPopupContrast.current
            } else {
                com.example.ui.glass.LiquidGlassPopupContrast.LightInk
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isLiquidGlassEnabled) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 14.dp)
                            .size(width = 38.dp, height = 4.5.dp)
                            .clip(CircleShape)
                            .background(c.handleBar)
                    )
                }
                Text(
                    text = "Profile Avatar",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.primaryText
                )
                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.subtleSurface)
                        .clickable {
                            requestDismiss()
                            triggerPickImage()
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = if (c.isDarkContent) Color(0xFFC62828) else Color(0xFFEF5350)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Choose New Photo",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.primaryText
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.subtleSurface)
                        .clickable {
                            requestDismiss()
                            viewModel.updateSettings { it.copy(profilePicturePath = null) }
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val removeTint = if (c.isDarkContent) Color(0xFFD70015) else Color(0xFFFF5252)
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = removeTint
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Remove Avatar",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = removeTint
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        if (isLiquidGlassEnabled) {
            LiquidGlassModalOverlay(
                onDismissRequest = { showProfileMenuSheet = false },
                anchor = LiquidGlassMorphAnchor.Bottom,
                cornerRadius = 28.dp,
                fallbackContainerColor = Color(0xFF181822),
                enableSwipeDismiss = true
            ) { requestDismiss ->
                menuBody(requestDismiss)
            }
        } else {
            ModalBottomSheet(
                onDismissRequest = { showProfileMenuSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF181822),
                dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() }
            ) {
                menuBody { showProfileMenuSheet = false }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Header with Title and Top-Right Liquid Glass Profile Avatar
        SmoothTabStaggerEntrance(
            index = 0,
            triggerKey = tabVisitKey,
            reducedMotion = settings.reducedMotion
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
            Column {
                Text(
                    text = "PARKY PLAYER",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.62f),
                    letterSpacing = 1.6.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Home",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                    color = Color.White
                )
            }

            // Top Right Profile Picture Avatar with Razor-Sharp Outline
            val avatarPath = settings.profilePicturePath
            val hasCustomAvatar = avatarPath != null && File(avatarPath).exists()
            val isLiquidGlassEnabled = LocalLiquidGlassEnabled.current

            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .then(
                        if (isLiquidGlassEnabled) {
                            Modifier.background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.18f),
                                        Color.White.copy(alpha = 0.06f)
                                    )
                                )
                            )
                        } else {
                            Modifier.background(
                                materialYouDarkAccentSurface(
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    baseSurfaceColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    )
                    .clickable {
                        if (hasCustomAvatar) {
                            showProfileMenuSheet = true
                        } else {
                            triggerPickImage()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (hasCustomAvatar) {
                    AsyncImage(
                        model = File(avatarPath!!),
                        contentDescription = "Profile Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "Set Profile Picture",
                        tint = if (isLiquidGlassEnabled) {
                            Color.White.copy(alpha = 0.88f)
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Razor-sharp outline overlay (glass specular vs Material You outline)
                if (isLiquidGlassEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 0.6.dp,
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.95f),
                                        playAllCapsuleColor.copy(alpha = 0.70f),
                                        Color.White.copy(alpha = 0.40f),
                                        playAllCapsuleColor.copy(alpha = 0.85f),
                                        Color.White.copy(alpha = 0.95f)
                                    )
                                ),
                                shape = CircleShape
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                    )
                }
            }
        }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (isInitialTracksLoading && tracks.isEmpty()) {
            HomeSkeletonLoader(reducedMotion = settings.reducedMotion)
        } else if (!viewModel.hasCompletedInitialScan && !isInitialTracksLoading && tracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Your library is empty",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Add FLAC, ALAC, MP3 or WAV files from your device. Everything stays offline, on this phone.",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            viewModel.markInitialScanCompleted()
                            fileLauncher.launch(arrayOf("audio/*"))
                        },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Choose audio files", fontSize = 16.sp)
                    }
                }
            }
        } else if (tracks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))

            // Recently Added Stacked Carousel
            if (recentlyAdded.isNotEmpty()) {
                SmoothTabStaggerEntrance(
                    index = 1,
                    triggerKey = tabVisitKey,
                    reducedMotion = settings.reducedMotion
                ) {
                    RecentlyAddedCarousel(
                        tracks = recentlyAdded,
                        currentTrackId = currentTrack?.id,
                        isPlaying = isPlaying,
                        accentColor = playAllCapsuleColor,
                        onTrackClick = { list, idx -> viewModel.playTracks(list, idx) }
                    )
                }
                Spacer(modifier = Modifier.height(26.dp))
            }

            // Jump back in Shelf
            SmoothTabStaggerEntrance(
                index = 2,
                triggerKey = tabVisitKey,
                reducedMotion = settings.reducedMotion
            ) {
                ShelfSection(
                    title = "Jump back in",
                    tracks = jumpBackIn,
                    emptyMessage = "No music in that playlist",
                    onTrackClick = { list, idx -> viewModel.playTracks(list, idx) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            Spacer(modifier = Modifier.height(28.dp))

            // Made for you
            SmoothTabStaggerEntrance(
                index = 3,
                triggerKey = tabVisitKey,
                reducedMotion = settings.reducedMotion
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Made for you",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        TextButton(
                            onClick = {
                                viewModel.setSelectedTab(1)
                                viewModel.setLibraryTab("songs")
                            }
                        ) {
                            Text("See all", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for ((index, track) in madeForYou.withIndex()) {
                            SmoothTabStaggerEntrance(
                                index = index + 4,
                                triggerKey = tabVisitKey,
                                reducedMotion = settings.reducedMotion
                            ) {
                                TrackItemRow(
                                    track = track,
                                    isActive = currentTrack?.id == track.id,
                                    isPlaying = isPlaying,
                                    selectMode = false,
                                    isSelected = false,
                                    isCircularArtwork = true,
                                    contentPadding = PaddingValues(start = 0.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    onTrackClick = { viewModel.playTracks(madeForYou, index) },
                                    onTrackLongClick = { onOpenTrackMenu(track) },
                                    onMenuClick = { onOpenTrackMenu(track) }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(130.dp))
    }
}

@Composable
private fun ShelfSection(
    title: String,
    tracks: List<TrackEntity>,
    emptyMessage: String? = null,
    onTrackClick: (List<TrackEntity>, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (tracks.isEmpty() && emptyMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emptyMessage,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.55f)
                )
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(
                    tracks,
                    key = { _, track -> track.id },
                    contentType = { _, _ -> "shelf_track_card" }
                ) { index, track ->
                    Column(
                        modifier = Modifier
                            .width(112.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onTrackClick(tracks, index) }
                    ) {
                        ArtworkImage(
                            artworkPath = track.artworkPath,
                            fallbackFilePath = track.filePath,
                            fallbackContentUri = track.contentUri,
                            size = 112.dp,
                            cornerRadius = 14.dp
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Text(
                            text = track.title,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 0.15.sp,
                            color = Color.White.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
