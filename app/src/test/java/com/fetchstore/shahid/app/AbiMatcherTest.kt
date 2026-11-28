package com.fetchstore.shahid.app

import com.fetchstore.shahid.app.data.remote.GitHubAssetDto
import com.fetchstore.shahid.app.domain.AbiMatcher
import org.junit.Assert.assertEquals
import org.junit.Test

class AbiMatcherTest {

    @Test
    fun selectsArm64OverUniversalAndSkipsChecksums() {
        val assets = listOf(
            GitHubAssetDto("app-arm64-v8a.apk.sha256", 64, "https://example.com/sha"),
            GitHubAssetDto("app-armeabi-v7a.apk", 12_000_000, "https://example.com/v7a.apk"),
            GitHubAssetDto("app-universal.apk", 18_000_000, "https://example.com/uni.apk"),
            GitHubAssetDto("app-arm64-v8a.apk", 14_000_000, "https://example.com/v8a.apk")
        )
        val picked = AbiMatcher.pickBestApkAsset(
            assets = assets,
            supportedAbis = arrayOf("arm64-v8a", "armeabi-v7a")
        )
        assertEquals("app-arm64-v8a.apk", picked?.name)
    }

    @Test
    fun fallsBackToUniversalWhenAbiMissing() {
        val assets = listOf(
            GitHubAssetDto("app-x86_64.apk", 10_000_000, "https://example.com/x86.apk"),
            GitHubAssetDto("app-universal.apk", 15_000_000, "https://example.com/uni.apk")
        )
        val picked = AbiMatcher.pickBestApkAsset(
            assets = assets,
            supportedAbis = arrayOf("arm64-v8a")
        )
        assertEquals("app-universal.apk", picked?.name)
    }
}
