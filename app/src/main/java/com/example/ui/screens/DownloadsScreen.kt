package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.download.formatBytes
import com.example.download.formatEta
import com.example.download.formatSpeed
import com.example.model.DownloadFilter
import com.example.model.DownloadSource
import com.example.model.DownloadStatus
import com.example.model.DownloadSummary
import com.example.model.DownloadTask
import com.example.ui.components.TelegramSquircleIcon
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalAppThemeExtra

@Composable
fun DownloadsScreen(
    tasks: List<DownloadTask>,
    summary: DownloadSummary,
    onOpenAddLink: () -> Unit,
    onImportTxtUri: (Uri) -> Unit,
    onPauseTask: (String) -> Unit,
    onResumeTask: (String) -> Unit,
    onRetryTask: (String) -> Unit,
    onCancelTask: (String) -> Unit,
    onPlayDownloaded: (DownloadTask) -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onClearCompleted: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    var activeFilter by remember { mutableStateOf(DownloadFilter.ALL) }

    val txtPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportTxtUri(uri)
        }
    }

    val filteredTasks by remember(tasks, activeFilter) {
        derivedStateOf {
            when (activeFilter) {
                DownloadFilter.ALL -> tasks
                DownloadFilter.ACTIVE -> tasks.filter { it.isInFlightOrWaiting }
                DownloadFilter.PAUSED -> tasks.filter {
                    it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.FAILED
                }
                DownloadFilter.COMPLETED -> tasks.filter { it.status == DownloadStatus.COMPLETED }
            }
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 168.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with Back + Import TXT + Add Link
            item(key = "downloads_header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (onBack != null) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("downloads_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Settings"
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Downloads",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${tasks.size} total • ${summary.badgeCount} in queue",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { txtPickerLauncher.launch(arrayOf("text/plain", "*/*")) },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("downloads_import_txt_button")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(".txt", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onOpenAddLink,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("downloads_add_link_button")
                        ) {
                            Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Live Throughput Glass Summary Card
            item(key = "downloads_summary", contentType = "summary") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            strong = true,
                            elevation = 8.dp
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            TelegramSquircleIcon(
                                icon = Icons.Rounded.Bolt,
                                tint = secondary,
                                size = 42.dp,
                                iconSize = 22.dp
                            )
                            Column {
                                Text(
                                    text = if (summary.activeCount > 0) {
                                        "Turbo Multi-Segment Active"
                                    } else if (summary.waitingCount > 0) {
                                        "Offline — Auto-Resumes Later"
                                    } else {
                                        "Offline Resumable Queue"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${summary.activeCount} active • ${summary.queuedCount} queued • ${summary.completedCount} done",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (summary.activeCount > 0) {
                                secondary.copy(alpha = 0.18f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            }
                        ) {
                            Text(
                                text = formatSpeed(summary.combinedSpeedBytesPerSec),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (summary.activeCount > 0) secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (tasks.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPauseAll,
                                enabled = summary.badgeCount > 0,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("downloads_pause_all_button")
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pause All")
                            }
                            OutlinedButton(
                                onClick = onResumeAll,
                                enabled = tasks.any {
                                    it.status == DownloadStatus.PAUSED ||
                                        it.status == DownloadStatus.WAITING_NETWORK ||
                                        it.status == DownloadStatus.FAILED
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("downloads_resume_all_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Resume All")
                            }
                            OutlinedButton(
                                onClick = onClearCompleted,
                                enabled = summary.completedCount > 0,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("downloads_clear_completed_button")
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Done")
                            }
                        }
                    }
                }
            }

            // Filter Chips Row
            item(key = "downloads_filters", contentType = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DownloadFilterChip(
                        label = "All (${tasks.size})",
                        selected = activeFilter == DownloadFilter.ALL,
                        onClick = { activeFilter = DownloadFilter.ALL },
                        testTag = "dl_filter_all"
                    )
                    DownloadFilterChip(
                        label = "Active (${summary.badgeCount})",
                        selected = activeFilter == DownloadFilter.ACTIVE,
                        onClick = { activeFilter = DownloadFilter.ACTIVE },
                        testTag = "dl_filter_active"
                    )
                    DownloadFilterChip(
                        label = "Paused / Failed",
                        selected = activeFilter == DownloadFilter.PAUSED,
                        onClick = { activeFilter = DownloadFilter.PAUSED },
                        testTag = "dl_filter_paused"
                    )
                    DownloadFilterChip(
                        label = "Done (${summary.completedCount})",
                        selected = activeFilter == DownloadFilter.COMPLETED,
                        onClick = { activeFilter = DownloadFilter.COMPLETED },
                        testTag = "dl_filter_done"
                    )
                }
            }

            if (filteredTasks.isEmpty()) {
                item(key = "downloads_empty", contentType = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(shape = RoundedCornerShape(24.dp))
                            .padding(horizontal = 24.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(primary.copy(alpha = 0.22f), secondary.copy(alpha = 0.16f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = if (tasks.isEmpty()) "No Downloads Yet" else "No Matching Downloads",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (tasks.isEmpty()) {
                                "Paste an Instagram, TikTok, YouTube, Telegram, or direct audio link — or import a .txt file. Downloads resume automatically offline."
                            } else {
                                "Try another filter chip above to view your queued or completed tracks."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (tasks.isEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { txtPickerLauncher.launch(arrayOf("text/plain", "*/*")) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("downloads_empty_import_txt_button")
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Import .txt", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onOpenAddLink,
                                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("downloads_empty_add_button")
                                ) {
                                    Icon(Icons.Rounded.AddLink, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Link", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                items(
                    items = filteredTasks,
                    key = { it.id },
                    contentType = { "download_card" }
                ) { task ->
                    DownloadTaskCard(
                        task = task,
                        onPause = { onPauseTask(task.id) },
                        onResume = { onResumeTask(task.id) },
                        onRetry = { onRetryTask(task.id) },
                        onCancel = { onCancelTask(task.id) },
                        onPlay = { onPlayDownloaded(task) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val primary = MaterialTheme.colorScheme.primary
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = primary.copy(alpha = 0.18f),
            selectedLabelColor = primary
        ),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    )
}

@Composable
private fun DownloadTaskCard(
    task: DownloadTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onPlay: () -> Unit
) {
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    val accentColor = when (task.status) {
        DownloadStatus.COMPLETED -> extra.successColor
        DownloadStatus.FAILED -> extra.dangerColor
        DownloadStatus.WAITING_NETWORK, DownloadStatus.PAUSED -> extra.warningColor
        DownloadStatus.DOWNLOADING, DownloadStatus.RESOLVING -> primary
        DownloadStatus.QUEUED -> secondary
    }

    val isInsta = task.sourceType == DownloadSource.INSTAGRAM
    val percent = (task.progressFraction * 100f).toInt().coerceIn(0, 100)
    val remaining = (task.totalBytes - task.downloadedBytes).coerceAtLeast(0L)
    val eta = if (task.status == DownloadStatus.DOWNLOADING) formatEta(remaining, task.speedBytesPerSec) else ""

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                accentBorder = if (task.status == DownloadStatus.DOWNLOADING) accentColor.copy(alpha = 0.45f) else null
            )
            .animateContentSize()
            .padding(14.dp)
            .testTag("download_card_${task.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val icon = when (task.status) {
                DownloadStatus.COMPLETED -> Icons.Rounded.CheckCircle
                DownloadStatus.FAILED -> Icons.Rounded.ErrorOutline
                DownloadStatus.WAITING_NETWORK -> Icons.Rounded.WifiOff
                DownloadStatus.PAUSED -> Icons.Rounded.Pause
                else -> Icons.Rounded.MusicNote
            }
            TelegramSquircleIcon(
                icon = icon,
                tint = accentColor,
                size = 44.dp,
                iconSize = 22.dp
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val (srcLabel, srcColor) = when (task.sourceType) {
                        DownloadSource.INSTAGRAM -> "Instagram" to androidx.compose.ui.graphics.Color(0xFFE1306C)
                        DownloadSource.TIKTOK -> "TikTok" to androidx.compose.ui.graphics.Color(0xFF00D2C6)
                        DownloadSource.YOUTUBE -> "YouTube" to androidx.compose.ui.graphics.Color(0xFFFF3B30)
                        DownloadSource.TELEGRAM -> "Telegram" to androidx.compose.ui.graphics.Color(0xFF2AABEE)
                        DownloadSource.DIRECT_URL -> "Audio URL" to primary
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = srcColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = srcLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = srcColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (task.segmentCount > 1 && task.status == DownloadStatus.DOWNLOADING) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = secondary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${task.segmentCount}x Turbo",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = task.artist,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when (task.status) {
                DownloadStatus.DOWNLOADING, DownloadStatus.RESOLVING, DownloadStatus.QUEUED -> {
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier.testTag("download_pause_${task.id}")
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause download", tint = primary)
                    }
                }
                DownloadStatus.PAUSED, DownloadStatus.WAITING_NETWORK -> {
                    IconButton(
                        onClick = onResume,
                        modifier = Modifier.testTag("download_resume_${task.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume download", tint = extra.warningColor)
                    }
                }
                DownloadStatus.FAILED -> {
                    IconButton(
                        onClick = onRetry,
                        modifier = Modifier.testTag("download_retry_${task.id}")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Retry download", tint = extra.dangerColor)
                    }
                }
                DownloadStatus.COMPLETED -> {
                    IconButton(
                        onClick = onPlay,
                        modifier = Modifier.testTag("download_play_${task.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play song", tint = extra.successColor)
                    }
                }
            }

            IconButton(
                onClick = onCancel,
                modifier = Modifier.testTag("download_cancel_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove download",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when {
            task.status == DownloadStatus.RESOLVING ||
                (task.status == DownloadStatus.DOWNLOADING && task.totalBytes <= 0L) -> {
                LinearProgressIndicator(
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
            else -> {
                LinearProgressIndicator(
                    progress = { task.progressFraction },
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusLabel = when (task.status) {
                DownloadStatus.QUEUED -> "Queued"
                DownloadStatus.RESOLVING -> "Extracting media link..."
                DownloadStatus.DOWNLOADING -> {
                    val sizeText = if (task.totalBytes > 0L) {
                        "${formatBytes(task.downloadedBytes)} / ${formatBytes(task.totalBytes)}"
                    } else {
                        formatBytes(task.downloadedBytes)
                    }
                    buildString {
                        append("$percent% • $sizeText")
                        if (eta.isNotEmpty()) append(" • $eta")
                    }
                }
                DownloadStatus.WAITING_NETWORK -> "Waiting for network • ${formatBytes(task.downloadedBytes)} saved"
                DownloadStatus.PAUSED -> "Paused • ${formatBytes(task.downloadedBytes)} saved"
                DownloadStatus.COMPLETED -> "Added to library • ${formatBytes(task.totalBytes)}"
                DownloadStatus.FAILED -> "Failed"
            }

            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (task.status == DownloadStatus.DOWNLOADING && task.speedBytesPerSec > 0L) {
                Text(
                    text = formatSpeed(task.speedBytesPerSec),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = secondary
                )
            }
        }

        if (!task.errorMessage.isNullOrBlank() &&
            (task.status == DownloadStatus.FAILED || task.status == DownloadStatus.WAITING_NETWORK)
        ) {
            Text(
                text = task.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = if (task.status == DownloadStatus.FAILED) extra.dangerColor else extra.warningColor
            )
        }
    }
}
