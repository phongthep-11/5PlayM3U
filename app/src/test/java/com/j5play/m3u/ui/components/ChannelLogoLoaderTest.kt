package com.j5play.m3u.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelLogoLoaderTest {

    @Test
    fun normalizesHttpAndHttpsLogoUrlsOnly() {
        assertEquals("https://cdn.example.com/logo.png", ChannelLogoLoader.normalizeUrl("  https://cdn.example.com/logo.png  "))
        assertEquals("http://cdn.example.com/logo.png", ChannelLogoLoader.normalizeUrl("http://cdn.example.com/logo.png"))
        assertNull(ChannelLogoLoader.normalizeUrl(""))
        assertNull(ChannelLogoLoader.normalizeUrl("   "))
        assertNull(ChannelLogoLoader.normalizeUrl("ftp://cdn.example.com/logo.png"))
        assertNull(ChannelLogoLoader.normalizeUrl("file:///sdcard/logo.png"))
        assertNull(ChannelLogoLoader.normalizeUrl(null))
    }

    @Test
    fun downsamplesLargeSquareAndWideOrTallBannerLogos() {
        assertEquals(4, ChannelLogoLoader.computeSampleSize(512, 512, targetPx = 128))
        assertEquals(4, ChannelLogoLoader.computeSampleSize(1000, 80, targetPx = 128))
        assertEquals(4, ChannelLogoLoader.computeSampleSize(80, 1000, targetPx = 128))
        assertEquals(2, ChannelLogoLoader.computeSampleSize(256, 128, targetPx = 128))
        assertEquals(1, ChannelLogoLoader.computeSampleSize(120, 80, targetPx = 128))
        assertEquals(1, ChannelLogoLoader.computeSampleSize(0, 0, targetPx = 128))
    }

    @Test
    fun expiresFailedLogoCooldownAfterTtl() {
        val failedAt = 100_000L
        assertFalse(ChannelLogoLoader.isFailureCooldownActive(null, nowMillis = failedAt))
        assertTrue(ChannelLogoLoader.isFailureCooldownActive(failedAt, nowMillis = failedAt + 1_000L))
        assertTrue(
            ChannelLogoLoader.isFailureCooldownActive(
                failedAt,
                nowMillis = failedAt + ChannelLogoLoader.FAILURE_RETRY_COOLDOWN_MS - 1L
            )
        )
        assertFalse(
            ChannelLogoLoader.isFailureCooldownActive(
                failedAt,
                nowMillis = failedAt + ChannelLogoLoader.FAILURE_RETRY_COOLDOWN_MS
            )
        )
    }
}
