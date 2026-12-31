package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.PlaybackPositionState
import com.example.model.PlaybackState
import com.example.ui.formatDuration
import com.example.ui.theme.LocalAppThemeExtra
import kotlinx.coroutines.flow.StateFlow

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackState,
    positionFlow: StateFlow<PlaybackPositionState>,
    playbackSpeed: Float,
    onSetPlaybackSpeed: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onNext: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp)
            .springPressScale(interactionSource, 0.98f)
            .clip(RoundedCornerShape(26.dp))
            .background(
                extra.bgGradientBottom.copy(
                    alpha = if (extra.liquidGlassEnabled && !extra.ultraLiteMode) 0.78f else 0.96f
                )
            )
            .liquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                strong = true,
                accentBorder = primary.copy(alpha = 0.56f),
                elevation = 8.dp
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("mini_player_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(48.dp)) {
                SongCoverArtView(
                    track = track,
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    targetSizePx = 144
                )
                if (playbackState.isPlaying) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.32f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedEqualizerBars(
                            isPlaying = true,
                            color = Color.White,
                            height = 14.dp,
                            barWidth = 2.4.dp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MiniPlayerSubtitle(
                    artist = track.artist,
                    playbackSpeed = playbackSpeed,
                    positionFlow = positionFlow
                )
            }

            val playInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .springPressScale(playInteraction, 0.88f)
                    .let {
                        if (extra.ultraLiteMode) it else it.shadow(4.dp, CircleShape, ambientColor = primary.copy(alpha = 0.4f))
                    }
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(primary, secondary)))
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        onClick = onTogglePlayPause
                    )
                    .testTag("mini_player_play_pause"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }

            IconButton(
                onClick = onStop,
                modifier = Modifier.testTag("mini_player_stop")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "Stop",
                    tint = if (playbackState.isStopped) MaterialTheme.colorScheme.onSurfaceVariant else extra.dangerColor,
                    modifier = Modifier.size(23.dp)
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("mini_player_next")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        MiniPlayerProgressBar(positionFlow = positionFlow)
    }
}

@Composable
private fun MiniPlayerSubtitle(
    artist: String,
    playbackSpeed: Float,
    positionFlow: StateFlow<PlaybackPositionState>
) {
    val position by positionFlow.collectAsStateWithLifecycle()
    val speedLabel = if (playbackSpeed == 1.0f) "1x" else "${playbackSpeed}x"
    Text(
        text = "$artist • ${formatDuration(position.currentPositionMs)} / ${formatDuration(position.durationMs)} • $speedLabel",
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun MiniPlayerProgressBar(
    positionFlow: StateFlow<PlaybackPositionState>
) {
    val position by positionFlow.collectAsStateWithLifecycle()
    val progress = if (position.durationMs > 0L) {
        (position.currentPositionMs.toFloat() / position.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    LinearProgressIndicator(
        progress = { progress },
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
    )
}
