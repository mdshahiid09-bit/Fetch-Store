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
    FILE_PROVIDER("System Installer", "Recommended • Works on all Android devices"),
    PACKAGE_INSTALLER("Session API", "Android PackageInstaller session API"),
    SHIZUKU("Shizuku (Ready)", "Silent installs when Shizuku is granted")
}

data class ReleaseAssetOption(
    val name: String,
    val sizeBytes: Long,
    val downloadUrl: String,
    val isRecommended: Boolean = false
)

data class MaintenanceConfig(
    val enabled: Boolean = false,
    val title: String = "Under Maintenance",
    val message: String = "Fetch Store is currently undergoing scheduled maintenance. Please check back soon.",
    val eta: String = ""
)

data class AnnouncementConfig(
    val enabled: Boolean = false,
    val title: String = "",
    val message: String = "",
    val actionUrl: String = ""
)

data class RemoteForceUpdateConfig(
    val enabled: Boolean = false,
    val minVersion: String = "",
    val apkUrl: String = "",
    val changelog: String = ""
)

data class StoreRemoteConfig(
    val maintenance: MaintenanceConfig = MaintenanceConfig(),
    val announcement: AnnouncementConfig = AnnouncementConfig(),
    val forceUpdate: RemoteForceUpdateConfig = RemoteForceUpdateConfig(),
    val allowSubmissions: Boolean = true
)

data class AppSubmissionRequest(
    val appName: String,
    val packageName: String,
    val developer: String,
    val githubRepo: String,
    val category: String,
    val tagline: String,
    val description: String,
    val iconUrl: String,
    val screenshots: List<String>,
    val apkAssetMatch: String = ".apk",
    val contactEmail: String = ""
)

data class UserSubmissionRecord(
    val id: String,
    val appName: String,
    val packageName: String,
    val githubRepo: String,
    val category: String,
    val status: String = "pending",
    val adminReason: String = "",
    val submittedAt: Long = 0L,
    val developer: String = "",
    val tagline: String = "",
    val description: String = "",
    val iconUrl: String = "",
    val screenshots: List<String> = emptyList(),
    val apkAssetMatch: String = ".apk",
    val contactEmail: String = "",
    val submittedByUid: String = "",
    val reviewedAt: Long = 0L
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
    val starsCount: Int = 0,
    val downloadCount: Long = 0L,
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
    val installerMode: InstallerMode = InstallerMode.FILE_PROVIDER,
    val catalogUrls: List<String> = emptyList(),
    val githubPat: String = "",
    val onboardingCompleted: Boolean = false,
    val lastSeenVersionCode: Int = 0
)

data class UserAccount(
    val uid: String,
    val name: String,
    val email: String,
    val photoUrl: String = "",
    val isEmailVerified: Boolean = false,
    val joinedAt: Long = 0L
)

data class AppReview(
    val uid: String,
    val authorName: String,
    val authorPhoto: String = "",
    val rating: Int,
    val comment: String,
    val createdAt: Long = 0L
)

data class DeveloperGithubRepo(
    val name: String,
    val fullName: String,
    val description: String,
    val stars: Int,
    val language: String
)
