package com.example.ui.screens

import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.AnimatedAuroraWallpaper
import com.example.ui.components.NeonAnimatedBorderBox
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NightCard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SilverMist
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val INTRO_DURATION_MS = 10_000L
private const val TICK_INTERVAL_MS = 32L

@Composable
fun WelcomeIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val spokenPhrase = stringResource(R.string.welcome_intro_spoken)
    var progress by remember { mutableFloatStateOf(0f) }
    var textVisible by remember { mutableStateOf(false) }

    // Trigger on-device spoken greeting "Welcome to SearX World" immediately on open
    DisposableEffect(context, spokenPhrase) {
        var ttsInstance: TextToSpeech? = null
        var disposed = false

        ttsInstance = TextToSpeech(context.applicationContext) { status ->
            if (!disposed && status == TextToSpeech.SUCCESS) {
                val engine = ttsInstance ?: return@TextToSpeech
                runCatching {
                    val langResult = engine.setLanguage(Locale.US)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                        langResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        engine.setLanguage(Locale.getDefault())
                    }
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    engine.setPitch(0.96f)
                    engine.setSpeechRate(0.90f)
                    engine.speak(
                        spokenPhrase,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "searx_welcome_greeting"
                    )
                }
            }
        }

        onDispose {
            disposed = true
            runCatching {
                ttsInstance?.stop()
                ttsInstance?.shutdown()
            }
        }
    }

    // Exact 10-second smooth progress timer
    LaunchedEffect(Unit) {
        textVisible = true
        val startMs = System.currentTimeMillis()
        while (true) {
            val elapsed = System.currentTimeMillis() - startMs
            val next = (elapsed.toFloat() / INTRO_DURATION_MS.toFloat()).coerceIn(0f, 1f)
            progress = next
            if (elapsed >= INTRO_DURATION_MS) break
            delay(TICK_INTERVAL_MS)
        }
        progress = 1f
        delay(220L)
        onFinished()
    }

    val remainingSeconds = ceil((1f - progress) * (INTRO_DURATION_MS / 1000f)).toInt().coerceIn(0, 10)
    val percentInt = (progress * 100f).roundToInt().coerceIn(0, 100)

    val statusText = when {
        progress < 0.22f -> "Initializing SearX Engine…"
        progress < 0.48f -> "Calibrating HD Media Decoders…"
        progress < 0.74f -> "Connecting Fast Stream Nodes…"
        progress < 0.96f -> "Activating Neon Workspace…"
        else -> "Ready • Welcome to SearX World!"
    }

    val infiniteTransition = rememberInfiniteTransition(label = "intro_neon")
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 760f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "intro_shimmer"
    )
    val stripeShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "intro_stripes"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "intro_glow_pulse"
    )

    val neonTextBrush = Brush.linearGradient(
        colors = listOf(NeonCyan, FrostWhite, NeonMagenta, NeonViolet, NeonCyan),
        start = Offset(shimmerShift - 360f, 0f),
        end = Offset(shimmerShift + 360f, 140f)
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("welcome_intro_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Luminous animated aurora live wallpaper
        AnimatedAuroraWallpaper(scrimAlpha = 0.16f)

        // Subtle ambient center glow breathing with intro pulse
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonCyan.copy(alpha = 0.16f * glowPulse),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height * 0.46f),
                            radius = maxOf(size.width, size.height) * 0.65f
                        )
                    )
                }
        )

        // Outer full-screen moving neon border frame
        NeonAnimatedBorderBox(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp),
            cornerRadius = 28.dp,
            borderWidth = 2.5.dp,
            glowEnabled = true,
            isActive = true,
            containerColor = NightCard.copy(alpha = 0.28f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 500.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    // Glowing Emblem Ring
                    NeonAnimatedBorderBox(
                        modifier = Modifier.size(92.dp),
                        cornerRadius = 46.dp,
                        borderWidth = 3.dp,
                        glowEnabled = true,
                        isActive = true,
                        containerColor = ObsidianBg
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }

                    // Audio Playing Indicator Pill
                    Surface(
                        color = NeonCyan.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(
                            1.dp,
                            NeonCyan.copy(alpha = 0.5f),
                            RoundedCornerShape(50)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "SEARX AUDIO GREETING",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Animated Neon Welcome Title ABOVE the progress bar
                    AnimatedVisibility(
                        visible = textVisible,
                        enter = fadeIn(tween(650)) + scaleIn(tween(650), initialScale = 0.86f)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.welcome_intro_title),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    brush = neonTextBrush,
                                    fontSize = 31.sp,
                                    lineHeight = 38.sp,
                                    letterSpacing = 2.sp,
                                    shadow = Shadow(
                                        color = NeonCyan.copy(alpha = glowPulse),
                                        offset = Offset(0f, 0f),
                                        blurRadius = 26f
                                    )
                                ),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "YouTube • TikTok No-Watermark • Facebook",
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Professional 10-Second Neon Progress Bar Capsule Card
                    NeonAnimatedBorderBox(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        borderWidth = 2.dp,
                        glowEnabled = true,
                        isActive = true,
                        containerColor = ObsidianBg.copy(alpha = 0.92f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FrostWhite
                                )
                                Text(
                                    text = "$percentInt%",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = NeonCyan
                                )
                            }

                            // Moving liquid neon progress track
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val radius = size.height / 2f
                                    val corner = CornerRadius(radius, radius)

                                    drawRoundRect(
                                        color = NightCard,
                                        cornerRadius = corner
                                    )

                                    drawRoundRect(
                                        brush = Brush.horizontalGradient(
                                            listOf(NeonCyan, NeonViolet, NeonMagenta)
                                        ),
                                        cornerRadius = corner,
                                        style = Stroke(width = 1.6.dp.toPx())
                                    )

                                    val pad = 2.dp.toPx()
                                    val trackPath = Path().apply {
                                        addRoundRect(
                                            RoundRect(
                                                left = pad,
                                                top = pad,
                                                right = size.width - pad,
                                                bottom = size.height - pad,
                                                cornerRadius = CornerRadius(radius - pad)
                                            )
                                        )
                                    }

                                    clipPath(trackPath) {
                                        val innerWidth = size.width - pad * 2f
                                        val fillWidth = (innerWidth * progress)
                                            .coerceAtLeast(if (progress > 0f) 14.dp.toPx() else 0f)

                                        if (fillWidth > 0f) {
                                            drawRoundRect(
                                                brush = Brush.horizontalGradient(
                                                    listOf(NeonCyan, NeonViolet, NeonMagenta, NeonEmerald)
                                                ),
                                                topLeft = Offset(pad, pad),
                                                size = Size(fillWidth, size.height - pad * 2f),
                                                cornerRadius = CornerRadius(radius - pad)
                                            )

                                            val step = 24f
                                            var x = -size.height + stripeShift
                                            while (x < pad + fillWidth + size.height) {
                                                drawLine(
                                                    color = Color.White.copy(alpha = 0.30f),
                                                    start = Offset(x, size.height),
                                                    end = Offset(x + size.height * 0.7f, 0f),
                                                    strokeWidth = 6f,
                                                    cap = StrokeCap.Round
                                                )
                                                x += step
                                            }

                                            // Bright neon comet tip
                                            drawCircle(
                                                color = Color.White.copy(alpha = 0.92f),
                                                radius = size.height * 0.30f,
                                                center = Offset(pad + fillWidth, size.height / 2f)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(NeonEmerald.copy(alpha = glowPulse))
                                    )
                                    Text(
                                        text = "SYSTEM LOADING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonEmerald
                                    )
                                }
                                Text(
                                    text = if (remainingSeconds > 0) "${remainingSeconds}s remaining" else "Launching…",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverMist
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
