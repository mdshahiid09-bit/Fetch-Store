package com.fetchstore.shahid.app.ui.detail

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.DownloadTask
import com.fetchstore.shahid.app.domain.InstalledAppInfo
import com.fetchstore.shahid.app.domain.ReleaseAssetOption
import com.fetchstore.shahid.app.ui.components.AppActionState
import com.fetchstore.shahid.app.ui.components.AppIconWithProgress
import com.fetchstore.shahid.app.ui.components.ExpressiveWavyProgress
import com.fetchstore.shahid.app.ui.components.formatBytes
import com.fetchstore.shahid.app.ui.components.formatSpeed
import com.fetchstore.shahid.app.ui.components.rememberIconAccentColor
import com.fetchstore.shahid.app.ui.components.resolveActionState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDetailScreen(
    app: AppCatalogItem,
    installed: InstalledAppInfo?,
    download: DownloadTask?,
    downloadedFilePath: String?,
    variantOptions: List<ReleaseAssetOption>,
    onBack: () -> Unit,
    onOpened: () -> Unit,
    onRefreshRelease: () -> Unit,
    onToggleBookmark: () -> Unit,
    onPrimaryAction: () -> Unit,
    onCancelDownload: () -> Unit,
    onLoadVariants: () -> Unit,
    onPickVariant: (ReleaseAssetOption) -> Unit,
    onDismissVariants: () -> Unit,
    onInspectApk: (String) -> Unit,
    onShareApk: (String) -> Unit
) {
    val context = LocalContext.current
    val actionState = resolveActionState(app, installed, download)
    var changelogExpanded by remember { mutableStateOf(false) }
    var zoomedScreenshot by remember { mutableStateOf<String?>(null) }

    val accent = rememberIconAccentColor(
        iconUrl = app.iconUrl,
        fallback = MaterialTheme.colorScheme.primary
    )

    LaunchedEffect(app.id) {
        onOpened()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = accent.copy(alpha = 0.14f)
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onRefreshRelease) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Sync release")
                    }
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            imageVector = if (app.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (app.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Dynamic Palette-Tinted Play Store Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AppIconWithProgress(
                        iconUrl = app.iconUrl,
                        appName = app.name,
                        download = download,
                        size = 82.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.developer,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Play Store Stats Strip
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatBadge(title = "v${app.versionName}", label = "Latest")
                        StatBadge(title = formatBytes(app.apkSizeBytes), label = "APK Size")
                        StatBadge(
                            title = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64",
                            label = "Device ABI"
                        )
                        StatBadge(title = app.category, label = "Category")
                    }
                }

                // Expressive Action Area
                if (actionState == AppActionState.DOWNLOADING) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Downloading ${app.name}...", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${download?.progressPercent ?: 0}% • ${formatSpeed(download?.speedBytesPerSec ?: 0L)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        ExpressiveWavyProgress(
                            progress = (download?.progressPercent ?: 0) / 100f
                        )
                        OutlinedButton(
                            onClick = onCancelDownload,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Cancel Download")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPrimaryAction,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(50)
                        ) {
                            val (icon, text) = when (actionState) {
                                AppActionState.UPDATE -> Icons.Rounded.SystemUpdateAlt to "Update to v${app.versionName}"
                                AppActionState.OPEN -> Icons.Rounded.OpenInNew to "Open App"
                                else -> Icons.Rounded.Download to "Install"
                            }
                            Icon(icon, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(text, style = MaterialTheme.typography.labelLarge)
                        }
                        if (!app.githubRepo.isNullOrBlank()) {
                            FilledTonalButton(
                                onClick = onLoadVariants,
                                modifier = Modifier.height(54.dp),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Icon(Icons.Rounded.Layers, contentDescription = "APK Variants")
                            }
                        }
                    }
                }

                // Interactive Screenshots Carousel
                if (app.screenshots.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(app.screenshots, key = { it }) { shotUrl ->
                            AsyncImage(
                                model = shotUrl,
                                contentDescription = "${app.name} screenshot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .height(240.dp)
                                    .width(136.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { zoomedScreenshot = shotUrl }
                            )
                        }
                    }
                }

                // What's New / Changelog
                if (app.changelog.isNotBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("What's New", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = { changelogExpanded = !changelogExpanded }) {
                                    Text(if (changelogExpanded) "Show less" else "Expand")
                                }
                            }
                            Text(
                                text = app.changelog,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = if (changelogExpanded) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // About Section + Tags
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("About this app", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = app.description.ifBlank { app.tagline },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (app.tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            app.tags.forEach { tag ->
                                AssistChip(onClick = {}, label = { Text("#$tag") })
                            }
                        }
                    }
                }

                // Source, Inspect APK & Share Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!app.githubRepo.isNullOrBlank()) {
                        FilledTonalButton(
                            onClick = {
                                val url = "https://github.com/${app.githubRepo}"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("GitHub")
                        }
                    }
                    if (!downloadedFilePath.isNullOrBlank()) {
                        FilledTonalButton(
                            onClick = { onInspectApk(downloadedFilePath) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Inspect")
                        }
                        IconButton(onClick = { onShareApk(downloadedFilePath) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share APK")
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
            }
        }
    }

    // Fullscreen Screenshot Lightbox
    zoomedScreenshot?.let { shot ->
        Dialog(onDismissRequest = { zoomedScreenshot = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black
            ) {
                AsyncImage(
                    model = shot,
                    contentDescription = "Fullscreen screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(520.dp)
                        .clickable { zoomedScreenshot = null }
                )
            }
        }
    }

    // Multi-Architecture APK Variant Picker Dialog
    if (variantOptions.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = onDismissVariants,
            title = { Text("Choose APK Variant") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    variantOptions.forEach { asset ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (asset.isRecommended) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPickVariant(asset) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = asset.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(formatBytes(asset.sizeBytes))
                                        if (asset.isRecommended) append(" • Recommended for this device")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissVariants) { Text("Close") }
            }
        )
    }
}

@Composable
private fun StatBadge(title: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
