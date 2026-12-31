package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Track
import com.example.ui.formatDuration
import com.example.ui.theme.LocalAppThemeExtra

private val TrackRowShape = RoundedCornerShape(16.dp)
private val TrackArtShape = RoundedCornerShape(11.dp)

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
    onAddToPlaylistClick: (() -> Unit)? = null,
    onRemoveFromPlaylistClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    var menuExpanded by remember(track.id) { mutableStateOf(false) }

    val containerColor = when {
        isCurrentTrack && extra.liquidGlassEnabled && !extra.ultraLiteMode ->
            primary.copy(alpha = 0.16f)
        isCurrentTrack ->
            primary.copy(alpha = 0.13f)
        extra.liquidGlassEnabled && !extra.ultraLiteMode ->
            extra.glassSurface
        else ->
            extra.glassSurfaceStrong
    }

    val borderStroke = remember(isCurrentTrack, primary, extra.glassBorderTop, extra.liquidGlassEnabled) {
        when {
            isCurrentTrack -> BorderStroke(1.dp, primary.copy(alpha = 0.55f))
            extra.liquidGlassEnabled -> BorderStroke(0.6.dp, extra.glassBorderTop.copy(alpha = 0.35f))
            else -> BorderStroke(0.6.dp, extra.glassBorderBottom.copy(alpha = 0.25f))
        }
    }

    val formattedNumber = remember(trackNumber) {
        trackNumber.coerceAtLeast(1).toString().padStart(2, '0')
    }

    val subtitleText = remember(track.artist, track.durationMs, track.playCount) {
        val durationLabel = if (track.durationMs > 0L) formatDuration(track.durationMs) else "Stream"
        val playsLabel = "${track.playCount}×"
        "${track.artist} • $durationLabel • $playsLabel"
    }

    Surface(
        shape = TrackRowShape,
        color = containerColor,
        border = borderStroke,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(TrackRowShape)
            .clickable(onClick = onClick)
            .testTag("track_item_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 0.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact track index or live equalizer indicator
            Box(
                modifier = Modifier.width(22.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isCurrentTrack && isPlaying) {
                    AnimatedEqualizerBars(
                        isPlaying = true,
                        color = primary,
                        height = 14.dp,
                        barWidth = 2.4.dp
                    )
                } else {
                    Text(
                        text = formattedNumber,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = if (isCurrentTrack) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isCurrentTrack) primary else onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Slim rounded album art with active play/pause overlay
            Box(modifier = Modifier.size(44.dp)) {
                SongCoverArtView(
                    track = track,
                    modifier = Modifier.size(44.dp),
                    shape = TrackArtShape,
                    targetSizePx = 144
                )
                if (isCurrentTrack) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(TrackArtShape)
                            .background(Color.Black.copy(alpha = 0.38f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Wide single-line title & compact metadata line
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isCurrentTrack) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (isCurrentTrack) primary else onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (isCurrentTrack) primary.copy(alpha = 0.85f) else onSurfaceVariant.copy(alpha = 0.82f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Theme-colored Favorite Heart (keeps full 48dp accessible touch target)
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("favorite_btn_${track.id}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (isFavorite) primary else onSurfaceVariant.copy(alpha = 0.68f),
                    modifier = Modifier.size(20.dp)
                )
            }

            // Compact overflow menu button (Play/Pause, Edit Title/Artist, Favorite)
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("track_menu_btn_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options for ${track.title}",
                        tint = onSurfaceVariant.copy(alpha = 0.78f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = extra.bgGradientTop.copy(alpha = 0.96f)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isCurrentTrack && isPlaying) "Pause" else "Play",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isCurrentTrack && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = primary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onPlayPauseClick()
                        },
                        modifier = Modifier.testTag("track_play_btn_${track.id}")
                    )
                    DropdownMenuItem(
                        text = { Text("Edit Info", fontWeight = FontWeight.SemiBold) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = primary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEditClick()
                        },
                        modifier = Modifier.testTag("edit_btn_${track.id}")
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isFavorite) "Remove Favorite" else "Add Favorite",
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = primary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleFavorite()
                        }
                    )
                    if (onAddToPlaylistClick != null) {
                        DropdownMenuItem(
                            text = { Text("Add to Folder", fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PlaylistAdd,
                                    contentDescription = null,
                                    tint = primary
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onAddToPlaylistClick()
                            },
                            modifier = Modifier.testTag("add_to_folder_btn_${track.id}")
                        )
                    }
                    if (onRemoveFromPlaylistClick != null) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Remove from Folder",
                                    fontWeight = FontWeight.SemiBold,
                                    color = extra.dangerColor
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PlaylistRemove,
                                    contentDescription = null,
                                    tint = extra.dangerColor
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRemoveFromPlaylistClick()
                            },
                            modifier = Modifier.testTag("remove_from_folder_btn_${track.id}")
                        )
                    }
                }
            }
        }
    }
}
