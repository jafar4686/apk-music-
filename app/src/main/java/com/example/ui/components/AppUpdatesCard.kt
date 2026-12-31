package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.download.formatBytes
import com.example.download.formatSpeed
import com.example.model.AppUpdateDownloadState
import com.example.ui.theme.LocalAppThemeExtra
import com.example.update.AppReleaseInfo
import com.example.update.AppUpdateUiState

@Composable
fun AppUpdatesCard(
    currentVersion: String,
    repoSlug: String,
    updateState: AppUpdateUiState,
    downloadState: AppUpdateDownloadState,
    onSaveRepoSlug: (String) -> Unit,
    onCheckForUpdates: (String) -> Unit,
    onStartInAppUpdate: (AppReleaseInfo) -> Unit,
    onCancelInAppUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extra = LocalAppThemeExtra.current
    val primary = MaterialTheme.colorScheme.primary
    var repoInput by remember(repoSlug) { mutableStateOf(repoSlug) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(shape = RoundedCornerShape(22.dp))
            .animateContentSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    icon = Icons.Rounded.SystemUpdate,
                    tint = primary,
                    size = 40.dp,
                    iconSize = 22.dp
                )
                Column {
                    Text(
                        text = stringResource(R.string.updates_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Installed: v$currentVersion",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (updateState is AppUpdateUiState.UpdateAvailable) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extra.warningColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = updateState.release.versionTag,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = extra.warningColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = repoInput,
            onValueChange = { repoInput = it },
            label = { Text(stringResource(R.string.updates_repo_hint)) },
            placeholder = { Text("username/repository") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_update_repo_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onCheckForUpdates(repoInput) },
                enabled = updateState !is AppUpdateUiState.Checking &&
                    downloadState !is AppUpdateDownloadState.Downloading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = primary),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("settings_check_updates_button")
            ) {
                if (updateState is AppUpdateUiState.Checking) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Checking...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.check_updates_label), fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = { onSaveRepoSlug(repoInput) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("settings_save_update_repo_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save repository", modifier = Modifier.size(18.dp))
            }
        }

        when (updateState) {
            is AppUpdateUiState.UpToDate -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.successColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = extra.successColor)
                        Text(
                            text = "You're up to date on v${updateState.currentVersion} (${updateState.repoSlug})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extra.successColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            is AppUpdateUiState.UpdateAvailable -> {
                val release = updateState.release
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.warningColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, extra.warningColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val header = buildString {
                            append("New update available: ${release.versionTag}")
                            if (release.formattedSize.isNotEmpty()) append(" • ${release.formattedSize}")
                        }
                        Text(
                            text = header,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = extra.warningColor
                        )
                        if (release.releaseNotes.isNotBlank()) {
                            Text(
                                text = release.releaseNotes.take(400),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        when (downloadState) {
                            is AppUpdateDownloadState.PermissionRequired -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = primary.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Security, contentDescription = null, tint = primary)
                                        Text(
                                            text = "Allow \"Install unknown apps\" permission, then return here to auto-download the update.",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onStartInAppUpdate(release) },
                                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_grant_install_permission_button")
                                ) {
                                    Icon(Icons.Rounded.Security, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Grant Permission & Update", fontWeight = FontWeight.Bold)
                                }
                            }

                            is AppUpdateDownloadState.Downloading -> {
                                val pct = downloadState.progressFraction?.let { (it * 100).toInt() }
                                val label = buildString {
                                    append("Downloading ${formatBytes(downloadState.downloadedBytes)}")
                                    if (downloadState.totalBytes > 0L) {
                                        append(" / ${formatBytes(downloadState.totalBytes)}")
                                    }
                                    if (pct != null) append("  ($pct%)")
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = extra.successColor
                                )
                                if (downloadState.progressFraction != null) {
                                    LinearProgressIndicator(
                                        progress = { downloadState.progressFraction!! },
                                        color = extra.successColor,
                                        trackColor = extra.successColor.copy(alpha = 0.2f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = extra.successColor,
                                        trackColor = extra.successColor.copy(alpha = 0.2f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (downloadState.speedBytesPerSec > 0L) {
                                            formatSpeed(downloadState.speedBytesPerSec)
                                        } else {
                                            "Starting stream..."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = onCancelInAppUpdate,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("settings_cancel_update_button")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Cancel", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            is AppUpdateDownloadState.Installing -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = extra.successColor,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Installing in-place & restarting... All songs and settings stay safe.",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = extra.successColor
                                    )
                                }
                            }

                            is AppUpdateDownloadState.Error -> {
                                Text(
                                    text = downloadState.message,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extra.dangerColor
                                )
                                Button(
                                    onClick = { onStartInAppUpdate(release) },
                                    colors = ButtonDefaults.buttonColors(containerColor = extra.successColor),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_retry_update_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry Update Download", fontWeight = FontWeight.Bold)
                                }
                            }

                            AppUpdateDownloadState.Idle -> {
                                Text(
                                    text = "Downloads the full package inside the app and updates in-place without uninstalling (keeps all songs & favorites).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        if (!release.apkDownloadUrl.isNullOrBlank()) {
                                            onStartInAppUpdate(release)
                                        } else {
                                            val url = release.primaryDownloadUrl
                                            if (url.startsWith("https://")) {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = extra.successColor),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_download_update_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Update & Restart (${release.versionTag})", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            is AppUpdateUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.dangerColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = extra.dangerColor)
                        Text(
                            text = updateState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.dangerColor
                        )
                    }
                }
            }

            else -> Unit
        }
    }
}
