package com.fetchstore.shahid.app.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fetchstore.shahid.app.BuildConfig
import com.fetchstore.shahid.app.core.NotificationHelper
import com.fetchstore.shahid.app.data.local.DownloadHistoryEntity
import com.fetchstore.shahid.app.data.local.UserPreferences
import com.fetchstore.shahid.app.data.remote.FirebaseAuthService
import com.fetchstore.shahid.app.data.remote.FirebaseStoreService
import com.fetchstore.shahid.app.data.repository.StoreRepository
import com.fetchstore.shahid.app.domain.AppReview
import com.fetchstore.shahid.app.domain.DeveloperGithubRepo
import com.fetchstore.shahid.app.domain.UserAccount
import com.fetchstore.shahid.app.domain.ApkInspectionReport
import com.fetchstore.shahid.app.domain.ApkInspector
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.AppSubmissionRequest
import com.fetchstore.shahid.app.domain.DownloadTask
import com.fetchstore.shahid.app.domain.InstalledAppInfo
import com.fetchstore.shahid.app.domain.InstallerMode
import com.fetchstore.shahid.app.domain.ReleaseAssetOption
import com.fetchstore.shahid.app.domain.SortMode
import com.fetchstore.shahid.app.domain.StoreRemoteConfig
import com.fetchstore.shahid.app.domain.StoreUpdateInfo
import com.fetchstore.shahid.app.domain.ThemeMode
import com.fetchstore.shahid.app.domain.UserSettings
import com.fetchstore.shahid.app.domain.UserSubmissionRecord
import com.fetchstore.shahid.app.domain.VersionComparator
import com.fetchstore.shahid.app.installer.ApkDownloadManager
import com.fetchstore.shahid.app.installer.InstallResultReceiver
import com.fetchstore.shahid.app.installer.PackageInstallerHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data object RequestInstallPermission : UiEvent
    data class SubmissionSuccess(val appName: String) : UiEvent
}

data class MainUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isCheckingUpdates: Boolean = false,
    val isRefreshingDetail: Boolean = false,
    val isRefreshingDownloads: Boolean = false,
    val errorMessage: String? = null,
    val apps: List<AppCatalogItem> = emptyList(),
    val installedApps: Map<String, InstalledAppInfo> = emptyMap(),
    val downloadHistory: List<DownloadHistoryEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val sortMode: SortMode = SortMode.FEATURED,
    val remoteConfig: StoreRemoteConfig = StoreRemoteConfig(),
    val announcementDismissed: Boolean = false,
    val forcedStoreUpdate: StoreUpdateInfo? = null,
    val inspectionReport: ApkInspectionReport? = null,
    val variantOptions: List<ReleaseAssetOption> = emptyList(),
    val isLoadingVariants: Boolean = false,
    val isVerifyingRepo: Boolean = false,
    val repoVerifyMessage: String? = null,
    val isSubmittingApp: Boolean = false,
    val pendingInstallApkPath: String? = null,
    val currentUser: UserAccount? = null,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val guestSkippedAuth: Boolean = false,
    val showAuthLanding: Boolean = false,
    val recentlyViewedIds: List<String> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val activeAppReviews: List<AppReview> = emptyList(),
    val developerGithubRepos: List<DeveloperGithubRepo> = emptyList(),
    val isLoadingDeveloperRepos: Boolean = false,
    val trackingRepoSlug: String? = null
) {
    val categories: List<String>
        get() = listOf("All", "Saved") + apps.map { it.category }.distinct().sorted()

    val featuredApps: List<AppCatalogItem>
        get() = apps.filter { it.featured }.ifEmpty { apps.take(4) }

    val filteredApps: List<AppCatalogItem>
        get() {
            val base = apps.filter { app ->
                val catMatch = when (selectedCategory) {
                    "All" -> true
                    "Saved" -> app.isBookmarked
                    else -> app.category.equals(selectedCategory, ignoreCase = true)
                }
                val q = searchQuery.trim()
                val queryMatch = q.isEmpty() ||
                    app.name.contains(q, ignoreCase = true) ||
                    app.packageName.contains(q, ignoreCase = true) ||
                    app.developer.contains(q, ignoreCase = true) ||
                    app.tagline.contains(q, ignoreCase = true) ||
                    app.tags.any { it.contains(q, ignoreCase = true) }
                catMatch && queryMatch
            }
            return when (sortMode) {
                SortMode.FEATURED -> base.sortedByDescending { it.featured }
                SortMode.NAME_ASC -> base.sortedBy { it.name.lowercase() }
                SortMode.CATEGORY -> base.sortedBy { it.category.lowercase() }
                SortMode.INSTALLED -> base.sortedByDescending { it.packageName in installedApps }
            }
        }

    val updatableApps: List<AppCatalogItem>
        get() = apps.filter { app ->
            val installed = installedApps[app.packageName] ?: return@filter false
            VersionComparator.isNewer(app.versionName, installed.versionName)
        }

    val installedCatalogApps: List<AppCatalogItem>
        get() = apps.filter { it.packageName in installedApps }
}

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: StoreRepository,
    private val authService: FirebaseAuthService,
    private val firebaseService: FirebaseStoreService,
    private val preferences: UserPreferences,
    private val downloadManager: ApkDownloadManager,
    val installerHelper: PackageInstallerHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val settings: StateFlow<UserSettings> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    val downloads: StateFlow<Map<String, DownloadTask>> = downloadManager.downloads

    @OptIn(ExperimentalCoroutinesApi::class)
    val mySubmissions: StateFlow<List<UserSubmissionRecord>> = authService.observeCurrentUser()
        .flatMapLatest { user -> repository.observeMySubmissions(user?.uid) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var adminRepoUrls: List<String> = emptyList()

    private var reviewsJob: kotlinx.coroutines.Job? = null

    init {
        observeAuth()
        observeLocalData()
        observeFirebaseRealtime()
        observeInstallCallbacks()
        initialSync()
    }

    private fun observeLocalData() {
        viewModelScope.launch {
            combine(
                repository.observeCatalog(),
                repository.observeDownloadHistory()
            ) { apps, history -> apps to history }
                .collect { (apps, history) ->
                    _uiState.update {
                        it.copy(
                            apps = apps,
                            downloadHistory = history,
                            isLoading = if (apps.isNotEmpty()) false else it.isLoading
                        )
                    }
                }
        }
    }

    private fun observeFirebaseRealtime() {
        // Real-time /config listener (Maintenance, Forced Update, Announcements, Submissions toggle)
        viewModelScope.launch {
            repository.observeRemoteConfig().collect { config ->
                _uiState.update { it.copy(remoteConfig = config) }
                val remoteForce = config.forceUpdate
                if (remoteForce.enabled && remoteForce.minVersion.isNotBlank()) {
                    val currentClean = VersionComparator.normalize(BuildConfig.VERSION_NAME.substringBefore("-"))
                    if (VersionComparator.isNewer(remoteForce.minVersion, currentClean) && remoteForce.apkUrl.isNotBlank()) {
                        _uiState.update {
                            it.copy(
                                forcedStoreUpdate = StoreUpdateInfo(
                                    currentVersion = currentClean,
                                    latestVersion = VersionComparator.normalize(remoteForce.minVersion),
                                    releaseNotes = remoteForce.changelog.ifBlank { "Mandatory store update required by Fetch Store Admin." },
                                    apkDownloadUrl = remoteForce.apkUrl,
                                    apkSizeBytes = 0L,
                                    releasePageUrl = "https://github.com/${BuildConfig.SELF_GITHUB_REPO}/releases",
                                    isForced = true
                                )
                            )
                        }
                    }
                }
            }
        }

        // Real-time /apps listener (Admin-added developer apps sync instantaneously!)
        viewModelScope.launch {
            repository.observeFirebaseApps().collect { firebaseApps ->
                if (firebaseApps.isNotEmpty()) {
                    repository.upsertFirebaseApps(firebaseApps)
                }
            }
        }

        // Real-time /repositories listener (Admin-added catalog JSON repositories)
        viewModelScope.launch {
            repository.observeAdminRepositories().collect { repos ->
                adminRepoUrls = repos
                if (repos.isNotEmpty()) {
                    syncCatalog(isPullRefresh = false)
                }
            }
        }
    }

    private fun observeInstallCallbacks() {
        viewModelScope.launch {
            InstallResultReceiver.events.collect { event ->
                _events.send(UiEvent.ShowMessage(event.message))
                if (event.success) {
                    refreshInstalledPackages()
                }
            }
        }
    }

    private fun initialSync() {
        viewModelScope.launch {
            refreshInstalledPackages()
            syncCatalog(isPullRefresh = false)
            checkForForcedStoreUpdate(silent = true)
            if (preferences.settingsFlow.first().autoCheckUpdates) {
                checkInstalledAppUpdates(notifyUser = true)
            }
        }
    }

    fun syncCatalog(isPullRefresh: Boolean = true) {
        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isRefreshing = isPullRefresh,
                    isLoading = !isPullRefresh && it.apps.isEmpty(),
                    errorMessage = null
                )
            }
            val installed = repository.scanInstalledPackages()
            _uiState.update { it.copy(installedApps = installed) }

            val result = if (isPullRefresh) {
                repository.forceFullRefresh(adminRepoUrls)
            } else {
                repository.syncAllCatalogs(adminRepoUrls)
            }

            if (isPullRefresh) {
                val elapsed = System.currentTimeMillis() - startMs
                if (elapsed < 450L) delay(450L - elapsed)
            }

            result
                .onSuccess { count ->
                    _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
                    if (isPullRefresh) {
                        _events.send(UiEvent.ShowMessage("Refreshed • $count apps synced"))
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = if (it.apps.isEmpty()) err.message ?: "Unable to sync catalog" else null
                        )
                    }
                    if (isPullRefresh || _uiState.value.apps.isEmpty()) {
                        _events.send(UiEvent.ShowMessage("Refresh failed: ${err.message ?: "Check internet"}"))
                    }
                }
        }
    }

    fun refreshDownloadsTab() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingDownloads = true) }
            val installed = repository.scanInstalledPackages()
            _uiState.update { it.copy(installedApps = installed) }
            delay(380L)
            _uiState.update { it.copy(isRefreshingDownloads = false) }
            _events.send(UiEvent.ShowMessage("Downloads & storage refreshed"))
        }
    }

    fun dismissAnnouncement() {
        _uiState.update { it.copy(announcementDismissed = true) }
    }

    fun verifyRepoForSubmission(rawRepo: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingRepo = true, repoVerifyMessage = null) }
            repository.verifyGithubRepoForSubmission(rawRepo)
                .onSuccess { (_, summary) ->
                    _uiState.update { it.copy(isVerifyingRepo = false, repoVerifyMessage = summary) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isVerifyingRepo = false,
                            repoVerifyMessage = "Error: ${err.message ?: "Could not verify repo"}"
                        )
                    }
                }
        }
    }

    fun clearSubmissionVerifyState() {
        _uiState.update { it.copy(repoVerifyMessage = null, isVerifyingRepo = false) }
    }

    fun submitUserApp(request: AppSubmissionRequest) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingApp = true) }
            repository.submitUserAppToFirebase(request, _uiState.value.currentUser?.uid.orEmpty())
                .onSuccess {
                    _uiState.update { it.copy(isSubmittingApp = false, repoVerifyMessage = null) }
                    _events.send(UiEvent.SubmissionSuccess(request.appName))
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSubmittingApp = false) }
                    _events.send(UiEvent.ShowMessage("Submission failed: ${err.message ?: "Check internet"}"))
                }
        }
    }

    fun trackGithubRepo(repoInput: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(trackingRepoSlug = repoInput) }
            _events.send(UiEvent.ShowMessage("Checking latest APK for $repoInput..."))
            repository.trackCustomGithubRepo(repoInput)
                .onSuccess { name ->
                    _uiState.update { it.copy(trackingRepoSlug = null) }
                    _events.send(UiEvent.ShowMessage("Added $name to Fetch Store!"))
                }
                .onFailure { err ->
                    _uiState.update { it.copy(trackingRepoSlug = null) }
                    _events.send(UiEvent.ShowMessage("Could not add: ${err.message ?: "No APK release found"}"))
                }
        }
    }

    fun loadReleaseVariants(app: AppCatalogItem) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingVariants = true, variantOptions = emptyList()) }
            repository.fetchAllReleaseAssets(app)
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoadingVariants = false, variantOptions = list) }
                    if (list.isEmpty()) {
                        _events.send(UiEvent.ShowMessage("No APK variants found on GitHub Releases"))
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoadingVariants = false) }
                    _events.send(UiEvent.ShowMessage("Variant fetch failed: ${err.message}"))
                }
        }
    }

    fun clearVariantOptions() {
        _uiState.update { it.copy(variantOptions = emptyList(), isLoadingVariants = false) }
    }

    fun downloadSpecificVariant(app: AppCatalogItem, asset: ReleaseAssetOption) {
        clearVariantOptions()
        downloadManager.startDownload(
            appId = app.id,
            appName = app.name,
            packageName = app.packageName,
            versionName = app.versionName,
            url = asset.downloadUrl,
            onCompleted = { file ->
                installApkFile(file.absolutePath)
            }
        )
    }

    fun refreshInstalledPackages() {
        viewModelScope.launch {
            val installed = repository.scanInstalledPackages()
            _uiState.update { it.copy(installedApps = installed) }
        }
    }

    fun checkForForcedStoreUpdate(silent: Boolean = false) {
        viewModelScope.launch {
            repository.checkForForcedStoreUpdate()
                .onSuccess { updateInfo ->
                    _uiState.update { it.copy(forcedStoreUpdate = updateInfo) }
                    if (updateInfo != null) {
                        NotificationHelper.showStoreUpdateNotification(context, updateInfo.latestVersion)
                    } else if (!silent) {
                        _events.send(UiEvent.ShowMessage("Fetch Store v${BuildConfig.VERSION_NAME} is up to date"))
                    }
                }
                .onFailure { err ->
                    if (!silent) {
                        _events.send(UiEvent.ShowMessage("Update check failed: ${err.message ?: "Network error"}"))
                    }
                }
        }
    }

    fun downloadForcedStoreUpdate() {
        val update = _uiState.value.forcedStoreUpdate ?: return
        downloadManager.startDownload(
            appId = SELF_UPDATE_ID,
            appName = "Fetch Store",
            packageName = context.packageName,
            versionName = update.latestVersion,
            url = update.apkDownloadUrl,
            onCompleted = { file ->
                installApkFile(file.absolutePath)
            }
        )
    }

    fun cancelForcedStoreUpdateDownload() {
        downloadManager.cancelDownload(SELF_UPDATE_ID)
    }

    fun onAppOpened(app: AppCatalogItem) {
        viewModelScope.launch {
            repository.resolveLiveRelease(app, forceRefresh = false)
        }
    }

    fun refreshAppRelease(app: AppCatalogItem) {
        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            _uiState.update { it.copy(isRefreshingDetail = true) }
            val installed = repository.scanInstalledPackages()
            _uiState.update { it.copy(installedApps = installed) }
            val res = repository.resolveLiveRelease(app, forceRefresh = true)
            val elapsed = System.currentTimeMillis() - startMs
            if (elapsed < 400L) delay(400L - elapsed)
            _uiState.update { it.copy(isRefreshingDetail = false) }
            res
                .onSuccess { _events.send(UiEvent.ShowMessage("Synced latest release for ${app.name}")) }
                .onFailure { _events.send(UiEvent.ShowMessage("Could not refresh release: ${it.message}")) }
        }
    }

    fun checkInstalledAppUpdates(notifyUser: Boolean = false) {
        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            _uiState.update { it.copy(isCheckingUpdates = true) }
            val installed = repository.scanInstalledPackages()
            _uiState.update { it.copy(installedApps = installed) }
            val tracked = _uiState.value.apps.filter { it.packageName in installed }
            tracked.forEach { app ->
                repository.resolveLiveRelease(app, forceRefresh = !notifyUser)
            }
            val elapsed = System.currentTimeMillis() - startMs
            if (!notifyUser && elapsed < 450L) delay(450L - elapsed)
            _uiState.update { it.copy(isCheckingUpdates = false) }
            val updatesCount = _uiState.value.updatableApps.size
            if (notifyUser && updatesCount > 0) {
                NotificationHelper.showAppUpdatesNotification(context, updatesCount)
            } else if (!notifyUser) {
                _events.send(
                    UiEvent.ShowMessage(
                        if (updatesCount > 0) "$updatesCount update(s) ready" else "All ${tracked.size} tracked apps are up to date"
                    )
                )
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onCategorySelected(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onSortModeSelected(mode: SortMode) {
        _uiState.update { it.copy(sortMode = mode) }
    }

    fun toggleBookmark(app: AppCatalogItem) {
        viewModelScope.launch {
            repository.toggleBookmark(app.id, app.isBookmarked)
        }
    }

    fun onPrimaryAppAction(app: AppCatalogItem) {
        val installed = _uiState.value.installedApps[app.packageName]
        val hasUpdate = installed != null && VersionComparator.isNewer(app.versionName, installed.versionName)

        if (installed != null && !hasUpdate) {
            if (!installerHelper.launchApp(app.packageName)) {
                viewModelScope.launch {
                    _events.send(UiEvent.ShowMessage("Unable to launch ${app.name}"))
                }
            }
            return
        }

        startAppDownload(app)
    }

    fun startAppDownload(app: AppCatalogItem) {
        if (downloadManager.isDownloading(app.id)) return
        viewModelScope.launch {
            var apkUrl = app.resolvedApkUrl?.trim()?.takeIf { it.startsWith("http") }
            var version = app.versionName
            var usedLiveGithub = false

            if (apkUrl.isNullOrBlank() && !app.githubRepo.isNullOrBlank()) {
                _events.send(UiEvent.ShowMessage("Resolving latest APK for ${app.name}..."))
                val release = repository.resolveLiveRelease(app, forceRefresh = true).getOrNull()
                val liveUrl = release?.apkUrl?.trim()?.takeIf { it.startsWith("http") }
                if (!liveUrl.isNullOrBlank()) {
                    apkUrl = liveUrl
                    usedLiveGithub = true
                    if (!release.tagName.isBlank()) {
                        version = VersionComparator.normalize(release.tagName)
                    }
                }
            }

            if (apkUrl.isNullOrBlank()) {
                apkUrl = app.directApkUrl?.trim()?.takeIf { it.startsWith("http") }
            }

            if (apkUrl.isNullOrBlank()) {
                _events.send(UiEvent.ShowMessage("No compatible APK asset found for ${app.name}"))
                return@launch
            }

            downloadManager.startDownload(
                appId = app.id,
                appName = app.name,
                packageName = app.packageName,
                versionName = version,
                url = apkUrl,
                onCompleted = { file ->
                    installApkFile(file.absolutePath)
                },
                onFailed = { err ->
                    viewModelScope.launch {
                        if (!usedLiveGithub && !app.githubRepo.isNullOrBlank()) {
                            _events.send(UiEvent.ShowMessage("Retrying via live GitHub release..."))
                            val fallback = repository.resolveLiveRelease(app, forceRefresh = true).getOrNull()
                            val fallbackUrl = fallback?.apkUrl?.trim()?.takeIf { it.startsWith("http") && it != apkUrl }
                            if (!fallbackUrl.isNullOrBlank()) {
                                val ver = fallback.tagName.takeIf { it.isNotBlank() }?.let(VersionComparator::normalize) ?: version
                                downloadManager.startDownload(
                                    appId = app.id,
                                    appName = app.name,
                                    packageName = app.packageName,
                                    versionName = ver,
                                    url = fallbackUrl,
                                    onCompleted = { f -> installApkFile(f.absolutePath) },
                                    onFailed = { e2 ->
                                        viewModelScope.launch {
                                            _events.send(UiEvent.ShowMessage("Download failed: $e2"))
                                        }
                                    }
                                )
                                return@launch
                            }
                        }
                        _events.send(UiEvent.ShowMessage("Download failed: $err"))
                    }
                }
            )
        }
    }

    fun updateAllApps() {
        val targets = _uiState.value.updatableApps
        if (targets.isEmpty()) return
        targets.forEach { startAppDownload(it) }
    }

    fun cancelDownload(appId: String) {
        downloadManager.cancelDownload(appId)
        viewModelScope.launch { _events.send(UiEvent.ShowMessage("Download cancelled")) }
    }

    fun retryDownload(appId: String) {
        downloadManager.retryDownload(appId) { file ->
            installApkFile(file.absolutePath)
        }
    }

    fun installApkFile(filePath: String) {
        viewModelScope.launch {
            if (!installerHelper.canRequestPackageInstalls()) {
                _uiState.update { it.copy(pendingInstallApkPath = filePath) }
                _events.send(UiEvent.RequestInstallPermission)
                return@launch
            }
            val mode = settings.value.installerMode
            installerHelper.installApk(File(filePath), mode)
                .onFailure {
                    _events.send(UiEvent.ShowMessage("Install error: ${it.message}"))
                }
        }
    }

    fun resumePendingInstallIfPermitted() {
        val pending = _uiState.value.pendingInstallApkPath ?: return
        if (installerHelper.canRequestPackageInstalls()) {
            _uiState.update { it.copy(pendingInstallApkPath = null) }
            installApkFile(pending)
        }
    }

    fun inspectApkFile(filePath: String) {
        viewModelScope.launch {
            val report = withContext(Dispatchers.IO) {
                ApkInspector.inspect(context, File(filePath))
            }
            if (report != null) {
                _uiState.update { it.copy(inspectionReport = report) }
            } else {
                _events.send(UiEvent.ShowMessage("Could not inspect APK file"))
            }
        }
    }

    fun dismissInspection() {
        _uiState.update { it.copy(inspectionReport = null) }
    }

    fun shareApkFile(filePath: String) {
        installerHelper.shareApk(File(filePath)).onFailure {
            viewModelScope.launch {
                _events.send(UiEvent.ShowMessage("Unable to share APK: ${it.message}"))
            }
        }
    }

    fun deleteHistoryApk(entry: DownloadHistoryEntity) {
        viewModelScope.launch {
            downloadManager.deleteDownloadedApk(entry.filePath)
            repository.removeDownloadHistory(entry.appId)
            _events.send(UiEvent.ShowMessage("Removed ${entry.appName} APK"))
        }
    }

    fun deleteAllHistoryApks() {
        viewModelScope.launch {
            val entries = _uiState.value.downloadHistory
            entries.forEach { downloadManager.deleteDownloadedApk(it.filePath) }
            repository.clearAllDownloadHistory()
            downloadManager.clearFinished()
            _events.send(UiEvent.ShowMessage("Deleted all downloaded APKs"))
        }
    }

    fun cycleThemeMode() {
        viewModelScope.launch {
            val modes = ThemeMode.entries
            val next = modes[(modes.indexOf(settings.value.themeMode) + 1) % modes.size]
            preferences.setThemeMode(next)
        }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferences.setThemeMode(mode) }
    fun setOnboardingCompleted(completed: Boolean) = viewModelScope.launch { preferences.setOnboardingCompleted(completed) }
    fun markWhatsNewSeen() = viewModelScope.launch { preferences.setLastSeenVersionCode(BuildConfig.VERSION_CODE) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { preferences.setDynamicColor(enabled) }
    fun setCompactMode(enabled: Boolean) = viewModelScope.launch { preferences.setCompactMode(enabled) }
    fun setHapticFeedback(enabled: Boolean) = viewModelScope.launch { preferences.setHapticFeedback(enabled) }
    fun setSmoothAnimations(enabled: Boolean) = viewModelScope.launch { preferences.setSmoothAnimations(enabled) }
    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch { preferences.setAutoCheckUpdates(enabled) }
    fun setInstallerMode(mode: InstallerMode) = viewModelScope.launch { preferences.setInstallerMode(mode) }

    fun addCatalogUrl(url: String) {
        viewModelScope.launch {
            preferences.addCatalogUrl(url)
            syncCatalog(isPullRefresh = true)
            _events.send(UiEvent.ShowMessage("Catalog source added & synced"))
        }
    }

    fun removeCatalogUrl(url: String) {
        viewModelScope.launch {
            preferences.removeCatalogUrl(url)
            syncCatalog(isPullRefresh = true)
        }
    }

    fun saveGithubPat(token: String) {
        viewModelScope.launch {
            preferences.setGithubPat(token)
            _events.send(UiEvent.ShowMessage(if (token.isBlank()) "GitHub token cleared" else "GitHub token saved (5,000 req/hr)"))
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            repository.clearAllCache()
            downloadManager.clearFinished()
            _events.send(UiEvent.ShowMessage("Release cache cleared"))
        }
    }

    companion object {
        const val SELF_UPDATE_ID = "__fetch_store_self_update__"
    }

    private fun observeAuth() {
        viewModelScope.launch {
            authService.observeCurrentUser().collect { user ->
                _uiState.update {
                    it.copy(
                        currentUser = user,
                        showAuthLanding = if (user != null) false else it.showAuthLanding
                    )
                }
            }
        }
    }

    fun openAuthLanding() {
        _uiState.update { it.copy(showAuthLanding = true, authError = null) }
    }

    fun continueAsGuest() {
        _uiState.update { it.copy(guestSkippedAuth = true, showAuthLanding = false, authError = null) }
    }

    fun signInWithGoogleToken(idToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null) }
            authService.signInWithGoogleIdToken(idToken)
                .onSuccess { acc ->
                    _uiState.update { it.copy(isAuthBusy = false, showAuthLanding = false, guestSkippedAuth = false) }
                    _events.send(UiEvent.ShowMessage("Welcome, ${acc.name}!"))
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isAuthBusy = false, authError = err.message ?: "Google Sign-In failed") }
                }
        }
    }

    fun onGoogleSignInError(msg: String) {
        _uiState.update { it.copy(isAuthBusy = false, authError = msg) }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null) }
            authService.signInWithEmail(email, password)
                .onSuccess { acc ->
                    _uiState.update { it.copy(isAuthBusy = false, showAuthLanding = false, guestSkippedAuth = false) }
                    _events.send(UiEvent.ShowMessage("Welcome back, ${acc.name}!"))
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isAuthBusy = false, authError = err.message ?: "Login failed") }
                }
        }
    }

    fun registerWithEmail(name: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null) }
            authService.registerWithEmail(name, email, password)
                .onSuccess { acc ->
                    _uiState.update { it.copy(isAuthBusy = false, showAuthLanding = false, guestSkippedAuth = false) }
                    _events.send(UiEvent.ShowMessage("Account created! Welcome, ${acc.name}"))
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isAuthBusy = false, authError = err.message ?: "Registration failed") }
                }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            authService.sendPasswordReset(email)
                .onSuccess { _events.send(UiEvent.ShowMessage("Password reset link sent to $email")) }
                .onFailure { _events.send(UiEvent.ShowMessage("Reset failed: ${it.message}")) }
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            authService.updateDisplayName(newName)
                .onSuccess {
                    _uiState.update { st -> st.copy(currentUser = st.currentUser?.copy(name = newName.trim())) }
                    _events.send(UiEvent.ShowMessage("Display name updated"))
                }
                .onFailure { _events.send(UiEvent.ShowMessage("Update failed: ${it.message}")) }
        }
    }

    fun signOutUser() {
        authService.signOut()
        _uiState.update { it.copy(currentUser = null, guestSkippedAuth = true, showAuthLanding = false) }
        viewModelScope.launch { _events.send(UiEvent.ShowMessage("Signed out")) }
    }

    fun deleteUserAccount() {
        viewModelScope.launch {
            authService.deleteAccount()
                .onSuccess {
                    _uiState.update { it.copy(currentUser = null, guestSkippedAuth = true, showAuthLanding = false) }
                    _events.send(UiEvent.ShowMessage("Account deleted"))
                }
                .onFailure { _events.send(UiEvent.ShowMessage("Re-sign in required to delete account: ${it.message}")) }
        }
    }

    fun recordRecentlyViewed(appId: String) {
        _uiState.update { st ->
            val updated = (listOf(appId) + st.recentlyViewedIds.filterNot { it == appId }).take(10)
            st.copy(recentlyViewedIds = updated)
        }
    }

    fun addSearchHistory(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        _uiState.update { st ->
            val updated = (listOf(clean) + st.searchHistory.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
            st.copy(searchHistory = updated)
        }
    }

    fun clearSearchHistory() {
        _uiState.update { it.copy(searchHistory = emptyList()) }
    }

    fun observeReviewsForApp(appId: String) {
        reviewsJob?.cancel()
        _uiState.update { it.copy(activeAppReviews = emptyList()) }
        reviewsJob = viewModelScope.launch {
            firebaseService.observeAppReviews(appId).collect { list ->
                _uiState.update { it.copy(activeAppReviews = list) }
            }
        }
    }

    fun submitAppReview(appId: String, rating: Int, comment: String) {
        val user = _uiState.value.currentUser
        if (user == null) {
            openAuthLanding()
            return
        }
        viewModelScope.launch {
            val review = AppReview(
                uid = user.uid,
                authorName = user.name,
                authorPhoto = user.photoUrl,
                rating = rating,
                comment = comment
            )
            firebaseService.submitAppReview(appId, review)
                .onSuccess { _events.send(UiEvent.ShowMessage("Review published!")) }
                .onFailure { _events.send(UiEvent.ShowMessage("Review failed: ${it.message}")) }
        }
    }

    fun deleteMyReview(appId: String) {
        val uid = _uiState.value.currentUser?.uid ?: return
        viewModelScope.launch {
            firebaseService.deleteAppReview(appId, uid)
                .onSuccess { _events.send(UiEvent.ShowMessage("Review deleted")) }
        }
    }

    fun updateMySubmission(
        submissionId: String,
        request: AppSubmissionRequest,
        resetToPending: Boolean = true
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingApp = true) }
            repository.updateUserSubmission(submissionId, request, resetToPending)
                .onSuccess {
                    _uiState.update { it.copy(isSubmittingApp = false) }
                    _events.send(UiEvent.ShowMessage(if (resetToPending) "Updated & sent for review!" else "Submission updated!"))
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSubmittingApp = false) }
                    _events.send(UiEvent.ShowMessage("Update failed: ${err.message}"))
                }
        }
    }

    fun withdrawMySubmission(submissionId: String, appName: String) {
        viewModelScope.launch {
            repository.withdrawUserSubmission(submissionId)
                .onSuccess { _events.send(UiEvent.ShowMessage("Withdrew $appName request")) }
                .onFailure { err -> _events.send(UiEvent.ShowMessage("Withdraw failed: ${err.message}")) }
        }
    }

    fun loadDeveloperGithubRepos(owner: String?) {
        val clean = owner?.trim().orEmpty()
        if (clean.isBlank()) {
            _uiState.update { it.copy(developerGithubRepos = emptyList(), isLoadingDeveloperRepos = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDeveloperRepos = true, developerGithubRepos = emptyList()) }
            repository.fetchDeveloperGithubRepos(clean)
                .onSuccess { repos ->
                    _uiState.update { it.copy(developerGithubRepos = repos, isLoadingDeveloperRepos = false) }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingDeveloperRepos = false) }
                }
        }
    }
}
