package com.example.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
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
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Streams a GitHub Release APK directly inside the app with live byte/speed progress,
 * validates the package signature/header, and installs it in-place using Android's
 * PackageInstaller Session API (preserving all songs, favorites, and settings) with
 * FileProvider ACTION_VIEW as an automatic fallback.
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
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    return@withContext Result.failure(
                        IllegalStateException("Update URL returned a webpage instead of an APK file.")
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

            if (!isValidApkFile(tempFile)) {
                tempFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("Downloaded update package is invalid or incomplete.")
                )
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

    private fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() < MIN_VALID_APK_BYTES) return false
        return try {
            FileInputStream(file).use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() && // 'P'
                    header[1] == 0x4B.toByte() && // 'K'
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        if (installApkViaSession(apkFile)) {
            return true
        }
        return installApkViaFileProvider(apkFile)
    }

    private fun installApkViaSession(apkFile: File): Boolean {
        var session: PackageInstaller.Session? = null
        return try {
            val packageInstaller = appContext.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(appContext.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    setPackageSource(PackageInstaller.PACKAGE_SOURCE_OTHER)
                }
            }

            val sessionId = packageInstaller.createSession(params)
            session = packageInstaller.openSession(sessionId)

            session.openWrite("asd_music_update", 0, apkFile.length()).use { out ->
                FileInputStream(apkFile).use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                    }
                }
                session.fsync(out)
            }

            val callbackIntent = Intent(appContext, InstallResultReceiver::class.java).apply {
                action = InstallResultReceiver.ACTION_INSTALL_RESULT
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getBroadcast(appContext, sessionId, callbackIntent, flags)
            session.commit(pendingIntent.intentSender)
            session.close()
            true
        } catch (_: Exception) {
            runCatching { session?.abandon() }
            false
        }
    }

    private fun installApkViaFileProvider(apkFile: File): Boolean {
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

    companion object {
        private const val MIN_VALID_APK_BYTES = 100L * 1024L
    }
}
