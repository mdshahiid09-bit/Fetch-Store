package com.fetchstore.shahid.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fetchstore.shahid.app.BuildConfig
import com.fetchstore.shahid.app.core.Constants
import com.fetchstore.shahid.app.core.NotificationHelper
import com.fetchstore.shahid.app.domain.InstallerMode
import com.fetchstore.shahid.app.domain.UserSettings
import com.fetchstore.shahid.app.ui.components.segmentedCardShape
import com.fetchstore.shahid.app.ui.components.springClick

@Composable
fun SettingsScreen(
    settings: UserSettings,
    canInstallPackages: Boolean,
    onCycleTheme: () -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleCompact: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAutoCheck: (Boolean) -> Unit,
    onToggleSmoothMotion: (Boolean) -> Unit,
    onSelectInstaller: (InstallerMode) -> Unit,
    onAddCatalogUrl: (String) -> Unit,
    onRemoveCatalogUrl: (String) -> Unit,
    onSavePat: (String) -> Unit,
    onClearCache: () -> Unit,
    onCheckStoreUpdate: () -> Unit,
    onRequestNotificationPerm: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onReplayOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val hasNotifPerm = NotificationHelper.hasNotificationPermission(context)

    var showAddRepoDialog by remember { mutableStateOf(false) }
    var newRepoUrl by remember { mutableStateOf("") }
    var showPatDialog by remember { mutableStateOf(false) }
    var patInput by remember(settings.githubPat) { mutableStateOf(settings.githubPat) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_header") {
            Text("Settings", style = MaterialTheme.typography.headlineSmall)
        }

        // Orion v2.8.0-style 6-Tile Quick Toggles Grid
        item(key = "quick_toggles") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Quick Toggles", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickToggleTile(
                        title = "Theme",
                        subtitle = settings.themeMode.label,
                        icon = Icons.Rounded.Contrast,
                        active = true,
                        modifier = Modifier.weight(1f),
                        onClick = onCycleTheme
                    )
                    QuickToggleTile(
                        title = "Material You",
                        subtitle = if (settings.dynamicColor) "On" else "Off",
                        icon = Icons.Rounded.Palette,
                        active = settings.dynamicColor,
                        modifier = Modifier.weight(1f),
                        onClick = { onToggleDynamicColor(!settings.dynamicColor) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickToggleTile(
                        title = "Compact",
                        subtitle = if (settings.compactMode) "Dense" else "Standard",
                        icon = Icons.Rounded.ViewAgenda,
                        active = settings.compactMode,
                        modifier = Modifier.weight(1f),
                        onClick = { onToggleCompact(!settings.compactMode) }
                    )
                    QuickToggleTile(
                        title = "Auto-Update",
                        subtitle = if (settings.autoCheckUpdates) "On Launch" else "Manual",
                        icon = Icons.Rounded.SystemUpdate,
                        active = settings.autoCheckUpdates,
                        modifier = Modifier.weight(1f),
                        onClick = { onToggleAutoCheck(!settings.autoCheckUpdates) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickToggleTile(
                        title = "Haptics",
                        subtitle = if (settings.hapticFeedback) "On" else "Off",
                        icon = Icons.Rounded.Vibration,
                        active = settings.hapticFeedback,
                        modifier = Modifier.weight(1f),
                        onClick = { onToggleHaptics(!settings.hapticFeedback) }
                    )
                    QuickToggleTile(
                        title = "Smooth Motion",
                        subtitle = if (settings.smoothAnimations) "Expressive" else "Lite",
                        icon = Icons.Rounded.Animation,
                        active = settings.smoothAnimations,
                        modifier = Modifier.weight(1f),
                        onClick = { onToggleSmoothMotion(!settings.smoothAnimations) }
                    )
                }
            }
        }

        // Permissions Segmented Group
        item(key = "permissions_group") {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "Permissions",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                SegmentedActionRow(
                    index = 0,
                    total = 2,
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Push & Download Notifications",
                    subtitle = if (hasNotifPerm) "Granted" else "Tap to allow download & update alerts",
                    onClick = onRequestNotificationPerm
                )
                SegmentedActionRow(
                    index = 1,
                    total = 2,
                    icon = Icons.Rounded.Security,
                    title = "Install Unknown Apps",
                    subtitle = if (canInstallPackages) "Granted" else "Tap to allow in-app APK installs",
                    onClick = onOpenUnknownSources
                )
            }
        }

        // Installer Method Selector
        item(key = "installer_group") {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "Installer Method",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                val modes = InstallerMode.entries
                modes.forEachIndexed { idx, mode ->
                    Surface(
                        shape = segmentedCardShape(idx, modes.size),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectInstaller(mode) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.installerMode == mode,
                                onClick = { onSelectInstaller(mode) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    mode.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Catalog Sources (Multi-Repo) & GitHub PAT
        item(key = "catalog_group") {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Catalog Repositories", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showAddRepoDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Repo")
                    }
                }

                val urls = settings.catalogUrls
                urls.forEachIndexed { idx, url ->
                    Surface(
                        shape = segmentedCardShape(idx, urls.size + 2),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (url == Constants.DEFAULT_CATALOG_URL) "Official Fetch Store Catalog" else "Custom Repository",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = url,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (urls.size > 1) {
                                IconButton(onClick = { onRemoveCatalogUrl(url) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove")
                                }
                            }
                        }
                    }
                }

                SegmentedActionRow(
                    index = urls.size,
                    total = urls.size + 2,
                    icon = Icons.Rounded.Key,
                    title = "GitHub Personal Access Token",
                    subtitle = if (settings.githubPat.isBlank()) {
                        "Optional • Increases API limit to 5,000 req/hr"
                    } else {
                        "Configured (5,000 req/hr active)"
                    },
                    onClick = { showPatDialog = true }
                )

                SegmentedActionRow(
                    index = urls.size + 1,
                    total = urls.size + 2,
                    icon = Icons.Rounded.CleaningServices,
                    title = "Clear Release Cache",
                    subtitle = "Force fresh GitHub release lookups",
                    onClick = onClearCache
                )
            }
        }

        // Self-Updater & About
        item(key = "about_group") {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "About Fetch Store",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                SegmentedActionRow(
                    index = 0,
                    total = 3,
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Check for Store Update",
                    subtitle = "Installed v${BuildConfig.VERSION_NAME} • Forced in-app updates enabled",
                    onClick = onCheckStoreUpdate
                )
                SegmentedActionRow(
                    index = 1,
                    total = 3,
                    icon = Icons.Rounded.Palette,
                    title = "Replay Onboarding Tour",
                    subtitle = "Re-open the 5-step welcome & setup walkthrough",
                    onClick = onReplayOnboarding
                )
                SegmentedActionRow(
                    index = 2,
                    total = 3,
                    icon = Icons.Rounded.Code,
                    title = "Open Source • Zero Tracking",
                    subtitle = "github.com/${Constants.SELF_GITHUB_REPO} • ${Constants.DEVELOPER_EMAIL}",
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${Constants.SELF_GITHUB_REPO}"))
                        )
                    }
                )
            }
        }
    }

    if (showAddRepoDialog) {
        AlertDialog(
            onDismissRequest = { showAddRepoDialog = false },
            title = { Text("Add Catalog Repository") },
            text = {
                OutlinedTextField(
                    value = newRepoUrl,
                    onValueChange = { newRepoUrl = it },
                    label = { Text("Raw catalog.json URL") },
                    placeholder = { Text("https://raw.githubusercontent.com/.../catalog.json") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newRepoUrl.startsWith("https://")) {
                            onAddCatalogUrl(newRepoUrl)
                            newRepoUrl = ""
                            showAddRepoDialog = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRepoDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPatDialog) {
        AlertDialog(
            onDismissRequest = { showPatDialog = false },
            title = { Text("GitHub Access Token") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Stored locally in DataStore only. Increases GitHub Releases API rate limit from 60 to 5,000 requests/hour.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = patInput,
                        onValueChange = { patInput = it },
                        label = { Text("ghp_... (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSavePat(patInput)
                        showPatDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showPatDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun QuickToggleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val container = if (active) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val content = if (active) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .height(82.dp)
            .springClick(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = container
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(content.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = content,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = content.copy(alpha = 0.82f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SegmentedActionRow(
    index: Int,
    total: Int,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = segmentedCardShape(index, total),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
