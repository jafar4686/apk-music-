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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAppThemeExtra
import kotlin.math.abs
import kotlin.math.sin

/**
 * Draw-phase-only 4-bar equalizer animation. Zero layout/measure passes per frame,
 * and completely pauses infinite transitions when stopped or in Ultra-Smooth mode.
 */
@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 18.dp,
    barWidth: Dp = 3.dp,
    modifier: Modifier = Modifier
) {
    val extra = LocalAppThemeExtra.current
    val gap = 2.5.dp
    val totalWidth = barWidth * 4 + gap * 3

    val animate = isPlaying && !extra.ultraLiteMode
    val animatedStates: List<State<Float>>? = if (animate) {
        val infinite = rememberInfiniteTransition(label = "eqBars")
        listOf(
            infinite.animateFloat(
                initialValue = 0.25f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq1"
            ),
            infinite.animateFloat(
                initialValue = 0.85f,
                targetValue = 0.22f,
                animationSpec = infiniteRepeatable(tween(510, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq2"
            ),
            infinite.animateFloat(
                initialValue = 0.35f,
                targetValue = 0.96f,
                animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq3"
            ),
            infinite.animateFloat(
                initialValue = 0.65f,
                targetValue = 0.20f,
                animationSpec = infiniteRepeatable(tween(470, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq4"
            )
        )
    } else {
        null
    }

    val staticLevels = if (isPlaying) STATIC_PLAYING_LEVELS else STATIC_IDLE_LEVELS

    Canvas(
        modifier = modifier
            .width(totalWidth)
            .height(height)
    ) {
        val w = barWidth.toPx()
        val g = gap.toPx()
        val cr = CornerRadius(w / 2f, w / 2f)
        for (i in 0 until 4) {
            val frac = animatedStates?.get(i)?.value ?: staticLevels[i]
            val barH = (size.height * frac).coerceAtLeast(w)
            drawRoundRect(
                color = color,
                topLeft = Offset(x = i * (w + g), y = size.height - barH),
                size = Size(w, barH),
                cornerRadius = cr
            )
        }
    }
}

private val STATIC_PLAYING_LEVELS = floatArrayOf(0.55f, 0.92f, 0.68f, 0.42f)
private val STATIC_IDLE_LEVELS = floatArrayOf(0.28f, 0.45f, 0.32f, 0.24f)

/**
 * Interactive pill-bar waveform scrubber for the Full Player.
 * Smoothly fills bars with the cached active theme gradient and lets users tap or drag to seek.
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
    val activeBrush = remember(secondary, primary) {
        Brush.verticalGradient(listOf(secondary, primary))
    }

    val barHeights = remember(trackSeed) {
        val seed = trackSeed.hashCode()
        FloatArray(38) { idx ->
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
        val cr = CornerRadius(barWidth / 2f, barWidth / 2f)
        val clampedProgress = progress.coerceIn(0f, 1f)
        val playheadX = clampedProgress * size.width

        for (idx in 0 until totalBars) {
            val baseHeight = barHeights[idx]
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
                    cornerRadius = cr
                )
            } else {
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset(x, topY),
                    size = Size(barWidth, barH),
                    cornerRadius = cr
                )
            }
        }

        // Crisp glowing playhead pill line
        val pillW = 3.dp.toPx()
        drawRoundRect(
            color = Color.White,
            topLeft = Offset((playheadX - pillW / 2f).coerceIn(0f, size.width - pillW), 2.dp.toPx()),
            size = Size(pillW, size.height - 4.dp.toPx()),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
}
