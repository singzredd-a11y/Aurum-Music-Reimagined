package com.example.soundstudio

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import com.example.ui.components.PremiumCompactSwitch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.roundToInt

// Color Constants
private val SoundStudioRed = Color(0xFFFA2D48)
private val SoundStudioDarkCard = Color(0xFF141416)
private val SoundStudioLightCard = Color(0xFFFAFAFA)
private val HeaderGradientStart = Color(0xFF5A1419)
private val HeaderGradientEnd = Color(0xFF230508)

// =========================================================================================
// SECTION 1: HARDWARE & DSP ENGINE BACKEND
// =========================================================================================

/**
 * SoundStudioAudioEngine interfaces with Android's native audiofx framework:
 * - Equalizer (10-band JetAudio-style parametric equalizer with true spline & bell synthesis across hardware bands)
 * - BassBoost (sub-bass / punch strength)
 * - Virtualizer (spatial / 3D acoustic field)
 * - Loudness headroom & anti-clipping dynamic protection
 */
class SoundStudioAudioEngine(private val context: Context) {
    private val tag = "SoundStudioEngine"

    private var staticEqualizer: Equalizer? = null
    private var staticBassBoost: BassBoost? = null
    private var staticVirtualizer: Virtualizer? = null
    private var staticPresetReverb: PresetReverb? = null
    private var staticLoudnessEnhancer: LoudnessEnhancer? = null
    private var staticDynamicsProcessing: DynamicsProcessing? = null

    private var isEqEnabled = false
    private var isAm3dEnabled = false
    private var isLoudnessBypassEnabled = false
    @Volatile private var isKaraokeSingAlongMode = false

    private var userSettingsEqEnabled = false
    private var userSettingsPreampDb = 0f
    private var userSettingsBands = FloatArray(10) { 0f }

    private var bassBoostStrength = 0f
    private var deepBassVal = 0f
    private var bassPunchVal = 0f
    private var subwooferVal = 0f
    private var harmonicBassVal = 0f

    private var trebleBoostStrength = 0f
    private var detailEnhancementVal = 0f
    private var highFreqRestorationVal = 0f
    private var vocalClarityVal = 0f
    private var brightnessAirStrength = 0f
    private var eqGains = FloatArray(10) { 0f }
    private var qFactorVal = 1.0f
    private var preampGainVal = 0f

    private var stereoWidthVal = 0f
    private var virtualSurroundVal = 0f
    private var soundStageDepthVal = 0f
    private var roomEffectVal = 0f
    private var headphoneOptVal = false
    private var spatialPresetVal = "None"

    private var compressorVal = 0f
    private var limiterVal = 0f
    private var replayGainVal = 0f
    private var volumeBalanceVal = 0.5f

    // Cached hardware audiofx metadata & last-sent IPC values to avoid redundant Binder round-trips
    private var cachedEqInstance: Equalizer? = null
    private var cachedNumBands = 0
    private var cachedHwBandFreqsHz = DoubleArray(0)
    private var cachedBandMinMb: Short = -1500
    private var cachedBandMaxMb: Short = 1500
    private var lastAppliedBandMb = ShortArray(0)
    private var lastEqEnabledSent: Boolean? = null
    private var lastLoudnessEnabledSent: Boolean? = null
    private var lastLoudnessGainMbSent: Int = Int.MIN_VALUE
    private var lastBassEnabledSent: Boolean? = null
    private var lastBassStrengthSent: Short = Short.MIN_VALUE
    private var lastVirtEnabledSent: Boolean? = null
    private var lastVirtStrengthSent: Short = Short.MIN_VALUE
    private var lastReverbEnabledSent: Boolean? = null
    private var lastReverbPresetSent: Short = Short.MIN_VALUE

    var currentSessionId: Int = 0
        private set

    private fun invalidateSentCaches() {
        lastAppliedBandMb.fill(Short.MIN_VALUE)
        lastEqEnabledSent = null
        lastLoudnessEnabledSent = null
        lastLoudnessGainMbSent = Int.MIN_VALUE
        lastBassEnabledSent = null
        lastBassStrengthSent = Short.MIN_VALUE
        lastVirtEnabledSent = null
        lastVirtStrengthSent = Short.MIN_VALUE
        lastReverbEnabledSent = null
        lastReverbPresetSent = Short.MIN_VALUE
    }

    private fun ensureEqMetadataCached(eq: Equalizer): Boolean {
        if (cachedEqInstance === eq && cachedNumBands > 0) return true
        return try {
            val n = eq.numberOfBands.toInt().coerceAtLeast(0)
            val freqs = DoubleArray(n) { idx -> eq.getCenterFreq(idx.toShort()) / 1000.0 }
            val range = eq.bandLevelRange
            cachedHwBandFreqsHz = freqs
            cachedNumBands = n
            cachedBandMinMb = if (range.size >= 2) range[0] else -1500
            cachedBandMaxMb = if (range.size >= 2) range[1] else 1500
            lastAppliedBandMb = ShortArray(n) { Short.MIN_VALUE }
            cachedEqInstance = eq
            true
        } catch (e: Exception) {
            Log.w(tag, "Failed to cache Equalizer band metadata", e)
            false
        }
    }

    fun attachAudioSession(audioSessionId: Int, force: Boolean = false) {
        if (audioSessionId == 0) return
        if (!force && currentSessionId == audioSessionId && staticEqualizer != null) {
            reapplyAll()
            return
        }
        currentSessionId = audioSessionId
        try {
            release()

            // Priority 1000 gives SoundStudio DSP engine exclusive high-fidelity control
            val eq = Equalizer(1000, audioSessionId)
            eq.setControlStatusListener { effect, controlGranted ->
                if (controlGranted) {
                    try {
                        lastEqEnabledSent = null
                        lastAppliedBandMb.fill(Short.MIN_VALUE)
                        effect.enabled = isEqEnabled || userSettingsEqEnabled
                        applyAllGains()
                    } catch (e: Exception) {
                        Log.w(tag, "Failed to re-enable equalizer on control regain", e)
                    }
                }
            }
            val eqTarget = isEqEnabled || userSettingsEqEnabled
            eq.enabled = eqTarget
            lastEqEnabledSent = eqTarget
            staticEqualizer = eq
            ensureEqMetadataCached(eq)

            val bb = BassBoost(1000, audioSessionId)
            bb.setControlStatusListener { effect, controlGranted ->
                if (controlGranted) {
                    try {
                        lastBassEnabledSent = null
                        lastBassStrengthSent = Short.MIN_VALUE
                        effect.enabled = isAm3dEnabled || bassBoostStrength > 0.01f
                        applyBassBoost()
                    } catch (e: Exception) {
                        Log.w(tag, "Failed to re-enable bass boost on control regain", e)
                    }
                }
            }
            val bbTarget = isAm3dEnabled || bassBoostStrength > 0.01f
            bb.enabled = bbTarget
            lastBassEnabledSent = bbTarget
            staticBassBoost = bb

            val v = Virtualizer(1000, audioSessionId)
            v.setControlStatusListener { effect, controlGranted ->
                if (controlGranted) {
                    try {
                        lastVirtEnabledSent = null
                        lastVirtStrengthSent = Short.MIN_VALUE
                        effect.enabled = isAm3dEnabled
                        applyVirtualizer()
                    } catch (e: Exception) {
                        Log.w(tag, "Failed to re-enable virtualizer on control regain", e)
                    }
                }
            }
            v.enabled = isAm3dEnabled
            lastVirtEnabledSent = isAm3dEnabled
            staticVirtualizer = v

            try {
                val rev = PresetReverb(1000, audioSessionId)
                rev.enabled = isAm3dEnabled
                lastReverbEnabledSent = isAm3dEnabled
                staticPresetReverb = rev
            } catch (e: Throwable) {
                Log.w(tag, "PresetReverb not supported on this device/session", e)
            }

            try {
                val le = LoudnessEnhancer(audioSessionId)
                le.enabled = false
                lastLoudnessEnabledSent = false
                staticLoudnessEnhancer = le
            } catch (e: Throwable) {
                Log.w(tag, "LoudnessEnhancer not supported on this device/session", e)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                initDynamicsProcessing(audioSessionId)
            }

            loadAndApplySavedSettings()
            invalidateSentCaches()
            reapplyAll()
        } catch (e: Throwable) {
            Log.w(tag, "Failed to attach SoundStudio DSP engine to audio session $audioSessionId", e)
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun initDynamicsProcessing(audioSessionId: Int) {
        try {
            val builder = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                false, 0,
                true, 4,
                true, ZBASS_POST_EQ_CUTOFFS.size,
                true
            ).setPreferredFrameDuration(10.0f)

            val dp = DynamicsProcessing(1000, audioSessionId, builder.build())
            dp.enabled = false
            staticDynamicsProcessing = dp
        } catch (e: Throwable) {
            Log.w(tag, "DynamicsProcessing not supported on this device/session", e)
            staticDynamicsProcessing = null
        }
    }

    fun loadAndApplySavedSettings() {
        try {
            val prefs = context.getSharedPreferences("sound_studio_prefs", Context.MODE_PRIVATE)
            val eqOn = prefs.getBoolean("ss_eq_enabled", false)
            val am3dOn = prefs.getBoolean("ss_am3d_enabled", false)
            val customGainsCsv = prefs.getString("ss_custom_gains", null)
            val savedGainsCsv = prefs.getString("ss_eq_gains", null)

            val customGains = FloatArray(10) { 0f }
            if (customGainsCsv != null) {
                try {
                    val parsed = customGainsCsv.split(",").mapNotNull { it.toFloatOrNull() }.toFloatArray()
                    if (parsed.size == 10) {
                        for (i in 0..9) customGains[i] = parsed[i]
                    } else if (parsed.size == 6) {
                        for (i in 0..5) customGains[i] = parsed[i]
                    }
                } catch (e: Exception) {}
            }

            val baseGains = if (savedGainsCsv != null) {
                try {
                    val parsed = savedGainsCsv.split(",").mapNotNull { it.toFloatOrNull() }.toFloatArray()
                    if (parsed.size == 10) parsed
                    else if (parsed.size == 6) {
                        val migrated = FloatArray(10)
                        for (i in 0..5) migrated[i] = parsed[i]
                        migrated
                    } else customGains.clone()
                } catch (e: Exception) {
                    customGains.clone()
                }
            } else {
                customGains.clone()
            }

            val basicBass = prefs.getFloat("ss_basic_bass", 0f)
            val basicMid = prefs.getFloat("ss_basic_mid", 0f)
            val basicTreble = prefs.getFloat("ss_basic_treble", 0f)
            val preamp = prefs.getFloat("ss_preamp_gain", 0f)
            val q = prefs.getFloat("ss_q_factor", 1f)

            val deepBass = prefs.getFloat("ss_deep_bass", 0f)
            val bassPunch = prefs.getFloat("ss_bass_punch", 0f)
            val subwooferEffect = prefs.getFloat("ss_subwoofer_effect", 0f)
            val harmonicBass = prefs.getFloat("ss_harmonic_bass", 0f)

            val detailEnhancement = prefs.getFloat("ss_detail_enhancement", 0f)
            val highFreqRestoration = prefs.getFloat("ss_high_freq_restoration", 0f)
            val vocalClarity = prefs.getFloat("ss_vocal_clarity", 0f)
            val brightnessAir = prefs.getFloat("ss_brightness_air", 0f)

            val stereoWidth = prefs.getFloat("ss_stereo_width", 0f)
            val virtualSurround = prefs.getFloat("ss_virtual_surround", 0f)
            val soundStageDepth = prefs.getFloat("ss_sound_stage_depth", 0f)
            val roomEffect = prefs.getFloat("ss_room_effect", 0f)
            val headphoneOpt = prefs.getBoolean("ss_headphone_opt", false)
            val spatialPreset = prefs.getString("ss_spatial_preset", "None") ?: "None"

            val loudnessNorm = prefs.getBoolean("ss_loudness_norm", false)
            val compressor = prefs.getFloat("ss_compressor", 0f)
            val limiter = prefs.getFloat("ss_limiter", 0f)
            val replayGain = prefs.getFloat("ss_replay_gain", 0f)
            val volumeBalance = prefs.getFloat("ss_volume_balance", 0.5f)

            deepBassVal = deepBass
            bassPunchVal = bassPunch
            subwooferVal = subwooferEffect
            harmonicBassVal = harmonicBass
            detailEnhancementVal = detailEnhancement
            highFreqRestorationVal = highFreqRestoration
            vocalClarityVal = vocalClarity
            brightnessAirStrength = brightnessAir

            baseGains[0] += basicBass
            baseGains[1] += basicBass
            baseGains[2] += (basicBass * 0.4f) + (basicMid * 0.6f)
            baseGains[3] += basicMid
            baseGains[4] += basicMid + (vocalClarity * 2.0f)
            baseGains[5] += basicMid + (vocalClarity * 3.0f)
            baseGains[6] += (basicMid * 0.3f) + (basicTreble * 0.7f) + (detailEnhancement * 0.9f)
            baseGains[7] += basicTreble + (detailEnhancement * 2.4f)
            baseGains[8] += basicTreble + (highFreqRestoration * 3.8f) + (brightnessAir * 2.2f)
            baseGains[9] += basicTreble + (highFreqRestoration * 4.2f) + (brightnessAir * 6.5f)

            for (i in baseGains.indices) {
                baseGains[i] += preamp
                baseGains[i] = baseGains[i].coerceIn(-12f, 12f)
            }

            val hasCustomGains = baseGains.any { it != 0f } || preamp != 0f
            val effectiveEq = eqOn || hasCustomGains
            val hasAm3dCustomizations = deepBass > 0f || bassPunch > 0f ||
                    subwooferEffect > 0f || harmonicBass > 0f ||
                    detailEnhancement > 0f || highFreqRestoration > 0f ||
                    brightnessAir > 0f || vocalClarity > 0f ||
                    stereoWidth > 0f || virtualSurround > 0f ||
                    soundStageDepth > 0f || roomEffect > 0f ||
                    (spatialPreset != "None" && spatialPreset.isNotBlank())
            val effectiveAm3d = am3dOn || hasAm3dCustomizations
            val nativeBassStrength = ((deepBass * 0.35f) + (bassPunch * 0.35f) + (subwooferEffect * 0.25f) + (harmonicBass * 0.15f)).coerceIn(0f, 1f)
            val nativeTrebleStrength = ((detailEnhancement * 0.4f) + (highFreqRestoration * 0.4f)).coerceIn(0f, 1f)

            applyAllParametersBatch(
                eqEnabled = effectiveEq,
                am3dEnabled = effectiveAm3d,
                preampDb = preamp,
                gains = baseGains,
                qFactor = q,
                bassStrength = nativeBassStrength,
                trebleStrength = nativeTrebleStrength,
                brightnessAir = brightnessAir,
                width = stereoWidth,
                surround = virtualSurround,
                depth = soundStageDepth,
                room = roomEffect,
                headphoneOpt = headphoneOpt,
                spatialPreset = spatialPreset,
                compressor = compressor,
                limiter = limiter,
                replayGain = replayGain,
                balance = volumeBalance,
                loudnessNorm = loudnessNorm,
                deepBass = deepBass,
                bassPunch = bassPunch,
                subwoofer = subwooferEffect,
                harmonicBass = harmonicBass,
                detailEnhancement = detailEnhancement,
                highFreqRestoration = highFreqRestoration,
                vocalClarity = vocalClarity
            )
        } catch (e: Throwable) {
            Log.w(tag, "Failed to load and apply saved SoundStudio settings", e)
        }
    }

    fun applyUserSettings(settings: com.example.data.model.UserSettings) {
        userSettingsEqEnabled = settings.eqEnabled
        userSettingsPreampDb = settings.preampDb.toFloat()
        val bands = settings.eqBands
        for (i in 0 until 10) {
            userSettingsBands[i] = if (i < bands.size) bands[i].toFloat() else 0f
        }
        if (!isEqEnabled) {
            if (userSettingsEqEnabled) {
                for (i in 0 until 10) eqGains[i] = userSettingsBands[i]
                preampGainVal = userSettingsPreampDb
            } else {
                eqGains.fill(0f)
                preampGainVal = 0f
            }
            try {
                if (lastEqEnabledSent != userSettingsEqEnabled) {
                    staticEqualizer?.enabled = userSettingsEqEnabled
                    lastEqEnabledSent = userSettingsEqEnabled
                }
            } catch (e: Exception) {
                Log.w(tag, "Failed to toggle equalizer from userSettings", e)
            }
            applyAllGains()
            applyLoudnessAndPreamp()
        }
    }

    fun setKaraokeSingAlongMode(enabled: Boolean) {
        if (isKaraokeSingAlongMode == enabled) return
        isKaraokeSingAlongMode = enabled
        reapplyAll()
    }

    fun reapplyAll() {
        applyAllGains()
        applyBassBoost()
        applyVirtualizer()
        applyReverb()
        applyDynamicsProcessing()
        applyLoudnessAndPreamp()
    }

    /**
     * Lightweight single-pass EQ update used during interactive band/curve dragging:
     * skips BassBoost/Virtualizer/Reverb and only pushes hardware bands whose mB level changed.
     */
    fun updateLiveEqOnly(
        eqEnabled: Boolean,
        gains: FloatArray,
        preampDb: Float,
        qFactor: Float
    ) {
        isEqEnabled = eqEnabled
        preampGainVal = preampDb.coerceIn(-15f, 15f)
        qFactorVal = qFactor.coerceIn(0.5f, 2.5f)
        for (i in 0 until 10) {
            eqGains[i] = if (i < gains.size) gains[i] else 0f
        }
        val targetEnabled = eqEnabled || userSettingsEqEnabled
        try {
            if (targetEnabled && staticEqualizer == null && currentSessionId != 0) {
                staticEqualizer = Equalizer(1000, currentSessionId).apply {
                    enabled = true
                    ensureEqMetadataCached(this)
                }
                lastEqEnabledSent = true
            } else if (lastEqEnabledSent != targetEnabled) {
                staticEqualizer?.enabled = targetEnabled
                lastEqEnabledSent = targetEnabled
            }
        } catch (e: Exception) {
            Log.w(tag, "Failed to update live equalizer state", e)
        }
        applyAllGains()
        applyLoudnessAndPreamp()
    }

    /**
     * Single-shot batch parameter update that sets all internal DSP fields first and triggers
     * each hardware effect at most once instead of 8-9 redundant passes.
     */
    fun applyAllParametersBatch(
        eqEnabled: Boolean,
        am3dEnabled: Boolean,
        preampDb: Float,
        gains: FloatArray,
        qFactor: Float,
        bassStrength: Float,
        trebleStrength: Float,
        brightnessAir: Float,
        width: Float,
        surround: Float,
        depth: Float,
        room: Float,
        headphoneOpt: Boolean,
        spatialPreset: String,
        compressor: Float,
        limiter: Float,
        replayGain: Float,
        balance: Float,
        loudnessNorm: Boolean,
        deepBass: Float = deepBassVal,
        bassPunch: Float = bassPunchVal,
        subwoofer: Float = subwooferVal,
        harmonicBass: Float = harmonicBassVal,
        detailEnhancement: Float = detailEnhancementVal,
        highFreqRestoration: Float = highFreqRestorationVal,
        vocalClarity: Float = vocalClarityVal
    ) {
        isEqEnabled = eqEnabled
        isAm3dEnabled = am3dEnabled
        preampGainVal = preampDb.coerceIn(-15f, 15f)
        for (i in 0 until 10) {
            eqGains[i] = if (i < gains.size) gains[i] else 0f
        }
        qFactorVal = qFactor.coerceIn(0.5f, 2.5f)

        bassBoostStrength = bassStrength.coerceIn(0f, 1f)
        deepBassVal = deepBass.coerceIn(0f, 1f)
        bassPunchVal = bassPunch.coerceIn(0f, 1f)
        subwooferVal = subwoofer.coerceIn(0f, 1f)
        harmonicBassVal = harmonicBass.coerceIn(0f, 1f)

        trebleBoostStrength = trebleStrength.coerceIn(0f, 1f)
        detailEnhancementVal = detailEnhancement.coerceIn(0f, 1f)
        highFreqRestorationVal = highFreqRestoration.coerceIn(0f, 1f)
        vocalClarityVal = vocalClarity.coerceIn(0f, 1f)
        brightnessAirStrength = brightnessAir.coerceIn(0f, 1f)

        stereoWidthVal = width.coerceIn(0f, 1f)
        virtualSurroundVal = surround.coerceIn(0f, 1f)
        soundStageDepthVal = depth.coerceIn(0f, 1f)
        roomEffectVal = room.coerceIn(0f, 1f)
        headphoneOptVal = headphoneOpt
        spatialPresetVal = spatialPreset

        compressorVal = compressor.coerceIn(0f, 1f)
        limiterVal = limiter.coerceIn(0f, 1f)
        replayGainVal = replayGain.coerceIn(-6f, 6f)
        volumeBalanceVal = balance.coerceIn(0f, 1f)
        isLoudnessBypassEnabled = loudnessNorm

        val eqTarget = eqEnabled || userSettingsEqEnabled || isKaraokeSingAlongMode
        try {
            if (eqTarget && staticEqualizer == null && currentSessionId != 0) {
                staticEqualizer = Equalizer(1000, currentSessionId).apply {
                    enabled = true
                    ensureEqMetadataCached(this)
                }
                lastEqEnabledSent = true
            } else if (lastEqEnabledSent != eqTarget) {
                staticEqualizer?.enabled = eqTarget
                lastEqEnabledSent = eqTarget
            }
        } catch (e: Exception) {
            Log.w(tag, "Failed to update batch equalizer enabled state", e)
        }

        applyBassBoost()
        applyVirtualizer()
        applyReverb()
        applyAllGains()
        applyDynamicsProcessing()
        applyLoudnessAndPreamp()
    }

    fun setEqEnabled(enabled: Boolean) {
        isEqEnabled = enabled
        val target = enabled || userSettingsEqEnabled
        try {
            if (target && staticEqualizer == null && currentSessionId != 0) {
                staticEqualizer = Equalizer(1000, currentSessionId).apply {
                    this.enabled = true
                    ensureEqMetadataCached(this)
                }
                lastEqEnabledSent = true
            } else if (lastEqEnabledSent != target) {
                staticEqualizer?.enabled = target
                lastEqEnabledSent = target
            }
        } catch (e: Exception) {
            Log.w(tag, "Failed to toggle equalizer", e)
        }
        applyAllGains()
        applyLoudnessAndPreamp()
    }

    fun setAm3dEnabled(enabled: Boolean) {
        isAm3dEnabled = enabled
        applyBassBoost()
        applyVirtualizer()
        applyReverb()
        applyAllGains()
        applyLoudnessAndPreamp()
    }

    fun setLoudnessBypassEnabled(enabled: Boolean) {
        isLoudnessBypassEnabled = enabled
        applyAllGains()
        applyLoudnessAndPreamp()
    }

    fun setPreampGain(gainDb: Float) {
        preampGainVal = gainDb.coerceIn(-15f, 15f)
        applyLoudnessAndPreamp()
    }

    fun setBassBoostStrength(strength: Float) {
        bassBoostStrength = strength.coerceIn(0f, 1f)
        applyBassBoost()
        applyAllGains()
        applyLoudnessAndPreamp()
    }

    fun setTrebleBoostStrength(strength: Float) {
        trebleBoostStrength = strength.coerceIn(0f, 1f)
        applyAllGains()
        applyVirtualizer()
        applyLoudnessAndPreamp()
    }

    fun setBrightnessAirStrength(strength: Float) {
        brightnessAirStrength = strength.coerceIn(0f, 1f)
        applyAllGains()
        applyLoudnessAndPreamp()
    }

    fun setEqGains(gains: FloatArray) {
        for (i in 0 until 10) {
            eqGains[i] = if (i < gains.size) gains[i] else 0f
        }
        applyAllGains()
        applyLoudnessAndPreamp()
    }

    fun setQFactor(q: Float) {
        qFactorVal = q.coerceIn(0.5f, 2.5f)
        applyAllGains()
    }

    fun setSpatialControls(
        width: Float,
        surround: Float,
        depth: Float,
        room: Float,
        headphoneOpt: Boolean,
        preset: String
    ) {
        stereoWidthVal = width.coerceIn(0f, 1f)
        virtualSurroundVal = surround.coerceIn(0f, 1f)
        soundStageDepthVal = depth.coerceIn(0f, 1f)
        roomEffectVal = room.coerceIn(0f, 1f)
        headphoneOptVal = headphoneOpt
        spatialPresetVal = preset

        applyVirtualizer()
        applyReverb()
        applyAllGains()
        applyLoudnessAndPreamp()
    }

    fun setDynamicControls(
        compressor: Float,
        limiter: Float,
        replayGain: Float,
        balance: Float,
        loudnessNorm: Boolean
    ) {
        compressorVal = compressor.coerceIn(0f, 1f)
        limiterVal = limiter.coerceIn(0f, 1f)
        replayGainVal = replayGain.coerceIn(-6f, 6f)
        volumeBalanceVal = balance.coerceIn(0f, 1f)
        isLoudnessBypassEnabled = loudnessNorm

        applyAllGains()
        applyLoudnessAndPreamp()
    }

    fun setEqBandGain(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in 0..9) return
        eqGains[bandIndex] = gainDb.coerceIn(-15f, 15f)
        applyAllGains()
        applyLoudnessAndPreamp()
    }

    private fun hasActiveZbBass(): Boolean {
        return isAm3dEnabled || deepBassVal > 0.01f || bassPunchVal > 0.01f ||
            subwooferVal > 0.01f || harmonicBassVal > 0.01f || bassBoostStrength > 0.01f
    }

    private fun hasActiveClarityOrAir(): Boolean {
        return detailEnhancementVal > 0.01f || highFreqRestorationVal > 0.01f ||
            vocalClarityVal > 0.01f || brightnessAirStrength > 0.01f || trebleBoostStrength > 0.01f
    }

    private fun applyBassBoost() {
        val bb = staticBassBoost ?: return
        try {
            val strengthVal = if (hasActiveZbBass()) bassBoostStrength else 0f
            val shouldEnable = strengthVal > 0.01f
            if (shouldEnable) {
                if (lastBassEnabledSent != true) {
                    bb.enabled = true
                    lastBassEnabledSent = true
                }
                // On API 28+, DynamicsProcessing handles deep floating-point Z-Bass shaping; keep hardware BassBoost subtle
                // so it never triggers AudioFlinger's brickwall volume compressor/distortion. On API 24-27, allow fuller clean weight.
                val maxStrength = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && staticDynamicsProcessing != null) 160f else 380f
                val calibratedStrength = (strengthVal * maxStrength).toInt().coerceIn(0, 1000).toShort()
                if (lastBassStrengthSent != calibratedStrength) {
                    bb.setStrength(calibratedStrength)
                    lastBassStrengthSent = calibratedStrength
                }
            } else {
                if (lastBassEnabledSent != false) {
                    bb.enabled = false
                    lastBassEnabledSent = false
                }
                if (lastBassStrengthSent != 0.toShort()) {
                    bb.setStrength(0)
                    lastBassStrengthSent = 0
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Failed to apply bass boost strength", e)
        }
    }

    private fun applyVirtualizer() {
        val v = staticVirtualizer ?: return
        try {
            val karaokeSpatial = if (isKaraokeSingAlongMode) 0.35f else 0f
            val totalSpatial = maxOf(
                karaokeSpatial,
                ((stereoWidthVal * 0.45f) + (virtualSurroundVal * 0.35f) + (soundStageDepthVal * 0.20f) + (if (headphoneOptVal) 0.15f else 0f) + (if (isAm3dEnabled) 0.15f else 0f)).coerceIn(0f, 1f)
            )
            val shouldEnable = totalSpatial > 0.01f
            if (shouldEnable) {
                if (lastVirtEnabledSent != true) {
                    v.enabled = true
                    lastVirtEnabledSent = true
                }
                val targetStrength = (totalSpatial * 1000).toInt().toShort()
                if (lastVirtStrengthSent != targetStrength) {
                    v.setStrength(targetStrength)
                    lastVirtStrengthSent = targetStrength
                }
            } else {
                if (lastVirtEnabledSent != false) {
                    v.enabled = false
                    lastVirtEnabledSent = false
                }
                if (lastVirtStrengthSent != 0.toShort()) {
                    v.setStrength(0)
                    lastVirtStrengthSent = 0
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Failed to apply virtualizer spatial width", e)
        }
    }

    private fun applyReverb() {
        val rev = staticPresetReverb ?: return
        try {
            val hasReverb = isKaraokeSingAlongMode || roomEffectVal > 0.05f || (spatialPresetVal != "None" && spatialPresetVal != "Flat" && spatialPresetVal.isNotBlank())
            if (hasReverb) {
                if (lastReverbEnabledSent != true) {
                    rev.enabled = true
                    lastReverbEnabledSent = true
                }
                val presetCode = when {
                    spatialPresetVal == "Concert Hall" || spatialPresetVal == "Cinema" -> PresetReverb.PRESET_LARGEHALL
                    spatialPresetVal == "Studio Room" -> PresetReverb.PRESET_SMALLROOM
                    spatialPresetVal == "Live Arena" -> PresetReverb.PRESET_LARGEROOM
                    spatialPresetVal == "Intimate Club" -> PresetReverb.PRESET_MEDIUMROOM
                    roomEffectVal > 0.65f -> PresetReverb.PRESET_LARGEROOM
                    roomEffectVal > 0.30f -> PresetReverb.PRESET_MEDIUMROOM
                    roomEffectVal > 0.05f -> PresetReverb.PRESET_SMALLROOM
                    isKaraokeSingAlongMode -> PresetReverb.PRESET_SMALLROOM
                    else -> PresetReverb.PRESET_NONE
                }
                if (lastReverbPresetSent != presetCode) {
                    rev.preset = presetCode
                    lastReverbPresetSent = presetCode
                }
            } else {
                if (lastReverbPresetSent != PresetReverb.PRESET_NONE) {
                    rev.preset = PresetReverb.PRESET_NONE
                    lastReverbPresetSent = PresetReverb.PRESET_NONE
                }
                if (lastReverbEnabledSent != false) {
                    rev.enabled = false
                    lastReverbEnabledSent = false
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Failed to apply reverb preset", e)
        }
    }

    /**
     * Multi-stage floating-point AM3D Z-Bass & Pure Fresh Air DSP (API 28+):
     * - Z-Bass isolates ultra-clean sub weight (28-60Hz), tight chest punch (75-115Hz),
     *   subwoofer cavity warmth (120-175Hz), and carves boxiness/mud (250-360Hz).
     * - Fresh Air lifts strictly 10.5kHz-18kHz air bands without touching 2.5kHz-6kHz nasal mids.
     * - Calibrated input headroom trim + soft-knee peak ceiling eliminates AudioFlinger AGC pumping/compression.
     */
    private fun applyDynamicsProcessing() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val dp = staticDynamicsProcessing ?: return
        try {
            val zBassActive = hasActiveZbBass()
            val clarityActive = hasActiveClarityOrAir()
            val dynamicsActive = compressorVal > 0.02f || limiterVal > 0.02f || isLoudnessBypassEnabled
            val shouldEnable = zBassActive || clarityActive || dynamicsActive || isKaraokeSingAlongMode

            dp.enabled = shouldEnable
            if (!shouldEnable) return

            // Compute exact Z-Bass + Fresh Air multi-band Post-EQ response (14 bands)
            val am3dBase = if (isAm3dEnabled) 1f else 0f
            val subExp = (deepBassVal * 7.8f + subwooferVal * 3.8f + am3dBase * 1.8f).coerceAtMost(9.5f)
            val kickPunch = (bassPunchVal * 6.5f + subwooferVal * 2.2f + harmonicBassVal * 1.4f + am3dBase * 1.4f).coerceAtMost(8.5f)
            val harmonicWarmth = (harmonicBassVal * 4.5f + subwooferVal * 1.2f + am3dBase * 0.8f).coerceAtMost(5.5f)
            val antiMudNotch = -((deepBassVal * 1.4f + subwooferVal * 2.1f + harmonicBassVal * 1.3f + am3dBase * 0.6f).coerceAtMost(3.2f))

            val vocalPresence = (vocalClarityVal * 2.6f) + if (isKaraokeSingAlongMode) -5.5f else 0f
            val crystalDetail = detailEnhancementVal * 2.4f
            val hfRestore = highFreqRestorationVal * 4.5f
            // Pure Fresh Air strictly in >= 10kHz ultra-highs; zero boost in 2.5kHz-6.5kHz nasal band!
            val freshAir10k = (brightnessAirStrength * 3.8f) + (highFreqRestorationVal * 2.2f) + (am3dBase * 0.9f)
            val freshAir15k = (brightnessAirStrength * 8.2f) + (highFreqRestorationVal * 2.6f) + (am3dBase * 1.4f)

            val postGainsDb = floatArrayOf(
                subExp * 0.82f,                  // <=38Hz: Ultra-sub extension
                subExp,                          // 38-58Hz: Deep Z-Bass core
                (subExp * 0.45f + kickPunch * 0.72f).coerceAtMost(8.5f), // 58-82Hz: Sub/Kick crossover
                kickPunch,                       // 82-115Hz: Tight Kick Drum Punch
                harmonicWarmth,                  // 115-165Hz: Harmonic Low-End Exciter fundamental
                harmonicWarmth * 0.45f,          // 165-240Hz: Controlled low warmth taper
                antiMudNotch,                    // 240-360Hz: AM3D anti-mud carve (keeps mix clean & punchy)
                if (isKaraokeSingAlongMode) -3.5f else 0f, // 360-600Hz
                if (isKaraokeSingAlongMode) -5.5f else 0f, // 600-1.1kHz
                vocalPresence * 0.75f,           // 1.1kHz-2.0kHz
                vocalPresence * 0.50f,           // 2.0kHz-3.6kHz (ZERO Fresh Air / Brightness energy here!)
                crystalDetail * 0.75f,           // 3.6kHz-6.5kHz (Zero Brightness/Air; gentle Crystalizer sheen only)
                hfRestore + (crystalDetail * 0.9f), // 6.5kHz-10.5kHz: HF brilliance
                freshAir15k                      // 10.5kHz-18kHz: Pure 15kHz Fresh Air shelf
            )
            // Blend 10.5kHz air transition smoothly onto band 12 while keeping <6.5kHz pure
            postGainsDb[12] = (postGainsDb[12] + freshAir10k * 0.55f).coerceIn(-12f, 12f)
            postGainsDb[13] = (postGainsDb[13]).coerceIn(-12f, 12f)

            // Allocate clean floating-point headroom so boosting Z-Bass never hits AudioFlinger AGC ducking
            val peakPosDb = postGainsDb.maxOrNull()?.coerceAtLeast(0f) ?: 0f
            val headroomTrimDb = if (peakPosDb > 1.5f) -((peakPosDb - 1.5f) * 0.34f).coerceAtMost(3.8f) else 0f
            dp.setInputGainAllChannelsTo(headroomTrimDb)

            val postEq = DynamicsProcessing.Eq(true, true, ZBASS_POST_EQ_CUTOFFS.size)
            for (i in ZBASS_POST_EQ_CUTOFFS.indices) {
                val band = postEq.getBand(i)
                band.isEnabled = true
                band.cutoffFrequency = ZBASS_POST_EQ_CUTOFFS[i]
                band.gain = postGainsDb[i].coerceIn(-12f, 12f)
            }
            dp.setPostEqAllChannelsTo(postEq)

            // Keep Multi-Band Compressor bypassed unless user explicitly enables Compressor slider
            val mbcCutoffs = floatArrayOf(140f, 900f, 4500f, 18000f)
            val mbc = DynamicsProcessing.Mbc(true, compressorVal > 0.02f, mbcCutoffs.size)
            for (i in mbcCutoffs.indices) {
                val band = mbc.getBand(i)
                band.isEnabled = compressorVal > 0.02f
                band.cutoffFrequency = mbcCutoffs[i]
                if (compressorVal > 0.02f) {
                    band.attackTime = 8f
                    band.releaseTime = 110f
                    band.ratio = 1.5f + compressorVal * 2.5f
                    band.threshold = -8f - compressorVal * 14f
                    band.kneeWidth = 6f
                    band.noiseGateThreshold = -75f
                    band.expanderRatio = 1f
                    band.preGain = 0f
                    band.postGain = compressorVal * 2.2f
                }
            }
            dp.setMbcAllChannelsTo(mbc)

            // Transparent Soft-Knee Limiter prevents digital 0dBFS clipping without compressing average volume
            val limThreshold = if (limiterVal > 0.02f) (-1.2f - limiterVal * 4.5f) else -0.6f
            val limRatio = if (limiterVal > 0.02f) (4.0f + limiterVal * 8.0f) else 3.5f
            val limiter = DynamicsProcessing.Limiter(
                true,
                true,
                0,
                1.5f,
                90.0f,
                limRatio,
                limThreshold,
                0.0f
            )
            dp.setLimiterAllChannelsTo(limiter)
        } catch (e: Throwable) {
            Log.w(tag, "Failed updating DynamicsProcessing Z-Bass pipeline", e)
        }
    }

    private fun applyLoudnessAndPreamp() {
        val le = staticLoudnessEnhancer ?: return
        try {
            val dpHandlesHeadroom = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && staticDynamicsProcessing != null
            val hasBassOrEqBoost = isEqEnabled || userSettingsEqEnabled || hasActiveZbBass()
            val peakPosEqDb = eqGains.maxOrNull()?.coerceAtLeast(0f) ?: 0f

            // Avoid blindly forcing +3.5 dB when bass/EQ boosts are already active (that causes AudioFlinger limiter ducking!).
            // Use gentle make-up ONLY when loudness normalization is requested or preamp/ReplayGain explicitly asks for gain,
            // and scale down makeup headroom automatically when positive EQ/Z-Bass boosts are applied.
            val normMakeupMb = if (isLoudnessBypassEnabled) {
                (260 - (peakPosEqDb * 22f).toInt()).coerceIn(60, 260)
            } else if (!dpHandlesHeadroom && hasBassOrEqBoost && peakPosEqDb < 4f) {
                120
            } else {
                0
            }
            val userPreampMb = (preampGainVal * 100).toInt()
            val replayGainMb = (replayGainVal * 100).toInt()
            val totalGainMb = (normMakeupMb + userPreampMb + replayGainMb).coerceIn(0, 1800)

            val shouldEnable = totalGainMb > 0
            if (shouldEnable) {
                if (lastLoudnessEnabledSent != true) {
                    le.enabled = true
                    lastLoudnessEnabledSent = true
                }
                if (lastLoudnessGainMbSent != totalGainMb) {
                    le.setTargetGain(totalGainMb)
                    lastLoudnessGainMbSent = totalGainMb
                }
            } else {
                if (lastLoudnessGainMbSent != 0) {
                    le.setTargetGain(0)
                    lastLoudnessGainMbSent = 0
                }
                if (lastLoudnessEnabledSent != false) {
                    le.enabled = false
                    lastLoudnessEnabledSent = false
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Failed to apply loudness enhancer gain", e)
        }
    }

    private fun applyAllGains() {
        val eq = staticEqualizer ?: return
        if (!ensureEqMetadataCached(eq)) return
        try {
            val dpActive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && staticDynamicsProcessing != null
            val numBands = cachedNumBands
            // JetAudio 10-band parametric frequencies: 60Hz, 100Hz, 240Hz, 500Hz, 1kHz, 1.8kHz, 3.4kHz, 5.7kHz, 9kHz, 13kHz
            val uiFreqs = UI_PARAMETRIC_FREQS
            val bandQs = UI_PARAMETRIC_QS
            val preApi28Am3dFallback = !dpActive && (hasActiveZbBass() || hasActiveClarityOrAir())
            val eqActive = isEqEnabled || userSettingsEqEnabled || isKaraokeSingAlongMode || preApi28Am3dFallback
            val targetEnabled = eqActive
            if (lastEqEnabledSent != targetEnabled) {
                eq.enabled = targetEnabled
                lastEqEnabledSent = targetEnabled
            }
            val minMb = cachedBandMinMb
            val maxMb = cachedBandMaxMb

            for (hwBand in 0 until numBands) {
                val hwFreqHz = cachedHwBandFreqsHz[hwBand]
                var targetDb = 0f
                if (isEqEnabled || userSettingsEqEnabled) {
                    val exactBand = uiFreqs.indices.firstOrNull { kotlin.math.abs(hwFreqHz - uiFreqs[it]) / uiFreqs[it] < 0.08 }
                    if (exactBand != null) {
                        targetDb = eqGains[exactBand]
                    } else {
                        // 1. Parametric peaking filter response summation with individual band Q factor
                        var parametricSum = 0.0
                        for (i in 0 until 10) {
                            val f0 = uiFreqs[i]
                            val gain = eqGains[i].toDouble()
                            if (gain != 0.0) {
                                val q = (bandQs[i] * qFactorVal).coerceIn(0.6, 4.0)
                                val ratio = hwFreqHz / f0
                                val diff = ratio - 1.0 / ratio
                                val denominator = 1.0 + (q * diff) * (q * diff)
                                parametricSum += (gain / denominator)
                            }
                        }

                        // 2. Monotonic cubic spline direct interpolation across the 10 log-frequency nodes
                        val splineTarget = if (hwFreqHz <= uiFreqs[0]) {
                            eqGains[0]
                        } else if (hwFreqHz >= uiFreqs[9]) {
                            eqGains[9]
                        } else {
                            var matchedIdx = 0
                            for (i in 0 until 9) {
                                if (hwFreqHz >= uiFreqs[i] && hwFreqHz <= uiFreqs[i + 1]) {
                                    matchedIdx = i
                                    break
                                }
                            }
                            val logA = Math.log(uiFreqs[matchedIdx])
                            val logB = Math.log(uiFreqs[matchedIdx + 1])
                            val logTarget = Math.log(hwFreqHz)
                            val t = ((logTarget - logA) / (logB - logA)).toFloat().coerceIn(0f, 1f)

                            val p0 = if (matchedIdx > 0) eqGains[matchedIdx - 1] else eqGains[0]
                            val p1 = eqGains[matchedIdx]
                            val p2 = eqGains[matchedIdx + 1]
                            val p3 = if (matchedIdx + 2 < 10) eqGains[matchedIdx + 2] else eqGains[9]

                            val t2 = t * t
                            val t3 = t2 * t
                            0.5f * (
                                (2f * p1) +
                                (-p0 + p2) * t +
                                (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                                (-p0 + 3f * p1 - 3f * p2 + p3) * t3
                            )
                        }

                        // Blended parametric synthesis: delivers true, transparent and independent band effect
                        targetDb = (parametricSum.toFloat() * 0.70f + splineTarget * 0.30f)
                    }
                }

                // On pre-API 28 devices (no DynamicsProcessing), apply Z-Bass + Fresh Air here cleanly.
                // Strictly keep Brightness & Air >= 9.5kHz so 3.4kHz-6.5kHz NEVER introduces nasal harshness!
                if (preApi28Am3dFallback) {
                    val zSub = (deepBassVal * 6.0f + subwooferVal * 3.0f)
                    val zPunch = (bassPunchVal * 5.2f + harmonicBassVal * 2.5f + subwooferVal * 1.5f)
                    val zAntiMud = -(deepBassVal * 1.2f + subwooferVal * 1.8f + harmonicBassVal * 1.2f).coerceAtMost(2.8f)
                    if (hwFreqHz <= 75.0) targetDb += zSub
                    else if (hwFreqHz <= 140.0) targetDb += zPunch
                    else if (hwFreqHz in 210.0..380.0) targetDb += zAntiMud

                    val pureAirDb = (brightnessAirStrength * 6.8f) + (highFreqRestorationVal * 2.8f)
                    if (hwFreqHz >= 10500.0) {
                        targetDb += pureAirDb
                    } else if (hwFreqHz >= 8500.0) {
                        targetDb += (pureAirDb * 0.35f)
                    } else if (hwFreqHz >= 5000.0) {
                        targetDb += (trebleBoostStrength * 2.0f)
                    }
                }

                // Karaoke Sing-Along Mode: gently recess center lead vocal presence (450Hz - 2.8kHz)
                if (isKaraokeSingAlongMode) {
                    targetDb += when {
                        hwFreqHz <= 120.0 -> 1.5f
                        hwFreqHz in 450.0..2600.0 -> -5.5f
                        hwFreqHz in 2600.0..4000.0 -> -2.8f
                        hwFreqHz >= 9000.0 -> 2.0f
                        else -> 0f
                    }
                }

                targetDb = targetDb.coerceIn(-15f, 15f)
                val targetMb = (targetDb * 100f).roundToInt().toShort().coerceIn(minMb, maxMb)
                if (lastAppliedBandMb[hwBand] != targetMb) {
                    eq.setBandLevel(hwBand.toShort(), targetMb)
                    lastAppliedBandMb[hwBand] = targetMb
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Failed to apply EQ gains to hardware Equalizer", e)
        }
    }

    fun loadSavedPreferences() {
        try {
            val prefs = context.getSharedPreferences("sound_studio_prefs", Context.MODE_PRIVATE)
            isEqEnabled = prefs.getBoolean("ss_eq_enabled", false)
            isAm3dEnabled = prefs.getBoolean("ss_am3d_enabled", false)
            preampGainVal = prefs.getFloat("ss_preamp_gain", 0f)
            qFactorVal = prefs.getFloat("ss_q_factor", 1f)

            val deepBass = prefs.getFloat("ss_deep_bass", 0f)
            val bassPunch = prefs.getFloat("ss_bass_punch", 0f)
            val subwooferEffect = prefs.getFloat("ss_subwoofer_effect", 0f)
            val harmonicBass = prefs.getFloat("ss_harmonic_bass", 0f)
            val detailEnhancement = prefs.getFloat("ss_detail_enhancement", 0f)
            val highFreqRestoration = prefs.getFloat("ss_high_freq_restoration", 0f)
            val vocalClarity = prefs.getFloat("ss_vocal_clarity", 0f)
            val brightnessAir = prefs.getFloat("ss_brightness_air", 0f)

            stereoWidthVal = prefs.getFloat("ss_stereo_width", 0f)
            virtualSurroundVal = prefs.getFloat("ss_virtual_surround", 0f)
            soundStageDepthVal = prefs.getFloat("ss_sound_stage_depth", 0f)
            roomEffectVal = prefs.getFloat("ss_room_effect", 0f)
            headphoneOptVal = prefs.getBoolean("ss_headphone_opt", false)
            spatialPresetVal = prefs.getString("ss_spatial_preset", "None") ?: "None"

            isLoudnessBypassEnabled = prefs.getBoolean("ss_loudness_norm", false)
            compressorVal = prefs.getFloat("ss_compressor", 0f)
            limiterVal = prefs.getFloat("ss_limiter", 0f)
            replayGainVal = prefs.getFloat("ss_replay_gain", 0f)
            volumeBalanceVal = prefs.getFloat("ss_volume_balance", 0.5f)

            deepBassVal = deepBass
            bassPunchVal = bassPunch
            subwooferVal = subwooferEffect
            harmonicBassVal = harmonicBass
            detailEnhancementVal = detailEnhancement
            highFreqRestorationVal = highFreqRestoration
            vocalClarityVal = vocalClarity
            bassBoostStrength = ((deepBass * 0.35f) + (bassPunch * 0.35f) + (subwooferEffect * 0.25f) + (harmonicBass * 0.15f)).coerceIn(0f, 1f)
            trebleBoostStrength = ((detailEnhancement * 0.4f) + (highFreqRestoration * 0.4f)).coerceIn(0f, 1f)
            brightnessAirStrength = brightnessAir

            val hasAm3dCustomizations = deepBass > 0f || bassPunch > 0f || subwooferEffect > 0f || harmonicBass > 0f ||
                    detailEnhancement > 0f || highFreqRestoration > 0f || brightnessAir > 0f || vocalClarity > 0f ||
                    stereoWidthVal > 0f || virtualSurroundVal > 0f || soundStageDepthVal > 0f || roomEffectVal > 0f ||
                    (spatialPresetVal != "None" && spatialPresetVal.isNotBlank())
            if (hasAm3dCustomizations) {
                isAm3dEnabled = true
            }

            val savedGainsCsv = prefs.getString("ss_eq_gains", null)
            if (savedGainsCsv != null) {
                val parsed = savedGainsCsv.split(",").mapNotNull { it.toFloatOrNull() }.toFloatArray()
                if (parsed.size == 10) {
                    eqGains = parsed
                } else if (parsed.size == 6) {
                    val migrated = FloatArray(10)
                    for (i in 0..5) migrated[i] = parsed[i]
                    eqGains = migrated
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Error loading saved sound studio preferences", e)
        }
    }

    fun release() {
        try {
            staticEqualizer?.release()
            staticEqualizer = null
            staticBassBoost?.release()
            staticBassBoost = null
            staticVirtualizer?.release()
            staticVirtualizer = null
            staticPresetReverb?.release()
            staticPresetReverb = null
            staticLoudnessEnhancer?.release()
            staticLoudnessEnhancer = null
            staticDynamicsProcessing?.release()
            staticDynamicsProcessing = null
        } catch (e: Exception) {
            Log.w(tag, "Error releasing audio effects", e)
        } finally {
            cachedEqInstance = null
            cachedNumBands = 0
            invalidateSentCaches()
        }
    }

    companion object {
        private val UI_PARAMETRIC_FREQS = doubleArrayOf(60.0, 100.0, 240.0, 500.0, 1000.0, 1800.0, 3400.0, 5700.0, 9000.0, 13000.0)
        private val UI_PARAMETRIC_QS = doubleArrayOf(1.8, 1.6, 1.4, 1.4, 1.5, 1.6, 1.7, 1.8, 2.0, 2.2)
        private val ZBASS_POST_EQ_CUTOFFS = floatArrayOf(
            38f, 58f, 82f, 115f, 165f, 240f, 360f, 600f, 1100f, 2000f, 3600f, 6500f, 10500f, 18000f
        )

        @Volatile
        private var instance: SoundStudioAudioEngine? = null

        fun getInstance(context: Context): SoundStudioAudioEngine {
            return instance ?: synchronized(this) {
                instance ?: SoundStudioAudioEngine(context.applicationContext).also {
                    instance = it
                    it.loadSavedPreferences()
                }
            }
        }
    }
}

// =========================================================================================
// SECTION 2: VIEWMODEL & PRESETS STATE MANAGEMENT
// =========================================================================================

data class ParametricBandInfo(
    val index: Int,
    val frequencyLabel: String,
    val rangeName: String,
    val shortRangeTag: String,
    val centerHz: Double
)

val JET_AUDIO_PARAMETRIC_BANDS = listOf(
    ParametricBandInfo(0, "60Hz", "Sub Bass", "SUB", 60.0),
    ParametricBandInfo(1, "100Hz", "Sub Bass", "SUB", 100.0),
    ParametricBandInfo(2, "240Hz", "Low Mids", "LOW", 240.0),
    ParametricBandInfo(3, "500Hz", "Low Mids", "LOW", 500.0),
    ParametricBandInfo(4, "1kHz", "Mids", "MID", 1000.0),
    ParametricBandInfo(5, "1.8kHz", "Mids", "MID", 1800.0),
    ParametricBandInfo(6, "3.4kHz", "Mid Highs", "HI-MID", 3400.0),
    ParametricBandInfo(7, "5.7kHz", "Mid Highs", "HI-MID", 5700.0),
    ParametricBandInfo(8, "9kHz", "Highs", "HIGH", 9000.0),
    ParametricBandInfo(9, "13kHz", "Highs", "HIGH", 13000.0)
)

class SoundStudioViewModel(private val context: Context) : ViewModel() {
    private val prefs = context.getSharedPreferences("sound_studio_prefs", Context.MODE_PRIVATE)
    val audioEngine = SoundStudioAudioEngine.getInstance(context)

    // Master DSP Switches
    val isEqEnabled = MutableStateFlow(false)
    val isAm3dEnabled = MutableStateFlow(false)

    // Standard 10-band EQ gains (-12dB to +12dB)
    val eqGains = MutableStateFlow(FloatArray(10) { 0f })
    val customGains = FloatArray(10) { 0f }

    // Predefined 10-Band EQ Profiles for Various Audio Genres (JetAudio inspired)
    val eqPresets = mapOf(
        "Normal (Flat)" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "JetAudio Crystal Clear" to floatArrayOf(4.0f, 2.5f, 0.5f, -1.0f, 0.5f, 1.5f, 3.0f, 4.5f, 5.0f, 5.5f),
        "Rock" to floatArrayOf(4.5f, 3.5f, 1.5f, -1.0f, -0.5f, 1.5f, 2.5f, 3.5f, 4.0f, 4.5f),
        "Pop" to floatArrayOf(2.5f, 3.5f, 2.0f, 0.5f, 1.0f, 2.0f, 3.0f, 4.0f, 4.5f, 3.5f),
        "Hip Hop / Rap" to floatArrayOf(6.5f, 5.5f, 3.0f, 0.5f, -0.5f, 1.0f, 2.0f, 2.5f, 3.0f, 3.0f),
        "Heavy Metal" to floatArrayOf(5.5f, 4.5f, 1.5f, -2.0f, -1.5f, 1.5f, 3.5f, 4.5f, 4.0f, 3.5f),
        "Jazz / Smooth" to floatArrayOf(3.5f, 2.5f, 2.0f, 1.0f, 1.5f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f),
        "Classical / Symphony" to floatArrayOf(3.0f, 2.0f, 1.0f, 0.5f, 0.0f, 0.5f, 1.5f, 2.5f, 3.5f, 4.0f),
        "Electronic / EDM" to floatArrayOf(6.5f, 5.0f, 2.0f, -1.0f, 0.5f, 1.5f, 3.0f, 4.5f, 5.5f, 6.0f),
        "Techno / House" to floatArrayOf(6.0f, 5.0f, 1.5f, -0.5f, 0.5f, 1.5f, 3.0f, 4.0f, 5.0f, 5.5f),
        "Acoustic / Live" to floatArrayOf(2.5f, 2.0f, 1.5f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 3.5f, 3.0f),
        "R&B / Soul" to floatArrayOf(4.5f, 4.0f, 2.5f, 1.0f, 2.0f, 2.5f, 2.0f, 2.5f, 3.0f, 3.5f),
        "Dance / Club" to floatArrayOf(5.5f, 4.5f, 2.0f, 0.0f, 1.0f, 2.0f, 3.0f, 4.0f, 5.0f, 4.5f),
        "Blues" to floatArrayOf(3.5f, 2.5f, 2.0f, 1.5f, 1.0f, 1.5f, 2.0f, 2.5f, 2.5f, 2.0f),
        "Reggae / Dub" to floatArrayOf(7.0f, 6.0f, 2.0f, -0.5f, 0.5f, 1.0f, 2.0f, 2.5f, 3.0f, 2.5f),
        "Country / Folk" to floatArrayOf(3.0f, 2.0f, 1.5f, 1.0f, 2.0f, 2.5f, 3.0f, 3.0f, 3.5f, 3.0f),
        "Vocal Clarity" to floatArrayOf(-3.0f, -1.5f, 1.0f, 2.5f, 4.0f, 3.5f, 3.0f, 2.0f, 1.0f, 0.5f),
        "Sub-Bass Explode" to floatArrayOf(8.0f, 6.5f, 4.0f, 1.5f, 0.0f, -0.5f, 0.0f, 0.5f, 0.0f, -1.0f),
        "Sparkling Treble & Air" to floatArrayOf(-2.0f, -1.0f, 0.0f, 0.0f, 1.0f, 2.0f, 3.5f, 5.0f, 6.5f, 7.5f),
        "Podcast / Voice" to floatArrayOf(-4.0f, -2.5f, 0.0f, 2.0f, 3.5f, 4.0f, 3.0f, 1.5f, 0.5f, -1.0f),
        "Late Night (Low Volume)" to floatArrayOf(3.5f, 2.5f, 0.5f, 0.0f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 2.0f),
        "Studio Monitor (Reference)" to floatArrayOf(0.5f, 0.0f, -0.5f, 0.0f, 0.5f, 0.5f, 0.0f, 0.5f, 1.0f, 1.0f)
    )

    private val _customPresets = MutableStateFlow<Map<String, FloatArray>>(emptyMap())
    val customPresets: StateFlow<Map<String, FloatArray>> = _customPresets.asStateFlow()

    private val _selectedPresetName = MutableStateFlow("Normal (Flat)")
    val selectedPresetName: StateFlow<String> = _selectedPresetName.asStateFlow()

    // 1. Core Tone Controls
    val basicBassGain = MutableStateFlow(0f)
    val basicMidGain = MutableStateFlow(0f)
    val basicTrebleGain = MutableStateFlow(0f)

    // 2. Preamp & Resonance
    val preampGain = MutableStateFlow(0f)
    val qFactor = MutableStateFlow(1f)

    // 3. Bass Engine
    val ssDeepBass = MutableStateFlow(0f)
    val ssBassPunch = MutableStateFlow(0f)
    val ssSubwooferEffect = MutableStateFlow(0f)
    val ssHarmonicBass = MutableStateFlow(0f)

    // 4. Clarity & Detail Restoration
    val ssDetailEnhancement = MutableStateFlow(0f)
    val ssHighFreqRestoration = MutableStateFlow(0f)
    val ssVocalClarity = MutableStateFlow(0f)
    val ssBrightnessAir = MutableStateFlow(0f)

    // 5. Spatial Audio Controls
    val ssStereoWidth = MutableStateFlow(0f)
    val ssVirtualSurround = MutableStateFlow(0f)
    val ssSoundStageDepth = MutableStateFlow(0f)
    val ssRoomEffect = MutableStateFlow(0f)
    val ssHeadphoneOptimization = MutableStateFlow(false)
    val ssSpatialPreset = MutableStateFlow("None")

    // 6. Dynamic Audio Processing
    val ssLoudnessNormalization = MutableStateFlow(false)
    val ssCompressor = MutableStateFlow(0f)
    val ssLimiter = MutableStateFlow(0f)
    val ssReplayGain = MutableStateFlow(0f)
    val ssVolumeBalance = MutableStateFlow(0.5f)

    // 7. Device Audio Profiles
    val ssActiveProfile = MutableStateFlow("None")

    private val dspExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "SoundStudio-DSP").apply { priority = (Thread.NORM_PRIORITY + 1).coerceAtMost(Thread.MAX_PRIORITY) }
    }
    private val dspDispatcher = dspExecutor.asCoroutineDispatcher()
    private val dspTrigger = Channel<Unit>(Channel.CONFLATED)

    @Volatile private var pendingFullSync = false
    @Volatile private var pendingEqSync = false
    @Volatile private var pendingPrefsSave = false

    init {
        viewModelScope.launch(dspDispatcher) {
            loadSavedSettingsInternal()
            for (signal in dspTrigger) {
                val doFull = pendingFullSync
                val doEq = pendingEqSync
                val doSave = pendingPrefsSave
                pendingFullSync = false
                pendingEqSync = false
                pendingPrefsSave = false
                processDspSync(fullBatch = doFull || !doEq, saveToPrefs = doSave)
            }
        }
    }

    fun refreshCustomPresets() {
        val customMap = mutableMapOf<String, FloatArray>()
        val customListStr = prefs.getString("custom_presets_list", "") ?: ""
        if (customListStr.isNotEmpty()) {
            val names = customListStr.split("\n").filter { it.isNotBlank() }
            for (name in names) {
                val csv = prefs.getString("custom_preset_gains_$name", null)
                if (csv != null) {
                    try {
                        val parsed = csv.split(",").mapNotNull { it.toFloatOrNull() }.toFloatArray()
                        if (parsed.size == 10) {
                            customMap[name] = parsed
                        } else if (parsed.size == 6) {
                            val migrated = FloatArray(10)
                            for (i in 0..5) migrated[i] = parsed[i]
                            customMap[name] = migrated
                        }
                    } catch (_: Exception) {}
                }
            }
        }
        _customPresets.value = customMap
    }

    private fun loadSavedSettingsInternal() {
        refreshCustomPresets()
        isEqEnabled.value = prefs.getBoolean("ss_eq_enabled", false)
        isAm3dEnabled.value = prefs.getBoolean("ss_am3d_enabled", false)

        basicBassGain.value = prefs.getFloat("ss_basic_bass", 0f)
        basicMidGain.value = prefs.getFloat("ss_basic_mid", 0f)
        basicTrebleGain.value = prefs.getFloat("ss_basic_treble", 0f)
        preampGain.value = prefs.getFloat("ss_preamp_gain", 0f)
        qFactor.value = prefs.getFloat("ss_q_factor", 1f)

        ssDeepBass.value = prefs.getFloat("ss_deep_bass", 0f)
        ssBassPunch.value = prefs.getFloat("ss_bass_punch", 0f)
        ssSubwooferEffect.value = prefs.getFloat("ss_subwoofer_effect", 0f)
        ssHarmonicBass.value = prefs.getFloat("ss_harmonic_bass", 0f)

        ssDetailEnhancement.value = prefs.getFloat("ss_detail_enhancement", 0f)
        ssHighFreqRestoration.value = prefs.getFloat("ss_high_freq_restoration", 0f)
        ssVocalClarity.value = prefs.getFloat("ss_vocal_clarity", 0f)
        ssBrightnessAir.value = prefs.getFloat("ss_brightness_air", 0f)

        ssStereoWidth.value = prefs.getFloat("ss_stereo_width", 0f)
        ssVirtualSurround.value = prefs.getFloat("ss_virtual_surround", 0f)
        ssSoundStageDepth.value = prefs.getFloat("ss_sound_stage_depth", 0f)
        ssRoomEffect.value = prefs.getFloat("ss_room_effect", 0f)
        ssHeadphoneOptimization.value = prefs.getBoolean("ss_headphone_opt", false)
        ssSpatialPreset.value = prefs.getString("ss_spatial_preset", "None") ?: "None"

        ssLoudnessNormalization.value = prefs.getBoolean("ss_loudness_norm", false)
        ssCompressor.value = prefs.getFloat("ss_compressor", 0f)
        ssLimiter.value = prefs.getFloat("ss_limiter", 0f)
        ssReplayGain.value = prefs.getFloat("ss_replay_gain", 0f)
        ssVolumeBalance.value = prefs.getFloat("ss_volume_balance", 0.5f)

        _selectedPresetName.value = prefs.getString("ss_selected_preset", "Normal (Flat)") ?: "Normal (Flat)"

        val customGainsCsv = prefs.getString("ss_custom_gains", null)
        if (customGainsCsv != null) {
            try {
                val parsed = customGainsCsv.split(",").mapNotNull { it.toFloatOrNull() }.toFloatArray()
                if (parsed.size == 10) {
                    for (i in 0..9) customGains[i] = parsed[i]
                } else if (parsed.size == 6) {
                    for (i in 0..5) customGains[i] = parsed[i]
                }
            } catch (_: Exception) {}
        }

        val savedGainsCsv = prefs.getString("ss_eq_gains", null)
        if (savedGainsCsv != null) {
            try {
                val parsed = savedGainsCsv.split(",").mapNotNull { it.toFloatOrNull() }.toFloatArray()
                if (parsed.size == 10) {
                    eqGains.value = parsed
                } else if (parsed.size == 6) {
                    val migrated = FloatArray(10)
                    for (i in 0..5) migrated[i] = parsed[i]
                    eqGains.value = migrated
                }
            } catch (_: Exception) {}
        } else {
            val presetName = _selectedPresetName.value
            val presetGains = if (presetName == "Custom") {
                customGains.clone()
            } else {
                getAllPresets()[presetName] ?: FloatArray(10) { 0f }
            }
            eqGains.value = presetGains
        }

        processDspSync(fullBatch = true, saveToPrefs = false)
    }

    fun setEqBandGain(bandIndex: Int, gainDb: Float, persist: Boolean = true) {
        if (bandIndex !in 0..9) return
        val clamped = gainDb.coerceIn(-12f, 12f)
        val current = eqGains.value.clone()
        val prev = current[bandIndex]
        if (abs(prev - clamped) < 0.0005f && !persist) return
        current[bandIndex] = clamped
        eqGains.value = current

        if (_selectedPresetName.value != "Custom") {
            _selectedPresetName.value = "Custom"
            for (i in 0..9) customGains[i] = current[i]
        } else {
            customGains[bandIndex] = clamped
        }
        pendingEqSync = true
        if (persist) pendingPrefsSave = true
        dspTrigger.trySend(Unit)
    }

    fun commitPendingSettings() {
        pendingPrefsSave = true
        dspTrigger.trySend(Unit)
    }

    fun selectPreset(presetName: String) {
        _selectedPresetName.value = presetName
        val gains = if (presetName == "Custom") {
            customGains.clone()
        } else {
            eqPresets[presetName] ?: _customPresets.value[presetName] ?: FloatArray(10) { 0f }
        }
        eqGains.value = gains.clone()
        applySoundStudioSettings(saveToPrefs = true)
    }

    fun resetEqualizer() {
        selectPreset("Normal (Flat)")
        basicBassGain.value = 0f
        basicMidGain.value = 0f
        basicTrebleGain.value = 0f
        preampGain.value = 0f
        qFactor.value = 1f
        applySoundStudioSettings()
    }

    fun resetAllSoundStudio() {
        selectPreset("Normal (Flat)")
        basicBassGain.value = 0f
        basicMidGain.value = 0f
        basicTrebleGain.value = 0f
        preampGain.value = 0f
        qFactor.value = 1f
        ssDeepBass.value = 0f
        ssBassPunch.value = 0f
        ssSubwooferEffect.value = 0f
        ssHarmonicBass.value = 0f
        ssDetailEnhancement.value = 0f
        ssHighFreqRestoration.value = 0f
        ssVocalClarity.value = 0f
        ssBrightnessAir.value = 0f
        ssStereoWidth.value = 0f
        ssVirtualSurround.value = 0f
        ssSoundStageDepth.value = 0f
        ssRoomEffect.value = 0f
        ssHeadphoneOptimization.value = false
        ssSpatialPreset.value = "None"
        ssLoudnessNormalization.value = false
        ssCompressor.value = 0f
        ssLimiter.value = 0f
        ssReplayGain.value = 0f
        ssVolumeBalance.value = 0.5f
        ssActiveProfile.value = "None"
        applySoundStudioSettings()
    }

    fun saveCustomPreset(name: String, gains: FloatArray) {
        val currentPresets = prefs.getString("custom_presets_list", "") ?: ""
        val list = currentPresets.split("\n").filter { it.isNotBlank() }.toMutableList()
        if (!list.contains(name)) {
            list.add(name)
        }
        val targetGains = FloatArray(10) { i -> if (i < gains.size) gains[i] else 0f }
        prefs.edit()
            .putString("custom_presets_list", list.joinToString("\n"))
            .putString("custom_preset_gains_$name", targetGains.joinToString(","))
            .apply()
        refreshCustomPresets()
        selectPreset(name)
    }

    fun deleteCustomPreset(name: String) {
        val currentPresets = prefs.getString("custom_presets_list", "") ?: ""
        val list = currentPresets.split("\n").filter { it.isNotBlank() && it != name }
        prefs.edit()
            .putString("custom_presets_list", list.joinToString("\n"))
            .remove("custom_preset_gains_$name")
            .apply()
        refreshCustomPresets()
        if (_selectedPresetName.value == name) {
            selectPreset("Normal (Flat)")
        }
    }

    fun getAllPresets(): Map<String, FloatArray> {
        val result = eqPresets.toMutableMap()
        val customListStr = prefs.getString("custom_presets_list", "") ?: ""
        if (customListStr.isNotEmpty()) {
            val names = customListStr.split("\n").filter { it.isNotBlank() }
            for (name in names) {
                val csv = prefs.getString("custom_preset_gains_$name", null)
                if (csv != null) {
                    try {
                        val parsed = csv.split(",").mapNotNull { it.toFloatOrNull() }.toFloatArray()
                        if (parsed.size == 10) {
                            result[name] = parsed
                        } else if (parsed.size == 6) {
                            val migrated = FloatArray(10)
                            for (i in 0..5) migrated[i] = parsed[i]
                            result[name] = migrated
                        }
                    } catch (e: Exception) {}
                }
            }
        }
        return result
    }

    fun saveDeviceProfile(profileName: String) {
        if (profileName == "None") return
        prefs.edit()
            .putFloat("profile_${profileName}_basicBass", basicBassGain.value)
            .putFloat("profile_${profileName}_basicMid", basicMidGain.value)
            .putFloat("profile_${profileName}_basicTreble", basicTrebleGain.value)
            .putFloat("profile_${profileName}_preamp", preampGain.value)
            .putFloat("profile_${profileName}_qFactor", qFactor.value)
            .putFloat("profile_${profileName}_deepBass", ssDeepBass.value)
            .putFloat("profile_${profileName}_bassPunch", ssBassPunch.value)
            .putFloat("profile_${profileName}_subwoofer", ssSubwooferEffect.value)
            .putFloat("profile_${profileName}_harmonicBass", ssHarmonicBass.value)
            .putFloat("profile_${profileName}_detail", ssDetailEnhancement.value)
            .putFloat("profile_${profileName}_highFreq", ssHighFreqRestoration.value)
            .putFloat("profile_${profileName}_vocal", ssVocalClarity.value)
            .putFloat("profile_${profileName}_brightness", ssBrightnessAir.value)
            .putFloat("profile_${profileName}_width", ssStereoWidth.value)
            .putFloat("profile_${profileName}_surround", ssVirtualSurround.value)
            .putFloat("profile_${profileName}_stage", ssSoundStageDepth.value)
            .putFloat("profile_${profileName}_room", ssRoomEffect.value)
            .putBoolean("profile_${profileName}_headphoneOpt", ssHeadphoneOptimization.value)
            .putString("profile_${profileName}_spatialPreset", ssSpatialPreset.value)
            .putBoolean("profile_${profileName}_loudnessNorm", ssLoudnessNormalization.value)
            .putFloat("profile_${profileName}_compressor", ssCompressor.value)
            .putFloat("profile_${profileName}_limiter", ssLimiter.value)
            .putFloat("profile_${profileName}_replayGain", ssReplayGain.value)
            .putFloat("profile_${profileName}_balance", ssVolumeBalance.value)
            .putString("profile_${profileName}_presetName", selectedPresetName.value)
            .putString("profile_${profileName}_eq_gains", eqGains.value.joinToString(","))
            .apply()
    }

    fun loadDeviceProfile(profileName: String) {
        if (profileName == "None") {
            resetAllSoundStudio()
            return
        }
        ssActiveProfile.value = profileName
        prefs.edit().putString("ss_active_profile", profileName).apply()

        basicBassGain.value = prefs.getFloat("profile_${profileName}_basicBass", 0f)
        basicMidGain.value = prefs.getFloat("profile_${profileName}_basicMid", 0f)
        basicTrebleGain.value = prefs.getFloat("profile_${profileName}_basicTreble", 0f)
        preampGain.value = prefs.getFloat("profile_${profileName}_preamp", 0f)
        qFactor.value = prefs.getFloat("profile_${profileName}_qFactor", 1f)
        ssDeepBass.value = prefs.getFloat("profile_${profileName}_deepBass", 0f)
        ssBassPunch.value = prefs.getFloat("profile_${profileName}_bassPunch", 0f)
        ssSubwooferEffect.value = prefs.getFloat("profile_${profileName}_subwoofer", 0f)
        ssHarmonicBass.value = prefs.getFloat("profile_${profileName}_harmonicBass", 0f)
        ssDetailEnhancement.value = prefs.getFloat("profile_${profileName}_detail", 0f)
        ssHighFreqRestoration.value = prefs.getFloat("profile_${profileName}_highFreq", 0f)
        ssVocalClarity.value = prefs.getFloat("profile_${profileName}_vocal", 0f)
        ssBrightnessAir.value = prefs.getFloat("profile_${profileName}_brightness", 0f)
        ssStereoWidth.value = prefs.getFloat("profile_${profileName}_width", 0f)
        ssVirtualSurround.value = prefs.getFloat("profile_${profileName}_surround", 0f)
        ssSoundStageDepth.value = prefs.getFloat("profile_${profileName}_stage", 0f)
        ssRoomEffect.value = prefs.getFloat("profile_${profileName}_room", 0f)
        ssHeadphoneOptimization.value = prefs.getBoolean("profile_${profileName}_headphoneOpt", false)
        ssSpatialPreset.value = prefs.getString("profile_${profileName}_spatialPreset", "None") ?: "None"
        ssLoudnessNormalization.value = prefs.getBoolean("profile_${profileName}_loudnessNorm", false)
        ssCompressor.value = prefs.getFloat("profile_${profileName}_compressor", 0f)
        ssLimiter.value = prefs.getFloat("profile_${profileName}_limiter", 0f)
        ssReplayGain.value = prefs.getFloat("profile_${profileName}_replayGain", 0f)
        ssVolumeBalance.value = prefs.getFloat("profile_${profileName}_balance", 0.5f)

        val preset = prefs.getString("profile_${profileName}_presetName", "Normal") ?: "Normal"
        selectPreset(preset)

        val gainsCsv = prefs.getString("profile_${profileName}_eq_gains", null)
        if (gainsCsv != null) {
            try {
                val parsed = gainsCsv.split(",").map { it.toFloat() }.toFloatArray()
                if (parsed.size == 6) {
                    audioEngine.setEqGains(parsed)
                }
            } catch (e: Exception) {}
        }
        applySoundStudioSettings()
    }

    fun applySoundStudioSettings(saveToPrefs: Boolean = true) {
        pendingFullSync = true
        if (saveToPrefs) pendingPrefsSave = true
        dspTrigger.trySend(Unit)
    }

    fun applyLiveEqSettings(saveToPrefs: Boolean = false) {
        pendingEqSync = true
        if (saveToPrefs) pendingPrefsSave = true
        dspTrigger.trySend(Unit)
    }

    private fun processDspSync(fullBatch: Boolean, saveToPrefs: Boolean) {
        val currentGainsSnapshot = eqGains.value
        val preset = selectedPresetName.value
        val preamp = preampGain.value
        val q = qFactor.value
        val eqFlag = isEqEnabled.value
        val am3dFlag = isAm3dEnabled.value

        if (saveToPrefs) {
            prefs.edit()
                .putBoolean("ss_eq_enabled", eqFlag)
                .putBoolean("ss_am3d_enabled", am3dFlag)
                .putString("ss_selected_preset", preset)
                .putString("ss_eq_gains", currentGainsSnapshot.joinToString(","))
                .putString("ss_custom_gains", customGains.joinToString(","))
                .putFloat("ss_basic_bass", basicBassGain.value)
                .putFloat("ss_basic_mid", basicMidGain.value)
                .putFloat("ss_basic_treble", basicTrebleGain.value)
                .putFloat("ss_preamp_gain", preamp)
                .putFloat("ss_q_factor", q)
                .putFloat("ss_deep_bass", ssDeepBass.value)
                .putFloat("ss_bass_punch", ssBassPunch.value)
                .putFloat("ss_subwoofer_effect", ssSubwooferEffect.value)
                .putFloat("ss_harmonic_bass", ssHarmonicBass.value)
                .putFloat("ss_detail_enhancement", ssDetailEnhancement.value)
                .putFloat("ss_high_freq_restoration", ssHighFreqRestoration.value)
                .putFloat("ss_vocal_clarity", ssVocalClarity.value)
                .putFloat("ss_brightness_air", ssBrightnessAir.value)
                .putFloat("ss_stereo_width", ssStereoWidth.value)
                .putFloat("ss_virtual_surround", ssVirtualSurround.value)
                .putFloat("ss_sound_stage_depth", ssSoundStageDepth.value)
                .putFloat("ss_room_effect", ssRoomEffect.value)
                .putBoolean("ss_headphone_opt", ssHeadphoneOptimization.value)
                .putString("ss_spatial_preset", ssSpatialPreset.value)
                .putBoolean("ss_loudness_norm", ssLoudnessNormalization.value)
                .putFloat("ss_compressor", ssCompressor.value)
                .putFloat("ss_limiter", ssLimiter.value)
                .putFloat("ss_replay_gain", ssReplayGain.value)
                .putFloat("ss_volume_balance", ssVolumeBalance.value)
                .apply()
        }

        val rawGains = if (preset == "Custom") {
            customGains
        } else {
            eqPresets[preset] ?: _customPresets.value[preset] ?: currentGainsSnapshot
        }
        val baseGains = FloatArray(10) { i -> if (i < rawGains.size) rawGains[i] else 0f }

        // --- AM3D Z-Bass & Pure Fresh Air Routing ---
        val deepBass = ssDeepBass.value
        val bassPunch = ssBassPunch.value
        val subwoofer = ssSubwooferEffect.value
        val harmonicBass = ssHarmonicBass.value
        val detail = ssDetailEnhancement.value
        val highFreq = ssHighFreqRestoration.value
        val vocal = ssVocalClarity.value
        val brightness = ssBrightnessAir.value
        val bBass = basicBassGain.value
        val bMid = basicMidGain.value
        val bTreble = basicTrebleGain.value

        baseGains[0] += (bBass * 0.9f)
        baseGains[1] += (bBass * 1.0f)
        baseGains[2] += (bMid * 0.5f)
        baseGains[3] += (bMid * 0.7f) + (vocal * 1.6f)
        baseGains[4] += (bMid * 1.0f) + (vocal * 2.2f)
        baseGains[5] += (bMid * 0.8f) + (vocal * 1.8f)

        // Zero brightness/air nasal bleed on 3.4kHz-5.7kHz! Crystalizer adds clean upper presence only.
        baseGains[6] += (bTreble * 0.7f) + (detail * 0.9f)
        baseGains[7] += (bTreble * 0.9f) + (detail * 2.4f)

        // Pure Fresh Air strictly above 9kHz-15kHz
        baseGains[8] += (bTreble * 1.0f) + (highFreq * 3.8f) + (brightness * 2.2f)
        baseGains[9] += (bTreble * 1.1f) + (highFreq * 4.2f) + (brightness * 6.5f)

        for (i in 0 until 10) {
            baseGains[i] = (baseGains[i] + preamp).coerceIn(-15f, 15f)
        }

        val hasCustomGains = baseGains.any { it != 0f } || preamp != 0f
        val effectiveEq = eqFlag || hasCustomGains

        if (!fullBatch) {
            audioEngine.updateLiveEqOnly(
                eqEnabled = effectiveEq,
                gains = baseGains,
                preampDb = preamp,
                qFactor = q
            )
            return
        }

        val spatialPreset = ssSpatialPreset.value
        val stereoWidth = ssStereoWidth.value
        val virtualSurround = ssVirtualSurround.value
        val soundStageDepth = ssSoundStageDepth.value
        val roomEffect = ssRoomEffect.value

        val hasAm3dCustomizations = deepBass > 0f || bassPunch > 0f ||
                subwoofer > 0f || harmonicBass > 0f ||
                detail > 0f || highFreq > 0f ||
                brightness > 0f || vocal > 0f ||
                stereoWidth > 0f || virtualSurround > 0f ||
                soundStageDepth > 0f || roomEffect > 0f ||
                (spatialPreset != "None" && spatialPreset.isNotBlank())

        val effectiveAm3d = am3dFlag || hasAm3dCustomizations
        val nativeBassStrength = ((deepBass * 0.35f) + (bassPunch * 0.35f) + (subwoofer * 0.25f) + (harmonicBass * 0.15f)).coerceIn(0f, 1f)
        val nativeTrebleStrength = ((detail * 0.4f) + (highFreq * 0.4f)).coerceIn(0f, 1f)

        audioEngine.applyAllParametersBatch(
            eqEnabled = effectiveEq,
            am3dEnabled = effectiveAm3d,
            preampDb = preamp,
            gains = baseGains,
            qFactor = q,
            bassStrength = nativeBassStrength,
            trebleStrength = nativeTrebleStrength,
            brightnessAir = brightness,
            width = stereoWidth,
            surround = virtualSurround,
            depth = soundStageDepth,
            room = roomEffect,
            headphoneOpt = ssHeadphoneOptimization.value,
            spatialPreset = spatialPreset,
            compressor = ssCompressor.value,
            limiter = ssLimiter.value,
            replayGain = ssReplayGain.value,
            balance = ssVolumeBalance.value,
            loudnessNorm = ssLoudnessNormalization.value,
            deepBass = deepBass,
            bassPunch = bassPunch,
            subwoofer = subwoofer,
            harmonicBass = harmonicBass,
            detailEnhancement = detail,
            highFreqRestoration = highFreq,
            vocalClarity = vocal
        )
    }

    override fun onCleared() {
        super.onCleared()
        dspTrigger.close()
        dspExecutor.shutdown()
        // Do NOT release singleton audioEngine here! AudioPlaybackService runs in the background
        // and continues playing music. AudioPlaybackService.onDestroy handles final teardown.
    }
}

// =========================================================================================
// SECTION 3: REUSABLE UI CONTROLS & COMPONENTS
// =========================================================================================

@Composable
internal fun SoundStudioSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    displayFormatter: (Float) -> String = { "${(it * 100).toInt()}%" },
    enabled: Boolean = true,
    onValueChangeFinished: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (enabled) Color.White else Color.Gray)
            Text(displayFormatter(value), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (enabled) SoundStudioRed else Color.Gray)
        }
        SoundStudioCustomSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            activeColor = SoundStudioRed,
            inactiveColor = Color.White.copy(alpha = 0.15f),
            onValueChangeFinished = onValueChangeFinished
        )
    }
}

@Composable
fun SoundStudioCustomSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    activeColor: Color = SoundStudioRed,
    inactiveColor: Color = Color.White.copy(alpha = 0.15f),
    onValueChangeFinished: () -> Unit = {}
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val rangeSpan = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val progress = ((value - valueRange.start) / rangeSpan).coerceIn(0f, 1f)
    var isDragging by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 7.dp else 4.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "TrackHeight"
    )

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.32f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "ThumbScale"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    isDragging = true
                    try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}

                    fun emitAt(x: Float): Float {
                        val pct = (x / w).coerceIn(0f, 1f)
                        val newValue = valueRange.start + pct * rangeSpan
                        currentOnValueChange(newValue)
                        return pct
                    }

                    var lastTick = emitAt(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        val pct = emitAt(change.position.x)
                        if (abs(pct - lastTick) > 0.08f) {
                            try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
                            lastTick = pct
                        }
                    }
                    isDragging = false
                    currentOnFinished()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val widthPx = constraints.maxWidth.toFloat()

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
        ) {
            val radius = 4.dp.toPx()
            drawRoundRect(
                color = if (enabled) inactiveColor else Color.Gray.copy(alpha = 0.2f),
                size = drawContext.size,
                cornerRadius = CornerRadius(radius, radius)
            )
            drawRoundRect(
                color = if (enabled) activeColor else Color.Gray,
                size = Size(width = drawContext.size.width * progress, height = drawContext.size.height),
                cornerRadius = CornerRadius(radius, radius)
            )
            if (isDragging && enabled) {
                val tx = drawContext.size.width * progress
                drawCircle(
                    color = activeColor.copy(alpha = 0.26f),
                    radius = 15.dp.toPx(),
                    center = Offset(tx, drawContext.size.height * 0.5f)
                )
            }
        }

        val thumbOffset = progress * widthPx
        val thumbWidth = 16.dp
        val thumbHeight = 22.dp
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .graphicsLayer {
                    val thumbW = thumbWidth.toPx()
                    translationX = (thumbOffset - (thumbW * 0.5f)).coerceIn(0f, (widthPx - thumbW).coerceAtLeast(0f))
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .size(thumbWidth, thumbHeight)
                .clip(RoundedCornerShape(4.dp))
                .background(if (enabled) activeColor else Color.Gray)
                .border(
                    1.5.dp,
                    if (enabled) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.4f),
                    RoundedCornerShape(4.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(2.dp, 12.dp)
                    .background(Color.White.copy(alpha = 0.8f))
            )
        }
    }
}

@Composable
private fun SoundStudioStatusBadge(isActive: Boolean) {
    Spacer(modifier = Modifier.width(6.dp))
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isActive) SoundStudioRed else Color.White.copy(alpha = 0.15f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = if (isActive) "ON" else "OFF",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (isActive) Color.White else Color.White.copy(alpha = 0.70f)
        )
    }
}

@Composable
fun SoundStudioVerticalFader(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onDragStateChange: (Boolean) -> Unit = {},
    onValueChangeFinished: () -> Unit = {}
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnDragStateChange by rememberUpdatedState(onDragStateChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }

    val knobScale by animateFloatAsState(
        targetValue = if (isDragging) 1.12f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "faderKnobScale"
    )

    BoxWithConstraints(
        modifier = modifier
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        val totalHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val range = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
        val fraction = ((value - valueRange.start) / range).coerceIn(0f, 1f)
        val sliderY = totalHeight * (1f - fraction)
        val centerY = totalHeight * 0.5f

        val knobHeightPx = with(density) { 22.dp.toPx() }
        val knobTopPx = (sliderY - (knobHeightPx / 2f)).coerceIn(0f, (totalHeight - knobHeightPx).coerceAtLeast(0f))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(enabled, totalHeight, valueRange) {
                    if (!enabled) return@pointerInput
                    var lastTapTimeMs = 0L
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val now = System.currentTimeMillis()
                        val isDoubleTap = (now - lastTapTimeMs) < viewConfiguration.doubleTapTimeoutMillis
                        lastTapTimeMs = if (isDoubleTap) 0L else now

                        if (isDoubleTap) {
                            try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Exception) {}
                            currentOnValueChange(0f)
                            do {
                                val ev = awaitPointerEvent()
                                ev.changes.forEach { it.consume() }
                            } while (ev.changes.any { it.pressed })
                            currentOnFinished()
                            return@awaitEachGesture
                        }

                        isDragging = true
                        currentOnDragStateChange(true)
                        try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}

                        fun computeVal(y: Float): Float {
                            val rawY = y.coerceIn(0f, totalHeight)
                            val newFraction = 1f - (rawY / totalHeight)
                            val rawVal = (valueRange.start + newFraction * range).coerceIn(valueRange)
                            // Gentle magnetic center detent around 0 dB for quick flat centering
                            return if (abs(rawVal) < 0.28f && valueRange.start < 0f && valueRange.endInclusive > 0f) 0f else rawVal
                        }

                        var prevVal = computeVal(down.position.y)
                        currentOnValueChange(prevVal)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            val newVal = computeVal(change.position.y)
                            if (abs(newVal - prevVal) >= 0.02f || (newVal == 0f && prevVal != 0f)) {
                                if ((prevVal != 0f && newVal == 0f) || prevVal.roundToInt() != newVal.roundToInt()) {
                                    try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
                                }
                                prevVal = newVal
                                currentOnValueChange(newVal)
                            }
                        }

                        isDragging = false
                        currentOnDragStateChange(false)
                        currentOnFinished()
                    }
                }
        ) {
            // Track background & 0dB Center Marker
            Canvas(modifier = Modifier.align(Alignment.Center).fillMaxHeight().fillMaxWidth()) {
                val cx = drawContext.size.width / 2f
                val trackWidth = 4.dp.toPx()
                val radius = 2.dp.toPx()

                // Background track
                drawRoundRect(
                    color = if (enabled) SoundStudioRed.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.15f),
                    topLeft = Offset(cx - trackWidth / 2f, 0f),
                    size = Size(trackWidth, drawContext.size.height),
                    cornerRadius = CornerRadius(radius, radius)
                )

                // 0dB Center Detent Marker Line
                drawLine(
                    color = if (enabled) SoundStudioRed.copy(alpha = 0.7f) else Color.Gray.copy(alpha = 0.35f),
                    start = Offset(cx - 7.dp.toPx(), centerY),
                    end = Offset(cx + 7.dp.toPx(), centerY),
                    strokeWidth = 1.5.dp.toPx()
                )

                // Active track from Center (0dB) to current knob position
                if (enabled) {
                    val top = minOf(sliderY, centerY)
                    val bottom = maxOf(sliderY, centerY)
                    val fillHeight = bottom - top
                    if (fillHeight > 1f) {
                        drawRoundRect(
                            color = SoundStudioRed,
                            topLeft = Offset(cx - trackWidth / 2f, top),
                            size = Size(trackWidth, fillHeight),
                            cornerRadius = CornerRadius(radius, radius)
                        )
                    }
                    if (isDragging) {
                        drawCircle(
                            color = SoundStudioRed.copy(alpha = 0.22f),
                            radius = 16.dp.toPx(),
                            center = Offset(cx, sliderY)
                        )
                    }
                }
            }

            // GPU-translated Tactile Fader Knob (zero layout/shadow re-rasterization on drag)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        translationY = knobTopPx
                        scaleX = knobScale
                        scaleY = knobScale
                    }
                    .size(width = 24.dp, height = 22.dp)
                    .background(
                        color = if (enabled) Color(0xFFF0F0F2) else Color(0xFF454545),
                        shape = RoundedCornerShape(5.dp)
                    )
                    .border(
                        width = if (isDragging && enabled) 1.6.dp else 1.2.dp,
                        color = if (enabled) SoundStudioRed else Color.Gray,
                        shape = RoundedCornerShape(5.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Center Grip Line
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .height(2.dp)
                        .background(if (enabled) SoundStudioRed else Color.Gray)
                )
            }
        }
    }
}

// =========================================================================================
// SECTION 4: COMPLETE SOUND STUDIO MODAL DIALOG
// =========================================================================================

@Composable
fun SoundStudioDialog(
    viewModel: SoundStudioViewModel,
    onDismissRequest: () -> Unit,
    isDarkTheme: Boolean = true
) {
    val isAm3dEnabled by viewModel.isAm3dEnabled.collectAsState()
    val selectedPresetName by viewModel.selectedPresetName.collectAsState()

    val deepBass by viewModel.ssDeepBass.collectAsState()
    val bassPunch by viewModel.ssBassPunch.collectAsState()
    val subwooferEffect by viewModel.ssSubwooferEffect.collectAsState()
    val harmonicBass by viewModel.ssHarmonicBass.collectAsState()

    val detailEnhancement by viewModel.ssDetailEnhancement.collectAsState()
    val highFreqRestoration by viewModel.ssHighFreqRestoration.collectAsState()
    val vocalClarity by viewModel.ssVocalClarity.collectAsState()
    val brightnessAir by viewModel.ssBrightnessAir.collectAsState()

    val stereoWidth by viewModel.ssStereoWidth.collectAsState()
    val virtualSurround by viewModel.ssVirtualSurround.collectAsState()
    val soundStageDepth by viewModel.ssSoundStageDepth.collectAsState()
    val roomEffect by viewModel.ssRoomEffect.collectAsState()
    val headphoneOpt by viewModel.ssHeadphoneOptimization.collectAsState()
    val spatialPreset by viewModel.ssSpatialPreset.collectAsState()

    val loudnessNorm by viewModel.ssLoudnessNormalization.collectAsState()
    val compressor by viewModel.ssCompressor.collectAsState()
    val limiter by viewModel.ssLimiter.collectAsState()
    val replayGain by viewModel.ssReplayGain.collectAsState()
    val volumeBalance by viewModel.ssVolumeBalance.collectAsState()

    val activeProfile by viewModel.ssActiveProfile.collectAsState()
    val customPresets by viewModel.customPresets.collectAsState()

    var expandedCategory by remember { mutableStateOf<Int?>(0) }
    var presetMenuExpanded by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .background(if (isDarkTheme) Color(0xFF000000) else Color(0xFFF2F2F7)),
            color = if (isDarkTheme) Color(0xFF000000) else Color(0xFFF2F2F7)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Sound Studio",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) Color.White else Color.Black
                        )
                        Text(
                            text = "Professional Master & Acoustic DSP Processing",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                color = if (isDarkTheme) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f),
                                shape = RoundedCornerShape(18.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Sound Studio",
                            tint = if (isDarkTheme) Color.White else Color.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable Master Control Categories
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // CATEGORY 1: Isolated Recomposition Scope for 10-Band JetAudio Parametric Equalizer
                    CategoryOneEqualizerCard(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        eqExpanded = expandedCategory == 0,
                        onToggleExpand = { expandedCategory = if (expandedCategory == 0) null else 0 },
                        onOpenPresetMenu = { presetMenuExpanded = true },
                        onOpenSavePreset = { showSavePresetDialog = true }
                    )

            // CATEGORY 2: AM3D & Studio Bass Engine
                    val bassExpanded = expandedCategory == 1
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (isDarkTheme) SoundStudioDarkCard else SoundStudioLightCard
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.verticalGradient(listOf(HeaderGradientStart, HeaderGradientEnd)))
                                    .clickable { expandedCategory = if (bassExpanded) null else 1 }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                 Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Tune, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Bass Enhancement Engine", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            val isBassOn = deepBass > 0f || bassPunch > 0f || subwooferEffect > 0f || harmonicBass > 0f || isAm3dEnabled
                                            SoundStudioStatusBadge(isActive = isBassOn)
                                        }
                                        Text("AM3D Pure Z-Bass sub synthesis & zero-compression headroom", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                                    }
                                }
                                Icon(
                                    imageVector = if (bassExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f)
                                )
                            }

                            AnimatedVisibility(visible = bassExpanded) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("AM3D MaxxAudio Z-Bass Engine", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isDarkTheme) Color.White else Color.Black)
                                            Text("Pure low-end contour & floating-point headroom protection", fontSize = 11.sp, color = Color.Gray)
                                        }
                                        Switch(
                                            checked = isAm3dEnabled,
                                            onCheckedChange = {
                                                viewModel.isAm3dEnabled.value = it
                                                viewModel.applySoundStudioSettings()
                                            },
                                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SoundStudioRed)
                                        )
                                    }
                                    SoundStudioSlider("Deep Sub-Bass Expansion", deepBass, { viewModel.ssDeepBass.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("Kick Drum & Bass Punch", bassPunch, { viewModel.ssBassPunch.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("Subwoofer Acoustic Simulator", subwooferEffect, { viewModel.ssSubwooferEffect.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("Harmonic Low-End Exciter", harmonicBass, { viewModel.ssHarmonicBass.value = it; viewModel.applySoundStudioSettings() })
                                }
                            }
                        }
                    }

                    // CATEGORY 3: Clarity & Detail Restoration
                    val clarityExpanded = expandedCategory == 2
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (isDarkTheme) SoundStudioDarkCard else SoundStudioLightCard
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.verticalGradient(listOf(HeaderGradientStart, HeaderGradientEnd)))
                                    .clickable { expandedCategory = if (clarityExpanded) null else 2 }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Equalizer, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Clarity & Detail Restoration", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            val isClarityOn = detailEnhancement > 0f || highFreqRestoration > 0f || vocalClarity > 0f || brightnessAir > 0f
                                            SoundStudioStatusBadge(isActive = isClarityOn)
                                        }
                                        Text("Crystallizer, airiness & vocal separation", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                                    }
                                }
                                Icon(
                                    imageVector = if (clarityExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f)
                                )
                            }

                            AnimatedVisibility(visible = clarityExpanded) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    SoundStudioSlider("Crystalizer Detail Enhancement", detailEnhancement, { viewModel.ssDetailEnhancement.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("High Frequency Restoration", highFreqRestoration, { viewModel.ssHighFreqRestoration.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("Vocal Clarity Optimization", vocalClarity, { viewModel.ssVocalClarity.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("Brightness & Air (15kHz Airiness)", brightnessAir, { viewModel.ssBrightnessAir.value = it; viewModel.applySoundStudioSettings() })
                                }
                            }
                        }
                    }

                    // CATEGORY 4: Spatial Audio Controls
                    val spatialExpanded = expandedCategory == 3
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (isDarkTheme) SoundStudioDarkCard else SoundStudioLightCard
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.verticalGradient(listOf(HeaderGradientStart, HeaderGradientEnd)))
                                    .clickable { expandedCategory = if (spatialExpanded) null else 3 }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                 Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Language, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Spatial Audio Controls", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            val isSpatialOn = stereoWidth > 0f || virtualSurround > 0f || soundStageDepth > 0f || roomEffect > 0f || headphoneOpt || (spatialPreset != "None" && spatialPreset.isNotBlank())
                                            SoundStudioStatusBadge(isActive = isSpatialOn)
                                        }
                                        Text("Virtual surround, room effect and sound stage", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                                    }
                                }
                                Icon(
                                    imageVector = if (spatialExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f)
                                )
                            }

                            AnimatedVisibility(visible = spatialExpanded) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text("Spatial Environment Profiles", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isDarkTheme) Color.LightGray else Color.DarkGray)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    val spatialProfiles = listOf("None", "Headphones", "Speakers", "Car Audio", "Cinema")
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                    ) {
                                        spatialProfiles.forEach { preset ->
                                            val isSelected = preset == spatialPreset
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSelected) SoundStudioRed else if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f))
                                                    .border(1.dp, if (isSelected) SoundStudioRed else Color.Transparent, RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        viewModel.ssSpatialPreset.value = preset
                                                        when (preset) {
                                                            "None" -> {
                                                                viewModel.ssStereoWidth.value = 0f
                                                                viewModel.ssVirtualSurround.value = 0f
                                                                viewModel.ssSoundStageDepth.value = 0f
                                                            }
                                                            "Headphones" -> {
                                                                viewModel.ssStereoWidth.value = 0.8f
                                                                viewModel.ssVirtualSurround.value = 0.7f
                                                                viewModel.ssSoundStageDepth.value = 0.5f
                                                                viewModel.ssHeadphoneOptimization.value = true
                                                            }
                                                            "Speakers" -> {
                                                                viewModel.ssStereoWidth.value = 0.4f
                                                                viewModel.ssVirtualSurround.value = 0.2f
                                                                viewModel.ssSoundStageDepth.value = 0.3f
                                                                viewModel.ssHeadphoneOptimization.value = false
                                                            }
                                                            "Car Audio" -> {
                                                                viewModel.ssStereoWidth.value = 0.6f
                                                                viewModel.ssVirtualSurround.value = 0.5f
                                                                viewModel.ssSoundStageDepth.value = 0.4f
                                                                viewModel.ssHeadphoneOptimization.value = false
                                                            }
                                                            "Cinema" -> {
                                                                viewModel.ssStereoWidth.value = 0.9f
                                                                viewModel.ssVirtualSurround.value = 0.9f
                                                                viewModel.ssSoundStageDepth.value = 0.8f
                                                                viewModel.ssHeadphoneOptimization.value = false
                                                            }
                                                        }
                                                        viewModel.applySoundStudioSettings()
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Text(preset, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White else if (isDarkTheme) Color.White else Color.Black)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    SoundStudioSlider("Stereo Expansion Width", stereoWidth, { viewModel.ssStereoWidth.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("Virtual Surround Sound", virtualSurround, { viewModel.ssVirtualSurround.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("Sound Stage Depth", soundStageDepth, { viewModel.ssSoundStageDepth.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("Acoustic Room Reflection Effect", roomEffect, { viewModel.ssRoomEffect.value = it; viewModel.applySoundStudioSettings() })

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Headphone Binaural Optimization", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isDarkTheme) Color.White else Color.Black)
                                            Text("Adapts spatial soundstage specifically for ear drivers", fontSize = 11.sp, color = Color.Gray)
                                        }
                                        Switch(
                                            checked = headphoneOpt,
                                            onCheckedChange = {
                                                viewModel.ssHeadphoneOptimization.value = it
                                                viewModel.applySoundStudioSettings()
                                            },
                                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SoundStudioRed)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // CATEGORY 5: Dynamic Audio Processing
                    val dynamicExpanded = expandedCategory == 4
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (isDarkTheme) SoundStudioDarkCard else SoundStudioLightCard
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.verticalGradient(listOf(HeaderGradientStart, HeaderGradientEnd)))
                                    .clickable { expandedCategory = if (dynamicExpanded) null else 4 }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                 Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Settings, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Dynamic Audio Processing", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            val isDynamicOn = loudnessNorm || compressor > 0f || limiter > 0f || replayGain != 0f || volumeBalance != 0.5f
                                            SoundStudioStatusBadge(isActive = isDynamicOn)
                                        }
                                        Text("Loudness normalization, compressors and panning", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                                    }
                                }
                                Icon(
                                    imageVector = if (dynamicExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f)
                                )
                            }

                            AnimatedVisibility(visible = dynamicExpanded) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Loudness Normalization", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isDarkTheme) Color.White else Color.Black)
                                            Text("Prevents clipping and ensures smooth inter-track volume", fontSize = 11.sp, color = Color.Gray)
                                        }
                                        Switch(
                                            checked = loudnessNorm,
                                            onCheckedChange = {
                                                viewModel.ssLoudnessNormalization.value = it
                                                viewModel.applySoundStudioSettings()
                                            },
                                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SoundStudioRed)
                                        )
                                    }
                                    SoundStudioSlider("Dynamic Range Compressor Threshold", compressor, { viewModel.ssCompressor.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("Peak Signal Limiter Ceiling", limiter, { viewModel.ssLimiter.value = it; viewModel.applySoundStudioSettings() })
                                    SoundStudioSlider("Replay Gain Coefficient", replayGain, { viewModel.ssReplayGain.value = it; viewModel.applySoundStudioSettings() })

                                    SoundStudioSlider(
                                        label = "Stereo L/R Channel Balance",
                                        value = volumeBalance,
                                        onValueChange = {
                                            viewModel.ssVolumeBalance.value = it
                                            viewModel.applySoundStudioSettings()
                                        },
                                        valueRange = 0f..1f,
                                        displayFormatter = {
                                            when {
                                                it < 0.45f -> "Left ${(100 - (it * 200).toInt())}%"
                                                it > 0.55f -> "Right ${((it - 0.5f) * 200).toInt()}%"
                                                else -> "Center (Balanced)"
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // CATEGORY 6: Device Audio Profiles
                    val profilesExpanded = expandedCategory == 5
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (isDarkTheme) SoundStudioDarkCard else SoundStudioLightCard
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.verticalGradient(listOf(HeaderGradientStart, HeaderGradientEnd)))
                                    .clickable { expandedCategory = if (profilesExpanded) null else 5 }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Headphones, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Device Audio Profiles", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            if (activeProfile != "None") {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color.White.copy(alpha = 0.2f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text("ON", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                }
                                            }
                                        }
                                        Text("Apply & save dedicated headphone/speaker profiles", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                                    }
                                }
                                Icon(
                                    imageVector = if (profilesExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f)
                                )
                            }

                            AnimatedVisibility(visible = profilesExpanded) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    val deviceProfiles = listOf(
                                        "None",
                                        "Wireless Headphones",
                                        "Wired Earphones",
                                        "Bluetooth Speakers",
                                        "Car Audio",
                                        "Phone Speaker"
                                    )

                                    deviceProfiles.forEach { profile ->
                                        val isActive = activeProfile == profile
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isActive) SoundStudioRed.copy(alpha = 0.1f) else Color.Transparent)
                                                .border(1.dp, if (isActive) SoundStudioRed.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                                .clickable { viewModel.loadDeviceProfile(profile) }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = when (profile) {
                                                        "None" -> "🚫"
                                                        "Wireless Headphones" -> "🎧"
                                                        "Wired Earphones" -> "🔌"
                                                        "Bluetooth Speakers" -> "🔊"
                                                        "Car Audio" -> "🚗"
                                                        else -> "📱"
                                                    },
                                                    modifier = Modifier.padding(end = 10.dp),
                                                    fontSize = 18.sp
                                                )
                                                Column {
                                                    Text(profile, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (isDarkTheme) Color.White else Color.Black)
                                                    Text(
                                                        text = if (isActive) "Currently Applied" else if (profile == "None") "Tap to reset all settings" else "Tap to apply profile",
                                                        fontSize = 11.sp,
                                                        color = if (isActive) SoundStudioRed else Color.Gray,
                                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                }
                                            }

                                            if (profile != "None") {
                                                Button(
                                                    onClick = {
                                                        viewModel.saveDeviceProfile(profile)
                                                        viewModel.ssActiveProfile.value = profile
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (isActive) SoundStudioRed else Color.Gray.copy(alpha = 0.3f)
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(32.dp),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text("Save Current", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Acoustic Preset Picker Dialog
    if (presetMenuExpanded) {
        Dialog(
            properties = DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { presetMenuExpanded = false }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxHeight = maxHeight
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { presetMenuExpanded = false }
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .heightIn(max = maxHeight - 48.dp)
                            .clickable(enabled = false) {}
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (isDarkTheme) Color(0xFF1C1C1E) else Color.White)
                            .border(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                            .padding(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Acoustic EQ Presets",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SoundStudioRed,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            Text(
                                text = "JetAudio Parametric Profiles & Custom Presets",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            // Quick button to save current settings
                            Button(
                                onClick = {
                                    presetMenuExpanded = false
                                    showSavePresetDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SoundStudioRed.copy(alpha = 0.18f), contentColor = SoundStudioRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .border(1.dp, SoundStudioRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            ) {
                                Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Current EQ as New Preset", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                // Section 1: User Saved Custom Presets
                                if (customPresets.isNotEmpty()) {
                                    Text(
                                        text = "MY SAVED PRESETS",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SoundStudioRed,
                                        modifier = Modifier.padding(top = 4.dp, bottom = 6.dp, start = 4.dp)
                                    )
                                    customPresets.keys.forEach { customName ->
                                        val isSelected = customName == selectedPresetName
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) SoundStudioRed.copy(alpha = 0.12f) else Color.Transparent)
                                                .clickable {
                                                    viewModel.selectPreset(customName)
                                                    presetMenuExpanded = false
                                                }
                                                .padding(vertical = 10.dp, horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(
                                                    imageVector = Icons.Default.Bookmark,
                                                    contentDescription = null,
                                                    tint = if (isSelected) SoundStudioRed else Color.Gray,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = customName,
                                                    fontSize = 14.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) SoundStudioRed else if (isDarkTheme) Color.White else Color.Black
                                                )
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = SoundStudioRed,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                }
                                                IconButton(
                                                    onClick = { viewModel.deleteCustomPreset(customName) },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Delete preset",
                                                        tint = Color.Gray,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = if (isDarkTheme) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f))
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }

                                // Section 2: Audio Genre Presets (JetAudio inspired)
                                Text(
                                    text = "AUDIO GENRE PRESETS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) Color.White.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp, start = 4.dp)
                                )

                                viewModel.eqPresets.keys.forEach { preset ->
                                    val isSelected = preset == selectedPresetName
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) SoundStudioRed.copy(alpha = 0.12f) else Color.Transparent)
                                            .clickable {
                                                viewModel.selectPreset(preset)
                                                presetMenuExpanded = false
                                            }
                                            .padding(vertical = 10.dp, horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = preset,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) SoundStudioRed else if (isDarkTheme) Color.White else Color.Black
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = SoundStudioRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = if (isDarkTheme) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f))
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { presetMenuExpanded = false },
                                colors = ButtonDefaults.buttonColors(containerColor = SoundStudioRed, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Close", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // Save Custom Preset Modal Dialog
    if (showSavePresetDialog) {
        val dialogEqGains by viewModel.eqGains.collectAsState()
        Dialog(onDismissRequest = { showSavePresetDialog = false }) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = if (isDarkTheme) Color(0xFF1E1E22) else Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Save Custom Preset",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) Color.White else Color.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Save your 10-band equalizer configuration for any audio genre",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        placeholder = { Text("Preset Name (e.g. My Acoustic Bass)", fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SoundStudioRed,
                            unfocusedBorderColor = Color.Gray.copy(alpha = 0.4f),
                            focusedTextColor = if (isDarkTheme) Color.White else Color.Black,
                            unfocusedTextColor = if (isDarkTheme) Color.White else Color.Black
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Preview of the 10 bands gains
                    Text(
                        text = "10 Bands: " + JET_AUDIO_PARAMETRIC_BANDS.mapIndexed { idx, b ->
                            "${b.frequencyLabel}:${if (dialogEqGains[idx] > 0) "+" else ""}${dialogEqGains[idx].roundToInt()}dB"
                        }.joinToString("  "),
                        fontSize = 10.sp,
                        color = Color.Gray,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showSavePresetDialog = false }) {
                            Text("Cancel", color = Color.Gray)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val trimmed = presetNameInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    viewModel.saveCustomPreset(trimmed, dialogEqGains)
                                    showSavePresetDialog = false
                                    presetNameInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SoundStudioRed),
                            shape = RoundedCornerShape(10.dp),
                            enabled = presetNameInput.trim().isNotEmpty()
                        ) {
                            Text("Save Preset", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryOneEqualizerCard(
    viewModel: SoundStudioViewModel,
    isDarkTheme: Boolean,
    eqExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenPresetMenu: () -> Unit,
    onOpenSavePreset: () -> Unit
) {
    val isEqEnabled by viewModel.isEqEnabled.collectAsState()
    val eqGains by viewModel.eqGains.collectAsState()
    val selectedPresetName by viewModel.selectedPresetName.collectAsState()
    val preampGain by viewModel.preampGain.collectAsState()
    val qFactor by viewModel.qFactor.collectAsState()

    var activeCurveBand by remember { mutableStateOf<Int?>(null) }
    var isUserDraggingEq by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val isEqActive by remember(isEqEnabled, eqGains, selectedPresetName, preampGain) {
        derivedStateOf {
            isEqEnabled && (eqGains.any { it != 0f } || selectedPresetName != "Normal (Flat)" || preampGain != 0f)
        }
    }

    // Animatable per band: zero-latency snap during live finger drag, graceful spring wave on preset switch / reset
    val animGains = remember { Array(10) { Animatable(0f) } }
    LaunchedEffect(eqGains, isUserDraggingEq, isEqEnabled) {
        for (i in 0 until 10) {
            val target = if (isEqEnabled) eqGains[i] else 0f
            val cur = animGains[i].value
            if (isUserDraggingEq || abs(cur - target) < 1.5f) {
                animGains[i].snapTo(target)
            } else {
                launch {
                    animGains[i].animateTo(
                        targetValue = target,
                        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
            }
        }
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isDarkTheme) SoundStudioDarkCard else SoundStudioLightCard
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(HeaderGradientStart, HeaderGradientEnd)))
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Parametric Equalizer",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("10-Band Parametric Equalizer", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            SoundStudioStatusBadge(isActive = isEqActive)
                        }
                        Text("JetAudio Style • 10 Independent Bands (60Hz – 13kHz)", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PremiumCompactSwitch(
                        checked = isEqEnabled,
                        onCheckedChange = {
                            viewModel.isEqEnabled.value = it
                            viewModel.applySoundStudioSettings()
                        },
                        activeTrackColor = SoundStudioRed,
                        inactiveTrackColor = Color.White.copy(alpha = 0.12f),
                        width = 26.dp,
                        height = 14.dp,
                        thumbSize = 10.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (eqExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            AnimatedVisibility(visible = eqExpanded) {
                Column {
                    // Preset Selector Pill, Save Preset, and Reset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(SoundStudioRed.copy(alpha = 0.15f))
                                .border(1.dp, SoundStudioRed.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                                .clickable(onClick = onOpenPresetMenu)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Preset: $selectedPresetName",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SoundStudioRed
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.KeyboardArrowDown, null, tint = SoundStudioRed, modifier = Modifier.size(16.dp))
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = onOpenSavePreset,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Bookmark, null, tint = SoundStudioRed, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SoundStudioRed)
                            }

                            TextButton(
                                onClick = { viewModel.resetEqualizer() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Refresh, null, tint = Color.Gray, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("0dB", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }

                    // Interactive Visual Frequency Curve Preview: Zero-Slop Continuous Drag + Pre-allocated Canvas Objects
                    val sidePaddingDp = 16.dp
                    val verticalPaddingDp = 18.dp
                    val sidePaddingPx = with(density) { sidePaddingDp.toPx() }
                    val verticalPaddingPx = with(density) { verticalPaddingDp.toPx() }

                    val splinePath = remember { Path() }
                    val fillPath = remember { Path() }
                    val ptsX = remember { FloatArray(10) }
                    val ptsY = remember { FloatArray(10) }
                    val activeGradientBrush = remember(verticalPaddingPx) {
                        Brush.verticalGradient(
                            colors = listOf(SoundStudioRed.copy(alpha = 0.35f), Color.Transparent),
                            startY = verticalPaddingPx,
                            endY = 360f
                        )
                    }
                    val inactiveGradientBrush = remember(verticalPaddingPx) {
                        Brush.verticalGradient(
                            colors = listOf(Color.Gray.copy(alpha = 0.08f), Color.Transparent),
                            startY = verticalPaddingPx,
                            endY = 360f
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .padding(horizontal = 14.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDarkTheme) Color(0xFF0D0D0E) else Color(0xFFEBEBEF))
                            .border(1.dp, if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                            .pointerInput(isEqEnabled) {
                                if (!isEqEnabled) return@pointerInput
                                var lastTapMs = 0L
                                var lastTapBand = -1
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()

                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    val usableWidth = (w - sidePaddingPx * 2).coerceAtLeast(1f)
                                    val usableHeight = (h - verticalPaddingPx * 2).coerceAtLeast(1f)
                                    val relX = (down.position.x - sidePaddingPx).coerceIn(0f, usableWidth)
                                    val bandIdx = (relX / (usableWidth / 9f)).roundToInt().coerceIn(0, 9)

                                    val now = System.currentTimeMillis()
                                    val isDoubleTap = bandIdx == lastTapBand && (now - lastTapMs) < viewConfiguration.doubleTapTimeoutMillis
                                    lastTapMs = if (isDoubleTap) 0L else now
                                    lastTapBand = bandIdx

                                    activeCurveBand = bandIdx
                                    if (isDoubleTap) {
                                        try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Exception) {}
                                        viewModel.setEqBandGain(bandIdx, 0f, persist = true)
                                        do {
                                            val ev = awaitPointerEvent()
                                            ev.changes.forEach { it.consume() }
                                        } while (ev.changes.any { it.pressed })
                                        return@awaitEachGesture
                                    }

                                    isUserDraggingEq = true
                                    try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}

                                    fun gainForY(y: Float): Float {
                                        val relY = (y - verticalPaddingPx).coerceIn(0f, usableHeight)
                                        val frac = 1f - (relY / usableHeight)
                                        val raw = (-12f + frac * 24f).coerceIn(-12f, 12f)
                                        return if (abs(raw) < 0.28f) 0f else raw
                                    }

                                    var prevGain = gainForY(down.position.y)
                                    viewModel.setEqBandGain(bandIdx, prevGain, persist = false)

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        change.consume()
                                        val nextGain = gainForY(change.position.y)
                                        if (abs(nextGain - prevGain) >= 0.02f || (nextGain == 0f && prevGain != 0f)) {
                                            if ((prevGain != 0f && nextGain == 0f) || prevGain.roundToInt() != nextGain.roundToInt()) {
                                                try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
                                            }
                                            prevGain = nextGain
                                            viewModel.setEqBandGain(bandIdx, nextGain, persist = false)
                                        }
                                    }

                                    isUserDraggingEq = false
                                    viewModel.commitPendingSettings()
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = drawContext.size.width
                            val h = drawContext.size.height
                            val usableW = (w - sidePaddingPx * 2).coerceAtLeast(1f)
                            val usableH = (h - verticalPaddingPx * 2).coerceAtLeast(1f)
                            val centerY = verticalPaddingPx + usableH * 0.5f

                            val gridColor = if (isDarkTheme) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f)
                            val centerLineColor = if (isDarkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.15f)

                            // Grid horizontal lines (+12dB, 0dB, -12dB)
                            drawLine(gridColor, Offset(sidePaddingPx, verticalPaddingPx), Offset(w - sidePaddingPx, verticalPaddingPx), 1f)
                            drawLine(centerLineColor, Offset(sidePaddingPx, centerY), Offset(w - sidePaddingPx, centerY), 1.5f)
                            drawLine(gridColor, Offset(sidePaddingPx, verticalPaddingPx + usableH), Offset(w - sidePaddingPx, verticalPaddingPx + usableH), 1f)

                            // 10 Frequency Node Points & vertical guides (zero allocation loops)
                            val stepW = usableW / 9f
                            for (i in 0 until 10) {
                                val x = sidePaddingPx + stepW * i
                                val gain = if (isEqEnabled) animGains[i].value else 0f
                                val fraction = ((gain + 12f) / 24f).coerceIn(0f, 1f)
                                val y = verticalPaddingPx + usableH * (1f - fraction)
                                ptsX[i] = x
                                ptsY[i] = y

                                val isGuideActive = activeCurveBand == i && isEqEnabled
                                drawLine(
                                    color = if (isGuideActive) SoundStudioRed.copy(alpha = 0.35f) else gridColor,
                                    start = Offset(x, verticalPaddingPx),
                                    end = Offset(x, verticalPaddingPx + usableH),
                                    strokeWidth = if (isGuideActive) 1.5f else 1f
                                )
                            }

                            // Reuse Path instances across frames
                            splinePath.reset()
                            fillPath.reset()
                            splinePath.moveTo(ptsX[0], ptsY[0])
                            fillPath.moveTo(ptsX[0], verticalPaddingPx + usableH)
                            fillPath.lineTo(ptsX[0], ptsY[0])

                            for (i in 0 until 9) {
                                val p0x = if (i > 0) ptsX[i - 1] else ptsX[i]
                                val p0y = if (i > 0) ptsY[i - 1] else ptsY[i]
                                val p1x = ptsX[i]
                                val p1y = ptsY[i]
                                val p2x = ptsX[i + 1]
                                val p2y = ptsY[i + 1]
                                val p3x = if (i + 2 < 10) ptsX[i + 2] else p2x
                                val p3y = if (i + 2 < 10) ptsY[i + 2] else p2y

                                val cp1X = p1x + (p2x - p0x) / 6f
                                val cp1Y = p1y + (p2y - p0y) / 6f
                                val cp2X = p2x - (p3x - p1x) / 6f
                                val cp2Y = p2y - (p3y - p1y) / 6f

                                splinePath.cubicTo(cp1X, cp1Y, cp2X, cp2Y, p2x, p2y)
                                fillPath.cubicTo(cp1X, cp1Y, cp2X, cp2Y, p2x, p2y)
                            }
                            fillPath.lineTo(ptsX[9], verticalPaddingPx + usableH)
                            fillPath.close()

                            drawPath(
                                path = fillPath,
                                brush = if (isEqEnabled) activeGradientBrush else inactiveGradientBrush
                            )

                            drawPath(
                                path = splinePath,
                                color = if (isEqEnabled) SoundStudioRed else Color.Gray,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Draw Nodes with active halo
                            val rOuterHalo = 11.dp.toPx()
                            val rInnerHalo = 7.dp.toPx()
                            val rActiveNode = 5.dp.toPx()
                            val rIdleNode = 3.5.dp.toPx()
                            val rActiveCore = 2.2.dp.toPx()
                            val rIdleCore = 1.8.dp.toPx()

                            for (i in 0 until 10) {
                                val pt = Offset(ptsX[i], ptsY[i])
                                val isActive = activeCurveBand == i && isEqEnabled
                                if (isActive) {
                                    drawCircle(
                                        color = SoundStudioRed.copy(alpha = 0.25f),
                                        radius = rOuterHalo,
                                        center = pt
                                    )
                                    drawCircle(
                                        color = SoundStudioRed.copy(alpha = 0.5f),
                                        radius = rInnerHalo,
                                        center = pt
                                    )
                                }
                                drawCircle(
                                    color = if (isEqEnabled) SoundStudioRed else Color.Gray,
                                    radius = if (isActive) rActiveNode else rIdleNode,
                                    center = pt
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = if (isActive) rActiveCore else rIdleCore,
                                    center = pt
                                )
                            }
                        }

                        // HUD info overlay in Preview Window
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopStart)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val activeBandIdx = activeCurveBand
                            if (activeBandIdx != null && isEqEnabled) {
                                val b = JET_AUDIO_PARAMETRIC_BANDS[activeBandIdx]
                                val g = eqGains[activeBandIdx]
                                val gRounded = g.roundToInt()
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(SoundStudioRed.copy(alpha = 0.2f))
                                        .border(1.dp, SoundStudioRed.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${b.frequencyLabel} (${b.shortRangeTag}) • ${if (gRounded > 0) "+" else ""}${gRounded} dB",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SoundStudioRed
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isEqEnabled) "Drag nodes to adjust EQ live • Double-tap to reset" else "Equalizer Disabled",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkTheme) Color.White.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.4f)
                                )
                            }

                            Text(
                                text = "±12dB",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDarkTheme) Color.White.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.3f)
                            )
                        }

                        // Frequency markers at bottom of preview curve
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(start = sidePaddingDp - 6.dp, end = sidePaddingDp - 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            JET_AUDIO_PARAMETRIC_BANDS.forEach { band ->
                                val isActive = activeCurveBand == band.index && isEqEnabled
                                Text(
                                    text = band.frequencyLabel.replace("Hz", ""),
                                    fontSize = 8.sp,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isActive) SoundStudioRed else (if (isDarkTheme) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.35f))
                                )
                            }
                        }
                    }

                    // Acoustic Registers Header Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val registers = listOf("SUB BASS", "LOW MIDS", "MIDS", "MID HIGHS", "HIGHS")
                        registers.forEach { reg ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isDarkTheme) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = reg,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SoundStudioRed.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }

                    // 10 Vertical Faders Rack (JetAudio 10-Band Parametric Equalizer)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(235.dp)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        JET_AUDIO_PARAMETRIC_BANDS.forEach { band ->
                            val i = band.index
                            val gain = eqGains[i]
                            val roundedGain = gain.roundToInt()
                            val isBandActive = activeCurveBand == i && isEqEnabled
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 1.dp)
                            ) {
                                // Register Tag (SUB, LOW, MID, etc.)
                                Text(
                                    text = band.shortRangeTag,
                                    fontSize = 8.sp,
                                    fontWeight = if (isBandActive) FontWeight.ExtraBold else FontWeight.Bold,
                                    color = if (isEqEnabled) {
                                        if (isBandActive) SoundStudioRed else SoundStudioRed.copy(alpha = 0.75f)
                                    } else Color.Gray.copy(alpha = 0.5f)
                                )

                                // dB readout (Tap to reset this band to 0dB!)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isBandActive) SoundStudioRed.copy(alpha = 0.15f) else Color.Transparent)
                                        .clickable(enabled = isEqEnabled) {
                                            activeCurveBand = i
                                            viewModel.setEqBandGain(i, 0f, persist = true)
                                        }
                                        .padding(horizontal = 2.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = if (isEqEnabled) "${if (roundedGain > 0) "+" else ""}${roundedGain}dB" else "0dB",
                                        fontSize = 10.sp,
                                        fontWeight = if (roundedGain != 0 && isEqEnabled) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isEqEnabled) {
                                            if (roundedGain != 0) SoundStudioRed else (if (isDarkTheme) Color.White.copy(alpha = 0.75f) else Color.Black.copy(alpha = 0.75f))
                                        } else Color.Gray
                                    )
                                }

                                // Vertical Fader with Zero-Slop Drag & Double Tap to 0dB
                                SoundStudioVerticalFader(
                                    value = gain,
                                    onValueChange = {
                                        activeCurveBand = i
                                        viewModel.setEqBandGain(i, it, persist = false)
                                    },
                                    valueRange = -12f..12f,
                                    enabled = isEqEnabled,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    onDragStateChange = { dragging -> isUserDraggingEq = dragging },
                                    onValueChangeFinished = { viewModel.commitPendingSettings() }
                                )
                            }
                        }
                    }

                    // JetAudio Preamp & Filter Bandwidth (Q-Factor) Sliders
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        SoundStudioSlider(
                            label = "Preamp Gain",
                            value = preampGain,
                            onValueChange = {
                                viewModel.preampGain.value = it
                                viewModel.applyLiveEqSettings(saveToPrefs = false)
                            },
                            valueRange = -12f..12f,
                            displayFormatter = { "${if (it.roundToInt() > 0) "+" else ""}${it.roundToInt()} dB" },
                            enabled = isEqEnabled,
                            onValueChangeFinished = { viewModel.commitPendingSettings() }
                        )

                        SoundStudioSlider(
                            label = "Filter Bandwidth / Q-Factor",
                            value = qFactor,
                            onValueChange = {
                                viewModel.qFactor.value = it
                                viewModel.applyLiveEqSettings(saveToPrefs = false)
                            },
                            valueRange = 0.6f..2.4f,
                            displayFormatter = { String.format(java.util.Locale.US, "%.1fx (%s)", it, if (it < 1.0f) "Wide" else if (it > 1.3f) "Sharp" else "Standard") },
                            enabled = isEqEnabled,
                            onValueChangeFinished = { viewModel.commitPendingSettings() }
                        )
                    }
                }
            }
        }
    }
}
