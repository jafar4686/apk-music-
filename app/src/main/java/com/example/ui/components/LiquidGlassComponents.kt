package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.TopDownloadBannerState
import com.example.ui.theme.AtmosphereStyle
import com.example.ui.theme.LocalAppThemeExtra
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Adds a silky iOS / Telegram spring scale bounce when pressed.
 */
fun Modifier.springPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "springPressScale"
    )
    this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Renders either a luminous translucent Liquid Glass surface or a crisp solid elevated M3 card,
 * automatically respecting the user's Liquid Glass Mode toggle.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(22.dp),
    strong: Boolean = false,
    accentBorder: Color? = null,
    elevation: Dp = 0.dp
): Modifier = composed {
    val extra = LocalAppThemeExtra.current
    val outlineColor = MaterialTheme.colorScheme.outline
    val fillColor = if (strong) extra.glassSurfaceStrong else extra.glassSurface
    val borderBrush = remember(accentBorder, extra.liquidGlassEnabled, extra.glassBorderTop, extra.glassBorderBottom, outlineColor) {
        if (accentBorder != null) {
            Brush.linearGradient(
                listOf(
                    accentBorder.copy(alpha = 0.75f),
                    extra.glassBorderTop.copy(alpha = 0.45f),
                    accentBorder.copy(alpha = 0.30f)
                )
            )
        } else if (extra.liquidGlassEnabled) {
            Brush.linearGradient(
                listOf(extra.glassBorderTop, extra.glassBorderBottom)
            )
        } else {
            Brush.linearGradient(
                listOf(
                    outlineColor.copy(alpha = 0.6f),
                    outlineColor.copy(alpha = 0.45f)
                )
            )
        }
    }
    val borderWidth = if (accentBorder != null) 1.4.dp else 1.dp

    val base = if (elevation > 0.dp && !extra.ultraLiteMode) {
        this.shadow(
            elevation = (elevation * 0.65f).coerceAtMost(12.dp),
            shape = shape,
            ambientColor = extra.accentGlow,
            spotColor = extra.accentGlow
        )
    } else {
        this
    }

    val backgroundModifier = if (extra.liquidGlassEnabled && !extra.ultraLiteMode) {
        val fillBrush = remember(fillColor) {
            Brush.verticalGradient(
                listOf(
                    fillColor.copy(alpha = (fillColor.alpha + 0.08f).coerceAtMost(0.95f)),
                    fillColor
                )
            )
        }
        Modifier.background(
            brush = fillBrush,
            shape = shape
        )
    } else {
        Modifier.background(
            color = if (extra.ultraLiteMode && extra.liquidGlassEnabled) {
                fillColor.copy(alpha = (fillColor.alpha + 0.14f).coerceAtMost(0.96f))
            } else {
                fillColor
            },
            shape = shape
        )
    }

    base
        .clip(shape)
        .then(backgroundModifier)
        .border(width = borderWidth, brush = borderBrush, shape = shape)
}

@Composable
fun TelegramSquircleIcon(
    icon: ImageVector,
    tint: Color,
    backgroundColor: Color = tint.copy(alpha = 0.16f),
    size: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val bgBrush = remember(backgroundColor) {
        Brush.linearGradient(
            listOf(
                backgroundColor.copy(alpha = (backgroundColor.alpha + 0.12f).coerceAtMost(1f)),
                backgroundColor
            )
        )
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(bgBrush),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

private data class AmbientParticle(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val driftAmp: Float,
    val phase: Float,
    val alpha: Float
)

/**
 * Full-screen theme backdrop with breathing Liquid Glass glow orbs and smooth
 * GPU-friendly Canvas atmosphere effects for Winter Snow, Christmas, Halloween, and Sunset.
 */
@Composable
fun ThemeAtmosphereBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val extra = LocalAppThemeExtra.current
    val atmosphere = extra.spec.atmosphere
    val showAnimatedBackdrop = !extra.ultraLiteMode && (extra.liquidGlassEnabled || atmosphere != AtmosphereStyle.NONE)

    val bgBrush = remember(extra.bgGradientTop, extra.bgGradientBottom) {
        Brush.verticalGradient(listOf(extra.bgGradientTop, extra.bgGradientBottom))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        if (showAnimatedBackdrop) {
            // Static GPU-cached radial glow backdrop (zero per-frame gradient shader rebuilds!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val glow1 = Brush.radialGradient(
                            colors = listOf(extra.accentGlow, Color.Transparent),
                            center = Offset(w * 0.16f, h * 0.14f),
                            radius = w * 0.72f
                        )
                        val glow2 = Brush.radialGradient(
                            colors = listOf(extra.secondaryGlow, Color.Transparent),
                            center = Offset(w * 0.88f, h * 0.48f),
                            radius = w * 0.68f
                        )
                        val glow3 = Brush.radialGradient(
                            colors = listOf(extra.accentGlow.copy(alpha = extra.accentGlow.alpha * 0.55f), Color.Transparent),
                            center = Offset(w * 0.42f, h * 0.90f),
                            radius = w * 0.60f
                        )
                        onDrawBehind {
                            drawCircle(brush = glow1, radius = w * 0.72f, center = Offset(w * 0.16f, h * 0.14f))
                            drawCircle(brush = glow2, radius = w * 0.68f, center = Offset(w * 0.88f, h * 0.48f))
                            drawCircle(brush = glow3, radius = w * 0.60f, center = Offset(w * 0.42f, h * 0.90f))
                        }
                    }
            )

            if (atmosphere != AtmosphereStyle.NONE && atmosphere != AtmosphereStyle.AURORA) {
                AnimatedParticlesLayer(atmosphere = atmosphere)
            }
        }

        content()
    }
}

@Composable
private fun AnimatedParticlesLayer(atmosphere: AtmosphereStyle) {
    val particles = remember {
        val rng = Random(2026)
        List(16) {
            AmbientParticle(
                xFraction = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.45f + rng.nextFloat() * 0.75f,
                radiusDp = 1.6f + rng.nextFloat() * 2.8f,
                driftAmp = 10f + rng.nextFloat() * 16f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                alpha = 0.25f + rng.nextFloat() * 0.50f
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "atmosphereParticles")
    val driftPhase = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "driftPhase"
    )
    val twinklePhase = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinklePhase"
    )

    // Cache static wire path and bulb colors outside onDraw
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val bulbs = 9
                val wirePath = Path().apply {
                    moveTo(0f, h * 0.055f)
                    for (i in 1..bulbs) {
                        val t = i.toFloat() / bulbs
                        val sag = sin(t * PI.toFloat()) * 22.dp.toPx()
                        lineTo(t * w, h * 0.055f + sag)
                    }
                }
                val wireStroke = Stroke(width = 1.4.dp.toPx())
                val bulbColors = listOf(Color(0xFFEF4444), Color(0xFFFBBF24), Color(0xFF34D399))
                val snowColor = Color(0xFFE0F2FE)
                val xmasSnow = Color(0xFFFFFBEB)
                val batPath = Path()
                val dpScale = density

                onDrawBehind {
                    val drift = driftPhase.value
                    val twinkle = twinklePhase.value
                    val twoPi = 2f * PI.toFloat()

                    when (atmosphere) {
                        AtmosphereStyle.SNOW -> {
                            for (i in particles.indices) {
                                val p = particles[i]
                                val yNorm = (p.yOffset + drift * p.speed) % 1f
                                val x = p.xFraction * w + sin(drift * twoPi * p.speed + p.phase) * p.driftAmp
                                drawCircle(
                                    color = snowColor.copy(alpha = p.alpha * 0.68f),
                                    radius = p.radiusDp * dpScale,
                                    center = Offset(x, yNorm * h)
                                )
                            }
                        }

                        AtmosphereStyle.CHRISTMAS -> {
                            for (i in particles.indices) {
                                val p = particles[i]
                                val yNorm = (p.yOffset + drift * p.speed * 0.75f) % 1f
                                val x = p.xFraction * w + sin(drift * twoPi + p.phase) * p.driftAmp * 0.8f
                                drawCircle(
                                    color = xmasSnow.copy(alpha = p.alpha * 0.52f),
                                    radius = p.radiusDp * 0.85f * dpScale,
                                    center = Offset(x, yNorm * h)
                                )
                            }
                            drawPath(
                                path = wirePath,
                                color = Color(0xFF34D399).copy(alpha = 0.22f),
                                style = wireStroke
                            )
                            for (i in 1 until bulbs) {
                                val t = i.toFloat() / bulbs
                                val bx = t * w
                                val by = h * 0.055f + sin(t * PI.toFloat()) * 22f * dpScale
                                val pulse = if (i % 2 == 0) 0.55f + 0.45f * twinkle else 1f - 0.45f * twinkle
                                val color = bulbColors[i % bulbColors.size]
                                drawCircle(
                                    color = color.copy(alpha = 0.24f * pulse),
                                    radius = 12f * dpScale,
                                    center = Offset(bx, by)
                                )
                                drawCircle(
                                    color = color.copy(alpha = 0.90f * pulse),
                                    radius = 3.2f * dpScale,
                                    center = Offset(bx, by)
                                )
                            }
                        }

                        AtmosphereStyle.HALLOWEEN -> {
                            for (idx in particles.indices) {
                                val p = particles[idx]
                                val yNorm = 1f - ((p.yOffset + drift * p.speed * 0.7f) % 1f)
                                val x = p.xFraction * w + cos(drift * twoPi + p.phase) * p.driftAmp
                                val emberColor = if (idx % 3 == 0) Color(0xFFA855F7) else Color(0xFFFF6B00)
                                drawCircle(
                                    color = emberColor.copy(alpha = p.alpha * 0.46f * (0.65f + 0.35f * twinkle)),
                                    radius = p.radiusDp * 0.9f * dpScale,
                                    center = Offset(x, yNorm * h)
                                )
                            }
                            for (bIdx in 0 until 2) {
                                val bx = (((drift * (0.4f + bIdx * 0.14f) + bIdx * 0.38f) % 1.2f) - 0.1f) * w
                                val by = h * (0.09f + bIdx * 0.06f) + sin(drift * 6f * PI.toFloat() + bIdx) * 14f * dpScale
                                val wingFlap = sin(drift * 24f * PI.toFloat() + bIdx * 2f) * 6f * dpScale
                                val s = (10 + bIdx * 2) * dpScale
                                batPath.reset()
                                batPath.moveTo(bx, by)
                                batPath.quadraticTo(bx - s * 0.8f, by - s * 0.6f + wingFlap, bx - s * 1.5f, by + wingFlap)
                                batPath.quadraticTo(bx - s * 0.7f, by + s * 0.15f, bx, by + s * 0.35f)
                                batPath.quadraticTo(bx + s * 0.7f, by + s * 0.15f, bx + s * 1.5f, by + wingFlap)
                                batPath.quadraticTo(bx + s * 0.8f, by - s * 0.6f + wingFlap, bx, by)
                                batPath.close()
                                drawPath(
                                    path = batPath,
                                    color = Color(0xFF0A0510).copy(alpha = 0.55f)
                                )
                            }
                        }

                        AtmosphereStyle.EMBERS -> {
                            for (idx in particles.indices) {
                                val p = particles[idx]
                                val yNorm = 1f - ((p.yOffset + drift * p.speed * 0.6f) % 1f)
                                val x = p.xFraction * w + sin(drift * twoPi + p.phase) * p.driftAmp
                                val c = if (idx % 2 == 0) Color(0xFFF59E0B) else Color(0xFFFB7185)
                                drawCircle(
                                    color = c.copy(alpha = p.alpha * 0.42f),
                                    radius = p.radiusDp * 0.85f * dpScale,
                                    center = Offset(x, yNorm * h)
                                )
                            }
                        }

                        AtmosphereStyle.SAKURA -> {
                            for (idx in particles.indices) {
                                val p = particles[idx]
                                val yNorm = (p.yOffset + drift * p.speed * 0.55f) % 1f
                                val sway = sin(drift * twoPi * p.speed + p.phase) * p.driftAmp * 1.4f
                                val x = p.xFraction * w + sway
                                val y = yNorm * h
                                val r = p.radiusDp * 1.25f * dpScale
                                val petalColor = if (idx % 3 == 0) Color(0xFFFFB4A2) else Color(0xFFFF7EB6)
                                drawOval(
                                    color = petalColor.copy(alpha = p.alpha * 0.55f),
                                    topLeft = Offset(x - r, y - r * 0.6f),
                                    size = androidx.compose.ui.geometry.Size(r * 2f, r * 1.15f)
                                )
                            }
                        }

                        AtmosphereStyle.AURORA, AtmosphereStyle.NONE -> Unit
                    }
                }
            }
    )
}

/**
 * Telegram / iOS-style floating Liquid Glass bottom pill navigation bar
 * with spring-animated sliding capsule indicator and safe bottom WindowInsets.
 */
@Composable
fun TelegramFloatingNavBar(
    isSoundSelected: Boolean,
    downloadBadgeCount: Int,
    onSelectSound: () -> Unit,
    onSelectSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(62.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(31.dp),
                    strong = true,
                    elevation = 14.dp
                )
                .padding(5.dp)
        ) {
            val pillWidth = maxWidth / 2
            val indicatorOffset by animateDpAsState(
                targetValue = if (isSoundSelected) 0.dp else pillWidth,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "navPillOffset"
            )

            // Animated sliding active capsule
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(pillWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                primary.copy(alpha = if (extra.liquidGlassEnabled) 0.24f else 0.16f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = if (extra.liquidGlassEnabled) 0.18f else 0.10f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = primary.copy(alpha = if (extra.liquidGlassEnabled) 0.36f else 0.18f),
                        shape = RoundedCornerShape(26.dp)
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                NavPillTab(
                    icon = Icons.Rounded.MusicNote,
                    label = "Sound",
                    selected = isSoundSelected,
                    badgeCount = 0,
                    onClick = onSelectSound,
                    testTag = "nav_sound_button",
                    modifier = Modifier.weight(1f)
                )
                NavPillTab(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    selected = !isSoundSelected,
                    badgeCount = downloadBadgeCount,
                    onClick = onSelectSettings,
                    testTag = "nav_settings_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NavPillTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "navTabColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 0.96f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "navIconScale"
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .springPressScale(interactionSource, 0.93f)
            .clip(RoundedCornerShape(26.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier
                    .size(22.dp)
                    .scale(iconScale)
            )
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 8.dp, y = (-5).dp)
                ) {
                    Text(
                        text = badgeCount.coerceAtMost(99).toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1
        )
    }
}

/**
 * Floating iOS Dynamic-Island / Telegram-style top notification banner that pops down
 * whenever downloads are added, active, or completed. Tapping opens Downloads directly.
 */
@Composable
fun TopDownloadBanner(
    banner: TopDownloadBannerState?,
    onOpenDownloads: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalAppThemeExtra.current

    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically(
            initialOffsetY = { -it - 40 },
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(animationSpec = tween(200)),
        exit = slideOutVertically(
            targetOffsetY = { -it - 40 },
            animationSpec = tween(220)
        ) + fadeOut(animationSpec = tween(180)),
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        val current = banner ?: return@AnimatedVisibility
        val accent = when {
            current.isError -> extra.dangerColor
            current.isCompleted -> extra.successColor
            else -> MaterialTheme.colorScheme.primary
        }
        val interactionSource = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .springPressScale(interactionSource, 0.97f)
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        strong = true,
                        accentBorder = accent,
                        elevation = 16.dp
                    )
                    .pointerInput(current.id) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (kotlin.math.abs(dragAmount) > 28f) {
                                onDismiss()
                            }
                        }
                    }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onOpenDownloads
                    )
                    .testTag("top_download_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelegramSquircleIcon(
                        icon = when {
                            current.isError -> Icons.Rounded.ErrorOutline
                            current.isCompleted -> Icons.Rounded.CheckCircle
                            else -> Icons.Rounded.Download
                        },
                        tint = accent,
                        size = 40.dp,
                        iconSize = 22.dp
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = current.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (current.badgeCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = current.badgeCount.coerceAtMost(99).toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("top_download_banner_dismiss")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                current.progressFraction?.let { progress ->
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = accent,
                        trackColor = accent.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }
        }
    }
}
