package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Track
import com.example.ui.formatDuration
import com.example.ui.theme.LocalAppThemeExtra

@Composable
fun TrackListItem(
    track: Track,
    trackNumber: Int,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val interactionSource = remember { MutableInteractionSource() }
    val titleColor by animateColorAsState(
        targetValue = if (isCurrentTrack) primary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(220),
        label = "trackTitleColor"
    )

    val formattedNumber = remember(trackNumber) {
        trackNumber.coerceAtLeast(1).toString().padStart(2, '0')
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .springPressScale(interactionSource, 0.975f)
            .liquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                strong = isCurrentTrack,
                accentBorder = if (isCurrentTrack) primary else null,
                elevation = if (isCurrentTrack) 6.dp else 0.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("track_item_${track.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Track Index Badge (01, 02, 03...)
        Box(
            modifier = Modifier.width(30.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formattedNumber,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (isCurrentTrack) FontWeight.ExtraBold else FontWeight.Bold,
                color = if (isCurrentTrack) primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SongCoverArtView(
            track = track,
            modifier = Modifier.size(54.dp),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isCurrentTrack) FontWeight.ExtraBold else FontWeight.Bold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${track.artist} • ${if (track.durationMs > 0) formatDuration(track.durationMs) else "Stream"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = primary.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "${track.playCount} ${if (track.playCount == 1) "play" else "plays"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.testTag("favorite_btn_${track.id}")
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                tint = if (isFavorite) extra.dangerColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Generous 48dp Play/Pause Button inside Track Card
        val playInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(48.dp)
                .springPressScale(playInteraction, 0.90f)
                .clip(CircleShape)
                .background(
                    if (isCurrentTrack && isPlaying) {
                        Brush.linearGradient(listOf(primary, secondary))
                    } else {
                        Brush.linearGradient(
                            listOf(
                                primary.copy(alpha = 0.16f),
                                primary.copy(alpha = 0.10f)
                            )
                        )
                    }
                )
                .clickable(
                    interactionSource = playInteraction,
                    indication = null,
                    onClick = onPlayPauseClick
                )
                .testTag("track_play_btn_${track.id}"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCurrentTrack && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isCurrentTrack && isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                tint = if (isCurrentTrack && isPlaying) MaterialTheme.colorScheme.onPrimary else primary,
                modifier = Modifier.size(25.dp)
            )
        }
    }
}
