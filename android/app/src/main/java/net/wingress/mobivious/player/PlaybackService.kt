package net.wingress.mobivious.player

import android.app.PendingIntent
import android.content.Intent
import android.os.PowerManager
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionError
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.*
import net.wingress.mobivious.MainActivity
import net.wingress.mobivious.MobiviousApplication
import net.wingress.mobivious.data.*
import android.os.SystemClock
import android.util.Log
import java.util.UUID
import org.json.JSONObject

internal const val SKIP_PLAYBACK_POSITION = "skipPlaybackPosition"
internal const val CAN_COMPLETE_HISTORY = "canCompleteHistory"

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackService : MediaSessionService() {
    companion object {
        const val SET_DISPLAY_TITLE = "mobivious.dearrow.title"
        const val SET_HISTORY_SETTINGS = "mobivious.history.settings"
        const val SPONSOR_STATE = "mobivious.sponsorblock.state"
        const val SPONSOR_CONFIGURE = "mobivious.sponsorblock.configure"
        const val SPONSOR_SKIP = "mobivious.sponsorblock.skip"
        const val SPONSOR_DISMISS = "mobivious.sponsorblock.dismiss"
        const val CLIP_FULL_VIDEO = "mobivious.clip.fullVideo"
        const val DOWNLOAD_START = "mobivious.download.start"
        const val QUEUE_START = "mobivious.queue.start"
        const val QUEUE_INSERT = "mobivious.queue.insert"
        const val QUEUE_REMOVE = "mobivious.queue.remove"
        const val QUEUE_DELETE_SOURCE = "mobivious.queue.delete_source"
        const val QUEUE_RETRY = "mobivious.queue.retry"
        const val QUEUE_REFRESH = "mobivious.queue.refresh"
        const val QUEUE_MORE = "mobivious.queue.more"
        const val QUEUE_CLOSE = "mobivious.queue.close"
        const val QUEUE_STATE = "mobivious.queue.state"
        const val QUEUE_SETTINGS = "mobivious.queue.settings"
        const val VIDEO_AUTO = "mobivious.video.auto"
        const val VIDEO_SELECT = "mobivious.video.select"
        const val AUDIO_SELECT = "mobivious.audio.select"
        val QUEUE_COMMANDS = listOf(DOWNLOAD_START, CLIP_FULL_VIDEO, QUEUE_START, QUEUE_INSERT, QUEUE_REMOVE, QUEUE_DELETE_SOURCE, QUEUE_RETRY, QUEUE_REFRESH, QUEUE_MORE, QUEUE_CLOSE, QUEUE_STATE, QUEUE_SETTINGS, VIDEO_AUTO, VIDEO_SELECT, AUDIO_SELECT)
    }
    private lateinit var player: ExoPlayer
    private lateinit var session: MediaSession
    private lateinit var queue: QueueCoordinator
    private lateinit var sessionPlayer: QueueSessionPlayer
    private lateinit var recovery: BufferRecovery
    private lateinit var statistics: PlaybackStatisticsCollector
    private var recoveryOwner: Triple<ApiContext?, String, String?>? = null
    private var queueWasLoading = false
    private data class BufferSnapshot(val position: Long, val live: Boolean, val playing: Boolean,
        val tracks: TrackSelectionParameters, val speed: PlaybackParameters)
    private var recoverySnapshot: BufferSnapshot? = null
    private var recoveryDiagnostic = ""
    private var lastLoadFailure: Pair<Throwable, String>? = null
    private var lastLoadStage: String? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val app get() = application as MobiviousApplication
    private var owner: Account? = null
    private var ownerContext: ApiContext? = null
    private var history = false
    private var savePosition = false
    private var started = false
    private val recordedHistory = mutableSetOf<HistoryEvent>()
    private var playbackGeneration = 0L
    private var current: MediaItem? = null
    private val sponsor = SponsorBlockEngine()
    private var sponsorState = SponsorBlockPlayback()
    private var sponsorContext: ApiContext? = null
    private var sponsorToken = ""
    private var segmentJob: Job? = null
    private var segmentsRequested = false
    private var sponsorSeeking = false
    private var sponsorNotice = ""
    private var noticeUntil = 0L
    override fun onCreate() {
        super.onCreate()
        val mediaHttp = androidx.media3.datasource.okhttp.OkHttpDataSource.Factory(app.access.client(
            okhttp3.OkHttpClient.Builder().followSslRedirects(false).build()) { app.playbackQueue.value.context ?: app.api.context() })
            .setUserAgent("Mobivious/${net.wingress.mobivious.BuildConfig.VERSION_NAME}")
        val trackSelector = CodecAwareTrackSelector(this)
        player = ExoPlayer.Builder(this).setTrackSelector(trackSelector).setMediaSourceFactory(DefaultMediaSourceFactory(androidx.media3.datasource.DefaultDataSource.Factory(this, mediaHttp))).build().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
            setHandleAudioBecomingNoisy(true)
            setWakeMode(PowerManager.PARTIAL_WAKE_LOCK)
        }
        queue = QueueCoordinator(app, player, trackSelector, scope) { persist() }
        statistics = PlaybackStatisticsCollector(app, player, scope)
        recovery = BufferRecovery(scope, SystemClock::elapsedRealtime,
            refresh = { recoverySnapshot?.let(::refreshBuffer) },
            status = queue::recovering,
            outcome = { result, attempt -> Log.i("MobiviousRecovery", "$recoveryDiagnostic attempt=$attempt outcome=$result") })
        player.addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
            private fun subtitle(info: androidx.media3.exoplayer.source.LoadEventInfo) = player.currentMediaItem?.localConfiguration
                ?.subtitleConfigurations?.firstOrNull { it.uri == info.uri || it.uri == info.dataSpec.uri }
            private fun occurrence(event: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime): String? =
                if (event.windowIndex in 0 until event.timeline.windowCount) event.timeline.getWindow(event.windowIndex, androidx.media3.common.Timeline.Window())
                    .mediaItem.mediaMetadata.extras?.getString("occurrence") else null
            private fun stage(data: androidx.media3.exoplayer.source.MediaLoadData) = when (data.dataType) {
                C.DATA_TYPE_MANIFEST -> "manifest"
                C.DATA_TYPE_MEDIA_INITIALIZATION -> "initialization"
                C.DATA_TYPE_MEDIA -> "media"
                else -> "source"
            }
            override fun onLoadStarted(eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                loadEventInfo: androidx.media3.exoplayer.source.LoadEventInfo, mediaLoadData: androidx.media3.exoplayer.source.MediaLoadData) {
                val key = occurrence(eventTime) ?: player.currentMediaItem?.mediaMetadata?.extras?.getString("occurrence")
                if (key != null && key == app.playbackQueue.value.currentKey && subtitle(loadEventInfo) == null)
                    lastLoadStage = stage(mediaLoadData)
            }
            override fun onLoadError(eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                loadEventInfo: androidx.media3.exoplayer.source.LoadEventInfo, mediaLoadData: androidx.media3.exoplayer.source.MediaLoadData,
                error: java.io.IOException, wasCanceled: Boolean) {
                if (wasCanceled) return
                val key = occurrence(eventTime) ?: player.currentMediaItem?.takeIf {
                    mediaLoadData.dataType == C.DATA_TYPE_MANIFEST && it.localConfiguration?.uri == loadEventInfo.dataSpec.uri
                }?.mediaMetadata?.extras?.getString("occurrence") ?: return
                if (key != app.playbackQueue.value.currentKey) return
                net.wingress.mobivious.data.InstanceAccess.failure(error)?.let {
                    queue.accessError(it)
                    return
                }
                val track = subtitle(loadEventInfo)
                if (track == null) {
                    lastLoadFailure = error to stage(mediaLoadData)
                    return
                }
                app.captionFailure.value = CaptionLoadFailure(key, track.uri.toString(), track.language, track.label,
                    "Captions could not be loaded. Try another track or retry.")
            }
            override fun onLoadCompleted(eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                loadEventInfo: androidx.media3.exoplayer.source.LoadEventInfo, mediaLoadData: androidx.media3.exoplayer.source.MediaLoadData) {
                val track = subtitle(loadEventInfo) ?: return
                if (occurrence(eventTime) == app.captionFailure.value?.occurrence && track.uri.toString() == app.captionFailure.value?.uri) app.captionFailure.value = null
            }
        })
        sessionPlayer = QueueSessionPlayer(player, queue) { app.playbackQueue.value }
        queue.changed = {
            val state = app.playbackQueue.value
            val owner = Triple(state.context, state.token, state.currentKey)
            val changed = owner != recoveryOwner || state.loading && !queueWasLoading || state.context != app.api.context()
            recoveryOwner = owner; queueWasLoading = state.loading
            if (changed) { resetRecovery(); statistics.reset() }
            sessionPlayer.refresh()
        }
        session = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult =
                    if (controller.isTrusted || controller.packageName == packageName) MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().apply {
                            (listOf(SET_DISPLAY_TITLE, SET_HISTORY_SETTINGS, SPONSOR_STATE, SPONSOR_CONFIGURE, SPONSOR_SKIP, SPONSOR_DISMISS) + QUEUE_COMMANDS).forEach { add(SessionCommand(it, Bundle.EMPTY)) }
                        }.build()).build()
                    else MediaSession.ConnectionResult.reject()
                override fun onCustomCommand(session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle): ListenableFuture<SessionResult> {
                    if (controller.packageName != packageName) return Futures.immediateFuture(SessionResult(SessionError.ERROR_PERMISSION_DENIED))
                    if (customCommand.customAction in QUEUE_COMMANDS) return Futures.immediateFuture(queueCommand(customCommand.customAction, args))
                    if (customCommand.customAction == SET_HISTORY_SETTINGS) {
                        if (args.getString("mediaId") != player.currentMediaItem?.mediaId || ownerContext != app.api.context())
                            return Futures.immediateFuture(SessionResult(SessionError.ERROR_INVALID_STATE))
                        history = args.getBoolean("history") && owner != null && player.currentMediaItem?.mediaMetadata?.extras?.getBoolean("clip") != true
                        if (!history) recordedHistory.clear()
                        savePosition = player.currentMediaItem?.mediaMetadata?.extras?.getBoolean("clip") != true && (app.playbackQueue.value.current?.linkPlayback?.options?.savePosition ?: args.getBoolean("savePosition"))
                        app.watched.configure(ownerContext!!, savePosition)
                        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                    if (customCommand.customAction != SET_DISPLAY_TITLE) return Futures.immediateFuture(sponsorCommand(customCommand.customAction, args))
                    val item = player.currentMediaItem
                    val title = args.getString("title")
                    if (item != null && item.mediaMetadata.extras?.getBoolean("clip") != true && item.mediaId == args.getString("mediaId") && !title.isNullOrBlank()) {
                        val extras = Bundle(item.mediaMetadata.extras ?: Bundle.EMPTY).apply { putBoolean("dearrowMetadataOnly", true) }
                        player.replaceMediaItem(player.currentMediaItemIndex, item.buildUpon().setMediaMetadata(item.mediaMetadata.buildUpon().setTitle(title).setExtras(extras).build()).build())
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                override fun onAddMediaItems(session: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: List<MediaItem>): ListenableFuture<List<MediaItem>> =
                    Futures.immediateFuture(mediaItems.filter { it.localConfiguration?.uri?.scheme in listOf("https", "http") })
            }).build()
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val metadataOnly = current?.mediaMetadata?.extras?.getString("occurrence") == mediaItem?.mediaMetadata?.extras?.getString("occurrence") && current?.mediaId == mediaItem?.mediaId && mediaItem?.mediaMetadata?.extras?.getBoolean("dearrowMetadataOnly") == true && reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED
                current = mediaItem
                if (metadataOnly) return
                resetRecovery()
                app.captionFailure.value = null
                owner = app.store.account.value
                ownerContext = app.api.context()
                history = mediaItem?.mediaMetadata?.extras?.getBoolean("history") ?: false
                savePosition = mediaItem?.mediaMetadata?.extras?.getBoolean("savePosition") ?: false
                started = false
                recordedHistory.clear()
                playbackGeneration++
                if (mediaItem != null) app.watched.configure(ownerContext!!, savePosition)
                resetSponsor(mediaItem)
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) recovery.interrupted()
                if (isPlaying) {
                    started = true
                    recordHistory()
                } else persist()
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY && player.playerError == null) { recovery.ready(); recoverySnapshot = null }
                if (state == Player.STATE_ENDED) {
                    if (queue.enforceEnd()) persist()
                    else {
                        recordCompletion(ended = true)
                        persist(ended = true)
                        queue.advance(automatic = true)
                    }
                }
            }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (recovery.recovering) recoverySnapshot = recoverySnapshot?.copy(playing = playWhenReady)
            }
            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                if (recovery.recovering) recoverySnapshot = recoverySnapshot?.copy(speed = playbackParameters)
            }
            override fun onTrackSelectionParametersChanged(parameters: TrackSelectionParameters) {
                if (recovery.recovering) recoverySnapshot = recoverySnapshot?.copy(tracks = parameters)
            }
            override fun onPlayerError(error: PlaybackException) { playbackFailed(error) }
            override fun onPlayerErrorChanged(error: androidx.media3.common.PlaybackException?) { if (error == null) queue.playerError(null) }
            override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                recovery.interrupted()
                if (reason == Player.DISCONTINUITY_REASON_REMOVE) persist(item = oldPosition.mediaItem, position = oldPosition.positionMs)
                else if (reason == Player.DISCONTINUITY_REASON_SEEK) persist()
            }
            override fun onEvents(player: Player, events: Player.Events) { queue.applySelection(); queue.syncModeOverrides(); queue.enforceEnd(); evaluateSponsor() }
        })
        scope.launch { while (isActive) { delay(15_000); if (player.isPlaying) { recordHistory(); persist() } } }
        scope.launch {
            while (isActive) {
                delay(100)
                recovery.sample(player.isPlaying, player.currentPosition)
                queue.enforceEnd()
                if (player.isPlaying) recordCompletion()
                if (player.isPlaying || sponsorNotice.isNotEmpty()) evaluateSponsor()
            }
        }
        scope.launch { app.playbackSync.configurationChanges.collect {
            val context = ownerContext
            if (context == app.api.context() && current?.mediaMetadata?.extras?.getString("downloadId") != null) {
                val settings = app.playbackSync.settings(context!!)
                history = sameOwner(owner) && settings?.history == true
                if (!history) recordedHistory.clear()
                savePosition = settings?.position == true
                app.watched.configure(context, savePosition)
                if (player.isPlaying) recordHistory()
            }
        } }
        scope.launch { app.store.account.collect { if (sponsorContext != null && sponsorContext != app.api.context()) resetSponsor(player.currentMediaItem, readSettings = false) } }
        scope.launch { app.playbackContext.collect { context ->
            val previous = app.playbackQueue.value.context
            if (previous != null && previous != context) {
                if (context != null && app.access.retainPlayback(previous, context)) { resetRecovery(); queue.reauthenticate(context) }
                else queue.close()
            }
        } }
        scope.launch { app.dearrowTitles.titles.collect { queue.syncDisplayTitle() } }
        scope.launch { app.access.recovery.collect { restored -> restored?.let(queue::recoverAfterVerification) } }
        scope.launch { app.channelSpoilers.state.collect { queue.syncDisplayTitle(); sessionPlayer.refresh() } }
    }
    private fun queueCommand(action: String, args: Bundle): SessionResult {
        if (args.getString("server") != app.store.server || args.getString("account") != app.store.account.value?.username || args.getLong("generation") != app.store.contextGeneration)
            return SessionResult(SessionError.ERROR_INVALID_STATE)
        if (action == QUEUE_STATE) return SessionResult(SessionResult.RESULT_SUCCESS, Bundle().apply { putString("state", app.playbackQueue.value.json().toString()); putLong("positionMs", player.currentPosition); putLong("durationMs", player.duration); putBoolean("playing", player.playWhenReady) })
        if (action !in listOf(DOWNLOAD_START, QUEUE_START, QUEUE_INSERT, QUEUE_SETTINGS) && args.getString("token") != app.playbackQueue.value.token)
            return SessionResult(SessionError.ERROR_INVALID_STATE)
        when (action) {
            DOWNLOAD_START -> queue.startDownload(args.getString("downloadId").orEmpty())
            CLIP_FULL_VIDEO -> queue.fullVideo()
            QUEUE_START -> {
                val id = args.getString("id").orEmpty(); val source = args.getString("source")
                if ((id.isNotEmpty() && !SponsorBlockRules.validVideo(id)) || (source != null && !source.matches(Regex("^[A-Za-z0-9_-]{1,100}$"))) || id.isEmpty() && source == null)
                    return SessionResult(SessionError.ERROR_BAD_VALUE)
                val clip = args.getString("clip")?.let { raw -> runCatching { Clip.parse(JSONObject(raw), "", app.api.context().server) }.getOrNull()
                    ?: return SessionResult(SessionError.ERROR_BAD_VALUE) }
                if (clip != null && (source != null || clip.video.id != id)) return SessionResult(SessionError.ERROR_BAD_VALUE)
                queue.start(id, source, if (args.containsKey("index")) args.getInt("index") else null,
                    if (args.containsKey("seconds")) args.getLong("seconds") else null, args.getBoolean("audio"), sourceSeed = args.getString("seed"),
                    linkPlayback = args.getString("linkPlayback")?.let { raw -> runCatching { LinkPlayback.parse(JSONObject(raw)) }.getOrNull() }, clip = clip)
            }
            QUEUE_INSERT -> {
                val video = runCatching { ApiParser.video(JSONObject(args.getString("video") ?: "{}")) }.getOrNull()
                    ?: return SessionResult(SessionError.ERROR_BAD_VALUE)
                if (!SponsorBlockRules.validVideo(video.id)) return SessionResult(SessionError.ERROR_BAD_VALUE)
                queue.insert(video, args.getBoolean("next"))
            }
            QUEUE_REMOVE -> queue.remove(args.getString("key").orEmpty())
            QUEUE_DELETE_SOURCE -> queue.removeFromPlaylist(args.getString("key").orEmpty())
            QUEUE_RETRY -> { resetRecovery(); queue.retry() }
            QUEUE_REFRESH -> {
                val speed = args.getFloat("speed", 1f); val pitch = args.getFloat("pitch", 1f)
                if (!speed.isFinite() || speed !in .25f..2f || !pitch.isFinite() || pitch <= 0) return SessionResult(SessionError.ERROR_BAD_VALUE)
                val snapshot = (recoverySnapshot ?: bufferSnapshot()).copy(
                    position = PlaybackRules.seek(args.getLong("positionMs"), player.duration),
                    speed = PlaybackParameters(speed, pitch), playing = args.getBoolean("playing"))
                resetRecovery()
                refreshBuffer(snapshot)
            }
            QUEUE_MORE -> queue.more()
            QUEUE_CLOSE -> queue.close()
            QUEUE_SETTINGS -> queue.settings(AccountPreferences.parse(JSONObject(args.getString("settings") ?: "{}")))
            VIDEO_AUTO -> if (!queue.autoVideo(args.getString("occurrence").orEmpty())) return SessionResult(SessionError.ERROR_INVALID_STATE)
            VIDEO_SELECT, AUDIO_SELECT -> {
                val format = runCatching { Format.fromBundle(args.getBundle("format") ?: return SessionResult(SessionError.ERROR_BAD_VALUE)) }.getOrNull()
                    ?: return SessionResult(SessionError.ERROR_BAD_VALUE)
                val selected = if (action == AUDIO_SELECT) queue.manualAudio(args.getString("occurrence").orEmpty(), StreamKey.of(format))
                    else queue.manualVideo(args.getString("occurrence").orEmpty(), StreamKey.of(format))
                if (!selected) return SessionResult(SessionError.ERROR_INVALID_STATE)
            }
        }
        return SessionResult(SessionResult.RESULT_SUCCESS)
    }
    private fun resetRecovery() {
        recovery.reset(); recoverySnapshot = null; lastLoadFailure = null; lastLoadStage = null
    }
    private fun bufferSnapshot() = BufferSnapshot(player.currentPosition, player.isCurrentMediaItemLive ||
        player.currentTimeline.isEmpty && app.playbackQueue.value.details?.video?.live == true,
        player.playWhenReady, player.trackSelectionParameters, player.playbackParameters)

    private fun refreshBuffer(snapshot: BufferSnapshot) {
        statistics.reset()
        // Keep the service's TrackGroups: MediaSession rewrites controller group IDs.
        player.stop()
        if (snapshot.live) player.seekToDefaultPosition() else player.seekTo(PlaybackRules.seek(snapshot.position, player.duration))
        player.trackSelectionParameters = snapshot.tracks
        player.playbackParameters = snapshot.speed
        player.prepare(); player.playWhenReady = snapshot.playing
    }
    private fun playbackFailed(error: PlaybackException) {
        val state = app.playbackQueue.value
        net.wingress.mobivious.data.InstanceAccess.failure(error)?.let {
            if (it.context != null && it.context != app.api.context()) return
            recovery.ready(); queue.accessError(it); return
        }
        if (state.loading || state.context != app.api.context() || state.currentKey == null ||
            player.currentMediaItem?.mediaMetadata?.extras?.getString("occurrence") != state.currentKey) return
        val stage = lastLoadFailure?.takeIf { load -> generateSequence(error as Throwable) { it.cause }.take(8).any { it === load.first } }?.second ?: lastLoadStage
        recoveryDiagnostic = BufferRecoveryPolicy.diagnostic(state.current?.video?.id.orEmpty(), error, stage)
        val uri = player.currentMediaItem?.localConfiguration?.uri
        val proxiedLive = uri?.scheme == "sabr" && uri.path == "/live"
        val streamed = state.current?.downloadId == null && (proxiedLive || uri?.scheme in listOf("https", "http"))
        val transientSabr = player.currentMediaItem?.localConfiguration?.uri?.scheme == "sabr" &&
            generateSequence(error as Throwable) { it.cause }.take(8)
                .filterIsInstance<net.wingress.mobivious.player.sabr.SabrFailure>().any { it.transient }
        if (BufferRecoveryPolicy.eligible(error, streamed || transientSabr, stage)) {
            if (!recovery.recovering) recoverySnapshot = bufferSnapshot().let {
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) it.copy(live = true) else it
            }
            if (recovery.failed(error)) return
        } else {
            resetRecovery()
            Log.i("MobiviousRecovery", "$recoveryDiagnostic outcome=ineligible")
        }
        queue.playerError(if (state.current?.downloadId != null) "Offline playback failed. Check the downloaded files or retry the download."
            else if (proxiedLive) "Live playback failed. Retry to refresh the broadcast through this instance."
            else if (BufferRecoveryPolicy.manifestUnavailable(error, stage)) "The instance refused the media manifest. Companion may be unavailable. Retry to refresh the stream."
            else "Playback failed. Retry to refresh the stream.")
    }
    private fun resetSponsor(item: MediaItem?, readSettings: Boolean = true) {
        segmentJob?.cancel(); segmentJob = null; segmentsRequested = false
        sponsor.reset(); sponsorNotice = ""; noticeUntil = 0
        sponsorContext = if (item == null) null else app.api.context()
        sponsorToken = if (item == null) "" else UUID.randomUUID().toString()
        val raw = if (readSettings) item?.mediaMetadata?.extras?.getString("sponsorblock") else null
        sponsor.settings = runCatching { SponsorBlockSettings.parse(JSONObject(raw ?: "{}")) }.getOrDefault(SponsorBlockSettings())
        publishSponsor(SponsorBlockPlayback(item?.mediaId.orEmpty(), sponsorToken, sponsor.settings))
        evaluateSponsor()
    }
    private fun publishSponsor(value: SponsorBlockPlayback) {
        if (value != sponsorState) {
            sponsorState = value
            session.broadcastCustomCommand(SessionCommand(SPONSOR_STATE, Bundle.EMPTY), Bundle().apply { putString("state", value.json().toString()) })
        }
    }
    private fun evaluateSponsor() {
        if (sponsorSeeking || sponsorContext == null) return
        if (sponsorContext != app.api.context()) { resetSponsor(player.currentMediaItem, readSettings = false); return }
        val item = player.currentMediaItem ?: return
        sponsor.observePosition(player.currentPosition)
        val usable = item.mediaMetadata.extras?.getString("downloadId") == null && item.mediaMetadata.extras?.getBoolean("clip") != true && sponsor.settings.usable && item.mediaMetadata.extras?.getBoolean("liveNow") != true &&
            !player.isCurrentMediaItemLive && player.isCurrentMediaItemSeekable && player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
        if (usable && !segmentsRequested && SponsorBlockRules.validVideo(item.mediaId)) {
            segmentsRequested = true
            val context = sponsorContext!!; val token = sponsorToken
            segmentJob = scope.launch {
                try {
                    val segments = app.api.sponsorBlock(item.mediaId, context)
                    if (token == sponsorToken && context == app.api.context()) { sponsor.segments = segments; evaluateSponsor() }
                } catch (e: CancellationException) { throw e } catch (_: Exception) { /* Playback remains usable without segment data. */ }
            }
        }
        if (!usable || player.duration <= 0 || player.playerError != null) {
            sponsorNotice = ""
            publishSponsor(SponsorBlockPlayback(item.mediaId, sponsorToken, sponsor.settings)); return
        }
        var decision = sponsor.evaluate(player.currentPosition, player.duration)
        decision.seek?.let { position ->
            sponsorSeeking = true
            try { player.seekTo(queue.clampSeek(position)) } finally { sponsorSeeking = false }
            sponsorNotice = "Skipped ${decision.categories.joinToString(", ") { it.label }}"
            noticeUntil = SystemClock.elapsedRealtime() + 3000
            decision = sponsor.evaluate(player.currentPosition, player.duration)
        }
        if (SystemClock.elapsedRealtime() >= noticeUntil) sponsorNotice = ""
        val remaining = decision.active?.let { ((minOf(it.end, player.duration) - player.currentPosition).coerceAtLeast(0) + 999) / 1000 } ?: 0
        publishSponsor(SponsorBlockPlayback(item.mediaId, sponsorToken, sponsor.settings, decision.visible, decision.active, remaining, sponsorNotice))
    }
    private fun sponsorCommand(action: String, args: Bundle): SessionResult {
        if (action == SPONSOR_STATE) return SessionResult(SessionResult.RESULT_SUCCESS, Bundle().apply { putString("state", sponsorState.json().toString()) })
        if (action !in listOf(SPONSOR_CONFIGURE, SPONSOR_SKIP, SPONSOR_DISMISS)) return SessionResult(SessionError.ERROR_NOT_SUPPORTED)
        if (args.getString("token") != sponsorToken || sponsorToken.isEmpty() || args.getString("mediaId") != player.currentMediaItem?.mediaId || sponsorContext != app.api.context())
            return SessionResult(SessionError.ERROR_INVALID_STATE)
        when (action) {
            SPONSOR_CONFIGURE -> {
                val config = runCatching { SponsorBlockSettings.parse(JSONObject(args.getString("settings") ?: "{}")) }.getOrNull()
                    ?: return SessionResult(SessionError.ERROR_BAD_VALUE)
                sponsor.settings = config.copy(channels = emptyMap())
            }
            SPONSOR_SKIP, SPONSOR_DISMISS -> {
                evaluateSponsor()
                val active = sponsorState.active?.takeIf { it.id == args.getString("segment") } ?: return SessionResult(SessionError.ERROR_INVALID_STATE)
                if (action == SPONSOR_DISMISS) sponsor.dismiss(active.id)
                else {
                    val end = minOf(active.end, player.duration)
                    if (end <= player.currentPosition) return SessionResult(SessionError.ERROR_INVALID_STATE)
                    player.seekTo(queue.clampSeek(end))
                }
            }
        }
        evaluateSponsor()
        return SessionResult(SessionResult.RESULT_SUCCESS)
    }
    private fun sameOwner(account: Account?): Boolean = account != null && account == app.store.account.value && account.server == app.store.server
    private fun recordCompletion(ended: Boolean = false) {
        if (!history || !started || HistoryEvent.COMPLETE in recordedHistory || player.isCurrentMediaItemLive ||
            current?.mediaMetadata?.extras?.getBoolean(CAN_COMPLETE_HISTORY) != true) return
        if (PlaybackRules.reachedCompletion(player.currentPosition, player.duration, ended))
            recordHistory(HistoryEvent.COMPLETE)
    }

    private fun recordHistory(event: HistoryEvent = HistoryEvent.VISIT) {
        if (event in recordedHistory || !history || !sameOwner(owner) || ownerContext != app.api.context()) return
        val item = current ?: return
        if (item.mediaMetadata.extras?.getBoolean("clip") == true) return
        val context = ownerContext ?: return
        val generation = playbackGeneration
        recordedHistory.add(event)
        app.playbackScope.launch {
            try { app.watched.recordWatched(context, item.mediaId, event) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { if (generation == playbackGeneration && context == ownerContext) recordedHistory.remove(event) }
        }
    }
    private fun persist(ended: Boolean = false, item: MediaItem? = current, position: Long = player.currentPosition) {
        if (item?.mediaMetadata?.extras?.getBoolean(SKIP_PLAYBACK_POSITION) == true) return
        item?.mediaMetadata?.extras?.getString("downloadId")?.let { id ->
            val localPosition = if (ended || player.duration > 0 && position >= player.duration - 2000) 0 else position
            if (started) app.playbackScope.launch { app.downloads.position(id, localPosition) }
        }
        if (!started || !savePosition || item == null || item.mediaMetadata.extras?.getBoolean("clip") == true || ownerContext != app.api.context()) return
        val duration = player.duration.takeIf { it > 0 }?.div(1000) ?: 0
        val value = PlaybackRules.save(position / 1000, duration, ended)
        val context = ownerContext ?: return
        app.playbackScope.launch {
            try { app.watched.savePosition(context, item.mediaId, value) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { /* Device resume and indicators retain the local save. */ }
        }
    }
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession = session
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "mobivious.toggle" -> if (player.playWhenReady) player.pause() else { if (app.playbackQueue.value.current?.clip != null && player.playbackState == Player.STATE_ENDED) player.seekTo(0); val bound = app.playbackQueue.value.current?.linkPlayback; if (bound?.endMs != null && player.currentPosition >= bound.endMs) player.seekTo(bound.startMs ?: 0); player.play() }
            "mobivious.rewind" -> player.seekTo(queue.clampSeek(player.currentPosition - queue.seekIncrementMs))
            "mobivious.forward" -> player.seekTo(queue.clampSeek(player.currentPosition + queue.seekIncrementMs))
            else -> return super.onStartCommand(intent, flags, startId)
        }
        return START_NOT_STICKY
    }
    override fun onTaskRemoved(rootIntent: Intent?) { if (!player.playWhenReady || !app.store.background) { player.pause(); stopSelf() } }
    override fun onDestroy() { queue.close(); statistics.release(); scope.cancel(); session.release(); sessionPlayer.release(); player.release(); super.onDestroy() }
}
