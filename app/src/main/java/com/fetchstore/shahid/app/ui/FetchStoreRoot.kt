package com.fetchstore.shahid.app.ui

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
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
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fetchstore.shahid.app.BuildConfig
import com.fetchstore.shahid.app.core.NotificationHelper
import com.fetchstore.shahid.app.data.local.DownloadHistoryEntity
import com.fetchstore.shahid.app.domain.DownloadStatus
import com.fetchstore.shahid.app.ui.components.ForcedUpdateGate
import com.fetchstore.shahid.app.ui.components.MaintenanceScreen
import com.fetchstore.shahid.app.ui.components.formatBytes
import com.fetchstore.shahid.app.ui.detail.AppDetailScreen
import com.fetchstore.shahid.app.ui.developer.DeveloperProfileScreen
import com.fetchstore.shahid.app.ui.downloads.DownloadsScreen
import com.fetchstore.shahid.app.ui.home.HomeScreen
import com.fetchstore.shahid.app.ui.onboarding.FetchSplashScreen
import com.fetchstore.shahid.app.ui.auth.AuthLandingScreen
import com.fetchstore.shahid.app.ui.onboarding.OnboardingScreen
import com.fetchstore.shahid.app.ui.profile.ProfileScreen
import com.fetchstore.shahid.app.ui.studio.MyAppsStudioScreen
import com.fetchstore.shahid.app.ui.publish.PublishAppScreen
import com.fetchstore.shahid.app.ui.settings.SettingsScreen
import com.fetchstore.shahid.app.ui.updates.UpdatesScreen

private enum class StoreTab(val label: String) {
    HOME("Explore"),
    UPDATES("Updates"),
    DOWNLOADS("Downloads"),
    ACCOUNT("Account"),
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
    val mySubmissions by viewModel.mySubmissions.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var showPublishScreen by remember { mutableStateOf(false) }
    var showMyAppsStudio by remember { mutableStateOf(false) }
    var currentTab by remember { mutableStateOf(StoreTab.HOME) }
    var selectedAppId by remember { mutableStateOf<String?>(null) }
    var selectedDeveloper by remember { mutableStateOf<String?>(null) }

    // Confirmation Popups & Dialogs State
    var showInstallPermDialog by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var pendingCancelAppId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteHistory by remember { mutableStateOf<DownloadHistoryEntity?>(null) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }
    var showUpdateAllConfirm by remember { mutableStateOf(false) }
    var submittedAppName by remember { mutableStateOf<String?>(null) }
    var refreshPermTick by remember { mutableStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { refreshPermTick++ }
    )

    // Real-time Package Install/Uninstall BroadcastReceiver so buttons flip to "Open" instantly!
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                viewModel.refreshInstalledPackages()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermTick++
                viewModel.refreshInstalledPackages()
                viewModel.resumePendingInstallIfPermitted()
                viewModel.checkForForcedStoreUpdate(silent = true)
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
                is UiEvent.SubmissionSuccess -> {
                    showPublishScreen = false
                    submittedAppName = event.appName
                }
            }
        }
    }

    // 1. Animated Full-Screen Splash Screen
    if (showSplash) {
        FetchSplashScreen(onFinished = { showSplash = false })
        return
    }

    // 2. Real-Time Admin Maintenance Gate (Controlled live from Firebase /config/maintenance)
    if (uiState.remoteConfig.maintenance.enabled) {
        MaintenanceScreen(
            config = uiState.remoteConfig.maintenance,
            onRetry = { viewModel.syncCatalog(isPullRefresh = true) }
        )
        return
    }

    // 3. 5-Screen Full-Screen Onboarding Flow
    if (!settings.onboardingCompleted) {
        val hasNotif = remember(refreshPermTick) { NotificationHelper.hasNotificationPermission(context) }
        val canInstall = remember(refreshPermTick) { viewModel.installerHelper.canRequestPackageInstalls() }

        OnboardingScreen(
            selectedTheme = settings.themeMode,
            hasNotificationPermission = hasNotif,
            canInstallPackages = canInstall,
            onSelectTheme = viewModel::setThemeMode,
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onOpenUnknownSources = {
                runCatching { context.startActivity(viewModel.installerHelper.createUnknownSourcesIntent()) }
            },
            onFinish = {
                viewModel.setOnboardingCompleted(true)
                viewModel.markWhatsNewSeen()
            }
        )
        return
    }

    // 3.5. Cool Authentication Landing Page (Continue with Google + Email/Password + Guest)
    if ((uiState.currentUser == null && !uiState.guestSkippedAuth) || uiState.showAuthLanding) {
        AuthLandingScreen(
            isBusy = uiState.isAuthBusy,
            errorMessage = uiState.authError,
            onGoogleIdToken = viewModel::signInWithGoogleToken,
            onGoogleError = viewModel::onGoogleSignInError,
            onEmailSignIn = viewModel::signInWithEmail,
            onEmailRegister = viewModel::registerWithEmail,
            onForgotPassword = viewModel::sendPasswordReset,
            onContinueAsGuest = viewModel::continueAsGuest
        )
        return
    }

    // 4. Forced In-App Store Update Gate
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
                    runCatching { context.startActivity(viewModel.installerHelper.createUnknownSourcesIntent()) }
                }
            )
        }
        return
    }

    // 4.5. Dedicated My Apps / Developer Studio Screen
    if (showMyAppsStudio) {
        MyAppsStudioScreen(
            currentUser = uiState.currentUser,
            submissions = mySubmissions,
            liveCatalog = uiState.apps,
            isBusy = uiState.isSubmittingApp,
            onBack = { showMyAppsStudio = false },
            onPublishNewApp = {
                showMyAppsStudio = false
                showPublishScreen = true
            },
            onOpenLiveApp = { liveApp ->
                showMyAppsStudio = false
                selectedAppId = liveApp.id
            },
            onUpdateSubmission = viewModel::updateMySubmission,
            onWithdrawSubmission = viewModel::withdrawMySubmission,
            onSignInClick = {
                showMyAppsStudio = false
                viewModel.openAuthLanding()
            }
        )
        return
    }

    // 5. User Publish App Screen (Submits directly to Firebase RTDB /submissions)
    if (showPublishScreen) {
        PublishAppScreen(
            mySubmissions = mySubmissions,
            isVerifyingRepo = uiState.isVerifyingRepo,
            repoVerifyMessage = uiState.repoVerifyMessage,
            isSubmitting = uiState.isSubmittingApp,
            onBack = {
                viewModel.clearSubmissionVerifyState()
                showPublishScreen = false
            },
            onVerifyRepo = viewModel::verifyRepoForSubmission,
            onSubmit = viewModel::submitUserApp
        )
        return
    }

    val activeDownloadCount = downloads.values.count {
        it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
    }

    // 6. Complete System Back Navigation + Exit App Confirmation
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
    BackHandler(enabled = selectedAppId == null && uiState.searchQuery.isBlank() && uiState.selectedCategory == "All" && currentTab == StoreTab.HOME) {
        showExitConfirmDialog = true
    }

    selectedDeveloper?.let { devName ->
        val devApps = remember(devName, uiState.apps) {
            val seedOwners = uiState.apps
                .filter { it.developer.equals(devName, ignoreCase = true) }
                .mapNotNull { it.githubRepo?.trim()?.substringBefore("/")?.lowercase()?.takeIf { o -> o.isNotBlank() } }
                .toSet()
            uiState.apps.filter { app ->
                val appOwner = app.githubRepo?.trim()?.substringBefore("/")?.lowercase()
                app.developer.equals(devName, ignoreCase = true) ||
                    app.developer.contains(devName, ignoreCase = true) ||
                    (appOwner != null && appOwner in seedOwners)
            }
        }
        DeveloperProfileScreen(
            developerName = devName,
            developerApps = devApps,
            extraGithubRepos = uiState.developerGithubRepos,
            isLoadingGithubRepos = uiState.isLoadingDeveloperRepos,
            trackingRepoSlug = uiState.trackingRepoSlug,
            installedApps = uiState.installedApps,
            downloads = downloads,
            settings = settings,
            snackbarHostState = snackbarHostState,
            onLoadGithubRepos = viewModel::loadDeveloperGithubRepos,
            onTrackGithubRepo = viewModel::trackGithubRepo,
            onBack = { selectedDeveloper = null },
            onOpenApp = { app ->
                selectedDeveloper = null
                selectedAppId = app.id
            },
            onPrimaryAction = viewModel::onPrimaryAppAction,
            onCancelDownloadNow = viewModel::cancelDownload
        )
        return
    }

    val selectedApp = selectedAppId?.let { id -> uiState.apps.firstOrNull { it.id == id } }
    if (selectedApp != null) {
        val historyEntry = uiState.downloadHistory.firstOrNull { it.appId == selectedApp.id }
        val activeFilePath = downloads[selectedApp.id]?.filePath ?: historyEntry?.filePath

        val relatedApps = remember(selectedApp.id, uiState.apps) {
            uiState.apps.filter {
                it.id != selectedApp.id && (it.category == selectedApp.category || it.developer.equals(selectedApp.developer, ignoreCase = true))
            }
        }
        AppDetailScreen(
            app = selectedApp,
            installed = uiState.installedApps[selectedApp.packageName],
            download = downloads[selectedApp.id],
            downloadedFilePath = activeFilePath,
            variantOptions = uiState.variantOptions,
            isRefreshing = uiState.isRefreshingDetail,
            snackbarHostState = snackbarHostState,
            reviews = uiState.activeAppReviews,
            currentUser = uiState.currentUser,
            relatedApps = relatedApps,
            onOpenRelatedApp = { rel ->
                viewModel.clearVariantOptions()
                selectedAppId = rel.id
            },
            onOpenDeveloper = { dev ->
                selectedDeveloper = dev
            },
            onSubmitReview = { rating, comment -> viewModel.submitAppReview(selectedApp.id, rating, comment) },
            onDeleteReview = { viewModel.deleteMyReview(selectedApp.id) },
            onRequireSignIn = viewModel::openAuthLanding,
            onBack = {
                viewModel.clearVariantOptions()
                selectedAppId = null
            },
            onOpened = {
                viewModel.onAppOpened(selectedApp)
                viewModel.recordRecentlyViewed(selectedApp.id)
                viewModel.observeReviewsForApp(selectedApp.id)
            },
            onRefreshRelease = { viewModel.refreshAppRelease(selectedApp) },
            onToggleBookmark = { viewModel.toggleBookmark(selectedApp) },
            onPrimaryAction = { viewModel.onPrimaryAppAction(selectedApp) },
            onCancelDownload = { pendingCancelAppId = selectedApp.id },
            onLoadVariants = { viewModel.loadReleaseVariants(selectedApp) },
            onPickVariant = { asset -> viewModel.downloadSpecificVariant(selectedApp, asset) },
            onDismissVariants = viewModel::clearVariantOptions,
            onInspectApk = { viewModel.inspectApkFile(it) },
            onShareApk = { viewModel.shareApkFile(it) }
        )
    } else {
        val updateCount = uiState.updatableApps.size

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    StoreTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            StoreTab.HOME -> Icons.Rounded.Explore
                            StoreTab.UPDATES -> Icons.Rounded.SystemUpdateAlt
                            StoreTab.DOWNLOADS -> Icons.Rounded.Download
                            StoreTab.ACCOUNT -> Icons.Rounded.Person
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
                            label = { Text(tab.label, maxLines = 1, softWrap = false) },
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
                            onOpenPublishApp = { showPublishScreen = true },
                            onDismissAnnouncement = viewModel::dismissAnnouncement,
                            onRefresh = { viewModel.syncCatalog(isPullRefresh = true) },
                            onOpenSettings = { currentTab = StoreTab.SETTINGS },
                            onOpenDetail = { selectedAppId = it.id },
                            onPrimaryAction = viewModel::onPrimaryAppAction,
                            onCancelDownload = { pendingCancelAppId = it }
                        )

                        StoreTab.UPDATES -> UpdatesScreen(
                            uiState = uiState,
                            settings = settings,
                            downloads = downloads,
                            onCheckUpdates = { viewModel.checkInstalledAppUpdates(notifyUser = false) },
                            onUpdateAll = { showUpdateAllConfirm = true },
                            onOpenDetail = { selectedAppId = it.id },
                            onPrimaryAction = viewModel::onPrimaryAppAction,
                            onCancelDownload = { pendingCancelAppId = it }
                        )

                        StoreTab.DOWNLOADS -> DownloadsScreen(
                            downloads = downloads,
                            history = uiState.downloadHistory,
                            catalogApps = uiState.apps,
                            installedApps = uiState.installedApps,
                            onCancel = { pendingCancelAppId = it },
                            onRetry = viewModel::retryDownload,
                            onInstallPath = viewModel::installApkFile,
                            onInspectPath = viewModel::inspectApkFile,
                            onSharePath = viewModel::shareApkFile,
                            onDeleteHistory = { pendingDeleteHistory = it },
                            onDeleteAllHistory = viewModel::deleteAllHistoryApks,
                            isRefreshing = uiState.isRefreshingDownloads,
                            onRefresh = viewModel::refreshDownloadsTab
                        )

                        StoreTab.ACCOUNT -> {
                            val savedList = remember(uiState.apps) { uiState.apps.filter { it.isBookmarked } }
                            val recentList = remember(uiState.recentlyViewedIds, uiState.apps) {
                                val map = uiState.apps.associateBy { it.id }
                                uiState.recentlyViewedIds.mapNotNull { map[it] }
                            }
                            ProfileScreen(
                                user = uiState.currentUser,
                                savedApps = savedList,
                                recentlyViewed = recentList,
                                installedCount = uiState.apps.count { it.packageName in uiState.installedApps },
                                submissionsCount = mySubmissions.size,
                                onOpenSignIn = viewModel::openAuthLanding,
                                onOpenMyAppsStudio = { showMyAppsStudio = true },
                                onOpenPublishApp = { showPublishScreen = true },
                                onOpenApp = { selectedAppId = it.id },
                                onUpdateName = viewModel::updateDisplayName,
                                onSignOut = viewModel::signOutUser,
                                onDeleteAccount = viewModel::deleteUserAccount
                            )
                        }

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
                            onClearCache = { showClearCacheConfirm = true },
                            onCheckStoreUpdate = { viewModel.checkForForcedStoreUpdate(silent = false) },
                            onRequestNotificationPerm = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onOpenUnknownSources = {
                                runCatching { context.startActivity(viewModel.installerHelper.createUnknownSourcesIntent()) }
                            },
                            onReplayOnboarding = {
                                viewModel.setOnboardingCompleted(false)
                            }
                        )
                    }
                }
            }
        }
    }

    // --- Confirmation Popups & Rich Dialogs ---

    submittedAppName?.let { name ->
        AlertDialog(
            onDismissRequest = { submittedAppName = null },
            icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("App Submitted!") },
            text = {
                Text("\"$name\" has been sent to Fetch Store Admin for review. Once approved in the Admin Panel, it will appear live in Fetch Store automatically.")
            },
            confirmButton = {
                Button(onClick = { submittedAppName = null }) { Text("Done") }
            }
        )
    }

    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            icon = { Icon(Icons.Rounded.ExitToApp, contentDescription = null) },
            title = { Text("Exit Fetch Store?") },
            text = {
                Text(
                    if (activeDownloadCount > 0) {
                        "$activeDownloadCount download(s) are still running in the background. They will continue in your notification bar if you exit."
                    } else {
                        "Are you sure you want to close Fetch Store?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirmDialog = false
                        (context as? Activity)?.finish()
                    }
                ) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmDialog = false }) { Text("Stay") }
            }
        )
    }

    pendingCancelAppId?.let { appId ->
        val task = downloads[appId]
        AlertDialog(
            onDismissRequest = { pendingCancelAppId = null },
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null) },
            title = { Text("Cancel Download?") },
            text = {
                Text("Stop downloading ${task?.appName ?: "this app"} (${task?.progressPercent ?: 0}% completed)?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelDownload(appId)
                        pendingCancelAppId = null
                    }
                ) { Text("Stop Download") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelAppId = null }) { Text("Keep Downloading") }
            }
        )
    }

    pendingDeleteHistory?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDeleteHistory = null },
            icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
            title = { Text("Delete APK File?") },
            text = {
                Text("Delete ${entry.appName} v${entry.versionName} (${formatBytes(entry.fileSizeBytes)}) from storage? This won't uninstall the app.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteHistoryApk(entry)
                        pendingDeleteHistory = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteHistory = null }) { Text("Cancel") }
            }
        )
    }

    if (showClearCacheConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCacheConfirm = false },
            icon = { Icon(Icons.Rounded.CleaningServices, contentDescription = null) },
            title = { Text("Clear Release Cache?") },
            text = {
                Text("This clears cached GitHub release metadata and finished download entries so Fetch Store fetches fresh data.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearCache()
                        showClearCacheConfirm = false
                    }
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showUpdateAllConfirm) {
        val count = uiState.updatableApps.size
        AlertDialog(
            onDismissRequest = { showUpdateAllConfirm = false },
            icon = { Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null) },
            title = { Text("Update All ($count Apps)?") },
            text = {
                Text("Fetch Store will download the latest GitHub release APKs for all $count outdated apps.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateAllConfirm = false
                        viewModel.updateAllApps()
                    }
                ) { Text("Update All") }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateAllConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (settings.lastSeenVersionCode in 1 until BuildConfig.VERSION_CODE) {
        AlertDialog(
            onDismissRequest = viewModel::markWhatsNewSeen,
            icon = { Icon(Icons.Rounded.NewReleases, contentDescription = null) },
            title = { Text("What's New in v${BuildConfig.VERSION_NAME}") },
            text = {
                Text(
                    "• Real-Time Firebase Spark Backend & Maintenance Control\n" +
                        "• Publish Your Own GitHub App Directly In-App\n" +
                        "• Sleek Single-Line Play Store Search Header\n" +
                        "• Instant Open Button Sync & Full Shimmer Effects"
                )
            },
            confirmButton = {
                Button(onClick = viewModel::markWhatsNewSeen) { Text("Awesome") }
            }
        )
    }

    if (showInstallPermDialog) {
        InstallPermissionDialog(
            onDismiss = { showInstallPermDialog = false },
            onOpenSettings = {
                showInstallPermDialog = false
                runCatching { context.startActivity(viewModel.installerHelper.createUnknownSourcesIntent()) }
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
