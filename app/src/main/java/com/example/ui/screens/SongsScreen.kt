package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Track
import com.example.model.TrackFilter
import com.example.ui.components.SpeedAdjustmentBar
import com.example.ui.components.TrackListItem
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalAppThemeExtra

@Composable
fun SongsScreen(
    tracks: List<Track>,
    currentTrack: Track?,
    isPlaying: Boolean,
    isStopped: Boolean,
    hasPermissions: Boolean,
    favoriteTrackIds: Set<String>,
    totalPlayCount: Int,
    playbackSpeed: Float,
    onSetPlaybackSpeed: (Float) -> Unit,
    onRequestPermissions: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenAddSong: () -> Unit,
    onPickAudioUri: (Uri) -> Unit,
    onImportTxtUri: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(TrackFilter.ALL) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickAudioUri(uri)
        }
    }

    val txtPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportTxtUri(uri)
        }
    }

    val filteredTracks = remember(tracks, searchQuery, activeFilter, favoriteTrackIds) {
        val base = when (activeFilter) {
            TrackFilter.ALL -> tracks
            TrackFilter.FAVORITES -> tracks.filter { favoriteTrackIds.contains(it.id) }
            TrackFilter.MOST_PLAYED -> tracks.sortedByDescending { it.playCount }
        }
        if (searchQuery.isBlank()) {
            base
        } else {
            val q = searchQuery.trim().lowercase()
            base.filter {
                it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
            }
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
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 168.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Glass Studio Header
            item(key = "songs_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_asd_music_logo_1794679656890),
                            contentDescription = "ASD MUSIC",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                        )
                        Column {
                            Text(
                                text = "ASD MUSIC",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${tracks.size} songs • ${extra.spec.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.36f)),
                        modifier = Modifier.testTag("header_total_plays_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Equalizer,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Plays: $totalPlayCount",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = primary
                            )
                        }
                    }
                }
            }

            // Quick Play & Stop Liquid Glass Deck + Inline Speed Bar
            item(key = "quick_deck") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            strong = true,
                            elevation = 8.dp
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentTrack?.title ?: "Ready to Play",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (currentTrack != null) {
                                    "${currentTrack.artist} • Played ${currentTrack.playCount}×"
                                } else {
                                    "Tap Play for continuous playback"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val playInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .springPressScale(playInteraction, 0.90f)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(primary, secondary)))
                                    .clickable(
                                        interactionSource = playInteraction,
                                        indication = null,
                                        onClick = onTogglePlayPause
                                    )
                                    .testTag("songs_quick_play_pause"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            val stopInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .springPressScale(stopInteraction, 0.90f)
                                    .clip(CircleShape)
                                    .background(
                                        if (isStopped) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                        else extra.dangerColor.copy(alpha = 0.16f)
                                    )
                                    .clickable(
                                        interactionSource = stopInteraction,
                                        indication = null,
                                        enabled = currentTrack != null,
                                        onClick = onStop
                                    )
                                    .testTag("songs_quick_stop"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop",
                                    tint = if (isStopped || currentTrack == null) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        extra.dangerColor
                                    },
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    SpeedAdjustmentBar(
                        playbackSpeed = playbackSpeed,
                        onSetPlaybackSpeed = onSetPlaybackSpeed
                    )
                }
            }

            // Glass Search Field
            item(key = "songs_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search songs or artists...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                        focusedContainerColor = extra.glassSurfaceStrong,
                        unfocusedContainerColor = extra.glassSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("songs_search_input")
                )
            }

            // Filters + Pick File + Import .txt + Instagram/URL
            item(key = "songs_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = activeFilter == TrackFilter.ALL,
                        onClick = { activeFilter = TrackFilter.ALL },
                        label = { Text("All (${tracks.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.18f),
                            selectedLabelColor = primary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("filter_all")
                    )
                    FilterChip(
                        selected = activeFilter == TrackFilter.FAVORITES,
                        onClick = { activeFilter = TrackFilter.FAVORITES },
                        label = { Text("Favorites") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.18f),
                            selectedLabelColor = primary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("filter_favorites")
                    )
                    FilterChip(
                        selected = activeFilter == TrackFilter.MOST_PLAYED,
                        onClick = { activeFilter = TrackFilter.MOST_PLAYED },
                        label = { Text("Most Played") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primary.copy(alpha = 0.18f),
                            selectedLabelColor = primary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("filter_most_played")
                    )
                    OutlinedButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pick_audio_button")
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick File", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { txtPickerLauncher.launch(arrayOf("text/plain", "*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("import_txt_button")
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import .txt", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onOpenAddSong,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_url_button")
                    ) {
                        Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Instagram / URL", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Optional Device Audio Scan Prompt
            if (!hasPermissions) {
                item(key = "scan_prompt") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                accentBorder = primary.copy(alpha = 0.45f)
                            )
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Allow audio access to load all songs from your device",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = primary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("scan_device_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Allow")
                        }
                    }
                }
            }

            if (filteredTracks.isEmpty()) {
                item(key = "empty_songs") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching songs found",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredTracks,
                    key = { _, item -> item.id },
                    contentType = { _, _ -> "track_item" }
                ) { index, track ->
                    val isCurrent = currentTrack?.id == track.id
                    TrackListItem(
                        track = track,
                        trackNumber = index + 1,
                        isCurrentTrack = isCurrent,
                        isPlaying = isCurrent && isPlaying,
                        isFavorite = favoriteTrackIds.contains(track.id),
                        onClick = { onPlayTrack(track, filteredTracks) },
                        onPlayPauseClick = {
                            if (isCurrent) {
                                onTogglePlayPause()
                            } else {
                                onPlayTrack(track, filteredTracks)
                            }
                        },
                        onToggleFavorite = { onToggleFavorite(track.id) }
                    )
                }
            }
        }
    }
}
