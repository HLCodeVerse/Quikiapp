package com.example

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.core.ApkVerificationResult
import com.example.core.GitHubReleaseUpdateChecker
import com.example.core.InAppApkUpdater
import com.example.data.model.AppConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class GitHubReleaseUpdateCheckerTest {

    @Test
    fun parseReleaseJson_extractsMarkersAndApkAsset() {
        val sampleJson = """
            {
              "tag_name": "v1.0.12",
              "name": "Quicki v1.0.12",
              "draft": false,
              "html_url": "https://github.com/HLCodeVerse/Quikiapp/releases/tag/v1.0.12",
              "body": "<!-- quicki-version-code: 13 -->\n<!-- quicki-version-name: 1.0.12 -->\n<!-- quicki-force-update: true -->\nBug fixes and Razorpay improvements.",
              "assets": [
                {
                  "name": "notes.txt",
                  "browser_download_url": "https://github.com/HLCodeVerse/Quikiapp/releases/download/v1.0.12/notes.txt"
                },
                {
                  "name": "Quicki-v1.0.12-b13.apk",
                  "browser_download_url": "https://github.com/HLCodeVerse/Quikiapp/releases/download/v1.0.12/Quicki-v1.0.12-b13.apk"
                }
              ]
            }
        """.trimIndent()

        val release = GitHubReleaseUpdateChecker.parseReleaseJson(sampleJson)
        assertNotNull(release)
        assertEquals(13L, release!!.versionCode)
        assertEquals("1.0.12", release.versionName)
        assertTrue(release.forceUpdate)
        assertEquals(
            "https://github.com/HLCodeVerse/Quikiapp/releases/download/v1.0.12/Quicki-v1.0.12-b13.apk",
            release.downloadUrl
        )
        assertTrue(release.message.contains("Bug fixes"))
        assertFalse(release.message.contains("quicki-version-code"))
    }

    @Test
    fun mergeWithConfig_prefersNewerGithubReleaseWhenFirestoreStale() {
        val sampleJson = """
            {
              "tag_name": "v1.0.5",
              "name": "Quicki v1.0.5",
              "draft": false,
              "html_url": "https://github.com/HLCodeVerse/Quikiapp/releases/tag/v1.0.5",
              "body": "<!-- quicki-version-code: 6 -->\nNew release!",
              "assets": [
                {
                  "name": "Quicki-v1.0.5-b6.apk",
                  "browser_download_url": "https://github.com/HLCodeVerse/Quikiapp/releases/download/v1.0.5/Quicki-v1.0.5-b6.apk"
                }
              ]
            }
        """.trimIndent()

        val gh = GitHubReleaseUpdateChecker.parseReleaseJson(sampleJson)
        val merged = GitHubReleaseUpdateChecker.mergeWithConfig(
            base = AppConfig(latestVersionCode = 1L, latestVersionName = "1.0", updateUrl = ""),
            githubRelease = gh,
            installedVersionCode = 1L,
            installedVersionName = "1.0"
        )
        assertEquals(6L, merged.latestVersionCode)
        assertEquals("1.0.5", merged.latestVersionName)
        assertEquals(
            "https://github.com/HLCodeVerse/Quikiapp/releases/download/v1.0.5/Quicki-v1.0.5-b6.apk",
            merged.updateUrl
        )
    }

    @Test
    fun compareVersionNames_ordersNumericSegments() {
        assertTrue(GitHubReleaseUpdateChecker.compareVersionNames("1.0.12", "1.0.2") > 0)
        assertTrue(GitHubReleaseUpdateChecker.compareVersionNames("1.0.1", "1.0") > 0)
        assertEquals(0, GitHubReleaseUpdateChecker.compareVersionNames("v1.0", "1.0.0"))
        assertTrue(GitHubReleaseUpdateChecker.compareVersionNames("1.0", "1.1") < 0)
    }

    @Test
    fun mergeWithConfig_ignoresOlderOrEqualRelease() {
        val sampleJson = """
            {
              "tag_name": "v1.0-b1",
              "name": "Quicki v1.0-b1",
              "draft": false,
              "html_url": "https://github.com/HLCodeVerse/Quikiapp/releases/tag/v1.0-b1",
              "body": "Initial release",
              "assets": []
            }
        """.trimIndent()
        val gh = GitHubReleaseUpdateChecker.parseReleaseJson(sampleJson)
        val base = AppConfig(latestVersionCode = 1L, latestVersionName = "1.0", updateUrl = "")
        val merged = GitHubReleaseUpdateChecker.mergeWithConfig(
            base = base,
            githubRelease = gh,
            installedVersionCode = 1L,
            installedVersionName = "1.0"
        )
        assertEquals(base, merged)
    }

    @Test
    fun inAppApkUpdater_validatesUrlsAndFormatsSize() {
        assertTrue(InAppApkUpdater.isDirectApkUrl("https://github.com/HLCodeVerse/Quikiapp/releases/download/v1.0.12/Quicki-v1.0.12-b13.apk"))
        assertFalse(InAppApkUpdater.isDirectApkUrl("http://example.com/app.apk"))
        assertFalse(InAppApkUpdater.isDirectApkUrl("https://github.com/HLCodeVerse/Quikiapp/releases/tag/v1.0.12"))
        assertEquals("512 KB", InAppApkUpdater.formatFileSize(512L * 1024L))
        assertEquals("2.5 MB", InAppApkUpdater.formatFileSize((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun verifyDownloadedApk_rejectsMissingAndNonZipFiles() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val missingFile = File(context.filesDir, "missing-update.apk").apply { delete() }
        assertTrue(InAppApkUpdater.verifyDownloadedApk(context, missingFile) is ApkVerificationResult.Unreadable)
        assertNull(InAppApkUpdater.buildInstallIntent(context, missingFile))

        val corruptFile = File(context.filesDir, "corrupt-update.apk").apply {
            writeText("not-a-zip-file")
        }
        assertTrue(InAppApkUpdater.verifyDownloadedApk(context, corruptFile) is ApkVerificationResult.Unreadable)
        corruptFile.delete()

        val uninstallIntent = InAppApkUpdater.buildUninstallIntent(context)
        assertEquals(Intent.ACTION_DELETE, uninstallIntent.action)
        assertEquals("package:${context.packageName}", uninstallIntent.dataString)
    }

    @Test
    fun parseReleaseJson_prefersDebugCompatibleApkOverUnsigned() {
        val sampleJson = """
            {
              "tag_name": "v1.0.14",
              "name": "Quicki v1.0.14",
              "draft": false,
              "html_url": "https://github.com/HLCodeVerse/Quikiapp/releases/tag/v1.0.14",
              "body": "<!-- quicki-version-code: 15 -->\n<!-- quicki-version-name: 1.0.14 -->\nSigned update",
              "assets": [
                {
                  "name": "Quicki-v1.0.14-b15-unsigned.apk",
                  "browser_download_url": "https://github.com/HLCodeVerse/Quikiapp/releases/download/v1.0.14/Quicki-v1.0.14-b15-unsigned.apk"
                },
                {
                  "name": "Quicki-v1.0.14-b15-debug.apk",
                  "browser_download_url": "https://github.com/HLCodeVerse/Quikiapp/releases/download/v1.0.14/Quicki-v1.0.14-b15-debug.apk"
                }
              ]
            }
        """.trimIndent()

        val release = GitHubReleaseUpdateChecker.parseReleaseJson(sampleJson)
        assertNotNull(release)
        assertEquals(
            "https://github.com/HLCodeVerse/Quikiapp/releases/download/v1.0.14/Quicki-v1.0.14-b15-debug.apk",
            release!!.downloadUrl
        )
    }
}
