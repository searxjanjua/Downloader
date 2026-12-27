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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserPrefsData
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonError
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NightCard
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SilverMist

@Composable
fun SettingsScreen(
    prefs: UserPrefsData,
    onPickDefaultFolder: () -> Unit,
    onToggleAutoClipboard: (Boolean) -> Unit,
    onToggleNeonGlow: (Boolean) -> Unit,
    onSelectDefaultQuality: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearDialog by remember { mutableStateOf(false) }
    val qualityOptions = remember { listOf("1080p", "720p", "480p", "360p", "Audio Only") }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = FrostWhite
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverMist
                    )
                }
            }

            // Storage & Folder section
            item(key = "storage") {
                SettingsGroupCard(title = stringResource(R.string.settings_storage_header)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onPickDefaultFolder)
                            .padding(vertical = 8.dp)
                            .testTag("settings_pick_folder"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(Icons.Rounded.FolderOpen, NeonCyan)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_default_folder),
                                style = MaterialTheme.typography.titleSmall,
                                color = FrostWhite
                            )
                            Text(
                                text = prefs.lastSafFolderName ?: "Downloads/ClipPulse (tap to pick custom)",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                        }
                    }

                    HorizontalDivider(color = HairlineSlate.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(Icons.Rounded.FolderOpen, NeonEmerald)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_ask_always),
                                style = MaterialTheme.typography.titleSmall,
                                color = FrostWhite
                            )
                            Text(
                                text = stringResource(R.string.settings_ask_always_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist
                            )
                        }
                        Surface(
                            color = NeonEmerald.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "ALWAYS ON",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonEmerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Quality & Visuals
            item(key = "quality") {
                SettingsGroupCard(title = stringResource(R.string.settings_quality_header)) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.ContentPaste,
                        accent = NeonCyan,
                        title = stringResource(R.string.settings_auto_clipboard),
                        subtitle = stringResource(R.string.settings_auto_clipboard_desc),
                        checked = prefs.autoDetectClipboard,
                        onCheckedChange = onToggleAutoClipboard,
                        testTag = "toggle_auto_clipboard"
                    )

                    HorizontalDivider(color = HairlineSlate.copy(alpha = 0.5f))

                    SettingsToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        accent = NeonViolet,
                        title = stringResource(R.string.settings_neon_effects),
                        subtitle = stringResource(R.string.settings_neon_effects_desc),
                        checked = prefs.neonGlowEnabled,
                        onCheckedChange = onToggleNeonGlow,
                        testTag = "toggle_neon_glow"
                    )

                    HorizontalDivider(color = HairlineSlate.copy(alpha = 0.5f))

                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_default_quality),
                            style = MaterialTheme.typography.titleSmall,
                            color = FrostWhite
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(qualityOptions, key = { it }) { quality ->
                                val selected = prefs.defaultQuality == quality
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectDefaultQuality(quality) },
                                    label = { Text(quality) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = ObsidianBg,
                                        labelColor = SilverMist,
                                        selectedContainerColor = NeonViolet.copy(alpha = 0.2f),
                                        selectedLabelColor = NeonViolet
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = HairlineSlate,
                                        selectedBorderColor = NeonViolet
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Clear History
            item(key = "danger") {
                Surface(
                    color = NightCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_history_button")
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, NeonError.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .clickable { showClearDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(Icons.Rounded.DeleteSweep, NeonError)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.action_clear_history),
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonError,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Supported platforms info
            item(key = "about") {
                SettingsGroupCard(title = stringResource(R.string.settings_about_header)) {
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_about_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverMist
                        )
                    }
                }
            }

            item(key = "spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = NightCard,
            titleContentColor = FrostWhite,
            textContentColor = SilverMist,
            title = { Text("Clear all download history?") },
            text = { Text("Your downloaded video and audio files stay safe inside your folders.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_clear), color = NeonError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = SilverMist)
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NightCard)
            .border(1.dp, HairlineSlate, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            fontWeight = FontWeight.Bold
        )
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon, accent)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = FrostWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SilverMist
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = accent,
                uncheckedThumbColor = SilverMist,
                uncheckedTrackColor = ObsidianBg,
                uncheckedBorderColor = HairlineSlate
            )
        )
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, accent: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
    }
}
