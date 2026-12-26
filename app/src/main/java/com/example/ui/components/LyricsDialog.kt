package com.example.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.example.ui.glass.LiquidGlassModalOverlay
import com.example.ui.glass.LiquidGlassMorphAnchor
import com.example.ui.glass.LocalLiquidGlassPopupContrast
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.TrackEntity
import com.example.ui.theme.ExtractedPalette
import com.example.ui.theme.AppFontFamily
import com.example.util.Id3LyricsHelper
import com.example.util.LyricLine
import com.example.util.LrcParser
import com.example.util.OnlineLyricsFetcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LyricsDialog(
    track: TrackEntity,
    palette: ExtractedPalette? = null,
    isPlaying: Boolean = false,
    positionMs: Long = 0L,
    durationMs: Long = 0L,
    keepScreenOn: Boolean = false,
    onToggleKeepScreenOn: ((Boolean) -> Unit)? = null,
    onTogglePlayPause: (() -> Unit)? = null,
    onSeek: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val activity = remember(context) {
        var ctx = context
        while (ctx is android.content.ContextWrapper) {
            if (ctx is android.app.Activity) return@remember ctx
            ctx = ctx.baseContext
        }
        null
    }

    DisposableEffect(keepScreenOn) {
        if (keepScreenOn) {
            activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepScreenOn) {
                activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    var lyricsText by remember { mutableStateOf<String?>(null) }
    var syncedLyricsRaw by remember { mutableStateOf<String?>(null) }
    var parsedLyrics by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricsSource by remember { mutableStateOf("Local") }

    var isLoading by remember { mutableStateOf(true) }
    var isSearchingOnline by remember { mutableStateOf(false) }
    var isSavingEmbed by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var isEditing by remember { mutableStateOf(false) }
    var editableLyrics by remember { mutableStateOf("") }
    var viewMode by remember { mutableStateOf("karaoke") } // "karaoke" or "plain"
    var isSingAlongActive by remember { mutableStateOf(false) }

    val audioEngine = remember(context) {
        com.example.soundstudio.SoundStudioAudioEngine.getInstance(context)
    }

    DisposableEffect(audioEngine) {
        onDispose {
            audioEngine.setKaraokeSingAlongMode(false)
        }
    }

    // High response accent styling
    val accent = palette?.lightAccent ?: palette?.primaryColor ?: Color(0xFFFF5722)

    // Per-track synced lyrics timing offset nudge (persisted in SharedPreferences)
    val lyricOffsetPrefs = remember(context) {
        context.getSharedPreferences("parky_lyrics_offsets", Context.MODE_PRIVATE)
    }
    var lyricOffsetMs by remember(track.id) {
        mutableLongStateOf(lyricOffsetPrefs.getLong("offset_${track.id}", 0L))
    }
    fun updateLyricOffset(newOffsetMs: Long) {
        val clamped = newOffsetMs.coerceIn(-15_000L, 15_000L)
        lyricOffsetMs = clamped
        lyricOffsetPrefs.edit().putLong("offset_${track.id}", clamped).apply()
    }

    // Sync live playback position for karaoke highlight
    var currentSeekMs by remember { mutableLongStateOf(positionMs) }

    LaunchedEffect(positionMs) {
        currentSeekMs = positionMs
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            var lastTime = System.currentTimeMillis()
            while (true) {
                delay(120)
                val now = System.currentTimeMillis()
                val delta = now - lastTime
                lastTime = now
                val maxDur = if (durationMs > 0) durationMs else Long.MAX_VALUE
                currentSeekMs = (currentSeekMs + delta).coerceAtMost(maxDur)
            }
        }
    }

    // Load initial lyrics from local cache / sidecar / ID3 tags
    LaunchedEffect(track.id) {
        isLoading = true
        val loaded = Id3LyricsHelper.loadLyrics(context, track)
        lyricsText = loaded.plainLyrics
        syncedLyricsRaw = loaded.syncedLyrics
        lyricsSource = loaded.source

        if (!syncedLyricsRaw.isNullOrBlank()) {
            parsedLyrics = LrcParser.parse(syncedLyricsRaw!!)
            viewMode = "karaoke"
        } else if (!lyricsText.isNullOrBlank() && LrcParser.isLrcFormat(lyricsText!!)) {
            syncedLyricsRaw = lyricsText
            parsedLyrics = LrcParser.parse(lyricsText!!)
            lyricsText = Id3LyricsHelper.stripLrcTimestamps(lyricsText!!)
            viewMode = "karaoke"
        } else if (!lyricsText.isNullOrBlank()) {
            viewMode = "plain"
        }
        isLoading = false
    }

    // Function to search online lyrics from LRCLIB
    fun performOnlineFetch() {
        coroutineScope.launch {
            isSearchingOnline = true
            statusMessage = "Searching LRCLIB for synced & plain lyrics..."
            val result = OnlineLyricsFetcher.fetchLyrics(
                trackName = track.title,
                artistName = track.artist,
                albumName = track.album,
                durationSec = if (track.durationMs > 0) track.durationMs / 1000 else null
            )
            isSearchingOnline = false

            if (result != null) {
                if (!result.syncedLyrics.isNullOrBlank()) {
                    syncedLyricsRaw = result.syncedLyrics
                    parsedLyrics = LrcParser.parse(result.syncedLyrics)
                    lyricsText = result.plainLyrics ?: Id3LyricsHelper.stripLrcTimestamps(result.syncedLyrics)
                    lyricsSource = "LRCLIB (Time Synced)"
                    viewMode = "karaoke"
                    statusMessage = "Synced lyrics found! Tap 'Download & Embed' to save to song."
                } else if (!result.plainLyrics.isNullOrBlank()) {
                    lyricsText = result.plainLyrics
                    syncedLyricsRaw = null
                    parsedLyrics = emptyList()
                    lyricsSource = "LRCLIB (Plain)"
                    viewMode = "plain"
                    statusMessage = "Plain lyrics found! Tap 'Download & Embed' to save to song."
                }
            } else {
                statusMessage = "No online lyrics found for this title and artist."
            }
        }
    }

    // Function to download and embed lyrics into ID3 tags and local cache
    fun performDownloadAndEmbed() {
        coroutineScope.launch {
            isSavingEmbed = true
            val success = Id3LyricsHelper.saveLyrics(
                context = context,
                track = track,
                plainLyrics = lyricsText,
                syncedLyrics = syncedLyricsRaw,
                embedInId3 = true
            )
            isSavingEmbed = false
            if (success) {
                lyricsSource = "Embedded in ID3 Tag & Cache"
                statusMessage = "Lyrics saved and embedded into song ID3 tags successfully!"
                Toast.makeText(context, "Lyrics saved & embedded into song ID3 tags!", Toast.LENGTH_SHORT).show()
            } else {
                statusMessage = "Failed embedding into ID3 tags."
            }
        }
    }

    val hsv = remember(accent) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(accent.toArgb(), arr)
        arr
    }
    val bgGradient = remember(hsv) {
        val h = hsv[0]
        Brush.verticalGradient(
            listOf(
                Color.hsv(h, 0.85f, 0.40f, 0.96f),
                Color.hsv(h, 0.92f, 0.18f, 0.98f),
                Color(0xFF0D0F16),
                Color(0xFF07080B)
            )
        )
    }

    LiquidGlassModalOverlay(
        onDismissRequest = onDismiss,
        anchor = LiquidGlassMorphAnchor.Center,
        cornerRadius = 30.dp,
        tintColor = Color.hsv(hsv[0], 0.65f, 0.14f),
        accentColor = accent,
        fallbackBrush = bgGradient,
        fallbackBorderColor = Color.White.copy(alpha = 0.16f),
        cardModifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.88f)
    ) { requestDismiss ->
        val glassContrast = LocalLiquidGlassPopupContrast.current
        val readableAccent = glassContrast.readableAccent(accent)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 16.dp)
        ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Bar
                    val micBgColor by animateColorAsState(
                        targetValue = if (isSingAlongActive) readableAccent else readableAccent.copy(alpha = 0.22f),
                        animationSpec = tween(durationMillis = 200),
                        label = "micBgColor"
                    )
                    val micIconTint by animateColorAsState(
                        targetValue = if (isSingAlongActive) Color.Black else readableAccent,
                        animationSpec = tween(durationMillis = 200),
                        label = "micIconTint"
                    )
                    val micPulseScale = if (isSingAlongActive) {
                        val pulseTransition = rememberInfiniteTransition(label = "singAlongPulse")
                        val pulse by pulseTransition.animateFloat(
                            initialValue = 1.0f,
                            targetValue = 1.08f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "micPulseScale"
                        )
                        pulse
                    } else {
                        1.0f
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .testTag("lyrics_mic_sing_along_button")
                                    .semantics {
                                        contentDescription = if (isSingAlongActive) {
                                            "Disable Karaoke Sing-Along Mode"
                                        } else {
                                            "Enable Karaoke Sing-Along Mode"
                                        }
                                    }
                                    .clickable(role = Role.Button) {
                                        val nextState = !isSingAlongActive
                                        isSingAlongActive = nextState
                                        audioEngine.setKaraokeSingAlongMode(nextState)
                                        statusMessage = if (nextState) {
                                            "Sing-Along Mode ON \u2022 Lead vocals softened & stage ambience active"
                                        } else {
                                            "Sing-Along Mode OFF \u2022 Original studio mix restored"
                                        }
                                        Toast.makeText(
                                            context,
                                            if (nextState) "Sing-Along Mode: ON" else "Sing-Along Mode: OFF",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .scale(micPulseScale)
                                        .clip(CircleShape)
                                        .background(micBgColor)
                                        .border(
                                            width = if (isSingAlongActive) 1.5.dp else 1.dp,
                                            color = if (isSingAlongActive) glassContrast.primaryText.copy(alpha = 0.75f) else readableAccent.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = if (isSingAlongActive) {
                                            "Sing-Along Mode Active"
                                        } else {
                                            "Toggle Sing-Along Mode"
                                        },
                                        tint = micIconTint,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    fontFamily = AppFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.3.sp,
                                    color = glassContrast.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = track.artist.ifBlank { "Unknown Artist" },
                                        fontFamily = AppFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        letterSpacing = 0.3.sp,
                                        color = glassContrast.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isSingAlongActive) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(accent.copy(alpha = 0.25f))
                                                .border(0.6.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "SING-ALONG",
                                                fontFamily = AppFontFamily,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = accent,
                                                maxLines = 1
                                            )
                                        }
                                    } else if (lyricsSource.isNotBlank()) {
                                        Text(
                                            text = " \u2022 $lyricsSource",
                                            fontFamily = AppFontFamily,
                                            fontSize = 11.sp,
                                            color = accent.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (onToggleKeepScreenOn != null) {
                                val keepAwakeBg by animateColorAsState(
                                    targetValue = if (keepScreenOn) readableAccent.copy(alpha = 0.28f) else glassContrast.iconButtonBg,
                                    animationSpec = tween(durationMillis = 180),
                                    label = "keepAwakeBg"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .testTag("lyrics_keep_screen_on_button")
                                        .clickable(role = Role.Button) {
                                            val newState = !keepScreenOn
                                            onToggleKeepScreenOn(newState)
                                            Toast.makeText(
                                                context,
                                                if (newState) "Screen stay awake: ON" else "Screen stay awake: OFF",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(keepAwakeBg)
                                            .border(
                                                width = 0.8.dp,
                                                color = if (keepScreenOn) readableAccent.copy(alpha = 0.65f) else glassContrast.subtleBorder,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Keep Screen On",
                                            tint = if (keepScreenOn) readableAccent else glassContrast.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .testTag("lyrics_close_button")
                                    .clickable(role = Role.Button, onClick = requestDismiss),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(
                                            width = 0.8.dp,
                                            color = Color.White.copy(alpha = 0.16f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Mode Switcher & Online Fetch Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Segmented Mode Switcher (Karaoke vs Plain)
                        if (parsedLyrics.isNotEmpty() && !isEditing) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (viewMode == "karaoke") accent else Color.Transparent)
                                        .clickable { viewMode = "karaoke" }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Karaoke (Synced)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = AppFontFamily,
                                        color = if (viewMode == "karaoke") Color.Black else Color.White.copy(alpha = 0.75f)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (viewMode == "plain") accent else Color.Transparent)
                                        .clickable { viewMode = "plain" }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Plain Text",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = AppFontFamily,
                                        color = if (viewMode == "plain") Color.Black else Color.White.copy(alpha = 0.75f)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        // Action Buttons: Online Fetch & Embed
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Online Fetch Button
                            IconButton(
                                onClick = { performOnlineFetch() },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.10f))
                            ) {
                                if (isSearchingOnline) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = accent,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search Online Lyrics",
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Download & Embed in ID3 Tags Button
                            if ((!lyricsText.isNullOrBlank() || parsedLyrics.isNotEmpty()) && !isEditing) {
                                IconButton(
                                    onClick = { performDownloadAndEmbed() },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                ) {
                                    if (isSavingEmbed) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = accent,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDownload,
                                            contentDescription = "Download & Embed in ID3 Tags",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Status Message Alert Banner
                    if (!statusMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = statusMessage!!,
                                fontSize = 12.sp,
                                fontFamily = AppFontFamily,
                                color = Color.White.copy(alpha = 0.90f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Main Content Body
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = accent)
                        } else if (isEditing) {
                            // Edit / Add Lyrics Form
                            Column(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    text = "Enter or Paste Lyrics (Supports [mm:ss.xx] synced format):",
                                    fontFamily = AppFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = editableLyrics,
                                    onValueChange = { editableLyrics = it },
                                    placeholder = {
                                        Text(
                                            "Paste lyrics or LRC time-synced lyrics...",
                                            color = Color.White.copy(alpha = 0.35f),
                                            fontFamily = AppFontFamily,
                                            fontSize = 14.sp
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = accent,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        cursorColor = accent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { isEditing = false }) {
                                        Text("Cancel", color = Color.White.copy(alpha = 0.70f))
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            val trimmed = editableLyrics.trim()
                                            if (trimmed.isNotEmpty()) {
                                                if (LrcParser.isLrcFormat(trimmed)) {
                                                    syncedLyricsRaw = trimmed
                                                    parsedLyrics = LrcParser.parse(trimmed)
                                                    lyricsText = Id3LyricsHelper.stripLrcTimestamps(trimmed)
                                                    viewMode = "karaoke"
                                                } else {
                                                    lyricsText = trimmed
                                                    syncedLyricsRaw = null
                                                    parsedLyrics = emptyList()
                                                    viewMode = "plain"
                                                }
                                                performDownloadAndEmbed()
                                            } else {
                                                coroutineScope.launch {
                                                    Id3LyricsHelper.removeLyrics(context, track)
                                                    lyricsText = null
                                                    syncedLyricsRaw = null
                                                    parsedLyrics = emptyList()
                                                }
                                            }
                                            isEditing = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                                    ) {
                                        Text("Save & Embed", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else if (viewMode == "karaoke" && parsedLyrics.isNotEmpty()) {
                            // Karaoke Synced Lyrics Display
                            val listState = rememberLazyListState()

                            // Calculate active lyric line based on current playback timestamp + timing offset nudge
                            val activeIndex by remember(parsedLyrics, lyricOffsetMs) {
                                derivedStateOf {
                                    val effectiveMs = currentSeekMs + lyricOffsetMs
                                    val idx = parsedLyrics.indexOfLast { it.timeMs <= effectiveMs }
                                    if (idx >= 0) idx else 0
                                }
                            }

                            // Smoothly auto-scroll to keep active singing line centered
                            LaunchedEffect(activeIndex) {
                                if (parsedLyrics.isNotEmpty() && activeIndex in parsedLyrics.indices) {
                                    listState.animateScrollToItem(
                                        index = (activeIndex - 2).coerceAtLeast(0)
                                    )
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                // Subtle timing offset nudge bar for mistimed LRC files
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val offsetLabel = if (lyricOffsetMs == 0L) "Sync 0.0s"
                                    else String.format(
                                        java.util.Locale.US,
                                        "Sync %+.1fs",
                                        lyricOffsetMs / 1000f
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.07f),
                                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            TextButton(
                                                onClick = { updateLyricOffset(lyricOffsetMs - 500L) },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .padding(vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "-0.5s",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = AppFontFamily,
                                                    color = Color.White.copy(alpha = 0.85f)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable(enabled = lyricOffsetMs != 0L) {
                                                        updateLyricOffset(0L)
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = offsetLabel,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = AppFontFamily,
                                                    color = if (lyricOffsetMs != 0L) accent else Color.White.copy(alpha = 0.65f)
                                                )
                                            }
                                            TextButton(
                                                onClick = { updateLyricOffset(lyricOffsetMs + 500L) },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .padding(vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "+0.5s",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = AppFontFamily,
                                                    color = Color.White.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }
                                }

                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentPadding = PaddingValues(vertical = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    itemsIndexed(parsedLyrics) { index, line ->
                                        val isActive = index == activeIndex
                                        val isPast = index < activeIndex

                                        val textColor by animateColorAsState(
                                            targetValue = if (isActive) accent else if (isPast) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.75f),
                                            animationSpec = spring(stiffness = Spring.StiffnessLow),
                                            label = "lyricTextColor"
                                        )

                                        val scale by animateFloatAsState(
                                            targetValue = if (isActive) 1.08f else 1.0f,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "lyricScale"
                                        )

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .scale(scale)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    if (isActive) accent.copy(alpha = 0.18f) else Color.Transparent
                                                )
                                                .clickable {
                                                    val targetMs = (line.timeMs - lyricOffsetMs).coerceAtLeast(0L)
                                                    currentSeekMs = targetMs
                                                    onSeek?.invoke(targetMs)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = line.text,
                                                fontFamily = AppFontFamily,
                                                fontSize = if (isActive) 19.5.sp else 16.sp,
                                                lineHeight = if (isActive) 26.sp else 22.sp,
                                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                                letterSpacing = 0.4.sp,
                                                textAlign = TextAlign.Center,
                                                color = textColor
                                            )
                                            if (isActive) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = LrcParser.formatTime(line.timeMs),
                                                    fontSize = 11.sp,
                                                    fontFamily = AppFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent.copy(alpha = 0.80f)
                                                )
                                            }
                                        }
                                        }
                                    }
                                }
                            }
                        } else if (!lyricsText.isNullOrBlank()) {
                            // Plain Text Lyrics Display
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = lyricsText!!,
                                    fontFamily = AppFontFamily,
                                    fontSize = 16.5.sp,
                                    lineHeight = 28.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.45.sp,
                                    textAlign = TextAlign.Center,
                                    color = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = 8.dp)
                                )
                            }
                        } else {
                            // Empty State: Option to search online or add manually
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "No Lyrics Found in ID3 Tags",
                                    fontFamily = AppFontFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Fetch online synced lyrics with karaoke style or embed ID3 tags directly into this song.",
                                    fontFamily = AppFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = Color.White.copy(alpha = 0.65f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Button(
                                        onClick = { performOnlineFetch() },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Fetch Online Lyrics", fontFamily = AppFontFamily, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            editableLyrics = ""
                                            isEditing = true
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Add Manually", fontFamily = AppFontFamily, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Bottom Control Bar: Karaoke Playback Scrubber / Action buttons
                    if (!isEditing && (!lyricsText.isNullOrBlank() || parsedLyrics.isNotEmpty())) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // If Karaoke mode is active, show mini scrubber
                            if (viewMode == "karaoke" && parsedLyrics.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = LrcParser.formatTime(currentSeekMs),
                                        fontSize = 12.sp,
                                        fontFamily = AppFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.65f)
                                    )

                                    val maxDuration = if (durationMs > 0) durationMs else (parsedLyrics.lastOrNull()?.timeMs ?: 180000L) + 10000L
                                    val progressFraction = (currentSeekMs.toFloat() / maxDuration.toFloat()).coerceIn(0f, 1f)

                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 10.dp)
                                            .height(28.dp)
                                            .pointerInput(maxDuration) {
                                                detectTapGestures { offset ->
                                                    val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                                                    currentSeekMs = (fraction * maxDuration).toLong()
                                                    onSeek?.invoke(currentSeekMs)
                                                }
                                            }
                                            .pointerInput(maxDuration) {
                                                detectHorizontalDragGestures(
                                                    onDragEnd = { onSeek?.invoke(currentSeekMs) },
                                                    onHorizontalDrag = { change, _ ->
                                                        change.consume()
                                                        val fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                                                        currentSeekMs = (fraction * maxDuration).toLong()
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        // Inactive track capsule
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.15f))
                                        )
                                        // Active track capsule
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction = progressFraction)
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                    }

                                    Text(
                                        text = LrcParser.formatTime(maxDuration),
                                        fontSize = 12.sp,
                                        fontFamily = AppFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                }
                            }

                            // Footer Buttons: Edit, Remove, Karaoke controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            Id3LyricsHelper.removeLyrics(context, track)
                                            lyricsText = null
                                            syncedLyricsRaw = null
                                            parsedLyrics = emptyList()
                                            statusMessage = "Lyrics removed."
                                        }
                                    }
                                ) {
                                    Text("Remove", color = Color.Red.copy(alpha = 0.80f), fontSize = 13.sp, fontFamily = AppFontFamily)
                                }

                                if (viewMode == "karaoke" && onTogglePlayPause != null) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val newPos = (currentSeekMs - 5000L).coerceAtLeast(0L)
                                                currentSeekMs = newPos
                                                onSeek?.invoke(newPos)
                                            },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.08f))
                                        ) {
                                            Icon(Icons.Rounded.FastRewind, contentDescription = "Rewind 5s", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }

                                        IconButton(
                                            onClick = { onTogglePlayPause() },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        ) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause" else "Play",
                                                tint = Color.Black,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                val maxDuration = if (durationMs > 0) durationMs else Long.MAX_VALUE
                                                val newPos = (currentSeekMs + 5000L).coerceAtMost(maxDuration)
                                                currentSeekMs = newPos
                                                onSeek?.invoke(newPos)
                                            },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.08f))
                                        ) {
                                            Icon(Icons.Rounded.FastForward, contentDescription = "Forward 5s", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        editableLyrics = syncedLyricsRaw ?: lyricsText ?: ""
                                        isEditing = true
                                    },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.60f))
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit", color = accent, fontSize = 13.sp, fontFamily = AppFontFamily)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
