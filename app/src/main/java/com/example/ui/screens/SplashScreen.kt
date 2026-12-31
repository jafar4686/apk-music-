package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.audio.SplashSoundEffects
import com.example.ui.theme.LocalAppThemeExtra
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val fullTitle = "ASD MUSIC"
    var visibleChars by remember { mutableIntStateOf(0) }

    val logoScale = remember { Animatable(0.35f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }
    val subtitleAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    val infinite = rememberInfiniteTransition(label = "splashPulse")
    val cursorAlpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "cursorAlpha"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowPulse"
    )
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbitAngle"
    )

    LaunchedEffect(Unit) {
        // Stage 1: Cinematic ring burst & logo spring-in
        launch {
            logoAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            ringProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
        delay(320L)

        // Stage 2: Typewriter reveal with real synthesized typing clicks
        for (i in 1..fullTitle.length) {
            visibleChars = i
            val ch = fullTitle[i - 1]
            if (ch != ' ') {
                launch {
                    SplashSoundEffects.playTypeTick(context, i)
                }
            }
            delay(if (ch == ' ') 75L else 92L)
        }

        // Stage 3: Lush entry chime & badge glow reveal
        launch {
            SplashSoundEffects.playEntryChime(context)
        }
        subtitleAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        delay(760L)

        // Stage 4: Smooth zoom-fade handoff into app & permission prompt
        launch {
            exitScale.animateTo(1.06f, tween(340, easing = FastOutSlowInEasing))
        }
        exitAlpha.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .scale(exitScale.value),
        contentAlignment = Alignment.Center
    ) {
        // Shockwave rings & orbital particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f - 42.dp.toPx())
            val maxR = size.minDimension * 0.48f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.30f * logoAlpha.value),
                        secondary.copy(alpha = 0.14f * logoAlpha.value),
                        Color.Transparent
                    ),
                    center = center,
                    radius = 190.dp.toPx() * glowPulse
                ),
                radius = 190.dp.toPx() * glowPulse,
                center = center
            )

            // Shockwave ring 1
            val r1 = (58.dp.toPx() + (maxR * 0.78f * ringProgress.value))
            drawCircle(
                color = primary.copy(alpha = (1f - ringProgress.value) * 0.55f),
                radius = r1,
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )
            // Shockwave ring 2 (delayed)
            val p2 = ((ringProgress.value - 0.18f) / 0.82f).coerceIn(0f, 1f)
            if (p2 > 0f) {
                val r2 = (58.dp.toPx() + (maxR * 0.98f * p2))
                drawCircle(
                    color = secondary.copy(alpha = (1f - p2) * 0.45f),
                    radius = r2,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // Orbiting glass halo dots
            val orbitRadius = 86.dp.toPx()
            for (k in 0..2) {
                val rad = Math.toRadians((orbitAngle + k * 120f).toDouble())
                val ox = center.x + (kotlin.math.cos(rad) * orbitRadius).toFloat()
                val oy = center.y + (kotlin.math.sin(rad) * orbitRadius).toFloat()
                drawCircle(
                    color = if (k == 0) primary else secondary,
                    radius = (3.5 + k * 0.8).toFloat().dp.toPx(),
                    center = Offset(ox, oy),
                    alpha = 0.82f * logoAlpha.value
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .size(132.dp)
                    .shadow(24.dp, CircleShape, ambientColor = primary, spotColor = primary)
                    .clip(CircleShape)
                    .border(
                        width = 2.5.dp,
                        brush = Brush.linearGradient(
                            listOf(primary, secondary, Color.White.copy(alpha = 0.8f))
                        ),
                        shape = CircleShape
                    )
                    .background(extra.glassSurfaceStrong),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_asd_music_logo_1794679656890),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Typewriter glowing title reveal
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.height(52.dp)
            ) {
                Text(
                    text = fullTitle.take(visibleChars),
                    style = MaterialTheme.typography.displaySmall.copy(
                        letterSpacing = 3.5.sp
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (visibleChars < fullTitle.length || subtitleAlpha.value < 0.9f) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .alpha(cursorAlpha)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                Brush.verticalGradient(listOf(primary, secondary))
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Animated subtitle & Liquid Glass version pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.alpha(subtitleAlpha.value)
            ) {
                Text(
                    text = "Liquid Glass Audio Studio",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = primary.copy(alpha = 0.16f),
                    modifier = Modifier.border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(primary.copy(alpha = 0.5f), secondary.copy(alpha = 0.4f))
                        ),
                        shape = RoundedCornerShape(50)
                    )
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} • 120 Hz",
                        style = MaterialTheme.typography.labelLarge,
                        color = primary,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
