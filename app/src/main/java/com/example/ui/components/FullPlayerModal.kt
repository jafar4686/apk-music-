package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextAlign
import com.example.model.PlaybackPositionState
import com.example.model.PlaybackState
import com.example.model.RepeatMode as PlayerRepeatMode
import com.example.model.parseLyrics
import com.example.ui.formatDuration
import com.example.ui.theme.LocalAppThemeExtra
import kotlinx.coroutines.flow.StateFlow

private enum class PlayerStageMode {
    ART,
    VINYL,
    LYRICS
}

@Composable
fun FullPlayerModal(
    playbackState: PlaybackState,
    positionFlow: StateFlow<PlaybackPositionState>,
    playbackSpeed: Float,
    totalPlayCount: Int,
    isFavorite: Boolean,
    trackLyrics: String = "",
    onOpenSpeedWheel: () -> Unit,
    onEditTrack: () -> Unit,
    onEditLyrics: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    var stageMode by remember { mutableStateOf(PlayerStageMode.ART) }

    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1.0f else 0.90f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "fullPlayerArtScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(extra.bgGradientBottom),
        contentAlignment = Alignment.TopCenter
    ) {
        // Lightweight GPU-friendly ambient mood layer (no expensive real-time blur!)
        SongCoverArtView(
            track = track,
            shape = RoundedCornerShape(0.dp),
            targetSizePx = 320,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (extra.ultraLiteMode) 0.08f else if (extra.spec.isDark) 0.16f else 0.09f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            extra.bgGradientTop.copy(alpha = 0.78f),
                            extra.bgGradientBottom.copy(alpha = 0.90f),
                            extra.bgGradientBottom.copy(alpha = 0.98f)
                        )
                    )
                )
        )
        if (!extra.ultraLiteMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val glowTop = Brush.radialGradient(
                            listOf(primary.copy(alpha = 0.25f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.30f),
                            radius = size.width * 0.68f
                        )
                        val glowSide = Brush.radialGradient(
                            listOf(secondary.copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(size.width * 0.78f, size.height * 0.66f),
                            radius = size.width * 0.54f
                        )
                        onDrawBehind {
                            drawCircle(
                                brush = glowTop,
                                radius = size.width * 0.68f,
                                center = Offset(size.width * 0.5f, size.height * 0.30f)
                            )
                            drawCircle(
                                brush = glowSide,
                                radius = size.width * 0.54f,
                                center = Offset(size.width * 0.78f, size.height * 0.66f)
                            )
                        }
                    }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Drag-to-dismiss handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var totalDrag = 0f
                        detectVerticalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onDragEnd = {
                                if (totalDrag > 90f) onClose()
                            },
                            onVerticalDrag = { _, dragAmount ->
                                totalDrag += dragAmount
                            }
                        )
                    }
                    .padding(top = 2.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f))
                )
            }

            // Top header with close button, Now Playing title, & Artwork/Vinyl switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .liquidGlassSurface(shape = CircleShape, strong = true)
                        .clickable(onClick = onClose)
                        .testTag("full_player_close"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = primary
                    )
                    Text(
                        text = "Library Plays: $totalPlayCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Segmented Artwork vs Vinyl vs Lyrics toggle
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .liquidGlassSurface(shape = CircleShape, strong = true)
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModeIconChip(
                        icon = Icons.Rounded.Image,
                        contentDescription = "Album art mode",
                        selected = stageMode == PlayerStageMode.ART,
                        onClick = { stageMode = PlayerStageMode.ART },
                        testTag = "full_player_mode_art"
                    )
                    ModeIconChip(
                        icon = Icons.Rounded.Album,
                        contentDescription = "Vinyl disc mode",
                        selected = stageMode == PlayerStageMode.VINYL,
                        onClick = { stageMode = PlayerStageMode.VINYL },
                        testTag = "full_player_mode_vinyl"
                    )
                    ModeIconChip(
                        icon = Icons.Rounded.Lyrics,
                        contentDescription = "Lyrics mode",
                        selected = stageMode == PlayerStageMode.LYRICS,
                        onClick = { stageMode = PlayerStageMode.LYRICS },
                        testTag = "full_player_mode_lyrics"
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Hero Artwork Showcase OR Spinning Holographic Vinyl Disc OR Live Lyrics
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (stageMode == PlayerStageMode.LYRICS) 0.96f else 0.84f)
                    .aspectRatio(if (stageMode == PlayerStageMode.LYRICS) 0.94f else 1f),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = stageMode,
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.78f))) togetherWith
                            (fadeOut(tween(150)) + scaleOut(targetScale = 0.94f))
                    },
                    label = "artVsVinylVsLyrics"
                ) { mode ->
                    when (mode) {
                        PlayerStageMode.LYRICS -> {
                            LyricsStageCard(
                                rawLyrics = trackLyrics,
                                positionFlow = positionFlow,
                                onEditLyrics = onEditLyrics,
                                onSeek = onSeek,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        PlayerStageMode.VINYL -> {
                            VinylDiscSleeveView(
                                track = track,
                                isPlaying = playbackState.isPlaying,
                                playbackSpeed = playbackSpeed,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            )
                        }

                        PlayerStageMode.ART -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scale(artScale)
                                    .let {
                                        if (extra.ultraLiteMode) it else it.shadow(
                                            elevation = if (playbackState.isPlaying) 14.dp else 6.dp,
                                            shape = RoundedCornerShape(32.dp),
                                            ambientColor = primary.copy(alpha = 0.55f),
                                            spotColor = secondary.copy(alpha = 0.45f)
                                        )
                                    }
                                    .clip(RoundedCornerShape(32.dp))
                                    .border(
                                        width = 1.6.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.55f),
                                                primary.copy(alpha = 0.55f),
                                                secondary.copy(alpha = 0.45f)
                                            )
                                        ),
                                        shape = RoundedCornerShape(32.dp)
                                    )
                            ) {
                                SongCoverArtView(
                                    track = track,
                                    shape = RoundedCornerShape(32.dp),
                                    targetSizePx = 720,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Track Info Row + Heart Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} • ${track.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AnimatedEqualizerBars(
                                isPlaying = playbackState.isPlaying,
                                color = primary,
                                height = 12.dp,
                                barWidth = 2.4.dp
                            )
                            Text(
                                text = "Played ${track.playCount} ${if (track.playCount == 1) "time" else "times"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val folderInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .springPressScale(folderInteraction, 0.88f)
                            .liquidGlassSurface(shape = CircleShape, strong = true)
                            .clickable(
                                interactionSource = folderInteraction,
                                indication = null,
                                onClick = onAddToPlaylist
                            )
                            .testTag("full_player_add_to_folder"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = "Add song to folder",
                            tint = primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    val editInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .springPressScale(editInteraction, 0.88f)
                            .liquidGlassSurface(shape = CircleShape, strong = true)
                            .clickable(
                                interactionSource = editInteraction,
                                indication = null,
                                onClick = onEditTrack
                            )
                            .testTag("full_player_edit_track"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit song title and artist",
                            tint = primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    val favInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .springPressScale(favInteraction, 0.86f)
                            .liquidGlassSurface(
                                shape = CircleShape,
                                strong = true,
                                accentBorder = if (isFavorite) primary.copy(alpha = 0.65f) else null
                            )
                            .clickable(
                                interactionSource = favInteraction,
                                indication = null,
                                onClick = onToggleFavorite
                            )
                            .testTag("full_player_favorite"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "Unfavorite" else "Favorite",
                            tint = if (isFavorite) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Interactive Waveform Scrubber
            FullPlayerWaveformSection(
                trackId = track.id,
                isPlaying = playbackState.isPlaying,
                positionFlow = positionFlow,
                onSeek = onSeek
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Floating Liquid Glass Transport Console
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(30.dp),
                        strong = true,
                        elevation = 14.dp
                    )
                    .padding(horizontal = 14.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Shuffle with active indicator dot
                    Box(contentAlignment = Alignment.BottomCenter) {
                        IconButton(
                            onClick = onToggleShuffle,
                            modifier = Modifier.testTag("full_player_shuffle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (playbackState.shuffleEnabled) primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (playbackState.shuffleEnabled) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(primary)
                            )
                        }
                    }

                    // Previous
                    val prevInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .springPressScale(prevInteraction, 0.88f)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            .clickable(
                                interactionSource = prevInteraction,
                                indication = null,
                                onClick = onPrevious
                            )
                            .testTag("full_player_prev"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    // Massive Glowing Play / Pause Orb
                    val playInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .springPressScale(playInteraction, 0.90f)
                            .let {
                                if (extra.ultraLiteMode) it else it.shadow(
                                    elevation = if (playbackState.isPlaying) 14.dp else 6.dp,
                                    shape = CircleShape,
                                    ambientColor = primary,
                                    spotColor = secondary
                                )
                            }
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(primary, secondary)))
                            .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = null,
                                onClick = onTogglePlayPause
                            )
                            .testTag("full_player_play_pause"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(42.dp)
                        )
                    }

                    // Next
                    val nextInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .springPressScale(nextInteraction, 0.88f)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            .clickable(
                                interactionSource = nextInteraction,
                                indication = null,
                                onClick = onNext
                            )
                            .testTag("full_player_next"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    // Repeat with active indicator dot
                    Box(contentAlignment = Alignment.BottomCenter) {
                        IconButton(
                            onClick = onToggleRepeat,
                            modifier = Modifier.testTag("full_player_repeat")
                        ) {
                            val repeatIcon = when (playbackState.repeatMode) {
                                PlayerRepeatMode.ONE -> Icons.Rounded.RepeatOne
                                else -> Icons.Rounded.Repeat
                            }
                            val repeatTint = when (playbackState.repeatMode) {
                                PlayerRepeatMode.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
                                PlayerRepeatMode.ALL, PlayerRepeatMode.ONE -> primary
                            }
                            Icon(
                                imageVector = repeatIcon,
                                contentDescription = "Repeat mode: ${playbackState.repeatMode.name}",
                                tint = repeatTint
                            )
                        }
                        if (playbackState.repeatMode != PlayerRepeatMode.OFF) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(primary)
                            )
                        }
                    }
                }

                // Stop button + Speed control row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val stopInteraction = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (playbackState.isStopped) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        else extra.dangerColor.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (playbackState.isStopped) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            else extra.dangerColor.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .springPressScale(stopInteraction, 0.92f)
                            .clickable(
                                interactionSource = stopInteraction,
                                indication = null,
                                onClick = onStop
                            )
                            .testTag("full_player_stop")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop",
                                tint = if (playbackState.isStopped) MaterialTheme.colorScheme.onSurfaceVariant else extra.dangerColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Stop",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (playbackState.isStopped) MaterialTheme.colorScheme.onSurfaceVariant else extra.dangerColor
                            )
                        }
                    }

                    val wheelInteraction = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = primary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .springPressScale(wheelInteraction, 0.94f)
                            .clickable(
                                interactionSource = wheelInteraction,
                                indication = null,
                                onClick = onOpenSpeedWheel
                            )
                            .testTag("full_player_speed_wheel_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Open speed wheel",
                                tint = primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Speed Wheel • ${if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}×" else "${playbackSpeed}×"}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ModeIconChip(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (selected) primary.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun FullPlayerWaveformSection(
    trackId: String,
    isPlaying: Boolean,
    positionFlow: StateFlow<PlaybackPositionState>,
    onSeek: (Long) -> Unit
) {
    val position by positionFlow.collectAsStateWithLifecycle()
    val duration = position.durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragPosition by remember { mutableFloatStateOf(0f) }

    val progress = if (isDragging) {
        dragPosition
    } else {
        (position.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LiveWaveformScrubber(
            trackSeed = trackId,
            progress = progress,
            isPlaying = isPlaying,
            onProgressChange = { frac ->
                isDragging = true
                dragPosition = frac
            },
            onSeekFinished = {
                isDragging = false
                onSeek((dragPosition * duration).toLong())
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val displayedPosMs = if (isDragging) (dragPosition * duration).toLong() else position.currentPositionMs
            Text(
                text = formatDuration(displayedPosMs),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = formatDuration(position.durationMs),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LyricsStageCard(
    rawLyrics: String,
    positionFlow: StateFlow<PlaybackPositionState>,
    onEditLyrics: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val lines = remember(rawLyrics) { parseLyrics(rawLyrics) }
    val hasSynced = remember(lines) { lines.any { it.timeMs != null } }
    val position by positionFlow.collectAsStateWithLifecycle()

    val activeIndex = remember(position.currentPositionMs, lines, hasSynced) {
        if (!hasSynced) -1
        else lines.indexOfLast { line ->
            val t = line.timeMs
            t != null && t <= position.currentPositionMs + 250L
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && activeIndex < lines.size) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .liquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                strong = true,
                accentBorder = primary.copy(alpha = 0.45f)
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("full_player_lyrics_card"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (hasSynced) "Synced Lyrics" else "Lyrics",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = primary
                )
            }
            Surface(
                shape = CircleShape,
                color = primary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onEditLyrics)
                    .testTag("full_player_edit_lyrics_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit lyrics",
                        tint = primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (lines.isEmpty()) "Add" else "Edit",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (lines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = primary.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "No lyrics added yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Paste lyrics or add [00:15] timestamps to highlight lines live as the song plays.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = CircleShape,
                        color = primary,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEditLyrics)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Add / Paste Lyrics",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                itemsIndexed(lines, key = { idx, line -> "${idx}_${line.timeMs}" }) { idx, line ->
                    val isActive = idx == activeIndex
                    val clickableLine = line.timeMs != null
                    Text(
                        text = line.text,
                        style = if (isActive) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                        color = when {
                            isActive -> primary
                            !hasSynced -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = clickableLine) {
                                line.timeMs?.let(onSeek)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

