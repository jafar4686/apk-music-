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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.Track

@Composable
fun SongCoverArtView(
    track: Track,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    targetSizePx: Int = 256
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val fallbackRes = track.coverResId ?: R.drawable.img_cover_aurora_pulse_1798695265023
    val isPreview = LocalInspectionMode.current
    val previewPainter = if (isPreview) painterResource(id = fallbackRes) else null
    val fallbackBg = remember(primary) { primary.copy(alpha = 0.16f) }

    val imageModel = remember(track.albumArtUri, track.coverResId, fallbackRes, targetSizePx, isPreview) {
        if (isPreview) {
            track.coverResId ?: fallbackRes
        } else {
            val data: Any? = when {
                !track.albumArtUri.isNullOrBlank() -> track.albumArtUri
                track.coverResId != null -> track.coverResId
                else -> null
            }
            data?.let {
                ImageRequest.Builder(context)
                    .data(it)
                    .size(targetSizePx)
                    .crossfade(false)
                    .allowHardware(true)
                    .error(fallbackRes)
                    .build()
            }
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fallbackBg),
        contentAlignment = Alignment.Center
    ) {
        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = "${track.title} cover art",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = track.title,
                tint = primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
