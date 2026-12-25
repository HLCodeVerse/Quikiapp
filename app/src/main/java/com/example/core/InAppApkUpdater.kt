package com.example.core

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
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
    data class SignatureMismatch(
        val apkFile: File,
        val sizeBytes: Long,
        val detail: String
    ) : InAppUpdateState
    data class Error(val message: String) : InAppUpdateState
}

sealed interface ApkVerificationResult {
    data class Compatible(
        val versionCode: Long,
        val versionName: String
    ) : ApkVerificationResult

    data class PackageMismatch(val actualPackage: String) : ApkVerificationResult

    data class VersionDowngrade(
        val apkVersionCode: Long,
        val installedVersionCode: Long
    ) : ApkVerificationResult

    data class SignatureMismatch(
        val apkCertSha256: String,
        val installedCertSha256: String
    ) : ApkVerificationResult

    data class Unreadable(val reason: String) : ApkVerificationResult
}

/**
 * Downloads release APKs securely inside the app over HTTPS into persistent internal
 * app storage (no storage permission needed), verifies package compatibility and
 * signing certificates, and hands them off to Android's package installer.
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

    fun buildUninstallIntent(context: Context): Intent {
        return Intent(Intent.ACTION_DELETE, Uri.parse("package:${context.packageName}")).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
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

            // Clean any legacy cached APK files alongside persistent filesDir/updates
            File(context.cacheDir, "updates").listFiles()?.forEach { old ->
                runCatching { old.delete() }
            }
            val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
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

    fun verifyDownloadedApk(context: Context, apkFile: File): ApkVerificationResult {
        if (!apkFile.exists() || apkFile.length() == 0L) {
            return ApkVerificationResult.Unreadable("Downloaded update file is missing.")
        }
        if (!looksLikeApkZip(apkFile)) {
            return ApkVerificationResult.Unreadable("Downloaded file is not a valid Android APK package.")
        }

        val pm = context.packageManager
        val flags = signingCertFlags()

        val archiveInfo = runCatching { getArchivePackageInfo(pm, apkFile.absolutePath, flags) }.getOrNull()
            ?: return ApkVerificationResult.Unreadable("Android could not inspect the downloaded update APK.")

        val actualPackage = archiveInfo.packageName.orEmpty()
        if (actualPackage != context.packageName) {
            return ApkVerificationResult.PackageMismatch(actualPackage)
        }

        val installedInfo = runCatching { getInstalledPackageInfo(pm, context.packageName, flags) }.getOrNull()
            ?: return ApkVerificationResult.Compatible(
                versionCode = PackageInfoCompat.getLongVersionCode(archiveInfo),
                versionName = archiveInfo.versionName.orEmpty()
            )

        val apkVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
        val installedVersionCode = PackageInfoCompat.getLongVersionCode(installedInfo)
        if (apkVersionCode > 0L && installedVersionCode > 0L && apkVersionCode < installedVersionCode) {
            return ApkVerificationResult.VersionDowngrade(apkVersionCode, installedVersionCode)
        }

        val apkDigests = extractSigningSha256Digests(archiveInfo)
        val installedDigests = extractSigningSha256Digests(installedInfo)
        if (apkDigests.isNotEmpty() && installedDigests.isNotEmpty()) {
            val sharesSigningCert = apkDigests.any { it in installedDigests }
            if (!sharesSigningCert) {
                return ApkVerificationResult.SignatureMismatch(
                    apkCertSha256 = apkDigests.first(),
                    installedCertSha256 = installedDigests.first()
                )
            }
        }

        return ApkVerificationResult.Compatible(
            versionCode = apkVersionCode,
            versionName = archiveInfo.versionName.orEmpty()
        )
    }

    fun buildInstallIntent(context: Context, apkFile: File): Intent? {
        if (!apkFile.exists() || apkFile.length() == 0L) return null
        return runCatching {
            val authority = "${context.packageName}.fileprovider"
            val apkUri = FileProvider.getUriForFile(context, authority, apkFile)
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("Quicki Update APK", apkUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_RETURN_RESULT, true)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }.getOrNull()
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        val intent = buildInstallIntent(context, apkFile) ?: return false
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun signingCertFlags(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
    }

    private fun getArchivePackageInfo(
        pm: PackageManager,
        archiveFilePath: String,
        flags: Int
    ): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(
                archiveFilePath,
                PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(archiveFilePath, flags)
        }
    }

    private fun getInstalledPackageInfo(
        pm: PackageManager,
        packageName: String,
        flags: Int
    ): PackageInfo {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(flags.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, flags)
        }
    }

    internal fun extractSigningSha256Digests(info: PackageInfo): Set<String> {
        val rawSignatures: Array<Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            val current = signingInfo?.apkContentsSigners
            val history = signingInfo?.signingCertificateHistory
            when {
                current != null && current.isNotEmpty() -> current
                history != null && history.isNotEmpty() -> history
                else -> emptyArray()
            }
        } else {
            @Suppress("DEPRECATION")
            info.signatures ?: emptyArray()
        }
        return rawSignatures.mapNotNull { sig ->
            runCatching { sha256Hex(sig.toByteArray()) }.getOrNull()
        }.toSet()
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString(":") { byte -> "%02X".format(Locale.US, byte) }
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
