package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.model.AppUpdateDownloadState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Streams a GitHub Release APK directly inside the app with live byte/speed progress,
 * handles Android 8+ unknown-sources install permission checks, and fires the system
 * package installer using FileProvider once downloaded.
 */
class AppUpdateInstaller(context: Context) {

    private val appContext = context.applicationContext

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildInstallPermissionIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${appContext.packageName}")
        )
    }

    suspend fun downloadAndPrepareApk(
        apkUrl: String,
        expectedSizeBytes: Long,
        onProgress: (AppUpdateDownloadState) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val updatesDir = File(appContext.externalCacheDir ?: appContext.cacheDir, "updates").apply {
            mkdirs()
        }
        val targetFile = File(updatesDir, "ASD-MUSIC-update.apk")
        val tempFile = File(updatesDir, "ASD-MUSIC-update.apk.part")
        if (tempFile.exists()) tempFile.delete()

        try {
            val req = Request.Builder()
                .url(apkUrl)
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                .header("User-Agent", "ASD-MUSIC-Android-Updater")
                .get()
                .build()

            client.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Update server returned HTTP ${response.code}.")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("Empty update package."))
                val totalBytes = if (body.contentLength() > 0L) body.contentLength() else expectedSizeBytes

                var downloaded = 0L
                var lastEmitMs = 0L
                var sampleStartMs = System.currentTimeMillis()
                var sampleStartBytes = 0L

                onProgress(
                    AppUpdateDownloadState.Downloading(
                        downloadedBytes = 0L,
                        totalBytes = totalBytes,
                        speedBytesPerSec = 0L
                    )
                )

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read.toLong()

                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 160L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastEmitMs = now
                                val elapsedMs = (now - sampleStartMs).coerceAtLeast(1L)
                                val speed = ((downloaded - sampleStartBytes).coerceAtLeast(0L) * 1000L) / elapsedMs
                                if (elapsedMs >= 700L) {
                                    sampleStartMs = now
                                    sampleStartBytes = downloaded
                                }
                                onProgress(
                                    AppUpdateDownloadState.Downloading(
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        speedBytesPerSec = speed
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            Result.success(targetFile)
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        }
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
