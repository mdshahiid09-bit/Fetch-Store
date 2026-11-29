package com.fetchstore.shahid.app.installer

import android.content.Context
import android.content.Intent
import android.os.Environment
import androidx.core.content.ContextCompat
import com.fetchstore.shahid.app.core.NotificationHelper
import com.fetchstore.shahid.app.data.repository.StoreRepository
import com.fetchstore.shahid.app.domain.DownloadStatus
import com.fetchstore.shahid.app.domain.DownloadTask
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApkDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val repository: StoreRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val cancelledIds = ConcurrentHashMap.newKeySet<String>()

    private val _downloads = MutableStateFlow<Map<String, DownloadTask>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadTask>> = _downloads.asStateFlow()

    fun isDownloading(appId: String): Boolean {
        val status = _downloads.value[appId]?.status
        return status == DownloadStatus.QUEUED || status == DownloadStatus.DOWNLOADING
    }

    fun startDownload(
        appId: String,
        appName: String,
        packageName: String,
        versionName: String,
        url: String,
        onCompleted: ((File) -> Unit)? = null,
        onFailed: ((String) -> Unit)? = null
    ) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            onFailed?.invoke("Empty download URL")
            return
        }

        // Cancel any previous in-flight download for this appId cleanly
        activeCalls.remove(appId)?.cancel()
        activeJobs.remove(appId)?.cancel()
        cancelledIds.remove(appId)

        val initial = DownloadTask(
            appId = appId,
            appName = appName,
            packageName = packageName,
            versionName = versionName,
            downloadUrl = cleanUrl,
            status = DownloadStatus.QUEUED
        )
        _downloads.update { it + (appId to initial) }
        ensureForegroundServiceRunning()

        val job = scope.launch {
            val targetDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.cacheDir, "apks")
            if (!targetDir.exists()) targetDir.mkdirs()

            val safeName = "${packageName.replace('.', '_')}_${versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")}.apk"
            val outputFile = File(targetDir, safeName)
            val tempFile = File(targetDir, "$safeName.part")
            if (tempFile.exists()) tempFile.delete()

            var call: Call? = null
            try {
                val request = Request.Builder()
                    .url(cleanUrl)
                    .header("User-Agent", "FetchStore-Android")
                    .build()
                call = okHttpClient.newCall(request)
                activeCalls[appId] = call
                currentCoroutineContext().ensureActive()
                if (appId in cancelledIds) throw CancellationException("Cancelled before connect")

                call.execute().use { response ->
                    currentCoroutineContext().ensureActive()
                    if (appId in cancelledIds || (call?.isCanceled() == true)) {
                        throw CancellationException("Cancelled during connect")
                    }
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} while downloading APK")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty response body")
                    val totalBytes = body.contentLength()

                    _downloads.update { map ->
                        if (appId in cancelledIds) return@update map
                        val current = map[appId] ?: initial
                        map + (appId to current.copy(
                            status = DownloadStatus.DOWNLOADING,
                            totalBytes = totalBytes,
                            bytesDownloaded = 0L
                        ))
                    }

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var downloaded = 0L
                            var lastEmitTime = System.currentTimeMillis()
                            var bytesSinceLastEmit = 0L

                            while (true) {
                                currentCoroutineContext().ensureActive()
                                if (appId in cancelledIds || (call?.isCanceled() == true)) {
                                    throw CancellationException("Download cancelled by user")
                                }

                                val read = input.read(buffer)
                                if (read == -1) break

                                if (appId in cancelledIds || (call?.isCanceled() == true)) {
                                    throw CancellationException("Download cancelled by user")
                                }

                                output.write(buffer, 0, read)
                                downloaded += read
                                bytesSinceLastEmit += read

                                val now = System.currentTimeMillis()
                                val elapsed = now - lastEmitTime
                                if (elapsed >= 220L) {
                                    val speed = (bytesSinceLastEmit * 1000L) / elapsed.coerceAtLeast(1L)
                                    _downloads.update { map ->
                                        if (appId in cancelledIds) return@update map
                                        val current = map[appId] ?: initial
                                        map + (appId to current.copy(
                                            status = DownloadStatus.DOWNLOADING,
                                            bytesDownloaded = downloaded,
                                            totalBytes = totalBytes,
                                            speedBytesPerSec = speed,
                                            updatedAt = now
                                        ))
                                    }
                                    lastEmitTime = now
                                    bytesSinceLastEmit = 0L
                                }
                            }
                            output.flush()
                        }
                    }

                    // Final cancellation & integrity check before committing APK
                    currentCoroutineContext().ensureActive()
                    if (appId in cancelledIds || (call?.isCanceled() == true)) {
                        throw CancellationException("Download cancelled before finish")
                    }
                    if (totalBytes > 0L && tempFile.length() < totalBytes) {
                        throw IllegalStateException("Incomplete download (${tempFile.length()} / $totalBytes bytes)")
                    }
                    if (tempFile.length() < 32_768L) {
                        throw IllegalStateException("Downloaded file is too small to be a valid APK (${tempFile.length()} bytes)")
                    }
                    val magic = ByteArray(4)
                    val readMagic = tempFile.inputStream().use { it.read(magic) }
                    val isZipApk = readMagic == 4 &&
                        magic[0] == 0x50.toByte() &&
                        magic[1] == 0x4B.toByte() &&
                        magic[2] == 0x03.toByte() &&
                        magic[3] == 0x04.toByte()
                    if (!isZipApk) {
                        throw IllegalStateException("Downloaded file is corrupted or not a valid APK archive")
                    }

                    if (outputFile.exists()) outputFile.delete()
                    if (!tempFile.renameTo(outputFile)) {
                        tempFile.copyTo(outputFile, overwrite = true)
                        tempFile.delete()
                    }

                    val finalSize = outputFile.length()
                    _downloads.update { map ->
                        if (appId in cancelledIds) return@update map
                        val current = map[appId] ?: initial
                        map + (appId to current.copy(
                            status = DownloadStatus.COMPLETED,
                            filePath = outputFile.absolutePath,
                            bytesDownloaded = finalSize,
                            totalBytes = finalSize,
                            speedBytesPerSec = 0L,
                            updatedAt = System.currentTimeMillis()
                        ))
                    }

                    repository.recordDownload(
                        appId = appId,
                        appName = appName,
                        packageName = packageName,
                        versionName = versionName,
                        filePath = outputFile.absolutePath,
                        fileSizeBytes = finalSize
                    )

                    NotificationHelper.showDownloadCompleteNotification(
                        context = context,
                        appName = appName,
                        notifId = 2000 + (appId.hashCode() and 0x7FFF)
                    )

                    if (appId !in cancelledIds) {
                        onCompleted?.invoke(outputFile)
                    }
                }
            } catch (ce: CancellationException) {
                runCatching { tempFile.delete() }
                _downloads.update { map ->
                    val current = map[appId] ?: return@update map
                    map + (appId to current.copy(
                        status = DownloadStatus.CANCELLED,
                        speedBytesPerSec = 0L,
                        updatedAt = System.currentTimeMillis()
                    ))
                }
            } catch (t: Throwable) {
                runCatching { tempFile.delete() }
                val wasCancelled = appId in cancelledIds || (call?.isCanceled() == true)
                val errMsg = t.message ?: "Download failed"
                _downloads.update { map ->
                    val current = map[appId] ?: initial
                    if (wasCancelled) {
                        map + (appId to current.copy(
                            status = DownloadStatus.CANCELLED,
                            speedBytesPerSec = 0L,
                            errorMessage = null,
                            updatedAt = System.currentTimeMillis()
                        ))
                    } else {
                        map + (appId to current.copy(
                            status = DownloadStatus.FAILED,
                            speedBytesPerSec = 0L,
                            errorMessage = errMsg,
                            updatedAt = System.currentTimeMillis()
                        ))
                    }
                }
                if (!wasCancelled) {
                    onFailed?.invoke(errMsg)
                }
            } finally {
                if (call != null) activeCalls.remove(appId, call)
                activeJobs.remove(appId)
            }
        }
        activeJobs[appId] = job
    }

    fun cancelDownload(appId: String) {
        cancelledIds.add(appId)
        activeCalls.remove(appId)?.cancel()
        activeJobs.remove(appId)?.cancel()
        _downloads.update { map ->
            val current = map[appId] ?: return@update map
            map + (appId to current.copy(
                status = DownloadStatus.CANCELLED,
                speedBytesPerSec = 0L,
                errorMessage = null,
                updatedAt = System.currentTimeMillis()
            ))
        }
    }

    fun retryDownload(appId: String, onCompleted: ((File) -> Unit)? = null) {
        val task = _downloads.value[appId] ?: return
        startDownload(
            appId = task.appId,
            appName = task.appName,
            packageName = task.packageName,
            versionName = task.versionName,
            url = task.downloadUrl,
            onCompleted = onCompleted
        )
    }

    fun clearFinished() {
        _downloads.update { map ->
            map.filterValues {
                it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
            }
        }
    }

    fun deleteDownloadedApk(filePath: String) {
        runCatching { File(filePath).delete() }
    }

    private fun ensureForegroundServiceRunning() {
        runCatching {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = DownloadForegroundService.ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
