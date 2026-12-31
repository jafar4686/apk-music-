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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.model.Track
import com.example.ui.theme.LocalAppThemeExtra

@Composable
fun VinylDiscSleeveView(
    track: Track,
    isPlaying: Boolean,
    playbackSpeed: Float,
    modifier: Modifier = Modifier
) {
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val rotationDegrees = remember(track.id) { mutableFloatStateOf(0f) }
    val ringBorderBrush = remember(primary, secondary) {
        Brush.linearGradient(listOf(primary, secondary))
    }

    LaunchedEffect(isPlaying, playbackSpeed, track.id) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val deltaSec = (frameNanos - lastFrameNanos) / 1_000_000_000f
                    rotationDegrees.floatValue = (rotationDegrees.floatValue + 38f * playbackSpeed * deltaSec) % 360f
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (!extra.ultraLiteMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(16.dp, CircleShape, ambientColor = primary.copy(alpha = 0.45f), spotColor = secondary.copy(alpha = 0.40f), clip = false)
                    .clip(CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Read state strictly inside graphicsLayer so zero recompositions happen per frame
                    rotationZ = rotationDegrees.floatValue
                }
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Cached holographic vinyl grooves (zero per-frame allocations)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val maxR = size.minDimension / 2f
                        val discBrush = Brush.sweepGradient(
                            listOf(
                                Color(0xFF0A0D16),
                                primary.copy(alpha = 0.24f),
                                Color(0xFF0A0D16),
                                secondary.copy(alpha = 0.22f),
                                Color(0xFF0A0D16)
                            )
                        )
                        val rimBrush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.35f), primary.copy(alpha = 0.4f), Color.Transparent)
                        )
                        val strokeGroove = Stroke(width = 1.4f)
                        val strokeRim = Stroke(width = 3f)
                        val grooveFactors = floatArrayOf(0.95f, 0.89f, 0.83f, 0.77f, 0.71f, 0.65f)
                        onDrawBehind {
                            drawCircle(brush = discBrush)
                            for (idx in grooveFactors.indices) {
                                drawCircle(
                                    color = if (idx % 2 == 0) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.05f),
                                    radius = maxR * grooveFactors[idx],
                                    style = strokeGroove
                                )
                            }
                            drawCircle(brush = rimBrush, radius = maxR - 2f, style = strokeRim)
                        }
                    }
            )

            // Center Genuine Album Art Label
            SongCoverArtView(
                track = track,
                shape = CircleShape,
                targetSizePx = 512,
                modifier = Modifier
                    .fillMaxSize(0.58f)
                    .border(width = 3.dp, brush = ringBorderBrush, shape = CircleShape)
            )

            // Center Spindle Cap
            Canvas(modifier = Modifier.size(18.dp)) {
                drawCircle(color = Color(0xFF0A0D16))
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = size.minDimension / 4.2f)
            }
        }
    }
}
