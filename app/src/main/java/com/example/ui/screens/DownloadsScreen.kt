package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadEntity
import com.example.model.ActiveDownloadState
import com.example.model.DownloadStatus
import com.example.model.MediaKind
import com.example.model.VideoPlatform
import com.example.ui.components.NeonDownloadProgressCard
import com.example.ui.components.PlatformBadge
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonError
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NightCard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SilverMist
import com.example.util.Formatters

private enum class DownloadsFilter { ALL, VIDEO, AUDIO, ACTIVE }

@Composable
fun DownloadsScreen(
    history: List<DownloadEntity>,
    activeDownload: ActiveDownloadState?,
    glowEnabled: Boolean,
    onCancelActive: () -> Unit,
    onDismissActive: () -> Unit,
    onOpenFile: (String, String) -> Unit,
    onShareFile: (String, String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(DownloadsFilter.ALL) }
    var pendingDeleteItem by remember { mutableStateOf<DownloadEntity?>(null) }

    val filtered = remember(history, selectedFilter) {
        when (selectedFilter) {
            DownloadsFilter.ALL -> history
            DownloadsFilter.VIDEO -> history.filter { it.mediaKind == MediaKind.VIDEO.name }
            DownloadsFilter.AUDIO -> history.filter { it.mediaKind == MediaKind.AUDIO.name }
            DownloadsFilter.ACTIVE -> history.filter {
                it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.PREPARING.name
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.downloads_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = FrostWhite
                    )
                    Text(
                        text = "${history.count { it.status == DownloadStatus.COMPLETED.name }} completed • ${history.size} total entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverMist
                    )
                }
            }

            item(key = "filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        DownloadsFilter.ALL to R.string.downloads_filter_all,
                        DownloadsFilter.VIDEO to R.string.downloads_filter_video,
                        DownloadsFilter.AUDIO to R.string.downloads_filter_audio,
                        DownloadsFilter.ACTIVE to R.string.downloads_filter_active
                    )
                    items(chips, key = { it.first.name }) { (filter, labelRes) ->
                        val isSelected = selectedFilter == filter
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = NightCard,
                                labelColor = SilverMist,
                                selectedContainerColor = NeonCyan.copy(alpha = 0.18f),
                                selectedLabelColor = NeonCyan
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = HairlineSlate,
                                selectedBorderColor = NeonCyan
                            )
                        )
                    }
                }
            }

            if (activeDownload != null) {
                item(key = "active_card") {
                    NeonDownloadProgressCard(
                        state = activeDownload,
                        glowEnabled = glowEnabled,
                        onCancel = onCancelActive,
                        onOpenSaved = { uri ->
                            onOpenFile(
                                uri,
                                if (activeDownload.kind == MediaKind.AUDIO) "audio/*" else "video/*"
                            )
                        },
                        onDismiss = onDismissActive
                    )
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    EmptyVaultState()
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    DownloadHistoryRow(
                        item = item,
                        onOpen = {
                            item.savedUri?.let { onOpenFile(it, item.mimeType) }
                        },
                        onShare = {
                            item.savedUri?.let { onShareFile(it, item.mimeType) }
                        },
                        onDeleteRequest = { pendingDeleteItem = item }
                    )
                }
            }

            item(key = "spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            containerColor = NightCard,
            titleContentColor = FrostWhite,
            textContentColor = SilverMist,
            title = { Text("Remove from history?") },
            text = {
                Text("\"${item.title}\" will be removed from ClipPulse download history. The saved file remains on your device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteItem(item.id)
                        pendingDeleteItem = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = NeonError)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text(stringResource(R.string.action_cancel), color = SilverMist)
                }
            }
        )
    }
}

@Composable
private fun DownloadHistoryRow(
    item: DownloadEntity,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val platform = runCatching { VideoPlatform.valueOf(item.platform) }.getOrDefault(VideoPlatform.UNKNOWN)
    val status = runCatching { DownloadStatus.valueOf(item.status) }.getOrDefault(DownloadStatus.COMPLETED)
    val isCompleted = status == DownloadStatus.COMPLETED && !item.savedUri.isNullOrBlank()
    val statusColor = when (status) {
        DownloadStatus.COMPLETED -> NeonEmerald
        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> NeonError
        else -> NeonCyan
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(NightCard)
            .border(1.dp, HairlineSlate, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(width = 96.dp, height = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBg),
                contentAlignment = Alignment.Center
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = stringResource(R.string.cd_thumbnail),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (item.mediaKind == MediaKind.AUDIO.name) {
                            Icons.Rounded.Audiotrack
                        } else {
                            Icons.Rounded.Videocam
                        },
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = FrostWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlatformBadge(platform = platform)
                    Text(
                        text = item.resolutionLabel,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonViolet
                    )
                }
            }
        }

        // Metadata strip + actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = status.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = Formatters.formatBytes(item.totalBytes.takeIf { it > 0L } ?: item.bytesDownloaded),
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = FrostWhite
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = SilverMist,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = item.destinationLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCompleted) {
                    IconButton(
                        onClick = onOpen,
                        modifier = Modifier.testTag("open_history_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.cd_open_file),
                            tint = NeonEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("share_history_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.cd_share_file),
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onDeleteRequest,
                    modifier = Modifier.testTag("delete_history_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_file),
                        tint = NeonError.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultState() {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_vault)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AsyncImage(
            model = R.drawable.img_empty_vault,
            contentDescription = stringResource(R.string.cd_empty_vault),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(168.dp)
                .clip(RoundedCornerShape(28.dp))
        )
        Text(
            text = stringResource(R.string.downloads_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = FrostWhite,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.downloads_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = SilverMist,
            textAlign = TextAlign.Center
        )
    }
}
