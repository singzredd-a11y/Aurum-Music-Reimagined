package com.example.data.model

import androidx.compose.runtime.Immutable
import com.example.ui.theme.ColorAppearanceSettings

@Immutable
data class UserSettings(
    val themeMode: String = "dark",
    val hapticsEnabled: Boolean = true,
    val dynamicColor: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqBands: List<Int> = listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
    val preset: String = "Flat",
    val preampDb: Int = 0,
    val crossfadeSec: Int = 0,
    val gapless: Boolean = true,
    val normalizeLoudness: Boolean = false,
    val batterySaver: Boolean = false,
    val reducedMotion: Boolean = false,
    val onboarded: Boolean = false,
    val autoScanDevice: Boolean = true,
    val deviceFolder: String = "",
    val playerTheme: String = "aurum",
    val speedRate: Float = 1.0f,
    val pitchRatio: Float = 1.0f,
    val pitchCorrection: Boolean = false,
    val dolbyAtmosEnabled: Boolean = false,
    val playbackMode: String = "Normal", // "Normal", "Repeat All", "Repeat One", "Shuffle"
    val showSongInfo: Boolean = false,
    val showVolumeSlider: Boolean = true,
    val fontFace: String = "manrope", // "manrope", "dmsans", "sfpro", "poppins", "helvetica", "plusjakartasans", "nunito", "montserrat"
    val liquidGlassEnabled: Boolean = true,
    val appBackgroundStyle: String = "deep_red", // "deep_red", "deep_blue", "deep_green", "deep_pink", "charcoal", "deep_brown"
    val colorAppearance: ColorAppearanceSettings = ColorAppearanceSettings(),
    val sortKey: String = "added", // "added", "modified", "name", "duration"
    val sortAsc: Boolean = false,
    val defaultTab: Int = 0, // 0=Home, 1=Library, 2=Settings, 3=Search
    val keepScreenOnLyrics: Boolean = false,
    val pauseOnZeroVolume: Boolean = false,
    val audioFadeMs: Int = 0, // 0=Off, range 0..5000 ms
    val lockscreenOverlay: Boolean = false,
    val profilePicturePath: String? = null
)
