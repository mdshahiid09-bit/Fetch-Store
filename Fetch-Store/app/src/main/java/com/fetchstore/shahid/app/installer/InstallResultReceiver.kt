package com.fetchstore.shahid.app.installer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class InstallEvent(
    val packageName: String,
    val success: Boolean,
    val message: String
)

class InstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val pkgName = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME).orEmpty()
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                confirmIntent?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(it)
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                _events.tryEmit(InstallEvent(pkgName, true, "Installed successfully"))
            }
            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                _events.tryEmit(InstallEvent(pkgName, false, "Installation cancelled"))
            }
            else -> {
                _events.tryEmit(
                    InstallEvent(
                        pkgName,
                        false,
                        statusMessage.ifBlank { "Installation failed (code $status)" }
                    )
                )
            }
        }
    }

    companion object {
        private val _events = MutableSharedFlow<InstallEvent>(extraBufferCapacity = 8)
        val events: SharedFlow<InstallEvent> = _events.asSharedFlow()
    }
}
