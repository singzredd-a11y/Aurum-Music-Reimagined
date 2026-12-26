package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import com.example.data.model.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Spec-compliant ID3v2.3 Metadata and Attached Picture (APIC) embedder.
 *
 * Writes Title (TIT2), Artist (TPE1), Album (TALB), Album Artist (TPE2), Genre (TCON),
 * Year (TYER/TDRC), Lyrics (USLT), and cover artwork (APIC) physically into MP3 files so
 * edits appear in other music players, file managers, car head units, and desktop apps.
 *
 * Supports both direct file access (`MANAGE_EXTERNAL_STORAGE` / app-owned files) and
 * Scoped Storage `ContentResolver` writes (`MediaStore.createWriteRequest` /
 * `RecoverableSecurityException`).
 */
object SongTagEmbedder {
    private const val TAG = "SongTagEmbedder"
    private const val MAX_DIRECT_ART_BYTES = 2 * 1024 * 1024 // 2 MiB
    private const val MAX_EMBED_DIMENSION = 1200

    suspend fun embedTagsAndArtwork(
        context: Context,
        track: TrackEntity
    ): TagWriteResult = withContext(Dispatchers.IO) {
        val artworkPayload = loadArtworkPayload(context, track.artworkPath)
        val cachedLyrics = loadFallbackLyrics(context, track)

        var embeddedInFile = false
        var updatedMediaStore = false
        var needsPermissionSender = null as android.content.IntentSender?

        val directFile = track.filePath?.takeIf { it.isNotBlank() }?.let { File(it) }
        val contentUri = track.contentUri?.takeIf { it.isNotBlank() }?.let {
            try { Uri.parse(it) } catch (_: Exception) { null }
        }

        // 1. Direct physical file write when writable (All Files Access or app-owned imported file)
        if (directFile != null && directFile.exists() && directFile.canWrite()) {
            try {
                val originalBytes = directFile.readBytes()
                if (isMp3AudioData(originalBytes, track.filePath ?: track.fileName)) {
                    val patched = buildId3v23PatchedMp3Bytes(
                        fileBytes = originalBytes,
                        track = track,
                        artworkBytes = artworkPayload?.bytes,
                        artworkMimeType = artworkPayload?.mimeType,
                        fallbackLyrics = cachedLyrics
                    )
                    if (patched != null) {
                        embeddedInFile = writeBytesAtomically(context, directFile, patched)
                    }
                }
            } catch (e: SecurityException) {
                needsPermissionSender = StorageAccessHelper.resolveRecoverableSecurityIntentSender(e)
                    ?: contentUri?.let { StorageAccessHelper.createWriteIntentSender(context, listOf(it)) }
            } catch (e: Exception) {
                Log.e(TAG, "Direct ID3 write failed for ${directFile.name}", e)
            }
        }

        // 2. Scoped Storage ContentResolver write when direct file wasn't writable
        if (!embeddedInFile && contentUri != null && needsPermissionSender == null) {
            try {
                val originalBytes = context.contentResolver.openInputStream(contentUri)?.use { it.readBytes() }
                if (originalBytes != null && isMp3AudioData(originalBytes, track.filePath ?: track.fileName)) {
                    val patched = buildId3v23PatchedMp3Bytes(
                        fileBytes = originalBytes,
                        track = track,
                        artworkBytes = artworkPayload?.bytes,
                        artworkMimeType = artworkPayload?.mimeType,
                        fallbackLyrics = cachedLyrics
                    )
                    if (patched != null) {
                        val outStream = try {
                            context.contentResolver.openOutputStream(contentUri, "rwt")
                        } catch (_: IllegalArgumentException) {
                            context.contentResolver.openOutputStream(contentUri, "wt")
                        }
                        if (outStream != null) {
                            outStream.use { os ->
                                os.write(patched)
                                os.flush()
                            }
                            embeddedInFile = true
                        }
                    }
                }
            } catch (e: SecurityException) {
                needsPermissionSender = StorageAccessHelper.resolveRecoverableSecurityIntentSender(e)
                    ?: StorageAccessHelper.createWriteIntentSender(context, listOf(contentUri))
            } catch (e: Exception) {
                Log.e(TAG, "ContentResolver ID3 write failed for $contentUri", e)
            }
        }

        if (needsPermissionSender != null) {
            return@withContext TagWriteResult.NeedsPermission(needsPermissionSender)
        }

        // 3. Notify MediaStore & refresh metadata row so other apps and file manager update immediately
        try {
            if (!track.filePath.isNullOrBlank()) {
                MediaScannerConnection.scanFile(
                    context.applicationContext ?: context,
                    arrayOf(track.filePath),
                    arrayOf(track.mime.ifBlank { "audio/*" })
                ) { path, uri ->
                    Log.d(TAG, "MediaScanner updated: $path -> $uri")
                }
            }

            if (contentUri != null) {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.TITLE, track.title)
                    put(MediaStore.Audio.Media.ARTIST, track.artist)
                    put(MediaStore.Audio.Media.ALBUM, track.album)
                    put(MediaStore.Audio.Media.DATE_MODIFIED, System.currentTimeMillis() / 1000L)
                    if (!track.year.isNullOrBlank()) {
                        track.year.toIntOrNull()?.let {
                            put(MediaStore.Audio.Media.YEAR, it)
                        }
                    }
                }
                val rows = context.contentResolver.update(contentUri, values, null, null)
                updatedMediaStore = rows > 0
            }
        } catch (e: SecurityException) {
            val sender = StorageAccessHelper.resolveRecoverableSecurityIntentSender(e)
                ?: contentUri?.let { StorageAccessHelper.createWriteIntentSender(context, listOf(it)) }
            if (sender != null && !embeddedInFile) {
                return@withContext TagWriteResult.NeedsPermission(sender)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating MediaStore for track ${track.id}", e)
        }

        return@withContext if (embeddedInFile || updatedMediaStore) {
            TagWriteResult.Success(
                embeddedInFile = embeddedInFile,
                updatedMediaStore = updatedMediaStore
            )
        } else {
            TagWriteResult.Failed("Audio file could not be modified on storage")
        }
    }

    /**
     * Checks whether raw bytes represent an MP3 stream safe for prepending/updating ID3v2.3 tags.
     * Prevents corrupting FLAC, M4A/MP4, OGG, Opus, or WAV containers.
     */
    internal fun isMp3AudioData(bytes: ByteArray, fileNameOrPath: String): Boolean {
        if (bytes.size < 4) return false
        val lower = fileNameOrPath.lowercase()
        val nonMp3Ext = listOf(".flac", ".m4a", ".mp4", ".aac", ".ogg", ".opus", ".wav", ".wma", ".alac")
        if (nonMp3Ext.any { lower.endsWith(it) }) return false
        if (bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()) {
            return true
        }
        // Raw MPEG audio frame sync (11 set bits)
        if ((bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xE0) == 0xE0) {
            return true
        }
        return lower.endsWith(".mp3")
    }

    /**
     * Pure ID3v2.3 builder (unit-testable on JVM) that preserves unknown frames, strips old
     * replaced metadata/APIC frames, encodes text as spec-compliant UTF-16LE with BOM (`0x01`),
     * and embeds the attached cover picture (APIC).
     */
    internal fun buildId3v23PatchedMp3Bytes(
        fileBytes: ByteArray,
        track: TrackEntity,
        artworkBytes: ByteArray?,
        artworkMimeType: String?,
        fallbackLyrics: String? = null
    ): ByteArray? {
        if (fileBytes.size < 4) return null

        val hasExistingId3 = fileBytes.size >= 10 &&
            fileBytes[0] == 'I'.code.toByte() &&
            fileBytes[1] == 'D'.code.toByte() &&
            fileBytes[2] == '3'.code.toByte()

        var audioStartOffset = 0
        val preservedFrames = mutableListOf<ByteArray>()
        var hasExistingUslt = false

        if (hasExistingId3) {
            val versionMajor = fileBytes[3].toInt() and 0xFF
            val flags = fileBytes[5].toInt() and 0xFF
            val existingTagSize = ((fileBytes[6].toInt() and 0x7F) shl 21) or
                ((fileBytes[7].toInt() and 0x7F) shl 14) or
                ((fileBytes[8].toInt() and 0x7F) shl 7) or
                (fileBytes[9].toInt() and 0x7F)
            audioStartOffset = (10 + existingTagSize).coerceAtMost(fileBytes.size)

            // Only parse 4-byte frame headers for ID3v2.3 / ID3v2.4 (skip legacy v2.2 3-byte frames safely)
            if (versionMajor == 3 || versionMajor == 4) {
                val tagPayload = fileBytes.copyOfRange(10, audioStartOffset)
                var offset = 0

                // Skip extended header if flag bit 0x40 is set
                if ((flags and 0x40) != 0 && tagPayload.size >= 4) {
                    val extHeaderSize = if (versionMajor == 4) {
                        ((tagPayload[0].toInt() and 0x7F) shl 21) or
                            ((tagPayload[1].toInt() and 0x7F) shl 14) or
                            ((tagPayload[2].toInt() and 0x7F) shl 7) or
                            (tagPayload[3].toInt() and 0x7F)
                    } else {
                        (((tagPayload[0].toInt() and 0xFF) shl 24) or
                            ((tagPayload[1].toInt() and 0xFF) shl 16) or
                            ((tagPayload[2].toInt() and 0xFF) shl 8) or
                            (tagPayload[3].toInt() and 0xFF)) + 4
                    }
                    if (extHeaderSize in 1 until tagPayload.size) {
                        offset = extHeaderSize
                    }
                }

                val framesToExclude = setOf("TIT2", "TPE1", "TALB", "TPE2", "TCON", "TYER", "TDRC", "APIC")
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

                    if (frameId == "USLT" || frameId == "SYLT") {
                        hasExistingUslt = true
                    }
                    if (frameId !in framesToExclude) {
                        preservedFrames.add(tagPayload.copyOfRange(offset, offset + 10 + frameSize))
                    }
                    offset += 10 + frameSize
                }
            }
        }

        val newFrames = ByteArrayOutputStream()

        // 1. Spec-compliant ID3v2.3 UTF-16LE text frames
        if (track.title.isNotBlank()) newFrames.write(createTextFrame("TIT2", track.title))
        if (track.artist.isNotBlank()) newFrames.write(createTextFrame("TPE1", track.artist))
        if (track.album.isNotBlank()) newFrames.write(createTextFrame("TALB", track.album))
        if (!track.albumArtist.isNullOrBlank()) newFrames.write(createTextFrame("TPE2", track.albumArtist))
        if (!track.genre.isNullOrBlank()) newFrames.write(createTextFrame("TCON", track.genre))
        if (!track.year.isNullOrBlank()) {
            val yearDigits = track.year.trim().take(4)
            if (yearDigits.isNotEmpty()) {
                newFrames.write(createTextFrame("TYER", yearDigits))
            }
            newFrames.write(createTextFrame("TDRC", track.year.trim()))
        }

        // 2. Attached Picture (APIC) frame with accurate MIME type
        if (artworkBytes != null && artworkBytes.isNotEmpty()) {
            val mime = artworkMimeType ?: detectImageMimeType(artworkBytes)
            newFrames.write(createApicFrame(artworkBytes, mime))
        }

        // 3. Preserved existing frames
        for (pf in preservedFrames) {
            newFrames.write(pf)
        }

        // 4. Optional USLT lyrics frame if not already present
        if (!hasExistingUslt && !fallbackLyrics.isNullOrBlank()) {
            newFrames.write(createUsltFrame(fallbackLyrics))
        }

        // 5. Padding for future fast edits
        newFrames.write(ByteArray(1024))

        val framesPayload = newFrames.toByteArray()
        val totalTagSize = framesPayload.size

        val header = ByteArray(10).apply {
            this[0] = 'I'.code.toByte()
            this[1] = 'D'.code.toByte()
            this[2] = '3'.code.toByte()
            this[3] = 0x03 // ID3v2.3
            this[4] = 0x00
            this[5] = 0x00
            this[6] = ((totalTagSize shr 21) and 0x7F).toByte()
            this[7] = ((totalTagSize shr 14) and 0x7F).toByte()
            this[8] = ((totalTagSize shr 7) and 0x7F).toByte()
            this[9] = (totalTagSize and 0x7F).toByte()
        }

        val audioLen = (fileBytes.size - audioStartOffset).coerceAtLeast(0)
        val out = ByteArray(header.size + framesPayload.size + audioLen)
        System.arraycopy(header, 0, out, 0, header.size)
        System.arraycopy(framesPayload, 0, out, header.size, framesPayload.size)
        if (audioLen > 0) {
            System.arraycopy(fileBytes, audioStartOffset, out, header.size + framesPayload.size, audioLen)
        }
        return out
    }

    private fun writeBytesAtomically(context: Context, target: File, bytes: ByteArray): Boolean {
        val tempFile = File(context.cacheDir, "id3_tmp_${System.nanoTime()}.mp3")
        return try {
            FileOutputStream(tempFile).use { fos ->
                fos.write(bytes)
                fos.flush()
            }
            if (!tempFile.exists() || tempFile.length() != bytes.size.toLong()) {
                return false
            }
            // Write into target file via FileOutputStream so inode/MediaStore row stay intact on Android
            FileOutputStream(target, false).use { fos ->
                tempFile.inputStream().use { input ->
                    input.copyTo(fos)
                }
                fos.flush()
                try {
                    fos.fd.sync()
                } catch (_: Exception) {
                    // ignore fsync failure on virtual filesystems
                }
            }
            target.exists() && target.length() == bytes.size.toLong()
        } catch (e: SecurityException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Atomic write failed for ${target.absolutePath}", e)
            false
        } finally {
            try {
                if (tempFile.exists()) tempFile.delete()
            } catch (_: Exception) {}
        }
    }

    private data class ArtworkPayload(val bytes: ByteArray, val mimeType: String)

    private fun loadArtworkPayload(context: Context, artworkPath: String?): ArtworkPayload? {
        if (artworkPath.isNullOrBlank()) return null
        return try {
            val rawBytes: ByteArray = if (
                artworkPath.startsWith("content://", ignoreCase = true) ||
                artworkPath.startsWith("file://", ignoreCase = true)
            ) {
                context.contentResolver.openInputStream(Uri.parse(artworkPath))?.use { it.readBytes() }
                    ?: return null
            } else {
                val artFile = File(artworkPath)
                if (!artFile.exists() || artFile.length() <= 0L) return null
                artFile.readBytes()
            }

            if (rawBytes.isEmpty()) return null
            if (rawBytes.size > MAX_DIRECT_ART_BYTES) {
                val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                if (bitmap != null) {
                    val scaled = if (bitmap.width > MAX_EMBED_DIMENSION || bitmap.height > MAX_EMBED_DIMENSION) {
                        val ratio = minOf(
                            MAX_EMBED_DIMENSION.toFloat() / bitmap.width,
                            MAX_EMBED_DIMENSION.toFloat() / bitmap.height
                        )
                        Bitmap.createScaledBitmap(
                            bitmap,
                            (bitmap.width * ratio).toInt().coerceAtLeast(1),
                            (bitmap.height * ratio).toInt().coerceAtLeast(1),
                            true
                        ).also { if (it != bitmap) bitmap.recycle() }
                    } else {
                        bitmap
                    }
                    val bos = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 90, bos)
                    scaled.recycle()
                    return ArtworkPayload(bos.toByteArray(), "image/jpeg")
                }
            }
            ArtworkPayload(rawBytes, detectImageMimeType(rawBytes))
        } catch (e: Exception) {
            Log.e(TAG, "Failed reading artwork bytes from $artworkPath", e)
            null
        }
    }

    internal fun detectImageMimeType(bytes: ByteArray): String {
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        ) {
            return "image/png"
        }
        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()
        ) {
            return "image/webp"
        }
        return "image/jpeg"
    }

    private fun loadFallbackLyrics(context: Context, track: TrackEntity): String? {
        return try {
            val prefs = context.getSharedPreferences("aurum_song_lyrics", Context.MODE_PRIVATE)
            val cached = prefs.getString("synced_lyrics_${track.id}", null)
                ?: prefs.getString("lyrics_${track.id}", null)
            if (!cached.isNullOrBlank()) return cached
            val path = track.filePath
            if (!path.isNullOrBlank()) {
                val f = File(path)
                val lrcFile = File(f.parentFile, f.nameWithoutExtension + ".lrc")
                if (lrcFile.exists() && lrcFile.canRead()) {
                    return lrcFile.readText()
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * ID3v2.3 spec-compliant UTF-16LE text frame with BOM (`0x01 0xFF 0xFE`).
     */
    private fun createTextFrame(frameId: String, text: String): ByteArray {
        val textBytes = text.toByteArray(Charsets.UTF_16LE)
        val payload = ByteArrayOutputStream(3 + textBytes.size).apply {
            write(0x01) // UTF-16 with BOM (universally supported in ID3v2.3)
            write(0xFF)
            write(0xFE)
            write(textBytes)
        }.toByteArray()

        return buildFrameHeader(frameId, payload.size) + payload
    }

    private fun createUsltFrame(lyrics: String): ByteArray {
        val lyricBytes = lyrics.toByteArray(Charsets.UTF_16LE)
        val payload = ByteArrayOutputStream(9 + lyricBytes.size).apply {
            write(0x01) // UTF-16 with BOM
            write("eng".toByteArray(Charsets.ISO_8859_1))
            write(0xFF)
            write(0xFE)
            write(0x00)
            write(0x00) // empty UTF-16 null-terminated descriptor
            write(0xFF)
            write(0xFE)
            write(lyricBytes)
        }.toByteArray()

        return buildFrameHeader("USLT", payload.size) + payload
    }

    private fun createApicFrame(imageBytes: ByteArray, mimeType: String): ByteArray {
        val payload = ByteArrayOutputStream(mimeType.length + 4 + imageBytes.size).apply {
            write(0x00) // ISO-8859-1 encoding for MIME / descriptor
            write(mimeType.toByteArray(Charsets.ISO_8859_1))
            write(0x00) // null-terminated MIME
            write(0x03) // Picture Type: 0x03 = Front cover
            write(0x00) // empty description string null-terminated
            write(imageBytes)
        }.toByteArray()

        return buildFrameHeader("APIC", payload.size) + payload
    }

    private fun buildFrameHeader(frameId: String, size: Int): ByteArray {
        val idBytes = frameId.take(4).padEnd(4, ' ').toByteArray(Charsets.ISO_8859_1)
        return byteArrayOf(
            idBytes[0], idBytes[1], idBytes[2], idBytes[3],
            ((size shr 24) and 0xFF).toByte(),
            ((size shr 16) and 0xFF).toByte(),
            ((size shr 8) and 0xFF).toByte(),
            (size and 0xFF).toByte(),
            0x00,
            0x00
        )
    }
}
