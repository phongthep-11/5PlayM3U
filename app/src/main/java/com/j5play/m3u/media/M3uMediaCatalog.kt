package com.j5play.m3u.media

import com.j5play.m3u.data.M3uChannel
import com.j5play.m3u.data.M3uPlaylistSource

enum class MediaCatalogNodeKind {
    ROOT,
    FOLDER,
    PLAYLIST_FOLDER,
    CHANNEL
}

data class MediaCatalogNode(
    val mediaId: String,
    val title: String,
    val subtitle: String,
    val isBrowsable: Boolean,
    val isPlayable: Boolean,
    val kind: MediaCatalogNodeKind,
    val artworkUrl: String? = null,
    val streamUrl: String? = null,
    val channelId: String? = null
)

data class ResolvedPlaybackQueue(
    val channels: List<M3uChannel>,
    val startIndex: Int
)

/**
 * Pure JVM-testable browse tree, search, pagination, and queue builder for Android Auto Media UI.
 * Exposes all imported M3U / IPTV channels grouped by All Channels, Group, and Playlist so
 * drivers/passengers can browse and switch channels from the car display or steering wheel.
 */
object M3uMediaCatalog {

    const val ROOT_ID = "j5_root"
    const val TAB_ALL_CHANNELS = "j5_tab_all"
    const val TAB_GROUPS = "j5_tab_groups"
    const val TAB_PLAYLISTS = "j5_tab_playlists"

    const val PREFIX_GROUP = "grp:"
    const val PREFIX_PLAYLIST = "pl:"
    const val PREFIX_CHANNEL = "ch:"

    fun rootNode(): MediaCatalogNode = MediaCatalogNode(
        mediaId = ROOT_ID,
        title = "J5PlayM3U",
        subtitle = "M3U / วิทยุ / ทีวีสด (เสียง)",
        isBrowsable = true,
        isPlayable = false,
        kind = MediaCatalogNodeKind.ROOT
    )

    fun getChildren(
        parentId: String,
        playlists: List<M3uPlaylistSource>,
        channels: List<M3uChannel>,
        page: Int = 0,
        pageSize: Int = Int.MAX_VALUE
    ): List<MediaCatalogNode> {
        val fullList: List<MediaCatalogNode> = when {
            parentId == ROOT_ID -> buildRootTabs(playlists, channels)

            parentId == TAB_ALL_CHANNELS -> channels.map { toChannelNode(it) }

            parentId == TAB_GROUPS -> {
                channels
                    .groupBy { it.group.ifBlank { "ทั่วไป" } }
                    .entries
                    .map { (groupName, groupChannels) ->
                        MediaCatalogNode(
                            mediaId = "$PREFIX_GROUP$groupName",
                            title = groupName,
                            subtitle = "${groupChannels.size} ช่อง",
                            isBrowsable = true,
                            isPlayable = false,
                            kind = MediaCatalogNodeKind.FOLDER
                        )
                    }
            }

            parentId == TAB_PLAYLISTS -> {
                playlists.map { pl ->
                    val count = channels.count { it.playlistId == pl.id }.takeIf { it > 0 } ?: pl.channelCount
                    MediaCatalogNode(
                        mediaId = "$PREFIX_PLAYLIST${pl.id}",
                        title = pl.name,
                        subtitle = "$count ช่อง",
                        isBrowsable = true,
                        isPlayable = false,
                        kind = MediaCatalogNodeKind.PLAYLIST_FOLDER
                    )
                }
            }

            parentId.startsWith(PREFIX_GROUP) -> {
                val targetGroup = parentId.removePrefix(PREFIX_GROUP)
                channels
                    .filter { it.group.ifBlank { "ทั่วไป" } == targetGroup }
                    .map { toChannelNode(it) }
            }

            parentId.startsWith(PREFIX_PLAYLIST) -> {
                val targetPlaylistId = parentId.removePrefix(PREFIX_PLAYLIST)
                channels
                    .filter { it.playlistId == targetPlaylistId }
                    .map { toChannelNode(it) }
            }

            else -> emptyList()
        }

        return paginate(fullList, page, pageSize)
    }

    fun getItem(
        mediaId: String,
        playlists: List<M3uPlaylistSource>,
        channels: List<M3uChannel>
    ): MediaCatalogNode? {
        if (mediaId == ROOT_ID) return rootNode()
        if (mediaId == TAB_ALL_CHANNELS || mediaId == TAB_GROUPS || mediaId == TAB_PLAYLISTS) {
            return buildRootTabs(playlists, channels).firstOrNull { it.mediaId == mediaId }
        }
        if (mediaId.startsWith(PREFIX_CHANNEL)) {
            val chId = mediaId.removePrefix(PREFIX_CHANNEL)
            val ch = channels.firstOrNull { it.id == chId } ?: return null
            return toChannelNode(ch)
        }
        if (mediaId.startsWith(PREFIX_GROUP)) {
            val groupName = mediaId.removePrefix(PREFIX_GROUP)
            val count = channels.count { it.group.ifBlank { "ทั่วไป" } == groupName }
            if (count == 0) return null
            return MediaCatalogNode(
                mediaId = mediaId,
                title = groupName,
                subtitle = "$count ช่อง",
                isBrowsable = true,
                isPlayable = false,
                kind = MediaCatalogNodeKind.FOLDER
            )
        }
        if (mediaId.startsWith(PREFIX_PLAYLIST)) {
            val plId = mediaId.removePrefix(PREFIX_PLAYLIST)
            val pl = playlists.firstOrNull { it.id == plId } ?: return null
            return MediaCatalogNode(
                mediaId = mediaId,
                title = pl.name,
                subtitle = "${pl.channelCount} ช่อง",
                isBrowsable = true,
                isPlayable = false,
                kind = MediaCatalogNodeKind.PLAYLIST_FOLDER
            )
        }
        return null
    }

    fun search(
        query: String,
        channels: List<M3uChannel>,
        page: Int = 0,
        pageSize: Int = Int.MAX_VALUE
    ): List<MediaCatalogNode> {
        val clean = query.trim()
        if (clean.isEmpty()) return emptyList()
        val matches = channels
            .filter { ch ->
                ch.name.contains(clean, ignoreCase = true) ||
                    ch.group.contains(clean, ignoreCase = true)
            }
            .map { toChannelNode(it) }
        return paginate(matches, page, pageSize)
    }

    /**
     * Expands a single Android Auto tap or voice request into a full playable queue so
     * steering-wheel Next/Previous buttons switch smoothly between M3U channels.
     */
    fun buildQueueForMediaId(
        mediaId: String,
        channels: List<M3uChannel>,
        lastChannelId: String? = null
    ): ResolvedPlaybackQueue? {
        if (channels.isEmpty()) return null

        if (mediaId.startsWith(PREFIX_CHANNEL)) {
            val chId = mediaId.removePrefix(PREFIX_CHANNEL)
            val target = channels.firstOrNull { it.id == chId } ?: return null
            val targetGroup = target.group.ifBlank { "ทั่วไป" }
            val sameGroup = channels.filter { it.group.ifBlank { "ทั่วไป" } == targetGroup }
            val queue = if (sameGroup.size >= 2) sameGroup else channels
            val idx = queue.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
            return ResolvedPlaybackQueue(queue, idx)
        }

        if (mediaId.startsWith(PREFIX_GROUP)) {
            val groupName = mediaId.removePrefix(PREFIX_GROUP)
            val groupChannels = channels.filter { it.group.ifBlank { "ทั่วไป" } == groupName }
            if (groupChannels.isNotEmpty()) {
                return ResolvedPlaybackQueue(groupChannels, 0)
            }
        }

        if (mediaId.startsWith(PREFIX_PLAYLIST)) {
            val plId = mediaId.removePrefix(PREFIX_PLAYLIST)
            val plChannels = channels.filter { it.playlistId == plId }
            if (plChannels.isNotEmpty()) {
                return ResolvedPlaybackQueue(plChannels, 0)
            }
        }

        val lastIdx = if (!lastChannelId.isNullOrBlank()) {
            channels.indexOfFirst { it.id == lastChannelId }.coerceAtLeast(0)
        } else {
            0
        }
        return ResolvedPlaybackQueue(channels, lastIdx)
    }

    fun toChannelNode(ch: M3uChannel): MediaCatalogNode {
        val safeArtwork = ch.logoUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }
        return MediaCatalogNode(
            mediaId = "$PREFIX_CHANNEL${ch.id}",
            title = ch.name,
            subtitle = ch.group.ifBlank { "ทั่วไป" },
            isBrowsable = false,
            isPlayable = true,
            kind = MediaCatalogNodeKind.CHANNEL,
            artworkUrl = safeArtwork,
            streamUrl = ch.url,
            channelId = ch.id
        )
    }

    private fun buildRootTabs(
        playlists: List<M3uPlaylistSource>,
        channels: List<M3uChannel>
    ): List<MediaCatalogNode> {
        val groupCount = channels.map { it.group.ifBlank { "ทั่วไป" } }.distinct().size
        return listOf(
            MediaCatalogNode(
                mediaId = TAB_ALL_CHANNELS,
                title = "ช่องทั้งหมด",
                subtitle = "${channels.size} ช่อง",
                isBrowsable = true,
                isPlayable = false,
                kind = MediaCatalogNodeKind.FOLDER
            ),
            MediaCatalogNode(
                mediaId = TAB_GROUPS,
                title = "หมวดหมู่",
                subtitle = "$groupCount หมวด",
                isBrowsable = true,
                isPlayable = false,
                kind = MediaCatalogNodeKind.FOLDER
            ),
            MediaCatalogNode(
                mediaId = TAB_PLAYLISTS,
                title = "เพลย์ลิสต์",
                subtitle = "${playlists.size} รายการ",
                isBrowsable = true,
                isPlayable = false,
                kind = MediaCatalogNodeKind.PLAYLIST_FOLDER
            )
        )
    }

    internal fun <T> paginate(items: List<T>, page: Int, pageSize: Int): List<T> {
        if (items.isEmpty() || page < 0) return emptyList()
        if (pageSize <= 0 || pageSize == Int.MAX_VALUE) {
            return if (page == 0) items else emptyList()
        }
        val fromLong = page.toLong() * pageSize.toLong()
        if (fromLong >= items.size) return emptyList()
        val from = fromLong.toInt()
        val to = minOf(items.size.toLong(), fromLong + pageSize.toLong()).toInt()
        return items.subList(from, to)
    }
}
