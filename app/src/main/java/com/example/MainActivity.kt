package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import com.example.ui.theme.AppFixedTabBackground
import com.example.ui.theme.AppBackgroundStyle
import com.example.soundstudio.SoundStudioDialog
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import androidx.core.content.ContextCompat
import com.example.data.model.TrackEntity
import com.example.data.model.UserSettings
import com.example.ui.DetailView
import com.example.ui.MusicViewModel
import com.example.ui.PendingStorageRequest
import com.example.ui.components.AdaptiveBottomDock
import com.example.ui.components.LyricsDialog
import com.example.ui.components.NowPlayingSheet
import com.example.ui.components.SpeedPitchDialog
import com.example.ui.components.TabSwipeHost
import com.example.ui.components.TrackActionsSheet
import com.example.ui.components.screens.HomeScreen
import com.example.ui.components.screens.LibraryScreen
import com.example.ui.components.screens.SearchScreen
import com.example.ui.components.screens.SettingsScreen
import com.example.ui.components.sharedAxisXTransitionSpec
import com.example.ui.glass.LiquidGlassBackdropSource
import com.example.ui.glass.LiquidGlassBackdropState
import com.example.ui.glass.LiquidGlassDialogHostLayer
import com.example.ui.glass.LiquidGlassTouchOriginState
import com.example.ui.glass.LocalLiquidGlassBackdrop
import com.example.ui.glass.LocalLiquidGlassDialogHost
import com.example.ui.glass.LocalLiquidGlassTouchOrigin
import com.example.ui.glass.rememberLiquidGlassBackdropState
import com.example.ui.glass.rememberLiquidGlassDialogHostState
import com.liquidglass.LocalLiquidGlassScene
import com.example.ui.theme.AurumTheme
import com.example.ui.theme.ExtractedColors

class MainActivity : ComponentActivity() {

    private val viewModel: MusicViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsState()
            val extractedPalette by viewModel.extractedPalette.collectAsState()

            val selectedTab by viewModel.selectedTab.collectAsState()
            val currentTrack by viewModel.currentTrack.collectAsState()
            val isPlaying by viewModel.isPlaying.collectAsState()
            val isPlayerOpen by viewModel.isPlayerOpen.collectAsState()
            val trackTransitionDirection by viewModel.trackTransitionDirection.collectAsState()
            val settingsBarsExpanded by viewModel.settingsBarsExpanded.collectAsState()
            val detailView by viewModel.detailView.collectAsState()
            val selectMode by viewModel.selectMode.collectAsState()
            val showSoundStudio by viewModel.showSoundStudio.collectAsState()
            var showSpeedPitchDialog by remember { mutableStateOf(false) }
            var showLyricsDialogForTrack by remember { mutableStateOf<TrackEntity?>(null) }

            var selectedMenuTrack by remember { mutableStateOf<TrackEntity?>(null) }
            val actionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

            // Intercept Back Press to close active overlays, or return directly to Home tab before exiting
            BackHandler(enabled = true) {
                when {
                    showLyricsDialogForTrack != null -> showLyricsDialogForTrack = null
                    showSpeedPitchDialog -> showSpeedPitchDialog = false
                    showSoundStudio -> viewModel.closeSoundStudio()
                    isPlayerOpen -> viewModel.setPlayerOpen(false)
                    selectedMenuTrack != null -> selectedMenuTrack = null
                    selectedTab == 1 && detailView != null -> viewModel.navigateBackFromDetail()
                    selectedTab == 1 && selectMode -> viewModel.toggleSelectMode()
                    selectedTab == 2 && settingsBarsExpanded -> viewModel.setSettingsBarsExpanded(false)
                    viewModel.popTabBackStack() -> { /* Returned directly to Home tab */ }
                    else -> finish()
                }
            }

            // Scoped Storage consent launcher (MediaStore.createDeleteRequest / createWriteRequest / RecoverableSecurityException)
            val pendingStorageRequest by viewModel.pendingStorageRequest.collectAsState()
            val storageMessage by viewModel.storageMessage.collectAsState()
            var activeConsentRequest by remember { mutableStateOf<PendingStorageRequest?>(null) }

            val storageConsentLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                val req = activeConsentRequest
                activeConsentRequest = null
                if (req != null) {
                    if (result.resultCode == Activity.RESULT_OK) {
                        viewModel.onStoragePermissionGranted(req)
                    } else {
                        viewModel.onStoragePermissionDenied()
                    }
                }
            }

            LaunchedEffect(pendingStorageRequest) {
                val req = pendingStorageRequest ?: return@LaunchedEffect
                if (activeConsentRequest == req) return@LaunchedEffect
                activeConsentRequest = req
                val sender = when (req) {
                    is PendingStorageRequest.DeleteTracks -> req.intentSender
                    is PendingStorageRequest.WriteTrackTags -> req.intentSender
                }
                try {
                    storageConsentLauncher.launch(IntentSenderRequest.Builder(sender).build())
                } catch (_: Exception) {
                    activeConsentRequest = null
                    viewModel.onStoragePermissionDenied()
                }
            }

            LaunchedEffect(storageMessage) {
                val msg = storageMessage ?: return@LaunchedEffect
                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                viewModel.consumeStorageMessage()
            }

            // Re-sync with MediaStore & prune files deleted in File Manager whenever returning to the app
            DisposableEffect(this@MainActivity) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.syncLibraryIfNeeded()
                    }
                }
                this@MainActivity.lifecycle.addObserver(observer)
                onDispose {
                    this@MainActivity.lifecycle.removeObserver(observer)
                }
            }

            // Permissions Launcher
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { perms ->
                if (perms.values.any { it }) {
                    viewModel.scanDeviceAudio {}
                }
            }

            LaunchedEffect(Unit) {
                // Let Frame 1 finish measuring and drawing before binding AudioPlaybackService or running MediaStore scans
                withFrameNanos { }
                viewModel.ensurePlaybackServiceBound()

                val neededPermissions = mutableListOf<String>()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        neededPermissions.add(Manifest.permission.READ_MEDIA_AUDIO)
                    }
                    if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        neededPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                        neededPermissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
                    }
                }
                if (neededPermissions.isNotEmpty()) {
                    permissionLauncher.launch(neededPermissions.toTypedArray())
                } else {
                    delay(120)
                    viewModel.scanDeviceAudio {}
                }
            }

            val currentBgStyle = remember(settings.appBackgroundStyle) {
                AppBackgroundStyle.fromId(settings.appBackgroundStyle)
            }

            AurumTheme(
                themeMode = settings.themeMode,
                dynamicColor = true,
                fontFace = settings.fontFace,
                liquidGlassEnabled = settings.liquidGlassEnabled,
                appBackgroundStyle = settings.appBackgroundStyle,
                extractedPrimary = extractedPalette.primary,
                extractedColors = extractedPalette
            ) {
                // Adaptive layout resizing for smaller screens, compact resolutions and lower Android versions:
                // Rather than squeezing or scattering UI components, adaptively scale the density
                // proportionally so the entire app structure fits compact screens with perfect visual harmony.
                val configuration = LocalConfiguration.current
                val currentDensity = LocalDensity.current
                val screenWidthDp = configuration.screenWidthDp
                val screenHeightDp = configuration.screenHeightDp

                val adaptiveScale = remember(screenWidthDp, screenHeightDp) {
                    val widthScale = if (screenWidthDp < 380) screenWidthDp / 380f else 1.0f
                    val heightScale = if (screenHeightDp < 760) screenHeightDp / 760f else 1.0f
                    minOf(widthScale, heightScale).coerceIn(0.78f, 1.0f)
                }

                val adaptiveDensity = remember(currentDensity, adaptiveScale) {
                    if (adaptiveScale < 0.99f) {
                        Density(
                            density = currentDensity.density * adaptiveScale,
                            fontScale = currentDensity.fontScale * adaptiveScale
                        )
                    } else {
                        currentDensity
                    }
                }

                CompositionLocalProvider(LocalDensity provides adaptiveDensity) {
                    val activeDensityPx = LocalDensity.current.density
                    val liquidGlassBackdropState = rememberLiquidGlassBackdropState()
                    val nowPlayingBackdropState = rememberLiquidGlassBackdropState()
                    val dialogHostState = rememberLiquidGlassDialogHostState()
                    val touchOriginState = remember { LiquidGlassTouchOriginState() }
                    val activeBackdropState = if (isPlayerOpen && currentTrack != null) {
                        nowPlayingBackdropState
                    } else {
                        liquidGlassBackdropState
                    }
                    val nestedScrollConnection = remember(activeDensityPx, liquidGlassBackdropState) {
                        object : NestedScrollConnection {
                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource
                            ): Offset {
                                val isUser = source == NestedScrollSource.UserInput
                                val deltaDownPx = when {
                                    kotlin.math.abs(consumed.y) > 0.01f -> -consumed.y
                                    isUser && available.y > 0f && viewModel.dockCollapseProgress.value > 0f -> -available.y * 0.85f
                                    else -> 0f
                                }
                                if (deltaDownPx != 0f) {
                                    viewModel.onDockScrollDeltaDp(deltaDownPx / activeDensityPx, isUserInput = isUser)
                                    liquidGlassBackdropState.invalidate()
                                }
                                return Offset.Zero
                            }

                            override suspend fun onPreFling(available: Velocity): Velocity {
                                viewModel.onDockReleaseOrFlingDp(-available.y / activeDensityPx)
                                return Velocity.Zero
                            }
                        }
                    }

                    var previousTab by remember { mutableIntStateOf(selectedTab) }
                    val tabVisitCounts = remember { mutableStateMapOf(selectedTab to 1) }

                    LaunchedEffect(selectedTab) {
                        if (selectedTab != previousTab) {
                            tabVisitCounts[selectedTab] = (tabVisitCounts[selectedTab] ?: 0) + 1
                            previousTab = selectedTab
                        }
                    }

                    CompositionLocalProvider(
                        LocalLiquidGlassDialogHost provides dialogHostState,
                        LocalLiquidGlassTouchOrigin provides touchOriginState
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { touchOriginState.updateRootSize(it) }
                            .pointerInput(touchOriginState) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                                        if (down != null) {
                                            touchOriginState.recordTouch(down.position)
                                        }
                                    }
                                }
                            }
                            .nestedScroll(nestedScrollConnection)
                    ) {
                        LiquidGlassBackdropSource(
                            state = liquidGlassBackdropState,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Full-screen opaque base + atmospheric gradient wash recorded into backdrop layer
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(currentBgStyle.backgroundColor)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                currentBgStyle.gradient.first().copy(alpha = 0.55f),
                                                currentBgStyle.gradient[1].copy(alpha = 0.25f),
                                                Color.Transparent
                                            ),
                                            startY = 0f,
                                            endY = 1200f
                                        )
                                    )
                            )

                            val canSwipeTabs = !(selectedTab == 1 && detailView != null) &&
                                !(selectedTab == 1 && selectMode) &&
                                !isPlayerOpen &&
                                !(selectedTab == 2 && settingsBarsExpanded) &&
                                selectedMenuTrack == null &&
                                !showSpeedPitchDialog &&
                                !showSoundStudio &&
                                !dialogHostState.hasActiveOverlays()

                            TabSwipeHost(
                                currentTab = selectedTab,
                                enabled = canSwipeTabs,
                                hapticsEnabled = settings.hapticsEnabled,
                                onSwitchTab = { targetTab -> viewModel.setSelectedTab(targetTab) },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                // Shared Axis X Tab Page Transitions with Staggered Content Entrance
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        sharedAxisXTransitionSpec(
                                            forward = targetState > initialState,
                                            reducedMotion = settings.reducedMotion
                                        )
                                    },
                                    label = "mainTabSharedAxisTransition",
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    val visitKey = tabVisitCounts[page] ?: 0
                                    when (page) {
                                        0 -> HomeScreen(
                                            viewModel = viewModel,
                                            onOpenTrackMenu = { t -> selectedMenuTrack = t },
                                            tabVisitKey = visitKey
                                        )
                                        1 -> LibraryScreen(
                                            viewModel = viewModel,
                                            onOpenTrackMenu = { t -> selectedMenuTrack = t },
                                            tabVisitKey = visitKey
                                        )
                                        2 -> SettingsScreen(
                                            viewModel = viewModel,
                                            tabVisitKey = visitKey
                                        )
                                        3 -> SearchScreen(
                                            viewModel = viewModel,
                                            onOpenTrackMenu = { t -> selectedMenuTrack = t },
                                            tabVisitKey = visitKey
                                        )
                                    }
                                }
                            }
                        }

                        // Adaptive Floating Liquid Glass Dock (isolated scroll state avoids root tree recompositions)
                        if (!isPlayerOpen) {
                            MainBottomDockHost(
                                viewModel = viewModel,
                                backdropState = liquidGlassBackdropState,
                                selectedTab = selectedTab,
                                settingsBarsExpanded = settingsBarsExpanded,
                                currentTrack = currentTrack,
                                isPlaying = isPlaying,
                                selectMode = selectMode,
                                isPlayerOpen = isPlayerOpen,
                                extractedPalette = extractedPalette,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                            )
                        }

                    // Fullscreen Now Playing Overlay
                    AnimatedVisibility(
                        visible = isPlayerOpen && currentTrack != null,
                        enter = slideInVertically(
                            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            initialOffsetY = { it }
                        ) + fadeIn(animationSpec = tween(200)),
                        exit = slideOutVertically(
                            animationSpec = tween(durationMillis = 240, easing = FastOutLinearInEasing),
                            targetOffsetY = { it }
                        ) + fadeOut(animationSpec = tween(180))
                    ) {
                        currentTrack?.let { track ->
                            val playerPositionMs by viewModel.positionMs.collectAsState()
                            val playerDurationMs by viewModel.durationMs.collectAsState()
                            val queueTracks by viewModel.tracks.collectAsState()
                            val serviceQueue by viewModel.playbackQueue.collectAsState()
                            val activeQueue = if (serviceQueue.isNotEmpty()) serviceQueue else queueTracks
                            val playerSleepSec by viewModel.sleepTimerRemainingSec.collectAsState()
                            val playerSleepEnd by viewModel.sleepTimerEndOfTrack.collectAsState()
                            LiquidGlassBackdropSource(
                                state = nowPlayingBackdropState,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                NowPlayingSheet(
                                    track = track,
                                    isPlaying = isPlaying,
                                    positionMs = playerPositionMs,
                                    durationMs = playerDurationMs,
                                    settings = settings,
                                    palette = extractedPalette,
                                    queue = activeQueue,
                                    onTogglePlayPause = { viewModel.togglePlayPause() },
                                    onNext = { viewModel.playNext() },
                                    onPrevious = { viewModel.playPrevious() },
                                    onSeek = { pos -> viewModel.seekTo(pos) },
                                    onToggleFavorite = { viewModel.toggleFavorite(track.id) },
                                    onUpdateSettings = { update -> viewModel.updateSettings(update) },
                                    onDismiss = { viewModel.setPlayerOpen(false) },
                                    onOpenMenu = { selectedMenuTrack = currentTrack ?: track },
                                    onOpenArtist = { artistName ->
                                        viewModel.openArtistDetail(artistName, fromNowPlaying = true)
                                    },
                                    onOpenEqualizer = { viewModel.openSoundStudio() },
                                    onPlayTrack = { selectedTrack ->
                                        val list = activeQueue
                                        val idx = list.indexOfFirst { it.id == selectedTrack.id }
                                        if (idx >= 0) viewModel.playTracks(list, idx)
                                    },
                                    onReorderQueue = { from, to ->
                                        viewModel.reorderQueue(from, to)
                                    },
                                    onRemoveFromQueue = { trackId ->
                                        viewModel.removeFromQueue(trackId)
                                    },
                                    onRestoreQueueTrack = { idx, restored ->
                                        viewModel.restoreTrackToQueue(idx, restored)
                                    },
                                    onMoveQueueTrackToNext = { trackId ->
                                        viewModel.moveQueueTrackToNext(trackId)
                                    },
                                    onSaveQueueAsPlaylist = { name, trackIds ->
                                        viewModel.createPlaylist(name, trackIds)
                                    },
                                    sleepTimerRemainingSec = playerSleepSec,
                                    sleepTimerEndOfTrack = playerSleepEnd,
                                    onStartSleepTimer = { mins -> viewModel.startSleepTimer(mins) },
                                    onToggleSleepTimerEndOfTrack = { enabled -> viewModel.setSleepTimerEndOfTrack(enabled) },
                                    onCancelSleepTimer = { viewModel.cancelSleepTimer() },
                                    trackTransitionDirection = trackTransitionDirection
                                )
                            }
                        }
                    }

                    // Provide active backdrop scene to all floating popups & root overlay host
                    // (mounted OUTSIDE both LiquidGlassBackdropSource boxes to prevent recursive sampling loops).
                    CompositionLocalProvider(
                        LocalLiquidGlassBackdrop provides activeBackdropState,
                        LocalLiquidGlassScene provides activeBackdropState.graphicsLayer
                    ) {
                        // Track Options Modal Bottom Sheet
                        selectedMenuTrack?.let { menuTrack ->
                            val isCurrentTrack = currentTrack?.id == menuTrack.id
                            val track = if (isCurrentTrack && currentTrack != null) currentTrack!! else menuTrack
                            val sheetPositionMs = if (isCurrentTrack) viewModel.positionMs.collectAsState().value else 0L
                            val sheetDurationMs = if (isCurrentTrack) viewModel.durationMs.collectAsState().value else track.durationMs
                            val playlists by viewModel.playlists.collectAsState()
                            val sleepRemainingSec by viewModel.sleepTimerRemainingSec.collectAsState()
                            val sleepEndOfTrack by viewModel.sleepTimerEndOfTrack.collectAsState()
                            TrackActionsSheet(
                                track = track,
                                playlists = playlists,
                                palette = extractedPalette,
                                isCurrentTrack = isCurrentTrack,
                                sheetState = actionSheetState,
                                backdropState = activeBackdropState,
                                sleepTimerRemainingSec = sleepRemainingSec,
                                sleepTimerEndOfTrack = sleepEndOfTrack,
                                onStartSleepTimer = { mins -> viewModel.startSleepTimer(mins) },
                                onToggleSleepTimerEndOfTrack = { enabled -> viewModel.setSleepTimerEndOfTrack(enabled) },
                                onCancelSleepTimer = { viewModel.cancelSleepTimer() },
                                onDismiss = { selectedMenuTrack = null },
                                onPlay = {
                                    val list = viewModel.tracks.value
                                    val idx = list.indexOfFirst { it.id == track.id }
                                    if (idx >= 0) viewModel.playTracks(list, idx)
                                },
                                onAddToPlaylist = { playlistId ->
                                    viewModel.addToPlaylist(playlistId, track.id)
                                },
                                onCreateNewPlaylist = { name ->
                                    viewModel.createPlaylist(name, listOf(track.id))
                                },
                                onOpenAlbum = {
                                    viewModel.openAlbumDetail(track.album, fromNowPlaying = isPlayerOpen)
                                },
                                onOpenArtist = {
                                    viewModel.openArtistDetail(track.artist, fromNowPlaying = isPlayerOpen)
                                },
                                onToggleFavorite = {
                                    viewModel.toggleFavorite(track.id)
                                },
                                onSaveTags = { updated ->
                                    viewModel.requestUpdateTrack(updated)
                                },
                                onDeleteTrack = {
                                    viewModel.requestDeleteTracks(listOf(track.id))
                                },
                                onPlayNext = {
                                    val list = viewModel.tracks.value
                                    val currentIdx = list.indexOfFirst { it.id == currentTrack?.id }
                                    val newQueue = list.toMutableList()
                                    newQueue.remove(track)
                                    if (currentIdx >= 0 && currentIdx < newQueue.size) {
                                        newQueue.add(currentIdx + 1, track)
                                    } else {
                                        newQueue.add(0, track)
                                    }
                                    viewModel.playTracks(newQueue, if (currentIdx >= 0) currentIdx else 0)
                                },
                                onOpenSettings = {
                                    viewModel.setSelectedTab(2)
                                    viewModel.setPlayerOpen(false)
                                },
                                onOpenSpeedPitch = {
                                    selectedMenuTrack = null
                                    showSpeedPitchDialog = true
                                },
                                onOpenLyrics = {
                                    val targetTrack = track
                                    selectedMenuTrack = null
                                    showLyricsDialogForTrack = targetTrack
                                },
                                currentTheme = settings.playerTheme,
                                onSelectTheme = { themeId ->
                                    viewModel.updateSettings { it.copy(playerTheme = themeId) }
                                },
                                isPlaying = isPlaying && isCurrentTrack,
                                positionMs = sheetPositionMs,
                                durationMs = sheetDurationMs,
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onSeek = { pos -> viewModel.seekTo(pos) }
                            )
                        }

                        // Lyrics Dialog opened from Song Popup Menu
                        showLyricsDialogForTrack?.let { lyricsTrack ->
                            val isLyricsTrackCurrent = currentTrack?.id == lyricsTrack.id
                            val lyricsPosMs = if (isLyricsTrackCurrent) viewModel.positionMs.collectAsState().value else 0L
                            val lyricsDurMs = if (isLyricsTrackCurrent) viewModel.durationMs.collectAsState().value else lyricsTrack.durationMs
                            LyricsDialog(
                                track = lyricsTrack,
                                palette = extractedPalette,
                                isPlaying = isPlaying && isLyricsTrackCurrent,
                                positionMs = lyricsPosMs,
                                durationMs = lyricsDurMs,
                                keepScreenOn = settings.keepScreenOnLyrics,
                                onToggleKeepScreenOn = { en -> viewModel.updateSettings { it.copy(keepScreenOnLyrics = en) } },
                                onTogglePlayPause = { if (isLyricsTrackCurrent) viewModel.togglePlayPause() },
                                onSeek = { pos -> if (isLyricsTrackCurrent) viewModel.seekTo(pos) },
                                onDismiss = { showLyricsDialogForTrack = null }
                            )
                        }

                        // Speed & Pitch Studio Modal Sheet
                        if (showSpeedPitchDialog) {
                            SpeedPitchDialog(
                                settings = settings,
                                palette = extractedPalette,
                                onUpdateSettings = { update: (UserSettings) -> UserSettings ->
                                    viewModel.updateSettings(update)
                                },
                                onDismiss = { showSpeedPitchDialog = false }
                            )
                        }

                        // Dedicated Audio Equalizer Engine Window (Sound Studio)
                        if (showSoundStudio) {
                            SoundStudioDialog(
                                viewModel = viewModel.soundStudioViewModel,
                                onDismissRequest = { viewModel.closeSoundStudio() },
                                isDarkTheme = true
                            )
                        }

                        // Root in-window overlay host for all true Liquid Glass dialogs & popup menus
                        LiquidGlassDialogHostLayer(state = dialogHostState)
                    }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun MainBottomDockHost(
    viewModel: MusicViewModel,
    backdropState: LiquidGlassBackdropState,
    selectedTab: Int,
    settingsBarsExpanded: Boolean,
    currentTrack: TrackEntity?,
    isPlaying: Boolean,
    selectMode: Boolean,
    isPlayerOpen: Boolean,
    extractedPalette: ExtractedColors,
    modifier: Modifier = Modifier
) {
    val dockCollapseProgress by viewModel.dockCollapseProgress.collectAsState()
    val isDockActivelyScrubbing by viewModel.isDockActivelyScrubbing.collectAsState()
    val isBottomNavVisible = !(selectedTab == 2 && settingsBarsExpanded)

    AnimatedVisibility(
        visible = isBottomNavVisible,
        enter = slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            initialOffsetY = { it }
        ) + fadeIn(),
        exit = slideOutVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            targetOffsetY = { it }
        ) + fadeOut(),
        modifier = modifier
    ) {
        CompositionLocalProvider(
            LocalLiquidGlassBackdrop provides backdropState,
            LocalLiquidGlassScene provides backdropState.graphicsLayer
        ) {
            AdaptiveBottomDock(
                collapseProgress = dockCollapseProgress,
                isActivelyScrolling = isDockActivelyScrubbing,
                selectedTab = selectedTab,
                onTabSelected = { targetPage ->
                    viewModel.setSelectedTab(targetPage)
                },
                track = currentTrack,
                isPlaying = isPlaying,
                positionMs = 0L,
                durationMs = 0L,
                positionMsFlow = viewModel.positionMs,
                durationMsFlow = viewModel.durationMs,
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onNext = { viewModel.playNext() },
                onPrevious = { viewModel.playPrevious() },
                onOpenPlayer = { viewModel.setPlayerOpen(true) },
                showMiniPlayer = currentTrack != null && !selectMode,
                palette = extractedPalette,
                activeIconColor = extractedPalette.lightAccent,
                navBgColor = extractedPalette.navigationBar,
                bounceTrigger = isPlayerOpen
            )
        }
    }
}
