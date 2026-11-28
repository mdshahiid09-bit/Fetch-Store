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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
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

    // Exact Google Play Store animation: icon shrinks cleanly INSIDE the circular ring with zero corner overlap
    val innerIconSize by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (isDownloading) size * 0.60f else size,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
        ),
        label = "playStoreIconSize"
    )
    val cornerRadius by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (isDownloading) innerIconSize / 2 else (size * 0.22f),
        label = "playStoreIconCorner"
    )
    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = (download?.progressPercent ?: 0) / 100f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 240),
        label = "playStoreRingProgress"
    )

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (isDownloading) {
            if ((download?.progressPercent ?: 0) > 0) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.size(size),
                    strokeWidth = 3.5.dp,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(size),
                    strokeWidth = 3.5.dp,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        SubcomposeAsyncImage(
            model = iconUrl,
            contentDescription = "$appName icon",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(innerIconSize)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            loading = {
                ShimmerBox(
                    modifier = Modifier.size(innerIconSize),
                    cornerRadius = cornerRadius
                )
            },
            error = {
                Box(
                    modifier = Modifier
                        .size(innerIconSize)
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
    val accent = rememberIconAccentColor(
        iconUrl = app.iconUrl,
        fallback = MaterialTheme.colorScheme.primary
    )
    val gradient = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = 0.24f),
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
            MaterialTheme.colorScheme.surfaceVariant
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "EDITOR'S CHOICE • ${app.category.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "v${app.versionName}",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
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
                        size = 68.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = app.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (actionState == AppActionState.DOWNLOADING) {
                    ExpressiveWavyProgress(
                        progress = (download?.progressPercent ?: 0) / 100f,
                        animate = smoothAnimations
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${app.developer} • Open Source",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onPrimaryAction,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = when (actionState) {
                                AppActionState.INSTALL -> "Install"
                                AppActionState.DOWNLOADING -> "${download?.progressPercent ?: 0}%"
                                AppActionState.UPDATE -> "Update"
                                AppActionState.OPEN -> "Open"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TopChartRow(
    rank: Int,
    app: AppCatalogItem,
    installed: InstalledAppInfo?,
    download: DownloadTask?,
    smoothAnimations: Boolean,
    hapticsEnabled: Boolean,
    onOpenDetail: () -> Unit,
    onPrimaryAction: () -> Unit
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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$rank",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(26.dp)
            )
            AppIconWithProgress(
                iconUrl = app.iconUrl,
                appName = app.name,
                download = download,
                size = 52.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.category} • ${app.developer}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onPrimaryAction,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = when (actionState) {
                        AppActionState.DOWNLOADING -> "${download?.progressPercent ?: 0}%"
                        AppActionState.UPDATE -> "Update"
                        AppActionState.OPEN -> "Open"
                        AppActionState.INSTALL -> "Get"
                    }
                )
            }
        }
    }
}

@Composable
fun CategoryBentoTile(
    category: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (category.lowercase()) {
        "media" -> Icons.Rounded.PlayCircle
        "privacy" -> Icons.Rounded.Security
        "weather" -> Icons.Rounded.Cloud
        "tools" -> Icons.Rounded.Build
        "utilities" -> Icons.Rounded.Tune
        else -> Icons.Rounded.Apps
    }

    Surface(
        modifier = modifier
            .height(74.dp)
            .springClick(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(color.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = category,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "$count ${if (count == 1) "app" else "apps"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
    Surface(
        modifier = Modifier
            .width(114.dp)
            .springClick(
                animate = smoothAnimations,
                hapticsEnabled = hapticsEnabled,
                onClick = onClick
            ),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppIconWithProgress(
                iconUrl = app.iconUrl,
                appName = app.name,
                download = download,
                size = 66.dp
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
                    AppActionState.INSTALL -> "v${app.versionName}"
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
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compactMode) 10.dp else 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant
                    val metaText = buildAnnotatedString {
                        withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Medium)) {
                            append(app.category)
                        }
                        withStyle(SpanStyle(color = secondaryColor)) {
                            append(" • v${app.versionName}")
                            if (app.apkSizeBytes > 0L) {
                                append(" • ${formatBytes(app.apkSizeBytes)}")
                            }
                            if (app.starsCount > 0) {
                                val s = when {
                                    app.starsCount >= 1_000_000 -> String.format("%.1fM", app.starsCount / 1_000_000.0)
                                    app.starsCount >= 1_000 -> String.format("%.1fk", app.starsCount / 1_000.0)
                                    else -> app.starsCount.toString()
                                }
                                append(" • ★ $s")
                            }
                        }
                    }
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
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
                            Text("Update", maxLines = 1, softWrap = false)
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
                            Text("Open", maxLines = 1, softWrap = false)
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
                            Text("Install", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            if (actionState == AppActionState.DOWNLOADING) {
                Spacer(Modifier.height(10.dp))
                ExpressiveWavyProgress(
                    progress = (download?.progressPercent ?: 0) / 100f,
                    animate = smoothAnimations
                )
            }
        }
    }
}
