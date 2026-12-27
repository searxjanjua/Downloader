package com.example.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserPrefsData
import com.example.model.DownloadDestination
import com.example.model.MediaFormatOption
import com.example.model.MediaKind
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderPickerBottomSheet(
    title: String,
    selectedFormat: MediaFormatOption,
    prefs: UserPrefsData,
    glowEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirmDestination: (DownloadDestination) -> Unit,
    onPickCustomSafFolder: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialSelection = remember(prefs, selectedFormat.kind) {
        when {
            !prefs.lastSafTreeUri.isNullOrBlank() && !prefs.lastSafFolderName.isNullOrBlank() -> {
                DownloadDestination.SafFolder(prefs.lastSafTreeUri, prefs.lastSafFolderName)
            }
            selectedFormat.kind == MediaKind.AUDIO -> DownloadDestination.MediaStorePreset.MUSIC
            prefs.lastPresetId == "movies" -> DownloadDestination.MediaStorePreset.MOVIES
            else -> DownloadDestination.MediaStorePreset.DOWNLOADS
        }
    }

    var chosen by remember(initialSelection) { mutableStateOf<DownloadDestination>(initialSelection) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NightCard,
        contentColor = FrostWhite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(HairlineSlate)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.folder_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = FrostWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.folder_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist
                )
            }

            // Selected media summary pill
            Surface(
                color = ObsidianBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, HairlineSlate, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = FrostWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${selectedFormat.resolutionTag} • ${selectedFormat.fileExtension.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = NeonEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = Formatters.formatBytes(selectedFormat.sizeBytes, selectedFormat.isEstimatedSize),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonEmerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Last custom SAF folder if saved
            if (!prefs.lastSafTreeUri.isNullOrBlank() && !prefs.lastSafFolderName.isNullOrBlank()) {
                val safOption = DownloadDestination.SafFolder(prefs.lastSafTreeUri, prefs.lastSafFolderName)
                Text(
                    text = stringResource(R.string.folder_last_used).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverMist
                )
                FolderOptionRow(
                    icon = Icons.Rounded.History,
                    title = prefs.lastSafFolderName,
                    subtitle = "Custom saved folder",
                    accent = NeonViolet,
                    isSelected = chosen == safOption,
                    onClick = { chosen = safOption },
                    testTag = "folder_option_last_saf"
                )
            }

            // Preset MediaStore folders
            Text(
                text = stringResource(R.string.folder_quick_presets).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = SilverMist
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DownloadDestination.MediaStorePreset.ALL.forEach { preset ->
                    val icon = when (preset.id) {
                        "movies" -> Icons.Rounded.Movie
                        "music" -> Icons.Rounded.MusicNote
                        else -> Icons.Rounded.Download
                    }
                    FolderOptionRow(
                        icon = icon,
                        title = preset.displayName,
                        subtitle = preset.shortPath,
                        accent = if (preset.id == "music") NeonViolet else NeonCyan,
                        isSelected = chosen == preset,
                        onClick = { chosen = preset },
                        testTag = "folder_option_${preset.id}"
                    )
                }
            }

            // Custom SAF Folder Picker trigger
            Surface(
                color = NightCardHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("choose_custom_folder_button")
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onPickCustomSafFolder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NeonCyan.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.folder_custom_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = FrostWhite
                        )
                        Text(
                            text = stringResource(R.string.folder_custom_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverMist
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Start Download CTA
            NeonPrimaryButton(
                text = stringResource(R.string.action_save_here_start),
                subText = "Destination: ${chosen.shortPath}",
                enabled = true,
                glowEnabled = glowEnabled,
                onClick = { onConfirmDestination(chosen) },
                testTag = "confirm_folder_start_download"
            )
        }
    }
}

@Composable
private fun FolderOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (isSelected) accent.copy(alpha = 0.14f) else ObsidianBg,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) accent else HairlineSlate,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = FrostWhite,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverMist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (isSelected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isSelected) accent else SilverMist.copy(alpha = 0.5f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
