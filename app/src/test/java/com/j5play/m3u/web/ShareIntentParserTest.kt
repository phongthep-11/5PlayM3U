package com.j5play.m3u.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ShareIntentParserTest {

    @Test
    fun extractsYouTubeUrlAndTitleFromSharedText() {
        val parsed = ShareIntentParser.parseSharedText(
            sharedText = "รีวิว JAECOO 5 EV จัดเต็ม https://youtu.be/dQw4w9WgXcQ?si=abc123",
            sharedSubject = null
        )
        assertNotNull(parsed)
        assertEquals("https://youtu.be/dQw4w9WgXcQ?si=abc123", parsed!!.url)
        assertEquals("รีวิว JAECOO 5 EV จัดเต็ม", parsed.titleHint)
    }

    @Test
    fun prefersExplicitSubjectAndStripsTrailingPunctuation() {
        val parsed = ShareIntentParser.parseSharedText(
            sharedText = "Check this out (https://m.youtube.com/watch?v=xyz987).",
            sharedSubject = "Official Video"
        )
        assertNotNull(parsed)
        assertEquals("https://m.youtube.com/watch?v=xyz987", parsed!!.url)
        assertEquals("Official Video", parsed.titleHint)
    }

    @Test
    fun returnsNullWhenNoHttpUrlPresent() {
        assertNull(ShareIntentParser.parseSharedText("plain text without url"))
        assertNull(ShareIntentParser.parseSharedText(null))
    }
}
