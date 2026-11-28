package com.fetchstore.shahid.app

import android.app.Application
import com.fetchstore.shahid.app.core.NotificationHelper
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FetchStoreApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
