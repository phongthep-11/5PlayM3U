package com.j5play.m3u.web

import java.net.URI
import java.net.URLEncoder

/**
 * Lightweight O(1) domain-suffix web ad/tracker filter for WebView subresources,
 * plus safe YouTube search & immersive fullscreen JS helpers.
 */
object WebAdBlocker {

    private val ipv4HostRegex = Regex("""^\d{1,3}(\.\d{1,3}){3}(:\d+)?(/.*)?$""")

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
     * Never block core video streaming CDNs (YouTube, Netflix) or primary page documents.
     */
    private val protectedHosts: Set<String> = setOf(
        "googlevideo.com",
        "ytimg.com",
        "ggpht.com",
        "googleusercontent.com",
        "netflix.com",
        "nflxvideo.net",
        "nflxso.net",
        "nflxext.com",
        "nflximg.net",
        "nflximg.com"
    )

    /**
     * HTTPS map & navigation origins permitted to request WebView Geolocation (GPS).
     */
    private val trustedLocationDomains: Set<String> = setOf(
        "google.com",
        "google.co.th",
        "openstreetmap.org",
        "waze.com",
        "here.com",
        "longdo.com",
        "bing.com"
    )

    fun isTrustedLocationOrigin(origin: String?): Boolean {
        if (origin.isNullOrBlank()) return false
        val uri = try {
            URI(origin.trim())
        } catch (_: Exception) {
            return false
        }
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        return matchesAnySuffix(host, trustedLocationDomains)
    }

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
     * Resolves free-form user input into either a direct URL (if it looks like a URL/domain/IP)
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
        if (ipv4HostRegex.matches(trimmed)) {
            return "http://$trimmed"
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
     * Lightweight cosmetic CSS script to hide common banner ad containers.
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
     * with SPA navigation cleanup so YouTube back navigation never leaves a stuck overlay.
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
                '  background: #000 !important; display: flex !important; align-items: center !important;',
                '  justify-content: center !important; margin: 0 !important; padding: 0 !important;',
                '}',
                'body.j5-immersive-video .j5-fs-target video {',
                '  width: 100% !important; height: 100% !important; max-width: 100vw !important; max-height: 100vh !important;',
                '  object-fit: contain !important;',
                '}'
              ].join('\n');
              (document.head || document.documentElement).appendChild(st);
            }

            window.__j5IsYouTubeWatchPage = function() {
              return location.hostname.indexOf('youtube.com') === -1 ||
                location.pathname.indexOf('/watch') === 0 ||
                location.pathname.indexOf('/shorts') === 0;
            };

            // Avoid turning the bottom half of a tall portrait screen (e.g. JAECOO 5 EV single-pane)
            // into an empty black void when playing 16:9 videos; allow auto-fullscreen in landscape
            // viewports (including the ~16:9 top pane of Dual Split View!).
            window.__j5IsLandscapeViewport = function() {
              return window.innerWidth >= (window.innerHeight * 0.92);
            };

            window.__j5FindVideoContainer = function() {
              var ytPlayer = document.querySelector('#player-container-id, #movie_player, .html5-video-player');
              if (ytPlayer) return ytPlayer;
              var nfPlayer = document.querySelector('.watch-video--player-view, [data-uia="video-canvas"]');
              if (nfPlayer) return nfPlayer;
              return document.querySelector('video');
            };

            window.__j5IsImmersiveFullscreen = function() {
              return document.body && document.body.classList.contains('j5-immersive-video');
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
                if (document.body) {
                  document.body.classList.remove('j5-immersive-video');
                }
                return false;
              }
            };

            window.__j5ExitImmersiveFullscreen = function() {
              var wasActive = window.__j5IsImmersiveFullscreen();
              window.__j5SetImmersiveFullscreen(false);
              if (wasActive && window.J5CarBridge && window.J5CarBridge.onFullscreenChanged) {
                window.J5CarBridge.onFullscreenChanged(false);
              }
              return wasActive;
            };

            window.__j5ToggleImmersiveFullscreen = function() {
              var active = window.__j5IsImmersiveFullscreen();
              return window.__j5SetImmersiveFullscreen(!active);
            };

            window.__j5AutoFsEnabled = ${if (autoFullscreen) "true" else "false"};

            if (!window.__j5VideoHookInstalled) {
              window.__j5VideoHookInstalled = true;
              document.addEventListener('play', function(ev) {
                if (!window.__j5AutoFsEnabled) return;
                if (ev.target && ev.target.tagName === 'VIDEO') {
                  if (window.__j5IsYouTubeWatchPage() &&
                      window.__j5IsLandscapeViewport() &&
                      !window.__j5IsImmersiveFullscreen()) {
                    var ok = window.__j5SetImmersiveFullscreen(true);
                    if (ok && window.J5CarBridge && window.J5CarBridge.onFullscreenChanged) {
                      window.J5CarBridge.onFullscreenChanged(true);
                    }
                  }
                }
              }, true);

              var cleanupOnNav = function() {
                if (!window.__j5IsYouTubeWatchPage() && window.__j5IsImmersiveFullscreen()) {
                  window.__j5ExitImmersiveFullscreen();
                }
              };
              var cleanupOnResize = function() {
                if (!window.__j5IsLandscapeViewport() && window.__j5IsImmersiveFullscreen()) {
                  window.__j5ExitImmersiveFullscreen();
                }
              };
              window.addEventListener('popstate', cleanupOnNav);
              window.addEventListener('hashchange', cleanupOnNav);
              window.addEventListener('yt-navigate-start', cleanupOnNav);
              window.addEventListener('yt-navigate-finish', cleanupOnNav);
              window.addEventListener('resize', cleanupOnResize);
            }
          } catch(e) {}
        })();
    """.trimIndent()

    /**
     * Installs an idempotent per-pane HTML5 audio/video mute controller that keeps newly spawned
     * or SPA-navigated media elements muted while `window.__j5PaneMuted` is true, and immediately
     * applies the requested mute state to all current `<video>` and `<audio>` elements.
     */
    fun applyPaneMuteJs(muted: Boolean): String = """
        (function() {
          try {
            window.__j5PaneMuted = ${if (muted) "true" else "false"};
            window.__j5ApplyPaneMute = function() {
              var m = !!window.__j5PaneMuted;
              document.querySelectorAll('video,audio').forEach(function(el) {
                try {
                  if (el.muted !== m) el.muted = m;
                } catch(e) {}
              });
            };
            if (!window.__j5MuteGuardInstalled) {
              window.__j5MuteGuardInstalled = true;
              var enforce = function(ev) {
                if (!window.__j5PaneMuted) return;
                var t = ev && ev.target;
                if (t && (t.tagName === 'VIDEO' || t.tagName === 'AUDIO')) {
                  try { if (!t.muted) t.muted = true; } catch(e) {}
                }
              };
              document.addEventListener('play', enforce, true);
              document.addEventListener('loadedmetadata', enforce, true);
              document.addEventListener('volumechange', enforce, true);
              if (window.MutationObserver && document.documentElement) {
                var obs = new MutationObserver(function() {
                  if (window.__j5PaneMuted) window.__j5ApplyPaneMute();
                });
                obs.observe(document.documentElement, { childList: true, subtree: true });
              }
            }
            window.__j5ApplyPaneMute();
          } catch(e) {}
        })();
    """.trimIndent()
}
