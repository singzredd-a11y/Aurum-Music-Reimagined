import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.yourpackage.ui.theme.MaterialYouPlayerBackground
import com.yourpackage.ui.theme.ArtworkColors

@Composable
fun NowPlayingPlayerScreen(
    artworkUrl: String?,
    songTitle: String,
    artistName: String,
    isPlaying: Boolean,
    progressFraction: Float,
    onPlayPauseClick: () -> Unit
) {
    // The background container handles the dynamic gradient & safe contrast layer
    MaterialYouPlayerBackground(
        artworkUrl = artworkUrl,
        songTitle = songTitle
    ) { colors: ArtworkColors ->
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Bar / Header Icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { /* Dismiss */ }) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Back",
                        tint = colors.iconTint
                    )
                }
                Text(
                    text = "NOW PLAYING",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                IconButton(onClick = { /* Favorite */ }) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Favorite",
                        tint = colors.iconTint
                    )
                }
            }

            // 2. Song Metadata (Primary & Secondary Text)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = songTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary // WCAG 4.5:1 guaranteed
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = artistName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary // Tuned for harmony & contrast
                )
            }

            // 3. Progress Slider / Timeline
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = progressFraction,
                    onValueChange = {},
                    colors = SliderDefaults.colors(
                        thumbColor = colors.sliderThumb,
                        activeTrackColor = colors.sliderActive,
                        inactiveTrackColor = colors.sliderInactive
                    )
                )
            }

            // 4. Playback Controls & Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { /* Prev */ }) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = colors.iconTint,
                        modifier = Modifier.size(36.dp)
                    )
                }

                // Primary FAB / Play-Pause Container
                FloatingActionButton(
                    onClick = onPlayPauseClick,
                    containerColor = colors.button,
                    contentColor = colors.buttonContent,
                    shape = CircleShape,
                    modifier = Modifier.size(72.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(onClick = { /* Next */ }) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = colors.iconTint,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            // 5. Cards & Derivations
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
                color = colors.cardBackground
            ) {
                Text(
                    text = "Audio Engine Active • 320kbps Lossless",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.cardText,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}