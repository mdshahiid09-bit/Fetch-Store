package com.fetchstore.shahid.app.installer

import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.fetchstore.shahid.app.core.Constants
import com.fetchstore.shahid.app.core.NotificationHelper
import com.fetchstore.shahid.app.domain.DownloadStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class DownloadForegroundService : Service() {

    @Inject
    lateinit var downloadManager: ApkDownloadManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var isForegroundStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        observeDownloads()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            val appId = intent.getStringExtra(EXTRA_APP_ID)
            if (!appId.isNullOrBlank()) {
                downloadManager.cancelDownload(appId)
            }
        }

        val active = downloadManager.downloads.value.values.filter {
            it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
        }

        if (!isForegroundStarted) {
            val primary = active.firstOrNull()
            val notification = NotificationHelper.buildDownloadProgressNotification(
                context = this,
                appId = primary?.appId ?: "init",
                appName = primary?.appName ?: "Fetch Store",
                progress = primary?.progressPercent ?: 0,
                speedText = "Starting...",
                activeCount = active.size.coerceAtLeast(1)
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    Constants.NOTIF_ID_DOWNLOAD_FOREGROUND,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(Constants.NOTIF_ID_DOWNLOAD_FOREGROUND, notification)
            }
            isForegroundStarted = true
        }

        if (active.isEmpty()) {
            stopForegroundAndSelf()
        }

        return START_NOT_STICKY
    }

    private fun observeDownloads() {
        val manager = getSystemService(NotificationManager::class.java)
        serviceScope.launch {
            downloadManager.downloads.collectLatest { map ->
                val active = map.values.filter {
                    it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
                }

                if (active.isEmpty()) {
                    stopForegroundAndSelf()
                    return@collectLatest
                }

                val primary = active.first()
                val speedKb = primary.speedBytesPerSec / 1024L
                val speedText = if (speedKb >= 1024L) {
                    String.format("%.1f MB/s", speedKb / 1024f)
                } else {
                    "$speedKb KB/s"
                }

                val notif = NotificationHelper.buildDownloadProgressNotification(
                    context = this@DownloadForegroundService,
                    appId = primary.appId,
                    appName = primary.appName,
                    progress = primary.progressPercent,
                    speedText = speedText,
                    activeCount = active.size
                )
                manager?.notify(Constants.NOTIF_ID_DOWNLOAD_FOREGROUND, notif)
            }
        }
    }

    private fun stopForegroundAndSelf() {
        if (isForegroundStarted) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            isForegroundStarted = false
        }
        stopSelf()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.fetchstore.shahid.app.action.START_DOWNLOAD_SERVICE"
        const val ACTION_CANCEL = "com.fetchstore.shahid.app.action.CANCEL_DOWNLOAD"
        const val EXTRA_APP_ID = "extra_app_id"
    }
}
