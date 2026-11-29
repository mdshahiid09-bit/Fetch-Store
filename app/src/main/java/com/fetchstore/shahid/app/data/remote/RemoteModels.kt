package com.fetchstore.shahid.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CatalogPayload(
    val schemaVersion: Int = 1,
    val updatedAt: String = "",
    val minStoreVersion: String? = null,
    val apps: List<RemoteAppItem> = emptyList()
)

@Serializable
data class RemoteAppItem(
    val id: String,
    val name: String,
    val packageName: String,
    val developer: String,
    val category: String = "Utilities",
    val tagline: String = "",
    val description: String = "",
    val iconUrl: String = "",
    val screenshots: List<String> = emptyList(),
    val githubRepo: String? = null,
    val apkAssetMatch: String = ".apk",
    val directApkUrl: String? = null,
    val versionName: String = "1.0.0",
    val versionCode: Long = 1L,
    val changelog: String = "",
    val tags: List<String> = emptyList(),
    val featured: Boolean = false
)

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    val prerelease: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    @SerialName("download_count") val downloadCount: Long = 0L
)

@Serializable
data class GitHubContentDto(
    val name: String = "",
    val type: String = "",
    @SerialName("download_url") val downloadUrl: String? = null
)

@Serializable
data class GitHubRepoInfoDto(
    @SerialName("stargazers_count") val stargazersCount: Int = 0
)

@Serializable
data class GitHubOwnerRepoDto(
    val name: String = "",
    @SerialName("full_name") val fullName: String = "",
    val description: String? = null,
    @SerialName("stargazers_count") val stargazersCount: Int = 0,
    val fork: Boolean = false,
    val archived: Boolean = false,
    val language: String? = null
)
