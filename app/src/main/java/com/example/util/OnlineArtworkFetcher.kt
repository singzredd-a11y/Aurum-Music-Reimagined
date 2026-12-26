package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class OnlineArtworkCandidate(
    val previewUrl: String,
    val highResUrl: String,
    val trackName: String,
    val artistName: String,
    val albumName: String
)

object OnlineArtworkFetcher {

    suspend fun searchArtwork(query: String): List<OnlineArtworkCandidate> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        val results = mutableListOf<OnlineArtworkCandidate>()
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val urlString = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=12"
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "ParkyPlayer/1.0")
            }

            if (connection.responseCode == 200) {
                val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(responseText)
                val items = root.optJSONArray("results")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val item = items.optJSONObject(i) ?: continue
                        val rawArtUrl = item.optString("artworkUrl100", "")
                        if (rawArtUrl.isNotBlank()) {
                            val highRes = rawArtUrl.replace("100x100bb.jpg", "1000x1000bb.jpg")
                                .replace("100x100", "1000x1000")
                            results.add(
                                OnlineArtworkCandidate(
                                    previewUrl = rawArtUrl,
                                    highResUrl = highRes,
                                    trackName = item.optString("trackName", "Unknown Title"),
                                    artistName = item.optString("artistName", "Unknown Artist"),
                                    albumName = item.optString("collectionName", "Unknown Album")
                                )
                            )
                        }
                    }
                }
            }
            connection.disconnect()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext results
    }

    suspend fun downloadAndSaveArtwork(context: Context, imageUrl: String): String? = withContext(Dispatchers.IO) {
        try {
            val url = URL(imageUrl)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12000
                readTimeout = 12000
                setRequestProperty("User-Agent", "ParkyPlayer/1.0")
            }

            if (connection.responseCode == 200) {
                val inputStream = connection.inputStream
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream.close()
                connection.disconnect()

                if (bitmap != null) {
                    val artDir = File(context.filesDir, "artworks").apply { if (!exists()) mkdirs() }
                    val artFile = File(artDir, "online_art_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(artFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                        out.flush()
                    }
                    return@withContext artFile.absolutePath
                }
            }
            connection.disconnect()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext null
    }
}
