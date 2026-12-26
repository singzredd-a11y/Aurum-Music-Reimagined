package com.example.ui.lockscreen

import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import coil.compose.rememberAsyncImagePainter
import com.example.data.model.TrackEntity
import com.example.data.repository.MusicRepository
import com.example.player.AudioPlaybackService
import com.example.ui.components.ArtworkImage
import com.example.ui.components.bounceClick
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.ExtractedColors
import com.example.ui.theme.MaterialYouColorExtractor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class LockScreenActivity : ComponentActivity() {

    private var playbackService: AudioPlaybackService? = null
    private var isBound = false

    private val _serviceTrack = MutableStateFlow<TrackEntity?>(null)
    private val _serviceIsPlaying = MutableStateFlow(false)
    private val _servicePosition = MutableStateFlow(0L)
    private val _serviceDuration = MutableStateFlow(0L)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as AudioPlaybackService.LocalBinder
            val s = binder.getService()
            playbackService = s
            isBound = true

            // Observe states
            lifecycleScopeLaunch {
                s.currentTrack.collect { _serviceTrack.value = it }
            }
            lifecycleScopeLaunch {
                s.isPlaying.collect { _serviceIsPlaying.value = it }
            }
            lifecycleScopeLaunch {
                s.positionMs.collect { _servicePosition.value = it }
            }
            lifecycleScopeLaunch {
                s.durationMs.collect { _serviceDuration.value = it }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playbackService = null
            isBound = false
        }
    }

    private fun lifecycleScopeLaunch(block: suspend () -> Unit) {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
            block()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setupLockscreenFlags()

        // Bind to AudioPlaybackService
        val intent = Intent(this, AudioPlaybackService::class.java)
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)

        val repository = MusicRepository(applicationContext)

        setContent {
            val currentTrack by _serviceTrack.collectAsState()
            val isPlaying by _serviceIsPlaying.collectAsState()
            val positionMs by _servicePosition.collectAsState()
            val durationMs by _serviceDuration.collectAsState()
            val settings by repository.settings.collectAsState()
            val scope = rememberCoroutineScope()

            var dynamicColors by remember {
                mutableStateOf(MaterialYouColorExtractor.getProceduralColors("Default", null))
            }

            LaunchedEffect(currentTrack) {
                val t = currentTrack
                if (t != null) {
                    val c = MaterialYouColorExtractor.getColors(
                        this@LockScreenActivity,
                        t.artworkPath,
                        t.title,
                        fallbackKey = t.filePath ?: t.contentUri
                    )
                    dynamicColors = c
                }
            }

            LockScreenUI(
                track = currentTrack,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                colors = dynamicColors,
                playbackMode = settings.playbackMode,
                onClose = {
                    dismissLockscreen()
                },
                onTogglePlayPause = {
                    playbackService?.togglePlayPause()
                },
                onNext = {
                    playbackService?.playNext()
                },
                onPrevious = {
                    playbackService?.playPrevious()
                },
                onSeek = { pos ->
                    playbackService?.seekTo(pos)
                },
                onToggleShuffle = {
                    val currentMode = settings.playbackMode
                    val newMode = if (currentMode == "Shuffle" || currentMode == "Shuffle & Repeat") "Normal" else "Shuffle"
                    scope.launch {
                        repository.updateSettings { it.copy(playbackMode = newMode) }
                        playbackService?.updateSettings(settings.copy(playbackMode = newMode))
                    }
                },
                onToggleRepeat = {
                    val currentMode = settings.playbackMode
                    val newMode = when (currentMode) {
                        "Repeat All" -> "Repeat One"
                        "Repeat One" -> "Normal"
                        else -> "Repeat All"
                    }
                    scope.launch {
                        repository.updateSettings { it.copy(playbackMode = newMode) }
                        playbackService?.updateSettings(settings.copy(playbackMode = newMode))
                    }
                },
                onToggleFavorite = {
                    val t = currentTrack ?: return@LockScreenUI
                    scope.launch {
                        repository.toggleFavorite(t.id)
                        playbackService?.updateTrackFavorite(t.id)
                    }
                }
            )
        }
    }

    private fun setupLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    private fun dismissLockscreen() {
        finish()
    }

    override fun onDestroy() {
        if (isBound) {
            try {
                unbindService(serviceConnection)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            isBound = false
        }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockScreenUI(
    track: TrackEntity?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    colors: ExtractedColors,
    playbackMode: String,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val accentColor = colors.accentColor
    val primaryColor = colors.primaryColor
    val effectiveDuration = if (durationMs > 0) durationMs else track?.durationMs ?: 0L

    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }

    val currentFraction = if (effectiveDuration > 0) {
        (positionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val displayFraction = if (isSeeking) seekFraction else currentFraction

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D14))
    ) {
        // 1. Transparent Blurred Artwork Background (supports local files, content URIs & embedded art)
        if (track != null) {
            com.example.ui.components.ArtworkImage(
                artworkPath = track.artworkPath,
                fallbackFilePath = track.filePath,
                fallbackContentUri = track.contentUri,
                cornerRadius = 0.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(60.dp)
            )
        }

        // Frosted Glass Scrim Overlays
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.65f),
                            Color(0xFF101018).copy(alpha = 0.75f),
                            Color.Black.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        // Main Lockscreen Content Column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: "Parky Player" Tag + Close Icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Parky Player Tag
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "PARKY PLAYER",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = Color.White
                        )
                    }
                }

                // Close Button
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Lockscreen",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Center Artwork: Rounded Square Artwork with glowing shadow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(28.dp),
                            spotColor = accentColor.copy(alpha = 0.6f),
                            ambientColor = Color.Black
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
                ) {
                    if (track != null) {
                        ArtworkImage(
                            artworkPath = track.artworkPath,
                            fallbackFilePath = track.filePath,
                            fallbackContentUri = track.contentUri,
                            size = 280.dp,
                            cornerRadius = 28.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF1E1E2C)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(72.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Track Details & Favorite
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = track?.title ?: "No Track Playing",
                        style = androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = track?.artist ?: "Parky Music",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 15.sp
                        ),
                        color = primaryColor.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                ) {
                    val isFav = track?.isFavorite == true
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFav) Color(0xFFFF3B56) else Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Dynamic Material You Capsule Progress Bar & Timestamps
            val safeDuration = effectiveDuration.coerceAtLeast(1L)
            val currentPos = if (isSeeking) (seekFraction * safeDuration).toLong() else positionMs
            val progressFrac = if (safeDuration > 0) (currentPos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f) else 0f

            val animatedTrackHeight by animateDpAsState(
                targetValue = if (isSeeking) 10.dp else 8.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "lockTrackExpansion"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val w = size.width.toFloat()
                                if (w > 0f) {
                                    val targetFrac = (offset.x / w).coerceIn(0f, 1f)
                                    val targetMs = (targetFrac * safeDuration).toLong()
                                    onSeek(targetMs)
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isSeeking = true
                                    seekFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                },
                                onDragEnd = {
                                    isSeeking = false
                                    onSeek((seekFraction * safeDuration).toLong())
                                },
                                onDragCancel = {
                                    isSeeking = false
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    seekFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                }
                            )
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    val isDarkAccent = ColorUtils.calculateLuminance(accentColor.toArgb()) < 0.25

                    // Inactive background capsule track in dynamic Material You extracted colors
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(animatedTrackHeight)
                            .clip(CircleShape)
                            .background(
                                if (isDarkAccent) accentColor.copy(alpha = 0.22f)
                                else accentColor.copy(alpha = 0.18f)
                            )
                    )

                    // Active filled smooth capsule progress track with dynamic Material You extracted colors
                    if (progressFrac > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFrac)
                                .height(animatedTrackHeight)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            accentColor.copy(alpha = 0.85f),
                                            accentColor
                                        )
                                    )
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTime(currentPos),
                        fontSize = 12.sp,
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                    Text(
                        text = formatTime(effectiveDuration),
                        fontSize = 12.sp,
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.60f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val infiniteTransition = rememberInfiniteTransition(label = "lockPlayAuraTransition")
            val auraPulse by infiniteTransition.animateFloat(
                initialValue = 0.96f,
                targetValue = 1.08f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "lockAuraPulse"
            )

            // Modern Liquid Droplet Styled Playback Control Buttons (Fast forward & rewind removed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Shuffle Button: Liquid glass pebble
                val isShuffle = playbackMode == "Shuffle" || playbackMode == "Shuffle & Repeat"
                Surface(
                    onClick = onToggleShuffle,
                    shape = RoundedCornerShape(16.dp),
                    color = if (isShuffle) accentColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(
                        1.dp,
                        if (isShuffle) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier
                        .size(46.dp)
                        .bounceClick(scaleDown = 0.88f, onClick = onToggleShuffle)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (isShuffle) accentColor else Color.White.copy(alpha = 0.70f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Previous Button: Liquid glass pebble with single modern directional arrow
                Surface(
                    onClick = onPrevious,
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(
                        1.2.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.10f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .size(62.dp)
                        .bounceClick(scaleDown = 0.86f, onClick = onPrevious)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous Track",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Play / Pause Button: Large organic liquid droplet pebble with breathing aura & glossy reflection
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(96.dp)
                ) {
                    if (isPlaying) {
                        Box(
                            modifier = Modifier
                                .size(114.dp)
                                .scale(auraPulse)
                                .blur(18.dp)
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = 0.55f),
                                            primaryColor.copy(alpha = 0.30f),
                                            Color.Transparent
                                        )
                                    ),
                                    shape = CircleShape
                                )
                        )
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        shape = RoundedCornerShape(28.dp),
                        color = accentColor,
                        shadowElevation = 16.dp,
                        border = BorderStroke(
                            1.5.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    accentColor.copy(alpha = 0.60f),
                                    Color.White.copy(alpha = 0.20f)
                                )
                            )
                        ),
                        modifier = Modifier
                            .size(82.dp)
                            .bounceClick(scaleDown = 0.88f, onClick = onTogglePlayPause)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = 0.45f),
                                            accentColor,
                                            accentColor.copy(alpha = 0.90f)
                                        )
                                    )
                                )
                        ) {
                            // Glossy top reflection
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(41.dp)
                                    .align(Alignment.TopCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.32f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            val iconTint = if (ColorUtils.calculateLuminance(accentColor.toArgb()) > 0.55) {
                                Color(0xFF0F172A)
                            } else {
                                Color.White
                            }

                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = iconTint,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }
                }

                // Next Button: Liquid glass pebble with single modern directional arrow
                Surface(
                    onClick = onNext,
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(
                        1.2.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.10f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .size(62.dp)
                        .bounceClick(scaleDown = 0.86f, onClick = onNext)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Next Track",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Repeat Button: Liquid glass pebble
                val isRepeat = playbackMode == "Repeat All" || playbackMode == "Repeat One"
                Surface(
                    onClick = onToggleRepeat,
                    shape = RoundedCornerShape(16.dp),
                    color = if (isRepeat) accentColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(
                        1.dp,
                        if (isRepeat) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier
                        .size(46.dp)
                        .bounceClick(scaleDown = 0.88f, onClick = onToggleRepeat)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = if (playbackMode == "Repeat One") Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat Mode",
                            tint = if (isRepeat) accentColor else Color.White.copy(alpha = 0.70f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSec / 60
    val seconds = totalSec % 60
    return "%d:%02d".format(minutes, seconds)
}
