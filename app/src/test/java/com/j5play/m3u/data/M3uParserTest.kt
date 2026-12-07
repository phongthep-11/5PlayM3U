package com.j5play.m3u.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {

    @Test
    fun parsesStandardExtM3uWithThaiChannelsAndAttributes() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="th.pbs" tvg-name="ThaiPBS" tvg-logo="https://example.com/pbs.png" group-title="ทีวีดิจิทัลไทย",Thai PBS HD
            https://live.example.com/thaipbs/index.m3u8
            #EXTINF:-1 group-title="กีฬา, สด" tvg-logo="https://example.com/sport.png",ช่องกีฬา HD
            #EXTVLCOPT:http-user-agent=CustomPlayer/2.0
            #EXTVLCOPT:http-referrer=https://origin.example.com/
            http://stream.example.com/sport.ts
        """.trimIndent()

        val channels = M3uParser.parse(sample, playlistId = "pl-1")
        assertEquals(2, channels.size)

        val ch1 = channels[0]
        assertEquals("Thai PBS HD", ch1.name)
        assertEquals("ทีวีดิจิทัลไทย", ch1.group)
        assertEquals("th.pbs", ch1.tvgId)
        assertEquals("https://example.com/pbs.png", ch1.logoUrl)
        assertEquals("https://live.example.com/thaipbs/index.m3u8", ch1.url)
        assertNull(ch1.userAgent)

        val ch2 = channels[1]
        assertEquals("ช่องกีฬา HD", ch2.name)
        assertEquals("กีฬา, สด", ch2.group)
        assertEquals("CustomPlayer/2.0", ch2.userAgent)
        assertEquals("https://origin.example.com/", ch2.referrer)
        assertEquals("http://stream.example.com/sport.ts", ch2.url)
    }

    @Test
    fun parsesInlinePipeHeadersAndExtGrp() {
        val sample = "\uFEFF#EXTM3U\r\n" +
            "#EXTINF:-1,Movie Channel\r\n" +
            "#EXTGRP:ภาพยนตร์\r\n" +
            "https://cdn.example.com/movie.m3u8|User-Agent=VLC%2F3.0&Referer=https%3A%2F%2Fref.example.com\r\n"

        val channels = M3uParser.parse(sample, playlistId = "pl-2")
        assertEquals(1, channels.size)
        val ch = channels[0]
        assertEquals("Movie Channel", ch.name)
        assertEquals("ภาพยนตร์", ch.group)
        assertEquals("https://cdn.example.com/movie.m3u8", ch.url)
        assertEquals("VLC/3.0", ch.userAgent)
        assertEquals("https://ref.example.com", ch.referrer)
    }

    @Test
    fun handlesDirectHlsMediaManifestAsSinglePlayableChannel() {
        val hlsManifest = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-STREAM-INF:BANDWIDTH=1280000,RESOLUTION=1280x720
            720p.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2560000,RESOLUTION=1920x1080
            1080p.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(
            content = hlsManifest,
            playlistId = "pl-hls",
            sourceUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            fallbackName = "Mux Demo"
        )
        assertEquals(1, channels.size)
        assertEquals("Mux Demo", channels[0].name)
        assertEquals("https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8", channels[0].url)
        assertEquals("สตรีมตรง (HLS)", channels[0].group)
    }

    @Test
    fun parsesPlainUrlListWithoutExtInf() {
        val plain = """
            https://example.com/live/channel_one.m3u8
            http://example.com/live/channel_two.ts
        """.trimIndent()

        val channels = M3uParser.parse(plain, playlistId = "pl-plain")
        assertEquals(2, channels.size)
        assertEquals("channel one", channels[0].name)
        assertEquals("channel two", channels[1].name)
    }

    @Test
    fun returnsEmptyForBlankOrInvalidContent() {
        assertTrue(M3uParser.parse("", playlistId = "empty").isEmpty())
        assertTrue(M3uParser.parse("#EXTM3U\n# just comments", playlistId = "empty").isEmpty())
    }

    @Test
    fun normalizesUrlsWithoutScheme() {
        assertEquals("https://m.youtube.com", M3uNetworkFetcher.normalizeUrl("m.youtube.com"))
        assertEquals("http://192.168.1.10/list.m3u", M3uNetworkFetcher.normalizeUrl("http://192.168.1.10/list.m3u"))
        assertEquals("rtsp://192.168.1.20:554/stream1", M3uNetworkFetcher.normalizeUrl("rtsp://192.168.1.20:554/stream1"))
    }

    @Test
    fun doesNotLeakMetadataAcrossUnsupportedStreamUrls() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title="UDP Group",Broken UDP Channel
            #EXTVLCOPT:http-user-agent=LeakyUA/1.0
            udp://239.0.0.1:1234
            https://example.com/live/clean_channel.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(sample, playlistId = "pl-leak")
        assertEquals(1, channels.size)
        val ch = channels[0]
        assertEquals("clean channel", ch.name)
        assertEquals("ทั่วไป", ch.group)
        assertNull(ch.userAgent)
    }

    @Test
    fun supportsRtspStreamsAndSingleQuotedAttributes() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title='กล้องวงจรปิด',Front Cam
            rtsp://192.168.1.50:554/h264
        """.trimIndent()

        val channels = M3uParser.parse(sample, playlistId = "pl-rtsp")
        assertEquals(1, channels.size)
        assertEquals("Front Cam", channels[0].name)
        assertEquals("กล้องวงจรปิด", channels[0].group)
        assertEquals("rtsp://192.168.1.50:554/h264", channels[0].url)
    }

    @Test
    fun preservesStableChannelIdsWhenPlaylistOrderChanges() {
        val v1 = """
            #EXTM3U
            #EXTINF:-1,Channel A
            https://cdn.example.com/a.m3u8
            #EXTINF:-1,Channel B
            https://cdn.example.com/b.m3u8
        """.trimIndent()

        val v2 = """
            #EXTM3U
            #EXTINF:-1,New Channel Top
            https://cdn.example.com/new.m3u8
            #EXTINF:-1,Channel A Renamed
            https://cdn.example.com/a.m3u8
            #EXTINF:-1,Channel B
            https://cdn.example.com/b.m3u8
            #EXTINF:-1,Channel B Mirror
            https://cdn.example.com/b.m3u8
        """.trimIndent()

        val parsed1 = M3uParser.parse(v1, playlistId = "pl-stable")
        val parsed2 = M3uParser.parse(v2, playlistId = "pl-stable")

        assertEquals(parsed1[0].id, parsed2[1].id)
        assertEquals(parsed1[1].id, parsed2[2].id)
        // Duplicate identical URL within the same playlist still gets a unique ID
        assertNotEquals(parsed2[2].id, parsed2[3].id)
    }
}
