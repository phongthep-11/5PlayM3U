package com.j5play.m3u.player

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource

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
     * Evaluates a live Media3 [PlaybackException], inspecting nested HTTP status codes so
     * permanent client errors (e.g. HTTP 401/403/404/410) fail fast instead of retrying for 38s.
     */
    @OptIn(UnstableApi::class)
    fun isRetryable(error: PlaybackException, isLocalFile: Boolean): Boolean {
        val httpStatus = extractHttpStatusCode(error)
        return isRetryableErrorCode(
            errorCode = error.errorCode,
            isLocalFile = isLocalFile,
            httpStatusCode = httpStatus
        )
    }

    /**
     * Extracts the HTTP status code from a nested [HttpDataSource.InvalidResponseCodeException] if present.
     */
    @OptIn(UnstableApi::class)
    fun extractHttpStatusCode(error: Throwable?): Int? {
        var current: Throwable? = error
        var depth = 0
        while (current != null && depth < 10) {
            if (current is HttpDataSource.InvalidResponseCodeException) {
                return current.responseCode
            }
            current = current.cause
            depth++
        }
        return null
    }

    /**
     * Returns true for transient HTTP responses (408 timeout, 429 rate-limit, 5xx server errors)
     * and false for permanent 4xx errors (400, 401, 403, 404, 410, etc.).
     */
    fun isRetryableHttpStatus(statusCode: Int?): Boolean {
        if (statusCode == null) return true
        return statusCode == 408 || statusCode == 429 || statusCode in 500..599
    }

    /**
     * Returns true for network, IO, timeout, transient HTTP, and live-window behind errors that typically
     * recover on reconnect, and false for local file / permanent HTTP 4xx / unsupported format / decoder errors.
     */
    fun isRetryableErrorCode(
        errorCode: Int,
        isLocalFile: Boolean,
        httpStatusCode: Int? = null
    ): Boolean {
        if (isLocalFile) return false
        return when (errorCode) {
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> isRetryableHttpStatus(httpStatusCode)
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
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
