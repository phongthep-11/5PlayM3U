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

    @Test
    fun extractsRegistrableDomainsIncludingMultiPartThaiTlds() {
        assertEquals("youtube.com", WebAdBlocker.extractRegistrableDomain("m.youtube.com"))
        assertEquals("thaipbs.or.th", WebAdBlocker.extractRegistrableDomain("www.thaipbs.or.th"))
        assertEquals("google.co.th", WebAdBlocker.extractRegistrableDomain("maps.google.co.th"))
        assertEquals("viu.com", WebAdBlocker.extractRegistrableDomain("www.viu.com"))
    }

    @Test
    fun redirectShieldBlocksPopUndersWhileAllowingSameSiteSearchAndApprovedHosts() {
        // Same-site movie episode navigation is allowed
        assertFalse(
            WebAdBlocker.shouldBlockNavigationRedirect(
                currentPageUrl = "https://www.mymoviesite.example/movie-1",
                targetUrl = "https://cdn.mymoviesite.example/movie-1/ep-2",
                hasUserGesture = true,
                isRedirect = false,
                shieldEnabled = true
            )
        )
        // Cross-domain ad/pop-under hijack on Play tap is blocked
        assertTrue(
            WebAdBlocker.shouldBlockNavigationRedirect(
                currentPageUrl = "https://www.mymoviesite.example/movie-1",
                targetUrl = "https://trk.popads.net/click?id=999",
                hasUserGesture = true,
                isRedirect = false,
                shieldEnabled = true
            )
        )
        // Cross-domain script redirect while watching is blocked
        assertTrue(
            WebAdBlocker.shouldBlockNavigationRedirect(
                currentPageUrl = "https://www.mymoviesite.example/movie-1",
                targetUrl = "https://random-promo-site.xyz/offer",
                hasUserGesture = false,
                isRedirect = false,
                shieldEnabled = true
            )
        )
        // Clicking a Google search result to open a movie site is allowed
        assertFalse(
            WebAdBlocker.shouldBlockNavigationRedirect(
                currentPageUrl = "https://www.google.com/search?q=movies",
                targetUrl = "https://www.mymoviesite.example/watch",
                hasUserGesture = true,
                isRedirect = false,
                shieldEnabled = true
            )
        )
        // Explicitly user-approved host bypasses block
        assertFalse(
            WebAdBlocker.shouldBlockNavigationRedirect(
                currentPageUrl = "https://www.mymoviesite.example/movie-1",
                targetUrl = "https://partner-player.example/embed/123",
                hasUserGesture = true,
                isRedirect = false,
                shieldEnabled = true,
                explicitlyAllowedHost = "partner-player.example"
            )
        )
        // Disabled shield allows navigation
        assertFalse(
            WebAdBlocker.shouldBlockNavigationRedirect(
                currentPageUrl = "https://www.mymoviesite.example/movie-1",
                targetUrl = "https://random-promo-site.xyz/offer",
                hasUserGesture = false,
                isRedirect = true,
                shieldEnabled = false
            )
        )
    }

    @Test
    fun parsesCapturedHtml5ProgressAndGeneratesCinemaJs() {
        val (pos, dur) = WebAdBlocker.parseCapturedProgress("\"{\\\"hasVideo\\\":true,\\\"pos\\\":2535,\\\"dur\\\":7200}\"")
        assertEquals(2535L, pos)
        assertEquals(7200L, dur)

        val (zeroPos, zeroDur) = WebAdBlocker.parseCapturedProgress("null")
        assertEquals(0L, zeroPos)
        assertEquals(0L, zeroDur)

        assertTrue(WebAdBlocker.cinemaSeekJs(-10).contains("-10"))
        assertTrue(WebAdBlocker.cinemaSetPlaybackRateJs(1.5f).contains("1.5"))
        assertTrue(WebAdBlocker.cinemaSetFitModeJs("cover").contains("object-fit: cover"))
        assertTrue(WebAdBlocker.resumeVideoAtJs(180L).contains("var target = 180"))
        assertFalse(WebAdBlocker.shouldBlock("https://edge.bilivideo.com/chunk.m4s", isMainFrame = false))
    }
}
