package net.wingress.mobivious.player.sabr

import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun deviceSupports(context: android.content.Context, track: SabrFormat): Boolean {
    val mime = MimeTypes.getMediaMimeType(track.codec) ?: return false
    val format = Format.Builder().setSampleMimeType(mime).setCodecs(track.codec).apply {
        if (track.width > 0 && track.height > 0) setWidth(track.width).setHeight(track.height)
        if (track.fps > 0) setFrameRate(track.fps.toFloat())
    }.build()
    return try {
        MediaCodecUtil.getDecoderInfos(mime, false, false).any { it.isFormatSupported(context, format) }
    } catch (_: MediaCodecUtil.DecoderQueryException) {
        false
    }
}

// Keep a single supported encoding per audio variant. The same itag may identify many languages.
internal fun List<SabrFormat>.renditions(supported: (SabrFormat) -> Boolean): List<SabrFormat> {
    val playable = distinctBy { Triple(it.itag, it.lastModified, it.xtags) }.filter {
        val family = it.codec.substringBefore('.')
        when (it.container) {
            "video/mp4" -> family in listOf("avc1", "av01")
            "video/webm" -> family in listOf("vp9", "vp09", "av01")
            "audio/mp4" -> family == "mp4a"
            "audio/webm" -> family == "opus"
            else -> false
        } && supported(it)
    }
    val audio = playable.filter { it.audio }
        .sortedWith(compareByDescending<SabrFormat> { it.original }.thenBy { it.stable }
            .thenBy { it.language }.thenByDescending { it.itag == 140 }.thenByDescending { it.bitrate })
        .distinctBy { Triple(it.language, it.stable, it.label) }
    val video = playable.filterNot { it.audio }.sortedBy { it.itag }
    if (audio.isEmpty() || video.isEmpty()) throw SabrFailure("No supported audio/video combination")
    return audio + video
}
