package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.PlaylistEntity
import com.example.data.model.TrackEntity
import com.example.data.repository.MusicRepository
import com.example.util.SongTagEmbedder
import com.example.util.StorageAccessHelper
import com.example.util.StorageDeleteResult
import com.example.util.TagWriteResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class StorageSyncAndId3Test {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: MusicRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = AppDatabase.getInstance(context)
        runBlocking {
            db.trackDao().clearAll()
            db.playlistDao().clearAll()
        }
        repository = MusicRepository(context)
    }

    @After
    fun tearDown() {
        runBlocking {
            db.trackDao().clearAll()
            db.playlistDao().clearAll()
        }
    }

    @Test
    fun isMp3AudioData_acceptsMp3AndRejectsOtherContainers() {
        val id3Header = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0x03)
        val mpegSync = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64)
        val flacHeader = byteArrayOf('f'.code.toByte(), 'L'.code.toByte(), 'a'.code.toByte(), 'C'.code.toByte())
        val oggHeader = byteArrayOf('O'.code.toByte(), 'g'.code.toByte(), 'g'.code.toByte(), 'S'.code.toByte())

        assertTrue(SongTagEmbedder.isMp3AudioData(id3Header, "song.mp3"))
        assertTrue(SongTagEmbedder.isMp3AudioData(mpegSync, "track_no_ext"))
        assertFalse(SongTagEmbedder.isMp3AudioData(flacHeader, "lossless.flac"))
        assertFalse(SongTagEmbedder.isMp3AudioData(oggHeader, "voice.ogg"))
        assertFalse(SongTagEmbedder.isMp3AudioData(id3Header, "mistagged.m4a"))
        assertFalse(SongTagEmbedder.isMp3AudioData(id3Header, "mistagged.wav"))
    }

    @Test
    fun detectImageMimeType_detectsPngWebpAndJpeg() {
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val webp = byteArrayOf('R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(), 0, 0, 0, 0, 'W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte())
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())

        assertEquals("image/png", SongTagEmbedder.detectImageMimeType(png))
        assertEquals("image/webp", SongTagEmbedder.detectImageMimeType(webp))
        assertEquals("image/jpeg", SongTagEmbedder.detectImageMimeType(jpeg))
    }

    @Test
    fun buildId3v23PatchedMp3Bytes_writesUtf16FramesAndApicAndPreservesUnknownFrames() {
        // Construct minimal existing ID3v2.3 tag with TIT2 (to be replaced) and COMM (to be preserved)
        val oldTitleFrame = buildId3v23Frame("TIT2", byteArrayOf(0x00) + "Old Title".toByteArray(Charsets.ISO_8859_1))
        val commPayload = byteArrayOf(0x00, 'e'.code.toByte(), 'n'.code.toByte(), 'g'.code.toByte(), 0x00) +
            "Keep Me".toByteArray(Charsets.ISO_8859_1)
        val commFrame = buildId3v23Frame("COMM", commPayload)
        val existingBody = oldTitleFrame + commFrame
        val existingTag = ByteArrayOutputStream().apply {
            write("ID3".toByteArray(Charsets.ISO_8859_1))
            write(byteArrayOf(0x03, 0x00, 0x00))
            write(encodeSyncsafe(existingBody.size))
            write(existingBody)
        }.toByteArray()
        val fakeAudio = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64, 0x11, 0x22, 0x33, 0x44)
        val originalMp3 = existingTag + fakeAudio

        val fakePng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02, 0x03, 0x04)
        val track = TrackEntity(
            id = "t1",
            fileName = "song.mp3",
            mime = "audio/mpeg",
            size = originalMp3.size.toLong(),
            title = "New Title ♪",
            artist = "Parky Artist",
            album = "Midnight Drive",
            albumArtist = "Various",
            genre = "Electronic",
            year = "2026",
            artworkPath = null,
            durationMs = 180_000L,
            addedAt = 1_700_000_000_000L
        )

        val patched = SongTagEmbedder.buildId3v23PatchedMp3Bytes(
            fileBytes = originalMp3,
            track = track,
            artworkBytes = fakePng,
            artworkMimeType = "image/png"
        )
        assertNotNull(patched)
        patched!!

        // Header must be ID3v2.3
        assertEquals('I'.code.toByte(), patched[0])
        assertEquals('D'.code.toByte(), patched[1])
        assertEquals('3'.code.toByte(), patched[2])
        assertEquals(0x03.toByte(), patched[3])
        assertEquals(0x00.toByte(), patched[4])

        val tagSize = decodeSyncsafe(patched, 6)
        val frames = parseId3v23Frames(patched, 10, 10 + tagSize)

        assertEquals("New Title ♪", decodeUtf16BomTextFrame(frames.getValue("TIT2")))
        assertEquals("Parky Artist", decodeUtf16BomTextFrame(frames.getValue("TPE1")))
        assertEquals("Midnight Drive", decodeUtf16BomTextFrame(frames.getValue("TALB")))
        assertEquals("Various", decodeUtf16BomTextFrame(frames.getValue("TPE2")))
        assertEquals("Electronic", decodeUtf16BomTextFrame(frames.getValue("TCON")))
        assertEquals("2026", decodeUtf16BomTextFrame(frames.getValue("TYER")))
        assertTrue("Unknown COMM frame should be preserved", frames.containsKey("COMM"))

        // Verify APIC uses image/png and embeds the exact PNG payload
        val apic = frames.getValue("APIC")
        assertEquals(0x00.toByte(), apic[0])
        val mimeEnd = apic.indexOfFrom(1, 0x00)
        assertEquals("image/png", String(apic, 1, mimeEnd - 1, Charsets.ISO_8859_1))
        assertEquals(0x03.toByte(), apic[mimeEnd + 1]) // Front cover
        val imgBytes = apic.copyOfRange(mimeEnd + 3, apic.size)
        assertArrayEquals(fakePng, imgBytes)

        // Verify trailing audio frame bytes remain byte-for-byte intact
        val trailingAudio = patched.copyOfRange(10 + tagSize, patched.size)
        assertArrayEquals(fakeAudio, trailingAudio)
    }

    @Test
    fun isAppOwnedFile_distinguishesInternalVsExternalPaths() {
        val internalFile = File(context.filesDir, "imported_music/test.mp3")
        val cacheFile = File(context.cacheDir, "tmp.mp3")
        val externalFile = File("/storage/emulated/0/Music/song.mp3")

        assertTrue(StorageAccessHelper.isAppOwnedFile(context, internalFile.absolutePath))
        assertTrue(StorageAccessHelper.isAppOwnedFile(context, cacheFile.absolutePath))
        assertFalse(StorageAccessHelper.isAppOwnedFile(context, externalFile.absolutePath))
        assertFalse(StorageAccessHelper.isAppOwnedFile(context, null))
    }

    @Test
    fun deleteTracksPhysically_removesAppOwnedFileAndScrubsPlaylists() {
        runBlocking {
        val importDir = File(context.filesDir, "imported_music").apply { mkdirs() }
        val audioFile = File(importDir, "delete_me.mp3").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64, 1, 2, 3, 4))
        }
        val track = TrackEntity(
            id = "imported-delete-1",
            fileName = audioFile.name,
            mime = "audio/mpeg",
            size = audioFile.length(),
            title = "Delete Me",
            artist = "Test",
            album = "Test",
            durationMs = 1000L,
            addedAt = 1_700_000_000_000L,
            filePath = audioFile.absolutePath
        )
        val keepTrack = track.copy(id = "imported-keep-2", title = "Keep Me", filePath = null)
        db.trackDao().insertTracks(listOf(track, keepTrack))
        db.playlistDao().insertPlaylist(
            PlaylistEntity(
                id = "pl-1",
                name = "Mix",
                trackIdsJson = """["imported-delete-1","imported-keep-2"]""",
                createdAt = 1_700_000_000_000L
            )
        )

        val result = repository.deleteTracksPhysically(listOf(track.id))
        assertTrue(result is StorageDeleteResult.Deleted)
        assertEquals(1, (result as StorageDeleteResult.Deleted).deletedCount)
        assertFalse("Physical file must be deleted", audioFile.exists())
        assertNull("Track must be removed from Room", db.trackDao().getTrackById(track.id))
        assertNotNull("Other track must remain", db.trackDao().getTrackById(keepTrack.id))

        val playlist = db.playlistDao().getPlaylistById("pl-1")!!
        assertEquals("""["imported-keep-2"]""", playlist.trackIdsJson)
        }
    }

    @Test
    fun updateTrackWithResult_embedsRealId3AndCoverIntoAppOwnedMp3() {
        runBlocking {
        val importDir = File(context.filesDir, "imported_music").apply { mkdirs() }
        val audioFile = File(importDir, "editable.mp3").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64, 9, 8, 7, 6))
        }
        val artFile = File(context.filesDir, "custom_artwork_test.jpg").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10))
        }
        val track = TrackEntity(
            id = "imported-edit-1",
            fileName = audioFile.name,
            mime = "audio/mpeg",
            size = audioFile.length(),
            title = "Original",
            artist = "Old Artist",
            album = "Old Album",
            artworkPath = artFile.absolutePath,
            durationMs = 2000L,
            addedAt = 1_700_000_000_000L,
            filePath = audioFile.absolutePath
        )
        db.trackDao().insertTrack(track)

        val updated = track.copy(title = "Edited Song", artist = "Edited Artist", album = "Edited Album")
        val writeResult = repository.updateTrackWithResult(updated)
        assertTrue(writeResult is TagWriteResult.Success)
        assertTrue((writeResult as TagWriteResult.Success).embeddedInFile)

        val writtenBytes = audioFile.readBytes()
        assertEquals('I'.code.toByte(), writtenBytes[0])
        assertEquals('D'.code.toByte(), writtenBytes[1])
        assertEquals('3'.code.toByte(), writtenBytes[2])
        val tagSize = decodeSyncsafe(writtenBytes, 6)
        val frames = parseId3v23Frames(writtenBytes, 10, 10 + tagSize)
        assertEquals("Edited Song", decodeUtf16BomTextFrame(frames.getValue("TIT2")))
        assertEquals("Edited Artist", decodeUtf16BomTextFrame(frames.getValue("TPE1")))
        assertEquals("Edited Album", decodeUtf16BomTextFrame(frames.getValue("TALB")))
        assertTrue(frames.containsKey("APIC"))

        val stored = db.trackDao().getTrackById(track.id)!!
        assertEquals("Edited Song", stored.title)

        audioFile.delete()
        artFile.delete()
        }
    }

    @Test
    fun removeTracksFromDbAndPlaylists_prunesGhostTracksCleanly() {
        runBlocking {
        val ghost = TrackEntity(
            id = "mediastore-999",
            fileName = "gone.mp3",
            mime = "audio/mpeg",
            size = 1234L,
            title = "Ghost",
            artist = "Nobody",
            album = "Nowhere",
            durationMs = 1000L,
            addedAt = 1_700_000_000_000L,
            filePath = "/storage/emulated/0/Music/does_not_exist.mp3"
        )
        db.trackDao().insertTrack(ghost)
        db.playlistDao().insertPlaylist(
            PlaylistEntity(
                id = "pl-ghost",
                name = "Favorites",
                trackIdsJson = """["mediastore-999"]""",
                createdAt = 1_700_000_000_000L
            )
        )

        repository.removeTracksFromDbAndPlaylists(listOf(ghost))

        val remainingTracks = db.trackDao().getAllTracks().first()
        assertTrue(remainingTracks.isEmpty())
        assertEquals("[]", db.playlistDao().getPlaylistById("pl-ghost")!!.trackIdsJson)
        }
    }

    private fun buildId3v23Frame(id: String, payload: ByteArray): ByteArray {
        val size = payload.size
        return id.toByteArray(Charsets.ISO_8859_1) + byteArrayOf(
            ((size shr 24) and 0xFF).toByte(),
            ((size shr 16) and 0xFF).toByte(),
            ((size shr 8) and 0xFF).toByte(),
            (size and 0xFF).toByte(),
            0x00, 0x00
        ) + payload
    }

    private fun encodeSyncsafe(value: Int): ByteArray = byteArrayOf(
        ((value shr 21) and 0x7F).toByte(),
        ((value shr 14) and 0x7F).toByte(),
        ((value shr 7) and 0x7F).toByte(),
        (value and 0x7F).toByte()
    )

    private fun decodeSyncsafe(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)

    private fun parseId3v23Frames(bytes: ByteArray, start: Int, end: Int): Map<String, ByteArray> {
        val map = LinkedHashMap<String, ByteArray>()
        var offset = start
        while (offset + 10 <= end) {
            val id = String(bytes, offset, 4, Charsets.ISO_8859_1)
            if (id.isBlank() || id[0].code == 0) break
            val size = ((bytes[offset + 4].toInt() and 0xFF) shl 24) or
                ((bytes[offset + 5].toInt() and 0xFF) shl 16) or
                ((bytes[offset + 6].toInt() and 0xFF) shl 8) or
                (bytes[offset + 7].toInt() and 0xFF)
            if (size <= 0 || offset + 10 + size > end) break
            map[id] = bytes.copyOfRange(offset + 10, offset + 10 + size)
            offset += 10 + size
        }
        return map
    }

    private fun decodeUtf16BomTextFrame(payload: ByteArray): String {
        assertEquals(0x01.toByte(), payload[0])
        assertEquals(0xFF.toByte(), payload[1])
        assertEquals(0xFE.toByte(), payload[2])
        return String(payload, 3, payload.size - 3, Charsets.UTF_16LE)
    }

    private fun ByteArray.indexOfFrom(start: Int, value: Byte): Int {
        for (i in start until size) {
            if (this[i] == value) return i
        }
        return -1
    }
}
