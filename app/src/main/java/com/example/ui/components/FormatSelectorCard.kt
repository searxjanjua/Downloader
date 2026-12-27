package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MediaFormatOption
import com.example.model.MediaKind
import com.example.model.VideoMetadata
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NightCard
import com.example.ui.theme.NightCardHigh
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SilverMist
import com.example.util.Formatters

@Composable
fun FormatSelectorCard(
    metadata: VideoMetadata,
    selectedMediaKind: MediaKind,
    selectedFormat: MediaFormatOption?,
    onSelectKind: (MediaKind) -> Unit,
    onSelectFormat: (MediaFormatOption) -> Unit,
    modifier: Modifier = Modifier
) {
    var dropdownExpanded by remember { mutableStateOf(false) }

    val availableFormats = remember(metadata.formats, selectedMediaKind) {
        if (selectedMediaKind == MediaKind.VIDEO) metadata.videoFormats else metadata.audioFormats
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NightCard)
            .border(1.dp, HairlineSlate, RoundedCornerShape(20.dp))
            .animateContentSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.section_format_selector),
                style = MaterialTheme.typography.titleMedium,
                color = FrostWhite,
                fontWeight = FontWeight.Bold
            )
            if (metadata.videoFormats.any { it.isNoWatermark }) {
                Surface(
                    color = NeonEmerald.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = stringResource(R.string.badge_no_watermark),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonEmerald,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Video & Audio Segmented Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianBg)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KindTabButton(
                label = "${stringResource(R.string.tab_video)} (${metadata.videoFormats.size})",
                icon = Icons.Rounded.Videocam,
                selected = selectedMediaKind == MediaKind.VIDEO,
                accent = NeonCyan,
                onClick = { onSelectKind(MediaKind.VIDEO) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_video_formats")
            )
            KindTabButton(
                label = "${stringResource(R.string.tab_audio)} (${metadata.audioFormats.size})",
                icon = Icons.Rounded.Audiotrack,
                selected = selectedMediaKind == MediaKind.AUDIO,
                accent = NeonViolet,
                onClick = { onSelectKind(MediaKind.AUDIO) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_audio_formats")
            )
        }

        if (metadata.isLoadingFormats) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = metadata.statusMessage ?: stringResource(R.string.label_fetching_stream),
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonCyan
                )
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = NeonCyan,
                    trackColor = ObsidianBg
                )
            }
        }

        // Dropdown box for ALL resolutions
        AnimatedVisibility(visible = availableFormats.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = NightCardHigh,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("resolution_dropdown_trigger")
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = 1.2.dp,
                                color = if (dropdownExpanded) NeonCyan else HairlineSlate,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { dropdownExpanded = !dropdownExpanded }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (selectedMediaKind == MediaKind.VIDEO) {
                                    Icons.Rounded.Videocam
                                } else {
                                    Icons.Rounded.Audiotrack
                                },
                                contentDescription = null,
                                tint = if (selectedMediaKind == MediaKind.VIDEO) NeonCyan else NeonViolet,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedFormat?.label
                                        ?: stringResource(R.string.label_dropdown_placeholder),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FrostWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = buildString {
                                    selectedFormat?.note?.let { append(it) }
                                    selectedFormat?.fps?.takeIf { it > 30 }?.let {
                                        if (isNotEmpty()) append(" • ")
                                        append("${it}fps")
                                    }
                                    selectedFormat?.bitrateKbps?.let {
                                        if (isNotEmpty()) append(" • ")
                                        append("${it} kbps")
                                    }
                                }.ifBlank { "Tap to view all resolutions" }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SilverMist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selectedFormat != null) {
                                Surface(
                                    color = NeonEmerald.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = Formatters.formatBytes(
                                            selectedFormat.sizeBytes,
                                            selectedFormat.isEstimatedSize
                                        ),
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NeonEmerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Icon(
                                imageVector = if (dropdownExpanded) {
                                    Icons.Rounded.KeyboardArrowUp
                                } else {
                                    Icons.Rounded.KeyboardArrowDown
                                },
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .background(NightCardHigh)
                    ) {
                        availableFormats.forEachIndexed { index, option ->
                            val isSelected = option.id == selectedFormat?.id
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = NeonCyan,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = option.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (isSelected) NeonCyan else FrostWhite,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                                val meta = listOfNotNull(
                                                    option.note,
                                                    option.fps?.let { "${it}fps" },
                                                    if (option.isNoWatermark) "No Watermark" else null
                                                ).joinToString(" • ")
                                                if (meta.isNotBlank()) {
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SilverMist
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = ObsidianBg,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = Formatters.formatBytes(option.sizeBytes, option.isEstimatedSize),
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NeonEmerald,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    onSelectFormat(option)
                                    dropdownExpanded = false
                                }
                            )
                            if (index < availableFormats.lastIndex) {
                                HorizontalDivider(color = HairlineSlate.copy(alpha = 0.45f))
                            }
                        }
                    }
                }

                // Prominent MB Size Summary Pill for selected resolution
                if (selectedFormat != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianBg)
                            .border(1.dp, NeonEmerald.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SdStorage,
                                contentDescription = null,
                                tint = NeonEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.label_file_size)} (${selectedFormat.resolutionTag})",
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist
                            )
                        }
                        Text(
                            text = Formatters.formatBytes(
                                selectedFormat.sizeBytes,
                                selectedFormat.isEstimatedSize
                            ),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonEmerald
                        )
                    }
                }
            }
        }

        // Empty state when switching to a tab with no formats
        if (!metadata.isLoadingFormats && availableFormats.isEmpty() && metadata.extractionError == null) {
            Text(
                text = if (selectedMediaKind == MediaKind.VIDEO) {
                    "No video streams found for this link. Try the Audio tab."
                } else {
                    "No standalone audio track found for this link. Try the Video tab."
                },
                style = MaterialTheme.typography.bodySmall,
                color = SilverMist
            )
        }
    }
}

@Composable
private fun KindTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else ObsidianBg)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.7f) else ObsidianBg,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else SilverMist,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) FrostWhite else SilverMist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
