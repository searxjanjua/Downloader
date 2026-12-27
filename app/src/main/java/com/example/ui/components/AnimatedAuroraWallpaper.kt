package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class FloatingParticle(
    val xFraction: Float,
    val yOffset: Float,
    val speedFactor: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val colorIndex: Int
)

/**
 * Luminous animated aurora live wallpaper (balanced medium twilight brightness — not too dark).
 * Combines a gently breathing aurora artwork layer with live drifting glow orbs, flowing
 * translucent wave ribbons, and rising twinkling bokeh particles.
 */
@Composable
fun AnimatedAuroraWallpaper(
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.24f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora_live_wallpaper")

    // Slow, dreamy Ken Burns motion on the aurora backdrop
    val driftScale by infiniteTransition.animateFloat(
        initialValue = 1.07f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_scale"
    )
    val driftX by infiniteTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_drift_x"
    )
    val driftY by infiniteTransition.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 19000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_drift_y"
    )

    // Continuous phase for waves, orbs, and rising particles
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_wave_phase"
    )
    val particleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_particles"
    )

    val particles = remember {
        val rng = Random(42)
        List(28) {
            FloatingParticle(
                xFraction = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speedFactor = 0.6f + rng.nextFloat() * 0.9f,
                radiusDp = 1.8f + rng.nextFloat() * 4.2f,
                baseAlpha = 0.25f + rng.nextFloat() * 0.45f,
                colorIndex = rng.nextInt(4)
            )
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_aurora_wallpaper)
    } else {
        null
    }

    val palette = remember {
        listOf(
            Color(0xFF00E5FF), // Electric Cyan
            Color(0xFFC084FC), // Soft Lavender Violet
            Color(0xFFF472B6), // Warm Rose Magenta
            Color(0xFF2DD4BF)  // Luminous Seafoam Teal
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF122347),
                        Color(0xFF1A2E5A),
                        Color(0xFF14354F)
                    )
                )
            )
    ) {
        // Layer 1: Gently moving & zooming luminous aurora artwork
        AsyncImage(
            model = R.drawable.img_aurora_wallpaper,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = driftScale
                    scaleY = driftScale
                    translationX = driftX
                    translationY = driftY
                }
        )

        // Layer 2: Soft balanced twilight wash (bright enough to glow, readable for crisp text)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F1E3F).copy(alpha = scrimAlpha + 0.08f),
                            Color(0xFF162A52).copy(alpha = scrimAlpha),
                            Color(0xFF0D2842).copy(alpha = scrimAlpha + 0.14f)
                        )
                    )
                )
        )

        // Layer 3: Real-time live Canvas orbs, flowing aurora wave ribbons & rising bokeh particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Drifting soft glowing aurora orbs
            val orb1Center = Offset(
                x = w * (0.25f + 0.18f * sin(wavePhase)),
                y = h * (0.22f + 0.08f * cos(wavePhase * 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonCyan.copy(alpha = 0.22f), Color.Transparent),
                    center = orb1Center,
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = orb1Center
            )

            val orb2Center = Offset(
                x = w * (0.78f + 0.16f * cos(wavePhase)),
                y = h * (0.48f + 0.12f * sin(wavePhase * 0.9f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonViolet.copy(alpha = 0.24f), Color.Transparent),
                    center = orb2Center,
                    radius = w * 0.58f
                ),
                radius = w * 0.58f,
                center = orb2Center
            )

            val orb3Center = Offset(
                x = w * (0.35f + 0.22f * sin(wavePhase + 1.8f)),
                y = h * (0.78f + 0.08f * cos(wavePhase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonMagenta.copy(alpha = 0.20f), Color.Transparent),
                    center = orb3Center,
                    radius = w * 0.50f
                ),
                radius = w * 0.50f,
                center = orb3Center
            )

            // Flowing translucent aurora wave ribbons
            val wavePath1 = Path().apply {
                val baseY = h * 0.36f
                moveTo(0f, baseY)
                val segments = 24
                for (i in 0..segments) {
                    val fx = i / segments.toFloat()
                    val y = baseY + sin(fx * 5f + wavePhase) * 34.dp.toPx() +
                        cos(fx * 2.5f - wavePhase) * 18.dp.toPx()
                    lineTo(w * fx, y)
                }
                lineTo(w, baseY + 120.dp.toPx())
                lineTo(0f, baseY + 120.dp.toPx())
                close()
            }
            drawPath(
                path = wavePath1,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.12f),
                        NeonEmerald.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    startY = h * 0.30f,
                    endY = h * 0.52f
                )
            )

            val wavePath2 = Path().apply {
                val baseY = h * 0.64f
                moveTo(0f, baseY)
                val segments = 24
                for (i in 0..segments) {
                    val fx = i / segments.toFloat()
                    val y = baseY + cos(fx * 4.5f - wavePhase) * 30.dp.toPx() +
                        sin(fx * 3f + wavePhase) * 16.dp.toPx()
                    lineTo(w * fx, y)
                }
                lineTo(w, baseY + 130.dp.toPx())
                lineTo(0f, baseY + 130.dp.toPx())
                close()
            }
            drawPath(
                path = wavePath2,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        NeonMagenta.copy(alpha = 0.12f),
                        NeonViolet.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    startY = h * 0.58f,
                    endY = h * 0.80f
                )
            )

            // Gently rising twinkling stardust & bokeh particles
            particles.forEach { p ->
                val rawY = (p.yOffset - particleProgress * p.speedFactor) % 1f
                val yFrac = if (rawY < 0f) rawY + 1f else rawY
                val swayX = sin(wavePhase + p.yOffset * 10f) * 14.dp.toPx()
                val twinkle = 0.5f + 0.5f * sin(wavePhase * 2f + p.xFraction * 18f)
                val alpha = (p.baseAlpha * twinkle).coerceIn(0.08f, 0.78f)
                val color = palette[p.colorIndex].copy(alpha = alpha)

                drawCircle(
                    color = color,
                    radius = p.radiusDp.dp.toPx(),
                    center = Offset(
                        x = p.xFraction * w + swayX,
                        y = yFrac * h
                    )
                )
            }
        }
    }
}
