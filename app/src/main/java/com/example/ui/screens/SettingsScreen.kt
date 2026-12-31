package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.download.formatSpeed
import com.example.model.AppUpdateDownloadState
import com.example.model.DownloadPreferences
import com.example.model.DownloadSummary
import com.example.model.Track
import com.example.ui.components.AppUpdatesCard
import com.example.ui.components.TelegramSquircleIcon
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalAppThemeExtra
import com.example.update.AppReleaseInfo
import com.example.update.AppUpdateUiState

@Composable
fun SettingsScreen(
    liquidGlassEnabled: Boolean,
    ultraLiteMode: Boolean,
    autoPlayNext: Boolean,
    downloadPreferences: DownloadPreferences,
    downloadSummary: DownloadSummary,
    updateRepoSlug: String,
    updateState: AppUpdateUiState,
    updateDownloadState: AppUpdateDownloadState,
    totalPlayCount: Int,
    tracks: List<Track>,
    onOpenThemes: () -> Unit,
    onOpenDownloads: () -> Unit,
    onImportTxtUri: (Uri) -> Unit,
    onToggleLiquidGlass: (Boolean) -> Unit,
    onToggleUltraLite: (Boolean) -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onSetWifiOnly: (Boolean) -> Unit,
    onSetAutoResume: (Boolean) -> Unit,
    onSetMaxParallel: (Int) -> Unit,
    onSaveExtractorApiUrl: (String) -> Unit,
    onSaveUpdateRepoSlug: (String) -> Unit,
    onCheckForUpdates: (String) -> Unit,
    onStartInAppUpdate: (AppReleaseInfo) -> Unit,
    onCancelInAppUpdate: () -> Unit,
    onResetPlayCounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val topTrack = remember(tracks) {
        tracks.maxByOrNull { it.playCount }?.takeIf { it.playCount > 0 }
    }
    var extractorInput by remember(downloadPreferences.customExtractorApiUrl) {
        mutableStateOf(downloadPreferences.customExtractorApiUrl)
    }

    val txtPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportTxtUri(uri)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 168.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Telegram-style Large Header
            item(key = "settings_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${extra.spec.title} • ${if (liquidGlassEnabled) "Liquid Glass ON" else "Solid Mode"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Section 1: Appearance & Theme Studio
            item(key = "appearance_heading") {
                TelegramSectionHeader("APPEARANCE & THEMES")
            }

            item(key = "appearance_group") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(shape = RoundedCornerShape(22.dp), strong = true)
                ) {
                    SettingsNavRow(
                        icon = Icons.Rounded.Palette,
                        iconTint = primary,
                        title = "Theme Studio",
                        subtitle = "12 themes: Sakura, Emerald, Cyberpunk, Arctic & more",
                        badgeText = extra.spec.title,
                        badgeColor = primary,
                        onClick = onOpenThemes,
                        testTag = "settings_open_themes_row"
                    )

                    SettingsDivider()

                    SettingsSwitchRow(
                        icon = Icons.Rounded.BlurOn,
                        iconTint = secondary,
                        title = "Liquid Glass Mode",
                        subtitle = if (liquidGlassEnabled) {
                            "Translucent frosted glass & specular glow active"
                        } else {
                            "Classic solid cards enabled"
                        },
                        checked = liquidGlassEnabled,
                        checkedTrackColor = primary,
                        onCheckedChange = onToggleLiquidGlass,
                        testTag = "settings_liquid_glass_switch"
                    )

                    SettingsDivider()

                    SettingsSwitchRow(
                        icon = Icons.Rounded.Bolt,
                        iconTint = extra.successColor,
                        title = "Ultra-Smooth Mode (Anti-Lag)",
                        subtitle = if (ultraLiteMode) {
                            "MAX FPS: particles, ambient glow & shadows paused"
                        } else {
                            "Tap to reduce lag dramatically on any device"
                        },
                        checked = ultraLiteMode,
                        checkedTrackColor = extra.successColor,
                        onCheckedChange = onToggleUltraLite,
                        testTag = "settings_ultra_lite_switch"
                    )
                }
            }

            // Section 2: Downloads & Batch Import
            item(key = "downloads_nav_heading") {
                TelegramSectionHeader("DOWNLOADS & IMPORT")
            }

            item(key = "downloads_nav_group") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            strong = true,
                            accentBorder = if (downloadSummary.badgeCount > 0) primary.copy(alpha = 0.45f) else null
                        )
                ) {
                    SettingsNavRow(
                        icon = Icons.Rounded.Download,
                        iconTint = secondary,
                        title = stringResource(R.string.tab_downloads),
                        subtitle = if (downloadSummary.activeCount > 0) {
                            "${downloadSummary.activeCount} active • ${formatSpeed(downloadSummary.combinedSpeedBytesPerSec)}"
                        } else if (downloadSummary.badgeCount > 0) {
                            "${downloadSummary.badgeCount} waiting — resumes automatically"
                        } else {
                            "Instagram, TikTok, YouTube, Telegram & offline queue"
                        },
                        badgeText = if (downloadSummary.badgeCount > 0) {
                            downloadSummary.badgeCount.coerceAtMost(99).toString()
                        } else null,
                        badgeColor = primary,
                        onClick = onOpenDownloads,
                        testTag = "settings_open_downloads_row"
                    )

                    SettingsDivider()

                    SettingsNavRow(
                        icon = Icons.Rounded.Description,
                        iconTint = extra.successColor,
                        title = "Import .txt Links File",
                        subtitle = "Pick a text file with one song link per line",
                        badgeText = "TXT",
                        badgeColor = extra.successColor,
                        onClick = { txtPickerLauncher.launch(arrayOf("text/plain", "*/*")) },
                        testTag = "settings_import_txt_row"
                    )
                }
            }

            // Section 3: Playback
            item(key = "playback_heading") {
                TelegramSectionHeader("PLAYBACK")
            }

            item(key = "playback_group") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(shape = RoundedCornerShape(22.dp))
                ) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.QueueMusic,
                        iconTint = extra.successColor,
                        title = stringResource(R.string.auto_advance_title),
                        subtitle = stringResource(R.string.auto_advance_subtitle),
                        checked = autoPlayNext,
                        checkedTrackColor = extra.successColor,
                        onCheckedChange = onToggleAutoPlayNext,
                        testTag = "settings_auto_advance_switch"
                    )
                }
            }

            // Section 4: Download Engine Settings
            item(key = "engine_heading") {
                TelegramSectionHeader("DOWNLOAD ENGINE")
            }

            item(key = "engine_group") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(shape = RoundedCornerShape(22.dp))
                ) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Wifi,
                        iconTint = secondary,
                        title = stringResource(R.string.wifi_only_title),
                        subtitle = stringResource(R.string.wifi_only_subtitle),
                        checked = downloadPreferences.wifiOnly,
                        checkedTrackColor = secondary,
                        onCheckedChange = onSetWifiOnly,
                        testTag = "settings_wifi_only_switch"
                    )

                    SettingsDivider()

                    SettingsSwitchRow(
                        icon = Icons.Rounded.Sync,
                        iconTint = primary,
                        title = stringResource(R.string.auto_resume_title),
                        subtitle = stringResource(R.string.auto_resume_subtitle),
                        checked = downloadPreferences.autoResumeOnReconnect,
                        checkedTrackColor = primary,
                        onCheckedChange = onSetAutoResume,
                        testTag = "settings_auto_resume_switch"
                    )

                    SettingsDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TelegramSquircleIcon(
                                icon = Icons.Rounded.Bolt,
                                tint = secondary
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.parallel_limit_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Up to 4 parallel HTTP chunks per file",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3).forEach { count ->
                                val selected = downloadPreferences.maxParallelDownloads == count
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetMaxParallel(count) },
                                    label = {
                                        Text(
                                            text = if (count == 1) "1 Song" else "$count Songs",
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = primary.copy(alpha = 0.18f),
                                        selectedLabelColor = primary
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_parallel_$count")
                                )
                            }
                        }
                    }

                    SettingsDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TelegramSquircleIcon(
                                icon = Icons.Rounded.Link,
                                tint = extra.dangerColor
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.extractor_api_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.extractor_api_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedTextField(
                            value = extractorInput,
                            onValueChange = { extractorInput = it },
                            placeholder = { Text("https://your-extractor.example/api") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_extractor_api_input")
                        )
                        Button(
                            onClick = { onSaveExtractorApiUrl(extractorInput) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primary),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_save_extractor_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Extractor Endpoint", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Section 5: Listening Statistics
            item(key = "stats_heading") {
                TelegramSectionHeader("LISTENING STATISTICS")
            }

            item(key = "stats_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsStatCard(
                        title = "Total Plays",
                        value = totalPlayCount.toString(),
                        icon = Icons.Rounded.Equalizer,
                        accent = primary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_total_plays_card")
                    )
                    SettingsStatCard(
                        title = "Library Songs",
                        value = tracks.size.toString(),
                        icon = Icons.Rounded.LibraryMusic,
                        accent = secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (topTrack != null) {
                item(key = "top_track_card") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                accentBorder = extra.warningColor.copy(alpha = 0.4f)
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelegramSquircleIcon(
                            icon = Icons.Rounded.Star,
                            tint = extra.warningColor,
                            size = 42.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Most Played Song",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${topTrack.title} (${topTrack.playCount} plays)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(key = "reset_plays_btn") {
                OutlinedButton(
                    onClick = onResetPlayCounts,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, extra.dangerColor.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = extra.dangerColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_reset_plays_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Song Play Counters", fontWeight = FontWeight.Bold)
                }
            }

            // Section 6: Updates & Info
            item(key = "updates_heading") {
                TelegramSectionHeader("UPDATES & ABOUT")
            }

            item(key = "app_updates_card") {
                AppUpdatesCard(
                    currentVersion = BuildConfig.VERSION_NAME,
                    repoSlug = updateRepoSlug,
                    updateState = updateState,
                    downloadState = updateDownloadState,
                    onSaveRepoSlug = onSaveUpdateRepoSlug,
                    onCheckForUpdates = onCheckForUpdates,
                    onStartInAppUpdate = onStartInAppUpdate,
                    onCancelInAppUpdate = onCancelInAppUpdate
                )
            }

            item(key = "update_info_card") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            accentBorder = primary.copy(alpha = 0.3f)
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TelegramSquircleIcon(
                        icon = Icons.Rounded.AutoAwesome,
                        tint = primary,
                        size = 40.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "What's New in v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "• Ultra-Smooth Anti-Lag Mode + GPU-optimized player (no heavy blur lag)\n• 4 new themes (12 total): Emerald Forest, Cherry Blossom, Cyberpunk Neon, Arctic Frost\n• Custom animated Rotary Speed Wheel modal (0.5× to 2×)\n• Pencil edit button & custom theme-aware Edit Song modal\n• Multi-platform downloads: TikTok, Telegram, Instagram, YouTube & direct URLs\n• In-app APK updater with install permission prompt & live progress",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelegramSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 10.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
        modifier = Modifier.padding(start = 66.dp, end = 16.dp)
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badgeText: String?,
    badgeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            TelegramSquircleIcon(
                icon = icon,
                tint = iconTint,
                size = 38.dp,
                iconSize = 21.dp
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    checkedTrackColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            TelegramSquircleIcon(
                icon = icon,
                tint = iconTint,
                size = 38.dp,
                iconSize = 21.dp
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = checkedTrackColor
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .liquidGlassSurface(shape = RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TelegramSquircleIcon(
            icon = icon,
            tint = accent,
            size = 40.dp
        )
        Column {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
