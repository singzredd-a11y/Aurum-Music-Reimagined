package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class OnlineLyricsResult(
    val plainLyrics: String?,
    val syncedLyrics: String?,
    val trackName: String?,
    val artistName: String?,
    val albumName: String?,
    val durationSeconds: Double?
)

object OnlineLyricsFetcher {

    /**
     * Searches LRCLIB for synced (LRC) and plain lyrics by track name and artist name.
     */
    suspend fun fetchLyrics(trackName: String, artistName: String, albumName: String? = null, durationSec: Long? = null): OnlineLyricsResult? = withContext(Dispatchers.IO) {
        val cleanTrack = cleanSearchTerm(trackName)
        val cleanArtist = cleanSearchTerm(artistName)
        if (cleanTrack.isBlank()) return@withContext null

        try {
            // First attempt: Exact get
            val params = StringBuilder("track_name=${URLEncoder.encode(cleanTrack, "UTF-8")}")
            if (cleanArtist.isNotBlank() && !cleanArtist.equals("Unknown Artist", ignoreCase = true)) {
                params.append("&artist_name=${URLEncoder.encode(cleanArtist, "UTF-8")}")
            }
            if (!albumName.isNullOrBlank() && !albumName.equals("Unknown Album", ignoreCase = true)) {
                params.append("&album_name=${URLEncoder.encode(albumName, "UTF-8")}")
            }
            if (durationSec != null && durationSec > 0) {
                params.append("&duration=$durationSec")
            }

            val exactUrl = "https://lrclib.net/api/get?$params"
            val exactResult = requestLrcLib(exactUrl)
            if (exactResult != null) return@withContext exactResult

            // Fallback attempt: Search API
            val searchParam = if (cleanArtist.isNotBlank() && !cleanArtist.equals("Unknown Artist", ignoreCase = true)) {
                "$cleanArtist $cleanTrack"
            } else {
                cleanTrack
            }
            val searchUrl = "https://lrclib.net/api/search?q=${URLEncoder.encode(searchParam, "UTF-8")}"
            val searchList = requestLrcLibSearch(searchUrl)
            if (searchList.isNotEmpty()) {
                // Prioritize synced lyrics, then plain lyrics
                return@withContext searchList.firstOrNull { !it.syncedLyrics.isNullOrBlank() } ?: searchList.first()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext null
    }

    private fun requestLrcLib(urlString: String): OnlineLyricsResult? {
        try {
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "ParkyPlayer/1.0")
            }

            if (connection.responseCode == 200) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val json = JSONObject(response)
                val synced = json.optNullableString("syncedLyrics")
                val plain = json.optNullableString("plainLyrics")
                if (synced != null || plain != null) {
                    return OnlineLyricsResult(
                        plainLyrics = plain,
                        syncedLyrics = synced,
                        trackName = json.optNullableString("trackName"),
                        artistName = json.optNullableString("artistName"),
                        albumName = json.optNullableString("albumName"),
                        durationSeconds = json.optDouble("duration", 0.0)
                    )
                }
            }
            connection.disconnect()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    private fun requestLrcLibSearch(urlString: String): List<OnlineLyricsResult> {
        val list = mutableListOf<OnlineLyricsResult>()
        try {
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "ParkyPlayer/1.0")
            }

            if (connection.responseCode == 200) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val array = org.json.JSONArray(response)
                for (i in 0 until array.length()) {
                    val json = array.optJSONObject(i) ?: continue
                    val synced = json.optNullableString("syncedLyrics")
                    val plain = json.optNullableString("plainLyrics")
                    if (synced != null || plain != null) {
                        list.add(
                            OnlineLyricsResult(
                                plainLyrics = plain,
                                syncedLyrics = synced,
                                trackName = json.optNullableString("trackName"),
                                artistName = json.optNullableString("artistName"),
                                albumName = json.optNullableString("albumName"),
                                durationSeconds = json.optDouble("duration", 0.0)
                            )
                        )
                    }
                }
            }
            connection.disconnect()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (isNull(key)) return null
        return optString(key, "").ifBlank { null }
    }

    private fun cleanSearchTerm(term: String): String {
        return term
            .replace(Regex("(?i)\\[.*?\\]|\\(.*?\\)"), "") // remove [feat. ...], (Official Video), etc.
            .replace(Regex("(?i)feat\\..*|ft\\..*"), "")
            .trim()
    }
}
