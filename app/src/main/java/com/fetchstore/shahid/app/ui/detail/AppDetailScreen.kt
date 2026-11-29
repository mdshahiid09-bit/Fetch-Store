package com.fetchstore.shahid.app.ui.detail

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.AppReview
import com.fetchstore.shahid.app.domain.UserAccount
import com.fetchstore.shahid.app.domain.DownloadStatus
import com.fetchstore.shahid.app.domain.DownloadTask
import com.fetchstore.shahid.app.domain.InstalledAppInfo
import com.fetchstore.shahid.app.domain.ReleaseAssetOption
import com.fetchstore.shahid.app.ui.components.AppActionState
import com.fetchstore.shahid.app.ui.components.AppIconWithProgress
import com.fetchstore.shahid.app.ui.components.ShimmerBox
import com.fetchstore.shahid.app.ui.components.formatBytes
import com.fetchstore.shahid.app.ui.components.formatSpeed
import com.fetchstore.shahid.app.ui.components.resolveActionState

private fun cleanMarkdownForPlayStore(raw: String): String {
    return raw
        .replace(Regex("!\\[[^\\]]*\\]\\([^)]*\\)"), "")
        .replace(Regex("\\[([^\\]]+)\\]\\([^)]*\\)"), "$1")
        .replace(Regex("(?m)^#{1,6}\\s*"), "")
        .replace("**", "")
        .replace("__", "")
        .replace("`", "")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDetailScreen(
    app: AppCatalogItem,
    installed: InstalledAppInfo?,
    download: DownloadTask?,
    downloadedFilePath: String?,
    variantOptions: List<ReleaseAssetOption>,
    isRefreshing: Boolean = false,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    reviews: List<AppReview> = emptyList(),
    currentUser: UserAccount? = null,
    relatedApps: List<AppCatalogItem> = emptyList(),
    onOpenRelatedApp: (AppCatalogItem) -> Unit = {},
    onOpenDeveloper: (String) -> Unit = {},
    onSubmitReview: (Int, String) -> Unit = { _, _ -> },
    onDeleteReview: () -> Unit = {},
    onRequireSignIn: () -> Unit = {},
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
    var aboutExpanded by remember { mutableStateOf(false) }
    var zoomedScreenshot by remember { mutableStateOf<String?>(null) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var draftRating by remember { mutableStateOf(5) }
    var draftComment by remember { mutableStateOf("") }

    BackHandler(enabled = zoomedScreenshot != null) {
        zoomedScreenshot = null
    }

    LaunchedEffect(app.id) {
        onOpened()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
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
                            contentDescription = "Save to wishlist",
                            tint = if (app.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { padding ->
        val pullState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefreshRelease,
            state = pullState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
        if (isRefreshing) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ShimmerBox(modifier = Modifier.size(76.dp), cornerRadius = 18.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShimmerBox(modifier = Modifier.width(180.dp).height(20.dp), cornerRadius = 8.dp)
                        ShimmerBox(modifier = Modifier.width(120.dp).height(14.dp), cornerRadius = 6.dp)
                    }
                }
                ShimmerBox(modifier = Modifier.fillMaxWidth().height(54.dp), cornerRadius = 16.dp)
                ShimmerBox(modifier = Modifier.fillMaxWidth().height(48.dp), cornerRadius = 50.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShimmerBox(modifier = Modifier.width(136.dp).height(220.dp), cornerRadius = 16.dp)
                    ShimmerBox(modifier = Modifier.width(136.dp).height(220.dp), cornerRadius = 16.dp)
                }
                ShimmerBox(modifier = Modifier.fillMaxWidth().height(110.dp), cornerRadius = 16.dp)
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Exact Google Play Store App Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                AppIconWithProgress(
                    iconUrl = app.iconUrl,
                    appName = app.name,
                    download = download,
                    size = 76.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenDeveloper(app.developer) }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = app.developer,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "View all apps by ${app.developer}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    if (actionState == AppActionState.DOWNLOADING) {
                        Text(
                            text = "${download?.progressPercent ?: 0}% of ${formatBytes(download?.totalBytes ?: app.apkSizeBytes)} • ${formatSpeed(download?.speedBytesPerSec ?: 0L)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Open source • No ads • Verified GitHub",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Exact Google Play Store Horizontal Stats Row with Vertical Dividers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (app.starsCount > 0) {
                    PlayStatColumn(title = "★ ${formatCompactCount(app.starsCount.toLong())}", subtitle = "GitHub Stars")
                    VerticalDivider(modifier = Modifier.height(26.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (app.downloadCount > 0L) {
                    PlayStatColumn(title = formatCompactCount(app.downloadCount), subtitle = "Downloads")
                    VerticalDivider(modifier = Modifier.height(26.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
                PlayStatColumn(title = "v${app.versionName}", subtitle = "Version")
                VerticalDivider(modifier = Modifier.height(26.dp), color = MaterialTheme.colorScheme.outlineVariant)
                PlayStatColumn(title = formatBytes(app.apkSizeBytes), subtitle = "Size")
                VerticalDivider(modifier = Modifier.height(26.dp), color = MaterialTheme.colorScheme.outlineVariant)
                PlayStatColumn(
                    title = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64",
                    subtitle = "Architecture"
                )
                VerticalDivider(modifier = Modifier.height(26.dp), color = MaterialTheme.colorScheme.outlineVariant)
                PlayStatColumn(title = "FOSS", subtitle = "Open Source")
                VerticalDivider(modifier = Modifier.height(26.dp), color = MaterialTheme.colorScheme.outlineVariant)
                PlayStatColumn(title = app.category, subtitle = "Category")
            }

            // Exact Google Play Store Primary Action Buttons
            if (actionState == AppActionState.DOWNLOADING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancelDownload,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("${download?.progressPercent ?: 0}%", fontWeight = FontWeight.SemiBold)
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
                            .height(48.dp),
                        shape = RoundedCornerShape(50)
                    ) {
                        val (icon, text) = when (actionState) {
                            AppActionState.UPDATE -> Icons.Rounded.SystemUpdateAlt to "Update"
                            AppActionState.OPEN -> Icons.Rounded.OpenInNew to "Open"
                            else -> Icons.Rounded.Download to "Install"
                        }
                        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(text, style = MaterialTheme.typography.labelLarge)
                    }
                    if (!app.githubRepo.isNullOrBlank()) {
                        FilledTonalButton(
                            onClick = onLoadVariants,
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            Icon(Icons.Rounded.Layers, contentDescription = "APK Variants")
                        }
                    }
                }
            }

            if (download?.status == DownloadStatus.FAILED && !download.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Download failed: ${download.errorMessage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Real Verified Screenshots Carousel (Auto-hides broken images, never shows blank grey boxes!)
            if (app.screenshots.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(app.screenshots, key = { it }) { shotUrl ->
                        SubcomposeAsyncImage(
                            model = shotUrl,
                            contentDescription = "${app.name} screenshot",
                            contentScale = ContentScale.FillHeight,
                            modifier = Modifier
                                .height(236.dp)
                                .widthIn(min = 110.dp, max = 320.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { zoomedScreenshot = shotUrl },
                            loading = {
                                ShimmerBox(
                                    modifier = Modifier
                                        .height(236.dp)
                                        .width(132.dp),
                                    cornerRadius = 14.dp
                                )
                            },
                            error = {
                                // Hide completely instead of drawing a broken grey box
                                Spacer(Modifier.size(0.dp))
                            }
                        )
                    }
                }
            }

            // Play Store "About this app" Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .clickable { aboutExpanded = !aboutExpanded },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("About this app", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Expand about",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = app.description.ifBlank { app.tagline },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (aboutExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (app.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        app.tags.forEach { tag ->
                            AssistChip(
                                onClick = {},
                                label = { Text(tag) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }
            }

            // Play Store "What's new" Section (Clean stripped Markdown)
            val cleanChangelog = remember(app.changelog) { cleanMarkdownForPlayStore(app.changelog) }
            if (cleanChangelog.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .clickable { changelogExpanded = !changelogExpanded },
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("What's new", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (changelogExpanded) "Less" else "More",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = cleanChangelog,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (changelogExpanded) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Exact Play Store "Data safety" Section
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Data safety", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Safety starts with understanding how developers collect and share your data. This app is open-source and fetched directly from its official GitHub release.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DataSafetyRow(
                            icon = Icons.Rounded.VerifiedUser,
                            text = "Downloaded directly from github.com/${app.githubRepo ?: "source"}"
                        )
                        DataSafetyRow(
                            icon = Icons.Rounded.Lock,
                            text = "No Fetch Store tracking, ads, or intermediary servers"
                        )
                        DataSafetyRow(
                            icon = Icons.Rounded.CheckCircleOutline,
                            text = "APK signature & permissions inspectable offline"
                        )
                    }
                }
            }

            // Source, Inspect APK & Share Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!app.githubRepo.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            val url = "https://github.com/${app.githubRepo}"
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Source Code")
                    }
                }
                if (!downloadedFilePath.isNullOrBlank()) {
                    FilledTonalButton(
                        onClick = { onInspectApk(downloadedFilePath) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Inspect APK")
                    }
                    IconButton(onClick = { onShareApk(downloadedFilePath) }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share APK")
                    }
                }
            }


            // Live User Ratings & Reviews Section (Firebase /reviews/{appId})
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ratings & Reviews",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val avg = if (reviews.isNotEmpty()) reviews.map { it.rating }.average() else 0.0
                    Text(
                        text = if (reviews.isEmpty()) "No reviews yet — be the first!"
                        else String.format("★ %.1f average • %d review%s", avg, reviews.size, if (reviews.size == 1) "" else "s"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = {
                        if (currentUser == null) {
                            onRequireSignIn()
                        } else {
                            val mine = reviews.firstOrNull { it.uid == currentUser.uid }
                            draftRating = mine?.rating ?: 5
                            draftComment = mine?.comment.orEmpty()
                            showReviewDialog = true
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Write Review", maxLines = 1, softWrap = false)
                }
            }

            if (reviews.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    reviews.take(6).forEach { rev ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(rev.authorName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "★".repeat(rev.rating),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (currentUser?.uid == rev.uid) {
                                            IconButton(
                                                onClick = onDeleteReview,
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete review",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (rev.comment.isNotBlank()) {
                                    Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            // Similar & Developer Apps
            if (relatedApps.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Similar & Related Apps",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(relatedApps.take(8), key = { it.id }) { rel ->
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .clickable { onOpenRelatedApp(rel) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AsyncImage(
                                model = rel.iconUrl,
                                contentDescription = rel.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = rel.name,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
        }
        }
    }

    zoomedScreenshot?.let { shot ->
        Dialog(onDismissRequest = { zoomedScreenshot = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black
            ) {
                AsyncImage(
                    model = shot,
                    contentDescription = "Fullscreen screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(540.dp)
                        .clickable { zoomedScreenshot = null }
                )
            }
        }
    }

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

    if (showReviewDialog) {
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate ${app.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { draftRating = star }) {
                                Icon(
                                    imageVector = if (star <= draftRating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = draftComment,
                        onValueChange = { draftComment = it },
                        label = { Text("Share your experience (optional)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReview(draftRating, draftComment)
                    showReviewDialog = false
                }) { Text("Post Review") }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }

}

@Composable
private fun PlayStatColumn(title: String, subtitle: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun DataSafetyRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatCompactCount(value: Long): String = when {
    value >= 1_000_000L -> String.format("%.1fM", value / 1_000_000.0)
    value >= 1_000L -> String.format("%.1fk", value / 1_000.0)
    else -> value.toString()
}
