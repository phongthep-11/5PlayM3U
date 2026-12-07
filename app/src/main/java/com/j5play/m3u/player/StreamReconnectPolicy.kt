package com.j5play.m3u.player

import androidx.media3.common.PlaybackException

/**
 * Smart exponential-backoff reconnect policy for flaky IPTV / M3U live streams.
 * Resets automatically once playback reaches STATE_READY.
 */
object StreamReconnectPolicy {

    const val MAX_AUTO_RETRIES = 5

    private val backoffScheduleMs = longArrayOf(
        2_000L,
        4_000L,
        7_000L,
        10_000L,
        15_000L
    )

    /**
     * Returns true for network, IO, timeout, and live-window behind errors that typically
     * recover on reconnect, and false for local file / unsupported format / decoder errors.
     */
    fun isRetryableErrorCode(errorCode: Int, isLocalFile: Boolean): Boolean {
        if (isLocalFile) return false
        return when (errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW,
            PlaybackException.ERROR_CODE_TIMEOUT,
            PlaybackException.ERROR_CODE_REMOTE_ERROR -> true
            else -> false
        }
    }

    /**
     * Returns delay in milliseconds for the 1-based retry attempt (1..MAX_AUTO_RETRIES),
     * or null if retries are exhausted.
     */
    fun nextDelayMs(attemptNumber: Int): Long? {
        if (attemptNumber !in 1..MAX_AUTO_RETRIES) return null
        return backoffScheduleMs[(attemptNumber - 1).coerceIn(0, backoffScheduleMs.lastIndex)]
    }
}
