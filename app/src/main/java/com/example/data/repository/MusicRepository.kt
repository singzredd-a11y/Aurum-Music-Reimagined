package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.room.withTransaction
import com.example.data.SampleAudioGenerator
import com.example.data.db.AppDatabase
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity
import com.example.data.model.UserSettings
import android.media.MediaScannerConnection
import com.example.ui.components.ArtworkLoaderCache
import com.example.ui.theme.ChannelGrade
import com.example.ui.theme.ColorAppearancePresets
import com.example.ui.theme.ColorAppearanceSettings
import com.example.ui.theme.MaterialYouColorExtractor
import com.example.util.SongTagEmbedder
import com.example.util.StorageAccessHelper
import com.example.util.StorageDeleteResult
import com.example.util.TagWriteResult
import com.example.util.TrackSorter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream

class MusicRepository(private val context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val trackDao = db.trackDao()
    private val playlistDao = db.playlistDao()

    val allTracks: Flow<List<TrackEntity>> = trackDao.getAllTracks()
    val allPlaylists: Flow<List<PlaylistEntity>> = playlistDao.getAllPlaylists()

    private val prefs: SharedPreferences =
        context.getSharedPreferences("aurum_user_settings", Context.MODE_PRIVATE)

    private val settingsHolder =
        getOrCreateSettingsHolder(context.applicationContext ?: context) { loadSettingsFromPrefs() }
    private val _settings: MutableStateFlow<UserSettings> = settingsHolder.mutable
    val settings: StateFlow<UserSettings> = settingsHolder.readonly

    init {
        if (!prefs.getBoolean(KEY_LEGACY_SAMPLES_CLEANED, false)) {
            CoroutineScope(Dispatchers.IO).launch {
                // One-time cleanup so subsequent app startups perform zero unnecessary DB deletes or disk stats
                val sampleIds = listOf("sample-track-1", "sample-track-2", "sample-track-3", "sample-track-4")
                for (sId in sampleIds) {
                    trackDao.deleteTrackById(sId)
                }
                try {
                    val samplesDir = File(context.filesDir, "sample_audio")
                    if (samplesDir.exists()) {
                        samplesDir.deleteRecursively()
                    }
                } catch (_: Exception) {
                    // Ignore cleanup error
                }
                prefs.edit().putBoolean(KEY_LEGACY_SAMPLES_CLEANED, true).apply()
            }
        }
    }

    private fun loadSettingsFromPrefs(): UserSettings {
        val eqString = prefs.getString("eq_bands", DEFAULT_EQ_BANDS_STR) ?: DEFAULT_EQ_BANDS_STR
        val bands = if (eqString == DEFAULT_EQ_BANDS_STR) {
            DEFAULT_EQ_BANDS
        } else {
            eqString.split(",").mapNotNull { it.toIntOrNull() }.let {
                if (it.size == 10) it
                else if (it.size == 6) it + listOf(0, 0, 0, 0)
                else DEFAULT_EQ_BANDS
            }
        }

        val colorAppearance = ColorAppearanceSettings(
            enabled = prefs.getBoolean("cas_enabled", true),
            activePreset = prefs.getString("cas_preset", "default") ?: "default",
            redGrade = ChannelGrade(
                saturation = prefs.getFloat("cas_red_sat", 0f),
                brightness = prefs.getFloat("cas_red_bri", 0f)
            ),
            orangeGrade = ChannelGrade(
                saturation = prefs.getFloat("cas_orange_sat", 0f),
                brightness = prefs.getFloat("cas_orange_bri", 0f)
            ),
            yellowGrade = ChannelGrade(
                saturation = prefs.getFloat("cas_yellow_sat", 0f),
                brightness = prefs.getFloat("cas_yellow_bri", 0f)
            ),
            greenGrade = ChannelGrade(
                saturation = prefs.getFloat("cas_green_sat", 0f),
                brightness = prefs.getFloat("cas_green_bri", 0f)
            ),
            cyanGrade = ChannelGrade(
                saturation = prefs.getFloat("cas_cyan_sat", 0f),
                brightness = prefs.getFloat("cas_cyan_bri", 0f)
            ),
            blueGrade = ChannelGrade(
                saturation = prefs.getFloat("cas_blue_sat", 0f),
                brightness = prefs.getFloat("cas_blue_bri", 0f)
            ),
            purpleGrade = ChannelGrade(
                saturation = prefs.getFloat("cas_purple_sat", 0f),
                brightness = prefs.getFloat("cas_purple_bri", 0f)
            ),
            pinkGrade = ChannelGrade(
                saturation = prefs.getFloat("cas_pink_sat", 0f),
                brightness = prefs.getFloat("cas_pink_bri", 0f)
            ),
            neutralGrade = ChannelGrade(
                saturation = 0f,
                brightness = prefs.getFloat("cas_neutral_bri", 0f)
            )
        )

        return UserSettings(
            themeMode = prefs.getString("theme_mode", "dark") ?: "dark",
            hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
            dynamicColor = prefs.getBoolean("dynamic_color", true),
            eqEnabled = prefs.getBoolean("eq_enabled", false),
            eqBands = bands,
            preset = prefs.getString("preset", "Flat") ?: "Flat",
            preampDb = prefs.getInt("preamp_db", 0),
            crossfadeSec = prefs.getInt("crossfade_sec", 0),
            gapless = prefs.getBoolean("gapless", true),
            normalizeLoudness = prefs.getBoolean("normalize_loudness", false),
            batterySaver = prefs.getBoolean("battery_saver", false),
            reducedMotion = prefs.getBoolean("reduced_motion", false),
            onboarded = prefs.getBoolean("onboarded", false),
            autoScanDevice = prefs.getBoolean("auto_scan_device", true),
            deviceFolder = prefs.getString("device_folder", "") ?: "",
            playerTheme = prefs.getString("player_theme", "aurum") ?: "aurum",
            speedRate = prefs.getFloat("speed_rate", 1.0f),
            pitchRatio = prefs.getFloat("pitch_ratio", 1.0f),
            pitchCorrection = prefs.getBoolean("pitch_correction", false),
            dolbyAtmosEnabled = prefs.getBoolean("dolby_atmos_enabled", false),
            playbackMode = prefs.getString("playback_mode", "Normal") ?: "Normal",
            showSongInfo = prefs.getBoolean("show_song_info", false),
            showVolumeSlider = prefs.getBoolean("show_volume_slider", true),
            fontFace = run {
                val saved = prefs.getString("font_face", "manrope") ?: "manrope"
                if (saved.equals("worksans", ignoreCase = true) || saved.equals("work_sans", ignoreCase = true)) {
                    prefs.edit().putString("font_face", "plusjakartasans").apply()
                    "plusjakartasans"
                } else {
                    saved
                }
            },
            liquidGlassEnabled = prefs.getBoolean("liquid_glass_enabled", true),
            appBackgroundStyle = prefs.getString("app_background_style", "deep_red") ?: "deep_red",
            colorAppearance = colorAppearance,
            sortKey = prefs.getString("sort_key", "added") ?: "added",
            sortAsc = prefs.getBoolean("sort_asc", false),
            defaultTab = run {
                val raw = prefs.getInt("default_tab", 0)
                if (!prefs.getBoolean("tab_order_v2", false)) {
                    val migrated = if (raw == 2) 3 else if (raw == 3) 2 else raw
                    prefs.edit().putInt("default_tab", migrated).putBoolean("tab_order_v2", true).apply()
                    migrated
                } else raw
            },
            keepScreenOnLyrics = prefs.getBoolean("keep_screen_on_lyrics", false),
            pauseOnZeroVolume = prefs.getBoolean("pause_on_zero_volume", false),
            audioFadeMs = prefs.getInt("audio_fade_ms", 0),
            lockscreenOverlay = prefs.getBoolean("lockscreen_overlay", false),
            profilePicturePath = prefs.getString("profile_picture_path", null)
        )
    }

    suspend fun updateSettings(update: (UserSettings) -> UserSettings) {
        withContext(Dispatchers.IO) {
            val current = _settings.value
            val next = update(current)
            _settings.value = next

            val ca = next.colorAppearance
            prefs.edit()
                .putString("theme_mode", next.themeMode)
                .putBoolean("haptics_enabled", next.hapticsEnabled)
                .putBoolean("dynamic_color", next.dynamicColor)
                .putBoolean("eq_enabled", next.eqEnabled)
                .putString("eq_bands", next.eqBands.joinToString(","))
                .putString("preset", next.preset)
                .putInt("preamp_db", next.preampDb)
                .putInt("crossfade_sec", next.crossfadeSec)
                .putBoolean("gapless", next.gapless)
                .putBoolean("normalize_loudness", next.normalizeLoudness)
                .putBoolean("battery_saver", next.batterySaver)
                .putBoolean("reduced_motion", next.reducedMotion)
                .putBoolean("onboarded", next.onboarded)
                .putBoolean("auto_scan_device", next.autoScanDevice)
                .putString("device_folder", next.deviceFolder)
                .putString("player_theme", next.playerTheme)
                .putFloat("speed_rate", next.speedRate)
                .putFloat("pitch_ratio", next.pitchRatio)
                .putBoolean("pitch_correction", next.pitchCorrection)
                .putBoolean("dolby_atmos_enabled", next.dolbyAtmosEnabled)
                .putString("playback_mode", next.playbackMode)
                .putBoolean("show_song_info", next.showSongInfo)
                .putBoolean("show_volume_slider", next.showVolumeSlider)
                .putString("font_face", next.fontFace)
                .putBoolean("liquid_glass_enabled", next.liquidGlassEnabled)
                .putString("app_background_style", next.appBackgroundStyle)
                .putBoolean("cas_enabled", ca.enabled)
                .putString("cas_preset", ca.activePreset)
                .putFloat("cas_red_sat", ca.redGrade.saturation)
                .putFloat("cas_red_bri", ca.redGrade.brightness)
                .putFloat("cas_orange_sat", ca.orangeGrade.saturation)
                .putFloat("cas_orange_bri", ca.orangeGrade.brightness)
                .putFloat("cas_yellow_sat", ca.yellowGrade.saturation)
                .putFloat("cas_yellow_bri", ca.yellowGrade.brightness)
                .putFloat("cas_green_sat", ca.greenGrade.saturation)
                .putFloat("cas_green_bri", ca.greenGrade.brightness)
                .putFloat("cas_cyan_sat", ca.cyanGrade.saturation)
                .putFloat("cas_cyan_bri", ca.cyanGrade.brightness)
                .putFloat("cas_blue_sat", ca.blueGrade.saturation)
                .putFloat("cas_blue_bri", ca.blueGrade.brightness)
                .putFloat("cas_purple_sat", ca.purpleGrade.saturation)
                .putFloat("cas_purple_bri", ca.purpleGrade.brightness)
                .putFloat("cas_pink_sat", ca.pinkGrade.saturation)
                .putFloat("cas_pink_bri", ca.pinkGrade.brightness)
                .putFloat("cas_neutral_bri", ca.neutralGrade.brightness)
                .putString("sort_key", next.sortKey)
                .putBoolean("sort_asc", next.sortAsc)
                .putInt("default_tab", next.defaultTab)
                .putBoolean("keep_screen_on_lyrics", next.keepScreenOnLyrics)
                .putBoolean("pause_on_zero_volume", next.pauseOnZeroVolume)
                .putInt("audio_fade_ms", next.audioFadeMs)
                .putBoolean("lockscreen_overlay", next.lockscreenOverlay)
                .putString("profile_picture_path", next.profilePicturePath)
                .commit()
        }
    }

    var hasCompletedInitialScan: Boolean
        get() = prefs.getBoolean("has_completed_initial_scan", false)
        set(value) = prefs.edit().putBoolean("has_completed_initial_scan", value).apply()

    suspend fun recordPlay(id: String) {
        withContext(Dispatchers.IO) {
            trackDao.recordPlay(id)
        }
    }

    suspend fun toggleFavorite(id: String) {
        withContext(Dispatchers.IO) {
            trackDao.toggleFavorite(id)
        }
    }

    suspend fun updateTrackWithResult(track: TrackEntity): TagWriteResult {
        return withContext(Dispatchers.IO) {
            val previousTrack = trackDao.getTrackById(track.id)
            val writeResult = SongTagEmbedder.embedTagsAndArtwork(context, track)
            if (writeResult is TagWriteResult.NeedsPermission) {
                return@withContext writeResult
            }
            trackDao.updateTrack(track)
            ArtworkLoaderCache.invalidateTrackArtwork(
                context = context,
                artworkPath = previousTrack?.artworkPath,
                fallbackFilePath = previousTrack?.filePath,
                fallbackContentUri = previousTrack?.contentUri
            )
            ArtworkLoaderCache.invalidateTrackArtwork(
                context = context,
                artworkPath = track.artworkPath,
                fallbackFilePath = track.filePath,
                fallbackContentUri = track.contentUri
            )
            MaterialYouColorExtractor.invalidateTrackColors(
                previousTrack?.artworkPath,
                previousTrack?.filePath,
                previousTrack?.contentUri,
                track.artworkPath,
                track.filePath,
                track.contentUri
            )
            writeResult
        }
    }

    suspend fun updateTrack(track: TrackEntity) {
        updateTrackWithResult(track)
    }

    suspend fun purgeMissingTrack(id: String) {
        withContext(Dispatchers.IO) {
            val track = trackDao.getTrackById(id) ?: return@withContext
            removeTracksFromDbAndPlaylists(listOf(track))
        }
    }

    suspend fun finalizeDeletedTracks(trackIds: List<String>): Int {
        if (trackIds.isEmpty()) return 0
        return withContext(Dispatchers.IO) {
            val toRemove = mutableListOf<TrackEntity>()
            for (id in trackIds.distinct()) {
                val track = trackDao.getTrackById(id) ?: continue
                val appOwned = StorageAccessHelper.isAppOwnedFile(context, track.filePath)
                if (appOwned) {
                    track.filePath?.let { path ->
                        try {
                            File(path).delete()
                        } catch (_: Exception) {}
                    }
                    toRemove.add(track)
                } else if (!isTrackPhysicallyAvailable(context, track)) {
                    toRemove.add(track)
                }
            }
            if (toRemove.isNotEmpty()) {
                removeTracksFromDbAndPlaylists(toRemove)
            }
            toRemove.size
        }
    }

    suspend fun deleteTracksPhysically(ids: List<String>): StorageDeleteResult {
        if (ids.isEmpty()) return StorageDeleteResult.Deleted(0)
        return withContext(Dispatchers.IO) {
            val deletedTracks = mutableListOf<TrackEntity>()
            val pendingTrackIds = mutableListOf<String>()
            val needsPermissionUris = mutableListOf<Uri>()
            var recoverableIntentSender: android.content.IntentSender? = null
            var lastErrorReason: String? = null

            for (id in ids.distinct()) {
                val track = trackDao.getTrackById(id) ?: continue
                val filePath = track.filePath
                val contentUri = track.contentUri?.takeIf { it.isNotBlank() }?.let {
                    try { Uri.parse(it) } catch (_: Exception) { null }
                }

                // 1. App-owned imported audio files can always be deleted directly
                if (StorageAccessHelper.isAppOwnedFile(context, filePath)) {
                    val file = filePath?.let { File(it) }
                    val removed = try {
                        file == null || !file.exists() || file.delete()
                    } catch (e: Exception) {
                        lastErrorReason = e.message
                        false
                    }
                    if (removed) {
                        deletedTracks.add(track)
                    }
                    continue
                }

                // 2. Device storage / MediaStore files
                var fileRemoved = false
                var sawSecurityException = false
                val targetFile = filePath?.takeIf { it.isNotBlank() }?.let { File(it) }

                if (targetFile != null) {
                    if (!targetFile.exists()) {
                        fileRemoved = true
                    } else {
                        try {
                            if (targetFile.delete() && !targetFile.exists()) {
                                fileRemoved = true
                            }
                        } catch (e: SecurityException) {
                            sawSecurityException = true
                            if (recoverableIntentSender == null) {
                                recoverableIntentSender = StorageAccessHelper.resolveRecoverableSecurityIntentSender(e)
                            }
                        } catch (e: Exception) {
                            lastErrorReason = e.message
                        }
                    }
                }

                var mediaStoreRemoved = false
                if (contentUri != null && contentUri.scheme == "content") {
                    try {
                        val rows = context.contentResolver.delete(contentUri, null, null)
                        if (rows > 0) {
                            mediaStoreRemoved = true
                        }
                    } catch (e: SecurityException) {
                        sawSecurityException = true
                        if (recoverableIntentSender == null) {
                            recoverableIntentSender = StorageAccessHelper.resolveRecoverableSecurityIntentSender(e)
                        }
                    } catch (e: Exception) {
                        lastErrorReason = e.message
                    }
                } else if (!filePath.isNullOrBlank()) {
                    try {
                        val rows = context.contentResolver.delete(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            "${MediaStore.Audio.Media.DATA} = ?",
                            arrayOf(filePath)
                        )
                        if (rows > 0) {
                            mediaStoreRemoved = true
                        }
                    } catch (e: SecurityException) {
                        sawSecurityException = true
                        if (recoverableIntentSender == null) {
                            recoverableIntentSender = StorageAccessHelper.resolveRecoverableSecurityIntentSender(e)
                        }
                    } catch (e: Exception) {
                        lastErrorReason = e.message
                    }
                }

                // Notify MediaScanner if physical file was removed directly so File Manager & MediaStore stay in sync
                if (fileRemoved && !filePath.isNullOrBlank()) {
                    try {
                        MediaScannerConnection.scanFile(
                            context,
                            arrayOf(filePath),
                            null
                        ) { _, _ -> }
                    } catch (_: Exception) {}
                }

                val physicallyGone = (targetFile == null || !targetFile.exists()) &&
                    (fileRemoved || mediaStoreRemoved || !isTrackPhysicallyAvailable(context, track))

                if (physicallyGone || (fileRemoved && !sawSecurityException)) {
                    deletedTracks.add(track)
                } else if (contentUri != null && contentUri.scheme == "content") {
                    pendingTrackIds.add(track.id)
                    needsPermissionUris.add(contentUri)
                } else {
                    val resolvedUri = if (!filePath.isNullOrBlank()) resolveMediaStoreUriForPath(filePath) else null
                    if (resolvedUri != null) {
                        pendingTrackIds.add(track.id)
                        needsPermissionUris.add(resolvedUri)
                    } else if (!isTrackPhysicallyAvailable(context, track)) {
                        deletedTracks.add(track)
                    } else {
                        lastErrorReason = lastErrorReason ?: "Unable to delete file from device storage"
                    }
                }
            }

            if (deletedTracks.isNotEmpty()) {
                removeTracksFromDbAndPlaylists(deletedTracks)
            }

            if (pendingTrackIds.isNotEmpty() && needsPermissionUris.isNotEmpty()) {
                val consentSender = StorageAccessHelper.createDeleteIntentSender(context, needsPermissionUris)
                    ?: recoverableIntentSender
                if (consentSender != null) {
                    return@withContext StorageDeleteResult.NeedsPermission(
                        intentSender = consentSender,
                        pendingTrackIds = pendingTrackIds,
                        deletedTrackIds = deletedTracks.map { it.id }
                    )
                }
            }

            if (deletedTracks.isNotEmpty() || pendingTrackIds.isEmpty()) {
                StorageDeleteResult.Deleted(deletedTracks.size)
            } else {
                StorageDeleteResult.Failed(lastErrorReason ?: "Storage permission denied")
            }
        }
    }

    suspend fun deleteTrack(id: String) {
        deleteTracksPhysically(listOf(id))
    }

    private fun resolveMediaStoreUriForPath(path: String): Uri? {
        return try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Audio.Media._ID),
                "${MediaStore.Audio.Media.DATA} = ?",
                arrayOf(path),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(0)
                    Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id.toString())
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    internal suspend fun removeTracksFromDbAndPlaylists(tracksToRemove: List<TrackEntity>) {
        if (tracksToRemove.isEmpty()) return
        val idsToRemove = tracksToRemove.map { it.id }.toSet()

        db.withTransaction {
            for (track in tracksToRemove) {
                trackDao.deleteTrackById(track.id)
            }
            val playlists = playlistDao.getAllPlaylistsSnapshot()
            for (playlist in playlists) {
                val jsonArray = try {
                    JSONArray(playlist.trackIdsJson)
                } catch (_: Exception) {
                    continue
                }
                val filtered = mutableListOf<String>()
                var changed = false
                for (i in 0 until jsonArray.length()) {
                    val item = jsonArray.optString(i)
                    if (item in idsToRemove) {
                        changed = true
                    } else if (item.isNotBlank()) {
                        filtered.add(item)
                    }
                }
                if (changed) {
                    val updatedJson = JSONArray()
                    filtered.forEach { updatedJson.put(it) }
                    playlistDao.updatePlaylist(playlist.copy(trackIdsJson = updatedJson.toString()))
                }
            }
        }

        // Clean owned cached/custom artwork files and in-memory caches after DB commit
        for (track in tracksToRemove) {
            track.artworkPath?.let { artPath ->
                try {
                    val artFile = File(artPath)
                    if (
                        artFile.exists() &&
                        StorageAccessHelper.isAppOwnedFile(context, artPath) &&
                        (artPath.contains("album_art") ||
                            artPath.contains("album_thumbs") ||
                            artPath.contains("custom_artwork") ||
                            artPath.contains("album_art_cache"))
                    ) {
                        artFile.delete()
                    }
                } catch (_: Exception) {}
            }
            ArtworkLoaderCache.invalidateTrackArtwork(
                context = context,
                artworkPath = track.artworkPath,
                fallbackFilePath = track.filePath,
                fallbackContentUri = track.contentUri
            )
            MaterialYouColorExtractor.invalidateTrackColors(
                track.artworkPath,
                track.filePath,
                track.contentUri
            )
        }
    }

    suspend fun createPlaylist(name: String, trackIds: List<String> = emptyList()): PlaylistEntity {
        return withContext(Dispatchers.IO) {
            val jsonArray = JSONArray()
            trackIds.forEach { jsonArray.put(it) }
            val playlist = PlaylistEntity(
                id = "pl-${System.currentTimeMillis()}-${(1000..9999).random()}",
                name = name,
                trackIdsJson = jsonArray.toString(),
                createdAt = System.currentTimeMillis()
            )
            playlistDao.insertPlaylist(playlist)
            playlist
        }
    }

    suspend fun addToPlaylist(playlistId: String, trackId: String) {
        withContext(Dispatchers.IO) {
            val playlist = playlistDao.getPlaylistById(playlistId) ?: return@withContext
            val jsonArray = JSONArray(playlist.trackIdsJson)
            val currentList = mutableListOf<String>()
            for (i in 0 until jsonArray.length()) {
                currentList.add(jsonArray.getString(i))
            }
            if (!currentList.contains(trackId)) {
                currentList.add(trackId)
                val newArray = JSONArray()
                currentList.forEach { newArray.put(it) }
                playlistDao.updatePlaylist(playlist.copy(trackIdsJson = newArray.toString()))
            }
        }
    }

    suspend fun removeFromPlaylist(playlistId: String, trackId: String) {
        withContext(Dispatchers.IO) {
            val playlist = playlistDao.getPlaylistById(playlistId) ?: return@withContext
            val jsonArray = JSONArray(playlist.trackIdsJson)
            val newList = mutableListOf<String>()
            for (i in 0 until jsonArray.length()) {
                val id = jsonArray.getString(i)
                if (id != trackId) newList.add(id)
            }
            val newArray = JSONArray()
            newList.forEach { newArray.put(it) }
            playlistDao.updatePlaylist(playlist.copy(trackIdsJson = newArray.toString()))
        }
    }

    suspend fun renamePlaylist(playlistId: String, newName: String) {
        withContext(Dispatchers.IO) {
            val playlist = playlistDao.getPlaylistById(playlistId) ?: return@withContext
            playlistDao.updatePlaylist(playlist.copy(name = newName.trim()))
        }
    }

    suspend fun clearPlaylist(playlistId: String) {
        withContext(Dispatchers.IO) {
            val playlist = playlistDao.getPlaylistById(playlistId) ?: return@withContext
            playlistDao.updatePlaylist(playlist.copy(trackIdsJson = "[]"))
        }
    }

    suspend fun updatePlaylistTracks(playlistId: String, trackIds: List<String>) {
        withContext(Dispatchers.IO) {
            val playlist = playlistDao.getPlaylistById(playlistId) ?: return@withContext
            val newArray = JSONArray()
            trackIds.distinct().forEach { newArray.put(it) }
            playlistDao.updatePlaylist(playlist.copy(trackIdsJson = newArray.toString()))
        }
    }

    suspend fun deletePlaylist(playlistId: String) {
        withContext(Dispatchers.IO) {
            playlistDao.deletePlaylistById(playlistId)
        }
    }

    suspend fun importAudioUrisToPlaylist(uris: List<Uri>, playlistId: String): Int {
        return withContext(Dispatchers.IO) {
            val count = importAudioUris(uris)
            val all = TrackSorter.sortTracks(trackDao.getAllTracksSnapshot(), "added", false)
            val recent = all.take(count)
            recent.forEach { track ->
                addToPlaylist(playlistId, track.id)
            }
            count
        }
    }

    suspend fun clearLibrary() {
        withContext(Dispatchers.IO) {
            trackDao.clearAll()
            playlistDao.clearAll()
        }
    }

    suspend fun importAudioUris(uris: List<Uri>): Int {
        return withContext(Dispatchers.IO) {
            var count = 0
            val batchTimestampBase = System.currentTimeMillis()
            val importDir = File(context.filesDir, "imported_music").apply {
                if (!exists()) mkdirs()
            }
            val artDir = File(context.filesDir, "album_art").apply {
                if (!exists()) mkdirs()
            }

            for (uri in uris) {
                try {
                    val fileName = getFileNameFromUri(uri) ?: "imported_${batchTimestampBase}_$count.mp3"
                    val destFile = File(importDir, "${batchTimestampBase}_${count}_$fileName")

                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    }

                    if (destFile.exists() && destFile.length() > 0) {
                        val trackId = "imported-${destFile.name}-${destFile.length()}"
                        var title = fileName.substringBeforeLast(".").replace("_", " ").trim()
                        var artist = "Unknown Artist"
                        var album = "Imported Songs"
                        var genre: String? = null
                        var year: String? = null
                        var durationMs = 180000L
                        var artworkPath: String? = null

                        var mmr: android.media.MediaMetadataRetriever? = null
                        try {
                            mmr = android.media.MediaMetadataRetriever()
                            mmr.setDataSource(destFile.absolutePath)
                            val metaTitle = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE)
                            val metaArtist = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST)
                            val metaAlbum = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM)
                            val metaGenre = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_GENRE)
                            val metaYear = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_YEAR)
                            val metaDur = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)

                            if (!metaTitle.isNullOrBlank()) title = metaTitle.trim()
                            if (!metaArtist.isNullOrBlank()) artist = metaArtist.trim()
                            if (!metaAlbum.isNullOrBlank()) album = metaAlbum.trim()
                            genre = metaGenre
                            year = metaYear
                            durationMs = metaDur?.toLongOrNull() ?: estimateDurationMs(destFile)

                            val artBytes = mmr.embeddedPicture
                            if (artBytes != null && artBytes.isNotEmpty()) {
                                val artFile = File(artDir, "art_${trackId.hashCode().toUInt()}.jpg")
                                FileOutputStream(artFile).use { it.write(artBytes) }
                                artworkPath = artFile.absolutePath
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        } finally {
                            try {
                                mmr?.release()
                            } catch (e: Exception) {
                                // ignore
                            }
                        }

                        val track = TrackEntity(
                            id = trackId,
                            fileName = fileName,
                            mime = context.contentResolver.getType(uri) ?: "audio/mpeg",
                            size = destFile.length(),
                            title = if (title.isNotEmpty()) title else "Imported Track",
                            artist = artist,
                            album = album,
                            genre = genre,
                            year = year,
                            artworkPath = artworkPath,
                            durationMs = durationMs,
                            addedAt = batchTimestampBase + count,
                            filePath = destFile.absolutePath,
                            contentUri = uri.toString()
                        )
                        trackDao.insertTrack(track)
                        count++
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            count
        }
    }

    suspend fun scanMediaStoreDeviceAudio(): Int {
        return withContext(Dispatchers.IO) {
            val existingTracks = trackDao.getAllTracksSnapshot()
            val existingById = existingTracks.associateBy { it.id }
            val existingByPath = existingTracks
                .filter { !it.filePath.isNullOrBlank() }
                .associateBy { it.filePath!! }

            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.YEAR,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DATE_ADDED,
                MediaStore.Audio.Media.DATE_MODIFIED
            )

            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            val cursor: Cursor? = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC, ${MediaStore.Audio.Media._ID} DESC"
            )

            val newTracks = ArrayList<TrackEntity>(64)
            val timestampRepairs = ArrayList<Pair<String, Long>>()
            val seenTrackIds = HashSet<String>(existingTracks.size.coerceAtLeast(64))
            val scanBaseMs = System.currentTimeMillis()
            var rowIndex = 0
            var count = 0

            val maxValidTimestampMs = scanBaseMs + 86_400_000L

            cursor?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dataCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val yearCol = c.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val albumIdCol = c.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val dateAddedCol = c.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val dateModifiedCol = c.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)

                while (c.moveToNext()) {
                    rowIndex++
                    val mediaId = c.getLong(idCol)
                    val trackId = "mediastore-$mediaId"
                    val path = c.getString(dataCol)
                    if (path.isNullOrBlank()) continue

                    val size = c.getLong(sizeCol)
                    if (size <= 0L) {
                        val file = File(path)
                        if (!file.exists() || file.length() <= 0L) {
                            continue
                        }
                    }

                    seenTrackIds.add(trackId)

                    val dateAddedRaw = if (dateAddedCol >= 0) c.getLong(dateAddedCol) else null
                    val dateModifiedRaw = if (dateModifiedCol >= 0) c.getLong(dateModifiedCol) else null
                    val mediaStoreResolved = TrackSorter.normalizeMediaStoreTimestampMs(
                        dateAddedRaw = dateAddedRaw,
                        dateModifiedRaw = dateModifiedRaw,
                        fileLastModifiedMs = null,
                        fallbackMs = 0L,
                        maxValidMs = maxValidTimestampMs
                    )
                    val fallbackLastModified = if (mediaStoreResolved == 0L) {
                        File(path).lastModified().takeIf { it > 0L }
                    } else null
                    val resolvedAddedAt = if (mediaStoreResolved > 0L) {
                        mediaStoreResolved
                    } else {
                        TrackSorter.normalizeMediaStoreTimestampMs(
                            dateAddedRaw = null,
                            dateModifiedRaw = null,
                            fileLastModifiedMs = fallbackLastModified,
                            fallbackMs = 0L,
                            maxValidMs = maxValidTimestampMs
                        )
                    }

                    // Fast check: if track is already in Room, repair broken legacy/unit-mismatched/future timestamps without touching user-edited metadata
                    val existingTrack = existingById[trackId] ?: existingByPath[path]
                    if (existingTrack != null) {
                        seenTrackIds.add(existingTrack.id)
                        val existingNormalized = TrackSorter.normalizeTimestampMs(existingTrack.addedAt)
                        val existingIsBogusFuture = existingNormalized > maxValidTimestampMs
                        val shouldRepair = (resolvedAddedAt > 0L && existingTrack.addedAt != resolvedAddedAt) ||
                            (resolvedAddedAt == 0L && existingIsBogusFuture)
                        if (shouldRepair) {
                            timestampRepairs.add(existingTrack.id to resolvedAddedAt)
                        }
                        continue
                    }

                    val duration = c.getLong(durationCol)

                    val slashIdx = path.lastIndexOf(File.separatorChar)
                    val fileName = if (slashIdx >= 0 && slashIdx < path.length - 1) path.substring(slashIdx + 1) else path
                    val dotIdx = fileName.lastIndexOf('.')
                    val nameWithoutExt = if (dotIdx > 0) fileName.substring(0, dotIdx) else fileName

                    var title = c.getString(titleCol)?.trim().orEmpty()
                    if (title.isBlank() || title.equals("<unknown>", ignoreCase = true)) {
                        title = nameWithoutExt
                    }

                    var artist = c.getString(artistCol)?.trim().orEmpty()
                    if (artist.isBlank() || artist.equals("<unknown>", ignoreCase = true)) {
                        artist = "Unknown Artist"
                    }

                    var album = c.getString(albumCol)?.trim().orEmpty()
                    if (album.isBlank() || album.equals("<unknown>", ignoreCase = true)) {
                        album = "Unknown Album"
                    }

                    val year = if (yearCol >= 0) c.getString(yearCol) else null
                    val albumId = if (albumIdCol >= 0) c.getLong(albumIdCol) else -1L

                    val contentUri = Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId.toString()).toString()
                    val albumArtUri = if (albumId > 0) {
                        Uri.parse("content://media/external/audio/albumart/$albumId").toString()
                    } else null

                    val track = TrackEntity(
                        id = trackId,
                        fileName = fileName,
                        mime = "audio/mpeg",
                        size = if (size > 0L) size else 0L,
                        title = title,
                        artist = artist,
                        album = album,
                        genre = null,
                        year = year,
                        artworkPath = albumArtUri,
                        durationMs = if (duration > 0L) duration else 180000L,
                        addedAt = resolvedAddedAt,
                        filePath = path,
                        contentUri = contentUri
                    )
                    newTracks.add(track)
                    count++

                    // Batch insert in chunks of 100 to prevent write lock delays
                    if (newTracks.size >= 100) {
                        trackDao.insertTracks(newTracks)
                        newTracks.clear()
                    }
                }
            }

            // Insert remaining tracks in one fast Room transaction
            if (newTracks.isNotEmpty()) {
                trackDao.insertTracks(newTracks)
            }

            // Synchronize any previously scanned tracks whose addedAt was captured at scan time instead of DATE_ADDED
            if (timestampRepairs.isNotEmpty()) {
                db.withTransaction {
                    for ((id, repairedTs) in timestampRepairs) {
                        trackDao.updateTrackAddedAt(id, repairedTs)
                    }
                }
            }

            // Permanently prune ghost tracks removed in device File Manager or missing on disk
            val staleTracks = mutableListOf<TrackEntity>()
            val canPruneMediaStore = cursor != null && StorageAccessHelper.hasAudioReadAccess(context)
            val hasAllFilesAccess = StorageAccessHelper.hasAllFilesAccess(context)

            for (existing in existingTracks) {
                when {
                    existing.id.startsWith("imported-") -> {
                        val path = existing.filePath
                        val missing = path.isNullOrBlank() || File(path).let { !it.exists() || it.length() <= 0L }
                        if (missing) {
                            staleTracks.add(existing)
                        }
                    }
                    existing.id.startsWith("mediastore-") && canPruneMediaStore -> {
                        val missingFromCursor = !seenTrackIds.contains(existing.id)
                        val missingOnDisk = if (hasAllFilesAccess && !existing.filePath.isNullOrBlank()) {
                            File(existing.filePath).let { !it.exists() || it.length() <= 0L }
                        } else {
                            !isTrackPhysicallyAvailable(context, existing)
                        }
                        if (missingFromCursor || missingOnDisk) {
                            staleTracks.add(existing)
                        }
                    }
                }
            }
            if (staleTracks.isNotEmpty()) {
                removeTracksFromDbAndPlaylists(staleTracks)
            }

            hasCompletedInitialScan = true
            count
        }
    }

    private fun getFileNameFromUri(uri: Uri): String? {
        var name: String? = null
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) name = cursor.getString(index)
                }
            }
        }
        if (name == null) {
            name = uri.path?.let { File(it).name }
        }
        return name
    }

    private fun estimateDurationMs(file: File): Long {
        var mmr: android.media.MediaMetadataRetriever? = null
        return try {
            mmr = android.media.MediaMetadataRetriever()
            mmr.setDataSource(file.absolutePath)
            val dur = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
            dur?.toLongOrNull() ?: 180000L
        } catch (e: Exception) {
            180000L
        } finally {
            try {
                mmr?.release()
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    companion object {
        private const val KEY_LEGACY_SAMPLES_CLEANED = "legacy_samples_cleaned_v1"
        private const val DEFAULT_EQ_BANDS_STR = "0,0,0,0,0,0,0,0,0,0"
        private val DEFAULT_EQ_BANDS = listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
        private data class SharedSettingsHolder(
            val mutable: MutableStateFlow<UserSettings>,
            val readonly: StateFlow<UserSettings> = mutable.asStateFlow()
        )

        private val sharedSettingsByContext = java.util.WeakHashMap<Context, SharedSettingsHolder>()

        private fun getOrCreateSettingsHolder(
            appContext: Context,
            loader: () -> UserSettings
        ): SharedSettingsHolder {
            return synchronized(sharedSettingsByContext) {
                sharedSettingsByContext[appContext]
                    ?: SharedSettingsHolder(MutableStateFlow(loader())).also {
                        sharedSettingsByContext[appContext] = it
                    }
            }
        }

        fun isTrackPhysicallyAvailable(context: Context, track: TrackEntity): Boolean {
            val filePath = track.filePath
            if (!filePath.isNullOrBlank() && StorageAccessHelper.isAppOwnedFile(context, filePath)) {
                val file = File(filePath)
                return file.exists() && file.length() > 0L
            }
            if (!track.contentUri.isNullOrBlank()) {
                try {
                    val uri = Uri.parse(track.contentUri)
                    if (uri.scheme == "content") {
                        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                            val nonEmpty = pfd.statSize != 0L
                            if (nonEmpty) {
                                if (!filePath.isNullOrBlank() && StorageAccessHelper.hasAllFilesAccess(context)) {
                                    val file = File(filePath)
                                    return file.exists() && file.length() > 0L
                                }
                                return true
                            }
                            return false
                        }
                    }
                } catch (_: Exception) {
                    // Fall back to filePath check below
                }
            }
            if (!filePath.isNullOrBlank()) {
                val file = File(filePath)
                if (file.exists() && file.length() > 0L) return true
            }
            return false
        }
    }
}
