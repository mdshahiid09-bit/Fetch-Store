package com.fetchstore.shahid.app.data.repository

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.fetchstore.shahid.app.BuildConfig
import com.fetchstore.shahid.app.core.Constants
import com.fetchstore.shahid.app.data.local.BookmarkEntity
import com.fetchstore.shahid.app.data.local.CachedAppEntity
import com.fetchstore.shahid.app.data.local.CachedReleaseEntity
import com.fetchstore.shahid.app.data.local.CatalogDao
import com.fetchstore.shahid.app.data.local.DownloadHistoryEntity
import com.fetchstore.shahid.app.data.local.UserPreferences
import com.fetchstore.shahid.app.data.remote.CatalogApi
import com.fetchstore.shahid.app.data.remote.FirebaseStoreService
import com.fetchstore.shahid.app.data.remote.GitHubApi
import com.fetchstore.shahid.app.data.remote.RemoteAppItem
import com.fetchstore.shahid.app.domain.AbiMatcher
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.DeveloperGithubRepo
import com.fetchstore.shahid.app.domain.AppSubmissionRequest
import com.fetchstore.shahid.app.domain.InstalledAppInfo
import com.fetchstore.shahid.app.domain.ReleaseAssetOption
import com.fetchstore.shahid.app.domain.StoreRemoteConfig
import com.fetchstore.shahid.app.domain.StoreUpdateInfo
import com.fetchstore.shahid.app.domain.UserSubmissionRecord
import com.fetchstore.shahid.app.domain.VersionComparator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StoreRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val catalogApi: CatalogApi,
    private val gitHubApi: GitHubApi,
    private val firebaseService: FirebaseStoreService,
    private val dao: CatalogDao,
    private val preferences: UserPreferences
) {

    fun observeRemoteConfig(): Flow<StoreRemoteConfig> = firebaseService.observeRemoteConfig()

    fun observeFirebaseApps(): Flow<List<RemoteAppItem>> = firebaseService.observeFirebaseApps()

    fun observeAdminRepositories(): Flow<List<String>> = firebaseService.observeAdminRepositories()

    suspend fun upsertFirebaseApps(items: List<RemoteAppItem>) = withContext(Dispatchers.IO) {
        dao.deleteAppsBySource("firebase_rtdb")
        if (items.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        val entities = items.map { item ->
            CachedAppEntity(
                id = item.id,
                name = item.name,
                packageName = item.packageName,
                developer = item.developer,
                category = item.category,
                tagline = item.tagline,
                description = item.description,
                iconUrl = item.iconUrl,
                screenshotsJoined = item.screenshots.joinToString("|"),
                githubRepo = item.githubRepo,
                apkAssetMatch = item.apkAssetMatch,
                directApkUrl = item.directApkUrl,
                versionName = item.versionName,
                versionCode = item.versionCode,
                changelog = item.changelog,
                tagsJoined = item.tags.joinToString(","),
                featured = item.featured,
                sourceCatalogUrl = "firebase_rtdb",
                syncedAt = now
            )
        }
        dao.upsertApps(entities)
    }

    fun observeCatalog(): Flow<List<AppCatalogItem>> {
        return combine(
            dao.observeApps(),
            dao.observeReleases(),
            dao.observeBookmarkIds()
        ) { apps, releases, bookmarks ->
            val releaseMap = releases.associateBy { it.repoKey.lowercase() }
            val bookmarkSet = bookmarks.toSet()

            apps.map { entity ->
                val rel = entity.githubRepo?.let { releaseMap[it.lowercase()] }
                val liveShots = rel?.screenshotsJoined?.split("|")?.filter { it.isNotBlank() }.orEmpty()
                val catalogShots = entity.screenshotsJoined.split("|").filter { it.isNotBlank() }
                val finalShots = if (liveShots.isNotEmpty()) liveShots else catalogShots

                AppCatalogItem(
                    id = entity.id,
                    name = entity.name,
                    packageName = entity.packageName,
                    developer = entity.developer,
                    category = entity.category,
                    tagline = entity.tagline,
                    description = entity.description,
                    iconUrl = entity.iconUrl,
                    screenshots = finalShots,
                    githubRepo = entity.githubRepo,
                    apkAssetMatch = entity.apkAssetMatch,
                    directApkUrl = entity.directApkUrl,
                    versionName = rel?.tagName?.let(VersionComparator::normalize)?.ifBlank { entity.versionName }
                        ?: entity.versionName,
                    versionCode = entity.versionCode,
                    changelog = rel?.changelog?.takeIf { it.isNotBlank() } ?: entity.changelog,
                    tags = entity.tagsJoined.split(",").filter { it.isNotBlank() },
                    featured = entity.featured,
                    apkSizeBytes = rel?.apkSizeBytes ?: 0L,
                    starsCount = rel?.starsCount ?: 0,
                    downloadCount = rel?.downloadCount ?: 0L,
                    publishedAt = rel?.publishedAt,
                    resolvedApkUrl = rel?.apkUrl?.takeIf { it.isNotBlank() } ?: entity.directApkUrl,
                    resolvedAssetName = rel?.assetName,
                    isBookmarked = entity.id in bookmarkSet,
                    isCustomTracked = entity.sourceCatalogUrl == "custom_github"
                )
            }
        }
    }

    fun observeDownloadHistory(): Flow<List<DownloadHistoryEntity>> = dao.observeDownloadHistory()

    suspend fun forceFullRefresh(extraAdminRepos: List<String> = emptyList()): Result<Int> = withContext(Dispatchers.IO) {
        val liveRepos = firebaseService.fetchAdminRepositoriesOnce()
        val catalogResult = syncAllCatalogs((extraAdminRepos + liveRepos).distinct())
        val liveApps = firebaseService.fetchFirebaseAppsOnce()
        if (liveApps.isNotEmpty()) {
            upsertFirebaseApps(liveApps)
        }
        val total = (catalogResult.getOrDefault(0) + liveApps.size).coerceAtLeast(liveApps.size)
        if (catalogResult.isSuccess || liveApps.isNotEmpty()) Result.success(total) else catalogResult
    }

    suspend fun syncAllCatalogs(extraAdminRepos: List<String> = emptyList()): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val localUrls = preferences.settingsFlow.first().catalogUrls.ifEmpty {
                listOf(Constants.DEFAULT_CATALOG_URL)
            }
            val allUrls = (localUrls + extraAdminRepos).distinct()
            val now = System.currentTimeMillis()
            val merged = LinkedHashMap<String, CachedAppEntity>()
            var anySuccess = false
            var lastError: Throwable? = null

            for (url in allUrls) {
                runCatching {
                    val freshUrl = if (url.contains("?")) "$url&t=$now" else "$url?t=$now"
                    val payload = catalogApi.fetchCatalog(freshUrl)
                    anySuccess = true
                    payload.apps.forEach { item ->
                        merged[item.id] = CachedAppEntity(
                            id = item.id,
                            name = item.name,
                            packageName = item.packageName,
                            developer = item.developer,
                            category = item.category,
                            tagline = item.tagline,
                            description = item.description,
                            iconUrl = item.iconUrl,
                            screenshotsJoined = item.screenshots.joinToString("|"),
                            githubRepo = item.githubRepo,
                            apkAssetMatch = item.apkAssetMatch,
                            directApkUrl = item.directApkUrl,
                            versionName = item.versionName,
                            versionCode = item.versionCode,
                            changelog = item.changelog,
                            tagsJoined = item.tags.joinToString(","),
                            featured = item.featured,
                            sourceCatalogUrl = url,
                            syncedAt = now
                        )
                    }
                }.onFailure { lastError = it }
            }

            if (!anySuccess && lastError != null) {
                throw lastError!!
            }

            if (merged.isNotEmpty()) {
                val liveFirebaseIds = dao.observeApps().first()
                    .filter { it.sourceCatalogUrl == "firebase_rtdb" }
                    .map { it.id }
                    .toSet()
                val toInsert = merged.values.filter { it.id !in liveFirebaseIds }
                if (toInsert.isNotEmpty()) {
                    dao.upsertApps(toInsert)
                }
            }
            merged.size
        }
    }

    /**
     * Verifies a GitHub repo exists and has a downloadable .apk release before user submits it.
     */
    suspend fun verifyGithubRepoForSubmission(rawInput: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val slug = normalizeRepoSlug(rawInput)
            val parts = slug.split("/")
            val pat = preferences.settingsFlow.first().githubPat
            val auth = pat.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val release = gitHubApi.getLatestRelease(parts[0], parts[1], auth)
            val bestApk = AbiMatcher.pickBestApkAsset(release.assets, ".apk")
                ?: throw IllegalStateException("No .apk asset found in latest release of $slug")
            val version = VersionComparator.normalize(release.tagName.ifBlank { release.name ?: "1.0.0" })
            slug to "Verified v$version (${bestApk.name})"
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeMySubmissions(uid: String? = null): Flow<List<UserSubmissionRecord>> {
        val localFlow = preferences.mySubmissionIdsFlow.flatMapLatest { ids ->
            firebaseService.observeUserSubmissions(ids)
        }
        val uidFlow = firebaseService.observeUserSubmissionsByUid(uid.orEmpty())
        return combine(localFlow, uidFlow) { localList, uidList ->
            val merged = LinkedHashMap<String, UserSubmissionRecord>()
            localList.forEach { merged[it.id] = it }
            uidList.forEach { merged[it.id] = it }
            merged.values.sortedByDescending { it.submittedAt }
        }
    }

    suspend fun submitUserAppToFirebase(
        request: AppSubmissionRequest,
        submittedByUid: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanSlug = runCatching { normalizeRepoSlug(request.githubRepo) }.getOrElse { request.githubRepo.trim() }
        firebaseService.submitUserApp(request.copy(githubRepo = cleanSlug), submittedByUid).onSuccess { pushId ->
            preferences.addMySubmissionId(pushId)
        }
    }

    suspend fun updateUserSubmission(
        submissionId: String,
        request: AppSubmissionRequest,
        resetToPending: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanSlug = runCatching { normalizeRepoSlug(request.githubRepo) }.getOrElse { request.githubRepo.trim() }
        firebaseService.updateUserSubmission(submissionId, request.copy(githubRepo = cleanSlug), resetToPending)
    }

    suspend fun withdrawUserSubmission(submissionId: String): Result<Unit> = withContext(Dispatchers.IO) {
        firebaseService.withdrawSubmission(submissionId)
    }

    private fun normalizeRepoSlug(rawInput: String): String {
        val cleaned = rawInput.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .trim('/')
            .split("/")
        require(cleaned.size >= 2) { "Use format owner/repo (e.g. localsend/localsend)" }
        return "${cleaned[0]}/${cleaned[1]}"
    }

    private suspend fun discoverGithubScreenshots(
        owner: String,
        repo: String,
        auth: String?
    ): List<String> {
        val candidatePaths = listOf(
            "fastlane/metadata/android/en-US/images/phoneScreenshots",
            "metadata/en-US/images/phoneScreenshots",
            "screenshots",
            "assets/screenshots"
        )
        val imageExts = listOf(".png", ".jpg", ".jpeg", ".webp")
        for (path in candidatePaths) {
            val items = runCatching {
                gitHubApi.getRepoContents(owner, repo, path, auth)
            }.getOrNull().orEmpty()
            val urls = items
                .filter { item ->
                    item.type == "file" &&
                        !item.downloadUrl.isNullOrBlank() &&
                        imageExts.any { item.name.lowercase().endsWith(it) }
                }
                .mapNotNull { it.downloadUrl }
                .take(8)
            if (urls.isNotEmpty()) return urls
        }
        return emptyList()
    }

    private suspend fun discoverGithubAppIcon(
        owner: String,
        repo: String,
        auth: String?
    ): String {
        val candidateDirs = listOf(
            "fastlane/metadata/android/en-US/images" to listOf("icon.png", "icon.webp", "icon.jpg"),
            "metadata/en-US/images" to listOf("icon.png", "icon.webp", "icon.jpg"),
            "app/src/main" to listOf("ic_launcher-playstore.png", "ic_launcher-web.png"),
            "app/src/main/res/mipmap-xxxhdpi" to listOf("ic_launcher.png", "ic_launcher_round.png", "ic_launcher.webp"),
            "app/src/main/res/mipmap-xxhdpi" to listOf("ic_launcher.png", "ic_launcher_round.png", "ic_launcher.webp")
        )
        for ((dir, names) in candidateDirs) {
            val items = runCatching { gitHubApi.getRepoContents(owner, repo, dir, auth) }.getOrNull().orEmpty()
            val match = items.firstOrNull { item ->
                item.type == "file" &&
                    !item.downloadUrl.isNullOrBlank() &&
                    names.any { target -> item.name.equals(target, ignoreCase = true) }
            }
            if (match?.downloadUrl != null) return match.downloadUrl
        }
        return "https://github.com/$owner.png?size=256"
    }

    suspend fun trackCustomGithubRepo(rawInput: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val slug = normalizeRepoSlug(rawInput)
            val parts = slug.split("/")
            val owner = parts[0]
            val repoName = parts[1]

            val pat = preferences.settingsFlow.first().githubPat
            val auth = pat.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val release = try {
                gitHubApi.getLatestRelease(owner, repoName, auth)
            } catch (e: retrofit2.HttpException) {
                if (e.code() == 404) {
                    throw IllegalStateException("No published APK release found in $slug")
                } else {
                    throw e
                }
            }
            val bestAsset = AbiMatcher.pickBestApkAsset(release.assets, ".apk")
                ?: throw IllegalStateException("No .apk asset found in latest release of $slug")
            val shots = discoverGithubScreenshots(owner, repoName, auth)
            val realIcon = discoverGithubAppIcon(owner, repoName, auth)

            val now = System.currentTimeMillis()
            val version = VersionComparator.normalize(release.tagName.ifBlank { release.name ?: "1.0.0" })
            val appEntity = CachedAppEntity(
                id = "gh_${owner.lowercase()}_${repoName.lowercase()}",
                name = repoName.replace('-', ' ').replace('_', ' '),
                packageName = "github.${owner.lowercase()}.${repoName.lowercase()}",
                developer = owner,
                category = "Tracked",
                tagline = "Tracked directly from github.com/$slug",
                description = release.body?.take(500).orEmpty().ifBlank { "Open-source app tracked from GitHub repository $slug." },
                iconUrl = realIcon,
                screenshotsJoined = shots.joinToString("|"),
                githubRepo = slug,
                apkAssetMatch = ".apk",
                directApkUrl = bestAsset.browserDownloadUrl,
                versionName = version,
                versionCode = 1L,
                changelog = release.body.orEmpty(),
                tagsJoined = "github,tracked",
                featured = false,
                sourceCatalogUrl = "custom_github",
                syncedAt = now
            )

            val stars = runCatching { gitHubApi.getRepoInfo(owner, repoName, auth).stargazersCount }.getOrDefault(0)
            val apkDownloads = release.assets
                .filter { it.name.lowercase().endsWith(".apk") }
                .sumOf { it.downloadCount }

            val releaseEntity = CachedReleaseEntity(
                repoKey = slug,
                tagName = version,
                changelog = release.body.orEmpty(),
                apkUrl = bestAsset.browserDownloadUrl,
                assetName = bestAsset.name,
                apkSizeBytes = bestAsset.size,
                publishedAt = release.publishedAt,
                screenshotsJoined = shots.joinToString("|"),
                starsCount = stars,
                downloadCount = apkDownloads,
                fetchedAt = now
            )

            dao.upsertApps(listOf(appEntity))
            dao.upsertRelease(releaseEntity)
            appEntity.name
        }
    }

    suspend fun resolveLiveRelease(
        app: AppCatalogItem,
        forceRefresh: Boolean = false
    ): Result<CachedReleaseEntity?> = withContext(Dispatchers.IO) {
        val repo = app.githubRepo?.trim().orEmpty()
        if (repo.isBlank() || !repo.contains("/")) {
            return@withContext Result.success(null)
        }

        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val cached = dao.getRelease(repo)
            if (cached != null && (now - cached.fetchedAt) < Constants.RELEASE_CACHE_TTL_MS) {
                return@withContext Result.success(cached)
            }
        }

        runCatching {
            val parts = repo.split("/")
            val owner = parts[0]
            val repoName = parts[1]
            val pat = preferences.settingsFlow.first().githubPat
            val auth = pat.takeIf { it.isNotBlank() }?.let { "Bearer $it" }

            val release = gitHubApi.getLatestRelease(owner, repoName, auth)
            val bestAsset = AbiMatcher.pickBestApkAsset(release.assets, app.apkAssetMatch)
            val shots = discoverGithubScreenshots(owner, repoName, auth)
            val stars = runCatching { gitHubApi.getRepoInfo(owner, repoName, auth).stargazersCount }.getOrDefault(0)
            val apkDownloads = release.assets
                .filter { it.name.lowercase().endsWith(".apk") }
                .sumOf { it.downloadCount }

            val entity = CachedReleaseEntity(
                repoKey = repo,
                tagName = release.tagName.ifBlank { release.name ?: app.versionName },
                changelog = release.body.orEmpty(),
                apkUrl = bestAsset?.browserDownloadUrl ?: app.directApkUrl.orEmpty(),
                assetName = bestAsset?.name.orEmpty(),
                apkSizeBytes = bestAsset?.size ?: 0L,
                publishedAt = release.publishedAt,
                screenshotsJoined = shots.joinToString("|"),
                starsCount = stars,
                downloadCount = apkDownloads,
                fetchedAt = now
            )
            dao.upsertRelease(entity)
            entity
        }
    }

    suspend fun fetchAllReleaseAssets(app: AppCatalogItem): Result<List<ReleaseAssetOption>> = withContext(Dispatchers.IO) {
        runCatching {
            val repo = app.githubRepo?.trim().orEmpty()
            val parts = repo.split("/")
            if (parts.size != 2) return@runCatching emptyList()

            val pat = preferences.settingsFlow.first().githubPat
            val auth = pat.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val release = gitHubApi.getLatestRelease(parts[0], parts[1], auth)
            val best = AbiMatcher.pickBestApkAsset(release.assets, app.apkAssetMatch)
            release.assets
                .filter { it.name.lowercase().endsWith(".apk") }
                .map { asset ->
                    ReleaseAssetOption(
                        name = asset.name,
                        sizeBytes = asset.size,
                        downloadUrl = asset.browserDownloadUrl,
                        isRecommended = asset.name == best?.name
                    )
                }
        }
    }

    suspend fun checkForForcedStoreUpdate(): Result<StoreUpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val parts = Constants.SELF_GITHUB_REPO.split("/")
            if (parts.size != 2) return@runCatching null

            val pat = preferences.settingsFlow.first().githubPat
            val auth = pat.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val release = gitHubApi.getLatestRelease(parts[0], parts[1], auth)
            if (release.prerelease) return@runCatching null
            val latestClean = VersionComparator.normalize(release.tagName.ifBlank { release.name.orEmpty() })

            val runtimeVersion = runCatching {
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        context.packageName,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0)
                }
                pkgInfo.versionName
            }.getOrNull() ?: BuildConfig.VERSION_NAME

            val currentClean = VersionComparator.normalize(runtimeVersion.substringBefore("-"))

            if (latestClean.isBlank() || !VersionComparator.isNewer(latestClean, currentClean)) {
                return@runCatching null
            }

            val bestApk = AbiMatcher.pickBestApkAsset(release.assets, ".apk")
                ?: return@runCatching null

            StoreUpdateInfo(
                currentVersion = currentClean,
                latestVersion = latestClean,
                releaseNotes = release.body?.takeIf { it.isNotBlank() }
                    ?: "New Fetch Store update v$latestClean is ready with improvements and fixes.",
                apkDownloadUrl = bestApk.browserDownloadUrl,
                apkSizeBytes = bestApk.size,
                releasePageUrl = release.htmlUrl,
                isForced = true
            )
        }
    }

    suspend fun scanInstalledPackages(): Map<String, InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(0)
        }

        packages.associate { pkg ->
            val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkg.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkg.versionCode.toLong()
            }
            pkg.packageName to InstalledAppInfo(
                packageName = pkg.packageName,
                versionName = pkg.versionName.orEmpty(),
                versionCode = vCode
            )
        }
    }

    suspend fun toggleBookmark(appId: String, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            dao.removeBookmark(appId)
        } else {
            dao.insertBookmark(BookmarkEntity(appId = appId))
        }
    }

    suspend fun recordDownload(
        appId: String,
        appName: String,
        packageName: String,
        versionName: String,
        filePath: String,
        fileSizeBytes: Long
    ) {
        dao.upsertDownloadHistory(
            DownloadHistoryEntity(
                appId = appId,
                appName = appName,
                packageName = packageName,
                versionName = versionName,
                filePath = filePath,
                fileSizeBytes = fileSizeBytes,
                downloadedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeDownloadHistory(appId: String) {
        dao.deleteDownloadHistory(appId)
    }

    suspend fun clearAllDownloadHistory() {
        dao.clearAllDownloadHistory()
    }

    suspend fun clearAllCache() = withContext(Dispatchers.IO) {
        dao.clearReleases()
    }

    suspend fun fetchDeveloperGithubRepos(owner: String): Result<List<DeveloperGithubRepo>> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = owner.trim()
            if (clean.isBlank()) return@runCatching emptyList()
            val pat = preferences.settingsFlow.first().githubPat
            val auth = pat.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val androidLangs = setOf("kotlin", "java", "dart", "c++", "c", "c#", "flutter")
            val excludedNames = listOf(".github", ".github.io", "website", "docs", "server", "backend", "bot", "wiki", "-lib", "library", "sdk", "template", "sample")
            gitHubApi.getOwnerRepos(clean, sort = "updated", perPage = 30, authHeader = auth)
                .filter { dto ->
                    val nameLower = dto.name.lowercase()
                    val langLower = dto.language?.lowercase().orEmpty()
                    val descLower = dto.description?.lowercase().orEmpty()
                    !dto.fork &&
                        !dto.archived &&
                        dto.fullName.isNotBlank() &&
                        excludedNames.none { nameLower.contains(it) } &&
                        ("library" !in descLower && (langLower in androidLangs || "android" in descLower || "apk" in descLower))
                }
                .sortedByDescending { it.stargazersCount }
                .map { dto ->
                    DeveloperGithubRepo(
                        name = dto.name.replace('-', ' ').replace('_', ' '),
                        fullName = dto.fullName,
                        description = dto.description?.trim().orEmpty().ifBlank { "Open-source project by $clean" },
                        stars = dto.stargazersCount,
                        language = dto.language.orEmpty()
                    )
                }
        }
    }
}
