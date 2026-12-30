package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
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
import com.example.model.DownloadPreferences
import com.example.model.DownloadSummary
import com.example.model.Track
import com.example.ui.components.AppUpdatesCard
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PlusBlue
import com.example.ui.theme.RoseAccent
import com.example.update.AppUpdateUiState

@Composable
fun SettingsScreen(
    isDarkMode: Boolean,
    autoPlayNext: Boolean,
    downloadPreferences: DownloadPreferences,
    downloadSummary: DownloadSummary,
    activeRoomCode: String?,
    updateRepoSlug: String,
    updateState: AppUpdateUiState,
    totalPlayCount: Int,
    tracks: List<Track>,
    onOpenDownloads: () -> Unit,
    onOpenRooms: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onSetWifiOnly: (Boolean) -> Unit,
    onSetAutoResume: (Boolean) -> Unit,
    onSetMaxParallel: (Int) -> Unit,
    onSaveExtractorApiUrl: (String) -> Unit,
    onSaveUpdateRepoSlug: (String) -> Unit,
    onCheckForUpdates: (String) -> Unit,
    onResetPlayCounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topTrack = remember(tracks) {
        tracks.maxByOrNull { it.playCount }?.takeIf { it.playCount > 0 }
    }
    var extractorInput by remember(downloadPreferences.customExtractorApiUrl) {
        mutableStateOf(downloadPreferences.customExtractorApiUrl)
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PlusBlue.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PlusBlue,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Quick Access Menu: Standalone Downloads & Online Listening Rooms
            item(key = "quick_access_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PlusBlue.copy(alpha = 0.35f))
                ) {
                    Column {
                        SettingsNavRow(
                            icon = Icons.Rounded.Download,
                            iconTint = CyanAccent,
                            title = stringResource(R.string.tab_downloads),
                            subtitle = if (downloadSummary.activeCount > 0) {
                                "${downloadSummary.activeCount} active • ${formatSpeed(downloadSummary.combinedSpeedBytesPerSec)}"
                            } else if (downloadSummary.badgeCount > 0) {
                                "${downloadSummary.badgeCount} waiting in queue"
                            } else {
                                "Open Instagram & parallel download queue"
                            },
                            badgeText = if (downloadSummary.badgeCount > 0) {
                                downloadSummary.badgeCount.coerceAtMost(99).toString()
                            } else {
                                null
                            },
                            badgeColor = PlusBlue,
                            onClick = onOpenDownloads,
                            testTag = "settings_open_downloads_row"
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        SettingsNavRow(
                            icon = Icons.Rounded.Groups,
                            iconTint = EmeraldAccent,
                            title = stringResource(R.string.rooms_section),
                            subtitle = if (!activeRoomCode.isNullOrBlank()) {
                                "Connected to room $activeRoomCode • Tap to open"
                            } else {
                                "Create or join a room online with a 6-digit code"
                            },
                            badgeText = activeRoomCode,
                            badgeColor = EmeraldAccent,
                            onClick = onOpenRooms,
                            testTag = "settings_open_rooms_row"
                        )
                    }
                }
            }

            // Appearance & Playback Switches
            item(key = "appearance_heading") {
                Text(
                    text = stringResource(R.string.appearance_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item(key = "appearance_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column {
                        SettingsSwitchRow(
                            icon = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            iconTint = if (isDarkMode) PlusBlue else AmberAccent,
                            title = stringResource(R.string.day_night_mode),
                            subtitle = if (isDarkMode) "Night Mode Active" else "Day Mode Active (Pure White)",
                            checked = isDarkMode,
                            checkedTrackColor = PlusBlue,
                            onCheckedChange = onToggleDarkMode,
                            testTag = "settings_dark_mode_switch"
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        SettingsSwitchRow(
                            icon = Icons.Rounded.QueueMusic,
                            iconTint = EmeraldAccent,
                            title = stringResource(R.string.auto_advance_title),
                            subtitle = stringResource(R.string.auto_advance_subtitle),
                            checked = autoPlayNext,
                            checkedTrackColor = EmeraldAccent,
                            onCheckedChange = onToggleAutoPlayNext,
                            testTag = "settings_auto_advance_switch"
                        )
                    }
                }
            }

            // Downloads & Instagram Settings Section
            item(key = "downloads_heading") {
                Text(
                    text = stringResource(R.string.downloads_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item(key = "downloads_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Wifi,
                            iconTint = CyanAccent,
                            title = stringResource(R.string.wifi_only_title),
                            subtitle = stringResource(R.string.wifi_only_subtitle),
                            checked = downloadPreferences.wifiOnly,
                            checkedTrackColor = CyanAccent,
                            onCheckedChange = onSetWifiOnly,
                            testTag = "settings_wifi_only_switch"
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        SettingsSwitchRow(
                            icon = Icons.Rounded.Sync,
                            iconTint = PlusBlue,
                            title = stringResource(R.string.auto_resume_title),
                            subtitle = stringResource(R.string.auto_resume_subtitle),
                            checked = downloadPreferences.autoResumeOnReconnect,
                            checkedTrackColor = PlusBlue,
                            onCheckedChange = onSetAutoResume,
                            testTag = "settings_auto_resume_switch"
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        // Parallel Download Limit
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CyanAccent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = CyanAccent)
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.parallel_limit_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Each file also uses up to 4 parallel HTTP chunks",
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
                                            selectedContainerColor = PlusBlue.copy(alpha = 0.16f),
                                            selectedLabelColor = PlusBlue
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("settings_parallel_$count")
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        // Optional Custom Instagram Extractor API Endpoint
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(RoseAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, tint = RoseAccent)
                                }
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
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PlusBlue),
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
            }

            // Total Song Plays & Statistics
            item(key = "stats_heading") {
                Text(
                    text = stringResource(R.string.stats_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item(key = "stats_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsStatCard(
                        title = "Total Song Plays",
                        value = totalPlayCount.toString(),
                        icon = Icons.Rounded.Equalizer,
                        accent = PlusBlue,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_total_plays_card")
                    )
                    SettingsStatCard(
                        title = "Library Songs",
                        value = tracks.size.toString(),
                        icon = Icons.Rounded.LibraryMusic,
                        accent = CyanAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (topTrack != null) {
                item(key = "top_track_card") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AmberAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberAccent)
                            }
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
            }

            item(key = "reset_plays_btn") {
                OutlinedButton(
                    onClick = onResetPlayCounts,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RoseAccent.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseAccent),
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

            // In-App GitHub Releases Update Menu
            item(key = "app_updates_card") {
                AppUpdatesCard(
                    currentVersion = BuildConfig.VERSION_NAME,
                    repoSlug = updateRepoSlug,
                    updateState = updateState,
                    onSaveRepoSlug = onSaveUpdateRepoSlug,
                    onCheckForUpdates = onCheckForUpdates
                )
            }

            // Update Info Card
            item(key = "update_info_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, PlusBlue.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PlusBlue.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = PlusBlue)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Update v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "• Brand-new package ID for clean installation without conflicts\n• Classic v4.8 2-tab layout (Sound & Settings) restored\n• Standalone Downloads menu moved cleanly inside Settings\n• Multi-device Online Listening Rooms with 6-character codes\n• Fresh v5.0 glowing vinyl icon & 120 Hz smooth rendering",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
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
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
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
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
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
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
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
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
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
}
