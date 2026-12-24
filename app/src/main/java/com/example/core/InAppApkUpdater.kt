package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.coroutineContext

sealed interface InAppUpdateState {
    data object Idle : InAppUpdateState
    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : InAppUpdateState
    data class ReadyToInstall(
        val apkFile: File,
        val sizeBytes: Long
    ) : InAppUpdateState
    data class NeedsInstallPermission(
        val apkFile: File,
        val sizeBytes: Long
    ) : InAppUpdateState
    data class Error(val message: String) : InAppUpdateState
}

/**
 * Downloads release APKs securely inside the app over HTTPS into internal cache
 * (no storage permission needed) and hands them off to Android's package installer.
 */
object InAppApkUpdater {
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 25_000
    private const val MAX_REDIRECTS = 6
    private const val BUFFER_BYTES = 32 * 1024
    private const val PROGRESS_EMIT_INTERVAL_MS = 120L

    fun isDirectApkUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (!clean.startsWith("https://")) return false
        val path = runCatching { Uri.parse(clean).path.orEmpty().lowercase(Locale.US) }.getOrDefault("")
        return path.endsWith(".apk")
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun buildInstallPermissionIntent(context: Context): Intent {
        return Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            String.format(Locale.US, "%.0f KB", (bytes / 1024.0).coerceAtLeast(1.0))
        }
    }

    suspend fun downloadApk(
        context: Context,
        rawUrl: String,
        versionLabel: String,
        onState: (InAppUpdateState) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val result = runCatching {
            val trimmed = rawUrl.trim()
            require(trimmed.startsWith("https://")) { "Update URL must use HTTPS." }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Remove stale APK files before downloading the new version
            updatesDir.listFiles()?.forEach { old ->
                runCatching { old.delete() }
            }

            val safeVersion = versionLabel.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "latest" }
            val partFile = File(updatesDir, "quicki-update-$safeVersion.apk.part")
            val finalFile = File(updatesDir, "quicki-update-$safeVersion.apk")

            onState(InAppUpdateState.Downloading(0, 0L, -1L))

            val conn = openFollowingHttpsRedirects(trimmed)
            try {
                val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                var downloaded = 0L
                var lastEmitMs = 0L
                val buffer = ByteArray(BUFFER_BYTES)

                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= PROGRESS_EMIT_INTERVAL_MS || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastEmitMs = now
                                val pct = if (totalBytes > 0L) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                } else {
                                    -1
                                }
                                onState(InAppUpdateState.Downloading(pct, downloaded, totalBytes))
                            }
                        }
                        output.flush()
                    }
                }

                require(downloaded > 0L && looksLikeApkZip(partFile)) {
                    "Downloaded file is not a valid Android APK package."
                }
                if (finalFile.exists()) finalFile.delete()
                check(partFile.renameTo(finalFile)) { "Could not save downloaded update file." }
                onState(InAppUpdateState.Downloading(100, finalFile.length(), finalFile.length()))
                finalFile
            } catch (t: Throwable) {
                runCatching { partFile.delete() }
                throw t
            } finally {
                conn.disconnect()
            }
        }
        val err = result.exceptionOrNull()
        if (err is kotlinx.coroutines.CancellationException) throw err
        result
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists() || apkFile.length() == 0L) return false
        return runCatching {
            val authority = "${context.packageName}.fileprovider"
            val apkUri = FileProvider.getUriForFile(context, authority, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun openFollowingHttpsRedirects(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                setRequestProperty("User-Agent", "Quicki-Android/${com.example.BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")?.trim().orEmpty()
                conn.disconnect()
                require(location.startsWith("https://")) {
                    "Update redirect blocked: destination must use HTTPS."
                }
                currentUrl = location
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                error("Download failed (HTTP $code).")
            }
        }
        error("Too many redirects while downloading update.")
    }

    private fun looksLikeApkZip(file: File): Boolean {
        return runCatching {
            FileInputStream(file).use { input ->
                val header = ByteArray(2)
                input.read(header) == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            }
        }.getOrDefault(false)
    }
}
