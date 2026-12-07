package com.j5play.m3u.web

data class SharedLinkPayload(
    val url: String,
    val titleHint: String?
)

/**
 * Extracts HTTP/HTTPS URLs and optional title text from Android Share sheet payloads
 * (e.g. sharing a video from the official YouTube app: "Title https://youtu.be/abc123?si=xyz").
 */
object ShareIntentParser {

    private val urlRegex = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)

    fun parseSharedText(sharedText: String?, sharedSubject: String? = null): SharedLinkPayload? {
        if (sharedText.isNullOrBlank()) return null
        val match = urlRegex.find(sharedText) ?: return null
        val rawUrl = match.value.trimEnd('.', ',', ')', ']', ';')
        val leftoverText = sharedText.replace(match.value, "")
            .replace("\r", " ")
            .replace("\n", " ")
            .trim()
            .trim('-', '|', ':', '•')
            .trim()

        val title = sharedSubject?.trim()?.takeIf { it.isNotBlank() }
            ?: leftoverText.takeIf { it.isNotBlank() }

        return SharedLinkPayload(url = rawUrl, titleHint = title)
    }
}
