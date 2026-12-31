package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Track

@Composable
fun SongCoverArtView(
    track: Track,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val fallbackRes = track.coverResId ?: R.drawable.img_cover_aurora_pulse_1798695265023
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(id = fallbackRes)
    } else {
        null
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(primary.copy(alpha = 0.28f), secondary.copy(alpha = 0.22f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            !track.albumArtUri.isNullOrBlank() -> {
                AsyncImage(
                    model = track.albumArtUri,
                    contentDescription = "${track.title} cover art",
                    placeholder = previewPainter,
                    error = previewPainter ?: painterResource(id = fallbackRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            track.coverResId != null -> {
                AsyncImage(
                    model = track.coverResId,
                    contentDescription = "${track.title} cover art",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = track.title,
                    tint = primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
