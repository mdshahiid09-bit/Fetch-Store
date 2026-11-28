package com.fetchstore.shahid.app.ui.downloads

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.fetchstore.shahid.app.data.local.DownloadHistoryEntity
import com.fetchstore.shahid.app.domain.DownloadStatus
import com.fetchstore.shahid.app.domain.DownloadTask
import com.fetchstore.shahid.app.ui.components.formatBytes
import com.fetchstore.shahid.app.ui.components.formatSpeed
import java.io.File

@Composable
fun DownloadsScreen(
    downloads: Map<String, DownloadTask>,
    history: List<DownloadHistoryEntity>,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onInstallPath: (String) -> Unit,
    onInspectPath: (String) -> Unit,
    onSharePath: (String) -> Unit,
    onDeleteHistory: (DownloadHistoryEntity) -> Unit
) {
    val activeList = downloads.values.sortedByDescending { it.updatedAt }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "dl_title") {
            Text("Downloads", style = MaterialTheme.typography.headlineSmall)
        }

        if (activeList.isNotEmpty()) {
            item(key = "active_header") {
                Text("Queue & Active", style = MaterialTheme.typography.titleMedium)
            }
            items(activeList, key = { "active_${it.appId}" }) { task ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.appName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "v${task.versionName} • ${task.status.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            when (task.status) {
                                DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                                    IconButton(onClick = { onCancel(task.appId) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                                    }
                                }
                                DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                                    IconButton(onClick = { onRetry(task.appId) }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Retry")
                                    }
                                }
                                DownloadStatus.COMPLETED -> {
                                    task.filePath?.let { path ->
                                        FilledTonalButton(onClick = { onInstallPath(path) }) {
                                            Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Install")
                                        }
                                    }
                                }
                            }
                        }

                        if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.QUEUED) {
                            if (task.progressPercent > 0) {
                                LinearProgressIndicator(
                                    progress = { task.progressPercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${formatBytes(task.bytesDownloaded)} / ${formatBytes(task.totalBytes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${task.progressPercent}% • ${formatSpeed(task.speedBytesPerSec)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (task.status == DownloadStatus.FAILED && !task.errorMessage.isNullOrBlank()) {
                            Text(
                                text = task.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        item(key = "history_header") {
            Spacer(Modifier.height(4.dp))
            Text("Downloaded APKs", style = MaterialTheme.typography.titleMedium)
        }

        if (history.isEmpty()) {
            item(key = "empty_history") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No downloaded APKs yet. Apps you download will appear here for offline reinstall, inspection, or sharing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(history, key = { "hist_${it.appId}" }) { entry ->
                val exists = File(entry.filePath).exists()
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.appName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "v${entry.versionName} • ${formatBytes(entry.fileSizeBytes)}" +
                                    if (!exists) " • File deleted" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (exists) {
                            IconButton(onClick = { onInspectPath(entry.filePath) }) {
                                Icon(Icons.Rounded.Security, contentDescription = "Inspect APK")
                            }
                            IconButton(onClick = { onSharePath(entry.filePath) }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share APK")
                            }
                            IconButton(onClick = { onInstallPath(entry.filePath) }) {
                                Icon(
                                    Icons.Rounded.InstallMobile,
                                    contentDescription = "Install APK",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteHistory(entry) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}
