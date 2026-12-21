package com.j5play.m3u.voice

import com.j5play.m3u.data.BookmarkItem
import com.j5play.m3u.data.M3uChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

    private val sampleChannels = listOf(
        M3uChannel(id = "ch1", playlistId = "p1", name = "ช่อง 33 HD", url = "https://example.com/33.m3u8"),
        M3uChannel(id = "ch2", playlistId = "p1", name = "Thai PBS", url = "https://example.com/tpbs.m3u8"),
        M3uChannel(id = "ch3", playlistId = "p1", name = "Workpoint 23", url = "https://example.com/wp.m3u8")
    )

    private val sampleBookmarks = listOf(
        BookmarkItem(id = "bm1", title = "หนังโปรด", url = "https://movies.example.com", desktopMode = true)
    )

    @Test
    fun opensYouTubeAndStreamingPortalsInThaiAndEnglish() {
        val yt1 = VoiceCommandParser.parse("เปิด YouTube ครับ")
        assertEquals(VoiceAction.OpenUrl("https://m.youtube.com", "YouTube", false), yt1)

        val yt2 = VoiceCommandParser.parse("เปิดยูทูปหน่อย")
        assertEquals(VoiceAction.OpenUrl("https://m.youtube.com", "YouTube", false), yt2)

        val yt3 = VoiceCommandParser.parse("open youtube")
        assertEquals(VoiceAction.OpenUrl("https://m.youtube.com", "YouTube", false), yt3)

        val viu = VoiceCommandParser.parse("เปิด Viu")
        assertEquals(VoiceAction.OpenUrl("https://www.viu.com", "Viu", false), viu)

        val iqiyi = VoiceCommandParser.parse("เปิดอ้ายฉีอี้")
        assertEquals(VoiceAction.OpenUrl("https://www.iq.com", "iQIYI", false), iqiyi)

        val spotify = VoiceCommandParser.parse("เปิดสปอติฟาย")
        assertEquals(VoiceAction.OpenUrl("https://open.spotify.com", "Spotify", true), spotify)

        val maps = VoiceCommandParser.parse("เปิดแผนที่")
        assertEquals(VoiceAction.OpenUrl("https://www.google.com/maps", "Google Maps", false), maps)

        val ytMusic = VoiceCommandParser.parse("เปิดยูทูปมิวสิค")
        assertEquals(VoiceAction.OpenUrl("https://music.youtube.com", "YT Music", false), ytMusic)
    }

    @Test
    fun searchesYouTubeAndKaraokeFromSpokenPhrases() {
        val search1 = VoiceCommandParser.parse("เปิดยูทูป รีวิว JAECOO 5")
        assertEquals(VoiceAction.SearchYouTube("รีวิว jaecoo 5"), search1)

        val search2 = VoiceCommandParser.parse("ค้นหา เพลงขับรถชิลๆ")
        assertEquals(VoiceAction.SearchYouTube("เพลงขับรถชิลๆ"), search2)

        val karaoke = VoiceCommandParser.parse("คาราโอเกะ ทรงอย่างแบด")
        assertEquals(VoiceAction.SearchYouTube("ทรงอย่างแบด คาราโอเกะ"), karaoke)

        val fallback = VoiceCommandParser.parse("เดี่ยว 13")
        assertEquals(VoiceAction.SearchYouTube("เดี่ยว 13"), fallback)
    }

    @Test
    fun matchesM3uChannelsAndUserBookmarks() {
        val ch = VoiceCommandParser.parse("เปิดช่อง 33", channels = sampleChannels)
        assertTrue(ch is VoiceAction.PlayChannel)
        assertEquals("ch1", (ch as VoiceAction.PlayChannel).channel.id)

        val wp = VoiceCommandParser.parse("ดูช่อง workpoint", channels = sampleChannels)
        assertTrue(wp is VoiceAction.PlayChannel)
        assertEquals("ch3", (wp as VoiceAction.PlayChannel).channel.id)

        val bm = VoiceCommandParser.parse("เปิด หนังโปรด", bookmarks = sampleBookmarks)
        assertEquals(VoiceAction.OpenUrl("https://movies.example.com", "หนังโปรด", true), bm)
    }

    @Test
    fun parsesCarScreenCinemaAndSleepTimerVoiceControls() {
        assertEquals(VoiceAction.OpenEvChargers, VoiceCommandParser.parse("หาสถานีชาร์จ EV ใกล้ฉัน"))
        assertEquals(VoiceAction.OpenEvTripPlanner, VoiceCommandParser.parse("วางแผนทริป"))
        assertEquals(VoiceAction.OpenEvTripPlanner, VoiceCommandParser.parse("คำนวณทริปต่างจังหวัด"))
        assertEquals(VoiceAction.OpenEvTripPlanner, VoiceCommandParser.parse("trip planner"))
        assertEquals(VoiceAction.OpenEvDashboard, VoiceCommandParser.parse("เปิดหน้า EV"))
        assertEquals(VoiceAction.OpenEvDashboard, VoiceCommandParser.parse("เช็กแบต"))
        assertEquals(VoiceAction.SetSplitScreen(true), VoiceCommandParser.parse("แบ่ง 2 จอ"))
        assertEquals(VoiceAction.SetSplitScreen(false), VoiceCommandParser.parse("ปิด 2 จอ"))
        assertEquals(VoiceAction.SetNightDimmer(true), VoiceCommandParser.parse("ลดแสงกลางคืน"))
        assertEquals(VoiceAction.SetNightDimmer(false), VoiceCommandParser.parse("ปิดโหมดกลางคืน"))
        assertEquals(VoiceAction.SetSleepTimer(30), VoiceCommandParser.parse("ตั้งเวลาปิด 30 นาที"))
        assertEquals(VoiceAction.SetSleepTimer(45), VoiceCommandParser.parse("ตั้งเวลาปิด ๔๕ นาที"))
        assertEquals(VoiceAction.SetSleepTimer(30), VoiceCommandParser.parse("ตั้งเวลาปิดครึ่งชั่วโมง"))
        assertEquals(VoiceAction.SetSleepTimer(0), VoiceCommandParser.parse("ปิดตั้งเวลา"))
        assertEquals(VoiceAction.PausePlayback, VoiceCommandParser.parse("หยุดเล่น"))
        assertEquals(VoiceAction.ResumePlayback, VoiceCommandParser.parse("เล่นต่อ"))
        assertEquals(VoiceAction.SeekRelative(10), VoiceCommandParser.parse("ข้าม 10 วิ"))
        assertEquals(VoiceAction.SeekRelative(-10), VoiceCommandParser.parse("ย้อนกลับ 10 วิ"))
        assertEquals(VoiceAction.SetFullscreen(true), VoiceCommandParser.parse("ขยายเต็มจอ"))
        assertEquals(VoiceAction.SetFullscreen(false), VoiceCommandParser.parse("ออกเต็มจอ"))
        assertEquals(VoiceAction.SetMute(true), VoiceCommandParser.parse("ปิดเสียง"))
        assertEquals(VoiceAction.SetMute(false), VoiceCommandParser.parse("เปิดเสียง"))
        assertEquals(VoiceAction.SaveContinueWatching, VoiceCommandParser.parse("บันทึกดูค้าง"))
        assertEquals(VoiceAction.NextChannel, VoiceCommandParser.parse("ช่องถัดไป"))
        assertEquals(VoiceAction.PreviousChannel, VoiceCommandParser.parse("ช่องก่อนหน้า"))
        assertNull(VoiceCommandParser.parse("   "))
    }

    @Test
    fun parseBestPrefersExplicitCommandOverGenericSearchFallback() {
        val result = VoiceCommandParser.parseBest(
            hypotheses = listOf("เปิด ยู ทู ป", "เปิด YouTube"),
            channels = sampleChannels,
            bookmarks = sampleBookmarks
        )
        assertEquals(
            "เปิด YouTube" to VoiceAction.OpenUrl("https://m.youtube.com", "YouTube", false),
            result
        )
    }
}
