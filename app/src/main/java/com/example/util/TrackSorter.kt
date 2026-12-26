package com.example.util

import com.example.data.model.TrackEntity

/**
 * Deterministic total-order sorting utilities for [TrackEntity] lists.
 *
 * Every sort mode defines a strict, tie-broken ascending comparator, and descending
 * order is produced via [Comparator.reversed] so descending order is always the exact
 * inverse of ascending order regardless of input or database insertion order.
 */
object TrackSorter {

    private const val MIN_VALID_EPOCH_SECONDS = 946_684_800L // 2000-01-01T00:00:00Z
    private const val MAX_SECONDS_VALUE = 9_999_999_999L // ~2286-11-20 in seconds
    private const val MIN_VALID_EPOCH_MS = 946_684_800_000L // 2000-01-01T00:00:00Z
    private const val MIN_MICROSECONDS_VALUE = 1_000_000_000_000_000L
    private const val MIN_NANOSECONDS_VALUE = 1_000_000_000_000_000_000L

    private fun extractMediaStoreSequence(id: String): Long {
        if (!id.startsWith("mediastore-")) return Long.MIN_VALUE
        return id.removePrefix("mediastore-").toLongOrNull() ?: Long.MIN_VALUE
    }

    /**
     * Normalizes a persisted timestamp into milliseconds while preserving small synthetic
     * positive test values (e.g. `10L`, `100L`).
     * - Values <= 0 become `0L` (unknown date).
     * - 10-digit Unix seconds (2000..2286) are converted to milliseconds.
     * - Microsecond / nanosecond timestamps are scaled down to milliseconds.
     */
    fun normalizeTimestampMs(raw: Long): Long {
        if (raw <= 0L) return 0L
        return when {
            raw in MIN_VALID_EPOCH_SECONDS..MAX_SECONDS_VALUE -> raw * 1_000L
            raw >= MIN_NANOSECONDS_VALUE -> raw / 1_000_000L
            raw >= MIN_MICROSECONDS_VALUE -> raw / 1_000L
            else -> raw
        }
    }

    fun normalizeMediaStoreTimestampMs(
        dateAddedRaw: Long?,
        dateModifiedRaw: Long?,
        fileLastModifiedMs: Long?,
        fallbackMs: Long,
        maxValidMs: Long? = null
    ): Long {
        fun toValidMillis(raw: Long?): Long? {
            if (raw == null || raw <= 0L) return null
            val ms = normalizeTimestampMs(raw)
            if (ms < MIN_VALID_EPOCH_MS) return null
            if (maxValidMs != null && ms > maxValidMs) return null
            return ms
        }

        return toValidMillis(dateAddedRaw)
            ?: toValidMillis(dateModifiedRaw)
            ?: toValidMillis(fileLastModifiedMs)
            ?: fallbackMs
    }

    fun comparator(sortKey: String, sortAsc: Boolean): Comparator<TrackEntity> {
        val baseAsc: Comparator<TrackEntity> = when (sortKey) {
            "name" -> compareBy<TrackEntity, String>(String.CASE_INSENSITIVE_ORDER) { it.title.trim() }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.artist.trim() }
                .thenBy { normalizeTimestampMs(it.addedAt) }
                .thenBy { extractMediaStoreSequence(it.id) }
                .thenBy { it.id }

            "duration" -> compareBy<TrackEntity> { it.durationMs }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title.trim() }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.artist.trim() }
                .thenBy { it.id }

            "modified" -> compareBy<TrackEntity> {
                normalizeTimestampMs(it.lastPlayedAt ?: 0L).coerceAtLeast(normalizeTimestampMs(it.addedAt))
            }
                .thenBy { extractMediaStoreSequence(it.id) }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.filePath ?: it.fileName }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title.trim() }
                .thenBy { it.id }

            else -> compareBy<TrackEntity> { normalizeTimestampMs(it.addedAt) }
                .thenBy { extractMediaStoreSequence(it.id) }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.filePath ?: it.fileName }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title.trim() }
                .thenBy { it.id }
        }

        return if (sortAsc) baseAsc else baseAsc.reversed()
    }

    fun sortTracks(
        tracks: List<TrackEntity>,
        sortKey: String,
        sortAsc: Boolean
    ): List<TrackEntity> {
        if (tracks.size <= 1) return tracks
        return tracks.sortedWith(comparator(sortKey = sortKey, sortAsc = sortAsc))
    }
}
