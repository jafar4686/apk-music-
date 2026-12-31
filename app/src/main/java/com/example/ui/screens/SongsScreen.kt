package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.MusicPlaylist
import com.example.model.Track
import com.example.model.TrackFilter
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.SongCoverArtView
import com.example.ui.components.TelegramSquircleIcon
import com.example.ui.components.TrackListItem
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.springPressScale
import com.example.ui.theme.LocalAppThemeExtra

@Composable
fun SongsScreen(
    tracks: List<Track>,
    playlists: List<MusicPlaylist>,
    currentTrack: Track?,
    isPlaying: Boolean,
    isStopped: Boolean,
    hasPermissions: Boolean,
    favoriteTrackIds: Set<String>,
    totalPlayCount: Int,
    playbackSpeed: Float,
    ultraLiteMode: Boolean,
    onToggleUltraLite: () -> Unit,
    onOpenSpeedWheel: () -> Unit,
    onEditTrack: (Track) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onCreatePlaylist: () -> Unit,
    onAddToPlaylistClick: (Track) -> Unit,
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
        if (uri != null) onPickAudioUri(uri)
    }

    val txtPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportTxtUri(uri)
    }

    val featuredTracks = remember(tracks, favoriteTrackIds) {
        val favs = tracks.filter { favoriteTrackIds.contains(it.id) }
        val others = tracks.filter { !favoriteTrackIds.contains(it.id) }
            .sortedByDescending { it.playCount }
        (favs + others).take(6)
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
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 176.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 1. Flagship Studio Header
            item(key = "studio_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .shadow(10.dp, RoundedCornerShape(15.dp), ambientColor = primary.copy(alpha = 0.45f))
                                .clip(RoundedCornerShape(15.dp))
                                .border(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(primary, secondary)),
                                    RoundedCornerShape(15.dp)
                                )
                        ) {
                            val previewLogo = if (LocalInspectionMode.current) {
                                painterResource(R.drawable.ic_asd_music_logo_1794679656890)
                            } else null
                            AsyncImage(
                                model = R.drawable.ic_asd_music_logo_1794679656890,
                                contentDescription = "ASD MUSIC",
                                placeholder = previewLogo,
                                error = previewLogo,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column {
                            Text(
                                text = "ASD MUSIC",
                                style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 0.6.sp),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${tracks.size} tracks • ${extra.spec.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val boostInteraction = remember { MutableInteractionSource() }
                        Surface(
                            shape = CircleShape,
                            color = if (ultraLiteMode) extra.successColor.copy(alpha = 0.22f) else extra.glassSurfaceStrong,
                            border = BorderStroke(
                                1.dp,
                                if (ultraLiteMode) extra.successColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .springPressScale(boostInteraction, 0.90f)
                                .clickable(
                                    interactionSource = boostInteraction,
                                    indication = null,
                                    onClick = onToggleUltraLite
                                )
                                .testTag("header_anti_lag_toggle")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = if (ultraLiteMode) "Disable ultra-smooth mode" else "Enable ultra-smooth anti-lag mode",
                                    tint = if (ultraLiteMode) extra.successColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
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
                                    text = "$totalPlayCount",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = primary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Jaw-dropping Full-Bleed Liquid Glass Hero Showcase Card
            item(key = "hero_showcase") {
                val heroInteraction = remember { MutableInteractionSource() }
                val heroPreview = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_hero_soundwave_1798695264706)
                } else null

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 7.dp)
                        .springPressScale(heroInteraction, 0.985f)
                        .let {
                            if (extra.ultraLiteMode) it else it.shadow(
                                elevation = 12.dp,
                                shape = RoundedCornerShape(28.dp),
                                ambientColor = primary.copy(alpha = 0.40f),
                                spotColor = secondary.copy(alpha = 0.40f)
                            )
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .border(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.45f),
                                    primary.copy(alpha = 0.55f),
                                    secondary.copy(alpha = 0.45f)
                                )
                            ),
                            shape = RoundedCornerShape(28.dp)
                        )
                        .clickable(
                            interactionSource = heroInteraction,
                            indication = null,
                            onClick = {
                                val target = currentTrack ?: tracks.firstOrNull()
                                if (target != null) {
                                    onPlayTrack(target, tracks)
                                }
                            }
                        )
                        .testTag("songs_hero_card")
                ) {
                    // Ambient Liquid Glass soundwave hero backdrop
                    AsyncImage(
                        model = R.drawable.img_hero_soundwave_1798695264706,
                        contentDescription = null,
                        placeholder = heroPreview,
                        error = heroPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(178.dp)
                    )
                    // Deep theme-tinted editorial scrim so foreground text is crisp in EVERY theme
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(178.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF060B18).copy(alpha = 0.86f),
                                        primary.copy(alpha = 0.36f),
                                        Color(0xFF060B18).copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(178.dp)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top badge row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AnimatedEqualizerBars(
                                        isPlaying = isPlaying,
                                        color = if (isPlaying) secondary else Color.White,
                                        height = 12.dp,
                                        barWidth = 2.4.dp
                                    )
                                    Text(
                                        text = if (isPlaying) "NOW PLAYING" else "STUDIO READY",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }

                            val speedInteraction = remember { MutableInteractionSource() }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.44f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .springPressScale(speedInteraction, 0.92f)
                                    .clickable(
                                        interactionSource = speedInteraction,
                                        indication = null,
                                        onClick = onOpenSpeedWheel
                                    )
                                    .testTag("hero_speed_wheel_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Speed,
                                        contentDescription = "Open playback speed wheel",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}×" else "${playbackSpeed}×",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        // Bottom active song info + big glowing transport controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val displayTrack = currentTrack ?: tracks.firstOrNull()
                            if (displayTrack != null) {
                                SongCoverArtView(
                                    track = displayTrack,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .border(
                                            1.5.dp,
                                            Color.White.copy(alpha = 0.4f),
                                            RoundedCornerShape(16.dp)
                                        ),
                                    shape = RoundedCornerShape(16.dp),
                                    targetSizePx = 200
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = displayTrack?.title ?: "Your Sound Library",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (displayTrack != null) {
                                        "${displayTrack.artist} • Played ${displayTrack.playCount}×"
                                    } else {
                                        "Tap Play or add tracks below"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val playInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .springPressScale(playInteraction, 0.88f)
                                        .shadow(12.dp, CircleShape, ambientColor = primary)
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
                                        modifier = Modifier.size(30.dp)
                                    )
                                }

                                val stopInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .springPressScale(stopInteraction, 0.88f)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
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
                                        tint = if (isStopped || currentTrack == null) Color.White.copy(alpha = 0.45f) else extra.dangerColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Speed moved into animated Speed Wheel modal (opened from Hero pill or Full Player)

            // 4. Quick Import Action Tiles (Pick File / Import .txt / Instagram URL)
            item(key = "quick_actions_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickStudioActionCard(
                        icon = Icons.Rounded.AudioFile,
                        label = "Audio File",
                        accent = primary,
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        testTag = "pick_audio_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickStudioActionCard(
                        icon = Icons.Rounded.Description,
                        label = "Import .txt",
                        accent = extra.successColor,
                        onClick = { txtPickerLauncher.launch(arrayOf("text/plain", "*/*")) },
                        testTag = "import_txt_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickStudioActionCard(
                        icon = Icons.Rounded.AddLink,
                        label = "Add URL",
                        accent = extra.dangerColor,
                        onClick = onOpenAddSong,
                        testTag = "add_url_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4b. Folders & Playlists horizontal strip
            item(key = "playlists_heading") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Folders & Playlists",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primary.copy(alpha = 0.14f),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onCreatePlaylist)
                            .testTag("new_folder_header_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Create new folder",
                                tint = primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = primary
                            )
                        }
                    }
                }
            }

            item(key = "playlists_strip") {
                LazyRow(
                    modifier = Modifier.padding(bottom = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    item(key = "new_folder_tile") {
                        NewFolderCard(onClick = onCreatePlaylist)
                    }
                    items(
                        items = playlists,
                        key = { "pl_${it.id}" },
                        contentType = { "playlist_folder" }
                    ) { playlist ->
                        PlaylistFolderCard(
                            playlist = playlist,
                            onClick = { onOpenPlaylist(playlist.id) }
                        )
                    }
                }
            }

            // Permission Banner (if needed)
            if (!hasPermissions) {
                item(key = "scan_prompt") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 7.dp)
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(22.dp),
                                strong = true,
                                accentBorder = primary.copy(alpha = 0.55f)
                            )
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Allow audio access to display all songs from your phone",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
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
                            Text("Allow", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 5. Horizontal Editorial Quick Picks Carousel
            if (featuredTracks.isNotEmpty() && searchQuery.isBlank()) {
                item(key = "featured_heading") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick Picks",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tap to play",
                            style = MaterialTheme.typography.labelMedium,
                            color = primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item(key = "featured_carousel") {
                    LazyRow(
                        modifier = Modifier.padding(bottom = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(
                            items = featuredTracks,
                            key = { "pick_${it.id}" }
                        ) { track ->
                            FeaturedTrackCard(
                                track = track,
                                isPlaying = currentTrack?.id == track.id && isPlaying,
                                isFavorite = favoriteTrackIds.contains(track.id),
                                onClick = { onPlayTrack(track, tracks) }
                            )
                        }
                    }
                }
            }

            // 6. All Songs Heading + Search + Segmented Filter Pills
            item(key = "library_heading") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Library",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${filteredTracks.size} tracks",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item(key = "songs_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search songs, artists...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        focusedContainerColor = extra.glassSurfaceStrong,
                        unfocusedContainerColor = extra.glassSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("songs_search_input")
                )
            }

            item(key = "songs_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 5.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LibraryFilterPill(
                        label = "All (${tracks.size})",
                        selected = activeFilter == TrackFilter.ALL,
                        onClick = { activeFilter = TrackFilter.ALL },
                        testTag = "filter_all"
                    )
                    LibraryFilterPill(
                        label = "Favorites",
                        selected = activeFilter == TrackFilter.FAVORITES,
                        onClick = { activeFilter = TrackFilter.FAVORITES },
                        testTag = "filter_favorites"
                    )
                    LibraryFilterPill(
                        label = "Most Played",
                        selected = activeFilter == TrackFilter.MOST_PLAYED,
                        onClick = { activeFilter = TrackFilter.MOST_PLAYED },
                        testTag = "filter_most_played"
                    )
                }
            }

            // 7. Numbered Songs List (01, 02, 03...)
            if (filteredTracks.isEmpty()) {
                item(key = "empty_songs") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(shape = RoundedCornerShape(22.dp))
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
                            if (isCurrent) onTogglePlayPause() else onPlayTrack(track, filteredTracks)
                        },
                        onToggleFavorite = { onToggleFavorite(track.id) },
                        onEditClick = { onEditTrack(track) },
                        onAddToPlaylistClick = { onAddToPlaylistClick(track) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickStudioActionCard(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .height(82.dp)
            .springPressScale(interaction, 0.94f)
            .liquidGlassSurface(shape = RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TelegramSquircleIcon(
            icon = icon,
            tint = accent,
            size = 34.dp,
            iconSize = 19.dp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FeaturedTrackCard(
    track: Track,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val extra = LocalAppThemeExtra.current
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(140.dp)
            .springPressScale(interaction, 0.95f)
            .liquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                accentBorder = if (isPlaying) primary.copy(alpha = 0.7f) else null,
                elevation = if (isPlaying) 10.dp else 0.dp
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(8.dp)
            .testTag("featured_card_${track.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            SongCoverArtView(
                track = track,
                shape = RoundedCornerShape(14.dp),
                targetSizePx = 320,
                modifier = Modifier.fillMaxSize()
            )
            if (isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(primary.copy(alpha = 0.9f))
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    AnimatedEqualizerBars(
                        isPlaying = true,
                        color = Color.White,
                        height = 12.dp,
                        barWidth = 2.4.dp
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (isPlaying) primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LibraryFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .height(48.dp)
            .springPressScale(interaction, 0.94f)
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) Brush.linearGradient(listOf(primary, secondary))
                else Brush.linearGradient(
                    listOf(
                        LocalAppThemeExtra.current.glassSurfaceStrong,
                        LocalAppThemeExtra.current.glassSurface
                    )
                )
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = RoundedCornerShape(50)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun NewFolderCard(onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val extra = LocalAppThemeExtra.current
    val border = remember(primary) { BorderStroke(1.dp, primary.copy(alpha = 0.4f)) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = extra.glassSurfaceStrong,
        border = border,
        modifier = Modifier
            .width(126.dp)
            .height(68.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("new_folder_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CreateNewFolder,
                    contentDescription = "New Folder",
                    tint = primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "New\nFolder",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = primary,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun PlaylistFolderCard(
    playlist: MusicPlaylist,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val extra = LocalAppThemeExtra.current
    val outline = MaterialTheme.colorScheme.outline
    val border = remember(outline) { BorderStroke(1.dp, outline.copy(alpha = 0.45f)) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = extra.glassSurfaceStrong,
        border = border,
        modifier = Modifier
            .width(156.dp)
            .height(68.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("playlist_card_${playlist.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = playlist.name,
                    tint = primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val count = playlist.trackIds.size
                Text(
                    text = "$count ${if (count == 1) "song" else "songs"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

