package net.wingress.mobivious.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal const val NO_NATIVE_STREAM = "No playable stream is available. This instance may require Companion for Android playback."

internal enum class StreamKind { HLS, DASH, PROGRESSIVE }
internal data class PlaybackStream(val url: String, val kind: StreamKind)

internal fun VideoDetails.playbackStream(server: String, allowFixtureHttp: Boolean): PlaybackStream? {
    val base = server.toHttpUrlOrNull() ?: return null
    return listOf(hls to StreamKind.HLS, dash to StreamKind.DASH, fallback to StreamKind.PROGRESSIVE)
        .firstNotNullOfOrNull { (raw, kind) ->
            if (raw.isBlank()) return@firstNotNullOfOrNull null
            val url = base.resolve(raw) ?: return@firstNotNullOfOrNull null
            if (!url.isHttps && !(allowFixtureHttp && url.host in listOf("10.0.2.2", "127.0.0.1", "localhost"))) return@firstNotNullOfOrNull null
            PlaybackStream(url.toString(), kind)
        }
}
