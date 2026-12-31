package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.model.Track

@Composable
fun VinylDiscSleeveView(
    track: Track,
    isPlaying: Boolean,
    playbackSpeed: Float,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    var rotationDegrees by remember(track.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, playbackSpeed, track.id) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val deltaSec = (frameNanos - lastFrameNanos) / 1_000_000_000f
                    rotationDegrees = (rotationDegrees + 38f * playbackSpeed * deltaSec) % 360f
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Stationary outer glow shadow layer (zero per-frame shadow reallocations)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(24.dp, CircleShape, ambientColor = primary.copy(alpha = 0.5f), spotColor = secondary.copy(alpha = 0.45f), clip = false)
                .clip(CircleShape)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = rotationDegrees
                }
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Glossy Holographic Vinyl Grooves
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = size.minDimension / 2f
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color(0xFF0A0D16),
                            primary.copy(alpha = 0.24f),
                            Color(0xFF0A0D16),
                            secondary.copy(alpha = 0.22f),
                            Color(0xFF0A0D16)
                        )
                    )
                )
                listOf(0.95f, 0.89f, 0.83f, 0.77f, 0.71f, 0.65f).forEachIndexed { idx, factor ->
                    drawCircle(
                        color = if (idx % 2 == 0) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.05f),
                        radius = maxR * factor,
                        style = Stroke(width = 1.4f)
                    )
                }
                // Crisp outer specular rim
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.35f), primary.copy(alpha = 0.4f), Color.Transparent)
                    ),
                    radius = maxR - 2f,
                    style = Stroke(width = 3f)
                )
            }

            // Center Genuine Album Art Label
            SongCoverArtView(
                track = track,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxSize(0.58f)
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(listOf(primary, secondary)),
                        shape = CircleShape
                    )
            )

            // Center Spindle Cap
            Canvas(modifier = Modifier.size(18.dp)) {
                drawCircle(color = Color(0xFF0A0D16))
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = size.minDimension / 4.2f)
            }
        }
    }
}
