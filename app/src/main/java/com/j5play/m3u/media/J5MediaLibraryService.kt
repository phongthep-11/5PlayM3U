package com.j5play.m3u.media

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.j5play.m3u.J5Application
import com.j5play.m3u.MainActivity
import com.j5play.m3u.data.AppRepository
import com.j5play.m3u.data.M3uChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Android Auto Media3 Audio/M3U Service (`MediaLibraryService` + `MediaBrowserService`).
 *
 * Works on real Android Auto head units (including Android 14/15/16) when "Unknown sources"
 * is enabled in Android Auto Developer Settings — no Google Play Console account required.
 * Streams audio tracks from imported M3U / HLS / DASH / RTSP channels with full car screen
 * browsing, search, and steering-wheel Next/Previous channel switching.
 */
@OptIn(UnstableApi::class)
class J5MediaLibraryService : MediaLibraryService() {

    private lateinit var repository: AppRepository
    private lateinit var player: ExoPlayer
    private var mediaLibrarySession: MediaLibrarySession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    @Volatile
    private var activeChannel: M3uChannel? = null

    override fun onCreate() {
        super.onCreate()
        repository = J5Application.from(this).repository

        val dataSourceFactory = ChannelAwareHttpDataSourceFactory(repository) { activeChannel }
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply {
                // Disable video decoding in audio-only Android Auto Media mode to save bandwidth & CPU
                trackSelectionParameters = trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                    .build()

                addListener(object : Player.Listener {
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val mediaId = mediaItem?.mediaId ?: return
                        if (mediaId.startsWith(M3uMediaCatalog.PREFIX_CHANNEL)) {
                            val chId = mediaId.removePrefix(M3uMediaCatalog.PREFIX_CHANNEL)
                            activeChannel = repository.getChannelById(chId)
                            repository.updateSettings { it.copy(lastChannelId = chId) }
                        }
                    }
                })
            }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, LibraryCallback())
            .setSessionActivity(sessionActivityIntent)
            .build()

        // Keep Android Auto browse tree in sync whenever the user edits M3U playlists on the phone
        serviceScope.launch {
            repository.channels.drop(1).collect { channels ->
                val session = mediaLibrarySession ?: return@collect
                val playlists = repository.playlists.value
                val groupCount = channels.map { it.group.ifBlank { "ทั่วไป" } }.distinct().size
                session.notifyChildrenChanged(M3uMediaCatalog.ROOT_ID, 3, null)
                session.notifyChildrenChanged(M3uMediaCatalog.TAB_ALL_CHANNELS, channels.size, null)
                session.notifyChildrenChanged(M3uMediaCatalog.TAB_GROUPS, groupCount, null)
                session.notifyChildrenChanged(M3uMediaCatalog.TAB_PLAYLISTS, playlists.size, null)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaLibrarySession?.run {
            player.release()
            release()
        }
        mediaLibrarySession = null
        super.onDestroy()
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val root = toMediaItem(M3uMediaCatalog.rootNode())
            return Futures.immediateFuture(LibraryResult.ofItem(root, params))
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val node = M3uMediaCatalog.getItem(
                mediaId = mediaId,
                playlists = repository.playlists.value,
                channels = repository.channels.value
            )
            return if (node != null) {
                Futures.immediateFuture(LibraryResult.ofItem(toMediaItem(node), null))
            } else {
                Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
            }
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val nodes = M3uMediaCatalog.getChildren(
                parentId = parentId,
                playlists = repository.playlists.value,
                channels = repository.channels.value,
                page = page,
                pageSize = pageSize
            )
            val items = ImmutableList.copyOf(nodes.map { toMediaItem(it) })
            return Futures.immediateFuture(LibraryResult.ofItemList(items, params))
        }

        override fun onSearch(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<Void>> {
            val count = M3uMediaCatalog.search(query, repository.channels.value).size
            session.notifySearchResultChanged(browser, query, count, params)
            return Futures.immediateFuture(LibraryResult.ofVoid())
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val matches = M3uMediaCatalog.search(
                query = query,
                channels = repository.channels.value,
                page = page,
                pageSize = pageSize
            )
            val items = ImmutableList.copyOf(matches.map { toMediaItem(it) })
            return Futures.immediateFuture(LibraryResult.ofItemList(items, params))
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val channels = repository.channels.value
            val resolved = mediaItems.mapNotNull { requested ->
                resolveSingleMediaItem(requested, channels)
            }.toMutableList()
            return Futures.immediateFuture(resolved)
        }

        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val channels = repository.channels.value
            if (mediaItems.size == 1) {
                val targetId = mediaItems[0].mediaId
                val queue = M3uMediaCatalog.buildQueueForMediaId(
                    mediaId = targetId,
                    channels = channels,
                    lastChannelId = repository.settings.value.lastChannelId
                )
                if (queue != null && queue.channels.isNotEmpty()) {
                    activeChannel = queue.channels.getOrNull(queue.startIndex)
                    val playableItems = queue.channels.map { toMediaItem(M3uMediaCatalog.toChannelNode(it)) }
                    return Futures.immediateFuture(
                        MediaSession.MediaItemsWithStartPosition(
                            playableItems,
                            queue.startIndex,
                            C.TIME_UNSET
                        )
                    )
                }
            }

            val resolved = mediaItems.mapNotNull { requested ->
                resolveSingleMediaItem(requested, channels)
            }
            val safeStart = if (resolved.isEmpty()) C.INDEX_UNSET else startIndex.coerceIn(0, resolved.lastIndex)
            return Futures.immediateFuture(
                MediaSession.MediaItemsWithStartPosition(resolved, safeStart, startPositionMs)
            )
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val queue = M3uMediaCatalog.buildQueueForMediaId(
                mediaId = "",
                channels = repository.channels.value,
                lastChannelId = repository.settings.value.lastChannelId
            )
            if (queue == null || queue.channels.isEmpty()) {
                return Futures.immediateFailedFuture(UnsupportedOperationException("No M3U channels available"))
            }
            activeChannel = queue.channels.getOrNull(queue.startIndex)
            val items = queue.channels.map { toMediaItem(M3uMediaCatalog.toChannelNode(it)) }
            return Futures.immediateFuture(
                MediaSession.MediaItemsWithStartPosition(items, queue.startIndex, C.TIME_UNSET)
            )
        }
    }

    private fun resolveSingleMediaItem(requested: MediaItem, channels: List<M3uChannel>): MediaItem? {
        if (requested.localConfiguration?.uri != null) return requested
        val id = requested.mediaId
        val ch = when {
            id.startsWith(M3uMediaCatalog.PREFIX_CHANNEL) -> {
                val chId = id.removePrefix(M3uMediaCatalog.PREFIX_CHANNEL)
                channels.firstOrNull { it.id == chId }
            }
            !requested.requestMetadata.searchQuery.isNullOrBlank() -> {
                val query = requested.requestMetadata.searchQuery!!.trim()
                channels.firstOrNull {
                    it.name.contains(query, ignoreCase = true) ||
                        it.group.contains(query, ignoreCase = true)
                }
            }
            else -> channels.firstOrNull { it.id == id }
        } ?: return null

        return toMediaItem(M3uMediaCatalog.toChannelNode(ch))
    }

    private fun toMediaItem(node: MediaCatalogNode): MediaItem {
        val mediaType = when (node.kind) {
            MediaCatalogNodeKind.ROOT -> MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
            MediaCatalogNodeKind.FOLDER -> MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
            MediaCatalogNodeKind.PLAYLIST_FOLDER -> MediaMetadata.MEDIA_TYPE_FOLDER_PLAYLISTS
            MediaCatalogNodeKind.CHANNEL -> MediaMetadata.MEDIA_TYPE_RADIO_STATION
        }

        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(node.title)
            .setSubtitle(node.subtitle)
            .setArtist(node.subtitle)
            .setIsBrowsable(node.isBrowsable)
            .setIsPlayable(node.isPlayable)
            .setMediaType(mediaType)

        if (!node.artworkUrl.isNullOrBlank()) {
            metadataBuilder.setArtworkUri(Uri.parse(node.artworkUrl))
        }

        val builder = MediaItem.Builder()
            .setMediaId(node.mediaId)
            .setMediaMetadata(metadataBuilder.build())

        if (!node.streamUrl.isNullOrBlank()) {
            builder.setUri(node.streamUrl)
        }

        return builder.build()
    }

    /**
     * Dynamically applies each M3U channel's custom User-Agent & Referer headers when ExoPlayer
     * opens a stream during car playback or steering-wheel Next/Previous channel transitions.
     */
    private class ChannelAwareHttpDataSourceFactory(
        private val repository: AppRepository,
        private val activeChannelProvider: () -> M3uChannel?
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            ChannelAwareHttpDataSource(repository, activeChannelProvider)
    }

    private class ChannelAwareHttpDataSource(
        private val repository: AppRepository,
        private val activeChannelProvider: () -> M3uChannel?
    ) : DataSource {

        private val transferListeners = mutableListOf<TransferListener>()
        private var activeSource: DefaultHttpDataSource? = null

        override fun addTransferListener(transferListener: TransferListener) {
            transferListeners.add(transferListener)
            activeSource?.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val uriStr = dataSpec.uri.toString()
            val channel = repository.channels.value.firstOrNull { it.url == uriStr }
                ?: activeChannelProvider()
            val headers = mutableMapOf<String, String>()
            if (!channel?.referrer.isNullOrBlank()) {
                headers["Referer"] = channel!!.referrer!!
            }

            val delegate = DefaultHttpDataSource.Factory()
                .setUserAgent(channel?.userAgent ?: DEFAULT_AUDIO_UA)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(20_000)
                .apply {
                    if (headers.isNotEmpty()) {
                        setDefaultRequestProperties(headers)
                    }
                }
                .createDataSource()

            transferListeners.forEach { delegate.addTransferListener(it) }
            activeSource = delegate
            return delegate.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            return activeSource?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT
        }

        override fun getUri(): Uri? = activeSource?.uri

        override fun getResponseHeaders(): Map<String, List<String>> {
            return activeSource?.responseHeaders ?: emptyMap()
        }

        override fun close() {
            try {
                activeSource?.close()
            } finally {
                activeSource = null
            }
        }
    }

    companion object {
        private const val DEFAULT_AUDIO_UA =
            "Mozilla/5.0 (Linux; Android 14) J5PlayM3U/1.2 ExoPlayer"
    }
}
