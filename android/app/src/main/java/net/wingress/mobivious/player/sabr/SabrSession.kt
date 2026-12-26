package net.wingress.mobivious.player.sabr

import okhttp3.HttpUrl

// Deliberately no generated toString for transient player data.
internal class WebClient(val visitor: String, val version: String, val osName: String?, val osVersion: String?) {
    val clientName = 1 // WEB for subsequent SABR requests, even with a VISIONOS player response.
}

internal class SabrFormat(
    val itag: Int, val lastModified: Long, val xtags: String?, val mimeType: String,
    val initRange: LongRange, val indexRange: LongRange,
    val bitrate: Int = 0, val width: Int = 0, val height: Int = 0, val fps: Int = 0,
    val language: String? = null, val label: String? = null, val original: Boolean = false,
    val stable: Boolean = false
) {
    val container = mimeType.substringBefore(';')
    val audio = container.startsWith("audio/")
    val codec = Regex("""codecs="([A-Za-z0-9.]+)"""").find(mimeType)?.groupValues?.get(1)
        ?: when (itag) {
            140 -> "mp4a.40.2"
            134 -> "avc1.4d401e"
            else -> ""
        }
}

internal class SabrSession(
    val url: HttpUrl, val nonce: String, val client: WebClient, val ustreamer: ByteArray,
    val durationMs: Long, val formats: List<SabrFormat>
) {
    fun summary() = "candidate durationMs=$durationMs itags=${formats.map { it.itag }} " +
        "unprocessed=${url.queryParameterNames.intersect(setOf("n", "s"))}"
}
