package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val mime: String = "audio/mpeg",
    val size: Long = 0L,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String? = null,
    val genre: String? = null,
    val year: String? = null,
    val trackNo: Int? = null,
    val durationMs: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val playCount: Int = 0,
    val lastPlayedAt: Long? = null,
    val isFavorite: Boolean = false,
    val filePath: String? = null,
    val contentUri: String? = null,
    val artworkPath: String? = null
)
