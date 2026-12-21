package com.j5play.m3u.voice

import com.j5play.m3u.data.BookmarkItem
import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.web.WebAdBlocker

sealed interface VoiceAction {
    data class OpenUrl(
        val url: String,
        val title: String,
        val desktopMode: Boolean = false
    ) : VoiceAction

    data class SearchYouTube(val query: String) : VoiceAction
    data class PlayChannel(val channel: M3uChannel) : VoiceAction
    data object OpenVideoLibrary : VoiceAction
    data object OpenServicesHub : VoiceAction
    data object OpenEvDashboard : VoiceAction
    data object OpenEvTripPlanner : VoiceAction
    data object OpenEvChargers : VoiceAction
    data object NextChannel : VoiceAction
    data object PreviousChannel : VoiceAction
    data object PausePlayback : VoiceAction
    data object ResumePlayback : VoiceAction
    data class SeekRelative(val deltaSeconds: Int) : VoiceAction
    data class SetFullscreen(val enabled: Boolean) : VoiceAction
    data class SetMute(val muted: Boolean) : VoiceAction
    data class SetSplitScreen(val enabled: Boolean) : VoiceAction
    data class SetNightDimmer(val enabled: Boolean) : VoiceAction
    data class SetSleepTimer(val minutes: Int) : VoiceAction
    data object SaveContinueWatching : VoiceAction
    data object Reload : VoiceAction
}

/**
 * Deterministic Thai + English voice command parser for J5PlayM3U Car Browser & IPTV.
 * Supports natural spoken phrases such as "เปิด YouTube", "เปิดยูทูป รีวิว JAECOO 5",
 * "เปิด Viu", "หาสถานีชาร์จ", "เปิดช่อง 33", "แบ่ง 2 จอ", "ลดแสงกลางคืน",
 * and "ตั้งเวลาปิด 30 นาที".
 */
object VoiceCommandParser {

    private data class PortalAlias(
        val title: String,
        val url: String,
        val desktopMode: Boolean = false,
        val aliases: List<String>
    )

    private val portalAliases = listOf(
        PortalAlias("YT Music", "https://music.youtube.com", false, listOf("youtube music", "yt music", "ยูทูปมิวสิค", "ยูทูป มิวสิค", "ยูทูบมิวสิค", "ยูทูบ มิวสิค")),
        PortalAlias("Google Maps", "https://www.google.com/maps", false, listOf("google maps", "google map", "maps", "กูเกิลแมพ", "กูเกิ้ลแมพ", "กูเกิล แมพ", "แผนที่", "แมพ")),
        PortalAlias("Viu", "https://www.viu.com", false, listOf("viu", "วิว", "วิล")),
        PortalAlias("iQIYI", "https://www.iq.com", false, listOf("iqiyi", "iq.com", "อ้ายฉีอี้", "ไอฉีอี้", "อ้ายฉี", "ไอคิยี่")),
        PortalAlias("WeTV", "https://wetv.vip", false, listOf("wetv", "we tv", "วีทีวี")),
        PortalAlias("Bilibili", "https://www.bilibili.tv", false, listOf("bilibili", "บิลิบิลิ", "บิลิ บิลิ")),
        PortalAlias("TrueID", "https://movie.trueid.net", false, listOf("trueid", "true id", "ทรูไอดี", "ทรู ไอดี")),
        PortalAlias("Plex", "https://app.plex.tv", true, listOf("plex", "เพล็กซ์", "เพล็ก")),
        PortalAlias("Spotify", "https://open.spotify.com", true, listOf("spotify", "สปอติฟาย", "สปอตติฟาย")),
        PortalAlias("TikTok", "https://www.tiktok.com", false, listOf("tiktok", "tik tok", "ติ๊กต๊อก", "ติ๊กตอก", "ติกตอก")),
        PortalAlias("Thai PBS", "https://www.thaipbs.or.th/live", false, listOf("thaipbs", "thai pbs", "ไทยพีบีเอส")),
        PortalAlias("3Plus Live", "https://ch3plus.com/live", false, listOf("3plus", "3 plus", "สามพลัส", "ช่องสามพลัส")),
        PortalAlias("Twitch", "https://m.twitch.tv", false, listOf("twitch", "ทวิตช์", "ทวิช")),
        PortalAlias("Google", "https://www.google.com", false, listOf("google", "กูเกิล", "กูเกิ้ล"))
    )

    private val youtubeKeywords = listOf("youtube", "ยูทูป", "ยูทูบ", "ยูทิวบ์", "ยูทิวป์")

    private val politeSuffixRegex = Regex("""(\s*(ครับผม|ครับ|ค่ะ|คะ|นะ|หน่อย|ให้หน่อย|ที|เลย|ด้วย|จ้า))+$""")
    private val openPrefixRegex = Regex("""^(ช่วย|ขอ|กรุณา)?\s*(เปิดเว็บ|เปิดแอป|เปิดแอพ|เข้าเว็บ|เปิดดู|เปิด|เข้า|ดู|open|launch|go to)\s*""")
    private val searchPrefixRegex = Regex("""^(ช่วย|ขอ)?\s*(ค้นหา|หาคลิป|หาวิดีโอ|หาหนัง|หาเพลง|เปิดเพลง|ดูคลิป|ดูหนัง|search|find|play)\s+""")
    private val karaokePrefixRegex = Regex("""^(ช่วย|ขอ)?\s*(เปิด|ร้อง|ค้นหา)?\s*(คาราโอเกะ|ร้องเพลง|karaoke)\s+""")
    private val channelPrefixRegex = Regex("""^(ช่วย|ขอ)?\s*(เปิดช่อง|ดูช่อง|เปลี่ยนไปช่อง|เปิดทีวีช่อง|ช่อง|channel)\s+""")
    private val numberRegex = Regex("""\d+""")

    fun parse(
        rawText: String,
        channels: List<M3uChannel> = emptyList(),
        bookmarks: List<BookmarkItem> = emptyList()
    ): VoiceAction? {
        val cleaned = normalizeText(rawText)
        if (cleaned.isBlank()) return null

        // 1. Sleep Timer commands
        if (containsAny(cleaned, "ปิดตั้งเวลา", "ยกเลิกตั้งเวลา", "ปิด sleep", "cancel sleep", "stop timer")) {
            return VoiceAction.SetSleepTimer(0)
        }
        if (containsAny(cleaned, "ตั้งเวลาปิด", "ตั้งเวลาหยุด", "ปิดอัตโนมัติ", "sleep timer", "จับเวลาปิด", "จับเวลา")) {
            val minutes = extractMinutes(cleaned) ?: 30
            return VoiceAction.SetSleepTimer(minutes.coerceIn(1, 180))
        }

        // 2. EV Charger Finder, EV Trip Planner & EV Smart Dashboard
        if (containsAny(cleaned, "สถานีชาร์จ", "ปั๊มชาร์จ", "ที่ชาร์จรถ", "ที่ชาร์จ ev", "ชาร์จรถ", "ev charger", "charging station")) {
            return VoiceAction.OpenEvChargers
        }
        if (containsAny(cleaned, "วางแผนทริป", "แผนทริป", "คำนวณทริป", "ทริปต่างจังหวัด", "วางแผนเดินทาง", "trip planner", "plan trip")) {
            return VoiceAction.OpenEvTripPlanner
        }
        if (containsAny(cleaned, "เปิดหน้า ev", "หน้า ev", "แดชบอร์ด ev", "ดูแบต", "เช็กแบต", "เช็คแบต", "สถานะแบต", "ระยะทางแบต", "ev dashboard", "battery status")) {
            return VoiceAction.OpenEvDashboard
        }

        // 3. Dual Split View
        if (containsAny(cleaned, "ปิด 2 จอ", "ปิดสองจอ", "จอเดียว", "single screen", "close split", "exit split")) {
            return VoiceAction.SetSplitScreen(false)
        }
        if (containsAny(cleaned, "แบ่ง 2 จอ", "แบ่งสองจอ", "เปิด 2 จอ", "เปิดสองจอ", "2 จอ", "สองจอ", "split screen", "split view")) {
            return VoiceAction.SetSplitScreen(true)
        }

        // 4. Night Dimmer
        if (containsAny(cleaned, "ปิดโหมดกลางคืน", "เพิ่มแสง", "สว่างปกติ", "ปิดลดแสง", "dimmer off")) {
            return VoiceAction.SetNightDimmer(false)
        }
        if (containsAny(cleaned, "ลดแสง", "โหมดกลางคืน", "จอมืด", "night mode", "night dimmer", "dim screen")) {
            return VoiceAction.SetNightDimmer(true)
        }

        // 5. Continue Watching Save
        if (containsAny(cleaned, "บันทึกดูค้าง", "จำเวลา", "จำจุดนี้", "save progress", "bookmark video")) {
            return VoiceAction.SaveContinueWatching
        }

        // 6. Channel stepping
        if (containsAny(cleaned, "ช่องถัดไป", "ช่องต่อไป", "เปลี่ยนช่อง", "next channel")) {
            return VoiceAction.NextChannel
        }
        if (containsAny(cleaned, "ช่องก่อนหน้า", "ช่องที่แล้ว", "previous channel", "prev channel")) {
            return VoiceAction.PreviousChannel
        }

        // 7. Cinema seek / fullscreen / mute / playback / reload / home
        if (containsAny(cleaned, "ย้อนกลับ 10", "ย้อน 10", "ถอยหลัง", "ย้อนหลัง", "rewind")) {
            return VoiceAction.SeekRelative(-10)
        }
        if (containsAny(cleaned, "ข้าม 10", "กรอไปข้างหน้า", "เดินหน้า", "กรอหน้า", "skip forward", "fast forward")) {
            return VoiceAction.SeekRelative(+10)
        }
        if (containsAny(cleaned, "ออกเต็มจอ", "ย่อจอ", "exit fullscreen", "minimize")) {
            return VoiceAction.SetFullscreen(false)
        }
        if (cleaned == "เต็มจอ" || containsAny(cleaned, "ขยายเต็มจอ", "เปิดเต็มจอ", "fullscreen", "full screen")) {
            return VoiceAction.SetFullscreen(true)
        }
        if (containsAny(cleaned, "ปิดเสียง", "เงียบ", "mute") && !containsAny(cleaned, "เปิดเสียง", "unmute")) {
            return VoiceAction.SetMute(true)
        }
        if (containsAny(cleaned, "เปิดเสียง", "unmute")) {
            return VoiceAction.SetMute(false)
        }
        if (cleaned == "หยุด" || cleaned == "พัก" || cleaned == "pause" || cleaned == "stop" ||
            containsAny(cleaned, "หยุดเล่น", "หยุดวิดีโอ", "หยุดคลิป", "หยุดหนัง")
        ) {
            return VoiceAction.PausePlayback
        }
        if (cleaned == "เล่น" || cleaned == "เล่นต่อ" || cleaned == "play" || cleaned == "resume" ||
            containsAny(cleaned, "เล่นวิดีโอ", "เล่นคลิปต่อ")
        ) {
            return VoiceAction.ResumePlayback
        }
        if (cleaned == "รีโหลด" || cleaned == "โหลดใหม่" || cleaned == "reload" || cleaned == "refresh") {
            return VoiceAction.Reload
        }
        if (containsAny(cleaned, "กลับหน้าแรก", "หน้าหลัก", "หน้า services", "go home", "open home")) {
            return VoiceAction.OpenServicesHub
        }
        if (cleaned == "เปิดทีวี" || cleaned == "ทีวี" || cleaned == "คลังวิดีโอ" ||
            cleaned == "เปิดคลังวิดีโอ" || cleaned == "เปิดช่องโปรด" || cleaned == "video library" || cleaned == "m3u"
        ) {
            return VoiceAction.OpenVideoLibrary
        }

        // 8. Karaoke shortcut ("คาราโอเกะ <song>")
        karaokePrefixRegex.find(cleaned)?.let { match ->
            val song = cleaned.substring(match.range.last + 1).trim()
            if (song.isNotBlank()) {
                return VoiceAction.SearchYouTube("$song คาราโอเกะ")
            }
        }

        // 9. Explicit M3U Channel ("เปิดช่อง <name>" / "ดูช่อง <name>")
        channelPrefixRegex.find(cleaned)?.let { match ->
            val channelQuery = cleaned.substring(match.range.last + 1).trim()
            if (channelQuery.isNotBlank()) {
                findBestChannelMatch(channelQuery, channels)?.let { ch ->
                    return VoiceAction.PlayChannel(ch)
                }
            }
        }

        // Strip leading "เปิด / เข้า / ดู / open" to match portals, YouTube, bookmarks, or channels cleanly
        val stripped = openPrefixRegex.replaceFirst(cleaned, "").trim()

        // 10. Named portals (check YT Music BEFORE plain YouTube!)
        for (portal in portalAliases) {
            for (alias in portal.aliases) {
                if (stripped == alias || cleaned == alias) {
                    return VoiceAction.OpenUrl(portal.url, portal.title, portal.desktopMode)
                }
            }
        }

        // 11. YouTube ("เปิด YouTube" -> open home; "เปิด YouTube รีวิวรถ" -> search YouTube)
        for (ytKey in youtubeKeywords) {
            if (stripped == ytKey || cleaned == ytKey) {
                return VoiceAction.OpenUrl("https://m.youtube.com", "YouTube", desktopMode = false)
            }
            if (stripped.startsWith("$ytKey ")) {
                val query = stripped.removePrefix(ytKey).trim()
                if (query.isNotBlank()) {
                    return VoiceAction.SearchYouTube(query)
                }
            }
            if (stripped.startsWith(ytKey) && stripped.length > ytKey.length) {
                val remainder = stripped.removePrefix(ytKey).trim()
                if (remainder.isNotBlank() && !remainder.startsWith("music") && !remainder.startsWith("มิวสิค")) {
                    return VoiceAction.SearchYouTube(remainder)
                }
            }
        }

        // 12. User-saved Bookmarks ("เปิด <bookmark title>")
        if (stripped.isNotBlank()) {
            findBestBookmarkMatch(stripped, bookmarks)?.let { bm ->
                return VoiceAction.OpenUrl(bm.url, bm.title, bm.desktopMode)
            }
        }

        // 13. Fallback M3U Channel match if user said "เปิด <exact channel name>"
        if (stripped.isNotBlank() && stripped != cleaned) {
            findBestChannelMatch(stripped, channels)?.let { ch ->
                return VoiceAction.PlayChannel(ch)
            }
        }

        // 14. Explicit Search ("ค้นหา ...", "เปิดเพลง ...", "หาคลิป ...")
        searchPrefixRegex.find(cleaned)?.let { match ->
            val query = cleaned.substring(match.range.last + 1).trim()
            if (query.isNotBlank()) {
                return VoiceAction.SearchYouTube(query)
            }
        }

        // 15. Direct domain/URL spoken (e.g. "sanook.com")
        if (!stripped.contains(' ') && stripped.contains('.') && stripped.substringAfterLast('.').length >= 2) {
            val resolved = WebAdBlocker.resolveUrlOrYouTubeSearch(stripped)
            return VoiceAction.OpenUrl(resolved, stripped, desktopMode = false)
        }

        // 16. Default fallback: search YouTube for the spoken phrase
        return VoiceAction.SearchYouTube(cleaned)
    }

    /**
     * Evaluates n-best speech recognition hypotheses and picks the strongest actionable command
     * (preferring an explicit navigation/control/channel action over a generic fallback search).
     */
    fun parseBest(
        hypotheses: List<String>,
        channels: List<M3uChannel> = emptyList(),
        bookmarks: List<BookmarkItem> = emptyList()
    ): Pair<String, VoiceAction>? {
        val nonEmpty = hypotheses.map { it.trim() }.filter { it.isNotBlank() }
        if (nonEmpty.isEmpty()) return null

        var fallback: Pair<String, VoiceAction>? = null
        for (text in nonEmpty) {
            val action = parse(text, channels, bookmarks) ?: continue
            if (action !is VoiceAction.SearchYouTube) {
                return text to action
            }
            if (fallback == null) {
                fallback = text to action
            }
        }
        return fallback
    }

    fun describeAction(action: VoiceAction): String = when (action) {
        is VoiceAction.OpenUrl -> "เปิด ${action.title}"
        is VoiceAction.SearchYouTube -> "ค้นหา YouTube: ${action.query}"
        is VoiceAction.PlayChannel -> "เปิดช่อง ${action.channel.name}"
        VoiceAction.OpenVideoLibrary -> "เปิดคลังวิดีโอ / ทีวี M3U"
        VoiceAction.OpenServicesHub -> "กลับหน้าหลัก Services"
        VoiceAction.OpenEvDashboard -> "เปิด EV Smart Dashboard"
        VoiceAction.OpenEvTripPlanner -> "เปิดวางแผนทริป EV ต่างจังหวัด"
        VoiceAction.OpenEvChargers -> "ค้นหาสถานีชาร์จ EV ใกล้ฉัน"
        VoiceAction.NextChannel -> "เปลี่ยนไปช่องถัดไป"
        VoiceAction.PreviousChannel -> "กลับไปช่องก่อนหน้า"
        VoiceAction.PausePlayback -> "หยุดเล่นวิดีโอ"
        VoiceAction.ResumePlayback -> "เล่นวิดีโอต่อ"
        is VoiceAction.SeekRelative -> if (action.deltaSeconds >= 0) "ข้ามไปข้างหน้า ${action.deltaSeconds} วินาที" else "ย้อนกลับ ${-action.deltaSeconds} วินาที"
        is VoiceAction.SetFullscreen -> if (action.enabled) "ขยายเต็มจอ" else "ออกจากโหมดเต็มจอ"
        is VoiceAction.SetMute -> if (action.muted) "ปิดเสียงแล้ว" else "เปิดเสียงแล้ว"
        is VoiceAction.SetSplitScreen -> if (action.enabled) "เปิดโหมดแบ่ง 2 จอ" else "กลับสู่หน้าจอเดียว"
        is VoiceAction.SetNightDimmer -> if (action.enabled) "เปิดโหมดกลางคืนลดแสง" else "ปิดโหมดลดแสง (สว่างปกติ)"
        is VoiceAction.SetSleepTimer -> if (action.minutes > 0) "ตั้งเวลาหยุดเล่น ${action.minutes} นาที" else "ปิด Sleep Timer"
        VoiceAction.SaveContinueWatching -> "บันทึกจุดที่ดูค้างไว้"
        VoiceAction.Reload -> "รีโหลดหน้าปัจจุบัน"
    }

    internal fun normalizeText(raw: String): String {
        val arabicDigits = raw.map { ch ->
            if (ch in '๐'..'๙') ('0' + (ch - '๐')) else ch
        }.joinToString("")
        val collapsed = arabicDigits.trim().lowercase().replace(Regex("""\s+"""), " ")
        return politeSuffixRegex.replace(collapsed, "").trim()
    }

    private fun extractMinutes(text: String): Int? {
        val match = numberRegex.find(text)?.value?.toIntOrNull()
        if (match != null) return match
        return when {
            text.contains("สิบห้า") -> 15
            text.contains("ยี่สิบ") -> 20
            text.contains("สามสิบ") || text.contains("ครึ่งชั่วโมง") -> 30
            text.contains("สี่สิบห้า") -> 45
            text.contains("หนึ่งชั่วโมง") || text.contains("ชั่วโมง") -> 60
            else -> null
        }
    }

    private fun findBestChannelMatch(query: String, channels: List<M3uChannel>): M3uChannel? {
        if (channels.isEmpty() || query.isBlank()) return null
        val q = query.lowercase().replace(" ", "")
        return channels.firstOrNull { it.name.lowercase().replace(" ", "") == q }
            ?: channels.firstOrNull { it.name.lowercase().replace(" ", "").startsWith(q) }
            ?: channels.firstOrNull { it.name.lowercase().replace(" ", "").contains(q) }
            ?: channels.firstOrNull { q.length >= 2 && q.contains(it.name.lowercase().replace(" ", "")) }
    }

    private fun findBestBookmarkMatch(query: String, bookmarks: List<BookmarkItem>): BookmarkItem? {
        if (bookmarks.isEmpty() || query.isBlank()) return null
        val q = query.lowercase().replace(" ", "")
        return bookmarks.firstOrNull { it.title.lowercase().replace(" ", "") == q }
            ?: bookmarks.firstOrNull {
                val t = it.title.lowercase().replace(" ", "")
                t.length >= 2 && (t.contains(q) || q.contains(t))
            }
    }

    private fun containsAny(text: String, vararg phrases: String): Boolean {
        return phrases.any { text.contains(it) }
    }
}
