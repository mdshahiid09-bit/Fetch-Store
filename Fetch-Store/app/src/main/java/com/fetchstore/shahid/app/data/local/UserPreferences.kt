package com.fetchstore.shahid.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fetchstore.shahid.app.core.Constants
import com.fetchstore.shahid.app.domain.InstallerMode
import com.fetchstore.shahid.app.domain.ThemeMode
import com.fetchstore.shahid.app.domain.UserSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "fetch_store_prefs")

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SMOOTH_ANIMATIONS = booleanPreferencesKey("smooth_animations")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val INSTALLER_MODE = stringPreferencesKey("installer_mode")
        val CATALOG_URLS = stringSetPreferencesKey("catalog_urls")
        val GITHUB_PAT = stringPreferencesKey("github_pat")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LAST_SEEN_VERSION = intPreferencesKey("last_seen_version")
        val MY_SUBMISSION_IDS = stringSetPreferencesKey("my_submission_ids")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val urls = prefs[Keys.CATALOG_URLS]
            ?.filter { it.isNotBlank() }
            ?.sorted()
            .orEmpty()
            .ifEmpty { listOf(Constants.DEFAULT_CATALOG_URL) }

        UserSettings(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            compactMode = prefs[Keys.COMPACT_MODE] ?: false,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            smoothAnimations = prefs[Keys.SMOOTH_ANIMATIONS] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            installerMode = runCatching {
                InstallerMode.valueOf(prefs[Keys.INSTALLER_MODE] ?: InstallerMode.FILE_PROVIDER.name)
            }.getOrDefault(InstallerMode.FILE_PROVIDER),
            catalogUrls = urls,
            githubPat = prefs[Keys.GITHUB_PAT].orEmpty(),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            lastSeenVersionCode = prefs[Keys.LAST_SEEN_VERSION] ?: 0
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setCompactMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COMPACT_MODE] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setSmoothAnimations(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SMOOTH_ANIMATIONS] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setInstallerMode(mode: InstallerMode) {
        context.dataStore.edit { it[Keys.INSTALLER_MODE] = mode.name }
    }

    suspend fun addCatalogUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CATALOG_URLS]
                ?.toMutableSet()
                ?: mutableSetOf(Constants.DEFAULT_CATALOG_URL)
            current.add(trimmed)
            prefs[Keys.CATALOG_URLS] = current
        }
    }

    suspend fun removeCatalogUrl(url: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CATALOG_URLS]?.toMutableSet() ?: return@edit
            current.remove(url)
            if (current.isEmpty()) current.add(Constants.DEFAULT_CATALOG_URL)
            prefs[Keys.CATALOG_URLS] = current
        }
    }

    suspend fun setGithubPat(token: String) {
        context.dataStore.edit { it[Keys.GITHUB_PAT] = token.trim() }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLastSeenVersionCode(versionCode: Int) {
        context.dataStore.edit { it[Keys.LAST_SEEN_VERSION] = versionCode }
    }

    val mySubmissionIdsFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.MY_SUBMISSION_IDS]?.toList().orEmpty()
    }

    suspend fun addMySubmissionId(id: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.MY_SUBMISSION_IDS]?.toMutableSet() ?: mutableSetOf()
            current.add(id)
            prefs[Keys.MY_SUBMISSION_IDS] = current
        }
    }
}
