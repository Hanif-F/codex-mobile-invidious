package net.wingress.mobivious.player.sabr

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.Consumer
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleParser
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import java.io.InterruptedIOException
import java.util.UUID
import kotlinx.coroutines.*
import net.wingress.mobivious.BuildConfig
import net.wingress.mobivious.data.ApiContext
import net.wingress.mobivious.data.InstanceAccess
import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

// This local timeline carries only numbers and escaped rendition metadata. Media3's
// DashMediaPeriod and DefaultDashChunkSource handle scheduling, fMP4/WebM extraction and seeking.
private fun List<IndexedTrack>.durationMs() = maxOf { it.index.segments.last().endMs }

internal fun List<IndexedTrack>.timeline(): ByteArray = buildString {
    val duration = this@timeline.durationMs()
    append("""<MPD type="static" mediaPresentationDuration="PT${duration / 1000}.${(duration % 1000).toString().padStart(3, '0')}S" minBufferTime="PT1S"><Period start="PT0S">""")
    val groups = this@timeline.groupBy { if (it.format.audio) "audio-${it.id}" else it.format.codec.substringBefore('.') }
    for ((index, group) in groups.values.withIndex()) {
        val first = group.first().format
        append("""<AdaptationSet id="$index" contentType="${if (first.audio) "audio" else "video"}"""")
        first.language?.let { append(""" lang="$it"""") }
        append(">")
        if (first.audio) {
            val role = if (first.original) "main" else "dub"
            append("""<Role schemeIdUri="urn:mpeg:dash:role:2011" value="$role"/>""")
            val name = first.label ?: first.language ?: "Audio"
            val label = name.filter { it >= ' ' }.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            append("<Label>$label${if (first.stable) " · Stable Volume" else ""}</Label>")
        }
        for (track in group) with(track.format) {
            val id = track.id
            val bandwidth = bitrate.takeIf { it > 0 } ?: if (audio) 128000 else 800000
            append("""<Representation id="$id" mimeType="$container" codecs="$codec" bandwidth="$bandwidth"""")
            if (width > 0 && height > 0) append(""" width="$width" height="$height"""")
            if (fps > 0) append(""" frameRate="$fps"""")
            append(">")
            append("""<SegmentTemplate timescale="1000" initialization="$id/0" media="$id/${'$'}Number${'$'}" startNumber="1"><SegmentTimeline>""")
            for (segment in track.index.segments) append("""<S t="${segment.startMs}" d="${segment.endMs - segment.startMs}"/>""")
            append("</SegmentTimeline></SegmentTemplate></Representation>")
        }
        append("</AdaptationSet>")
    }
    append("</Period></MPD>")
}.encodeToByteArray()

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal class SabrMediaSource(
    private val session: AdaptiveSession, private val tracks: List<IndexedTrack>,
    private val context: ApiContext, private val access: InstanceAccess
) {
    companion object {
        @Volatile internal var expireForTest: ((Long) -> Boolean)? = null
        @Volatile internal var onDebugPlayer: ((ExoPlayer) -> Unit)? = null
    }

    val uri: Uri = Uri.parse("sabr://${UUID.randomUUID()}/timeline.mpd")
    val durationMs = tracks.durationMs()
    private val manifest = tracks.timeline()

    fun create(item: MediaItem, player: ExoPlayer): androidx.media3.exoplayer.source.MediaSource {
        if (BuildConfig.DEBUG) onDebugPlayer?.invoke(player)
        val captions = OkHttpDataSource.Factory(access.client(OkHttpClient.Builder().followRedirects(false).build()) { context })
            .setUserAgent("Mobivious/${BuildConfig.VERSION_NAME}")
        val server = context.server.toHttpUrl()
        val allowed = item.localConfiguration?.subtitleConfigurations.orEmpty().map { it.uri }.filter {
            val url = it.toString().toHttpUrlOrNull()
            url?.host == server.host && url.scheme == server.scheme && url.port == server.port
        }.toSet()
        val factory = DataSource.Factory {
            val local = ByteArrayDataSource { request ->
                if (request == uri) return@ByteArrayDataSource manifest
                valid(request.authority == uri.authority && request.pathSegments.size == 2)
                val track = tracks.firstOrNull { it.id.toString() == request.pathSegments[0] }
                    ?: throw SabrFailure("Unknown track")
                val sequence = request.lastPathSegment?.toIntOrNull() ?: throw SabrFailure("Unknown sequence")
                if (sequence == 0) return@ByteArrayDataSource track.index.init
                // Loader.cancelLoading interrupts this worker. runBlocking cancels the suspended
                // OkHttp call (including policy backoff); ByteArrayDataSource.close drops its bytes.
                try {
                    runBlocking {
                        val state = withContext(Dispatchers.Main.immediate) {
                            if (player.currentMediaItem?.localConfiguration?.uri != uri) throw CancellationException()
                            val offset = item.clippingConfiguration.startPositionMs
                            Buffer(player.playbackParameters.speed, player.currentPosition + offset,
                                player.bufferedPosition + offset, listOfNotNull(
                                    player.audioFormat?.id?.toIntOrNull(), player.videoFormat?.id?.toIntOrNull()).toSet())
                        }
                        session.load(track.id, sequence, state.speed, state.position, state.end, state.selected)
                    }
                } catch (_: InterruptedException) {
                    throw InterruptedIOException()
                } catch (_: CancellationException) {
                    throw InterruptedIOException()
                }
            }
            RoutingSource(local, captions, allowed)
        }
        return DefaultMediaSourceFactory(factory).setSubtitleParserFactory(SidecarParserFactory())
            .setLoadErrorHandlingPolicy(SabrLoadPolicy).createMediaSource(item)
    }

    // Media3 1.9.3 infers the duration of a progressive sidecar from the last sample's
    // timestamp plus 10 ms. Mark the end of the final WebVTT cue so seeking inside that
    // cue still lands in the text period, even for a file with just one cue.
    internal class SidecarParserFactory(
        private val delegate: SubtitleParser.Factory = DefaultSubtitleParserFactory()
    ) : SubtitleParser.Factory by delegate {
        override fun create(format: Format): SubtitleParser {
            val parser = delegate.create(format)
            if (format.sampleMimeType != MimeTypes.TEXT_VTT) return parser
            return object : SubtitleParser by parser {
                override fun parse(data: ByteArray, offset: Int, length: Int, options: SubtitleParser.OutputOptions,
                    output: Consumer<CuesWithTiming>) {
                    var endUs = C.TIME_UNSET
                    parser.parse(data, offset, length, options) {
                        endUs = maxOf(endUs, it.endTimeUs)
                        output.accept(it)
                    }
                    if (endUs > 0) output.accept(CuesWithTiming(emptyList(), endUs, 0))
                }
            }
        }
    }

    // The minimum count alone only controls when Loader exposes errors. A zero delay
    // still schedules a retry, bypassing the service's transient recovery budget.
    private object SabrLoadPolicy : DefaultLoadErrorHandlingPolicy(0) {
        override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo) = C.TIME_UNSET
        override fun getFallbackSelectionFor(
            fallbackOptions: LoadErrorHandlingPolicy.FallbackOptions,
            loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo
        ): LoadErrorHandlingPolicy.FallbackSelection? = null
    }

    private class Buffer(val speed: Float, val position: Long, val end: Long, val selected: Set<Int>)

    private class RoutingSource(private val local: DataSource, private val captions: DataSource.Factory, private val allowed: Set<Uri>) : DataSource {
        private val listeners = mutableListOf<TransferListener>()
        private var source: DataSource? = null
        override fun addTransferListener(listener: TransferListener) {
            listeners += listener
            local.addTransferListener(listener)
        }
        override fun open(dataSpec: DataSpec): Long {
            val selected = when (dataSpec.uri.scheme) {
                "sabr" -> local
                "http", "https" -> {
                    if (dataSpec.uri !in allowed) throw SabrFailure("Invalid caption address")
                    captions.createDataSource().also { listeners.forEach(it::addTransferListener) }
                }
                else -> throw SabrFailure("Invalid media address")
            }
            source = selected
            // ByteArrayDataSource reports local reads. The actual UMP download happens in open,
            // so report that interval to Media3's bandwidth meter for adaptive selection.
            if (selected !== local || dataSpec.uri.lastPathSegment?.toIntOrNull() == null ||
                dataSpec.uri.lastPathSegment == "0") return selected.open(dataSpec)
            listeners.forEach { it.onTransferInitializing(this, dataSpec, true) }
            listeners.forEach { it.onTransferStart(this, dataSpec, true) }
            try {
                val size = selected.open(dataSpec)
                if (size > 0) listeners.forEach { it.onBytesTransferred(this, dataSpec, true, size.toInt()) }
                return size
            } finally {
                listeners.forEach { it.onTransferEnd(this, dataSpec, true) }
            }
        }
        override fun getUri() = source?.uri
        override fun read(buffer: ByteArray, offset: Int, length: Int) = checkNotNull(source).read(buffer, offset, length)
        override fun close() { source?.close(); source = null }
    }
}
