package com.j5play.m3u.web

import java.net.URI
import java.net.URLEncoder

/**
 * Lightweight O(1) domain-suffix web ad/tracker filter for WebView subresources,
 * plus safe YouTube search & immersive fullscreen JS helpers.
 */
object WebAdBlocker {

    private val blockedDomains: Set<String> = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "adservice.google.co.th",
        "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com",
        "google-analytics.com",
        "ads.youtube.com",
        "adclick.g.doubleclick.net",
        "taboola.com",
        "outbrain.com",
        "mgid.com",
        "revcontent.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "adnxs.com",
        "criteo.com",
        "criteo.net",
        "amazon-adsystem.com",
        "openx.net",
        "pubmatic.com",
        "rubiconproject.com",
        "moatads.com",
        "adroll.com",
        "adsrvr.org",
        "zedo.com",
        "exoclick.com",
        "trafficjunky.net",
        "scorecardresearch.com",
        "quantserve.com",
        "ads.yahoo.com",
        "advertising.com",
        "smartadserver.com",
        "casalemedia.com",
        "yieldmo.com",
        "sharethrough.com",
        "bidswitch.net",
        "teads.tv",
        "inmobi.com",
        "unityads.unity3d.com",
        "applovin.com",
        "vungle.com",
        "chartboost.com"
    )

    private val blockedPathPatterns: List<String> = listOf(
        "/pagead/",
        "/pcs/activeview",
        "/ptracking",
        "/api/stats/ads",
        "/get_midroll_info",
        "/ad_break",
        "/popunder",
        "/banner_ad"
    )

    /**
     * Never block core video streaming CDNs or primary page documents.
     */
    private val protectedHosts: Set<String> = setOf(
        "googlevideo.com",
        "ytimg.com",
        "ggpht.com",
        "googleusercontent.com"
    )

    fun shouldBlock(url: String?, isMainFrame: Boolean): Boolean {
        if (isMainFrame || url.isNullOrBlank()) return false
        val uri = try {
            URI(url)
        } catch (_: Exception) {
            return false
        }
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        if (matchesAnySuffix(host, protectedHosts)) return false
        if (matchesAnySuffix(host, blockedDomains)) return true

        val path = uri.rawPath?.lowercase() ?: ""
        return blockedPathPatterns.any { path.contains(it) }
    }

    internal fun matchesAnySuffix(host: String, domains: Set<String>): Boolean {
        var current = host
        while (true) {
            if (current in domains) return true
            val dot = current.indexOf('.')
            if (dot < 0 || dot == current.lastIndex) return false
            current = current.substring(dot + 1)
        }
    }

    /**
     * Builds a YouTube mobile search URL from a user's Thai/English query.
     */
    fun buildYouTubeSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return "https://m.youtube.com/results?search_query=$encoded"
    }

    /**
     * Resolves free-form user input into either a direct URL (if it looks like a URL/domain)
     * or a YouTube search URL (if the user typed plain keywords).
     */
    fun resolveUrlOrYouTubeSearch(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return "https://m.youtube.com"
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        val looksLikeDomain = !trimmed.contains(' ') &&
            trimmed.contains('.') &&
            trimmed.substringAfterLast('.').length >= 2
        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            buildYouTubeSearchUrl(trimmed)
        }
    }

    /**
     * Lightweight cosmetic CSS script to hide common banner ad containers
     * and support clean theater/immersive video fullscreen on Android Auto WebView.
     */
    fun cosmeticAdCleanJs(): String = """
        (function() {
          try {
            if (!document.getElementById('j5-adclean-style')) {
              var st = document.createElement('style');
              st.id = 'j5-adclean-style';
              st.textContent = [
                '.adsbygoogle, ins.adsbygoogle, iframe[id^="google_ads"], div[id^="div-gpt-ad"],',
                'ytm-promoted-sparkles-web-renderer, ytm-promoted-video-renderer, .ad-showing .ytp-ad-overlay-container,',
                '[class*="ad-banner"], [id*="ad-banner"], .taboola-container, .OUTBRAIN {',
                '  display: none !important;',
                '}'
              ].join('\n');
              (document.head || document.documentElement).appendChild(st);
            }
          } catch(e) {}
        })();
    """.trimIndent()

    /**
     * Injects a lightweight toggleable immersive-video stylesheet + auto-fullscreen hook
     * so YouTube / HTML5 <video> fills the car display cleanly without breaking WebView controls.
     */
    fun installVideoFullscreenHelperJs(autoFullscreen: Boolean): String = """
        (function() {
          try {
            if (!document.getElementById('j5-fs-style')) {
              var st = document.createElement('style');
              st.id = 'j5-fs-style';
              st.textContent = [
                'body.j5-immersive-video { overflow: hidden !important; background: #000 !important; }',
                'body.j5-immersive-video .j5-fs-target {',
                '  position: fixed !important; inset: 0 !important; width: 100vw !important; height: 100vh !important;',
                '  max-width: 100vw !important; max-height: 100vh !important; z-index: 2147483640 !important;',
                '  background: #000 !important; object-fit: contain !important;',
                '}'
              ].join('\n');
              (document.head || document.documentElement).appendChild(st);
            }

            window.__j5FindVideoContainer = function() {
              var ytPlayer = document.querySelector('#player-container-id, #movie_player, .html5-video-player');
              if (ytPlayer) return ytPlayer;
              return document.querySelector('video');
            };

            window.__j5SetImmersiveFullscreen = function(enable) {
              var target = window.__j5FindVideoContainer();
              document.querySelectorAll('.j5-fs-target').forEach(function(el) {
                el.classList.remove('j5-fs-target');
              });
              if (enable && target) {
                target.classList.add('j5-fs-target');
                document.body.classList.add('j5-immersive-video');
                return true;
              } else {
                document.body.classList.remove('j5-immersive-video');
                return false;
              }
            };

            window.__j5ToggleImmersiveFullscreen = function() {
              var active = document.body.classList.contains('j5-immersive-video');
              return window.__j5SetImmersiveFullscreen(!active);
            };

            window.__j5AutoFsEnabled = ${if (autoFullscreen) "true" else "false"};

            if (!window.__j5VideoHookInstalled) {
              window.__j5VideoHookInstalled = true;
              document.addEventListener('play', function(ev) {
                if (!window.__j5AutoFsEnabled) return;
                if (ev.target && ev.target.tagName === 'VIDEO') {
                  var isWatchPage = location.hostname.indexOf('youtube.com') === -1 ||
                    location.pathname.indexOf('/watch') === 0 ||
                    location.pathname.indexOf('/shorts') === 0;
                  if (isWatchPage && !document.body.classList.contains('j5-immersive-video')) {
                    window.__j5SetImmersiveFullscreen(true);
                    if (window.J5CarBridge && window.J5CarBridge.onFullscreenChanged) {
                      window.J5CarBridge.onFullscreenChanged(true);
                    }
                  }
                }
              }, true);
            }
          } catch(e) {}
        })();
    """.trimIndent()
}
