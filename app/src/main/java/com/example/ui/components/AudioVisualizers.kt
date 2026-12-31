package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/**
 * Sleek 4-bar live audio equalizer animation used inside the Hero card,
 * the active song row, and the MiniPlayer.
 */
@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 18.dp,
    barWidth: Dp = 3.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "eqBars")
    val p1 by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq1"
    )
    val p2 by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(510, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq2"
    )
    val p3 by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq3"
    )
    val p4 by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 0.20f,
        animationSpec = infiniteRepeatable(tween(470, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq4"
    )

    val levels = if (isPlaying) listOf(p1, p2, p3, p4) else listOf(0.28f, 0.45f, 0.32f, 0.24f)

    Row(
        modifier = modifier.height(height),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        levels.forEach { frac ->
            Canvas(
                modifier = Modifier
                    .width(barWidth)
                    .height(height * frac)
                    .clip(RoundedCornerShape(50))
            ) {
                drawRoundRect(
                    color = color,
                    cornerRadius = CornerRadius(size.width / 2f, size.width / 2f),
                    size = this.size
                )
            }
        }
    }
}

/**
 * Interactive pill-bar waveform scrubber for the Full Player.
 * Smoothly fills bars with the active theme gradient and lets users tap or drag to seek.
 */
@Composable
fun LiveWaveformScrubber(
    trackSeed: String,
    progress: Float,
    isPlaying: Boolean,
    onProgressChange: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.26f)

    val barHeights = remember(trackSeed) {
        val seed = trackSeed.hashCode()
        List(38) { idx ->
            val t = idx.toFloat() / 37f
            val wave1 = abs(sin(t * 9.4f + (seed % 11) * 0.4f))
            val wave2 = abs(sin(t * 21.3f + (seed % 7) * 0.9f))
            val envelope = 0.45f + 0.55f * sin(t * Math.PI.toFloat())
            (0.24f + (wave1 * 0.52f + wave2 * 0.24f) * envelope).coerceIn(0.22f, 1f)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onProgressChange(frac)
                    onSeekFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = { onSeekFinished() },
                    onDragCancel = { onSeekFinished() },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onProgressChange(frac)
                    }
                )
            }
            .testTag("full_player_seekbar")
    ) {
        val totalBars = barHeights.size
        val step = size.width / totalBars
        val barWidth = (step * 0.56f).coerceAtLeast(2.5.dp.toPx())
        val activeBrush = Brush.verticalGradient(listOf(secondary, primary))
        val clampedProgress = progress.coerceIn(0f, 1f)
        val playheadX = clampedProgress * size.width

        barHeights.forEachIndexed { idx, baseHeight ->
            val x = idx * step + (step - barWidth) / 2f
            val barCenter = x + barWidth / 2f
            val isFilled = barCenter <= playheadX
            val distanceFromPlayhead = abs(barCenter - playheadX) / step
            val proximityBoost = if (isPlaying && distanceFromPlayhead < 2.2f) {
                1f + (1f - distanceFromPlayhead / 2.2f) * 0.14f
            } else {
                1f
            }
            val barH = (size.height * baseHeight * proximityBoost).coerceAtMost(size.height * 0.94f)
            val topY = (size.height - barH) / 2f

            if (isFilled) {
                drawRoundRect(
                    brush = activeBrush,
                    topLeft = Offset(x, topY),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            } else {
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset(x, topY),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }

        // Crisp glowing playhead pill line
        drawRoundRect(
            color = Color.White,
            topLeft = Offset((playheadX - 1.5.dp.toPx()).coerceIn(0f, size.width - 3.dp.toPx()), 2.dp.toPx()),
            size = Size(3.dp.toPx(), size.height - 4.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
}
