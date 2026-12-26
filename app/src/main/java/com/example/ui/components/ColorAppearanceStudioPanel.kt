package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.example.ui.MusicViewModel
import com.example.ui.theme.ChannelGrade
import com.example.ui.theme.ColorAppearanceEngine
import com.example.ui.theme.ColorAppearancePresets
import com.example.ui.theme.ColorAppearanceSettings
import com.example.ui.theme.ExtractedColors
import com.example.ui.theme.HueChannel
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ColorAppearanceStudioPanel(
    viewModel: MusicViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val rawPalette by viewModel.rawExtractedPalette.collectAsState()
    val presentedPalette by viewModel.presentedPalette.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()

    val caSettings = settings.colorAppearance

    var selectedChannel by remember { mutableStateOf(HueChannel.RED) }

    // Identify active track dominant channel
    val activeTrackChannel = remember(rawPalette.primary) {
        ColorAppearanceEngine.classifyColor(rawPalette.primary)
    }

    // Accessibility contrast score
    val bgArgb = presentedPalette.background.toArgb()
    val textArgb = presentedPalette.textPrimary.toArgb()
    val contrastRatio = remember(bgArgb, textArgb) {
        ColorUtils.calculateContrast(textArgb, bgArgb)
    }
    val isWcagPass = contrastRatio >= 4.5

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 6.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(presentedPalette.primary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = presentedPalette.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Color Appearance Studio",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(presentedPalette.primary)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "PRO",
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = presentedPalette.buttonContent
                                )
                            }
                        }
                        Text(
                            text = "Non-destructive Material You color grading",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Global Reset Button
                if (!caSettings.isAllDefault) {
                    IconButton(
                        onClick = { viewModel.resetAllColorAppearance() },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset All Grading",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Live Interactive Preview Deck
            LiveStudioPreviewDeck(
                palette = presentedPalette,
                trackTitle = currentTrack?.title ?: "Sample Symphony",
                trackArtist = currentTrack?.artist ?: "Material Audio",
                activeChannel = activeTrackChannel,
                contrastRatio = contrastRatio,
                isWcagPass = isWcagPass
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Presets Row
            Text(
                text = "COLOR PRESETS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorAppearancePresets.PRESET_LIST.forEach { (presetKey, presetInfo) ->
                    val (presetName, _) = presetInfo
                    val isSelected = caSettings.activePreset.equals(presetKey, ignoreCase = true)

                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) presentedPalette.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "pill_bg"
                    )

                    val pillTextColor = if (isSelected) presentedPalette.buttonContent else Color.White

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(pillBg)
                            .border(
                                width = if (isSelected) 0.dp else 1.dp,
                                color = Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                viewModel.setColorAppearancePreset(presetKey)
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = pillTextColor,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = presetName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = pillTextColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(16.dp))

            // Channel Selector Tabs (Reds, Oranges, Yellows, Greens, Cyans, Blues, Purples, Pinks, Neutrals)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SELECT HUE CHANNEL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selectedChannel == activeTrackChannel) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(presentedPalette.primary.copy(alpha = 0.2f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Now Playing Match",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = presentedPalette.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Horizontal Hue Channel Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HueChannel.ALL_CHANNELS.forEach { channel ->
                    val isSelected = selectedChannel == channel
                    val grade = caSettings.getGrade(channel)
                    val isChannelModified = !grade.isDefault

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) {
                                    channel.swatchColor.copy(alpha = 0.22f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                                }
                            )
                            .border(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) channel.swatchColor else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedChannel = channel }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            // Swatch dot
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(channel.swatchColor)
                            )

                            Text(
                                text = channel.displayName,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.7f)
                            )

                            if (isChannelModified) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(presentedPalette.primary)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Channel Controls Box
            val currentGrade = caSettings.getGrade(selectedChannel)

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    // Selected Channel Title & Info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(selectedChannel.swatchColor)
                            )
                            Column {
                                Text(
                                    text = "${selectedChannel.displayName} Grading",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = selectedChannel.description,
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!currentGrade.isDefault) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(presentedPalette.primary.copy(alpha = 0.15f))
                                    .clickable { viewModel.resetColorAppearanceChannel(selectedChannel) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Reset Channel",
                                        tint = presentedPalette.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Reset",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = presentedPalette.primary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Saturation Slider (Disabled / Protected for Neutrals)
                    if (selectedChannel.isNeutral) {
                        // Neutral Protection Notice
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Neutral Purity Locked (0% Saturation)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Monochromatic surfaces (pure black, gray, white) remain strictly clean and free from hue bleeding.",
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    } else {
                        // Minimal, Modern & Premium Saturation Slider
                        StudioGradeSlider(
                            value = currentGrade.saturation,
                            onValueChange = { newVal ->
                                viewModel.setHueChannelGrade(
                                    selectedChannel,
                                    currentGrade.copy(saturation = newVal)
                                )
                            },
                            activeColor = selectedChannel.swatchColor,
                            title = "Saturation Intensity",
                            subtitle = "Controls vividness of ${selectedChannel.displayName.lowercase()} tones",
                            isNeutral = false
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Minimal, Modern & Premium Brightness / Lightness Slider
                    StudioGradeSlider(
                        value = currentGrade.brightness,
                        onValueChange = { newVal ->
                            viewModel.setHueChannelGrade(
                                selectedChannel,
                                currentGrade.copy(brightness = newVal)
                            )
                        },
                        activeColor = if (selectedChannel.isNeutral) Color.White else selectedChannel.swatchColor,
                        title = if (selectedChannel.isNeutral) "Neutral Luminance Lift / Deepen" else "Brightness & Luminance",
                        subtitle = if (selectedChannel.isNeutral) "Adjusts background & surface depth (playback controls, bars & icons remain standing out)" else "Adjust exposure and luminous depth",
                        isNeutral = selectedChannel.isNeutral
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Footer info note
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Material You color extraction remains immutable. Adjustments apply exclusively to presentation rendering.",
                    fontSize = 10.5.sp,
                    color = Color.White.copy(alpha = 0.5f),
                    lineHeight = 14.sp
                )
            }
        }
    }
}

/**
 * Live interactive preview card displaying real-time responsive color tokens and MiniPlayer mockup.
 */
@Composable
private fun LiveStudioPreviewDeck(
    palette: ExtractedColors,
    trackTitle: String,
    trackArtist: String,
    activeChannel: HueChannel,
    contrastRatio: Double,
    isWcagPass: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.background,
                        palette.surface.copy(alpha = 0.95f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = palette.primary.copy(alpha = 0.35f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
    ) {
        Column {
            // Top Preview Bar: Contrast Badge & Active Hue Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // WCAG Status Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isWcagPass) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFFEF4444).copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = if (isWcagPass) Icons.Rounded.CheckCircle else Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (isWcagPass) Color(0xFF34D399) else Color(0xFFF87171),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "WCAG ${String.format("%.1f", contrastRatio)}:1",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isWcagPass) Color(0xFF34D399) else Color(0xFFF87171)
                    )
                }

                // Active Hue Family
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.3f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(activeChannel.swatchColor)
                    )
                    Text(
                        text = "Track Hue: ${activeChannel.displayName}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mini Player Mockup Inside Live Deck
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.card)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mock Artwork
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(palette.primary, palette.accent)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = palette.buttonContent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Song Title & Artist
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trackTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = trackArtist,
                        fontSize = 11.sp,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }

                // Play Button
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.button),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = palette.buttonContent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Palette Swatches Row (Primary, Secondary, Background, Surface, Card, Accent)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Primary" to palette.primary,
                    "Accent" to palette.accent,
                    "Button" to palette.button,
                    "Surface" to palette.surface,
                    "Card" to palette.card,
                    "Nav" to palette.navigationBar
                ).forEach { (label, color) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(color)
                                .border(
                                    width = 0.8.dp,
                                    color = Color.White.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = label,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Minimalist, Modern, and Premium Bi-directional Color Grading Slider.
 * Features center zero-point baseline anchoring, responsive precision micro-ticks,
 * smooth spring physics, ambient halo drag feedback, and instant reset micro-interactions.
 */
@Composable
fun StudioGradeSlider(
    value: Float, // -1.0f .. +1.0f
    onValueChange: (Float) -> Unit,
    activeColor: Color,
    title: String,
    subtitle: String? = null,
    isNeutral: Boolean = false,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }

    // Convert -1.0..+1.0 into 0..1 fraction for track positioning
    val fraction = ((value + 1.0f) / 2.0f).coerceIn(0f, 1f)
    val percent = (value * 100).roundToInt()
    val isModified = percent != 0

    val valueText = when {
        percent > 0 -> "+$percent%"
        percent < 0 -> "$percent%"
        else -> "0% (Default)"
    }

    val animatedThumbSize by animateDpAsState(
        targetValue = if (isDragging) 22.dp else 16.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "studioThumbSize"
    )

    val animatedGlowAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.30f else if (isModified) 0.12f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "studioGlowAlpha"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // Slider Header: Minimal Title + Interactive Modern Value Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 10.5.sp,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Interactive Modern Value Badge / Quick Tap Reset
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isModified) activeColor.copy(alpha = 0.18f)
                        else Color.White.copy(alpha = 0.07f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isModified) activeColor.copy(alpha = 0.45f)
                        else Color.White.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { onValueChange(0f) }
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isModified) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                    }
                    Text(
                        text = valueText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isModified) (if (isNeutral) Color.White else activeColor) else Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Modern Minimalist Track & Thumb Container
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            onValueChange(0f)
                        },
                        onTap = { offset ->
                            val rawFraction = (offset.x / size.width).coerceIn(0f, 1f)
                            var rawVal = (rawFraction * 2.0f) - 1.0f
                            // Deadzone snap to 0.0
                            if (abs(rawVal) < 0.035f) rawVal = 0f
                            onValueChange(rawVal)
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val rawFraction = (offset.x / size.width).coerceIn(0f, 1f)
                            var rawVal = (rawFraction * 2.0f) - 1.0f
                            if (abs(rawVal) < 0.035f) rawVal = 0f
                            onValueChange(rawVal)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val rawFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                            var rawVal = (rawFraction * 2.0f) - 1.0f
                            if (abs(rawVal) < 0.035f) rawVal = 0f
                            onValueChange(rawVal)
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val widthPx = constraints.maxWidth.toFloat()
            val density = LocalDensity.current
            val thumbRadiusPx = with(density) { (animatedThumbSize / 2).toPx() }
            val haloRadiusPx = with(density) { 14.dp.toPx() }
            val centerXPx = widthPx * 0.5f
            val currentXPx = (fraction * widthPx).coerceIn(thumbRadiusPx, widthPx - thumbRadiusPx)

            // 1. Base Sleek Minimal Capsule Track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(
                        width = 0.8.dp,
                        color = Color.White.copy(alpha = 0.12f),
                        shape = CircleShape
                    )
            )

            // 2. Micro Calibration Ticks (-50%, 0%, +50%)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .padding(horizontal = with(density) { thumbRadiusPx.toDp() })
            ) {
                // -50% tick
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = with(density) { (widthPx * 0.25f - thumbRadiusPx).toDp() })
                        .size(width = 1.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.20f))
                )
                // Center 0% Baseline Marker
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 2.dp, height = 7.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(Color.White.copy(alpha = 0.45f))
                )
                // +50% tick
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = with(density) { (widthPx * 0.75f - thumbRadiusPx).toDp() })
                        .size(width = 1.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.20f))
                )
            }

            // 3. Bi-directional Dynamic Color Fill Bar (Anchored at Center 0.0 Baseline)
            if (percent > 0) {
                // Rightwards fill from center to current thumb
                val fillWidth = (currentXPx - centerXPx).coerceAtLeast(0f)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(centerXPx.roundToInt(), 0) }
                        .width(with(density) { fillWidth.toDp() })
                        .height(8.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    activeColor.copy(alpha = 0.55f),
                                    activeColor
                                )
                            )
                        )
                )
            } else if (percent < 0) {
                // Leftwards fill from current thumb to center
                val fillWidth = (centerXPx - currentXPx).coerceAtLeast(0f)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(currentXPx.roundToInt(), 0) }
                        .width(with(density) { fillWidth.toDp() })
                        .height(8.dp)
                        .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    activeColor,
                                    activeColor.copy(alpha = 0.55f)
                                )
                            )
                        )
                )
            }

            // 4. Ambient Halo on Drag
            if (animatedGlowAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (currentXPx - haloRadiusPx).roundToInt(),
                                0
                            )
                        }
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(activeColor.copy(alpha = animatedGlowAlpha))
                )
            }

            // 5. Floating Precision Thumb
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (currentXPx - thumbRadiusPx).roundToInt(),
                            0
                        )
                    }
                    .size(animatedThumbSize)
                    .shadow(
                        elevation = if (isDragging) 6.dp else 3.dp,
                        shape = CircleShape,
                        spotColor = activeColor
                    )
                    .clip(CircleShape)
                    .background(if (isNeutral) Color.White else activeColor)
                    .border(
                        width = 2.dp,
                        color = Color.White,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Inner Micro-Grip Notch
                Box(
                    modifier = Modifier
                        .size(width = 1.5.dp, height = if (isDragging) 7.dp else 5.dp)
                        .clip(CircleShape)
                        .background(if (isNeutral) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.90f))
                )
            }
        }

        // Minimalist Bottom Scale Indicators
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "-100%",
                fontSize = 9.sp,
                color = Color.White.copy(alpha = 0.35f),
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "0 Baseline",
                fontSize = 9.sp,
                color = if (isModified) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.65f),
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "+100%",
                fontSize = 9.sp,
                color = Color.White.copy(alpha = 0.35f),
                fontWeight = FontWeight.Medium
            )
        }
    }
}
