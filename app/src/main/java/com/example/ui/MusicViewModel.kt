package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.IntentSender
import android.net.Uri
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity
import com.example.data.model.UserSettings
import com.example.data.repository.MusicRepository
import com.example.player.AudioPlaybackService
import com.example.soundstudio.SoundStudioViewModel
import com.example.ui.theme.ChannelGrade
import com.example.ui.theme.ColorAppearanceEngine
import com.example.ui.theme.ColorAppearancePresets
import com.example.ui.theme.ColorAppearanceSettings
import com.example.ui.theme.ExtractedColors
import com.example.ui.theme.ExtractedPalette
import com.example.ui.theme.HueChannel
import com.example.ui.theme.MaterialYouColorExtractor
import com.example.util.StorageAccessHelper
import com.example.util.StorageDeleteResult
import com.example.util.TagWriteResult
import com.example.util.TrackSorter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed class DetailView {
    data class AlbumDetail(val albumName: String) : DetailView()
    data class ArtistDetail(val artistName: String) : DetailView()
    data class PlaylistDetail(val playlistId: String) : DetailView()
    data class FolderDetail(val folderPath: String, val folderName: String) : DetailView()
}

sealed class PendingStorageRequest {
    data class DeleteTracks(
        val intentSender: IntentSender,
        val trackIds: List<String>
    ) : PendingStorageRequest()

    data class WriteTrackTags(
        val intentSender: IntentSender,
        val track: TrackEntity
    ) : PendingStorageRequest()
}

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    val repository = MusicRepository(application)

    val tracks: StateFlow<List<TrackEntity>> = repository.allTracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val playlists: StateFlow<List<PlaylistEntity>> = repository.allPlaylists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val settings: StateFlow<UserSettings> = repository.settings

    // Derived library views computed lazily off the Main Thread only when their screens are active
    val tracksById: StateFlow<Map<String, TrackEntity>> = tracks
        .map { list -> list.associateBy { it.id } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val sortPreferenceFlow = settings
        .map { it.sortKey to it.sortAsc }
        .distinctUntilChanged()

    val sortedTracks: StateFlow<List<TrackEntity>> = combine(
        tracks,
        sortPreferenceFlow
    ) { list, (key, asc) ->
        TrackSorter.sortTracks(list, key, asc)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoritesList: StateFlow<List<TrackEntity>> = tracks
        .map { list -> TrackSorter.sortTracks(list.filter { it.isFavorite }, "added", false) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albumsList: StateFlow<List<Pair<String, List<TrackEntity>>>> = tracks
        .map { list ->
            list.groupBy {
                val alb = it.album.trim()
                if (alb.isBlank() || alb.equals("<unknown>", ignoreCase = true) || alb.equals("Unknown Album", ignoreCase = true) || alb.equals("Unknown", ignoreCase = true)) {
                    "Unknown Album"
                } else {
                    alb
                }
            }.mapValues { (_, trackList) ->
                trackList.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }.entries
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.key })
                .map { it.key to it.value }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artistsList: StateFlow<List<Pair<String, List<TrackEntity>>>> = tracks
        .map { list ->
            list.groupBy {
                val art = it.artist.trim()
                if (art.isBlank() || art.equals("<unknown>", ignoreCase = true) || art.equals("Unknown Artist", ignoreCase = true) || art.equals("Unknown", ignoreCase = true)) {
                    "Unknown Artist"
                } else {
                    art
                }
            }.mapValues { (_, trackList) ->
                trackList.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }.entries
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.key })
                .map { it.key to it.value }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val foldersList: StateFlow<List<Pair<String, List<TrackEntity>>>> = tracks
        .map { list ->
            list.groupBy { track ->
                val path = track.filePath
                if (!path.isNullOrBlank()) {
                    File(path).parent ?: "Music"
                } else {
                    "Music"
                }
            }.mapValues { (_, trackList) ->
                trackList.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            }.entries
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { entry ->
                    if (entry.key == "Music") "Music" else File(entry.key).name.ifBlank { "Music" }
                })
                .map { it.key to it.value }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAddedTracks: StateFlow<List<TrackEntity>> = tracks
        .map { list -> TrackSorter.sortTracks(list, "added", false).take(10) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val jumpBackInTracks: StateFlow<List<TrackEntity>> = tracks
        .map { list ->
            val played = list.filter { (it.lastPlayedAt != null && it.lastPlayedAt > 0L) || it.playCount > 0 }
            if (played.isNotEmpty()) {
                played.sortedWith(
                    compareByDescending<TrackEntity> { it.lastPlayedAt ?: 0L }
                        .thenByDescending { it.playCount }
                        .thenBy { it.id }
                ).take(10)
            } else {
                emptyList()
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val madeForYouTracks: StateFlow<List<TrackEntity>> = tracks
        .map { list -> list.sortedByDescending { it.playCount }.take(10) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistRows: StateFlow<List<List<PlaylistEntity>>> = playlists
        .map { list -> list.chunked(2) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isInitialTracksLoading = MutableStateFlow(true)
    val isInitialTracksLoading: StateFlow<Boolean> = _isInitialTracksLoading.asStateFlow()

    val hasCompletedInitialScan: Boolean
        get() = repository.hasCompletedInitialScan

    fun markInitialScanCompleted() {
        repository.hasCompletedInitialScan = true
    }

    val soundStudioViewModel: SoundStudioViewModel by lazy {
        SoundStudioViewModel(getApplication())
    }

    private val _showSoundStudio = MutableStateFlow(false)
    val showSoundStudio: StateFlow<Boolean> = _showSoundStudio.asStateFlow()

    fun openSoundStudio() {
        _showSoundStudio.value = true
    }

    fun closeSoundStudio() {
        _showSoundStudio.value = false
    }

    private var playbackService: AudioPlaybackService? = null
    private var isServiceBound = false
    private var isServiceBindRequested = false
    private var pendingPlayRequest: Pair<List<TrackEntity>, Int>? = null
    private var pendingTogglePlayPause = false

    private val _currentTrack = MutableStateFlow<TrackEntity?>(null)
    val currentTrack: StateFlow<TrackEntity?> = _currentTrack.asStateFlow()

    private val _playbackQueue = MutableStateFlow<List<TrackEntity>>(emptyList())
    val playbackQueue: StateFlow<List<TrackEntity>> = _playbackQueue.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _selectedTab = MutableStateFlow(repository.settings.value.defaultTab) // 0=Home, 1=Library, 2=Search, 3=Settings
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _isPlayerOpen = MutableStateFlow(false)
    val isPlayerOpen: StateFlow<Boolean> = _isPlayerOpen.asStateFlow()

    private val _isMiniPlayerVisible = MutableStateFlow(true)
    val isMiniPlayerVisible: StateFlow<Boolean> = _isMiniPlayerVisible.asStateFlow()

    private val dockScrollController = com.example.ui.components.AdaptiveDockScrollController()
    val dockCollapseProgress: StateFlow<Float> = dockScrollController.collapseProgress
    val isDockActivelyScrubbing: StateFlow<Boolean> = dockScrollController.isActivelyScrubbing

    private val _settingsBarsExpanded = MutableStateFlow(false)
    val settingsBarsExpanded: StateFlow<Boolean> = _settingsBarsExpanded.asStateFlow()

    private val _trackTransitionDirection = MutableStateFlow(1)
    val trackTransitionDirection: StateFlow<Int> = _trackTransitionDirection.asStateFlow()

    private val _pendingStorageRequest = MutableStateFlow<PendingStorageRequest?>(null)
    val pendingStorageRequest: StateFlow<PendingStorageRequest?> = _pendingStorageRequest.asStateFlow()

    private val _storageMessage = MutableStateFlow<String?>(null)
    val storageMessage: StateFlow<String?> = _storageMessage.asStateFlow()

    private var lastSyncTimestampMs: Long = 0L

    fun consumeStorageMessage() {
        _storageMessage.value = null
    }

    fun setTrackTransitionDirection(dir: Int) {
        _trackTransitionDirection.value = if (dir >= 0) 1 else -1
    }

    fun setSettingsBarsExpanded(expanded: Boolean) {
        _settingsBarsExpanded.value = expanded
    }

    private val _extractedPalette = MutableStateFlow(MaterialYouColorExtractor.getProceduralColors("Default", null))
    val rawExtractedPalette: StateFlow<ExtractedColors> = _extractedPalette.asStateFlow()

    val presentedPalette: StateFlow<ExtractedColors> = combine(
        _extractedPalette,
        settings
    ) { rawColors, userSettings ->
        ColorAppearanceEngine.applyGrading(rawColors, userSettings.colorAppearance)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = _extractedPalette.value
    )

    // Dynamic presentation palette exposed to UI
    val extractedPalette: StateFlow<ExtractedColors> get() = presentedPalette

    // Color Appearance Studio actions
    fun setColorAppearancePreset(presetKey: String) {
        if (presetKey.equals("custom", ignoreCase = true)) {
            updateSettings { current ->
                current.copy(colorAppearance = current.colorAppearance.copy(activePreset = "custom"))
            }
            return
        }
        val preset = ColorAppearancePresets.getPreset(presetKey)
        updateSettings { current ->
            current.copy(colorAppearance = preset)
        }
    }

    fun setHueChannelGrade(channel: HueChannel, grade: ChannelGrade) {
        updateSettings { current ->
            current.copy(colorAppearance = current.colorAppearance.withGrade(channel, grade))
        }
    }

    fun resetColorAppearanceChannel(channel: HueChannel) {
        updateSettings { current ->
            current.copy(colorAppearance = current.colorAppearance.withGrade(channel, ChannelGrade()))
        }
    }

    fun resetAllColorAppearance() {
        updateSettings { current ->
            current.copy(colorAppearance = ColorAppearancePresets.DEFAULT)
        }
    }

    fun toggleColorAppearanceEnabled(enabled: Boolean) {
        updateSettings { current ->
            current.copy(colorAppearance = current.colorAppearance.copy(enabled = enabled))
        }
    }

    // Library tab states
    private val _libraryTab = MutableStateFlow("songs") // "playlists", "artists", "albums", "songs"
    val libraryTab: StateFlow<String> = _libraryTab.asStateFlow()

    private val _detailView = MutableStateFlow<DetailView?>(null)
    val detailView: StateFlow<DetailView?> = _detailView.asStateFlow()

    // Select / Bulk mode states
    private val _selectMode = MutableStateFlow(false)
    val selectMode: StateFlow<Boolean> = _selectMode.asStateFlow()

    private val _selectedTrackIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedTrackIds: StateFlow<Set<String>> = _selectedTrackIds.asStateFlow()

    // Search states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow("All") // "All", "Songs", "Artists", "Albums", "Playlists"
    val searchFilter: StateFlow<String> = _searchFilter.asStateFlow()

    private val searchPrefs by lazy {
        getApplication<Application>().getSharedPreferences("parky_search_prefs", android.content.Context.MODE_PRIVATE)
    }
    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _sleepTimerRemainingSec = MutableStateFlow<Int?>(null)
    val sleepTimerRemainingSec: StateFlow<Int?> = _sleepTimerRemainingSec.asStateFlow()

    private val _sleepTimerEndOfTrack = MutableStateFlow(false)
    val sleepTimerEndOfTrack: StateFlow<Boolean> = _sleepTimerEndOfTrack.asStateFlow()

    init {
        val raw = searchPrefs.getString("recent_queries", "") ?: ""
        if (raw.isNotBlank()) {
            _recentSearches.value = raw.split("\u001F").filter { it.isNotBlank() }.take(10)
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as AudioPlaybackService.LocalBinder
            playbackService = binder.getService().apply {
                updateSettings(this@MusicViewModel.settings.value)
            }
            isServiceBound = true

            playbackService?.let { s ->
                viewModelScope.launch {
                    s.currentTrack.collect { track ->
                        _currentTrack.value = track
                        if (track != null) {
                            recordPlay(track.id)
                            val cached = MaterialYouColorExtractor.getCached(track.title, track.artworkPath, track.filePath ?: track.contentUri)
                            if (cached != null) {
                                _extractedPalette.value = cached
                            } else {
                                viewModelScope.launch(Dispatchers.IO) {
                                    val colors = MaterialYouColorExtractor.getColorsAccurate(
                                        getApplication(),
                                        track.artworkPath,
                                        track.title,
                                        fallbackKey = track.filePath ?: track.contentUri
                                    )
                                    withContext(Dispatchers.Main) {
                                        _extractedPalette.value = colors
                                    }
                                }
                            }
                        }
                    }
                }
                viewModelScope.launch {
                    s.isPlaying.collect { playing ->
                        _isPlaying.value = playing
                    }
                }
                viewModelScope.launch {
                    s.queue.collect { q ->
                        if (q.isNotEmpty()) {
                            _playbackQueue.value = q
                        }
                    }
                }
                viewModelScope.launch {
                    s.sleepTimerRemainingSec.collect { sec ->
                        _sleepTimerRemainingSec.value = sec
                    }
                }
                viewModelScope.launch {
                    s.sleepTimerEndOfTrack.collect { enabled ->
                        _sleepTimerEndOfTrack.value = enabled
                    }
                }
                viewModelScope.launch {
                    s.positionMs.collect { pos ->
                        _positionMs.value = pos
                    }
                }
                viewModelScope.launch {
                    s.durationMs.collect { dur ->
                        _durationMs.value = dur
                    }
                }
                viewModelScope.launch {
                    s.audioSessionId.collect { sessionId ->
                        if (sessionId != 0) {
                            soundStudioViewModel.audioEngine.attachAudioSession(sessionId)
                            soundStudioViewModel.applySoundStudioSettings(saveToPrefs = false)
                        }
                    }
                }
                viewModelScope.launch {
                    soundStudioViewModel.ssVolumeBalance.collect { balance ->
                        s.setStereoBalance(balance)
                    }
                }
                pendingPlayRequest?.let { (pendingList, pendingIndex) ->
                    pendingPlayRequest = null
                    s.playTrackList(pendingList, pendingIndex)
                }
                if (pendingTogglePlayPause) {
                    pendingTogglePlayPause = false
                    s.togglePlayPause()
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playbackService = null
            isServiceBound = false
            isServiceBindRequested = false
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.allTracks.collect { _ ->
                _isInitialTracksLoading.value = false
            }
        }
        viewModelScope.launch {
            MaterialYouColorExtractor.cacheUpdates.collect { cacheKey ->
                val cur = _currentTrack.value
                if (cur != null) {
                    val fallback = cur.filePath ?: cur.contentUri ?: ""
                    val key = if (!cur.title.isBlank()) "${cur.title}_${cur.artworkPath ?: fallback}" else (cur.artworkPath ?: fallback)
                    if (cacheKey == key || cacheKey == cur.artworkPath || (fallback.isNotEmpty() && cacheKey == fallback)) {
                        MaterialYouColorExtractor.cache[cacheKey]?.let { updatedColors ->
                            _extractedPalette.value = updatedColors
                        }
                    }
                }
            }
        }
    }

    fun ensurePlaybackServiceBound() {
        if (isServiceBound || isServiceBindRequested) return
        isServiceBindRequested = true
        bindPlaybackService()
    }

    private fun bindPlaybackService() {
        val intent = Intent(getApplication(), AudioPlaybackService::class.java)
        getApplication<Application>().startService(intent)
        getApplication<Application>().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    private fun clearTransientNavigationState(keepSettingsBarsIfStayingOnSettings: Boolean = false, targetTab: Int = _selectedTab.value) {
        detailBackStack.clear()
        detailOrigin = null
        _detailView.value = null
        if (_selectMode.value) {
            setSelectMode(false)
        }
        if (!(keepSettingsBarsIfStayingOnSettings && targetTab == 2) && _settingsBarsExpanded.value) {
            _settingsBarsExpanded.value = false
        }
    }

    fun setSelectedTab(tabIndex: Int) {
        val current = _selectedTab.value
        val hasTransientDetail = _detailView.value != null || detailOrigin != null || detailBackStack.isNotEmpty()
        if (current != tabIndex || hasTransientDetail) {
            clearTransientNavigationState(
                keepSettingsBarsIfStayingOnSettings = (current == 2 && tabIndex == 2),
                targetTab = tabIndex
            )
            _selectedTab.value = tabIndex
        }
    }

    fun popTabBackStack(): Boolean {
        if (_selectedTab.value != 0) {
            clearTransientNavigationState(targetTab = 0)
            _selectedTab.value = 0
            return true
        }
        return false
    }

    fun setPlayerOpen(open: Boolean) {
        _isPlayerOpen.value = open
        if (open) {
            _isMiniPlayerVisible.value = false
        } else {
            _isMiniPlayerVisible.value = true
            dockScrollController.snapExpanded()
        }
    }

    fun snapDockExpanded() {
        dockScrollController.snapExpanded()
    }

    fun onDockScrollDeltaDp(deltaDownDp: Float, isUserInput: Boolean = true) {
        val canCollapse = _currentTrack.value != null &&
            !_selectMode.value &&
            !_isPlayerOpen.value &&
            !(_selectedTab.value == 2 && _settingsBarsExpanded.value)
        dockScrollController.onScrollDeltaDp(
            deltaDownDp = deltaDownDp,
            canCollapse = canCollapse,
            isUserInput = isUserInput
        )
    }

    fun onDockReleaseOrFlingDp(velocityDownDpPerSec: Float) {
        val canCollapse = _currentTrack.value != null &&
            !_selectMode.value &&
            !_isPlayerOpen.value &&
            !(_selectedTab.value == 2 && _settingsBarsExpanded.value)
        dockScrollController.onReleaseOrFlingDp(
            velocityDownDpPerSec = velocityDownDpPerSec,
            canCollapse = canCollapse
        )
    }

    fun onScrollDelta(deltaY: Float) {
        if (deltaY > 15f && _isMiniPlayerVisible.value) {
            _isMiniPlayerVisible.value = false
        } else if (deltaY < -15f && !_isMiniPlayerVisible.value) {
            _isMiniPlayerVisible.value = true
        }
    }

    fun setLibraryTab(tab: String) {
        _libraryTab.value = tab
    }

    data class NavigationOrigin(
        val fromPlayerOpen: Boolean = false,
        val previousTab: Int = 0,
        val previousLibraryTab: String = "tracks"
    )

    private var detailOrigin: NavigationOrigin? = null
    private val detailBackStack = mutableListOf<DetailView>()

    fun openArtistDetail(artistName: String, fromNowPlaying: Boolean = false) {
        val art = artistName.trim()
        val isUnknown = art.isBlank() || art.equals("<unknown>", ignoreCase = true) || art.equals("Unknown Artist", ignoreCase = true) || art.equals("Unknown", ignoreCase = true)
        val targetArtist = if (isUnknown) "Unknown Artist" else art
        val currentDetail = _detailView.value
        if (currentDetail is DetailView.AlbumDetail && !fromNowPlaying) {
            val target = DetailView.ArtistDetail(targetArtist)
            if (detailBackStack.lastOrNull() == target) {
                _detailView.value = detailBackStack.removeAt(detailBackStack.lastIndex)
            } else {
                detailBackStack.add(currentDetail)
                _detailView.value = target
            }
            return
        }
        detailBackStack.clear()
        detailOrigin = NavigationOrigin(
            fromPlayerOpen = fromNowPlaying || _isPlayerOpen.value,
            previousTab = _selectedTab.value,
            previousLibraryTab = _libraryTab.value
        )
        if (_isPlayerOpen.value) {
            _isPlayerOpen.value = false
        }
        _selectedTab.value = 1
        _detailView.value = DetailView.ArtistDetail(targetArtist)
    }

    fun openAlbumDetail(albumName: String, fromNowPlaying: Boolean = false) {
        val alb = albumName.trim()
        val isUnknown = alb.isBlank() || alb.equals("<unknown>", ignoreCase = true) || alb.equals("Unknown Album", ignoreCase = true) || alb.equals("Unknown", ignoreCase = true)
        val targetAlbum = if (isUnknown) "Unknown Album" else alb
        val currentDetail = _detailView.value
        if (currentDetail is DetailView.ArtistDetail && !fromNowPlaying) {
            val target = DetailView.AlbumDetail(targetAlbum)
            if (detailBackStack.lastOrNull() == target) {
                _detailView.value = detailBackStack.removeAt(detailBackStack.lastIndex)
            } else {
                detailBackStack.add(currentDetail)
                _detailView.value = target
            }
            return
        }
        detailBackStack.clear()
        detailOrigin = NavigationOrigin(
            fromPlayerOpen = fromNowPlaying || _isPlayerOpen.value,
            previousTab = _selectedTab.value,
            previousLibraryTab = _libraryTab.value
        )
        if (_isPlayerOpen.value) {
            _isPlayerOpen.value = false
        }
        _selectedTab.value = 1
        _detailView.value = DetailView.AlbumDetail(targetAlbum)
    }

    fun openPlaylistDetail(playlistId: String, fromNowPlaying: Boolean = false) {
        detailBackStack.clear()
        detailOrigin = NavigationOrigin(
            fromPlayerOpen = fromNowPlaying || _isPlayerOpen.value,
            previousTab = _selectedTab.value,
            previousLibraryTab = _libraryTab.value
        )
        if (_isPlayerOpen.value) {
            _isPlayerOpen.value = false
        }
        _selectedTab.value = 1
        _detailView.value = DetailView.PlaylistDetail(playlistId)
    }

    fun setDetailView(detail: DetailView?) {
        if (detail == null) {
            navigateBackFromDetail()
        } else {
            val currentDetail = _detailView.value
            if (currentDetail == null) {
                detailBackStack.clear()
                detailOrigin = NavigationOrigin(
                    fromPlayerOpen = _isPlayerOpen.value,
                    previousTab = _selectedTab.value,
                    previousLibraryTab = _libraryTab.value
                )
            } else if (currentDetail != detail) {
                detailBackStack.add(currentDetail)
            }
            _detailView.value = detail
        }
    }

    fun navigateBackFromDetail() {
        if (detailBackStack.isNotEmpty()) {
            _detailView.value = detailBackStack.removeAt(detailBackStack.lastIndex)
            return
        }
        val origin = detailOrigin
        detailOrigin = null
        _detailView.value = null
        if (origin != null) {
            _selectedTab.value = origin.previousTab
            _libraryTab.value = origin.previousLibraryTab
            if (origin.fromPlayerOpen) {
                setPlayerOpen(true)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchFilter(filter: String) {
        _searchFilter.value = filter
    }

    fun commitRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val updated = (listOf(trimmed) + _recentSearches.value.filterNot { it.equals(trimmed, ignoreCase = true) }).take(10)
        _recentSearches.value = updated
        searchPrefs.edit().putString("recent_queries", updated.joinToString("\u001F")).apply()
    }

    fun removeRecentSearch(query: String) {
        val updated = _recentSearches.value.filterNot { it == query }
        _recentSearches.value = updated
        searchPrefs.edit().putString("recent_queries", updated.joinToString("\u001F")).apply()
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
        searchPrefs.edit().remove("recent_queries").apply()
    }

    fun startSleepTimer(minutes: Int) {
        ensurePlaybackServiceBound()
        val service = playbackService
        if (service != null) {
            service.startSleepTimer(minutes)
        } else {
            _sleepTimerEndOfTrack.value = false
            _sleepTimerRemainingSec.value = if (minutes > 0) minutes * 60 else null
        }
    }

    fun setSleepTimerEndOfTrack(enabled: Boolean) {
        ensurePlaybackServiceBound()
        val service = playbackService
        if (service != null) {
            service.setSleepTimerEndOfTrack(enabled)
        } else {
            if (enabled) _sleepTimerRemainingSec.value = null
            _sleepTimerEndOfTrack.value = enabled
        }
    }

    fun cancelSleepTimer() {
        playbackService?.cancelSleepTimer()
        _sleepTimerRemainingSec.value = null
        _sleepTimerEndOfTrack.value = false
    }

    fun toggleSelectMode() {
        val current = _selectMode.value
        _selectMode.value = !current
        if (current) {
            _selectedTrackIds.value = emptySet()
        }
    }

    fun setSelectMode(enabled: Boolean) {
        _selectMode.value = enabled
        if (!enabled) {
            _selectedTrackIds.value = emptySet()
        }
    }

    fun toggleTrackSelection(id: String) {
        val set = _selectedTrackIds.value.toMutableSet()
        if (set.contains(id)) set.remove(id) else set.add(id)
        _selectedTrackIds.value = set
    }

    fun selectAllTracks(trackIds: List<String>) {
        val set = _selectedTrackIds.value.toMutableSet()
        if (set.containsAll(trackIds)) {
            set.removeAll(trackIds.toSet())
        } else {
            set.addAll(trackIds)
        }
        _selectedTrackIds.value = set
    }

    fun playTracks(list: List<TrackEntity>, startIndex: Int = 0) {
        _isMiniPlayerVisible.value = true
        if (startIndex in list.indices) {
            val nextTrack = list[startIndex]
            val cached = MaterialYouColorExtractor.getCached(nextTrack.title, nextTrack.artworkPath, nextTrack.filePath ?: nextTrack.contentUri)
            if (cached != null) {
                _extractedPalette.value = cached
            }
        }
        val service = playbackService
        if (service != null) {
            service.playTrackList(list, startIndex)
        } else {
            pendingPlayRequest = list to startIndex
            ensurePlaybackServiceBound()
        }
    }

    fun togglePlayPause() {
        val service = playbackService
        if (!_isPlaying.value) {
            _isMiniPlayerVisible.value = true
        }
        if (service != null) {
            _isPlaying.value = !_isPlaying.value
            service.togglePlayPause()
        } else {
            pendingTogglePlayPause = true
            ensurePlaybackServiceBound()
        }
    }

    fun playNext() {
        _trackTransitionDirection.value = 1
        _isMiniPlayerVisible.value = true
        ensurePlaybackServiceBound()
        playbackService?.playNext()
    }

    fun playPrevious() {
        _trackTransitionDirection.value = -1
        _isMiniPlayerVisible.value = true
        ensurePlaybackServiceBound()
        playbackService?.playPrevious()
    }

    fun seekTo(positionMs: Long) {
        playbackService?.seekTo(positionMs)
    }

    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        val base = _playbackQueue.value.ifEmpty { tracks.value }
        if (fromIndex !in base.indices || toIndex !in base.indices || fromIndex == toIndex) return
        val mutable = base.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        _playbackQueue.value = mutable
        playbackService?.reorderQueue(fromIndex, toIndex)
    }

    fun removeFromQueue(trackId: String): Pair<Int, TrackEntity>? {
        val base = _playbackQueue.value.ifEmpty { tracks.value }
        if (base.size <= 1) return null
        val removeIdx = base.indexOfFirst { it.id == trackId }
        if (removeIdx < 0) return null
        val mutable = base.toMutableList()
        val removed = mutable.removeAt(removeIdx)
        _playbackQueue.value = mutable
        playbackService?.removeFromQueue(trackId)
        return removeIdx to removed
    }

    fun restoreTrackToQueue(index: Int, track: TrackEntity) {
        val base = _playbackQueue.value.ifEmpty { tracks.value }
        if (base.any { it.id == track.id }) return
        val mutable = base.toMutableList()
        mutable.add(index.coerceIn(0, mutable.size), track)
        _playbackQueue.value = mutable
        playbackService?.restoreTrackToQueue(index, track)
    }

    fun moveQueueTrackToNext(trackId: String): Boolean {
        val base = _playbackQueue.value.ifEmpty { tracks.value }
        if (base.size <= 1) return false
        val fromIdx = base.indexOfFirst { it.id == trackId }
        if (fromIdx < 0) return false
        val currentTrackId = _currentTrack.value?.id
        val curIdx = if (currentTrackId != null) {
            base.indexOfFirst { it.id == currentTrackId }.coerceAtLeast(0)
        } else {
            0
        }
        if (fromIdx == curIdx || fromIdx == curIdx + 1) return false
        val targetIdx = if (fromIdx < curIdx) curIdx else (curIdx + 1).coerceIn(0, base.lastIndex)
        val mutable = base.toMutableList()
        val moved = mutable.removeAt(fromIdx)
        mutable.add(targetIdx, moved)
        _playbackQueue.value = mutable
        playbackService?.moveQueueTrackToNext(trackId)
        return true
    }

    fun updateSettings(update: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            repository.updateSettings(update)
            playbackService?.updateSettings(repository.settings.value)
        }
    }

    fun toggleFavorite(id: String) {
        val current = _currentTrack.value
        if (current?.id == id) {
            val newFav = !current.isFavorite
            _currentTrack.value = current.copy(isFavorite = newFav)
            playbackService?.updateTrackFavorite(id, newFav)
        } else {
            playbackService?.updateTrackFavorite(id)
        }
        viewModelScope.launch {
            repository.toggleFavorite(id)
        }
    }

    fun recordPlay(id: String) {
        viewModelScope.launch {
            repository.recordPlay(id)
        }
    }

    private fun refreshCurrentTrackMetadataAndColors(track: TrackEntity) {
        if (_currentTrack.value?.id == track.id) {
            _currentTrack.value = track
            viewModelScope.launch(Dispatchers.IO) {
                val colors = MaterialYouColorExtractor.getColorsAccurate(
                    getApplication(),
                    track.artworkPath,
                    track.title,
                    track.filePath ?: track.contentUri
                )
                _extractedPalette.value = colors
            }
        }
    }

    fun requestUpdateTrack(track: TrackEntity) {
        viewModelScope.launch {
            when (val result = repository.updateTrackWithResult(track)) {
                is TagWriteResult.NeedsPermission -> {
                    _pendingStorageRequest.value = PendingStorageRequest.WriteTrackTags(
                        intentSender = result.intentSender,
                        track = track
                    )
                }
                is TagWriteResult.Success -> {
                    refreshCurrentTrackMetadataAndColors(track)
                    _storageMessage.value = when {
                        result.embeddedInFile -> "Tags & artwork saved to song file"
                        result.updatedMediaStore -> "Tags updated in library & MediaStore"
                        else -> "Tags updated in library"
                    }
                }
                is TagWriteResult.Failed -> {
                    refreshCurrentTrackMetadataAndColors(track)
                    _storageMessage.value = result.reason
                }
            }
        }
    }

    fun updateTrack(track: TrackEntity) {
        requestUpdateTrack(track)
    }

    fun requestDeleteTracks(ids: List<String>) {
        if (ids.isEmpty()) return
        val distinctIds = ids.distinct()
        viewModelScope.launch {
            val currentId = _currentTrack.value?.id
            when (val result = repository.deleteTracksPhysically(distinctIds)) {
                is StorageDeleteResult.NeedsPermission -> {
                    if (currentId != null && currentId in result.deletedTrackIds) {
                        playNext()
                    }
                    _pendingStorageRequest.value = PendingStorageRequest.DeleteTracks(
                        intentSender = result.intentSender,
                        trackIds = result.pendingTrackIds
                    )
                }
                is StorageDeleteResult.Deleted -> {
                    if (currentId != null && currentId in distinctIds) {
                        playNext()
                    }
                    _storageMessage.value = if (result.deletedCount <= 1) {
                        "Song deleted from device storage"
                    } else {
                        "${result.deletedCount} songs deleted from device storage"
                    }
                }
                is StorageDeleteResult.Failed -> {
                    _storageMessage.value = result.reason
                }
            }
        }
    }

    fun deleteTrack(id: String) {
        requestDeleteTracks(listOf(id))
    }

    fun onStoragePermissionGranted(request: PendingStorageRequest) {
        _pendingStorageRequest.value = null
        viewModelScope.launch {
            when (request) {
                is PendingStorageRequest.DeleteTracks -> {
                    val currentId = _currentTrack.value?.id
                    val removedCount = repository.finalizeDeletedTracks(request.trackIds)
                    if (currentId != null && currentId in request.trackIds && removedCount > 0) {
                        playNext()
                    }
                    _storageMessage.value = if (removedCount <= 1) {
                        "Song deleted from device storage"
                    } else {
                        "$removedCount songs deleted from device storage"
                    }
                }
                is PendingStorageRequest.WriteTrackTags -> {
                    when (val result = repository.updateTrackWithResult(request.track)) {
                        is TagWriteResult.Success -> {
                            refreshCurrentTrackMetadataAndColors(request.track)
                            _storageMessage.value = if (result.embeddedInFile) {
                                "Tags & artwork saved to song file"
                            } else {
                                "Tags updated in library & MediaStore"
                            }
                        }
                        is TagWriteResult.NeedsPermission -> {
                            _storageMessage.value = "Storage permission is still required to edit this file"
                        }
                        is TagWriteResult.Failed -> {
                            refreshCurrentTrackMetadataAndColors(request.track)
                            _storageMessage.value = result.reason
                        }
                    }
                }
            }
        }
    }

    fun onStoragePermissionDenied() {
        _pendingStorageRequest.value = null
        _storageMessage.value = "Storage permission denied — file unchanged"
    }

    fun syncLibraryIfNeeded(minIntervalMs: Long = 2_000L) {
        val app = getApplication<Application>()
        if (!StorageAccessHelper.hasAudioReadAccess(app)) return
        val now = System.currentTimeMillis()
        if (now - lastSyncTimestampMs < minIntervalMs) return
        lastSyncTimestampMs = now
        viewModelScope.launch(Dispatchers.IO) {
            repository.scanMediaStoreDeviceAudio()
        }
    }

    fun createPlaylist(name: String, trackIds: List<String> = emptyList()) {
        viewModelScope.launch {
            repository.createPlaylist(name, trackIds)
        }
    }

    fun addToPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.addToPlaylist(playlistId, trackId)
        }
    }

    fun removeFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.removeFromPlaylist(playlistId, trackId)
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
        }
    }

    fun clearPlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.clearPlaylist(playlistId)
        }
    }

    fun updatePlaylistTracks(playlistId: String, trackIds: List<String>) {
        viewModelScope.launch {
            repository.updatePlaylistTracks(playlistId, trackIds)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun clearLibrary() {
        viewModelScope.launch {
            repository.clearLibrary()
        }
    }

    fun importUris(uris: List<Uri>, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.importAudioUris(uris)
            onDone(count)
        }
    }

    fun importAudioUrisToPlaylist(uris: List<Uri>, playlistId: String, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.importAudioUrisToPlaylist(uris, playlistId)
            onDone(count)
        }
    }

    fun scanDeviceAudio(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.scanMediaStoreDeviceAudio()
            onDone(count)
        }
    }

    override fun onCleared() {
        if (isServiceBound) {
            getApplication<Application>().unbindService(serviceConnection)
            isServiceBound = false
        }
        super.onCleared()
    }
}
