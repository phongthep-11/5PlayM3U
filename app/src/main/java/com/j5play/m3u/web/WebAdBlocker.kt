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
        "chartboost.com",
        "popunder.net",
        "hilltopads.net",
        "clickadu.com",
        "admaven.com",
        "pushame.com",
        "juicyads.com",
        "trafficstars.com",
        "propellerclick.com",
        "onclickalgo.com",
        "monetag.com",
        "a-ads.com",
        "profitablegatecpm.com",
        "highperformanceformat.com",
        "realsrv.com",
        "tsyndicate.com",
        "histats.com",
        "acscdn.com",
        "dtscout.com",
        "adskeeper.com"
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
     * Never block core video streaming CDNs or legal movie portals.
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
        "nflximg.com",
        "viu.com",
        "iq.com",
        "iqiyi.com",
        "wetv.vip",
        "bilibili.tv",
        "bilivideo.com",
        "trueid.net",
        "plex.tv",
        "plex.direct",
        "akamaihd.net",
        "cloudfront.net",
        "fastly.net"
    )

    private val searchEngineDomains: Set<String> = setOf(
        "google.com",
        "google.co.th",
        "bing.com",
        "duckduckgo.com",
        "yahoo.com"
    )

    private val trustedNavigationDestinations: Set<String> = setOf(
        "google.com",
        "google.co.th",
        "youtube.com",
        "youtu.be",
        "facebook.com",
        "apple.com",
        "line.me",
        "viu.com",
        "iq.com",
        "iqiyi.com",
        "wetv.vip",
        "bilibili.tv",
        "trueid.net",
        "plex.tv",
        "spotify.com",
        "twitch.tv",
        "tiktok.com",
        "thaipbs.or.th",
        "ch3plus.com"
    )

    private val multiPartTlds: Set<String> = setOf(
        "co.th", "or.th", "ac.th", "go.th", "in.th", "mi.th", "net.th",
        "co.uk", "org.uk", "com.sg", "co.jp", "com.au", "co.kr", "com.tw", "com.hk"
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
     * Extracts the registrable domain (e.g. "m.youtube.com" -> "youtube.com",
     * "www.thaipbs.or.th" -> "thaipbs.or.th") so same-site navigation stays smooth.
     */
    fun extractRegistrableDomain(host: String): String {
        val clean = host.lowercase().trim().trimEnd('.')
        val parts = clean.split('.').filter { it.isNotBlank() }
        if (parts.size <= 2) return clean
        val lastTwo = "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
        return if (lastTwo in multiPartTlds && parts.size >= 3) {
            "${parts[parts.size - 3]}.$lastTwo"
        } else {
            lastTwo
        }
    }

    fun extractHost(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return try {
            URI(url.trim()).host?.lowercase()?.trimEnd('.')
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Movie Redirect Shield: stops pop-under ad jumps and cross-domain redirects triggered when
     * tapping Play on online movie sites, while allowing same-site navigation, search results,
     * OAuth/SSO sign-ins, and any host explicitly approved by the user.
     */
    fun shouldBlockNavigationRedirect(
        currentPageUrl: String?,
        targetUrl: String?,
        hasUserGesture: Boolean,
        isRedirect: Boolean,
        shieldEnabled: Boolean,
        explicitlyAllowedHost: String? = null
    ): Boolean {
        if (!shieldEnabled || targetUrl.isNullOrBlank()) return false
        val targetHost = extractHost(targetUrl) ?: return false

        if (!explicitlyAllowedHost.isNullOrBlank() &&
            extractRegistrableDomain(targetHost) == extractRegistrableDomain(explicitlyAllowedHost)
        ) {
            return false
        }

        // Known pop-under / ad redirect networks are always blocked.
        if (matchesAnySuffix(targetHost, blockedDomains)) return true

        val currentHost = extractHost(currentPageUrl) ?: return false
        if (extractRegistrableDomain(currentHost) == extractRegistrableDomain(targetHost)) {
            return false
        }

        // Leaving a search engine via a user tap is normal browsing.
        if (hasUserGesture && !isRedirect && matchesAnySuffix(currentHost, searchEngineDomains)) {
            return false
        }

        // Trusted SSO login & streaming destinations on explicit user tap.
        if (hasUserGesture && !isRedirect && matchesAnySuffix(targetHost, trustedNavigationDestinations)) {
            return false
        }

        // Block unexpected cross-domain jumps / server redirects / invisible play-overlay hijacks.
        return true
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
     * Blocks JS window.open pop-unders and removes invisible click-jacking ad overlays
     * frequently placed on top of online movie players.
     */
    fun installPopupAndOverlayShieldJs(blockPopups: Boolean): String = """
        (function() {
          try {
            window.__j5BlockPopups = ${if (blockPopups) "true" else "false"};
            if (!window.__j5PopupTrapInstalled) {
              window.__j5PopupTrapInstalled = true;
              var origOpen = window.open;
              window.open = function() {
                if (window.__j5BlockPopups) {
                  return null;
                }
                return origOpen ? origOpen.apply(window, arguments) : null;
              };
            }
            if (window.__j5BlockPopups) {
              document.querySelectorAll('a[target="_blank"]').forEach(function(a) {
                try {
                  var st = window.getComputedStyle(a);
                  var r = a.getBoundingClientRect();
                  var isOverlay = (st.position === 'fixed' || st.position === 'absolute') &&
                    r.width >= window.innerWidth * 0.65 &&
                    r.height >= window.innerHeight * 0.45 &&
                    (!a.textContent || a.textContent.trim().length === 0);
                  if (isOverlay) {
                    a.style.display = 'none';
                    a.style.pointerEvents = 'none';
                  }
                } catch(e) {}
              });
            }
          } catch(e) {}
        })();
    """.trimIndent()

    private const val FIND_ACTIVE_VIDEO_JS = """
        function __j5FindPrimaryVideo() {
          var candidates = [];
          function collect(doc) {
            if (!doc) return;
            try {
              doc.querySelectorAll('video').forEach(function(v) { candidates.push(v); });
              doc.querySelectorAll('iframe').forEach(function(f) {
                try {
                  if (f.contentDocument) collect(f.contentDocument);
                } catch(e) {}
              });
            } catch(e) {}
          }
          collect(document);
          if (candidates.length === 0) return null;
          var best = candidates[0];
          var bestScore = -1;
          candidates.forEach(function(v) {
            var r = v.getBoundingClientRect();
            var area = Math.max(0, r.width * r.height);
            var score = area + (v.paused ? 0 : 10000000) + (v.readyState >= 2 ? 500000 : 0);
            if (score > bestScore) { bestScore = score; best = v; }
          });
          return best;
        }
    """

    /**
     * Seeks the primary HTML5 movie video forward or backward by `deltaSeconds`.
     */
    fun cinemaSeekJs(deltaSeconds: Int): String = """
        (function() {
          try {
            $FIND_ACTIVE_VIDEO_JS
            var v = __j5FindPrimaryVideo();
            if (!v) return false;
            var dur = isFinite(v.duration) && v.duration > 0 ? v.duration : 1e9;
            var next = Math.max(0, Math.min(dur, (v.currentTime || 0) + ($deltaSeconds)));
            v.currentTime = next;
            return true;
          } catch(e) { return false; }
        })();
    """.trimIndent()

    /**
     * Toggles Play / Pause on the primary HTML5 video element.
     */
    fun cinemaTogglePlayJs(): String = """
        (function() {
          try {
            $FIND_ACTIVE_VIDEO_JS
            var v = __j5FindPrimaryVideo();
            if (!v) return 'none';
            if (v.paused) { v.play(); return 'playing'; }
            else { v.pause(); return 'paused'; }
          } catch(e) { return 'none'; }
        })();
    """.trimIndent()

    /**
     * Sets HTML5 video playback speed (0.75x - 2.0x).
     */
    fun cinemaSetPlaybackRateJs(rate: Float): String {
        val safeRate = rate.coerceIn(0.5f, 2.5f)
        return """
            (function() {
              try {
                $FIND_ACTIVE_VIDEO_JS
                var v = __j5FindPrimaryVideo();
                if (!v) return false;
                v.playbackRate = $safeRate;
                return true;
              } catch(e) { return false; }
            })();
        """.trimIndent()
    }

    /**
     * Changes HTML5 video object-fit (contain / cover / fill) to crop black cinema bars on EV displays.
     */
    fun cinemaSetFitModeJs(cssObjectFit: String): String {
        val safeFit = when (cssObjectFit) {
            "cover", "fill", "contain" -> cssObjectFit
            else -> "contain"
        }
        return """
            (function() {
              try {
                function applyFit(doc) {
                  if (!doc) return;
                  var st = doc.getElementById('j5-cinema-fit-style');
                  if (!st) {
                    st = doc.createElement('style');
                    st.id = 'j5-cinema-fit-style';
                    (doc.head || doc.documentElement).appendChild(st);
                  }
                  st.textContent = 'video, body.j5-immersive-video .j5-fs-target video { object-fit: $safeFit !important; }';
                  doc.querySelectorAll('iframe').forEach(function(f) {
                    try { if (f.contentDocument) applyFit(f.contentDocument); } catch(e) {}
                  });
                }
                applyFit(document);
                return true;
              } catch(e) { return false; }
            })();
        """.trimIndent()
    }

    /**
     * Reads current playback position and total duration (in seconds) of the active HTML5 video
     * for 1-tap "Continue Watching" bookmarking.
     */
    fun capturePlaybackProgressJs(): String = """
        (function() {
          try {
            $FIND_ACTIVE_VIDEO_JS
            var v = __j5FindPrimaryVideo();
            if (!v) return JSON.stringify({hasVideo: false, pos: 0, dur: 0});
            var pos = isFinite(v.currentTime) ? Math.floor(v.currentTime) : 0;
            var dur = isFinite(v.duration) && v.duration > 0 ? Math.floor(v.duration) : 0;
            return JSON.stringify({hasVideo: true, pos: pos, dur: dur});
          } catch(e) {
            return JSON.stringify({hasVideo: false, pos: 0, dur: 0});
          }
        })();
    """.trimIndent()

    /**
     * Parses the JSON string literal returned by `WebView.evaluateJavascript(capturePlaybackProgressJs())`
     * into `(positionSeconds, durationSeconds)`.
     */
    fun parseCapturedProgress(rawJsResult: String?): Pair<Long, Long> {
        if (rawJsResult.isNullOrBlank() || rawJsResult == "null") return 0L to 0L
        return try {
            val trimmed = rawJsResult.trim()
            val unwrapped = if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
                org.json.JSONTokener(trimmed).nextValue() as? String ?: trimmed
            } else {
                trimmed
            }
            val obj = org.json.JSONObject(unwrapped)
            val pos = obj.optLong("pos", 0L).coerceAtLeast(0L)
            val dur = obj.optLong("dur", 0L).coerceAtLeast(0L)
            pos to dur
        } catch (_: Exception) {
            0L to 0L
        }
    }

    /**
     * Automatically seeks the primary HTML5 video to `targetSeconds` once metadata loads
     * when opening a saved Continue Watching movie/episode.
     */
    fun resumeVideoAtJs(targetSeconds: Long): String {
        val safeSec = targetSeconds.coerceAtLeast(0L)
        if (safeSec <= 0L) return "(function(){})();"
        return """
            (function() {
              try {
                $FIND_ACTIVE_VIDEO_JS
                var target = $safeSec;
                var done = false;
                var tries = 0;
                function trySeek() {
                  if (done) return;
                  tries++;
                  var v = __j5FindPrimaryVideo();
                  if (v && v.readyState >= 1) {
                    var dur = isFinite(v.duration) && v.duration > 0 ? v.duration : 1e9;
                    v.currentTime = Math.min(target, Math.max(0, dur - 2));
                    done = true;
                    return;
                  }
                  if (tries < 25) {
                    setTimeout(trySeek, 600);
                  }
                }
                trySeek();
              } catch(e) {}
            })();
        """.trimIndent()
    }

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
