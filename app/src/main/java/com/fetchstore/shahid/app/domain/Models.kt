package com.fetchstore.shahid.app.domain

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    DUSK("Dusk"),
    AMOLED("AMOLED")
}

enum class SortMode(val label: String) {
    FEATURED("Featured"),
    NAME_ASC("Name A-Z"),
    CATEGORY("Category"),
    INSTALLED("Installed First")
}

enum class InstallerMode(val label: String, val subtitle: String) {
    PACKAGE_INSTALLER("Android Installer", "Standard PackageInstaller session API"),
    FILE_PROVIDER("System Intent", "Open APK via FileProvider prompt"),
    SHIZUKU("Shizuku (Ready)", "Silent installs when Shizuku is granted")
}

data class ReleaseAssetOption(
    val name: String,
    val sizeBytes: Long,
    val downloadUrl: String,
    val isRecommended: Boolean = false
)

data class AppCatalogItem(
    val id: String,
    val name: String,
    val packageName: String,
    val developer: String,
    val category: String,
    val tagline: String,
    val description: String,
    val iconUrl: String,
    val screenshots: List<String>,
    val githubRepo: String?,
    val apkAssetMatch: String,
    val directApkUrl: String?,
    val versionName: String,
    val versionCode: Long,
    val changelog: String,
    val tags: List<String>,
    val featured: Boolean = false,
    val apkSizeBytes: Long = 0L,
    val publishedAt: String? = null,
    val resolvedApkUrl: String? = null,
    val resolvedAssetName: String? = null,
    val isBookmarked: Boolean = false,
    val isCustomTracked: Boolean = false
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class DownloadTask(
    val appId: String,
    val appName: String,
    val packageName: String,
    val versionName: String,
    val downloadUrl: String,
    val filePath: String? = null,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val errorMessage: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val progressPercent: Int
        get() = if (totalBytes > 0L) {
            ((bytesDownloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
        } else {
            0
        }
}

data class InstalledAppInfo(
    val packageName: String,
    val versionName: String,
    val versionCode: Long
)

data class StoreUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val releasePageUrl: String,
    val isForced: Boolean = true
)

data class ApkInspectionReport(
    val fileName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val fileSizeBytes: Long,
    val permissions: List<String>,
    val sha256Signature: String
)

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val compactMode: Boolean = false,
    val hapticFeedback: Boolean = true,
    val smoothAnimations: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val installerMode: InstallerMode = InstallerMode.PACKAGE_INSTALLER,
    val catalogUrls: List<String> = emptyList(),
    val githubPat: String = ""
)
