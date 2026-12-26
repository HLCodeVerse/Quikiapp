package com.example.core

import com.example.BuildConfig
import com.example.data.model.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class RemoteAppRelease(
    val versionCode: Long,
    val versionName: String,
    val title: String,
    val message: String,
    val downloadUrl: String,
    val forceUpdate: Boolean = false,
    val expectedCertSha256: String = ""
)

object GitHubReleaseUpdateChecker {

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val MAX_BODY_CHARS = 500
    private val VERSION_CODE_MARKER = Regex("""<!--\s*quicki-version-code:\s*(\d+)\s*-->""")
    private val VERSION_NAME_MARKER = Regex("""<!--\s*quicki-version-name:\s*([0-9A-Za-z._-]+)\s*-->""")
    private val FORCE_UPDATE_MARKER = Regex("""<!--\s*quicki-force-update:\s*(true|false)\s*-->""", RegexOption.IGNORE_CASE)
    private val CERT_SHA256_MARKER = Regex("""<!--\s*quicki-cert-sha256:\s*([0-9A-Fa-f:]+)\s*-->""")
    private val BUILD_SUFFIX_REGEX = Regex("""-b(\d+)$""", RegexOption.IGNORE_CASE)

    /**
     * Checks the configured public GitHub repository's latest release.
     * Falls back to `/releases?per_page=1` if no release is marked as latest.
     */
    suspend fun fetchLatestRelease(
        repoSlug: String = BuildConfig.GITHUB_REPO
    ): RemoteAppRelease? = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim().trim('/')
        if (!cleanSlug.matches(Regex("""^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$"""))) {
            return@withContext null
        }
        val latestUrl = "https://api.github.com/repos/$cleanSlug/releases/latest"
        val latestBody = httpGet(latestUrl)
        if (latestBody != null) {
            parseReleaseJson(latestBody)?.let { return@withContext it }
        }
        val listUrl = "https://api.github.com/repos/$cleanSlug/releases?per_page=1"
        val listBody = httpGet(listUrl) ?: return@withContext null
        parseReleaseListJson(listBody)
    }

    internal fun parseReleaseListJson(rawJson: String): RemoteAppRelease? {
        return runCatching {
            val arr = JSONArray(rawJson)
            if (arr.length() == 0) return@runCatching null
            parseReleaseObject(arr.getJSONObject(0))
        }.getOrNull()
    }

    internal fun parseReleaseJson(rawJson: String): RemoteAppRelease? {
        return runCatching {
            parseReleaseObject(JSONObject(rawJson))
        }.getOrNull()
    }

    private fun parseReleaseObject(obj: JSONObject): RemoteAppRelease? {
        if (obj.optBoolean("draft", false)) return null
        val tagName = obj.optString("tag_name").trim()
        val releaseName = obj.optString("name").trim()
        val rawBody = obj.optString("body").orEmpty()
        val htmlUrl = obj.optString("html_url").trim()

        val markerCode = VERSION_CODE_MARKER.find(rawBody)?.groupValues?.getOrNull(1)?.toLongOrNull()
        val tagBuildCode = BUILD_SUFFIX_REGEX.find(tagName)?.groupValues?.getOrNull(1)?.toLongOrNull()
        val versionCode = markerCode ?: tagBuildCode ?: 0L

        val markerName = VERSION_NAME_MARKER.find(rawBody)?.groupValues?.getOrNull(1)
        val versionName = (markerName ?: tagName.removePrefix("v").removePrefix("V"))
            .ifBlank { if (versionCode > 0L) versionCode.toString() else "" }

        val forceUpdate = FORCE_UPDATE_MARKER.find(rawBody)
            ?.groupValues
            ?.getOrNull(1)
            ?.equals("true", ignoreCase = true) == true
        val expectedCertSha256 = CERT_SHA256_MARKER.find(rawBody)
            ?.groupValues
            ?.getOrNull(1)
            ?.uppercase()
            .orEmpty()

        val apkAssetUrl = pickApkAssetUrl(obj.optJSONArray("assets"))
        val downloadUrl = when {
            apkAssetUrl.startsWith("https://") -> apkAssetUrl
            htmlUrl.startsWith("https://") -> htmlUrl
            else -> ""
        }
        if (downloadUrl.isBlank() || (versionCode <= 0L && versionName.isBlank())) {
            return null
        }

        val cleanedMessage = rawBody
            .replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("""https?://\S+"""), "")
            .lines()
            .map { line ->
                line.trim()
                    .removePrefix("#").removePrefix("#").removePrefix("#").trim()
                    .removePrefix("-").removePrefix("*").trim()
                    .replace("**", "")
                    .replace("`", "")
            }
            .filter { line ->
                if (line.isBlank()) return@filter false
                val low = line.lowercase()
                !low.contains("github") &&
                    !low.contains("commit") &&
                    !low.contains("workflow") &&
                    !low.contains("sha") &&
                    !low.contains("run number") &&
                    !low.startsWith("automated ") &&
                    !low.startsWith("full ") &&
                    !low.startsWith("build ")
            }
            .take(4)
            .joinToString("\n")
            .take(220)
            .ifBlank { "New features, faster performance, and bug fixes." }

        return RemoteAppRelease(
            versionCode = versionCode,
            versionName = versionName,
            title = "Update Available",
            message = cleanedMessage,
            downloadUrl = downloadUrl,
            forceUpdate = forceUpdate,
            expectedCertSha256 = expectedCertSha256
        )
    }

    private fun pickApkAssetUrl(assets: JSONArray?): String {
        if (assets == null) return ""
        var fallbackUrl = ""
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name").lowercase()
            val url = asset.optString("browser_download_url").trim()
            if (!name.endsWith(".apk") || !url.startsWith("https://")) continue
            if (!name.contains("unsigned")) {
                if (name.contains("debug")) return url
                if (fallbackUrl.isBlank()) fallbackUrl = url
            } else if (fallbackUrl.isBlank()) {
                fallbackUrl = url
            }
        }
        return fallbackUrl
    }

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "Quicki-Android/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode !in 200..299) {
                null
            } else {
                BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Compares a dotted numeric version string (e.g. "1.0.12") against the current version (e.g. "1.0").
     * Returns > 0 if candidate is newer than current.
     */
    fun compareVersionNames(candidate: String, current: String): Int {
        val candParts = candidate.removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .split('.')
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val currParts = current.removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .split('.')
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(candParts.size, currParts.size)
        for (i in 0 until maxLen) {
            val a = candParts.getOrElse(i) { 0 }
            val b = currParts.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    /**
     * True when [release] is strictly newer than the installed APK.
     */
    fun isNewerThanInstalled(
        release: RemoteAppRelease,
        installedVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
        installedVersionName: String = BuildConfig.VERSION_NAME
    ): Boolean {
        if (release.versionCode > 0L) {
            return release.versionCode > installedVersionCode
        }
        return release.versionName.isNotBlank() &&
            compareVersionNames(release.versionName, installedVersionName) > 0
    }

    /**
     * Merges Firestore `config/app` with the latest GitHub Release so whichever source
     * advertises the newest valid update wins (works in both Cloud & Local Mobile OTP modes).
     */
    fun mergeWithConfig(
        base: AppConfig,
        githubRelease: RemoteAppRelease?,
        installedVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
        installedVersionName: String = BuildConfig.VERSION_NAME
    ): AppConfig {
        if (githubRelease == null) return base
        val githubNewerThanInstalled = isNewerThanInstalled(
            githubRelease,
            installedVersionCode,
            installedVersionName
        )
        if (!githubNewerThanInstalled) return base

        val effectiveGithubCode = if (githubRelease.versionCode > installedVersionCode) {
            githubRelease.versionCode
        } else {
            installedVersionCode + 1L
        }
        val firestoreHasUrl = base.updateUrl.trim().startsWith("https://")
        val shouldPreferGithub = effectiveGithubCode > base.latestVersionCode || !firestoreHasUrl
        if (!shouldPreferGithub) return base

        return base.copy(
            latestVersionCode = effectiveGithubCode,
            latestVersionName = githubRelease.versionName.ifBlank { effectiveGithubCode.toString() },
            updateTitle = githubRelease.title,
            updateMessage = githubRelease.message,
            updateUrl = githubRelease.downloadUrl,
            forceUpdate = base.forceUpdate || githubRelease.forceUpdate
        )
    }
}
