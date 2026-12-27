package net.wingress.mobivious.player.sabr

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.ExoPlayer
import java.io.IOException
import kotlinx.coroutines.*
import net.wingress.mobivious.BuildConfig
import net.wingress.mobivious.data.*
import okhttp3.HttpUrl.Companion.toHttpUrl

internal sealed interface PlaybackResolution {
    class Standard(val stream: PlaybackStream) : PlaybackResolution
    class Live(val source: LivePlayback) : PlaybackResolution
    class Sabr(val source: SabrMediaSource) : PlaybackResolution
    class Failure(val message: String, val access: InstanceAccessException? = null, val retryable: Boolean = true) : PlaybackResolution
}

internal fun Int.deniesPlayback() = this in listOf(401, 403, 407, 429, 451)

// Immediate results also drive the preview button before the asynchronous player setup.
internal class PlaybackPlan(details: VideoDetails, server: String, mode: PlaybackMode) {
    private val standard by lazy {
        details.playbackStream(server, BuildConfig.ALLOW_FIXTURE_HTTP)?.let { PlaybackResolution.Standard(it) }
    }
    val immediate: PlaybackResolution? = when {
        details.notice.isNotBlank() || details.video.unavailable || details.video.membersOnly ||
            details.upcoming == true && !details.video.live ->
            PlaybackResolution.Failure(details.notice.ifBlank { "This video is unavailable." }, retryable = false)
        mode == PlaybackMode.COMPANION_ONLY -> standard ?: PlaybackResolution.Failure(NO_NATIVE_STREAM, retryable = false)
        // Live metadata can advertise adaptive formats without a usable Companion manifest.
        mode == PlaybackMode.AUTOMATIC -> standard?.takeIf { !details.video.live || it.stream.kind == StreamKind.HLS }
        else -> null
    }

    suspend fun resolve(sabr: suspend () -> PlaybackResolution): PlaybackResolution {
        immediate?.let { return it }
        return try {
            sabr()
        } catch (e: InstanceAccessException) {
            PlaybackResolution.Failure(e.message.orEmpty(), e)
        } catch (e: IOException) {
            when {
                e is ApiException && e.status.deniesPlayback() ->
                    PlaybackResolution.Failure("The instance denied proxy access (HTTP ${e.status}). Check access before retrying.")
                e is SabrFailure && e.denied -> PlaybackResolution.Failure(e.message.orEmpty())
                e is ProbeFailure && e.denied -> PlaybackResolution.Failure(e.message.orEmpty())
                else -> standard ?: PlaybackResolution.Failure("Could not open the SABR stream. Check the instance proxy and retry.")
            }
        } catch (_: IllegalArgumentException) {
            standard ?: PlaybackResolution.Failure("Unsupported SABR stream. Retry or choose another instance.")
        } catch (_: org.json.JSONException) {
            standard ?: PlaybackResolution.Failure("Invalid SABR player response. Retry or choose another instance.")
        }
    }
}

internal suspend fun resolveSabr(
    app: Context, api: InvidiousApi, access: InstanceAccess, context: ApiContext, details: VideoDetails,
    current: () -> Boolean
): PlaybackResolution = withContext(Dispatchers.IO) {
    val initial = withTimeoutOrNull(60_000) { discoverPlayer(api, context, details.video.id) }
        ?: throw SabrFailure("Discovery timeout", transient = true)
    initial.body.requirePlayable()
    liveManifest(initial.body, details.video.id)?.let {
        return@withContext PlaybackResolution.Live(LivePlayback(it, context, access))
    }
    if (details.video.live) throw SabrFailure("Live stream unavailable")
    var first: SabrSession? = initial.vod()
    val session = AdaptiveSession({
        withTimeoutOrNull(60_000) {
            if (!current()) throw CancellationException("Playback replaced")
            val candidate = first ?: discoverSession(api, context, details.video.id)
            first = null
            candidate.initialize(app, context, access, current)
        } ?: throw SabrFailure("Session timeout", transient = true)
    })
    val tracks = session.prepare()
    PlaybackResolution.Sabr(SabrMediaSource(session, tracks, context, access))
}

internal fun PlaybackResolution.configure(item: MediaItem.Builder, local: Boolean, region: String? = null): MediaItem.Builder =
    when (this) {
        is PlaybackResolution.Failure -> throw access ?: IOException(message)
        is PlaybackResolution.Live -> item.setUri(source.uri).setMimeType(source.manifest.mime)
        is PlaybackResolution.Sabr -> item.setUri(source.uri).setMimeType(MimeTypes.APPLICATION_MPD)
        is PlaybackResolution.Standard -> item.setUri(stream.url.toHttpUrl().newBuilder()
            .setQueryParameter("local", local.toString()).apply { region?.let { setQueryParameter("region", it) } }
            .build().toString()).setMimeType(when (stream.kind) {
                StreamKind.HLS -> MimeTypes.APPLICATION_M3U8
                StreamKind.DASH -> MimeTypes.APPLICATION_MPD
                StreamKind.PROGRESSIVE -> MimeTypes.VIDEO_MP4
            })
    }

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun PlaybackResolution.install(player: ExoPlayer, item: MediaItem, positionMs: Long) {
    if (this is PlaybackResolution.Sabr) player.setMediaSource(source.create(item, player), positionMs)
    else if (this is PlaybackResolution.Live) source.install(player, item, positionMs)
    else player.setMediaItem(item, positionMs)
}
