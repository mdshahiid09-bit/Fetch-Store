package com.fetchstore.shahid.app.domain

import android.os.Build
import com.fetchstore.shahid.app.data.remote.GitHubAssetDto

object AbiMatcher {

    private val excludedExtensions = listOf(".sha256", ".sha512", ".asc", ".sig", ".md5", ".txt", ".json")

    fun pickBestApkAsset(
        assets: List<GitHubAssetDto>,
        matchHint: String = ".apk",
        supportedAbis: Array<String> = safeDeviceAbis()
    ): GitHubAssetDto? {
        val apkAssets = assets.filter { asset ->
            val lower = asset.name.lowercase()
            lower.endsWith(".apk") && excludedExtensions.none { lower.endsWith(it) }
        }
        if (apkAssets.isEmpty()) return null

        val hinted = if (matchHint.isNotBlank() && matchHint != ".apk") {
            apkAssets.filter { it.name.contains(matchHint, ignoreCase = true) }.ifEmpty { apkAssets }
        } else {
            apkAssets
        }

        // 1. Prefer exact match for device ABIs in priority order
        for (abi in supportedAbis) {
            val aliases = abiAliases(abi)
            val match = hinted.firstOrNull { asset ->
                val lower = asset.name.lowercase()
                aliases.any { lower.contains(it) }
            }
            if (match != null) return match
        }

        // 2. Prefer universal / noarch / default APK
        val universal = hinted.firstOrNull { asset ->
            val lower = asset.name.lowercase()
            lower.contains("universal") || lower.contains("noarch") || lower.contains("all")
        }
        if (universal != null) return universal

        // 3. Pick an APK without any incompatible architecture marker
        val allArchMarkers = listOf("arm64", "v8a", "armeabi", "v7a", "x86_64", "x86")
        val unmarked = hinted.firstOrNull { asset ->
            val lower = asset.name.lowercase()
            allArchMarkers.none { lower.contains(it) }
        }
        return unmarked ?: hinted.first()
    }

    private fun abiAliases(abi: String): List<String> = when (abi.lowercase()) {
        "arm64-v8a" -> listOf("arm64-v8a", "arm64", "aarch64", "v8a", "armv8")
        "armeabi-v7a" -> listOf("armeabi-v7a", "armeabi", "v7a", "armv7")
        "x86_64" -> listOf("x86_64", "x64", "amd64")
        "x86" -> listOf("x86", "i686")
        else -> listOf(abi.lowercase())
    }

    private fun safeDeviceAbis(): Array<String> {
        return runCatching { Build.SUPPORTED_ABIS ?: arrayOf("arm64-v8a", "armeabi-v7a") }
            .getOrDefault(arrayOf("arm64-v8a", "armeabi-v7a"))
    }
}
