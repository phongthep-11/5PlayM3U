package com.j5play.m3u.data

import java.net.URLDecoder
import java.util.UUID

/**
 * Robust IPTV M3U / M3U8 playlist parser supporting:
 * - Standard #EXTM3U / #EXTINF attributes (tvg-id, tvg-name, tvg-logo, group-title)
 * - #EXTGRP group tags
 * - #EXTVLCOPT:http-user-agent and http-referrer directives
 * - Inline Kodi/IPTV pipe headers (e.g. http://host/stream.m3u8|User-Agent=...&Referer=...)
 * - Direct HLS media playlists (#EXT-X-STREAM-INF / #EXT-X-TARGETDURATION)
 * - Plain URL lists without #EXTINF
 */
object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")

    fun parse(
        content: String,
        playlistId: String,
        sourceUrl: String? = null,
        fallbackName: String = "ช่องสตรีม"
    ): List<M3uChannel> {
        val normalized = content
            .removePrefix("\uFEFF")
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()

        if (normalized.isEmpty()) return emptyList()

        val lines = normalized.lines().map { it.trim() }.filter { it.isNotEmpty() }

        // Detect if the user pasted/loaded a direct HLS media/master stream (.m3u8)
        // instead of an IPTV channel list.
        val isDirectHlsManifest = lines.any {
            it.startsWith("#EXT-X-TARGETDURATION", ignoreCase = true) ||
                it.startsWith("#EXT-X-STREAM-INF", ignoreCase = true) ||
                it.startsWith("#EXT-X-MEDIA-SEQUENCE", ignoreCase = true)
        }
        if (isDirectHlsManifest && !sourceUrl.isNullOrBlank()) {
            val (cleanUrl, ua, ref) = extractInlineHeaders(sourceUrl)
            return listOf(
                M3uChannel(
                    id = stableId(playlistId, cleanUrl, 0),
                    playlistId = playlistId,
                    name = fallbackName,
                    url = cleanUrl,
                    group = "สตรีมตรง (HLS)",
                    userAgent = ua,
                    referrer = ref
                )
            )
        }

        val channels = mutableListOf<M3uChannel>()
        val urlOccurrences = mutableMapOf<String, Int>()
        var pendingName: String? = null
        var pendingGroup: String? = null
        var pendingLogo: String? = null
        var pendingTvgId: String? = null
        var pendingUserAgent: String? = null
        var pendingReferrer: String? = null

        fun resetPending() {
            pendingName = null
            pendingGroup = null
            pendingLogo = null
            pendingTvgId = null
            pendingUserAgent = null
            pendingReferrer = null
        }

        for (line in lines) {
            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> {
                    // Header line - ignore
                }

                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val body = line.substringAfter(":", "")
                    val commaIndex = findMetadataCommaIndex(body)
                    val metaPart = if (commaIndex >= 0) body.substring(0, commaIndex) else body
                    val titlePart = if (commaIndex >= 0) body.substring(commaIndex + 1).trim() else ""

                    val attrs = parseAttributes(metaPart)
                    pendingTvgId = attrs["tvg-id"]?.takeIf { it.isNotBlank() }
                    pendingLogo = attrs["tvg-logo"]?.takeIf { it.isNotBlank() }
                    val attrGroup = attrs["group-title"]?.takeIf { it.isNotBlank() }
                    if (attrGroup != null) {
                        pendingGroup = attrGroup
                    }
                    val attrName = attrs["tvg-name"]?.takeIf { it.isNotBlank() }
                    pendingName = titlePart.ifBlank { attrName }
                }

                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    val grp = line.substringAfter(":", "").trim()
                    if (grp.isNotBlank()) {
                        pendingGroup = grp
                    }
                }

                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substringAfter(":", "").trim()
                    when {
                        opt.startsWith("http-user-agent=", ignoreCase = true) -> {
                            pendingUserAgent = opt.substringAfter("=").trim().takeIf { it.isNotBlank() }
                        }

                        opt.startsWith("http-referrer=", ignoreCase = true) -> {
                            pendingReferrer = opt.substringAfter("=").trim().takeIf { it.isNotBlank() }
                        }
                    }
                }

                line.startsWith("#") -> {
                    // Ignore comments or other directives (#KODIPROP, etc.)
                }

                isSupportedStreamUrl(line) -> {
                    val (cleanUrl, inlineUa, inlineRef) = extractInlineHeaders(line)
                    val index = channels.size
                    val occurrence = urlOccurrences[cleanUrl] ?: 0
                    urlOccurrences[cleanUrl] = occurrence + 1
                    val name = pendingName?.takeIf { it.isNotBlank() }
                        ?: deriveNameFromUrl(cleanUrl, index + 1)

                    channels.add(
                        M3uChannel(
                            id = stableId(playlistId, cleanUrl, occurrence),
                            playlistId = playlistId,
                            name = name,
                            url = cleanUrl,
                            group = pendingGroup?.takeIf { it.isNotBlank() } ?: "ทั่วไป",
                            logoUrl = pendingLogo,
                            tvgId = pendingTvgId,
                            userAgent = inlineUa ?: pendingUserAgent,
                            referrer = inlineRef ?: pendingReferrer
                        )
                    )

                    resetPending()
                }

                else -> {
                    // Non-comment unsupported stream URL (e.g. udp://, rtmp://) — reset pending
                    // metadata so it never leaks into the next valid channel.
                    resetPending()
                }
            }
        }

        return channels
    }

    /**
     * Finds the comma separating #EXTINF attributes from the display name,
     * ignoring commas that appear inside quoted attribute values.
     */
    internal fun findMetadataCommaIndex(extInfBody: String): Int {
        var inDoubleQuotes = false
        var inSingleQuotes = false
        for (i in extInfBody.indices) {
            when (extInfBody[i]) {
                '"' -> if (!inSingleQuotes) inDoubleQuotes = !inDoubleQuotes
                '\'' -> if (!inDoubleQuotes) inSingleQuotes = !inSingleQuotes
                ',' -> if (!inDoubleQuotes && !inSingleQuotes) return i
            }
        }
        return -1
    }

    internal fun parseAttributes(metaPart: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        attrRegex.findAll(metaPart).forEach { match ->
            val key = match.groupValues[1].lowercase()
            val value = (match.groupValues[2].ifEmpty { match.groupValues[3] }).trim()
            result[key] = value
        }
        return result
    }

    internal fun extractInlineHeaders(rawUrl: String): Triple<String, String?, String?> {
        val pipeIndex = rawUrl.indexOf('|')
        if (pipeIndex < 0) return Triple(rawUrl.trim(), null, null)

        val cleanUrl = rawUrl.substring(0, pipeIndex).trim()
        val headerString = rawUrl.substring(pipeIndex + 1).trim()
        var userAgent: String? = null
        var referrer: String? = null

        headerString.split('&').forEach { pair ->
            val eqIdx = pair.indexOf('=')
            if (eqIdx > 0) {
                val key = pair.substring(0, eqIdx).trim().lowercase()
                val rawVal = pair.substring(eqIdx + 1).trim()
                val decoded = try {
                    URLDecoder.decode(rawVal, "UTF-8")
                } catch (_: Exception) {
                    rawVal
                }
                when (key) {
                    "user-agent" -> userAgent = decoded.takeIf { it.isNotBlank() }
                    "referer", "referrer" -> referrer = decoded.takeIf { it.isNotBlank() }
                }
            }
        }

        return Triple(cleanUrl, userAgent, referrer)
    }

    private fun isSupportedStreamUrl(line: String): Boolean {
        val lower = line.lowercase()
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("rtsp://")
    }

    private fun deriveNameFromUrl(url: String, fallbackIndex: Int): String {
        val withoutQuery = url.substringBefore('?').substringBefore('#').trimEnd('/')
        val segment = withoutQuery.substringAfterLast('/', "")
            .substringBeforeLast('.', "")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
        return if (segment.length in 2..40) segment else "ช่อง #$fallbackIndex"
    }

    private fun stableId(playlistId: String, url: String, occurrence: Int): String {
        val key = if (occurrence == 0) {
            "$playlistId|$url"
        } else {
            "$playlistId|$url#$occurrence"
        }
        return UUID.nameUUIDFromBytes(key.toByteArray(Charsets.UTF_8)).toString()
    }
}
