package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MusicPlaylist
import com.example.model.Track
import com.example.ui.components.TelegramSquircleIcon
import com.example.ui.components.TrackListItem
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalAppThemeExtra

@Composable
fun PlaylistsScreen(
    playlist: MusicPlaylist?,
    allTracks: List<Track>,
    currentTrack: Track?,
    isPlaying: Boolean,
    favoriteTrackIds: Set<String>,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onEditTrack: (Track) -> Unit,
    onAddToPlaylistClick: (Track) -> Unit,
    onRemoveFromPlaylist: (playlistId: String, trackId: String) -> Unit,
    onOpenPickTracks: () -> Unit,
    onRenamePlaylist: (MusicPlaylist) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val playlistTracks = remember(playlist, allTracks) {
        if (playlist == null) {
            emptyList()
        } else {
            val map = allTracks.associateBy { it.id }
            playlist.trackIds.mapNotNull { map[it] }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 176.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            item(key = "playlist_topbar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .liquidGlassSurface(shape = CircleShape, strong = true)
                                .clickable(onClick = onBack)
                                .testTag("playlist_back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Text(
                            text = playlist?.name ?: "Folder",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (playlist != null) {
                        Row {
                            IconButton(
                                onClick = { onRenamePlaylist(playlist) },
                                modifier = Modifier.testTag("playlist_rename_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Rename folder",
                                    tint = primary
                                )
                            }
                            IconButton(
                                onClick = { onDeletePlaylist(playlist.id) },
                                modifier = Modifier.testTag("playlist_delete_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete folder",
                                    tint = extra.dangerColor
                                )
                            }
                        }
                    }
                }
            }

            if (playlist != null) {
                item(key = "playlist_header_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(24.dp),
                                strong = true,
                                accentBorder = primary.copy(alpha = 0.45f)
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TelegramSquircleIcon(
                                icon = Icons.Rounded.Folder,
                                tint = primary,
                                size = 54.dp,
                                iconSize = 28.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${playlistTracks.size} ${if (playlistTracks.size == 1) "song" else "songs"} in this folder",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(primary, secondary)))
                                    .clickable(enabled = playlistTracks.isNotEmpty()) {
                                        onPlayTrack(playlistTracks.first(), playlistTracks)
                                    }
                                    .testTag("playlist_play_all_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Text(
                                        text = "Play All",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = playlistTracks.isNotEmpty()) {
                                        val shuffled = playlistTracks.shuffled()
                                        onPlayTrack(shuffled.first(), shuffled)
                                    }
                                    .testTag("playlist_shuffle_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                                    Text("Shuffle", fontWeight = FontWeight.Bold, color = primary)
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = extra.glassSurfaceStrong,
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenPickTracks)
                                    .testTag("playlist_add_songs_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add songs to folder", tint = primary)
                                }
                            }
                        }
                    }
                }
            }

            if (playlistTracks.isEmpty()) {
                item(key = "playlist_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(shape = RoundedCornerShape(22.dp))
                            .padding(vertical = 32.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = primary.copy(alpha = 0.65f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "This folder is empty",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenPickTracks)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = primary)
                                Text("Add Songs", fontWeight = FontWeight.ExtraBold, color = primary)
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = playlistTracks,
                    key = { _, item -> "pl_item_${item.id}" },
                    contentType = { _, _ -> "track_item" }
                ) { index, track ->
                    val isCurrent = currentTrack?.id == track.id
                    TrackListItem(
                        track = track,
                        trackNumber = index + 1,
                        isCurrentTrack = isCurrent,
                        isPlaying = isCurrent && isPlaying,
                        isFavorite = favoriteTrackIds.contains(track.id),
                        onClick = { onPlayTrack(track, playlistTracks) },
                        onPlayPauseClick = {
                            if (isCurrent) onTogglePlayPause() else onPlayTrack(track, playlistTracks)
                        },
                        onToggleFavorite = { onToggleFavorite(track.id) },
                        onEditClick = { onEditTrack(track) },
                        onAddToPlaylistClick = { onAddToPlaylistClick(track) },
                        onRemoveFromPlaylistClick = playlist?.let { pl ->
                            { onRemoveFromPlaylist(pl.id, track.id) }
                        }
                    )
                }
            }
        }
    }
}
