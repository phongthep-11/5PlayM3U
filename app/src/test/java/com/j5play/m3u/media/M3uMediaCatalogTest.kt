package com.j5play.m3u.media

import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.data.M3uPlaylistSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uMediaCatalogTest {

    private val playlists = listOf(
        M3uPlaylistSource(id = "pl-tv", name = "ทีวีไทย", channelCount = 2),
        M3uPlaylistSource(id = "pl-radio", name = "วิทยุออนไลน์", channelCount = 2)
    )

    private val channels = listOf(
        M3uChannel(id = "c1", playlistId = "pl-tv", name = "Thai PBS", url = "https://example.com/pbs.m3u8", group = "ข่าว", logoUrl = "https://example.com/pbs.png"),
        M3uChannel(id = "c2", playlistId = "pl-tv", name = "TNN 16", url = "https://example.com/tnn.m3u8", group = "ข่าว", logoUrl = "invalid-logo"),
        M3uChannel(id = "c3", playlistId = "pl-radio", name = "Chill FM", url = "https://example.com/chill.mp3", group = "เพลง"),
        M3uChannel(id = "c4", playlistId = "pl-radio", name = "Green Wave", url = "https://example.com/green.mp3", group = "เพลง")
    )

    @Test
    fun buildsRootTabsAndNestedGroupAndPlaylistChildren() {
        val rootTabs = M3uMediaCatalog.getChildren(M3uMediaCatalog.ROOT_ID, playlists, channels)
        assertEquals(3, rootTabs.size)
        assertEquals(M3uMediaCatalog.TAB_ALL_CHANNELS, rootTabs[0].mediaId)
        assertEquals(M3uMediaCatalog.TAB_GROUPS, rootTabs[1].mediaId)
        assertEquals(M3uMediaCatalog.TAB_PLAYLISTS, rootTabs[2].mediaId)
        assertTrue(rootTabs.all { it.isBrowsable && !it.isPlayable })

        val groups = M3uMediaCatalog.getChildren(M3uMediaCatalog.TAB_GROUPS, playlists, channels)
        assertEquals(2, groups.size)
        assertEquals("${M3uMediaCatalog.PREFIX_GROUP}ข่าว", groups[0].mediaId)

        val newsChannels = M3uMediaCatalog.getChildren("${M3uMediaCatalog.PREFIX_GROUP}ข่าว", playlists, channels)
        assertEquals(2, newsChannels.size)
        assertEquals("Thai PBS", newsChannels[0].title)
        assertEquals("https://example.com/pbs.png", newsChannels[0].artworkUrl)
        assertNull(newsChannels[1].artworkUrl) // Non-HTTP logo sanitized out
        assertTrue(newsChannels.all { it.isPlayable && !it.isBrowsable })

        val radioChannels = M3uMediaCatalog.getChildren("${M3uMediaCatalog.PREFIX_PLAYLIST}pl-radio", playlists, channels)
        assertEquals(2, radioChannels.size)
        assertEquals("Chill FM", radioChannels[0].title)
    }

    @Test
    fun expandsSingleChannelTapIntoGroupQueueForSteeringWheelNextPrev() {
        val queue = M3uMediaCatalog.buildQueueForMediaId("${M3uMediaCatalog.PREFIX_CHANNEL}c2", channels)
        assertNotNull(queue)
        assertEquals(2, queue!!.channels.size)
        assertEquals(1, queue.startIndex)
        assertEquals("c2", queue.channels[queue.startIndex].id)
    }

    @Test
    fun fallsBackToLastChannelOnPlaybackResumption() {
        val queue = M3uMediaCatalog.buildQueueForMediaId("", channels, lastChannelId = "c3")
        assertNotNull(queue)
        assertEquals(4, queue!!.channels.size)
        assertEquals(2, queue.startIndex)
        assertEquals("c3", queue.channels[queue.startIndex].id)
    }

    @Test
    fun searchesAndPaginatesSafely() {
        val matches = M3uMediaCatalog.search("chill", channels)
        assertEquals(1, matches.size)
        assertEquals("Chill FM", matches[0].title)

        val page0 = M3uMediaCatalog.getChildren(M3uMediaCatalog.TAB_ALL_CHANNELS, playlists, channels, page = 0, pageSize = 2)
        val page1 = M3uMediaCatalog.getChildren(M3uMediaCatalog.TAB_ALL_CHANNELS, playlists, channels, page = 1, pageSize = 2)
        val page2 = M3uMediaCatalog.getChildren(M3uMediaCatalog.TAB_ALL_CHANNELS, playlists, channels, page = 2, pageSize = 2)
        assertEquals(listOf("Thai PBS", "TNN 16"), page0.map { it.title })
        assertEquals(listOf("Chill FM", "Green Wave"), page1.map { it.title })
        assertTrue(page2.isEmpty())

        assertNotNull(M3uMediaCatalog.getItem("${M3uMediaCatalog.PREFIX_CHANNEL}c1", playlists, channels))
        assertNull(M3uMediaCatalog.getItem("${M3uMediaCatalog.PREFIX_CHANNEL}missing", playlists, channels))
        assertFalse(M3uMediaCatalog.rootNode().isPlayable)
    }
}
