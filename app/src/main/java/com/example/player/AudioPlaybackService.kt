package com.example.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.example.MainActivity
import com.example.R
import com.example.data.model.TrackEntity
import com.example.data.model.UserSettings
import com.example.data.repository.MusicRepository
import com.example.soundstudio.SoundStudioAudioEngine
import com.example.ui.lockscreen.LockScreenActivity
import com.example.ui.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class AudioPlaybackService : Service() {

    private val binder = LocalBinder()
    private var mediaPlayer: MediaPlayer? = null
    private var mediaSessionCompat: MediaSessionCompat? = null
    private val soundStudioEngine by lazy { SoundStudioAudioEngine.getInstance(this) }

    private val audioManager by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    private var audioFocusRequest: AudioFocusRequest? = null
    private var resumeOnFocusGain = false
    private var isDucked = false
    private var isNoisyReceiverRegistered = false
    private var isSystemReceiverRegistered = false
    private var pausedByZeroVolume = false

    private var volumeScale: Float = 1.0f
    private var fadeJob: Job? = null

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                pause(fade = false)
            }
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                "android.media.VOLUME_CHANGED_ACTION" -> {
                    val streamVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    if (userSettings.pauseOnZeroVolume) {
                        if (streamVol == 0 && _isPlaying.value) {
                            pausedByZeroVolume = true
                            pause(fade = userSettings.audioFadeMs > 0)
                        } else if (streamVol > 0 && !_isPlaying.value && pausedByZeroVolume) {
                            pausedByZeroVolume = false
                            resume(fade = userSettings.audioFadeMs > 0)
                        }
                    }
                }
                Intent.ACTION_SCREEN_OFF -> {
                    if (userSettings.lockscreenOverlay && (_isPlaying.value || _currentTrack.value != null)) {
                        try {
                            val lockIntent = Intent(context, LockScreenActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                            context.startActivity(lockIntent)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        }
    }

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (isDucked) {
                    try {
                        mediaPlayer?.setVolume(1.0f, 1.0f)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    isDucked = false
                }
                if (resumeOnFocusGain) {
                    resumeOnFocusGain = false
                    resume()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                // Lower volume for incoming short notifications or navigation voice prompts
                try {
                    mediaPlayer?.setVolume(0.2f, 0.2f)
                    isDucked = true
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                // Temporary loss e.g. incoming phone call, alarm, or assistant query
                if (_isPlaying.value) {
                    resumeOnFocusGain = true
                    pause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                // Permanent loss e.g. user started playback in another app
                resumeOnFocusGain = false
                pause()
                abandonAudioFocus()
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(audioAttributes)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()
            audioFocusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusChangeListener)
        }
    }

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    private val _currentTrack = MutableStateFlow<TrackEntity?>(null)
    val currentTrack: StateFlow<TrackEntity?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _audioSessionId = MutableStateFlow(0)
    val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

    private val _queue = MutableStateFlow<List<TrackEntity>>(emptyList())
    val queue: StateFlow<List<TrackEntity>> = _queue.asStateFlow()

    private val _sleepTimerRemainingSec = MutableStateFlow<Int?>(null)
    val sleepTimerRemainingSec: StateFlow<Int?> = _sleepTimerRemainingSec.asStateFlow()

    private val _sleepTimerEndOfTrack = MutableStateFlow(false)
    val sleepTimerEndOfTrack: StateFlow<Boolean> = _sleepTimerEndOfTrack.asStateFlow()

    private var sleepTimerJob: Job? = null

    private var playlistQueue: List<TrackEntity> = emptyList()
    private var currentIndex: Int = -1
    private var shuffledIndices: MutableList<Int> = mutableListOf()
    private var shuffleCursor: Int = -1
    private val playbackHistory = ArrayDeque<Int>()
    private var userSettings: UserSettings = UserSettings()

    private var stereoBalance: Float = 0.5f

    fun setStereoBalance(balance: Float) {
        stereoBalance = balance.coerceIn(0f, 1f)
        applyStereoBalance()
    }

    private fun applyStereoBalance(scale: Float = volumeScale) {
        volumeScale = scale.coerceIn(0f, 1f)
        val player = mediaPlayer ?: return
        try {
            val left = if (stereoBalance <= 0.5f) 1.0f else ((1.0f - stereoBalance) * 2f).coerceIn(0f, 1f)
            val right = if (stereoBalance >= 0.5f) 1.0f else (stereoBalance * 2f).coerceIn(0f, 1f)
            player.setVolume(left * volumeScale, right * volumeScale)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private var progressUpdateJob: Job? = null
    private var cachedArtworkTrackId: String? = null
    private var cachedArtworkPath: String? = null
    private var cachedArtworkBitmap: Bitmap? = null
    private var lastMetadataTrackId: String? = null
    private var lastMetadataArtworkPath: String? = null

    inner class LocalBinder : Binder() {
        fun getService(): AudioPlaybackService = this@AudioPlaybackService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        try {
            val ssPrefs = getSharedPreferences("sound_studio_prefs", Context.MODE_PRIVATE)
            stereoBalance = ssPrefs.getFloat("ss_volume_balance", 0.5f)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        createNotificationChannel()
        initMediaSession()
        try {
            registerReceiver(
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            )
            isNoisyReceiverRegistered = true
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            val sysFilter = IntentFilter().apply {
                addAction("android.media.VOLUME_CHANGED_ACTION")
                addAction(Intent.ACTION_SCREEN_OFF)
            }
            registerReceiver(systemReceiver, sysFilter)
            isSystemReceiverRegistered = true
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> resume()
            ACTION_PAUSE -> pause()
            ACTION_TOGGLE -> togglePlayPause()
            ACTION_PREVIOUS -> playPrevious()
            ACTION_NEXT -> playNext()
            ACTION_UPDATE_SETTINGS -> {
                val repo = MusicRepository(applicationContext)
                updateSettings(repo.settings.value)
                updateWidgets()
            }
            ACTION_TOGGLE_FAVORITE -> {
                val cur = _currentTrack.value
                if (cur != null) {
                    serviceScope.launch {
                        val repo = MusicRepository(applicationContext)
                        repo.toggleFavorite(cur.id)
                        updateTrackFavorite(cur.id)
                        updateWidgets()
                    }
                }
            }
            ACTION_STOP -> {
                pause(fade = false)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
            }
        }
        return START_STICKY
    }

    private fun initMediaSession() {
        mediaSessionCompat = MediaSessionCompat(this, "ParkyAudioPlayback").apply {
            setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                        MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() { resume() }
                override fun onPause() { pause() }
                override fun onSkipToNext() { playNext() }
                override fun onSkipToPrevious() { playPrevious() }
                override fun onSeekTo(pos: Long) { seekTo(pos) }
                override fun onStop() { pause() }
            })
            isActive = true
        }
    }

    private var lastAppliedSpeed = -1f
    private var lastAppliedPitch = -1f
    private var lastAppliedPitchCorrection: Boolean? = null

    fun updateSettings(settings: UserSettings) {
        val oldMode = this.userSettings.playbackMode
        this.userSettings = settings
        soundStudioEngine.applyUserSettings(settings)

        if ((settings.playbackMode == "Shuffle" || settings.playbackMode == "Shuffle & Repeat") &&
            (oldMode != "Shuffle" && oldMode != "Shuffle & Repeat")
        ) {
            generateShuffleOrder(currentIndex)
        }

        mediaPlayer?.let { player ->
            applyPlaybackParams(player, settings)
        }
        if (_currentTrack.value != null) {
            updateWidgets()
        }
    }

    fun updateTrackFavorite(trackId: String, isFavorite: Boolean? = null) {
        val current = _currentTrack.value
        if (current != null && current.id == trackId) {
            val newFav = isFavorite ?: !current.isFavorite
            _currentTrack.value = current.copy(isFavorite = newFav)
        }
        if (playlistQueue.isNotEmpty()) {
            playlistQueue = playlistQueue.map {
                if (it.id == trackId) it.copy(isFavorite = isFavorite ?: !it.isFavorite) else it
            }
        }
        updateWidgets()
    }

    private fun generateShuffleOrder(startingIndex: Int) {
        if (playlistQueue.isEmpty()) return
        val indices = (0 until playlistQueue.size).toMutableList()
        if (startingIndex in indices.indices) {
            indices.remove(startingIndex)
            indices.shuffle()
            shuffledIndices = (mutableListOf(startingIndex) + indices).toMutableList()
            shuffleCursor = 0
        } else {
            indices.shuffle()
            shuffledIndices = indices
            shuffleCursor = 0
        }
    }

    fun applyPlaybackParams(player: MediaPlayer, settings: UserSettings, force: Boolean = false) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val speed = settings.speedRate.coerceIn(0.5f, 2.0f)
                val rawPitch = settings.pitchRatio.coerceIn(0.5f, 2.0f)

                val effectivePitch = if (settings.pitchCorrection) {
                    rawPitch
                } else {
                    (rawPitch * speed).coerceIn(0.5f, 2.0f)
                }

                if (!force && speed == lastAppliedSpeed && effectivePitch == lastAppliedPitch && settings.pitchCorrection == lastAppliedPitchCorrection) {
                    return
                }

                val params = PlaybackParams().apply {
                    this.speed = speed
                    this.pitch = effectivePitch
                    audioFallbackMode = PlaybackParams.AUDIO_FALLBACK_MODE_DEFAULT
                }

                val wasPlaying = try { player.isPlaying } catch (e: Exception) { false }
                if (wasPlaying) {
                    player.playbackParams = params
                } else {
                    try { player.setVolume(0f, 0f) } catch (e: Exception) {}
                    player.playbackParams = params
                    try { player.pause() } catch (e: Exception) {}
                    try { applyStereoBalance(volumeScale) } catch (e: Exception) {}
                }

                lastAppliedSpeed = speed
                lastAppliedPitch = effectivePitch
                lastAppliedPitchCorrection = settings.pitchCorrection
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun playTrackList(tracks: List<TrackEntity>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        playlistQueue = tracks
        _queue.value = tracks
        currentIndex = startIndex.coerceIn(0, tracks.lastIndex)
        playbackHistory.clear()
        playbackHistory.addLast(currentIndex)

        if (userSettings.playbackMode == "Shuffle" || userSettings.playbackMode == "Shuffle & Repeat") {
            generateShuffleOrder(currentIndex)
        }

        playTrack(playlistQueue[currentIndex])
    }

    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        if (playlistQueue.isEmpty()) return
        if (fromIndex !in playlistQueue.indices || toIndex !in playlistQueue.indices || fromIndex == toIndex) return
        val currentTrackId = _currentTrack.value?.id
        val mutable = playlistQueue.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        playlistQueue = mutable
        _queue.value = mutable
        if (currentTrackId != null) {
            val newIdx = mutable.indexOfFirst { it.id == currentTrackId }
            if (newIdx >= 0) currentIndex = newIdx
        }
        if (userSettings.playbackMode == "Shuffle" || userSettings.playbackMode == "Shuffle & Repeat") {
            generateShuffleOrder(currentIndex.coerceAtLeast(0))
        }
    }

    fun removeFromQueue(trackId: String): Pair<Int, TrackEntity>? {
        if (playlistQueue.size <= 1) return null
        val removeIdx = playlistQueue.indexOfFirst { it.id == trackId }
        if (removeIdx < 0) return null

        val currentTrackId = _currentTrack.value?.id
        val wasCurrent = currentTrackId == trackId
        val mutable = playlistQueue.toMutableList()
        val removed = mutable.removeAt(removeIdx)
        playlistQueue = mutable
        _queue.value = mutable
        playbackHistory.clear()

        if (wasCurrent) {
            currentIndex = removeIdx.coerceIn(0, mutable.lastIndex)
            playbackHistory.addLast(currentIndex)
            if (userSettings.playbackMode == "Shuffle" || userSettings.playbackMode == "Shuffle & Repeat") {
                generateShuffleOrder(currentIndex)
            }
            playTrack(mutable[currentIndex])
        } else {
            if (currentTrackId != null) {
                val newIdx = mutable.indexOfFirst { it.id == currentTrackId }
                if (newIdx >= 0) currentIndex = newIdx
            } else if (removeIdx < currentIndex) {
                currentIndex = (currentIndex - 1).coerceAtLeast(0)
            }
            if (userSettings.playbackMode == "Shuffle" || userSettings.playbackMode == "Shuffle & Repeat") {
                generateShuffleOrder(currentIndex.coerceAtLeast(0))
            }
        }
        return removeIdx to removed
    }

    fun restoreTrackToQueue(index: Int, track: TrackEntity) {
        if (playlistQueue.any { it.id == track.id }) return
        val currentTrackId = _currentTrack.value?.id
        val mutable = playlistQueue.toMutableList()
        val insertIdx = index.coerceIn(0, mutable.size)
        mutable.add(insertIdx, track)
        playlistQueue = mutable
        _queue.value = mutable
        playbackHistory.clear()
        if (currentTrackId != null) {
            val newIdx = mutable.indexOfFirst { it.id == currentTrackId }
            if (newIdx >= 0) currentIndex = newIdx
        }
        if (userSettings.playbackMode == "Shuffle" || userSettings.playbackMode == "Shuffle & Repeat") {
            generateShuffleOrder(currentIndex.coerceAtLeast(0))
        }
    }

    fun moveQueueTrackToNext(trackId: String): Boolean {
        if (playlistQueue.size <= 1) return false
        val fromIdx = playlistQueue.indexOfFirst { it.id == trackId }
        if (fromIdx < 0) return false
        val currentTrackId = _currentTrack.value?.id
        val curIdx = if (currentTrackId != null) {
            playlistQueue.indexOfFirst { it.id == currentTrackId }.takeIf { it >= 0 } ?: currentIndex
        } else {
            currentIndex
        }
        if (fromIdx == curIdx || fromIdx == curIdx + 1) return false
        val targetIdx = if (fromIdx < curIdx) curIdx else (curIdx + 1).coerceIn(0, playlistQueue.lastIndex)
        reorderQueue(fromIdx, targetIdx)
        return true
    }

    fun playTrack(track: TrackEntity) {
        try {
            fadeJob?.cancel()
            fadeJob = null
            pausedByZeroVolume = false

            val trackIdx = playlistQueue.indexOfFirst { it.id == track.id }
            if (trackIdx >= 0) {
                currentIndex = trackIdx
                if (playbackHistory.isEmpty() || playbackHistory.last() != currentIndex) {
                    playbackHistory.addLast(currentIndex)
                }
                if (userSettings.playbackMode == "Shuffle" || userSettings.playbackMode == "Shuffle & Repeat") {
                    val posInShuffle = shuffledIndices.indexOf(currentIndex)
                    if (posInShuffle >= 0) {
                        shuffleCursor = posInShuffle
                    } else {
                        generateShuffleOrder(currentIndex)
                    }
                }
            }

            // Validate that the track file physically exists on storage before playing
            if (!com.example.data.repository.MusicRepository.isTrackPhysicallyAvailable(this, track)) {
                android.util.Log.w("AudioPlaybackService", "Track ${track.id} (${track.title}) is physically missing from storage. Purging from library.")
                serviceScope.launch {
                    com.example.data.repository.MusicRepository(this@AudioPlaybackService).purgeMissingTrack(track.id)
                }
                playlistQueue = playlistQueue.filter { it.id != track.id }
                if (playlistQueue.isNotEmpty()) {
                    val nextIdx = currentIndex.coerceIn(0, playlistQueue.lastIndex)
                    playTrack(playlistQueue[nextIdx])
                } else {
                    _currentTrack.value = null
                    _isPlaying.value = false
                    stopProgressTracker()
                    try {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                    } catch (_: Exception) {}
                }
                return
            }

            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null

            _currentTrack.value = track

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )

                if (!track.filePath.isNullOrEmpty() && File(track.filePath).exists()) {
                    setDataSource(track.filePath)
                } else if (!track.contentUri.isNullOrEmpty()) {
                    setDataSource(this@AudioPlaybackService, android.net.Uri.parse(track.contentUri))
                } else {
                    return
                }

                prepare()

                soundStudioEngine.attachAudioSession(audioSessionId, force = true)
                soundStudioEngine.applyUserSettings(userSettings)
                soundStudioEngine.reapplyAll()

                setOnCompletionListener {
                    if (_sleepTimerEndOfTrack.value) {
                        _sleepTimerEndOfTrack.value = false
                        cancelSleepTimer()
                        pause(fade = true)
                    } else {
                        playNext()
                    }
                }

                if (userSettings.audioFadeMs > 0) {
                    applyStereoBalance(0.0f)
                } else {
                    applyStereoBalance(1.0f)
                }

                start()
                applyPlaybackParams(this, userSettings, force = true)
            }

            requestAudioFocus()
            mediaPlayer = player
            _audioSessionId.value = player.audioSessionId
            _isPlaying.value = true
            _durationMs.value = player.duration.toLong()

            if (userSettings.audioFadeMs > 0) {
                fadeJob = serviceScope.launch {
                    val duration = userSettings.audioFadeMs.toLong()
                    val stepInterval = 25L
                    val steps = (duration / stepInterval).coerceAtLeast(1)
                    for (i in 1..steps) {
                        val factor = (i.toFloat() / steps)
                        applyStereoBalance(factor)
                        delay(stepInterval)
                    }
                    applyStereoBalance(1.0f)
                }
            }

            startProgressTracker()
            updateMediaSessionState()
            showNotification(track, true)
            updateWidgets()

        } catch (e: Exception) {
            e.printStackTrace()
            _isPlaying.value = false
        }
    }

    fun togglePlayPause() {
        if (_isPlaying.value) pause() else resume()
    }

    fun resume(fade: Boolean = true) {
        requestAudioFocus()
        pausedByZeroVolume = false
        fadeJob?.cancel()
        mediaPlayer?.let { player ->
            if (fade && userSettings.audioFadeMs > 0) {
                applyStereoBalance(0.0f)
                player.start()
                applyPlaybackParams(player, userSettings, force = true)
                _isPlaying.value = true
                startProgressTracker()
                updateMediaSessionState()
                _currentTrack.value?.let { showNotification(it, true) }
                updateWidgets()

                fadeJob = serviceScope.launch {
                    val duration = userSettings.audioFadeMs.toLong()
                    val stepInterval = 25L
                    val steps = (duration / stepInterval).coerceAtLeast(1)
                    for (i in 1..steps) {
                        val factor = (i.toFloat() / steps)
                        applyStereoBalance(factor)
                        delay(stepInterval)
                    }
                    applyStereoBalance(1.0f)
                }
            } else {
                applyStereoBalance(1.0f)
                player.start()
                applyPlaybackParams(player, userSettings, force = true)
                _isPlaying.value = true
                startProgressTracker()
                updateMediaSessionState()
                _currentTrack.value?.let { showNotification(it, true) }
                updateWidgets()
            }
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        _sleepTimerEndOfTrack.value = false
        if (minutes <= 0) {
            _sleepTimerRemainingSec.value = null
            applyStereoBalance(1.0f)
            return
        }
        val totalSeconds = minutes * 60
        _sleepTimerRemainingSec.value = totalSeconds
        sleepTimerJob = serviceScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _sleepTimerRemainingSec.value = remaining
                if (remaining in 1..5 && _isPlaying.value) {
                    applyStereoBalance((remaining / 5f).coerceIn(0.08f, 1.0f))
                }
            }
            _sleepTimerRemainingSec.value = null
            if (_isPlaying.value) {
                pause(fade = false)
            }
            applyStereoBalance(1.0f)
        }
    }

    fun setSleepTimerEndOfTrack(enabled: Boolean) {
        if (enabled) {
            sleepTimerJob?.cancel()
            sleepTimerJob = null
            _sleepTimerRemainingSec.value = null
            applyStereoBalance(1.0f)
        }
        _sleepTimerEndOfTrack.value = enabled
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimerRemainingSec.value = null
        _sleepTimerEndOfTrack.value = false
        applyStereoBalance(1.0f)
    }

    fun pause(fade: Boolean = true) {
        fadeJob?.cancel()
        fadeJob = null
        val player = mediaPlayer ?: return
        val wasPlaying = _isPlaying.value || (try { player.isPlaying } catch (e: Exception) { false })

        // Immediately reflect paused state to UI, progress tracker, MediaSession & notification
        _isPlaying.value = false
        stopProgressTracker()
        updateMediaSessionState()

        val microFadeMs = if (fade && userSettings.audioFadeMs > 0 && wasPlaying) {
            userSettings.audioFadeMs.toLong().coerceAtMost(40L)
        } else {
            0L
        }

        if (microFadeMs > 0L) {
            fadeJob = serviceScope.launch {
                val stepInterval = 8L
                val steps = (microFadeMs / stepInterval).coerceAtLeast(1)
                val initialScale = volumeScale
                for (i in 1..steps) {
                    val t = i.toFloat() / steps
                    val factor = initialScale * (1f - t) * (1f - t)
                    applyStereoBalance(factor)
                    delay(stepInterval)
                }
                try {
                    player.pause()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                applyStereoBalance(1.0f)
                _currentTrack.value?.let { showNotification(it, false) }
                updateWidgets()
            }
        } else {
            try {
                player.pause()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            applyStereoBalance(1.0f)
            _currentTrack.value?.let { showNotification(it, false) }
            updateWidgets()
        }
    }

    fun playNext() {
        if (playlistQueue.isEmpty()) return
        when (userSettings.playbackMode) {
            "Shuffle", "Shuffle & Repeat" -> {
                if (shuffledIndices.isEmpty() || shuffledIndices.size != playlistQueue.size) {
                    generateShuffleOrder(currentIndex)
                }
                if (shuffleCursor + 1 < shuffledIndices.size) {
                    shuffleCursor++
                    currentIndex = shuffledIndices[shuffleCursor]
                    playbackHistory.addLast(currentIndex)
                    playTrack(playlistQueue[currentIndex])
                } else {
                    if (userSettings.playbackMode == "Shuffle & Repeat") {
                        generateShuffleOrder(shuffledIndices.lastOrNull() ?: currentIndex)
                        if (shuffledIndices.size > 1) {
                            shuffleCursor = 1
                        } else {
                            shuffleCursor = 0
                        }
                        currentIndex = shuffledIndices[shuffleCursor]
                        playbackHistory.addLast(currentIndex)
                        playTrack(playlistQueue[currentIndex])
                    } else {
                        pause()
                        seekTo(0)
                    }
                }
            }
            "Repeat One" -> {
                if (currentIndex in playlistQueue.indices) {
                    seekTo(0)
                    resume()
                } else {
                    currentIndex = 0
                    playTrack(playlistQueue[currentIndex])
                }
            }
            "Normal", "Off" -> {
                if (currentIndex + 1 < playlistQueue.size) {
                    currentIndex++
                    playbackHistory.addLast(currentIndex)
                    playTrack(playlistQueue[currentIndex])
                } else {
                    pause()
                    seekTo(0)
                }
            }
            else -> { // "Repeat All"
                currentIndex = (currentIndex + 1) % playlistQueue.size
                playbackHistory.addLast(currentIndex)
                playTrack(playlistQueue[currentIndex])
            }
        }
    }

    fun playPrevious() {
        if (playlistQueue.isEmpty()) return
        if (_positionMs.value > 3000L) {
            seekTo(0)
            resume()
            return
        }

        when (userSettings.playbackMode) {
            "Shuffle", "Shuffle & Repeat" -> {
                if (shuffleCursor > 0 && shuffleCursor < shuffledIndices.size) {
                    shuffleCursor--
                    currentIndex = shuffledIndices[shuffleCursor]
                    playTrack(playlistQueue[currentIndex])
                } else if (playbackHistory.size > 1) {
                    playbackHistory.removeLastOrNull()
                    val prev = playbackHistory.removeLastOrNull() ?: 0
                    currentIndex = prev.coerceIn(0, playlistQueue.lastIndex)
                    playbackHistory.addLast(currentIndex)
                    playTrack(playlistQueue[currentIndex])
                } else if (userSettings.playbackMode == "Shuffle & Repeat" && shuffledIndices.isNotEmpty()) {
                    shuffleCursor = shuffledIndices.lastIndex
                    currentIndex = shuffledIndices[shuffleCursor]
                    playTrack(playlistQueue[currentIndex])
                } else {
                    seekTo(0)
                    resume()
                }
            }
            else -> {
                currentIndex = if (currentIndex - 1 < 0) playlistQueue.lastIndex else currentIndex - 1
                playbackHistory.addLast(currentIndex)
                playTrack(playlistQueue[currentIndex])
            }
        }
    }

    fun seekTo(positionMs: Long) {
        mediaPlayer?.let { player ->
            player.seekTo(positionMs.toInt())
            _positionMs.value = positionMs
            updateMediaSessionState()
            updateWidgets()
        }
    }

    private fun updateWidgets() {
        serviceScope.launch(Dispatchers.IO) {
            try {
                WidgetUpdater.updateAllWidgets(
                    context = this@AudioPlaybackService,
                    track = _currentTrack.value,
                    isPlaying = _isPlaying.value,
                    positionMs = _positionMs.value,
                    durationMs = _durationMs.value,
                    playbackMode = userSettings.playbackMode,
                    isFavorite = _currentTrack.value?.isFavorite == true
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun startProgressTracker() {
        progressUpdateJob?.cancel()
        progressUpdateJob = serviceScope.launch(Dispatchers.Default) {
            var widgetCount = 0
            while (isActive && _isPlaying.value) {
                try {
                    mediaPlayer?.let { player ->
                        if (player.isPlaying) {
                            val currentPos = player.currentPosition.toLong()
                            if (_positionMs.value != currentPos) {
                                _positionMs.value = currentPos
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Ignore transient player states during track transition
                }
                widgetCount++
                if (widgetCount >= 12) { // Update widgets every ~3.6s instead of every 900ms
                    widgetCount = 0
                    updateWidgets()
                }
                delay(300)
            }
        }
    }

    private fun stopProgressTracker() {
        progressUpdateJob?.cancel()
    }

    private fun loadArtworkBitmap(track: TrackEntity): Bitmap? {
        if (track.id == cachedArtworkTrackId && track.artworkPath == cachedArtworkPath && cachedArtworkBitmap != null && !cachedArtworkBitmap!!.isRecycled) {
            return cachedArtworkBitmap
        }

        cachedArtworkBitmap?.let {
            if (!it.isRecycled) it.recycle()
        }
        cachedArtworkBitmap = null
        cachedArtworkTrackId = track.id
        cachedArtworkPath = track.artworkPath

        return try {
            val maxDim = 256
            val rawBitmap = com.example.ui.components.ArtworkLoaderCache.decodeTrackArtworkFromSources(
                context = applicationContext,
                artworkPath = track.artworkPath,
                fallbackFilePath = track.filePath,
                fallbackContentUri = track.contentUri,
                reqSizePx = maxDim,
                preferCompactRgb565 = false,
                allowSlowExtraction = true
            ) ?: return null

            val finalBitmap = if (rawBitmap.width > maxDim || rawBitmap.height > maxDim) {
                val scaled = Bitmap.createScaledBitmap(rawBitmap, maxDim, maxDim, true)
                if (scaled != rawBitmap) {
                    rawBitmap.recycle()
                }
                scaled
            } else {
                rawBitmap
            }
            cachedArtworkBitmap = finalBitmap
            finalBitmap
        } catch (_: Exception) {
            null
        }
    }

    private fun updateMediaSessionState() {
        val track = _currentTrack.value ?: return
        val session = mediaSessionCompat ?: return

        val state = if (_isPlaying.value) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        val speed = if (_isPlaying.value) userSettings.speedRate else 0.0f

        val playbackState = PlaybackStateCompat.Builder()
            .setActions(
                PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_SEEK_TO or
                        PlaybackStateCompat.ACTION_STOP
            )
            .setState(state, _positionMs.value, speed)
            .build()

        session.setPlaybackState(playbackState)

        // Only serialize & transmit metadata + artwork Bitmap over Binder when track or artwork actually changed
        if (lastMetadataTrackId == track.id && lastMetadataArtworkPath == track.artworkPath) {
            return
        }
        lastMetadataTrackId = track.id
        lastMetadataArtworkPath = track.artworkPath

        val metadataBuilder = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, track.title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, track.artist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, track.album)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ARTIST, track.artist)
            .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, track.title)
            .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, track.artist)
            .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_DESCRIPTION, track.album)
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, track.durationMs)

        val artBitmap = loadArtworkBitmap(track)
        if (artBitmap != null) {
            metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, artBitmap)
            metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, artBitmap)
        }

        session.setMetadata(metadataBuilder.build())
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Parky Music Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Foreground playback controls and media artwork"
                setShowBadge(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun showNotification(track: TrackEntity, isPlaying: Boolean) {
        val session = mediaSessionCompat ?: return

        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val prevIntent = PendingIntent.getService(
            this, 1,
            Intent(this, AudioPlaybackService::class.java).apply { action = ACTION_PREVIOUS },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val playPauseIntent = PendingIntent.getService(
            this, 2,
            Intent(this, AudioPlaybackService::class.java).apply { action = ACTION_TOGGLE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val nextIntent = PendingIntent.getService(
            this, 3,
            Intent(this, AudioPlaybackService::class.java).apply { action = ACTION_NEXT },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this, 4,
            Intent(this, AudioPlaybackService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val artBitmap = loadArtworkBitmap(track)

        val mediaStyle = MediaStyle()
            .setMediaSession(session.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)
            .setShowCancelButton(true)
            .setCancelButtonIntent(stopIntent)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setStyle(mediaStyle)
            .setSmallIcon(R.drawable.ic_music_notification)
            .setContentTitle(track.title)
            .setContentText(track.artist)
            .setSubText(track.album)
            .setLargeIcon(artBitmap)
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .addAction(R.drawable.ic_notif_prev, "Previous", prevIntent)
            .addAction(
                if (isPlaying) R.drawable.ic_notif_pause else R.drawable.ic_notif_play,
                if (isPlaying) "Pause" else "Play",
                playPauseIntent
            )
            .addAction(R.drawable.ic_notif_next, "Next", nextIntent)
            .setOngoing(isPlaying)

        val notification = builder.build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        serviceJob.cancel()
        fadeJob?.cancel()
        sleepTimerJob?.cancel()
        _audioSessionId.value = 0
        if (isNoisyReceiverRegistered) {
            try {
                unregisterReceiver(becomingNoisyReceiver)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            isNoisyReceiverRegistered = false
        }
        if (isSystemReceiverRegistered) {
            try {
                unregisterReceiver(systemReceiver)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            isSystemReceiverRegistered = false
        }
        abandonAudioFocus()
        cachedArtworkBitmap?.let { if (!it.isRecycled) it.recycle() }
        cachedArtworkBitmap = null
        soundStudioEngine.release()
        mediaPlayer?.release()
        mediaPlayer = null
        mediaSessionCompat?.isActive = false
        mediaSessionCompat?.release()
        mediaSessionCompat = null
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "parky_playback_channel"
        const val NOTIFICATION_ID = 101

        const val ACTION_PLAY = "com.example.ACTION_PLAY"
        const val ACTION_PAUSE = "com.example.ACTION_PAUSE"
        const val ACTION_TOGGLE = "com.example.ACTION_TOGGLE"
        const val ACTION_PREVIOUS = "com.example.ACTION_PREVIOUS"
        const val ACTION_NEXT = "com.example.ACTION_NEXT"
        const val ACTION_STOP = "com.example.ACTION_STOP"
        const val ACTION_UPDATE_SETTINGS = "com.example.ACTION_UPDATE_SETTINGS"
        const val ACTION_TOGGLE_FAVORITE = "com.example.ACTION_TOGGLE_FAVORITE"
    }
}

