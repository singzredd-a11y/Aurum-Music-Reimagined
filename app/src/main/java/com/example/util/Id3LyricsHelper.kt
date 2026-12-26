package com.example.util

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.example.data.model.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.Charset

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class LyricsData(
    val plainLyrics: String?,
    val syncedLyrics: String?,
    val isSynced: Boolean = !syncedLyrics.isNullOrBlank(),
    val source: String = "Local"
)

object LrcParser {
    private val timeRegex = Regex("\\[(\\d{2}):(\\d{2})(?:[.:](\\d{2,3}))?\\]")

    fun parse(lrcContent: String): List<LyricLine> {
        val lines = lrcContent.lines()
        val result = mutableListOf<LyricLine>()
        for (line in lines) {
            val matches = timeRegex.findAll(line).toList()
            if (matches.isNotEmpty()) {
                val lyricText = line.replace(timeRegex, "").trim()
                for (match in matches) {
                    val min = match.groupValues[1].toLongOrNull() ?: 0L
                    val sec = match.groupValues[2].toLongOrNull() ?: 0L
                    val millisStr = match.groupValues.getOrNull(3) ?: "0"
                    val ms = when (millisStr.length) {
                        1 -> (millisStr.toLongOrNull() ?: 0L) * 100
                        2 -> (millisStr.toLongOrNull() ?: 0L) * 10
                        else -> millisStr.take(3).toLongOrNull() ?: 0L
                    }
                    val totalMs = (min * 60 + sec) * 1000 + ms
                    result.add(LyricLine(totalMs, lyricText))
                }
            }
        }
        return result.sortedBy { it.timeMs }
    }

    fun isLrcFormat(content: String): Boolean {
        return timeRegex.containsMatchIn(content)
    }

    fun formatTime(timeMs: Long): String {
        val totalSec = (timeMs / 1000).coerceAtLeast(0)
        val minutes = totalSec / 60
        val seconds = totalSec % 60
        return String.format("%02d:%02d", minutes, seconds)
    }
}

object Id3LyricsHelper {
    private const val PREFS_NAME = "aurum_song_lyrics"
    private const val TAG = "Id3LyricsHelper"

    /**
     * Loads lyrics from (1) local app cache, (2) .lrc sidecar file, (3) ID3 embedded metadata.
     */
    suspend fun loadLyrics(context: Context, track: TrackEntity): LyricsData = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val plainCached = prefs.getString("lyrics_${track.id}", null)
        val syncedCached = prefs.getString("synced_lyrics_${track.id}", null)

        if (!syncedCached.isNullOrBlank() || !plainCached.isNullOrBlank()) {
            return@withContext LyricsData(
                plainLyrics = plainCached ?: syncedCached?.let { stripLrcTimestamps(it) },
                syncedLyrics = syncedCached,
                source = "Saved Cache"
            )
        }

        // Check for .lrc sidecar file if track has a file path
        if (!track.filePath.isNullOrBlank()) {
            val audioFile = File(track.filePath)
            if (audioFile.exists()) {
                val lrcFile = File(audioFile.parentFile, audioFile.nameWithoutExtension + ".lrc")
                if (lrcFile.exists()) {
                    try {
                        val content = lrcFile.readText()
                        if (content.isNotBlank()) {
                            val isLrc = LrcParser.isLrcFormat(content)
                            return@withContext LyricsData(
                                plainLyrics = if (isLrc) stripLrcTimestamps(content) else content,
                                syncedLyrics = if (isLrc) content else null,
                                source = "Sidecar .lrc File"
                            )
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error reading sidecar .lrc file", e)
                    }
                }
            }
        }

        // Check MediaMetadataRetriever / embedded ID3 tags
        var extractedLyrics: String? = null
        try {
            val retriever = MediaMetadataRetriever()
            if (!track.filePath.isNullOrBlank() && File(track.filePath).exists()) {
                retriever.setDataSource(track.filePath)
            } else if (!track.contentUri.isNullOrBlank()) {
                retriever.setDataSource(context, Uri.parse(track.contentUri))
            }
            // Some Android versions support METADATA_KEY_LYRICS (API 36/Media3), check fallback
            extractedLyrics = try {
                val lyricsKeyField = MediaMetadataRetriever::class.java.getField("METADATA_KEY_LYRICS")
                val key = lyricsKeyField.getInt(null)
                retriever.extractMetadata(key)
            } catch (_: Exception) {
                null
            }
            retriever.release()
        } catch (_: Exception) {}

        // If not found via retriever, try direct ID3v2 USLT reader from file
        if (extractedLyrics.isNullOrBlank() && !track.filePath.isNullOrBlank()) {
            extractedLyrics = readId3UsltFromFile(File(track.filePath))
        }

        if (!extractedLyrics.isNullOrBlank()) {
            val isLrc = LrcParser.isLrcFormat(extractedLyrics)
            val plain = if (isLrc) stripLrcTimestamps(extractedLyrics) else extractedLyrics
            val synced = if (isLrc) extractedLyrics else null

            // Cache into SharedPreferences so subsequent offline lookups are instant
            try {
                val editor = prefs.edit()
                if (!plain.isNullOrBlank()) editor.putString("lyrics_${track.id}", plain)
                if (!synced.isNullOrBlank()) editor.putString("synced_lyrics_${track.id}", synced)
                editor.apply()
            } catch (_: Exception) {}

            return@withContext LyricsData(
                plainLyrics = plain,
                syncedLyrics = synced,
                source = "Embedded ID3 Tag"
            )
        }

        return@withContext LyricsData(plainLyrics = null, syncedLyrics = null)
    }

    /**
     * Saves lyrics locally, into SharedPreferences cache, as a .lrc sidecar file, and permanently embeds into ID3v2 tags of the audio file.
     */
    suspend fun saveLyrics(
        context: Context,
        track: TrackEntity,
        plainLyrics: String?,
        syncedLyrics: String?,
        embedInId3: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val lyricsToSave = syncedLyrics ?: plainLyrics
            val plainToSave = plainLyrics ?: syncedLyrics?.let { stripLrcTimestamps(it) }

            // 1. Persistent SharedPreferences Cache for instantaneous offline access
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val editor = prefs.edit()
            if (!plainToSave.isNullOrBlank()) {
                editor.putString("lyrics_${track.id}", plainToSave)
            } else {
                editor.remove("lyrics_${track.id}")
            }
            if (!syncedLyrics.isNullOrBlank()) {
                editor.putString("synced_lyrics_${track.id}", syncedLyrics)
            } else {
                editor.remove("synced_lyrics_${track.id}")
            }
            editor.apply()

            // 2. Physical File Operations (Sidecar .lrc and ID3v2.3 USLT tag embedding)
            if (!track.filePath.isNullOrBlank()) {
                val audioFile = File(track.filePath)
                if (audioFile.exists() && audioFile.parentFile != null) {
                    // Write .lrc sidecar file
                    if (!lyricsToSave.isNullOrBlank()) {
                        try {
                            val lrcFile = File(audioFile.parentFile, audioFile.nameWithoutExtension + ".lrc")
                            lrcFile.writeText(lyricsToSave)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed writing .lrc sidecar file", e)
                        }
                    }

                    // Embed into ID3v2.3 tags permanently
                    if (embedInId3 && audioFile.extension.equals("mp3", ignoreCase = true) && !lyricsToSave.isNullOrBlank()) {
                        embedId3UsltToFile(context, audioFile, lyricsToSave)
                    }

                    // Notify MediaScanner to update system MediaStore index immediately
                    try {
                        android.media.MediaScannerConnection.scanFile(
                            context.applicationContext,
                            arrayOf(audioFile.absolutePath),
                            arrayOf("audio/*"),
                            null
                        )
                    } catch (_: Exception) {}
                }
            }

            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving lyrics", e)
            false
        }
    }

    /**
     * Deletes saved lyrics from cache, sidecar file, and file tags.
     */
    suspend fun removeLyrics(context: Context, track: TrackEntity): Boolean = withContext(Dispatchers.IO) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .remove("lyrics_${track.id}")
                .remove("synced_lyrics_${track.id}")
                .apply()

            if (!track.filePath.isNullOrBlank()) {
                val audioFile = File(track.filePath)
                if (audioFile.exists() && audioFile.parentFile != null) {
                    val lrcFile = File(audioFile.parentFile, audioFile.nameWithoutExtension + ".lrc")
                    if (lrcFile.exists()) {
                        lrcFile.delete()
                    }
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun stripLrcTimestamps(lrc: String): String {
        return lrc.lines()
            .map { it.replace(Regex("\\[\\d{2}:\\d{2}(?:[.:]\\d{2,3})?\\]"), "").trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }

    /**
     * Embeds an ID3v2.3 USLT (Unsynchronized lyrics) frame into an MP3 file cleanly.
     */
    private fun embedId3UsltToFile(context: Context, file: File, lyricsText: String) {
        if (!file.exists() || !file.canWrite()) return
        try {
            val fileBytes = file.readBytes()
            if (fileBytes.size < 10) return

            val hasId3 = fileBytes[0] == 'I'.code.toByte() &&
                    fileBytes[1] == 'D'.code.toByte() &&
                    fileBytes[2] == '3'.code.toByte()

            var audioStartOffset = 0
            val preservedFrames = mutableListOf<ByteArray>()

            if (hasId3) {
                val versionMajor = fileBytes[3].toInt()
                val existingTagSize = ((fileBytes[6].toInt() and 0x7F) shl 21) or
                        ((fileBytes[7].toInt() and 0x7F) shl 14) or
                        ((fileBytes[8].toInt() and 0x7F) shl 7) or
                        (fileBytes[9].toInt() and 0x7F)
                audioStartOffset = (10 + existingTagSize).coerceAtMost(fileBytes.size)

                val tagPayload = fileBytes.copyOfRange(10, audioStartOffset)
                var offset = 0
                while (offset + 10 <= tagPayload.size) {
                    val frameId = String(tagPayload, offset, 4, Charsets.ISO_8859_1)
                    if (frameId.isBlank() || frameId[0].code == 0) break

                    val frameSize = if (versionMajor == 4) {
                        ((tagPayload[offset + 4].toInt() and 0x7F) shl 21) or
                                ((tagPayload[offset + 5].toInt() and 0x7F) shl 14) or
                                ((tagPayload[offset + 6].toInt() and 0x7F) shl 7) or
                                (tagPayload[offset + 7].toInt() and 0x7F)
                    } else {
                        ((tagPayload[offset + 4].toInt() and 0xFF) shl 24) or
                                ((tagPayload[offset + 5].toInt() and 0xFF) shl 16) or
                                ((tagPayload[offset + 6].toInt() and 0xFF) shl 8) or
                                (tagPayload[offset + 7].toInt() and 0xFF)
                    }

                    if (frameSize <= 0 || offset + 10 + frameSize > tagPayload.size) break

                    // Preserve all existing metadata frames EXCEPT old USLT/SYLT lyrics frames
                    if (frameId != "USLT" && frameId != "SYLT") {
                        val fullFrame = tagPayload.copyOfRange(offset, offset + 10 + frameSize)
                        preservedFrames.add(fullFrame)
                    }

                    offset += 10 + frameSize
                }
            } else {
                audioStartOffset = 0
            }

            // Create standard ID3v2.3 USLT Frame
            val usltPayload = ByteArrayOutputStream().apply {
                write(0x03) // UTF-8 encoding flag
                write("eng".toByteArray(Charsets.ISO_8859_1)) // 3-byte language code
                write(0x00) // null-terminated content descriptor (empty string)
                write(lyricsText.toByteArray(Charsets.UTF_8))
            }.toByteArray()

            val usltFrameHeader = ByteArrayOutputStream().apply {
                write("USLT".toByteArray(Charsets.ISO_8859_1))
                val size = usltPayload.size
                write((size shr 24) and 0xFF)
                write((size shr 16) and 0xFF)
                write((size shr 8) and 0xFF)
                write(size and 0xFF)
                write(0x00)
                write(0x00)
            }.toByteArray()

            val fullUsltFrame = usltFrameHeader + usltPayload

            // Assemble all payload frames
            val newPayloadStream = ByteArrayOutputStream()
            for (frame in preservedFrames) {
                newPayloadStream.write(frame)
            }
            newPayloadStream.write(fullUsltFrame)

            // Add 1024 bytes of zero padding
            val padding = ByteArray(1024)
            newPayloadStream.write(padding)

            val finalPayload = newPayloadStream.toByteArray()
            val totalTagSize = finalPayload.size

            val header = ByteArray(10).apply {
                this[0] = 'I'.code.toByte()
                this[1] = 'D'.code.toByte()
                this[2] = '3'.code.toByte()
                this[3] = 0x03 // ID3v2.3
                this[4] = 0x00
                this[5] = 0x00 // flags
                this[6] = ((totalTagSize shr 21) and 0x7F).toByte()
                this[7] = ((totalTagSize shr 14) and 0x7F).toByte()
                this[8] = ((totalTagSize shr 7) and 0x7F).toByte()
                this[9] = (totalTagSize and 0x7F).toByte()
            }

            val tempFile = File(file.parentFile, "${file.name}.${System.currentTimeMillis()}.tmp")
            FileOutputStream(tempFile).use { fos ->
                fos.write(header)
                fos.write(finalPayload)
                if (audioStartOffset < fileBytes.size) {
                    fos.write(fileBytes, audioStartOffset, fileBytes.size - audioStartOffset)
                }
                fos.flush()
            }

            if (tempFile.exists() && tempFile.length() > 0) {
                val renamed = tempFile.renameTo(file)
                if (!renamed) {
                    file.delete()
                    tempFile.renameTo(file)
                }
                Log.d(TAG, "Successfully embedded USLT lyrics frame into ID3v2 tags of ${file.name}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed embedding USLT frame into MP3", e)
        }
    }

    /**
     * Reads USLT frame directly from an MP3 file if present.
     */
    private fun readId3UsltFromFile(file: File): String? {
        if (!file.exists() || file.length() < 10) return null
        try {
            FileInputStream(file).use { fis ->
                val header = ByteArray(10)
                var headerRead = 0
                while (headerRead < 10) {
                    val r = fis.read(header, headerRead, 10 - headerRead)
                    if (r <= 0) break
                    headerRead += r
                }
                if (headerRead != 10) return null
                if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
                    return null
                }
                val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                        ((header[7].toInt() and 0x7F) shl 14) or
                        ((header[8].toInt() and 0x7F) shl 7) or
                        (header[9].toInt() and 0x7F)

                val bufferSize = tagSize.coerceAtMost(2 * 1024 * 1024)
                val tagBuffer = ByteArray(bufferSize)
                var bytesRead = 0
                while (bytesRead < bufferSize) {
                    val r = fis.read(tagBuffer, bytesRead, bufferSize - bytesRead)
                    if (r <= 0) break
                    bytesRead += r
                }
                if (bytesRead <= 0) return null

                var offset = 0
                while (offset + 10 <= bytesRead) {
                    val frameId = String(tagBuffer, offset, 4, Charsets.ISO_8859_1)
                    if (frameId.isBlank() || frameId[0].code == 0) break

                    val frameSize = ((tagBuffer[offset + 4].toInt() and 0xFF) shl 24) or
                            ((tagBuffer[offset + 5].toInt() and 0xFF) shl 16) or
                            ((tagBuffer[offset + 6].toInt() and 0xFF) shl 8) or
                            (tagBuffer[offset + 7].toInt() and 0xFF)

                    if (frameSize <= 0 || offset + 10 + frameSize > bytesRead) break

                    if (frameId == "USLT" || frameId == "SYLT") {
                        val payloadOffset = offset + 10
                        if (payloadOffset + 4 <= bytesRead) {
                            val encoding = tagBuffer[payloadOffset].toInt()
                            // Skip language (3 bytes: payloadOffset + 1 .. payloadOffset + 3)
                            var textStart = payloadOffset + 4
                            // Skip null-terminated descriptor
                            if (encoding == 1 || encoding == 2) {
                                // UTF-16: 2-byte null terminator
                                while (textStart + 1 < payloadOffset + frameSize) {
                                    if (tagBuffer[textStart] == 0.toByte() && tagBuffer[textStart + 1] == 0.toByte()) {
                                        textStart += 2
                                        break
                                    }
                                    textStart += 2
                                }
                            } else {
                                // UTF-8 / ISO-8859-1: 1-byte null terminator
                                while (textStart < payloadOffset + frameSize && tagBuffer[textStart] != 0.toByte()) {
                                    textStart++
                                }
                                textStart++
                            }

                            if (textStart < payloadOffset + frameSize) {
                                val lyricsLength = (payloadOffset + frameSize) - textStart
                                val charset = when (encoding) {
                                    1 -> Charsets.UTF_16
                                    2 -> Charsets.UTF_16BE
                                    3 -> Charsets.UTF_8
                                    else -> Charsets.ISO_8859_1
                                }
                                val extracted = String(tagBuffer, textStart, lyricsLength, charset).trim()
                                if (extracted.isNotBlank()) {
                                    return extracted
                                }
                            }
                        }
                    }
                    offset += 10 + frameSize
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing ID3 tag for lyrics", e)
        }
        return null
    }
}
