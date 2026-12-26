package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import com.example.data.model.TrackEntity
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.math.sin

object SampleAudioGenerator {

    data class SampleTrackSpec(
        val id: String,
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val year: String,
        val baseFreq: Double,
        val chordFreqs: List<Double>,
        val durationSeconds: Int,
        val primaryColorHex: Int,
        val secondaryColorHex: Int
    )

    private val SAMPLE_SPECS = listOf(
        SampleTrackSpec(
            id = "sample-track-1",
            title = "Crimson Sunset",
            artist = "Parky Soundscape",
            album = "Ethereal Vibrations",
            genre = "Ambient Chill",
            year = "2026",
            baseFreq = 220.0, // A3
            chordFreqs = listOf(220.0, 277.18, 329.63, 440.0), // A major
            durationSeconds = 24,
            primaryColorHex = Color.parseColor("#991B1B"),
            secondaryColorHex = Color.parseColor("#F59E0B")
        ),
        SampleTrackSpec(
            id = "sample-track-2",
            title = "Liquid Glass",
            artist = "Parky Soundscape",
            album = "Ethereal Vibrations",
            genre = "Electronic",
            year = "2026",
            baseFreq = 174.61, // F3
            chordFreqs = listOf(174.61, 220.0, 261.63, 349.23), // F major7
            durationSeconds = 28,
            primaryColorHex = Color.parseColor("#1E3A8A"),
            secondaryColorHex = Color.parseColor("#06B6D4")
        ),
        SampleTrackSpec(
            id = "sample-track-3",
            title = "Velvet Reverie",
            artist = "Melodic Waves",
            album = "Midnight Sessions",
            genre = "Lo-Fi Beats",
            year = "2026",
            baseFreq = 146.83, // D3
            chordFreqs = listOf(146.83, 174.61, 220.0, 293.66), // D minor
            durationSeconds = 26,
            primaryColorHex = Color.parseColor("#4C1D95"),
            secondaryColorHex = Color.parseColor("#EC4899")
        ),
        SampleTrackSpec(
            id = "sample-track-4",
            title = "Golden Horizon",
            artist = "Harmony Glide",
            album = "Solar Frequencies",
            genre = "Deep Chill",
            year = "2026",
            baseFreq = 130.81, // C3
            chordFreqs = listOf(130.81, 164.81, 196.00, 261.63), // C major
            durationSeconds = 30,
            primaryColorHex = Color.parseColor("#78350F"),
            secondaryColorHex = Color.parseColor("#10B981")
        )
    )

    fun generateSampleTracksIfNeeded(context: Context): List<TrackEntity> {
        // Preloaded demo tracks removed: only local device storage audio will be present
        return emptyList()
    }

    private fun createWavFile(file: File, durationSec: Int, chordFreqs: List<Double>) {
        val sampleRate = 22050
        val numChannels = 1
        val bitsPerSample = 16
        val totalAudioLen = durationSec * sampleRate * numChannels * (bitsPerSample / 8)
        val totalDataLen = totalAudioLen + 36

        FileOutputStream(file).use { fos ->
            // WAV Header
            val header = ByteArray(44)
            // RIFF/WAVE header
            header[0] = 'R'.code.toByte()
            header[1] = 'I'.code.toByte()
            header[2] = 'F'.code.toByte()
            header[3] = 'F'.code.toByte()
            header[4] = (totalDataLen and 0xff).toByte()
            header[5] = ((totalDataLen shr 8) and 0xff).toByte()
            header[6] = ((totalDataLen shr 16) and 0xff).toByte()
            header[7] = ((totalDataLen shr 24) and 0xff).toByte()
            header[8] = 'W'.code.toByte()
            header[9] = 'A'.code.toByte()
            header[10] = 'V'.code.toByte()
            header[11] = 'E'.code.toByte()
            // 'fmt ' chunk
            header[12] = 'f'.code.toByte()
            header[13] = 'm'.code.toByte()
            header[14] = 't'.code.toByte()
            header[15] = ' '.code.toByte()
            header[16] = 16 // 4 bytes: size of 'fmt ' chunk
            header[17] = 0
            header[18] = 0
            header[19] = 0
            header[20] = 1 // format = 1 (PCM)
            header[21] = 0
            header[22] = numChannels.toByte()
            header[23] = 0
            header[24] = (sampleRate and 0xff).toByte()
            header[25] = ((sampleRate shr 8) and 0xff).toByte()
            header[26] = ((sampleRate shr 16) and 0xff).toByte()
            header[27] = ((sampleRate shr 24) and 0xff).toByte()
            val byteRate = sampleRate * numChannels * bitsPerSample / 8
            header[28] = (byteRate and 0xff).toByte()
            header[29] = ((byteRate shr 8) and 0xff).toByte()
            header[30] = ((byteRate shr 16) and 0xff).toByte()
            header[31] = ((byteRate shr 24) and 0xff).toByte()
            header[32] = (numChannels * bitsPerSample / 8).toByte() // block align
            header[33] = 0
            header[34] = bitsPerSample.toByte()
            header[35] = 0
            // 'data' chunk
            header[36] = 'd'.code.toByte()
            header[37] = 'a'.code.toByte()
            header[38] = 't'.code.toByte()
            header[39] = 'a'.code.toByte()
            header[40] = (totalAudioLen and 0xff).toByte()
            header[41] = ((totalAudioLen shr 8) and 0xff).toByte()
            header[42] = ((totalAudioLen shr 16) and 0xff).toByte()
            header[43] = ((totalAudioLen shr 24) and 0xff).toByte()

            fos.write(header)

            val totalSamples = durationSec * sampleRate
            val buffer = ByteArray(1024)
            var bufferIdx = 0

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate

                // Envelope: Fade in 1s, fade out last 2s
                var envelope = 1.0
                if (t < 1.0) {
                    envelope = t
                } else if (t > durationSec - 2.0) {
                    envelope = (durationSec - t) / 2.0
                }
                envelope = envelope.coerceIn(0.0, 1.0)

                // Vibrato / swell
                val lfo = 1.0 + 0.15 * sin(2.0 * Math.PI * 0.5 * t)

                var sampleVal = 0.0
                for ((fIdx, freq) in chordFreqs.withIndex()) {
                    val weight = 1.0 / (fIdx + 1)
                    sampleVal += sin(2.0 * Math.PI * freq * t) * weight
                }

                sampleVal = (sampleVal / chordFreqs.size) * envelope * lfo * 0.6
                val pcmShort = (sampleVal * 32767).toInt().coerceIn(-32768, 32767).toShort()

                buffer[bufferIdx++] = (pcmShort.toInt() and 0xff).toByte()
                buffer[bufferIdx++] = ((pcmShort.toInt() shr 8) and 0xff).toByte()

                if (bufferIdx >= buffer.size) {
                    fos.write(buffer, 0, bufferIdx)
                    bufferIdx = 0
                }
            }

            if (bufferIdx > 0) {
                fos.write(buffer, 0, bufferIdx)
            }
        }
    }

    private fun createArtworkImage(file: File, title: String, artist: String, color1: Int, color2: Int) {
        val size = 512
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Gradient background
        val gradient = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            color1, color2,
            Shader.TileMode.CLAMP
        )
        val bgPaint = Paint().apply {
            shader = gradient
            isAntiAlias = true
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Decorative vinyl rings
        val ringPaint = Paint().apply {
            color = Color.argb(40, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 3f
            isAntiAlias = true
        }
        val center = size / 2f
        for (r in listOf(80f, 140f, 190f, 230f)) {
            canvas.drawCircle(center, center, r, ringPaint)
        }

        // Center vinyl circle
        val centerPaint = Paint().apply {
            color = Color.argb(200, 20, 20, 20)
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawCircle(center, center, 65f, centerPaint)

        val dotPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawCircle(center, center, 14f, dotPaint)

        // Inner decorative rings
        val accentRingPaint = Paint().apply {
            color = Color.argb(80, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }
        canvas.drawCircle(center, center, 32f, accentRingPaint)

        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
        }
    }
}
