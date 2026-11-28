package com.fetchstore.shahid.app.core

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fetchstore.shahid.app.MainActivity
import com.fetchstore.shahid.app.R
import com.fetchstore.shahid.app.installer.DownloadForegroundService

object NotificationHelper {

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return

            val downloadChannel = NotificationChannel(
                Constants.CHANNEL_DOWNLOADS,
                "App Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live progress notifications while downloading APKs"
                setShowBadge(false)
            }

            val updatesChannel = NotificationChannel(
                Constants.CHANNEL_UPDATES,
                "Store & App Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts when Fetch Store or installed apps have new releases"
            }

            val installsChannel = NotificationChannel(
                Constants.CHANNEL_INSTALLS,
                "Installations",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Download completed and installation status alerts"
            }

            manager.createNotificationChannels(
                listOf(downloadChannel, updatesChannel, installsChannel)
            )
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildDownloadProgressNotification(
        context: Context,
        appId: String,
        appName: String,
        progress: Int,
        speedText: String,
        activeCount: Int
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getService(
            context,
            appId.hashCode(),
            Intent(context, DownloadForegroundService::class.java).apply {
                action = DownloadForegroundService.ACTION_CANCEL
                putExtra(DownloadForegroundService.EXTRA_APP_ID, appId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (activeCount > 1) {
            "Downloading $appName (+${activeCount - 1} more)"
        } else {
            "Downloading $appName"
        }

        val contentText = if (progress in 1..99) {
            "$progress% • $speedText"
        } else {
            "Connecting to GitHub..."
        }

        return NotificationCompat.Builder(context, Constants.CHANNEL_DOWNLOADS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress.coerceIn(0, 100), progress <= 0)
            .setContentIntent(openIntent)
            .addAction(0, "Cancel", cancelIntent)
            .build()
    }

    fun showDownloadCompleteNotification(context: Context, appName: String, notifId: Int) {
        if (!hasNotificationPermission(context)) return
        val openIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, Constants.CHANNEL_INSTALLS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("$appName ready to install")
            .setContentText("Tap to open Fetch Store and complete installation.")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    fun showStoreUpdateNotification(context: Context, latestVersion: String) {
        if (!hasNotificationPermission(context)) return
        val openIntent = PendingIntent.getActivity(
            context,
            Constants.NOTIF_ID_STORE_UPDATE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, Constants.CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Fetch Store v$latestVersion Available")
            .setContentText("A required store update is ready to download in-app.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(Constants.NOTIF_ID_STORE_UPDATE, notification)
        }
    }

    fun showAppUpdatesNotification(context: Context, updateCount: Int) {
        if (updateCount <= 0 || !hasNotificationPermission(context)) return
        val openIntent = PendingIntent.getActivity(
            context,
            Constants.NOTIF_ID_APP_UPDATES,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, Constants.CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("$updateCount app ${if (updateCount == 1) "update" else "updates"} available")
            .setContentText("Open Fetch Store to update your open-source apps.")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(Constants.NOTIF_ID_APP_UPDATES, notification)
        }
    }
}
