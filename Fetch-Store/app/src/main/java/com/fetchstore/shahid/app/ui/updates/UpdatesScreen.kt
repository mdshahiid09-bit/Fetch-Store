package com.fetchstore.shahid.app.ui.updates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.DownloadTask
import com.fetchstore.shahid.app.domain.UserSettings
import com.fetchstore.shahid.app.ui.MainUiState
import com.fetchstore.shahid.app.ui.components.PlayStoreAppRow
import com.fetchstore.shahid.app.ui.components.ShimmerAppRowSkeleton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
    uiState: MainUiState,
    settings: UserSettings,
    downloads: Map<String, DownloadTask>,
    onCheckUpdates: () -> Unit,
    onUpdateAll: () -> Unit,
    onOpenDetail: (AppCatalogItem) -> Unit,
    onPrimaryAction: (AppCatalogItem) -> Unit,
    onCancelDownload: (String) -> Unit
) {
    val updatable = uiState.updatableApps
    val upToDate = uiState.installedCatalogApps.filter { app -> updatable.none { it.id == app.id } }

    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = uiState.isCheckingUpdates,
        onRefresh = onCheckUpdates,
        state = pullState,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Updates", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${uiState.installedCatalogApps.size} tracked apps installed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onCheckUpdates) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Check updates")
                    }
                }
            }

            if (uiState.isCheckingUpdates) {
                items(4, key = { "upd_shimmer_$it" }) {
                    ShimmerAppRowSkeleton()
                }
            } else {
                if (updatable.isNotEmpty()) {
                    item(key = "update_all_banner") {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${updatable.size} Updates Ready",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Latest releases pulled straight from GitHub",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Button(onClick = onUpdateAll, shape = RoundedCornerShape(50)) {
                                    Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Update All")
                                }
                            }
                        }
                    }

                    items(updatable, key = { "upd_${it.id}" }) { app ->
                        PlayStoreAppRow(
                            app = app,
                            installed = uiState.installedApps[app.packageName],
                            download = downloads[app.id],
                            compactMode = settings.compactMode,
                            smoothAnimations = settings.smoothAnimations,
                            hapticsEnabled = settings.hapticFeedback,
                            onOpenDetail = { onOpenDetail(app) },
                            onPrimaryAction = { onPrimaryAction(app) },
                            onCancelDownload = { onCancelDownload(app.id) }
                        )
                    }
                } else {
                    item(key = "all_good") {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text("Everything is up to date", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Pull down anytime to check GitHub for newer releases.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (upToDate.isNotEmpty()) {
                    item(key = "installed_header") {
                        Spacer(Modifier.height(4.dp))
                        Text("Installed & Up to Date", style = MaterialTheme.typography.titleMedium)
                    }
                    items(upToDate, key = { "inst_${it.id}" }) { app ->
                        PlayStoreAppRow(
                            app = app,
                            installed = uiState.installedApps[app.packageName],
                            download = downloads[app.id],
                            compactMode = settings.compactMode,
                            smoothAnimations = settings.smoothAnimations,
                            hapticsEnabled = settings.hapticFeedback,
                            onOpenDetail = { onOpenDetail(app) },
                            onPrimaryAction = { onPrimaryAction(app) },
                            onCancelDownload = { onCancelDownload(app.id) }
                        )
                    }
                }
            }
        }
    }
}
