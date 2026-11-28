package com.fetchstore.shahid.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fetchstore.shahid.app.core.NotificationHelper
import com.fetchstore.shahid.app.domain.DownloadStatus
import com.fetchstore.shahid.app.ui.components.ForcedUpdateGate
import com.fetchstore.shahid.app.ui.components.formatBytes
import com.fetchstore.shahid.app.ui.detail.AppDetailScreen
import com.fetchstore.shahid.app.ui.downloads.DownloadsScreen
import com.fetchstore.shahid.app.ui.home.HomeScreen
import com.fetchstore.shahid.app.ui.settings.SettingsScreen
import com.fetchstore.shahid.app.ui.updates.UpdatesScreen

private enum class StoreTab(val label: String) {
    HOME("Explore"),
    UPDATES("Updates"),
    DOWNLOADS("Downloads"),
    SETTINGS("Settings")
}

@Composable
fun FetchStoreRoot(
    viewModel: MainViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(StoreTab.HOME) }
    var selectedAppId by remember { mutableStateOf<String?>(null) }
    var showInstallPermDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // System Back Button / Gesture Navigation Integration
    BackHandler(enabled = selectedAppId != null) {
        viewModel.clearVariantOptions()
        selectedAppId = null
    }
    BackHandler(enabled = selectedAppId == null && uiState.searchQuery.isNotBlank()) {
        viewModel.onSearchQueryChanged("")
    }
    BackHandler(enabled = selectedAppId == null && uiState.searchQuery.isBlank() && uiState.selectedCategory != "All") {
        viewModel.onCategorySelected("All")
    }
    BackHandler(enabled = selectedAppId == null && uiState.searchQuery.isBlank() && uiState.selectedCategory == "All" && currentTab != StoreTab.HOME) {
        currentTab = StoreTab.HOME
    }


    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {}
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshInstalledPackages()
                viewModel.resumePendingInstallIfPermitted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                UiEvent.RequestInstallPermission -> showInstallPermDialog = true
            }
        }
    }

    val forcedUpdate = uiState.forcedStoreUpdate
    if (forcedUpdate != null && forcedUpdate.isForced) {
        ForcedUpdateGate(
            updateInfo = forcedUpdate,
            downloadTask = downloads[MainViewModel.SELF_UPDATE_ID],
            onStartDownload = { viewModel.downloadForcedStoreUpdate() },
            onCancelDownload = { viewModel.cancelForcedStoreUpdateDownload() },
            onInstallDownloaded = { path -> viewModel.installApkFile(path) }
        )
        if (showInstallPermDialog) {
            InstallPermissionDialog(
                onDismiss = { showInstallPermDialog = false },
                onOpenSettings = {
                    showInstallPermDialog = false
                    context.startActivity(viewModel.installerHelper.createUnknownSourcesIntent())
                }
            )
        }
        return
    }

    val selectedApp = selectedAppId?.let { id -> uiState.apps.firstOrNull { it.id == id } }
    if (selectedApp != null) {
        val historyEntry = uiState.downloadHistory.firstOrNull { it.appId == selectedApp.id }
        val activeFilePath = downloads[selectedApp.id]?.filePath ?: historyEntry?.filePath

        AppDetailScreen(
            app = selectedApp,
            installed = uiState.installedApps[selectedApp.packageName],
            download = downloads[selectedApp.id],
            downloadedFilePath = activeFilePath,
            variantOptions = uiState.variantOptions,
            onBack = {
                viewModel.clearVariantOptions()
                selectedAppId = null
            },
            onOpened = { viewModel.onAppOpened(selectedApp) },
            onRefreshRelease = { viewModel.refreshAppRelease(selectedApp) },
            onToggleBookmark = { viewModel.toggleBookmark(selectedApp) },
            onPrimaryAction = { viewModel.onPrimaryAppAction(selectedApp) },
            onCancelDownload = { viewModel.cancelDownload(selectedApp.id) },
            onLoadVariants = { viewModel.loadReleaseVariants(selectedApp) },
            onPickVariant = { asset -> viewModel.downloadSpecificVariant(selectedApp, asset) },
            onDismissVariants = viewModel::clearVariantOptions,
            onInspectApk = { viewModel.inspectApkFile(it) },
            onShareApk = { viewModel.shareApkFile(it) }
        )
    } else {
        val updateCount = uiState.updatableApps.size
        val activeDownloadCount = downloads.values.count {
            it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    StoreTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            StoreTab.HOME -> Icons.Rounded.Explore
                            StoreTab.UPDATES -> Icons.Rounded.SystemUpdateAlt
                            StoreTab.DOWNLOADS -> Icons.Rounded.Download
                            StoreTab.SETTINGS -> Icons.Rounded.Settings
                        }
                        val badgeCount = when (tab) {
                            StoreTab.UPDATES -> updateCount
                            StoreTab.DOWNLOADS -> activeDownloadCount
                            else -> 0
                        }
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            label = { Text(tab.label) },
                            icon = {
                                if (badgeCount > 0) {
                                    BadgedBox(badge = { Badge { Text("$badgeCount") } }) {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = tab.label)
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Crossfade(targetState = currentTab, label = "tabSwitch") { tab ->
                    when (tab) {
                        StoreTab.HOME -> HomeScreen(
                            uiState = uiState,
                            settings = settings,
                            downloads = downloads,
                            onSearchChange = viewModel::onSearchQueryChanged,
                            onCategorySelect = viewModel::onCategorySelected,
                            onSortSelect = viewModel::onSortModeSelected,
                            onTrackGithubRepo = viewModel::trackGithubRepo,
                            onRefresh = { viewModel.syncCatalog(isPullRefresh = true) },
                            onOpenSettings = { currentTab = StoreTab.SETTINGS },
                            onOpenDetail = { selectedAppId = it.id },
                            onPrimaryAction = viewModel::onPrimaryAppAction,
                            onCancelDownload = viewModel::cancelDownload
                        )

                        StoreTab.UPDATES -> UpdatesScreen(
                            uiState = uiState,
                            settings = settings,
                            downloads = downloads,
                            onCheckUpdates = { viewModel.checkInstalledAppUpdates(notifyUser = false) },
                            onUpdateAll = viewModel::updateAllApps,
                            onOpenDetail = { selectedAppId = it.id },
                            onPrimaryAction = viewModel::onPrimaryAppAction,
                            onCancelDownload = viewModel::cancelDownload
                        )

                        StoreTab.DOWNLOADS -> DownloadsScreen(
                            downloads = downloads,
                            history = uiState.downloadHistory,
                            onCancel = viewModel::cancelDownload,
                            onRetry = viewModel::retryDownload,
                            onInstallPath = viewModel::installApkFile,
                            onInspectPath = viewModel::inspectApkFile,
                            onSharePath = viewModel::shareApkFile,
                            onDeleteHistory = viewModel::deleteHistoryApk
                        )

                        StoreTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            canInstallPackages = viewModel.installerHelper.canRequestPackageInstalls(),
                            onCycleTheme = viewModel::cycleThemeMode,
                            onToggleDynamicColor = viewModel::setDynamicColor,
                            onToggleCompact = viewModel::setCompactMode,
                            onToggleHaptics = viewModel::setHapticFeedback,
                            onToggleAutoCheck = viewModel::setAutoCheckUpdates,
                            onToggleSmoothMotion = viewModel::setSmoothAnimations,
                            onSelectInstaller = viewModel::setInstallerMode,
                            onAddCatalogUrl = viewModel::addCatalogUrl,
                            onRemoveCatalogUrl = viewModel::removeCatalogUrl,
                            onSavePat = viewModel::saveGithubPat,
                            onClearCache = viewModel::clearCache,
                            onCheckStoreUpdate = { viewModel.checkForForcedStoreUpdate(silent = false) },
                            onRequestNotificationPerm = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onOpenUnknownSources = {
                                context.startActivity(viewModel.installerHelper.createUnknownSourcesIntent())
                            }
                        )
                    }
                }
            }
        }
    }

    if (showInstallPermDialog) {
        InstallPermissionDialog(
            onDismiss = { showInstallPermDialog = false },
            onOpenSettings = {
                showInstallPermDialog = false
                context.startActivity(viewModel.installerHelper.createUnknownSourcesIntent())
            }
        )
    }

    uiState.inspectionReport?.let { report ->
        AlertDialog(
            onDismissRequest = viewModel::dismissInspection,
            title = { Text("APK Inspection") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("File: ${report.fileName}", style = MaterialTheme.typography.titleSmall)
                    Text("Package: ${report.packageName}", style = MaterialTheme.typography.bodyMedium)
                    Text("Version: ${report.versionName} (${report.versionCode})", style = MaterialTheme.typography.bodyMedium)
                    Text("SDK: min ${report.minSdk} / target ${report.targetSdk}", style = MaterialTheme.typography.bodyMedium)
                    Text("Size: ${formatBytes(report.fileSizeBytes)}", style = MaterialTheme.typography.bodyMedium)
                    Text("SHA-256 Cert:\n${report.sha256Signature}", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "Permissions (${report.permissions.size}):\n" +
                            report.permissions.take(15).joinToString("\n") { "• ${it.substringAfterLast('.')}" },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissInspection) { Text("Close") }
            }
        )
    }
}

@Composable
private fun InstallPermissionDialog(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Allow App Installs") },
        text = {
            Text("Fetch Store needs permission to install APKs on this device. Enable \"Allow from this source\" in Android Settings to continue.")
        },
        confirmButton = {
            TextButton(onClick = onOpenSettings) { Text("Open Settings") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
