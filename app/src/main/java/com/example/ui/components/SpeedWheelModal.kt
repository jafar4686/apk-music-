package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppThemeExtra
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val SPEED_WHEEL_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

private fun formatSpeed(speed: Float): String {
    return if (speed % 1f == 0f) {
        String.format(Locale.US, "%.0f×", speed)
    } else {
        String.format(Locale.US, "%.2f×", speed).replace("0×", "×")
    }
}

/**
 * Custom theme-aware animated Rotary Speed Wheel modal.
 * Replaces Google default dialogs and removes speed pills from under the Hero card.
 */
@Composable
fun SpeedWheelModal(
    visible: Boolean,
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val haptics = LocalHapticFeedback.current

    var dragAccumulator by remember { mutableFloatStateOf(currentSpeed) }
    LaunchedEffect(currentSpeed, visible) {
        dragAccumulator = currentSpeed
    }

    val normalizedTarget = ((currentSpeed - 0.5f) / 1.5f).coerceIn(0f, 1f)
    val animatedDial by animateFloatAsState(
        targetValue = normalizedTarget,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "speedWheelDial"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (extra.spec.isDark) 0.64f else 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.86f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(180)),
                exit = scaleOut(targetScale = 0.90f, animationSpec = tween(140)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(30.dp),
                            strong = true,
                            accentBorder = primary,
                            elevation = 20.dp
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                        .testTag("speed_wheel_modal"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TelegramSquircleIcon(
                                icon = Icons.Rounded.Speed,
                                tint = primary,
                                size = 38.dp,
                                iconSize = 20.dp
                            )
                            Column {
                                Text(
                                    text = "Playback Speed",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Drag wheel or tap a preset",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("speed_wheel_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close speed wheel",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Interactive rotary arc speed wheel
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = { dragAccumulator = currentSpeed },
                                    onHorizontalDrag = { _, dragAmount ->
                                        dragAccumulator = (dragAccumulator + dragAmount / 240f).coerceIn(0.5f, 2.0f)
                                        val snapped = (dragAccumulator * 4f).roundToInt() / 4f
                                        if (abs(snapped - currentSpeed) >= 0.24f) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectSpeed(snapped.coerceIn(0.5f, 2.0f))
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 14.dp.toPx()
                            val inset = 22.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            val topLeft = Offset(inset, inset)
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val outerR = (size.minDimension / 2f) - 4.dp.toPx()
                            val innerTickR = outerR - 8.dp.toPx()

                            // Outer tick marks
                            val totalTicks = 24
                            for (i in 0..totalTicks) {
                                val t = i.toFloat() / totalTicks
                                val angleDeg = 135f + t * 270f
                                val rad = angleDeg * (PI.toFloat() / 180f)
                                val isMajor = i % 4 == 0
                                val startR = if (isMajor) innerTickR - 4.dp.toPx() else innerTickR
                                val active = t <= animatedDial + 0.01f
                                drawLine(
                                    color = if (active) primary else primary.copy(alpha = 0.18f),
                                    start = Offset(center.x + cos(rad) * startR, center.y + sin(rad) * startR),
                                    end = Offset(center.x + cos(rad) * outerR, center.y + sin(rad) * outerR),
                                    strokeWidth = if (isMajor) 2.6.dp.toPx() else 1.4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            // Track arc
                            drawArc(
                                color = primary.copy(alpha = 0.14f),
                                startAngle = 135f,
                                sweepAngle = 270f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )

                            // Active gradient arc
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(primary, secondary, primary)
                                ),
                                startAngle = 135f,
                                sweepAngle = (270f * animatedDial).coerceAtLeast(8f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )

                            // Rotary thumb indicator
                            val thumbAngleRad = (135f + animatedDial * 270f) * (PI.toFloat() / 180f)
                            val arcRadius = arcSize.width / 2f
                            val thumbPos = Offset(
                                center.x + cos(thumbAngleRad) * arcRadius,
                                center.y + sin(thumbAngleRad) * arcRadius
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 9.dp.toPx(),
                                center = thumbPos
                            )
                            drawCircle(
                                color = primary,
                                radius = 5.dp.toPx(),
                                center = thumbPos
                            )
                        }

                        // Central live speed readout
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatSpeed(currentSpeed),
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Black,
                                color = primary
                            )
                            Text(
                                text = when {
                                    currentSpeed < 0.99f -> "Slowed / Chill"
                                    currentSpeed > 1.01f -> "Fast / Boosted"
                                    else -> "Normal Speed"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tactile preset pill wheel strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SPEED_WHEEL_OPTIONS.forEach { preset ->
                            val selected = abs(currentSpeed - preset) < 0.05f
                            val pillInteraction = remember { MutableInteractionSource() }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                border = if (selected) {
                                    null
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .springPressScale(pillInteraction, 0.92f)
                                    .clickable(
                                        interactionSource = pillInteraction,
                                        indication = null
                                    ) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectSpeed(preset)
                                    }
                                    .testTag("speed_wheel_option_${preset.toString().replace('.', '_')}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (preset % 1f == 0f) "${preset.toInt()}×" else formatSpeed(preset),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Bottom action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val resetInteraction = remember { MutableInteractionSource() }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .springPressScale(resetInteraction, 0.95f)
                                .clickable(
                                    interactionSource = resetInteraction,
                                    indication = null
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSpeed(1.0f)
                                }
                                .testTag("speed_wheel_reset_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Reset speed",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "  1× Reset",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        val doneInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .springPressScale(doneInteraction, 0.95f)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(primary, secondary)))
                                .clickable(
                                    interactionSource = doneInteraction,
                                    indication = null,
                                    onClick = onDismiss
                                )
                                .testTag("speed_wheel_done_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
