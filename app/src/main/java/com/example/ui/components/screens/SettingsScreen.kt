package com.example.ui.components.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.GraphicEq
import com.example.ui.theme.AppBackgroundStyle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.ui.components.ColorAppearanceStudioPanel
import com.example.ui.components.PremiumCompactSwitch
import com.example.ui.theme.DMSansFontFamily
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.SFProFontFamily
import com.example.ui.theme.getAppFontFamily
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.provider.Settings
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.example.ui.MusicViewModel
import com.example.ui.components.CapsuleSlider
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.SmoothTabStaggerEntrance
import com.example.ui.components.formatFileSize
import com.example.util.StorageAccessHelper
import java.util.Locale
import kotlin.math.roundToInt

enum class SettingsCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    APPEARANCE(
        id = "appearance",
        title = "Appearance & Theming",
        subtitle = "Theme mode, font face, colors & background style",
        icon = Icons.Rounded.Palette,
        accentColor = Color(0xFFE11D48)
    ),
    NOW_PLAYING(
        id = "now_playing",
        title = "Now Playing & Controls",
        subtitle = "Player styles, song info, volume slider & lyrics",
        icon = Icons.Rounded.MusicNote,
        accentColor = Color(0xFF06B6D4)
    ),
    SOUND_STUDIO(
        id = "sound_studio",
        title = "Sound & Equalizer",
        subtitle = "6-band equalizer, presets, preamp, speed & pitch",
        icon = Icons.Rounded.GraphicEq,
        accentColor = Color(0xFF8B5CF6)
    ),
    PLAYBACK_ENGINE(
        id = "playback_engine",
        title = "Playback Engine",
        subtitle = "Fade transitions, pause on zero volume & crossfade",
        icon = Icons.Rounded.Speed,
        accentColor = Color(0xFF10B981)
    ),
    MUSIC_LIBRARY(
        id = "music_library",
        title = "Music Library",
        subtitle = "Scan local storage & device audio files",
        icon = Icons.Rounded.LibraryMusic,
        accentColor = Color(0xFFF59E0B)
    ),
    WIDGETS(
        id = "widgets",
        title = "Home Screen Widgets",
        subtitle = "Small, medium & large interactive home widgets",
        icon = Icons.Rounded.Widgets,
        accentColor = Color(0xFF3B82F6)
    ),
    ABOUT(
        id = "about",
        title = "About Parky Player",
        subtitle = "App version, developer & offline player specs",
        icon = Icons.Rounded.Info,
        accentColor = Color(0xFFA855F7)
    )
}

data class PlayerStyleOption(
    val id: String,
    val name: String,
    val desc: String,
    val accent: Color
)

private val PLAYER_STYLES = listOf(
    PlayerStyleOption("aurum", "Material Default", "Liquid glass player & Material You", Color(0xFFDC2626)),
    PlayerStyleOption("eclipse", "Eclipse Neumorphic", "Dark stadium capsule & glowing golden orb", Color(0xFFFFB300)),
    PlayerStyleOption("vinyl", "Vinyl Player", "Spinning record disc & warm plinth", Color(0xFFD97706)),
    PlayerStyleOption("immersive", "Liquid Droplet", "Morphing water droplet & ambient particles", Color(0xFF2563EB)),
    PlayerStyleOption("aurora", "Glass Aurora", "Floating blurred aurora color glow", Color(0xFF7C3AED)),
    PlayerStyleOption("minimal", "Minimal Pure", "Clean typography & subtle hairline", Color(0xFF059669)),
    PlayerStyleOption("cassette", "Retro Cassette", "Retro cassette tape & spinning reels", Color(0xFFD97706)),
    PlayerStyleOption("fluid", "Fluid Wave", "Fluid audio wave seeker & floating light", Color(0xFF06B6D4))
)

private val EQ_PRESETS = listOf("Flat", "Bass Boost", "Vocal", "Acoustic", "Electronic", "Late Night", "Hi_Fi")

@Composable
private fun SettingsCategoryBar(
    category: SettingsCategory,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chevronRotation_${category.id}"
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
            }
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = 0.8.dp,
            color = if (isExpanded) {
                category.accentColor.copy(alpha = 0.30f)
            } else {
                Color.White.copy(alpha = 0.07f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("category_bar_${category.id}")
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Clickable Category Bar Header (Capsule Row)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onToggle() }
                    .padding(horizontal = 12.dp, vertical = 13.dp)
                    .testTag("category_bar_header_${category.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Capsule shape icon badge
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isExpanded) category.accentColor.copy(alpha = 0.22f)
                                else category.accentColor.copy(alpha = 0.12f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isExpanded) category.accentColor.copy(alpha = 0.45f) else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = null,
                            tint = category.accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = category.title,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = category.subtitle,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Rotating chevron pill indicator
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isExpanded) category.accentColor.copy(alpha = 0.18f)
                            else Color.White.copy(alpha = 0.06f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse ${category.title}" else "Expand ${category.title}",
                        tint = if (isExpanded) category.accentColor else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(rotation)
                    )
                }
            }

            // Expandable Content with smooth Spring animation
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.07f),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        content()

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(category.accentColor.copy(alpha = 0.08f))
                                .clickable { onToggle() }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = category.accentColor,
                                modifier = Modifier
                                    .size(16.dp)
                                    .rotate(180f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Collapse ${category.title}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = category.accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    viewModel: MusicViewModel,
    modifier: Modifier = Modifier,
    tabVisitKey: Any? = null
) {
    val settings by viewModel.settings.collectAsState()
    val tracks by viewModel.tracks.collectAsState()
    val settingsBarsExpanded by viewModel.settingsBarsExpanded.collectAsState()
    val sleepTimerRemainingSec by viewModel.sleepTimerRemainingSec.collectAsState()
    val sleepTimerEndOfTrack by viewModel.sleepTimerEndOfTrack.collectAsState()
    var showSleepTimerDialog by remember { mutableStateOf(false) }

    val expandedCategories = remember { mutableStateMapOf<String, Boolean>() }
    val allExpanded = SettingsCategory.entries.all { expandedCategories[it.id] == true }

    // Synchronize external collapse requests (e.g. system Back press) into expandedCategories
    LaunchedEffect(settingsBarsExpanded) {
        if (!settingsBarsExpanded && expandedCategories.values.any { it }) {
            expandedCategories.clear()
        }
    }

    // Synchronize local expanded changes to ViewModel to automatically hide/reappear bottom nav capsule
    val hasAnyExpanded = SettingsCategory.entries.any { expandedCategories[it.id] == true }
    LaunchedEffect(hasAnyExpanded) {
        if (viewModel.settingsBarsExpanded.value != hasAnyExpanded) {
            viewModel.setSettingsBarsExpanded(hasAnyExpanded)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 10.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Header with Title & Expand/Collapse All Capsule Pill
        SmoothTabStaggerEntrance(index = 0, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "PREFERENCES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.60f),
                        letterSpacing = 1.6.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Settings",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Preferences & audio engine",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f)
                    )
                }

                // Expand / Collapse All minimal pill button
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                        .clickable {
                            val targetState = !allExpanded
                            SettingsCategory.entries.forEach { cat ->
                                expandedCategories[cat.id] = targetState
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (allExpanded) "Collapse All" else "Expand All",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (allExpanded) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 1. Category: Appearance & Theming
        SmoothTabStaggerEntrance(index = 1, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
        SettingsCategoryBar(
            category = SettingsCategory.APPEARANCE,
            isExpanded = expandedCategories[SettingsCategory.APPEARANCE.id] == true,
            onToggle = {
                expandedCategories[SettingsCategory.APPEARANCE.id] =
                    !(expandedCategories[SettingsCategory.APPEARANCE.id] ?: false)
            }
        ) {
            SectionHeader("THEME & ACCENTS")

            Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                Text("Theme Mode", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("dark" to "Dark", "light" to "Light", "system" to "System").forEach { (mode, label) ->
                        val active = settings.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                .clickable {
                                    viewModel.updateSettings { it.copy(themeMode = mode) }
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Dynamic Color (Material You)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Extract colors from Android system wallpaper", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    PremiumCompactSwitch(
                        checked = settings.dynamicColor,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(dynamicColor = checked) }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Liquid Glass Material",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (settings.liquidGlassEnabled) {
                                "Translucent refractive glass on floating bars & menus"
                            } else {
                                "Off \u2022 Using solid Material You color backgrounds"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PremiumCompactSwitch(
                        checked = settings.liquidGlassEnabled,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(liquidGlassEnabled = checked) }
                        },
                        modifier = Modifier.testTag("settings_liquid_glass_switch")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(16.dp))

                // Font Face Selection
                Text("App Font Face", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(2.dp))
                Text("Choose typography style across the player UI", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))

                val fontOptions = listOf(
                    "manrope" to ("Manrope" to "Default"),
                    "dmsans" to ("DM Sans" to null),
                    "sfpro" to ("SF Pro" to null),
                    "poppins" to ("Poppins" to null),
                    "helvetica" to ("Helvetica" to "New"),
                    "plusjakartasans" to ("Plus Jakarta Sans" to "New"),
                    "nunito" to ("Nunito" to "New"),
                    "montserrat" to ("Montserrat" to "New")
                )

                fontOptions.chunked(2).forEachIndexed { rowIndex, rowItems ->
                    if (rowIndex > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (fontKey, fontInfo) ->
                            val (name, tag) = fontInfo
                            val active = settings.fontFace == fontKey
                            val fontFam = getAppFontFamily(fontKey)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface)
                                    .border(
                                        width = if (active) 1.8.dp else 1.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .testTag("settings_font_$fontKey")
                                    .clickable {
                                        viewModel.updateSettings { it.copy(fontFace = fontKey) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = name,
                                            fontFamily = fontFam,
                                            fontSize = if (name.length > 12) 12.sp else 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) MaterialTheme.colorScheme.primary else Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (tag != null) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.12f))
                                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = tag,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (active) Color.Black else Color.White.copy(alpha = 0.7f)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Aa 123 \u2022 SemiBold",
                                        fontFamily = fontFam,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.5f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(18.dp))

                // Section: App Background Style (Deep Red, Deep Blue, Deep Green, Deep Pink)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "App Background Style",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    "Select an immersive dark background atmosphere. Deep Red is the default style.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                // 2x2 Grid of Preview Matching Color Thumbnails
                val backgroundStyles = AppBackgroundStyle.entries
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val rows = backgroundStyles.chunked(2)
                    rows.forEach { rowStyles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowStyles.forEach { style ->
                                val isSelected = settings.appBackgroundStyle.equals(style.id, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(style.backgroundColor)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) style.accentColor else Color.White.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable {
                                            viewModel.updateSettings { it.copy(appBackgroundStyle = style.id) }
                                        }
                                        .testTag("background_style_${style.id}")
                                ) {
                                    Column {
                                        // Color Preview Header Thumbnail with gradient and mini player mockup
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(68.dp)
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = style.gradient
                                                    )
                                                )
                                                .padding(8.dp)
                                        ) {
                                            // Mini player mockup inside preview thumbnail
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .align(Alignment.Center)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.Black.copy(alpha = 0.35f))
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(style.accentColor.copy(alpha = 0.4f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MusicNote,
                                                        contentDescription = null,
                                                        tint = style.accentColor,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(0.7f)
                                                            .height(4.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(Color.White.copy(alpha = 0.8f))
                                                    )
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(0.4f)
                                                            .height(3.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(style.accentColor.copy(alpha = 0.7f))
                                                    )
                                                }
                                            }

                                            // Selection badge on top right of thumbnail
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(style.accentColor),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = Color.Black,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Info Footer
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(style.surfaceVariantColor.copy(alpha = 0.85f))
                                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = style.displayName,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) style.accentColor else Color.White
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(style.accentColor)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = style.subtitle,
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                                color = Color.White.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Section: Material You Color Appearance Studio
        SectionHeader("COLOR APPEARANCE STUDIO")

        ColorAppearanceStudioPanel(
            viewModel = viewModel,
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(vertical = 4.dp))
        Spacer(modifier = Modifier.height(10.dp))

        // Section: Default Launch Tab
        SectionHeader("DEFAULT LAUNCH TAB")

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                Text("Select Default Tab", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(modifier = Modifier.height(2.dp))
                Text("Choose which screen opens by default when starting the app", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to ("Home" to Icons.Rounded.Home),
                        1 to ("Library" to Icons.Rounded.LibraryMusic),
                        2 to ("Settings" to Icons.Rounded.Settings),
                        3 to ("Search" to Icons.Rounded.Search)
                    ).forEach { (tabIndex, tabInfo) ->
                        val (tabName, tabIcon) = tabInfo
                        val isSelected = settings.defaultTab == tabIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    viewModel.updateSettings { it.copy(defaultTab = tabIndex) }
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tabIcon,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = tabName,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Category: Now Playing & Controls
        SmoothTabStaggerEntrance(index = 2, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
        SettingsCategoryBar(
            category = SettingsCategory.NOW_PLAYING,
            isExpanded = expandedCategories[SettingsCategory.NOW_PLAYING.id] == true,
            onToggle = {
                expandedCategories[SettingsCategory.NOW_PLAYING.id] =
                    !(expandedCategories[SettingsCategory.NOW_PLAYING.id] ?: false)
            }
        ) {
            SectionHeader("NOW PLAYING STYLE")

        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(PLAYER_STYLES) { style ->
                val active = settings.playerTheme == style.id
                Box(
                    modifier = Modifier
                        .width(170.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .border(
                            width = if (active) 2.dp else 1.dp,
                            color = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable {
                            viewModel.updateSettings { it.copy(playerTheme = style.id) }
                        }
                        .padding(10.dp)
                ) {
                    Column {
                        PlayerStylePreviewThumbnail(styleId = style.id, accent = style.accent)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(style.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(style.desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Section: Now Playing Display & Controls
        SectionHeader("NOW PLAYING CONTROLS")

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                // Song Info toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Display Song Info",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Show audio format, codec badge & tech specs on player",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    PremiumCompactSwitch(
                        checked = settings.showSongInfo,
                        onCheckedChange = { en ->
                            viewModel.updateSettings { it.copy(showSongInfo = en) }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(14.dp))

                // Volume Slider toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Display Volume Slider",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Show hardware-synced volume slider on player screen",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    PremiumCompactSwitch(
                        checked = settings.showVolumeSlider,
                        onCheckedChange = { en ->
                            viewModel.updateSettings { it.copy(showVolumeSlider = en) }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(14.dp))

                // Keep Screen On for Lyrics toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Keep Screen On for Lyrics",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Prevent the display from sleeping while viewing song lyrics",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    PremiumCompactSwitch(
                        checked = settings.keepScreenOnLyrics,
                        onCheckedChange = { en ->
                            viewModel.updateSettings { it.copy(keepScreenOnLyrics = en) }
                        }
                    )
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(vertical = 4.dp))
        Spacer(modifier = Modifier.height(10.dp))

        // Lockscreen Controls within Now Playing Category
        SectionHeader("LOCKSCREEN CONTROLS")
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Lockscreen Overlay", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "Display full-screen playback controls, rounded square artwork, dynamic Material You colors, and blurred background when phone is locked",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PremiumCompactSwitch(
                        checked = settings.lockscreenOverlay,
                        onCheckedChange = { en ->
                            viewModel.updateSettings { it.copy(lockscreenOverlay = en) }
                        }
                    )
                }
            }
        }
    }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 3. Category: Sound & Equalizer
    SmoothTabStaggerEntrance(index = 3, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
    SettingsCategoryBar(
        category = SettingsCategory.SOUND_STUDIO,
        isExpanded = expandedCategories[SettingsCategory.SOUND_STUDIO.id] == true,
        onToggle = {
            expandedCategories[SettingsCategory.SOUND_STUDIO.id] =
                !(expandedCategories[SettingsCategory.SOUND_STUDIO.id] ?: false)
        }
    ) {
        SectionHeader("AUDIO EQUALIZER")

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)) {
                // Header: Title + Subtitle + Toggle Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "10-band parametric equalizer",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "JetAudio style parametric EQ (60Hz – 13kHz)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    PremiumCompactSwitch(
                        checked = settings.eqEnabled,
                        onCheckedChange = { en ->
                            viewModel.updateSettings { it.copy(eqEnabled = en) }
                        },
                        width = 34.dp,
                        height = 18.dp,
                        thumbSize = 13.dp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Presets Pill Row (Flat, Bass Boost, Vocal, Acoustic, Electronic, Late Night, Hi_Fi)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EQ_PRESETS) { preset ->
                        val active = settings.preset == preset
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .clickable {
                                    val presetBands = getEqPresetBands(preset)
                                    viewModel.updateSettings {
                                        it.copy(preset = preset, eqBands = presetBands)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = preset,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 10 Vertical EQ Band Columns
                val bandLabels = listOf("60", "100", "240", "500", "1k", "1.8k", "3.4k", "5.7k", "9k", "13k")
                val bands = settings.eqBands.let { list ->
                    if (list.size >= 10) list else List(10) { i -> if (i < list.size) list[i] else 0 }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bandLabels.forEachIndexed { i, label ->
                        val gain = bands[i]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            // Top Gain Label (e.g. 0, +4, -2)
                            Text(
                                text = if (gain > 0) "+$gain" else "$gain",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (settings.eqEnabled) Color.White else Color.White.copy(alpha = 0.4f)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Vertical Slider
                            VerticalEqBandSlider(
                                value = gain,
                                onValueChange = { valDb ->
                                    viewModel.updateSettings { s ->
                                        val current = s.eqBands.toMutableList()
                                        while (current.size < 10) current.add(0)
                                        current[i] = valDb
                                        s.copy(eqBands = current, preset = "Custom")
                                    }
                                },
                                minVal = -12,
                                maxVal = 12,
                                enabled = settings.eqEnabled,
                                accentColor = MaterialTheme.colorScheme.primary
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Bottom Frequency Label (60, 100, 240, 500, 1k, 1.8k, 3.4k, 5.7k, 9k, 13k)
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Preamp Slider Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Preamp", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        text = "${settings.preampDb} dB",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                CapsuleSlider(
                    value = settings.preampDb.toFloat(),
                    onValueChange = { gain -> viewModel.updateSettings { it.copy(preampDb = gain.toInt()) } },
                    valueRange = 0f..12f,
                    enabled = settings.eqEnabled,
                    label = "${settings.preampDb} dB"
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { viewModel.openSoundStudio() },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open sound studio", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(vertical = 4.dp))
        Spacer(modifier = Modifier.height(10.dp))

        // Section: Speed & Pitch
        SectionHeader("SPEED & PITCH")

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp)) {
                // Header with Speedometer icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Speed & pitch",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Speed Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Speed", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        text = "${String.format(Locale.US, "%.2f", settings.speedRate)}x",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                CapsuleSlider(
                    value = settings.speedRate,
                    onValueChange = { sp -> viewModel.updateSettings { it.copy(speedRate = sp.coerceIn(0.50f, 2.00f)) } },
                    valueRange = 0.50f..2.00f,
                    label = "${String.format(Locale.US, "%.2f", settings.speedRate)}x"
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Pitch Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pitch", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        text = "${String.format(Locale.US, "%.2f", settings.pitchRatio)}x",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                CapsuleSlider(
                    value = settings.pitchRatio,
                    onValueChange = { pt -> viewModel.updateSettings { it.copy(pitchRatio = pt.coerceIn(0.50f, 2.00f)) } },
                    valueRange = 0.50f..2.00f,
                    label = "${String.format(Locale.US, "%.2f", settings.pitchRatio)}x"
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Pitch Correction
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Pitch correction", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Keeps the key stable and smooths artifacts while shifting speed or pitch.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    PremiumCompactSwitch(
                        checked = settings.pitchCorrection,
                        onCheckedChange = { corr -> viewModel.updateSettings { it.copy(pitchCorrection = corr) } }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Reset to 1.00x Pill Button
                Button(
                    onClick = {
                        viewModel.updateSettings { it.copy(speedRate = 1.00f, pitchRatio = 1.00f) }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.12f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset to 1.00x", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 4. Category: Playback Engine
    SmoothTabStaggerEntrance(index = 4, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
    SettingsCategoryBar(
        category = SettingsCategory.PLAYBACK_ENGINE,
        isExpanded = expandedCategories[SettingsCategory.PLAYBACK_ENGINE.id] == true,
        onToggle = {
            expandedCategories[SettingsCategory.PLAYBACK_ENGINE.id] =
                !(expandedCategories[SettingsCategory.PLAYBACK_ENGINE.id] ?: false)
        }
    ) {
        SectionHeader("PLAYBACK ENGINE")

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                // Pause on Zero Volume Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Pause on Zero Volume", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "Automatically pause playback when volume reaches 0 and resume when raised above 0",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PremiumCompactSwitch(
                        checked = settings.pauseOnZeroVolume,
                        onCheckedChange = { en -> viewModel.updateSettings { it.copy(pauseOnZeroVolume = en) } }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(14.dp))

                // Audio Fade Setting
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Audio Fade", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "Smoothly fade audio in/out when pausing and resuming playback",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (settings.audioFadeMs == 0) "Off (0 ms)" else "${settings.audioFadeMs} ms",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (settings.audioFadeMs > 0) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                CapsuleSlider(
                    value = settings.audioFadeMs.toFloat(),
                    onValueChange = { ms ->
                        viewModel.updateSettings { it.copy(audioFadeMs = (ms / 50).roundToInt() * 50) }
                    },
                    valueRange = 0f..3000f,
                    label = if (settings.audioFadeMs == 0) "Off" else "${settings.audioFadeMs} ms"
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Gapless Playback", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    PremiumCompactSwitch(
                        checked = settings.gapless,
                        onCheckedChange = { g -> viewModel.updateSettings { it.copy(gapless = g) } }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Loudness Normalization", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    PremiumCompactSwitch(
                        checked = settings.normalizeLoudness,
                        onCheckedChange = { n -> viewModel.updateSettings { it.copy(normalizeLoudness = n) } }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Crossfade Duration", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("${settings.crossfadeSec} sec", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                CapsuleSlider(
                    value = settings.crossfadeSec.toFloat(),
                    onValueChange = { sec -> viewModel.updateSettings { it.copy(crossfadeSec = sec.toInt()) } },
                    valueRange = 0f..12f,
                    label = "${settings.crossfadeSec} sec"
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(14.dp))

                // Sleep Timer Option (transferred from song popup menu)
                val isTimerActive = (sleepTimerRemainingSec != null && sleepTimerRemainingSec!! > 0) || sleepTimerEndOfTrack
                val timerBadgeText = when {
                    sleepTimerEndOfTrack -> "End"
                    sleepTimerRemainingSec != null && sleepTimerRemainingSec!! > 0 -> {
                        val sec = sleepTimerRemainingSec!!
                        String.format(Locale.US, "%d:%02d", sec / 60, sec % 60)
                    }
                    else -> "Off"
                }
                val timerSubtitle = when {
                    sleepTimerEndOfTrack -> "Pauses when current song ends"
                    sleepTimerRemainingSec != null && sleepTimerRemainingSec!! > 0 -> "Fading out smoothly when timer ends"
                    else -> "Automatically pause playback after a set duration"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showSleepTimerDialog = true }
                        .padding(vertical = 4.dp)
                        .testTag("settings_sleep_timer_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isTimerActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.08f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isTimerActive) Icons.Rounded.Bedtime else Icons.Rounded.Timer,
                                contentDescription = "Sleep Timer",
                                tint = if (isTimerActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Sleep Timer",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = timerSubtitle,
                                fontSize = 12.sp,
                                color = if (isTimerActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = timerBadgeText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTimerActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (isTimerActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            remainingSeconds = sleepTimerRemainingSec,
            endOfTrackEnabled = sleepTimerEndOfTrack,
            accentColor = MaterialTheme.colorScheme.primary,
            onSelectMinutes = { mins -> viewModel.startSleepTimer(mins) },
            onToggleEndOfTrack = { enabled -> viewModel.setSleepTimerEndOfTrack(enabled) },
            onCancel = { viewModel.cancelSleepTimer() },
            onDismiss = { showSleepTimerDialog = false }
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 5. Category: Music Library
    SmoothTabStaggerEntrance(index = 5, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
    SettingsCategoryBar(
        category = SettingsCategory.MUSIC_LIBRARY,
        isExpanded = expandedCategories[SettingsCategory.MUSIC_LIBRARY.id] == true,
        onToggle = {
            expandedCategories[SettingsCategory.MUSIC_LIBRARY.id] =
                !(expandedCategories[SettingsCategory.MUSIC_LIBRARY.id] ?: false)
        }
    ) {
        SectionHeader("DEVICE MUSIC")

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                val settingsContext = LocalContext.current
                var hasAllFilesAccess by remember {
                    mutableStateOf(StorageAccessHelper.hasAllFilesAccess(settingsContext))
                }
                DisposableEffect(settingsContext) {
                    val lifecycleOwner = settingsContext as? LifecycleOwner
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            hasAllFilesAccess = StorageAccessHelper.hasAllFilesAccess(settingsContext)
                        }
                    }
                    lifecycleOwner?.lifecycle?.addObserver(observer)
                    onDispose {
                        lifecycleOwner?.lifecycle?.removeObserver(observer)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Scan Device MediaStore", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Sync local storage & remove deleted tracks", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            viewModel.scanDeviceAudio { _ -> }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("settings_scan_storage_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("All Files Access", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (hasAllFilesAccess) Color(0xFF10B981).copy(alpha = 0.2f)
                                        else Color(0xFFF59E0B).copy(alpha = 0.2f)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (hasAllFilesAccess) "Granted" else "Not granted",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (hasAllFilesAccess) Color(0xFF34D399) else Color(0xFFFBBF24)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (hasAllFilesAccess) {
                                "Direct file editing & deletion active with zero prompts"
                            } else {
                                "Allow to edit ID3 tags & delete audio files without per-file prompts"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            try {
                                settingsContext.startActivity(
                                    StorageAccessHelper.buildAllFilesAccessIntent(settingsContext)
                                )
                            } catch (_: Exception) {
                                try {
                                    settingsContext.startActivity(Intent(Settings.ACTION_SETTINGS))
                                } catch (_: Exception) {}
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("settings_all_files_access_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (hasAllFilesAccess) "Manage" else "Allow")
                    }
                }
            }
        }
    }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 6. Category: Home Screen Widgets
    SmoothTabStaggerEntrance(index = 6, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
    SettingsCategoryBar(
        category = SettingsCategory.WIDGETS,
        isExpanded = expandedCategories[SettingsCategory.WIDGETS.id] == true,
        onToggle = {
            expandedCategories[SettingsCategory.WIDGETS.id] =
                !(expandedCategories[SettingsCategory.WIDGETS.id] ?: false)
        }
    ) {
        SectionHeader("HOME SCREEN WIDGETS")

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
                Text(
                    text = "Interactive Glass Widgets",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Add Parky Player widgets with transparent glass blur effects directly to your Android home screen via the system widget picker.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                // 3 Widget Styles preview rows (flat with subtle hairlines, no nested boxes)
                listOf(
                    Triple("Small Widget", "Capsule Shape \u2022 Artwork & Quick Controls", "2 \u00d7 1 / 3 \u00d7 1"),
                    Triple("Medium Widget", "Rounded Rectangle \u2022 Progress Bar, Shuffle & Repeat", "4 \u00d7 2"),
                    Triple("Large Widget", "Large Rounded Square \u2022 Big Artwork, Timestamp & Favorites", "4 \u00d7 3 / 4 \u00d7 4")
                ).forEachIndexed { idx, (wTitle, wDesc, wSize) ->
                    if (idx > 0) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(wTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(wDesc, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.20f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = wSize,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // 7. Category: About Parky Player
    SmoothTabStaggerEntrance(index = 7, triggerKey = tabVisitKey, reducedMotion = settings.reducedMotion) {
    SettingsCategoryBar(
        category = SettingsCategory.ABOUT,
        isExpanded = expandedCategories[SettingsCategory.ABOUT.id] == true,
        onToggle = {
            expandedCategories[SettingsCategory.ABOUT.id] =
                !(expandedCategories[SettingsCategory.ABOUT.id] ?: false)
        }
    ) {
        SectionHeader("ABOUT")

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Player Designed By Singz Parkey",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Version: 2.0",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("settings_about_version_text")
                        )
                    }
                }
            }
        }
    }
    }

        Spacer(modifier = Modifier.height(120.dp))
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White.copy(alpha = 0.62f),
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

private fun getEqPresetBands(preset: String): List<Int> {
    return when (preset) {
        "Bass Boost" -> listOf(6, 5, 3, 1, 0, 0, 1, 2, 2, 1)
        "Vocal" -> listOf(-2, -1, 1, 3, 5, 4, 2, 1, 0, -1)
        "Acoustic" -> listOf(4, 3, 2, 0, 1, 2, 3, 4, 3, 2)
        "Electronic" -> listOf(5, 4, 3, 0, 1, 2, 3, 4, 5, 5)
        "Late Night" -> listOf(-3, -2, -1, 1, 2, 3, 2, 1, -1, -2)
        "Hi_Fi" -> listOf(4, 3, 1, -1, 0, 1, 2, 3, 4, 4)
        else -> listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
    }
}

@Composable
fun VerticalEqBandSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    minVal: Int = -12,
    maxVal: Int = 12,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val totalRange = (maxVal - minVal).toFloat().coerceAtLeast(1f)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var lastSentVal by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (!isDragging) lastSentVal = value
    }

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.24f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "settingsEqThumbScale"
    )

    Box(
        modifier = modifier
            .width(42.dp)
            .height(130.dp)
            .pointerInput(enabled, minVal, maxVal) {
                if (!enabled) return@pointerInput
                var lastTapMs = 0L
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val now = System.currentTimeMillis()
                    val isDoubleTap = (now - lastTapMs) < viewConfiguration.doubleTapTimeoutMillis
                    lastTapMs = if (isDoubleTap) 0L else now

                    val h = size.height.toFloat().coerceAtLeast(1f)
                    fun fractionFor(y: Float): Float {
                        val raw = (1f - (y / h)).coerceIn(0f, 1f)
                        val db = minVal + raw * totalRange
                        return if (kotlin.math.abs(db) < 0.30f && minVal < 0 && maxVal > 0) {
                            (0f - minVal) / totalRange
                        } else raw
                    }

                    if (isDoubleTap) {
                        val zeroFrac = ((0f - minVal) / totalRange).coerceIn(0f, 1f)
                        dragFraction = zeroFrac
                        if (lastSentVal != 0) {
                            lastSentVal = 0
                            currentOnValueChange(0)
                        }
                        do {
                            val ev = awaitPointerEvent()
                            ev.changes.forEach { it.consume() }
                        } while (ev.changes.any { it.pressed })
                        dragFraction = null
                        return@awaitEachGesture
                    }

                    isDragging = true
                    val startFrac = fractionFor(down.position.y)
                    dragFraction = startFrac
                    val initVal = (minVal + startFrac * totalRange).roundToInt().coerceIn(minVal, maxVal)
                    if (initVal != lastSentVal) {
                        lastSentVal = initVal
                        currentOnValueChange(initVal)
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        val f = fractionFor(change.position.y)
                        dragFraction = f
                        val nextVal = (minVal + f * totalRange).roundToInt().coerceIn(minVal, maxVal)
                        if (nextVal != lastSentVal) {
                            lastSentVal = nextVal
                            currentOnValueChange(nextVal)
                        }
                    }
                    isDragging = false
                    dragFraction = null
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = drawContext.size.width / 2f
            val h = drawContext.size.height
            val trackW = 4.dp.toPx()
            val thumbRadius = 7.5.dp.toPx() * thumbScale

            val normalizedFraction = dragFraction ?: ((value - minVal).toFloat() / totalRange).coerceIn(0f, 1f)
            val thumbCenterY = (1f - normalizedFraction) * h

            // Inactive track
            drawLine(
                color = Color.White.copy(alpha = 0.15f),
                start = Offset(cx, 0f),
                end = Offset(cx, h),
                strokeWidth = trackW,
                cap = StrokeCap.Round
            )

            // Center 0 dB reference line
            val centerY = h * (maxVal.toFloat() / totalRange)
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(cx - 8.dp.toPx(), centerY),
                end = Offset(cx + 8.dp.toPx(), centerY),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Active track from center to thumb
            if (enabled) {
                drawLine(
                    color = accentColor,
                    start = Offset(cx, centerY),
                    end = Offset(cx, thumbCenterY),
                    strokeWidth = trackW,
                    cap = StrokeCap.Round
                )
                if (isDragging) {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.24f),
                        radius = thumbRadius * 1.75f,
                        center = Offset(cx, thumbCenterY)
                    )
                }
            }

            // Thumb
            drawCircle(
                color = if (enabled) accentColor else Color.Gray,
                radius = thumbRadius,
                center = Offset(cx, thumbCenterY)
            )
            drawCircle(
                color = Color.White,
                radius = thumbRadius * 0.42f,
                center = Offset(cx, thumbCenterY)
            )
        }
    }
}

@Composable
fun PlayerStylePreviewThumbnail(styleId: String, accent: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(116.dp)
            .clip(RoundedCornerShape(14.dp))
    ) {
        when (styleId) {
            "aurora" -> {
                // Glass Aurora exact replica thumbnail
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF6D28D9),
                                    Color(0xFF2563EB),
                                    Color(0xFF0F172A)
                                )
                            )
                        )
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top mini handle
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.40f))
                        )

                        // Main Floating Glass Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                .padding(4.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Artwork
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                // Title/Artist row + star and 3-dots
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .width(32.dp)
                                                .height(3.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                        Spacer(modifier = Modifier.height(1.5.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(20.dp)
                                                .height(2.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.60f))
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.20f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.20f))
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                // Seek Bar with Material You track
                                val materialPrimary = MaterialTheme.colorScheme.primary
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(0.50f)
                                            .clip(CircleShape)
                                            .background(materialPrimary)
                                    )
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                // Playback controls inside card
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.20f)))
                                    Box(modifier = Modifier.size(13.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
                                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.20f)))
                                }
                            }
                        }

                        // Bottom 3 mini circular glass action buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(0.90f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.20f)))
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.20f)))
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.20f)))
                        }
                    }
                }
            }
            "eclipse" -> {
                // Eclipse Neumorphic Thumbnail: dark obsidian surface, stadium capsule, and glowing golden orb
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1A1412), Color(0xFF0B0A0C))
                            )
                        )
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Warm golden ambient halo
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        Color(0xFFFFB300).copy(alpha = 0.42f),
                                        Color(0xFFFFB300).copy(alpha = 0.08f),
                                        Color.Transparent
                                    )
                                ),
                                CircleShape
                            )
                    )
                    // Dark neumorphic stadium capsule frame
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF1E1B1C), Color(0xFF121011))
                                )
                            )
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFFFFB300).copy(alpha = 0.55f),
                                        Color.White.copy(alpha = 0.12f)
                                    )
                                ),
                                RoundedCornerShape(25.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.28f))
                            )
                            // Glowing golden center orb
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                Color(0xFFFFE082),
                                                Color(0xFFFFB300),
                                                Color(0xFFE65100)
                                            )
                                        )
                                    )
                                    .border(0.8.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF181412))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.28f))
                            )
                        }
                    }
                }
            }
            "vinyl" -> {
                // Vinyl Player Thumbnail
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1E1B18))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF2A2421))
                            .border(0.8.dp, Color(0xFFD97706).copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0F0F0F))
                                .border(1.dp, Color(0xFF262626), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFD97706))
                            )
                        }
                    }
                }
            }
            "immersive" -> {
                // Liquid Droplet Thumbnail
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0F172A), Color(0xFF0284C7).copy(alpha = 0.6f), Color(0xFF070B14))
                            )
                        )
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Ambient water glow
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF38BDF8).copy(alpha = 0.5f), Color.Transparent)
                                ),
                                CircleShape
                            )
                    )
                    // Miniature water droplet
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 6.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF67E8F9), Color(0xFF0284C7), Color(0xFF1E40AF))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 6.dp))
                    ) {
                        // Specular glint
                        Box(
                            modifier = Modifier
                                .padding(4.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.9f))
                        )
                    }
                    // Tiny floating particles
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 8.dp)
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF38BDF8))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp)
                            .size(3.5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF93C5FD))
                    )
                }
            }
            "cassette" -> {
                // Cassette Thumbnail
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1C1917))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.90f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF292524))
                            .border(1.dp, Color(0xFFD97706).copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.8f)))
                            Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.8f)))
                        }
                    }
                }
            }
            "fluid" -> {
                // Fluid Waveform Thumbnail
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0E7490), Color(0xFF083344))
                            )
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(8.dp, 16.dp, 28.dp, 36.dp, 24.dp, 38.dp, 18.dp, 30.dp, 12.dp, 6.dp).forEach { h ->
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(h)
                                    .clip(CircleShape)
                                    .background(Color(0xFF06B6D4))
                            )
                        }
                    }
                }
            }
            else -> {
                // Aurum Glass / Minimal Default Thumbnail
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF991B1B), Color(0xFF180509))
                            )
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.15f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
