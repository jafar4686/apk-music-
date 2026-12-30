package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.PlusBlue
import com.example.ui.theme.RoseAccent
import com.example.update.AppUpdateUiState

@Composable
fun AppUpdatesCard(
    currentVersion: String,
    repoSlug: String,
    updateState: AppUpdateUiState,
    onSaveRepoSlug: (String) -> Unit,
    onCheckForUpdates: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var repoInput by remember(repoSlug) { mutableStateOf(repoSlug) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PlusBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = PlusBlue
                        )
                    }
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
                        color = AmberAccent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = updateState.release.versionTag,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = AmberAccent,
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
                    enabled = updateState !is AppUpdateUiState.Checking,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PlusBlue),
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
                    shape = RoundedCornerShape(12.dp),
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
                        color = EmeraldAccent.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent)
                            Text(
                                text = "You're up to date on v${updateState.currentVersion} (${updateState.repoSlug})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                is AppUpdateUiState.UpdateAvailable -> {
                    val release = updateState.release
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.35f)),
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
                                color = AmberAccent
                            )
                            if (release.releaseNotes.isNotBlank()) {
                                Text(
                                    text = release.releaseNotes.take(400),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Install directly over the current app to keep all your songs, favorites, and play counts.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    val url = release.primaryDownloadUrl
                                    if (url.startsWith("https://")) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_download_update_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download Update (${release.versionTag})", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                is AppUpdateUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RoseAccent.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RoseAccent)
                            Text(
                                text = updateState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = RoseAccent
                            )
                        }
                    }
                }

                else -> Unit
            }
        }
    }
}
