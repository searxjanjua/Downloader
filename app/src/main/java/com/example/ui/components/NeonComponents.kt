package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveDownloadState
import com.example.model.DownloadStatus
import com.example.model.VideoPlatform
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonError
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NightCard
import com.example.ui.theme.NightCardHigh
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SilverMist
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.TikTokPink
import com.example.ui.theme.YouTubeRed
import com.example.util.Formatters
import java.util.Locale

@Composable
fun PlatformBadge(
    platform: VideoPlatform,
    modifier: Modifier = Modifier,
    showNoWatermark: Boolean = false
) {
    val accent = when (platform) {
        VideoPlatform.YOUTUBE -> YouTubeRed
        VideoPlatform.TIKTOK -> TikTokCyan
        VideoPlatform.FACEBOOK -> FacebookBlue
        VideoPlatform.DIRECT -> NeonEmerald
        VideoPlatform.UNKNOWN -> SilverMist
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (platform == VideoPlatform.TIKTOK) TikTokPink else accent)
        )
        Text(
            text = platform.displayName,
            style = MaterialTheme.typography.labelMedium,
            color = FrostWhite,
            fontWeight = FontWeight.SemiBold
        )
        if (showNoWatermark && platform == VideoPlatform.TIKTOK) {
            Text(
                text = "• NO WM",
                style = MaterialTheme.typography.labelSmall,
                color = TikTokCyan,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun NeonAnimatedBorderBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderWidth: Dp = 2.dp,
    glowEnabled: Boolean = true,
    isActive: Boolean = true,
    containerColor: Color = NightCard,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "neon_border")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "border_rotation"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val neonColors = remember {
        listOf(NeonCyan, NeonViolet, NeonMagenta, NeonEmerald, NeonCyan)
    }

    Box(
        modifier = modifier
            .drawBehind {
                val cornerPx = cornerRadius.toPx()
                val strokePx = borderWidth.toPx()

                if (isActive && glowEnabled) {
                    // Outer soft neon glow rings
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                NeonCyan.copy(alpha = glowPulse * 0.4f),
                                NeonViolet.copy(alpha = glowPulse * 0.35f),
                                NeonMagenta.copy(alpha = glowPulse * 0.3f)
                            )
                        ),
                        topLeft = Offset(-strokePx * 2.5f, -strokePx * 2.5f),
                        size = Size(size.width + strokePx * 5f, size.height + strokePx * 5f),
                        cornerRadius = CornerRadius(cornerPx + strokePx * 2.5f),
                        style = Stroke(width = strokePx * 3.5f)
                    )
                }

                // Clip inner border stroke so rotating sweep traces the rounded perimeter cleanly
                val borderPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = 0f,
                            top = 0f,
                            right = size.width,
                            bottom = size.height,
                            cornerRadius = CornerRadius(cornerPx)
                        )
                    )
                }
                clipPath(borderPath) {
                    if (isActive) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        rotate(degrees = rotation, pivot = center) {
                            val maxDim = maxOf(size.width, size.height) * 1.8f
                            drawRect(
                                brush = Brush.sweepGradient(colors = neonColors, center = center),
                                topLeft = Offset(center.x - maxDim / 2f, center.y - maxDim / 2f),
                                size = Size(maxDim, maxDim)
                            )
                        }
                    } else {
                        drawRoundRect(
                            color = HairlineSlate,
                            cornerRadius = CornerRadius(cornerPx)
                        )
                    }
                }
            }
            .padding(borderWidth)
            .clip(RoundedCornerShape(cornerRadius - borderWidth))
            .background(containerColor),
        content = content
    )
}

@Composable
fun NeonPrimaryButton(
    text: String,
    enabled: Boolean,
    glowEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subText: String? = null,
    testTag: String = "download_button"
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cta_shimmer")
    val phase by infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cta_phase"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (enabled) {
                    Brush.horizontalGradient(listOf(NeonCyan, NeonViolet, NeonMagenta))
                } else {
                    Brush.horizontalGradient(listOf(NightCardHigh, NightCardHigh))
                }
            )
            .drawBehind {
                if (enabled && glowEnabled) {
                    val shimmerX = size.width * phase
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.28f),
                                Color.Transparent
                            ),
                            start = Offset(shimmerX - 90f, 0f),
                            end = Offset(shimmerX + 90f, size.height)
                        )
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                tint = if (enabled) ObsidianBg else SilverMist.copy(alpha = 0.6f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) ObsidianBg else SilverMist.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Bold
                )
                if (!subText.isNullOrBlank()) {
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enabled) ObsidianBg.copy(alpha = 0.85f) else SilverMist.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }
}

@Composable
fun NeonDownloadProgressCard(
    state: ActiveDownloadState,
    glowEnabled: Boolean,
    onCancel: () -> Unit,
    onOpenSaved: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRunning = state.status == DownloadStatus.DOWNLOADING || state.status == DownloadStatus.PREPARING
    val isCompleted = state.status == DownloadStatus.COMPLETED
    val isFailed = state.status == DownloadStatus.FAILED || state.status == DownloadStatus.CANCELLED

    val animatedProgress by animateFloatAsState(
        targetValue = if (isCompleted) 1f else state.progressFraction,
        animationSpec = spring(stiffness = 280f),
        label = "dl_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "bar_motion")
    val stripeShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stripe_shift"
    )
    val sweepPos by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_pos"
    )

    val statusColor = when (state.status) {
        DownloadStatus.COMPLETED -> NeonEmerald
        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> NeonError
        else -> NeonCyan
    }

    val statusTitle = when (state.status) {
        DownloadStatus.PREPARING -> stringResource(R.string.progress_preparing)
        DownloadStatus.DOWNLOADING -> stringResource(R.string.progress_downloading)
        DownloadStatus.COMPLETED -> stringResource(R.string.progress_completed)
        DownloadStatus.FAILED -> stringResource(R.string.progress_failed)
        DownloadStatus.CANCELLED -> stringResource(R.string.progress_cancelled)
    }

    NeonAnimatedBorderBox(
        modifier = modifier
            .fillMaxWidth()
            .testTag("neon_download_progress_card"),
        cornerRadius = 22.dp,
        borderWidth = if (isRunning) 2.5.dp else 1.5.dp,
        glowEnabled = glowEnabled && isRunning,
        isActive = isRunning,
        containerColor = NightCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isCompleted -> Icons.Rounded.CheckCircle
                            isFailed -> Icons.Rounded.ErrorOutline
                            else -> Icons.Rounded.Download
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FrostWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isRunning) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("cancel_download_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_cancel_download),
                            tint = NeonError,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dismiss_download_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = SilverMist,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Location + Quality pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = NightCardHigh,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = state.destinationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverMist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = NeonViolet.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${state.resolutionLabel} • ${state.fileExtension.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonViolet,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Showstopper Neon Animated Progress Capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.height / 2f
                    val trackCorner = CornerRadius(radius, radius)

                    // Base track
                    drawRoundRect(
                        color = ObsidianBg,
                        cornerRadius = trackCorner
                    )

                    // Animated outer neon border track line
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                NeonCyan.copy(alpha = if (isRunning) 0.9f else 0.45f),
                                NeonViolet.copy(alpha = if (isRunning) 0.9f else 0.45f),
                                NeonMagenta.copy(alpha = if (isRunning) 0.9f else 0.45f)
                            )
                        ),
                        cornerRadius = trackCorner,
                        style = Stroke(width = 1.6.dp.toPx())
                    )

                    val trackPath = Path().apply {
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                left = 2.dp.toPx(),
                                top = 2.dp.toPx(),
                                right = size.width - 2.dp.toPx(),
                                bottom = size.height - 2.dp.toPx(),
                                cornerRadius = CornerRadius(radius - 2.dp.toPx())
                            )
                        )
                    }

                    clipPath(trackPath) {
                        val innerWidth = size.width - 4.dp.toPx()
                        val fillWidth = when {
                            isCompleted -> innerWidth
                            state.status == DownloadStatus.PREPARING -> innerWidth * 0.35f
                            animatedProgress > 0f -> (innerWidth * animatedProgress).coerceAtLeast(18.dp.toPx())
                            else -> innerWidth * 0.25f
                        }
                        val fillLeft = if (state.status == DownloadStatus.PREPARING) {
                            (innerWidth - fillWidth) * sweepPos
                        } else {
                            2.dp.toPx()
                        }

                        val fillBrush = when {
                            isCompleted -> Brush.horizontalGradient(listOf(NeonEmerald, NeonCyan))
                            isFailed -> Brush.horizontalGradient(listOf(NeonError, NeonMagenta))
                            else -> Brush.horizontalGradient(listOf(NeonCyan, NeonViolet, NeonMagenta))
                        }

                        // Neon fill bar
                        drawRoundRect(
                            brush = fillBrush,
                            topLeft = Offset(fillLeft, 2.dp.toPx()),
                            size = Size(fillWidth, size.height - 4.dp.toPx()),
                            cornerRadius = CornerRadius(radius - 2.dp.toPx())
                        )

                        // Moving diagonal neon shimmer stripes inside progress bar
                        if (isRunning) {
                            val step = 24f
                            var x = -size.height + stripeShift
                            while (x < fillLeft + fillWidth + size.height) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.28f),
                                    start = Offset(x, size.height),
                                    end = Offset(x + size.height * 0.7f, 0f),
                                    strokeWidth = 6f,
                                    cap = StrokeCap.Round
                                )
                                x += step
                            }

                            // Bright leading comet tip
                            val tipX = fillLeft + fillWidth
                            drawCircle(
                                color = Color.White.copy(alpha = 0.9f),
                                radius = size.height * 0.3f,
                                center = Offset(tipX, size.height / 2f)
                            )
                        }
                    }
                }
            }

            // Telemetry Row: Percentage, Speed, Remaining Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryTile(
                    label = stringResource(R.string.label_downloaded),
                    value = if (isCompleted) {
                        "100%"
                    } else if (state.totalBytes > 0L) {
                        String.format(Locale.US, "%.1f%%", animatedProgress * 100f)
                    } else {
                        "Live"
                    },
                    subValue = "${Formatters.formatBytes(state.bytesDownloaded)} / ${
                        if (state.totalBytes > 0L) Formatters.formatBytes(state.totalBytes) else "…"
                    }",
                    accent = NeonEmerald,
                    modifier = Modifier.weight(1.1f)
                )
                TelemetryTile(
                    label = stringResource(R.string.label_speed),
                    value = Formatters.formatSpeed(state.speedBytesPerSec),
                    subValue = if (isRunning) "LIVE" else "DONE",
                    accent = NeonCyan,
                    icon = Icons.Rounded.Speed,
                    modifier = Modifier.weight(1f)
                )
                TelemetryTile(
                    label = stringResource(R.string.label_remaining),
                    value = if (isCompleted) "00:00" else Formatters.formatEta(state.etaSeconds),
                    subValue = "ETA",
                    accent = NeonViolet,
                    icon = Icons.Rounded.Schedule,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isFailed && !state.errorMessage.isNullOrBlank()) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonError
                )
            }

            if (isCompleted && !state.savedUri.isNullOrBlank()) {
                Surface(
                    color = NeonEmerald.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_completed_file_button")
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenSaved(state.savedUri) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Open Saved File",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    subValue: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBg.copy(alpha = 0.85f))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = SilverMist,
                maxLines = 1
            )
        }
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = FrostWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subValue,
            style = MaterialTheme.typography.labelSmall,
            color = accent.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
