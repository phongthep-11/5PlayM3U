package com.j5play.m3u.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun comparesSemanticVersionsCorrectly() {
        assertTrue(AppUpdateManager.compareSemanticVersions("1.0.0", "v1.0.1") < 0)
        assertTrue(AppUpdateManager.compareSemanticVersions("1.9.0", "1.10.0") < 0)
        assertTrue(AppUpdateManager.compareSemanticVersions("1.0.0", "2.0") < 0)
        assertEquals(0, AppUpdateManager.compareSemanticVersions("1.2.0", "v1.2"))
        assertTrue(AppUpdateManager.compareSemanticVersions("1.2.1", "1.2.0") > 0)
    }

    @Test
    fun parsesGitHubLatestReleaseAndPrefersReleaseApk() {
        val sampleJson = """
            {
              "tag_name": "v1.0.2",
              "name": "J5PlayM3U v1.0.2",
              "body": "- ปรับปรุงการเล่น M3U\n- แก้ไขบั๊ก WebView",
              "html_url": "https://github.com/phongthep-11/5PlayM3U/releases/tag/v1.0.2",
              "published_at": "2026-12-03T10:00:00Z",
              "assets": [
                {
                  "name": "J5PlayM3U-v1.0.2-debug.apk",
                  "browser_download_url": "https://github.com/phongthep-11/5PlayM3U/releases/download/v1.0.2/J5PlayM3U-v1.0.2-debug.apk",
                  "size": 18000000
                },
                {
                  "name": "J5PlayM3U-v1.0.2-release.apk",
                  "browser_download_url": "https://github.com/phongthep-11/5PlayM3U/releases/download/v1.0.2/J5PlayM3U-v1.0.2-release.apk",
                  "size": 19500000
                }
              ]
            }
        """.trimIndent()

        val info = AppUpdateManager.parseLatestReleaseJson(sampleJson, currentVersion = "1.0.0")
        assertTrue(info.isNewerAvailable)
        assertEquals("v1.0.2", info.tagName)
        assertEquals("1.0.2", info.versionName)
        assertEquals("J5PlayM3U-v1.0.2-release.apk", info.apkFileName)
        assertEquals(19_500_000L, info.apkSizeBytes)
        assertTrue(info.apkDownloadUrl!!.endsWith("release.apk"))
    }

    @Test
    fun reportsNotNewerWhenAlreadyOnSameOrHigherVersion() {
        val sampleJson = """
            {
              "tag_name": "v1.0.0",
              "name": "Initial",
              "body": "",
              "html_url": "https://github.com/phongthep-11/5PlayM3U/releases/tag/v1.0.0",
              "assets": []
            }
        """.trimIndent()

        val info = AppUpdateManager.parseLatestReleaseJson(sampleJson, currentVersion = "1.0.0")
        assertFalse(info.isNewerAvailable)
        assertNull(info.apkDownloadUrl)
    }

    @Test
    fun enforcesHttpsDownloadUrls() {
        assertTrue(AppUpdateManager.isHttpsUrl("https://github.com/phongthep-11/5PlayM3U/releases/download/v1.1.1/app.apk"))
        assertFalse(AppUpdateManager.isHttpsUrl("http://example.com/app.apk"))
        assertFalse(AppUpdateManager.isHttpsUrl("file:///sdcard/app.apk"))
        assertFalse(AppUpdateManager.isHttpsUrl(null))
    }
}
