package com.j5play.m3u.player

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamReconnectPolicyTest {

    @Test
    fun `retries network, timeout, and live-window errors for remote streams`() {
        val retryableCodes = listOf(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW,
            PlaybackException.ERROR_CODE_TIMEOUT,
            PlaybackException.ERROR_CODE_REMOTE_ERROR
        )

        retryableCodes.forEach { code ->
            assertTrue(
                "Expected errorCode $code to be retryable",
                StreamReconnectPolicy.isRetryableErrorCode(code, isLocalFile = false)
            )
        }
    }

    @Test
    fun `never auto-retries local video files`() {
        assertFalse(
            StreamReconnectPolicy.isRetryableErrorCode(
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                isLocalFile = true
            )
        )
        assertFalse(
            StreamReconnectPolicy.isRetryableErrorCode(
                PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                isLocalFile = true
            )
        )
    }

    @Test
    fun `does not retry decoder or format errors`() {
        val fatalCodes = listOf(
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
            PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED
        )

        fatalCodes.forEach { code ->
            assertFalse(
                "Expected errorCode $code NOT to be retryable",
                StreamReconnectPolicy.isRetryableErrorCode(code, isLocalFile = false)
            )
        }
    }

    @Test
    fun `returns progressive backoff schedule and stops after max retries`() {
        assertNull(StreamReconnectPolicy.nextDelayMs(0))
        assertNull(StreamReconnectPolicy.nextDelayMs(-1))

        assertEquals(2_000L, StreamReconnectPolicy.nextDelayMs(1))
        assertEquals(4_000L, StreamReconnectPolicy.nextDelayMs(2))
        assertEquals(7_000L, StreamReconnectPolicy.nextDelayMs(3))
        assertEquals(10_000L, StreamReconnectPolicy.nextDelayMs(4))
        assertEquals(15_000L, StreamReconnectPolicy.nextDelayMs(5))

        assertNull(StreamReconnectPolicy.nextDelayMs(StreamReconnectPolicy.MAX_AUTO_RETRIES + 1))
    }

    @Test
    fun `fails fast on permanent HTTP 4xx errors and retries transient 408, 429, 5xx`() {
        listOf(400, 401, 403, 404, 410, 451).forEach { status ->
            assertFalse(
                "Expected HTTP $status NOT to be retryable",
                StreamReconnectPolicy.isRetryableErrorCode(
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                    isLocalFile = false,
                    httpStatusCode = status
                )
            )
        }

        listOf(null, 408, 429, 500, 502, 503, 504).forEach { status ->
            assertTrue(
                "Expected HTTP $status to be retryable",
                StreamReconnectPolicy.isRetryableErrorCode(
                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                    isLocalFile = false,
                    httpStatusCode = status
                )
            )
        }
    }
}
