package com.fetchstore.shahid.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_apps")
data class CachedAppEntity(
    @PrimaryKey val id: String,
    val name: String,
    val packageName: String,
    val developer: String,
    val category: String,
    val tagline: String,
    val description: String,
    val iconUrl: String,
    val screenshotsJoined: String,
    val githubRepo: String?,
    val apkAssetMatch: String,
    val directApkUrl: String?,
    val versionName: String,
    val versionCode: Long,
    val changelog: String,
    val tagsJoined: String,
    val featured: Boolean,
    val sourceCatalogUrl: String,
    val syncedAt: Long
)

@Entity(tableName = "cached_releases")
data class CachedReleaseEntity(
    @PrimaryKey val repoKey: String,
    val tagName: String,
    val changelog: String,
    val apkUrl: String,
    val assetName: String,
    val apkSizeBytes: Long,
    val publishedAt: String?,
    val screenshotsJoined: String = "",
    val starsCount: Int = 0,
    val downloadCount: Long = 0L,
    val fetchedAt: Long
)

@Entity(tableName = "download_history")
data class DownloadHistoryEntity(
    @PrimaryKey val appId: String,
    val appName: String,
    val packageName: String,
    val versionName: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val downloadedAt: Long
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val appId: String,
    val savedAt: Long = System.currentTimeMillis()
)
