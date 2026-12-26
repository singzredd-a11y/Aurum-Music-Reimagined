package com.example.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.repository.MusicRepository
import com.example.player.AudioPlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val repo = MusicRepository(context.applicationContext)

        when (action) {
            ACTION_TOGGLE_SHUFFLE -> {
                CoroutineScope(Dispatchers.IO).launch {
                    val currentMode = repo.settings.value.playbackMode
                    val newMode = when (currentMode.trim()) {
                        "Shuffle" -> "Normal"
                        "Shuffle & Repeat" -> "Repeat All"
                        "Repeat All" -> "Shuffle & Repeat"
                        "Repeat One" -> "Shuffle"
                        else -> "Shuffle"
                    }
                    repo.updateSettings { it.copy(playbackMode = newMode) }

                    // Send intent to service to update settings
                    val serviceIntent = Intent(context, AudioPlaybackService::class.java).apply {
                        this.action = AudioPlaybackService.ACTION_UPDATE_SETTINGS
                    }
                    try {
                        context.startService(serviceIntent)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
            ACTION_TOGGLE_REPEAT -> {
                CoroutineScope(Dispatchers.IO).launch {
                    val currentMode = repo.settings.value.playbackMode
                    val newMode = when (currentMode.trim()) {
                        "Repeat All" -> "Repeat One"
                        "Repeat One" -> if (currentMode.contains("Shuffle")) "Shuffle" else "Normal"
                        "Shuffle" -> "Shuffle & Repeat"
                        "Shuffle & Repeat" -> "Shuffle"
                        else -> "Repeat All"
                    }
                    repo.updateSettings { it.copy(playbackMode = newMode) }

                    val serviceIntent = Intent(context, AudioPlaybackService::class.java).apply {
                        this.action = AudioPlaybackService.ACTION_UPDATE_SETTINGS
                    }
                    try {
                        context.startService(serviceIntent)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
            ACTION_TOGGLE_FAVORITE -> {
                val serviceIntent = Intent(context, AudioPlaybackService::class.java).apply {
                    this.action = AudioPlaybackService.ACTION_TOGGLE_FAVORITE
                }
                try {
                    context.startService(serviceIntent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_SHUFFLE = "com.example.widget.ACTION_TOGGLE_SHUFFLE"
        const val ACTION_TOGGLE_REPEAT = "com.example.widget.ACTION_TOGGLE_REPEAT"
        const val ACTION_TOGGLE_FAVORITE = "com.example.widget.ACTION_TOGGLE_FAVORITE"
    }
}
