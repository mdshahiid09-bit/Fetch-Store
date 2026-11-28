package com.fetchstore.shahid.app.core

import com.fetchstore.shahid.app.BuildConfig

object Constants {
    const val DEFAULT_CATALOG_URL = BuildConfig.DEFAULT_CATALOG_URL
    const val SELF_GITHUB_REPO = BuildConfig.SELF_GITHUB_REPO
    const val DEVELOPER_EMAIL = BuildConfig.DEVELOPER_EMAIL
    const val GITHUB_API_BASE_URL = "https://api.github.com/"
    const val RELEASE_CACHE_TTL_MS = 45L * 60L * 1000L // 45 minutes

    const val CHANNEL_DOWNLOADS = "fetch_store_downloads"
    const val CHANNEL_UPDATES = "fetch_store_updates"
    const val CHANNEL_INSTALLS = "fetch_store_installs"

    const val NOTIF_ID_DOWNLOAD_FOREGROUND = 1001
    const val NOTIF_ID_STORE_UPDATE = 1002
    const val NOTIF_ID_APP_UPDATES = 1003
}
