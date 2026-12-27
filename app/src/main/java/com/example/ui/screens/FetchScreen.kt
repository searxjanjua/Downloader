package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.UserPrefsData
import com.example.model.MediaFormatOption
import com.example.model.MediaKind
import com.example.model.VideoMetadata
import com.example.model.VideoPlatform
import com.example.ui.ClipPulseUiState
import com.example.ui.components.FormatSelectorCard
import com.example.ui.components.NeonAnimatedBorderBox
import com.example.ui.components.NeonDownloadProgressCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.PlatformBadge
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HairlineSlate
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
import com.example.ui.theme.YouTubeRed
import com.example.util.Formatters

@Composable
fun FetchScreen(
    uiState: ClipPulseUiState,
    prefs: UserPrefsData,
    onUrlChanged: (String) -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    onFetchClick: () -> Unit,
    onAcceptClipboard: () -> Unit,
    onDismissClipboard: () -> Unit,
    onSelectKind: (MediaKind) -> Unit,
    onSelectFormat: (MediaFormatOption) -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismissActiveDownload: () -> Unit,
    onOpenSavedFile: (String) -> Unit,
    onOpenSourceBrowser: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner
            item(key = "hero") {
                HeroBannerCard(glowEnabled = prefs.neonGlowEnabled)
            }

            // Clipboard Auto-Detect Banner
            item(key = "clipboard") {
                AnimatedVisibility(
                    visible = !uiState.clipboardSuggestion.isNullOrBlank(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val clipUrl = uiState.clipboardSuggestion.orEmpty()
                    Surface(
                        color = NeonCyan.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .testTag("clipboard_suggestion_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onAcceptClipboard)
                            ) {
                                Text(
                                    text = "Copied link detected • Tap to load",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan
                                )
                                Text(
                                    text = clipUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FrostWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = onDismissClipboard) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = SilverMist,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // URL Input Card
            item(key = "url_input") {
                UrlInputCard(
                    urlInput = uiState.urlInput,
                    detectedPlatform = uiState.detectedPlatform,
                    onUrlChanged = onUrlChanged,
                    onPasteClick = onPasteClick,
                    onClearClick = onClearClick,
                    onFetchClick = onFetchClick
                )
            }

            // Active Neon Progress Card (pops immediately when download starts!)
            item(key = "active_download") {
                AnimatedVisibility(
                    visible = uiState.activeDownload != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    uiState.activeDownload?.let { active ->
                        NeonDownloadProgressCard(
                            state = active,
                            glowEnabled = prefs.neonGlowEnabled,
                            onCancel = onCancelDownload,
                            onOpenSaved = onOpenSavedFile,
                            onDismiss = onDismissActiveDownload
                        )
                    }
                }
            }

            // Instant Thumbnail Preview Card
            if (uiState.metadata != null) {
                item(key = "preview") {
                    InstantThumbnailPreviewCard(
                        metadata = uiState.metadata,
                        onRetry = onFetchClick,
                        onOpenSource = onOpenSourceBrowser
                    )
                }

                // Video & Audio Format Dropdown with MB Size
                item(key = "formats") {
                    FormatSelectorCard(
                        metadata = uiState.metadata,
                        selectedMediaKind = uiState.selectedMediaKind,
                        selectedFormat = uiState.selectedFormat,
                        onSelectKind = onSelectKind,
                        onSelectFormat = onSelectFormat
                    )
                }

                // Neon Download CTA Button (always prompts folder chooser first!)
                item(key = "download_cta") {
                    val format = uiState.selectedFormat
                    val sizeText = format?.let {
                        Formatters.formatBytes(it.sizeBytes, it.isEstimatedSize)
                    }
                    val btnLabel = if (sizeText != null && sizeText != "Size N/A") {
                        stringResource(R.string.action_download_with_size, sizeText)
                    } else {
                        stringResource(R.string.action_download)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonPrimaryButton(
                            text = btnLabel,
                            subText = if (format != null) {
                                "Will ask save folder before starting • ${format.resolutionTag}"
                            } else null,
                            enabled = format != null && !uiState.metadata.isLoadingFormats,
                            glowEnabled = prefs.neonGlowEnabled,
                            onClick = onDownloadClick,
                            testTag = "download_button"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = SilverMist,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Choose any folder (Downloads, Movies, Music, or SD card)",
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist
                            )
                        }
                    }
                }
            } else {
                // Quick Feature Highlights when idle
                item(key = "feature_grid") {
                    FeatureHighlightsRow()
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun HeroBannerCard(glowEnabled: Boolean) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_pulse)
    } else {
        null
    }

    val infiniteTransition = rememberInfiniteTransition(label = "hero_neon_text")
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 700f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_shimmer_offset"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_glow_alpha"
    )

    val neonTextBrush = Brush.linearGradient(
        colors = listOf(NeonCyan, FrostWhite, NeonMagenta, NeonViolet, NeonCyan),
        start = Offset(shimmerOffset - 350f, 0f),
        end = Offset(shimmerOffset + 350f, 120f)
    )

    NeonAnimatedBorderBox(
        modifier = Modifier
            .fillMaxWidth()
            .height(178.dp),
        cornerRadius = 24.dp,
        borderWidth = 2.5.dp,
        glowEnabled = glowEnabled,
        isActive = true,
        containerColor = ObsidianBg
    ) {
        AsyncImage(
            model = R.drawable.img_hero_pulse,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.92f),
                            ObsidianBg.copy(alpha = 0.65f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(NeonCyan.copy(alpha = 0.16f))
                    .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.hero_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.hero_title),
                    style = MaterialTheme.typography.displaySmall.copy(
                        brush = neonTextBrush,
                        letterSpacing = 1.4.sp,
                        lineHeight = 32.sp,
                        shadow = Shadow(
                            color = NeonCyan.copy(alpha = glowAlpha),
                            offset = Offset(0f, 0f),
                            blurRadius = 22f
                        )
                    ),
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniPlatformPill("YouTube", YouTubeRed)
                    MiniPlatformPill("TikTok No-WM", TikTokCyan)
                    MiniPlatformPill("Facebook", FacebookBlue)
                }
            }
        }
    }
}

@Composable
private fun MiniPlatformPill(text: String, color: Color) {
    Surface(
        color = ObsidianBg.copy(alpha = 0.78f),
        shape = RoundedCornerShape(50),
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(50))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = FrostWhite,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun UrlInputCard(
    urlInput: String,
    detectedPlatform: VideoPlatform,
    onUrlChanged: (String) -> Unit,
    onPasteClick: () -> Unit,
    onClearClick: () -> Unit,
    onFetchClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NightCard)
            .border(1.dp, HairlineSlate, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Video Link",
                    style = MaterialTheme.typography.titleSmall,
                    color = FrostWhite
                )
            }
            if (detectedPlatform != VideoPlatform.UNKNOWN) {
                PlatformBadge(platform = detectedPlatform, showNoWatermark = true)
            }
        }

        OutlinedTextField(
            value = urlInput,
            onValueChange = onUrlChanged,
            placeholder = {
                Text(
                    text = stringResource(R.string.url_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist.copy(alpha = 0.6f)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ObsidianBg,
                unfocusedContainerColor = ObsidianBg,
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = HairlineSlate,
                focusedTextColor = FrostWhite,
                unfocusedTextColor = FrostWhite,
                cursorColor = NeonCyan
            ),
            trailingIcon = {
                if (urlInput.isNotBlank()) {
                    IconButton(
                        onClick = onClearClick,
                        modifier = Modifier.testTag("clear_url_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_link),
                            tint = SilverMist,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(onSearch = { onFetchClick() }),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("url_input_field")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = NeonCyan.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("paste_url_button")
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onPasteClick)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = stringResource(R.string.cd_paste_link),
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_paste),
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                color = NightCardHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("fetch_info_button")
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, NeonViolet.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onFetchClick)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = NeonViolet,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_fetch),
                        style = MaterialTheme.typography.labelLarge,
                        color = FrostWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun InstantThumbnailPreviewCard(
    metadata: VideoMetadata,
    onRetry: () -> Unit,
    onOpenSource: (String) -> Unit
) {
    var useFallbackThumb by remember(metadata.thumbnailUrl) { mutableStateOf(false) }
    val activeThumb = if (useFallbackThumb && !metadata.fallbackThumbnailUrl.isNullOrBlank()) {
        metadata.fallbackThumbnailUrl
    } else {
        metadata.thumbnailUrl ?: metadata.fallbackThumbnailUrl
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(NightCard)
            .border(1.dp, HairlineSlate, RoundedCornerShape(22.dp))
            .testTag("instant_thumbnail_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            if (!activeThumb.isNullOrBlank()) {
                AsyncImage(
                    model = activeThumb,
                    contentDescription = stringResource(R.string.cd_thumbnail),
                    contentScale = ContentScale.Crop,
                    onError = {
                        if (!useFallbackThumb && !metadata.fallbackThumbnailUrl.isNullOrBlank()) {
                            useFallbackThumb = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (metadata.isLoadingFormats) {
                        CircularProgressIndicator(
                            color = NeonCyan,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(32.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = NeonCyan.copy(alpha = 0.6f),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Text(
                        text = if (metadata.isLoadingFormats) "Loading thumbnail…" else "Preview Ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverMist
                    )
                }
            }

            // Top scrim + Platform badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(ObsidianBg.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
            )
            PlatformBadge(
                platform = metadata.platform,
                showNoWatermark = true,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            )

            // Duration pill
            val dur = Formatters.formatDuration(metadata.durationSeconds)
            if (dur.isNotBlank()) {
                Surface(
                    color = ObsidianBg.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = dur,
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostWhite,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = metadata.title,
                style = MaterialTheme.typography.titleMedium,
                color = FrostWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = metadata.author.ifBlank { metadata.platform.displayName },
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverMist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!metadata.extractionError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    color = NeonError.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NeonError.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = NeonError,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = metadata.extractionError,
                                style = MaterialTheme.typography.bodySmall,
                                color = FrostWhite
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onRetry,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_retry))
                            }
                            OutlinedButton(
                                onClick = { onOpenSource(metadata.sourceUrl) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SilverMist)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_open_browser))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightsRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HighlightChip(
            title = "0ms Preview",
            subtitle = "Instant thumbnail on paste",
            accent = NeonCyan,
            modifier = Modifier.weight(1f)
        )
        HighlightChip(
            title = "All Qualities",
            subtitle = "Exact MB size per format",
            accent = NeonViolet,
            modifier = Modifier.weight(1f)
        )
        HighlightChip(
            title = "Folder First",
            subtitle = "Choose save path every time",
            accent = NeonEmerald,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HighlightChip(
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(NightCard)
            .border(1.dp, HairlineSlate, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = FrostWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SilverMist,
            maxLines = 2
        )
    }
}
