package com.example.player

import android.content.Context
import com.example.data.model.UserSettings
import com.example.soundstudio.SoundStudioAudioEngine

class EqualizerController(context: Context? = null) {

    private var engine: SoundStudioAudioEngine? = context?.let { SoundStudioAudioEngine.getInstance(it) }

    fun attachToAudioSession(audioSessionId: Int) {
        engine?.attachAudioSession(audioSessionId)
    }

    fun attachToSession(audioSessionId: Int) {
        attachToAudioSession(audioSessionId)
    }

    fun applySettings(settings: UserSettings) {
        engine?.applyUserSettings(settings)
    }

    fun setEnabled(enabled: Boolean) {
        engine?.setEqEnabled(enabled)
    }

    fun setBandsGains(gainsDb: List<Int>) {
        val floatGains = FloatArray(10) { i -> if (i < gainsDb.size) gainsDb[i].toFloat() else 0f }
        engine?.setEqGains(floatGains)
    }

    fun setPreamp(preampDb: Int) {
        engine?.setPreampGain(preampDb.toFloat())
    }

    fun release() {
        // Lifecycle managed by SoundStudioAudioEngine singleton
    }
}
