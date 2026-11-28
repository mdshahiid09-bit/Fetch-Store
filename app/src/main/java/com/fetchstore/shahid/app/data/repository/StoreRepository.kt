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
import com.fetchstore.shahid.app.data.remote.GitHubApi
import com.fetchstore.shahid.app.domain.AbiMatcher
import com.fetchstore.shahid.app.domain.AppCatalogItem
import com.fetchstore.shahid.app.domain.InstalledAppInfo
import com.fetchstore.shahid.app.domain.StoreUpdateInfo
import com.fetchstore.shahid.app.domain.VersionComparator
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
    private val dao: CatalogDao,
    private val preferences: UserPreferences
) {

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
                AppCatalogItem(
                    id = entity.id,
                    name = entity.name,
                    packageName = entity.packageName,
                    developer = entity.developer,
                    category = entity.category,
                    tagline = entity.tagline,
                    description = entity.description,
                    iconUrl = entity.iconUrl,
                    screenshots = entity.screenshotsJoined.split("|").filter { it.isNotBlank() },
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
                    publishedAt = rel?.publishedAt,
                    resolvedApkUrl = rel?.apkUrl?.takeIf { it.isNotBlank() } ?: entity.directApkUrl,
                    resolvedAssetName = rel?.assetName,
                    isBookmarked = entity.id in bookmarkSet
                )
            }
        }
    }

    fun observeDownloadHistory(): Flow<List<DownloadHistoryEntity>> = dao.observeDownloadHistory()

    suspend fun syncAllCatalogs(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val urls = preferences.settingsFlow.first().catalogUrls.ifEmpty {
                listOf(Constants.DEFAULT_CATALOG_URL)
            }
            val now = System.currentTimeMillis()
            val merged = LinkedHashMap<String, CachedAppEntity>()
            var anySuccess = false
            var lastError: Throwable? = null

            for (url in urls) {
                runCatching {
                    val payload = catalogApi.fetchCatalog(url)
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
                dao.upsertApps(merged.values.toList())
            }
            merged.size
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
            val entity = CachedReleaseEntity(
                repoKey = repo,
                tagName = release.tagName.ifBlank { release.name ?: app.versionName },
                changelog = release.body.orEmpty(),
                apkUrl = bestAsset?.browserDownloadUrl ?: app.directApkUrl.orEmpty(),
                assetName = bestAsset?.name.orEmpty(),
                apkSizeBytes = bestAsset?.size ?: 0L,
                publishedAt = release.publishedAt,
                fetchedAt = now
            )
            dao.upsertRelease(entity)
            entity
        }
    }

    /**
     * Checks mdshahiid09-bit/Fetch-Store GitHub Releases for a newer store version.
     * When a newer release exists with an APK asset, returns StoreUpdateInfo(isForced = true)
     * so the Forced Update Gate triggers immediately in-app.
     */
    suspend fun checkForForcedStoreUpdate(): Result<StoreUpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val parts = Constants.SELF_GITHUB_REPO.split("/")
            if (parts.size != 2) return@runCatching null

            val pat = preferences.settingsFlow.first().githubPat
            val auth = pat.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val release = gitHubApi.getLatestRelease(parts[0], parts[1], auth)
            val latestClean = VersionComparator.normalize(release.tagName.ifBlank { release.name.orEmpty() })
            val currentClean = VersionComparator.normalize(BuildConfig.VERSION_NAME.substringBefore("-"))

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

    suspend fun clearAllCache() = withContext(Dispatchers.IO) {
        dao.clearReleases()
    }
}
