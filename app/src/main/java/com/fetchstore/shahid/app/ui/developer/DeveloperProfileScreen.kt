package com.fetchstore.shahid.app.ui.developer

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.DeveloperGithubRepo
import com.fetchstore.shahid.app.domain.DownloadTask
import com.fetchstore.shahid.app.domain.InstalledAppInfo
import com.fetchstore.shahid.app.domain.UserSettings
import com.fetchstore.shahid.app.ui.components.PlayStoreAppRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperProfileScreen(
    developerName: String,
    developerApps: List<AppCatalogItem>,
    extraGithubRepos: List<DeveloperGithubRepo>,
    isLoadingGithubRepos: Boolean,
    trackingRepoSlug: String?,
    installedApps: Map<String, InstalledAppInfo>,
    downloads: Map<String, DownloadTask>,
    settings: UserSettings,
    snackbarHostState: SnackbarHostState,
    onLoadGithubRepos: (String?) -> Unit,
    onTrackGithubRepo: (String) -> Unit,
    onBack: () -> Unit,
    onOpenApp: (AppCatalogItem) -> Unit,
    onPrimaryAction: (AppCatalogItem) -> Unit,
    onCancelDownloadNow: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var pendingCancelId by remember { mutableStateOf<String?>(null) }

    val githubOwner = remember(developerApps) {
        developerApps.firstNotNullOfOrNull { app ->
            app.githubRepo?.trim()?.substringBefore("/")?.takeIf { it.isNotBlank() }
        }
    }

    LaunchedEffect(githubOwner) {
        onLoadGithubRepos(githubOwner)
    }

    val existingRepos = remember(developerApps) {
        developerApps.mapNotNull { it.githubRepo?.lowercase() }.toSet()
    }
    val moreRepos = remember(extraGithubRepos, existingRepos) {
        extraGithubRepos.filter { it.fullName.lowercase() !in existingRepos }
    }

    val avatarUrl = remember(githubOwner, developerApps) {
        if (!githubOwner.isNullOrBlank()) "https://github.com/$githubOwner.png?size=256"
        else developerApps.firstOrNull()?.iconUrl.orEmpty()
    }
    val totalStars = remember(developerApps) { developerApps.sumOf { it.starsCount.toLong() } }
    val totalDownloads = remember(developerApps) { developerApps.sumOf { it.downloadCount } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = developerName,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "dev_header") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = developerName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(62.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = developerName.take(1).uppercase(),
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = developerName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = "Verified Developer",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = if (!githubOwner.isNullOrBlank()) "github.com/$githubOwner" else "Verified Open-Source Developer",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DevStatTile("In Store", "${developerApps.size}", Modifier.weight(1f))
                            if (totalStars > 0L) {
                                DevStatTile("GitHub Stars", "★ ${formatDevCount(totalStars)}", Modifier.weight(1f))
                            }
                            if (totalDownloads > 0L) {
                                DevStatTile("Downloads", formatDevCount(totalDownloads), Modifier.weight(1f))
                            }
                        }

                        if (!githubOwner.isNullOrBlank()) {
                            FilledTonalButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/$githubOwner"))
                                    runCatching { context.startActivity(intent) }
                                },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                            ) {
                                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open github.com/$githubOwner", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            item(key = "dev_apps_title") {
                Text(
                    text = "Apps in Fetch Store (${developerApps.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(developerApps, key = { it.id }) { app ->
                PlayStoreAppRow(
                    app = app,
                    installed = installedApps[app.packageName],
                    download = downloads[app.id],
                    compactMode = settings.compactMode,
                    hapticsEnabled = settings.hapticFeedback,
                    smoothAnimations = settings.smoothAnimations,
                    onOpenDetail = { onOpenApp(app) },
                    onPrimaryAction = { onPrimaryAction(app) },
                    onCancelDownload = { pendingCancelId = app.id }
                )
            }

            if (!githubOwner.isNullOrBlank() && (isLoadingGithubRepos || moreRepos.isNotEmpty())) {
                item(key = "more_gh_hdr") {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "More Android Apps by $githubOwner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (isLoadingGithubRepos) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    }
                }

                items(moreRepos, key = { it.fullName }) { repo ->
                    val isAdding = trackingRepoSlug.equals(repo.fullName, ignoreCase = true)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = repo.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = repo.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = buildString {
                                            append(formatDevCount(repo.stars.toLong()))
                                            if (repo.language.isNotBlank()) append(" • ${repo.language}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { onTrackGithubRepo(repo.fullName) },
                                enabled = trackingRepoSlug == null,
                                shape = CircleShape,
                                modifier = Modifier.height(36.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                            ) {
                                if (isAdding) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingCancelId?.let { appId ->
        val task = downloads[appId]
        AlertDialog(
            onDismissRequest = { pendingCancelId = null },
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null) },
            title = { Text("Cancel Download?") },
            text = { Text("Stop downloading ${task?.appName ?: "this app"} (${task?.progressPercent ?: 0}% completed)?") },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelDownloadNow(appId)
                        pendingCancelId = null
                    }
                ) { Text("Stop Download") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelId = null }) { Text("Keep Downloading") }
            }
        )
    }
}

@Composable
private fun DevStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

private fun formatDevCount(value: Long): String = when {
    value >= 1_000_000L -> String.format("%.1fM", value / 1_000_000.0)
    value >= 1_000L -> String.format("%.1fk", value / 1_000.0)
    else -> value.toString()
}
