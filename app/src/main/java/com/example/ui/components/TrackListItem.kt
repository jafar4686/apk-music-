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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    onEditClick: () -> Unit,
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
                shape = RoundedCornerShape(22.dp),
                strong = isCurrentTrack,
                accentBorder = if (isCurrentTrack) primary.copy(alpha = 0.7f) else null,
                elevation = if (isCurrentTrack && !extra.ultraLiteMode) 8.dp else 0.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(start = 10.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
            .testTag("track_item_${track.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Track index or live animated equalizer on active track
        Box(
            modifier = Modifier.width(30.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isCurrentTrack && isPlaying) {
                AnimatedEqualizerBars(
                    isPlaying = true,
                    color = primary,
                    height = 18.dp,
                    barWidth = 3.dp
                )
            } else {
                Text(
                    text = formattedNumber,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    fontWeight = if (isCurrentTrack) FontWeight.ExtraBold else FontWeight.Bold,
                    color = if (isCurrentTrack) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }

        // Crisp album cover with subtle playing overlay
        Box(modifier = Modifier.size(56.dp)) {
            SongCoverArtView(
                track = track,
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(15.dp)
            )
            if (isCurrentTrack) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color.Black.copy(alpha = 0.34f)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedEqualizerBars(
                        isPlaying = isPlaying,
                        color = Color.White,
                        height = 18.dp,
                        barWidth = 3.dp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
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
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (track.durationMs > 0) formatDuration(track.durationMs) else "Stream",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
                Text(
                    text = "${track.playCount} ${if (track.playCount == 1) "play" else "plays"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrentTrack) primary else secondary.copy(alpha = 0.9f)
                )
            }
        }

        IconButton(
            onClick = onEditClick,
            modifier = Modifier.testTag("edit_btn_${track.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit ${track.title}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.testTag("favorite_btn_${track.id}")
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                tint = if (isFavorite) extra.dangerColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(21.dp)
            )
        }

        val playInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(48.dp)
                .springPressScale(playInteraction, 0.88f)
                .clip(CircleShape)
                .background(
                    if (isCurrentTrack && isPlaying) {
                        Brush.linearGradient(listOf(primary, secondary))
                    } else {
                        Brush.linearGradient(
                            listOf(
                                primary.copy(alpha = 0.16f),
                                secondary.copy(alpha = 0.10f)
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
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
