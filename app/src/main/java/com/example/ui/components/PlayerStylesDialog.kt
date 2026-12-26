package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.glass.LiquidGlassModalOverlay
import com.example.ui.glass.LiquidGlassMorphAnchor
import com.example.ui.glass.LocalLiquidGlassPopupContrast
import com.example.ui.theme.AppFontFamily

data class PlayerStyleItem(
    val id: String,
    val name: String,
    val desc: String,
    val accent: Color
)

val GLOBAL_PLAYER_STYLES = listOf(
    PlayerStyleItem("aurum", "Material Default", "Liquid glass player & Material You", Color(0xFFDC2626)),
    PlayerStyleItem("eclipse", "Eclipse Neumorphic", "Dark stadium capsule & glowing golden orb", Color(0xFFFFB300)),
    PlayerStyleItem("vinyl", "Adaptive Blur", "Glassy capsule & animated waveform bar", Color(0xFF0284C7)),
    PlayerStyleItem("immersive", "Liquid Droplet", "Suspended dew lens, wave seeker & hydro optics", Color(0xFF2563EB)),
    PlayerStyleItem("aurora", "Glass Aurora", "Animated aurora curtains & liquid glass card", Color(0xFF7C3AED)),
    PlayerStyleItem("minimal", "Minimal Pure", "Radial dial, status pill & crisp minimal chrome", Color(0xFF059669)),
    PlayerStyleItem("cassette", "Retro Cassette", "Brushed analog deck, live tape reels & LED glow", Color(0xFFD97706)),
    PlayerStyleItem("fluid", "Fluid Wave", "Triple harmonic ocean waves & glowing capsule", Color(0xFF06B6D4))
)

@Composable
fun PlayerStylesDialog(
    currentTheme: String,
    onSelectTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    LiquidGlassModalOverlay(
        onDismissRequest = onDismiss,
        anchor = LiquidGlassMorphAnchor.Center,
        cornerRadius = 28.dp,
        accentColor = MaterialTheme.colorScheme.primary,
        fallbackContainerColor = Color(0xFF16181F),
        fallbackBorderColor = Color.White.copy(alpha = 0.12f),
        cardModifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) { requestDismiss ->
        val c = LocalLiquidGlassPopupContrast.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp)
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c.readableAccent(MaterialTheme.colorScheme.primary).copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = c.readableAccent(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Now Playing Styles",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = AppFontFamily,
                            color = c.primaryText
                        )
                    }

                    IconButton(
                        onClick = requestDismiss
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = c.closeIconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(GLOBAL_PLAYER_STYLES) { style ->
                        val isSelected = currentTheme == style.id
                        val styleAccent = c.readableAccent(style.accent)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isSelected) styleAccent.copy(alpha = 0.18f)
                                    else c.subtleSurface
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.8.dp,
                                    color = if (isSelected) styleAccent else c.subtleBorder,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    onSelectTheme(style.id)
                                    requestDismiss()
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(style.accent)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = AppFontFamily,
                                    color = c.primaryText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = style.desc,
                                    fontSize = 12.sp,
                                    fontFamily = AppFontFamily,
                                    color = c.secondaryText
                                )
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(styleAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
        }
    }
}
