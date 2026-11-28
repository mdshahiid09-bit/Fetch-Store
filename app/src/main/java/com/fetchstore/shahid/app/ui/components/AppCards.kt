package com.fetchstore.shahid.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.DownloadStatus
import com.fetchstore.shahid.app.domain.DownloadTask
import com.fetchstore.shahid.app.domain.InstalledAppInfo
import com.fetchstore.shahid.app.domain.VersionComparator

enum class AppActionState {
    INSTALL,
    DOWNLOADING,
    UPDATE,
    OPEN
}

fun resolveActionState(
    app: AppCatalogItem,
    installed: InstalledAppInfo?,
    download: DownloadTask?
): AppActionState {
    if (download != null && (download.status == DownloadStatus.DOWNLOADING || download.status == DownloadStatus.QUEUED)) {
        return AppActionState.DOWNLOADING
    }
    if (installed != null) {
        val hasUpdate = VersionComparator.isNewer(app.versionName, installed.versionName)
        return if (hasUpdate) AppActionState.UPDATE else AppActionState.OPEN
    }
    return AppActionState.INSTALL
}

@Composable
fun AppIconWithProgress(
    iconUrl: String,
    appName: String,
    download: DownloadTask?,
    size: Dp = 56.dp
) {
    val isDownloading = download != null &&
        (download.status == DownloadStatus.DOWNLOADING || download.status == DownloadStatus.QUEUED)

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = iconUrl,
            contentDescription = "$appName icon",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(if (isDownloading) size - 8.dp else size)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            error = {
                Box(
                    modifier = Modifier
                        .size(size)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        )

        if (isDownloading) {
            if (download!!.progressPercent > 0) {
                CircularProgressIndicator(
                    progress = { download.progressPercent / 100f },
                    modifier = Modifier.size(size),
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primaryContainer
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(size),
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun FeaturedHeroCard(
    app: AppCatalogItem,
    installed: InstalledAppInfo?,
    download: DownloadTask?,
    smoothAnimations: Boolean,
    hapticsEnabled: Boolean,
    onOpenDetail: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    val actionState = resolveActionState(app, installed, download)
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
        )
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .springClick(
                animate = smoothAnimations,
                hapticsEnabled = hapticsEnabled,
                onClick = onOpenDetail
            ),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "FEATURED • ${app.category.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppIconWithProgress(
                        iconUrl = app.iconUrl,
                        appName = app.name,
                        download = download,
                        size = 64.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${app.developer} • v${app.versionName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onPrimaryAction,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = when (actionState) {
                                AppActionState.INSTALL -> "Install"
                                AppActionState.DOWNLOADING -> "${download?.progressPercent ?: 0}%"
                                AppActionState.UPDATE -> "Update"
                                AppActionState.OPEN -> "Open"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppSwimlaneTile(
    app: AppCatalogItem,
    installed: InstalledAppInfo?,
    download: DownloadTask?,
    smoothAnimations: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit
) {
    val actionState = resolveActionState(app, installed, download)
    Column(
        modifier = Modifier
            .width(104.dp)
            .springClick(
                animate = smoothAnimations,
                hapticsEnabled = hapticsEnabled,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIconWithProgress(
            iconUrl = app.iconUrl,
            appName = app.name,
            download = download,
            size = 72.dp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = app.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = when (actionState) {
                AppActionState.DOWNLOADING -> "${download?.progressPercent ?: 0}%"
                AppActionState.UPDATE -> "Update"
                AppActionState.OPEN -> "Installed"
                AppActionState.INSTALL -> app.category
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (actionState == AppActionState.UPDATE) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1
        )
    }
}

@Composable
fun PlayStoreAppRow(
    app: AppCatalogItem,
    installed: InstalledAppInfo?,
    download: DownloadTask?,
    compactMode: Boolean,
    smoothAnimations: Boolean,
    hapticsEnabled: Boolean,
    onOpenDetail: () -> Unit,
    onPrimaryAction: () -> Unit,
    onCancelDownload: () -> Unit
) {
    val actionState = resolveActionState(app, installed, download)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .springClick(
                animate = smoothAnimations,
                hapticsEnabled = hapticsEnabled,
                onClick = onOpenDetail
            ),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compactMode) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconWithProgress(
                iconUrl = app.iconUrl,
                appName = app.name,
                download = download,
                size = if (compactMode) 48.dp else 56.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compactMode) {
                    Text(
                        text = app.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "• v${app.versionName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (app.apkSizeBytes > 0L) {
                        Text(
                            text = "• ${formatBytes(app.apkSizeBytes)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))

            when (actionState) {
                AppActionState.DOWNLOADING -> {
                    FilledTonalButton(
                        onClick = onCancelDownload,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("${download?.progressPercent ?: 0}%")
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                AppActionState.UPDATE -> {
                    Button(
                        onClick = onPrimaryAction,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Update")
                    }
                }
                AppActionState.OPEN -> {
                    FilledTonalButton(
                        onClick = onPrimaryAction,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Open")
                    }
                }
                AppActionState.INSTALL -> {
                    FilledTonalButton(
                        onClick = onPrimaryAction,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Install")
                    }
                }
            }
        }
    }
}
