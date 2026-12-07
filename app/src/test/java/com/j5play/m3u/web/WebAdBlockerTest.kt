package com.j5play.m3u.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebAdBlockerTest {

    @Test
    fun blocksKnownAdDomainsAndSubdomainsForSubresources() {
        assertTrue(WebAdBlocker.shouldBlock("https://googleads.g.doubleclick.net/pagead/ads?id=1", isMainFrame = false))
        assertTrue(WebAdBlocker.shouldBlock("https://cdn.taboola.com/libtrc/feed.js", isMainFrame = false))
        assertTrue(WebAdBlocker.shouldBlock("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", isMainFrame = false))
        assertTrue(WebAdBlocker.shouldBlock("https://example.com/api/stats/ads?v=1", isMainFrame = false))
    }

    @Test
    fun neverBlocksMainFrameOrCoreYouTubeVideoStreams() {
        assertFalse(WebAdBlocker.shouldBlock("https://doubleclick.net/", isMainFrame = true))
        assertFalse(WebAdBlocker.shouldBlock("https://rr1---sn-abc.googlevideo.com/videoplayback?id=123", isMainFrame = false))
        assertFalse(WebAdBlocker.shouldBlock("https://i.ytimg.com/vi/abc/hqdefault.jpg", isMainFrame = false))
        assertFalse(WebAdBlocker.shouldBlock("https://m.youtube.com/watch?v=dQw4w9WgXcQ", isMainFrame = false))
    }

    @Test
    fun buildsYouTubeSearchUrlForThaiAndEnglishQueries() {
        val url = WebAdBlocker.buildYouTubeSearchUrl("รีวิว JAECOO 5 EV")
        assertTrue(url.startsWith("https://m.youtube.com/results?search_query="))
        assertTrue(url.contains("JAECOO+5+EV"))
    }

    @Test
    fun resolvesDirectUrlsVersusPlainKeywordSearches() {
        assertEquals("https://m.youtube.com", WebAdBlocker.resolveUrlOrYouTubeSearch("m.youtube.com"))
        assertEquals("http://192.168.1.5/live.m3u8", WebAdBlocker.resolveUrlOrYouTubeSearch("http://192.168.1.5/live.m3u8"))
        assertEquals("http://192.168.1.5:8080/tv", WebAdBlocker.resolveUrlOrYouTubeSearch("192.168.1.5:8080/tv"))
        val search = WebAdBlocker.resolveUrlOrYouTubeSearch("เพลงขับรถ ชิลๆ")
        assertTrue(search.startsWith("https://m.youtube.com/results?search_query="))
    }

    @Test
    fun fullscreenHelperGuardsAgainstPortraitBlackHalf() {
        val js = WebAdBlocker.installVideoFullscreenHelperJs(autoFullscreen = true)
        assertTrue(js.contains("__j5IsLandscapeViewport"))
        assertTrue(js.contains("addEventListener('resize'"))
        assertTrue(js.contains("__j5ExitImmersiveFullscreen"))
        assertTrue(js.contains("watch-video--player-view"))
    }

    @Test
    fun neverBlocksNetflixStreamingCdnHosts() {
        assertFalse(WebAdBlocker.shouldBlock("https://ipv4-c001.1.nflxvideo.net/range/123", isMainFrame = false))
        assertFalse(WebAdBlocker.shouldBlock("https://assets.nflxext.com/ffe/siteui/player.js", isMainFrame = false))
        assertFalse(WebAdBlocker.shouldBlock("https://occ-0-1.1.nflxso.net/dnm/api/v6/poster.jpg", isMainFrame = false))
    }

    @Test
    fun allowsGeolocationOnlyForTrustedHttpsMapOrigins() {
        assertTrue(WebAdBlocker.isTrustedLocationOrigin("https://www.google.com"))
        assertTrue(WebAdBlocker.isTrustedLocationOrigin("https://maps.google.co.th"))
        assertTrue(WebAdBlocker.isTrustedLocationOrigin("https://www.openstreetmap.org"))
        assertFalse(WebAdBlocker.isTrustedLocationOrigin("http://www.google.com"))
        assertFalse(WebAdBlocker.isTrustedLocationOrigin("https://evil-google.com"))
        assertFalse(WebAdBlocker.isTrustedLocationOrigin("https://ad.doubleclick.net"))
        assertFalse(WebAdBlocker.isTrustedLocationOrigin(""))
        assertFalse(WebAdBlocker.isTrustedLocationOrigin(null))
    }

    @Test
    fun buildsPerPaneMuteJsForBothMutedAndUnmutedStates() {
        val muteJs = WebAdBlocker.applyPaneMuteJs(muted = true)
        assertTrue(muteJs.contains("window.__j5PaneMuted = true"))
        assertTrue(muteJs.contains("__j5MuteGuardInstalled"))
        assertTrue(muteJs.contains("MutationObserver"))

        val unmuteJs = WebAdBlocker.applyPaneMuteJs(muted = false)
        assertTrue(unmuteJs.contains("window.__j5PaneMuted = false"))
    }
}
