package net.wingress.mobivious

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.SurfaceView
import android.view.ViewGroup
import androidx.compose.ui.test.*
import androidx.lifecycle.Lifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.video.VideoFrameMetadataListener
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import net.wingress.mobivious.data.PlaybackMode
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import net.wingress.mobivious.SabrFixture.Fault
import net.wingress.mobivious.data.Account
import net.wingress.mobivious.data.AccountPreferences
import net.wingress.mobivious.data.Clip
import net.wingress.mobivious.ui.ClipEditorState
import net.wingress.mobivious.player.PlaybackService
import net.wingress.mobivious.player.StreamCatalog
import net.wingress.mobivious.player.StreamChoice
import net.wingress.mobivious.player.sabr.SabrMediaSource
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class SabrPlaybackSmokeTest {
    @get:Rule val compose = createServiceComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var activity: MainActivity
    private val vm get() = activity.model
    private fun ui(action: () -> Unit) = compose.runOnUiThread(action)
    private val frames = ConcurrentLinkedQueue<Pair<Long, Long>>()
    private var player: ExoPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val listener = VideoFrameMetadataListener { ptsUs, releaseNs, _, _ ->
        handler.post {
            val p = player ?: return@post
            if (p.isPlaying && p.audioFormat != null && p.audioDecoderCounters?.renderedOutputBufferCount ?: 0 > 0) {
                val clock = p.currentPosition + ((releaseNs - System.nanoTime()) / 1_000_000 * p.playbackParameters.speed).toLong()
                frames.add(ptsUs / 1000 to abs(clock - ptsUs / 1000))
            }
        }
    }

    private fun until(condition: () -> Boolean) {
        try { compose.waitUntil(90_000, condition) }
        catch (e: Throwable) {
            val state = vm.playback.value
            throw AssertionError("state=${state.playerState} position=${state.position} error=${state.error != null} frames=${frames.size}", e)
        }
    }
    private fun ready() = !vm.queue.value.loading && !vm.queue.value.recovering &&
        vm.playback.value.error == null && vm.playback.value.playerState == Player.STATE_READY

    private fun launch(origin: String, autoplay: Boolean = true) {
        check(BuildConfig.DEBUG)
        activity = instrumentation.startActivitySync(Intent(instrumentation.targetContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)) as MainActivity
        ui {
            vm.closePlayer(); vm.store.save(null); vm.switchServer(origin)
            vm.store.guestPreferences(AccountPreferences(autoplay = autoplay, savePosition = false))
            vm.refreshSharedSettings()
            val surface = SurfaceView(activity)
            activity.addContentView(surface, ViewGroup.LayoutParams(128, 96))
            SabrMediaSource.onDebugPlayer = {
                player = it
                it.setVideoSurfaceView(surface)
                it.setVideoFrameMetadataListener(listener)
            }
        }
        until { vm.controller.value != null }
    }

    @After fun close() {
        SabrMediaSource.onDebugPlayer = null
        SabrMediaSource.expireForTest = null
        if (::activity.isInitialized) ui {
            player?.clearVideoFrameMetadataListener(listener)
            player = null
            vm.closePlayer(); vm.store.background = false; vm.store.pip = true
            vm.switchServer("http://127.0.0.1:18080")
            vm.store.guestPreferences(AccountPreferences())
            activity.finishAndRemoveTask()
        }
        fixture?.close()
    }

    private fun synchronizedAt(range: LongRange) {
        until { ready() && frames.count { it.first in range } >= 5 }
        val offsets = frames.filter { it.first in range }.map { it.second }.sorted()
        val median = offsets[offsets.size / 2]
        android.util.Log.i("SabrSync", "fromMs=${range.first} frames=${offsets.size} medianOffsetMs=$median")
        assertTrue("Video offset from audio-backed playback clock: $median ms", median < 180)
        ui {
            val p = checkNotNull(player)
            assertEquals("sabr", p.currentMediaItem?.localConfiguration?.uri?.scheme)
            assertTrue(p.currentTracks.isTypeSelected(C.TRACK_TYPE_AUDIO))
            assertTrue(p.currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO))
            assertTrue(p.videoSize.width > 0)
        }
    }

    @Test fun synchronizedPlaybackSeeksAndAdvancesAcrossBackground() {
        val args = InstrumentationRegistry.getArguments()
        val origin = args.getString("sabrInstance")
        val id = args.getString("sabrVideoId")
        Assume.assumeTrue("Requires an authorized SABR instance and public VOD", origin != null || id != null)
        launch(requireNotNull(origin))
        ui { vm.play(requireNotNull(id), 1) }
        synchronizedAt(1000L..5000L)
        ui { vm.controller.value!!.pause() }
        until { !vm.playback.value.playWhenReady }
        var position = 0L
        ui { position = vm.controller.value!!.currentPosition }
        Thread.sleep(400)
        ui {
            assertTrue(abs(position - vm.controller.value!!.currentPosition) < 100)
            vm.seekTo(13_000)
            vm.controller.value!!.play()
        }
        synchronizedAt(13_000L..17_000L)
        frames.clear()
        ui { vm.seekTo(2000) }
        synchronizedAt(2000L..6000L)
        ui {
            position = vm.controller.value!!.currentPosition
            vm.store.background = true; vm.store.pip = false
            activity.moveTaskToBack(true)
        }
        until { !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) && vm.playback.value.position > position + 600 }
        ui { activity.startActivity(Intent(activity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)) }
        until { activity.lifecycle.currentState == Lifecycle.State.RESUMED && vm.playback.value.playing }
        val first = vm.queue.value.currentKey
        ui { vm.insertQueue(vm.queue.value.details!!.video, true) }
        until { vm.queue.value.items.size == 2 }
        ui { vm.seekTo(vm.controller.value!!.duration - 900) }
        until { ready() && vm.queue.value.currentKey != first && vm.playback.value.playing }
        assertEquals(id, vm.playback.value.mediaId)
    }

    private fun choices(type: Int) = compose.runOnUiThread {
        StreamCatalog.choices(vm.controller.value!!.currentTracks, type)
    }

    private fun select(type: Int, predicate: (StreamChoice) -> Boolean) {
        val choice = choices(type).firstOrNull(predicate)
            ?: error("Missing track. Supported: " + choices(type).map { it.primary })
        ui { vm.selectTrack(choice.group, choice.index) }
        until { ready() && choices(type).any { it.selected && predicate(it) } }
    }

    @Test fun adaptiveManualCodecsStableVolumeAndListen() {
        val args = InstrumentationRegistry.getArguments()
        val id = args.getString("sabrVideoId")
        Assume.assumeNotNull(id)
        launch(requireNotNull(args.getString("sabrInstance")))
        ui { vm.play(requireNotNull(id)) }
        until { ready() && frames.size >= 5 }
        val video = C.TRACK_TYPE_VIDEO
        val audio = C.TRACK_TYPE_AUDIO
        assertTrue(choices(video).count { it.codec == "H.264" } >= 2)
        assertTrue(choices(audio).any { it.selected && it.original && !it.stable })
        select(audio) { it.stable }
        for (codec in listOf("VP9", "AV1", "H.264")) {
            select(video) { it.codec == codec }
            frames.clear()
            ui { vm.seekTo(2000) }
            until { ready() && frames.size >= 5 }
            assertTrue(choices(audio).any { it.selected && it.stable })
            ui { assertEquals(codec, StreamCatalog.codecLabel(player!!.videoFormat!!.codecs.orEmpty(),
                player!!.videoFormat!!.sampleMimeType.orEmpty())) }
        }
        ui { vm.autoQuality(); vm.audioOnly(true) }
        until { ready() && choices(video).none { it.selected } }
        val position = vm.playback.value.position
        until { vm.playback.value.position > position + 400 }
        ui { vm.audioOnly(false) }
        frames.clear()
        until { ready() && frames.size >= 5 }
        select(audio) { it.original && !it.stable }
    }

    @Test fun alternateAudioSurvivesLongPlaybackAndExpiry() {
        val args = InstrumentationRegistry.getArguments()
        val id = args.getString("sabrLongId")
        Assume.assumeNotNull(id)
        launch(requireNotNull(args.getString("sabrInstance")))
        val expired = java.util.concurrent.atomic.AtomicBoolean()
        SabrMediaSource.expireForTest = { start -> start >= 90_000 && expired.compareAndSet(false, true) }
        longPlayback(requireNotNull(id), expired::get)
    }

    @Test fun loopbackAlternateAudioAcrossExtendedRenewal() {
        val server = SabrFixture(extended = true)
        fixture = server
        server.next.set(Fault.EXPIRE)
        launch(server.origin)
        longPlayback("testvideo01") { server.sessions.get() >= 2 }
        assertEquals(2, server.sessions.get())
    }

    private fun longPlayback(id: String, renewed: () -> Boolean) {
        ui { vm.play(id) }
        until { ready() && frames.size >= 5 }
        val audio = C.TRACK_TYPE_AUDIO
        val alternate = choices(audio).first { !it.original && !it.stable }
        select(audio) { it.key == alternate.key }
        val key = vm.queue.value.currentKey
        ui { vm.controller.value!!.setPlaybackSpeed(2f) }
        until { renewed() && ready() }
        until { ready() && vm.playback.value.position >= 110_000 }
        assertEquals(key, vm.queue.value.currentKey)
        assertTrue(choices(audio).any { it.key == alternate.key && it.selected })
        ui { vm.seekTo(8000) }
        frames.clear()
        until { ready() && frames.count { it.first in 8000..18_000 } >= 5 }
        assertTrue(choices(audio).any { it.key == alternate.key && it.selected })
    }

    @Test fun liveManifestRetainsMovingWindow() {
        val args = InstrumentationRegistry.getArguments()
        val id = args.getString("sabrLiveId")
        Assume.assumeTrue("Requires a public broadcast", id != null)
        launch(requireNotNull(args.getString("sabrInstance")))
        verifyLive(requireNotNull(id))
    }

    @Test fun loopbackLiveDashRefreshAndDefaultSeek() {
        val server = SabrFixture(liveDash = true)
        fixture = server
        launch(server.origin)
        verifyLive("testvideo01", exerciseDvr = true)
        assertTrue(server.manifests.get() >= 2)
        assertEquals(0, server.requests.get())
    }

    private fun verifyLive(id: String, exerciseDvr: Boolean = false) {
        ui { vm.play(id) }
        until { ready() && frames.size >= 10 }
        val initial = frames.last().first
        ui {
            val p = checkNotNull(player)
            assertTrue(p.isCurrentMediaItemLive)
            assertTrue(p.isCurrentMediaItemDynamic)
            assertEquals("sabr", p.currentMediaItem?.localConfiguration?.uri?.scheme)
        }
        // The live position is relative to a moving window and can remain nearly constant.
        until { ready() && frames.any { it.first > initial + 6000 } }
        if (!exerciseDvr) {
            ui { player!!.seekToDefaultPosition() }
            frames.clear()
            until { ready() && frames.size >= 10 }
            return
        }
        ui { vm.togglePlay(); vm.seekTo(14000) }
        compose.onNodeWithTag("mini-player-preview").performClick()
        until { ready() && vm.playback.value.behindLive && !vm.playback.value.playWhenReady }
        val paused = requireNotNull(vm.playback.value.liveDelayMs)
        until { (vm.playback.value.liveDelayMs ?: 0) > paused + 1000 }
        captureWatchScreenshot("dvr-delay")
        ui { vm.togglePlay() }
        until { vm.playback.value.playing }
        assertTrue(vm.playback.value.behindLive)
        compose.onNodeWithTag("player-time").assertHasClickAction().performClick()
        until { ready() && vm.playback.value.playing && !vm.playback.value.behindLive }
        frames.clear()
        until { ready() && frames.size >= 10 }
    }

    private var fixture: SabrFixture? = null

    private fun fault(kind: Fault): SabrFixture {
        val server = SabrFixture()
        fixture = server
        server.next.set(kind)
        launch(server.origin, autoplay = false)
        ui { vm.play("testvideo01") }
        until { server.requests.get() >= 3 }
        return server
    }

    @Test fun captionCuesSurviveRenewalAndSeek() {
        val server = SabrFixture(captions = true)
        fixture = server
        server.next.set(Fault.EXPIRE)
        launch(server.origin, autoplay = false)
        ui { vm.play("testvideo01") }
        until { ready() && server.sessions.get() == 2 }
        ui { vm.captions("en") }
        fun caption() = compose.runOnUiThread {
            player!!.currentCues.cues.any { it.text.toString() == "Caption survives" }
        }
        until { ready() && caption() }
        ui { vm.seekTo(1200) }
        fun afterSeek() = compose.runOnUiThread {
            player!!.currentCues.cues.any { it.text.toString() == "After seek" }
        }
        fun awaitCaption(position: Long, expected: () -> Boolean) {
            try {
                compose.waitUntil(10_000) { ready() && vm.playback.value.position == position && expected() }
            } catch (e: Throwable) {
                val diagnostic = compose.runOnUiThread {
                    val p = player!!
                    "position=${p.currentPosition} selected=${p.currentTracks.isTypeSelected(C.TRACK_TYPE_TEXT)} " +
                        "cueCount=${p.currentCues.cues.size} cueTimeUs=${p.currentCues.presentationTimeUs}"
                }
                throw AssertionError(diagnostic, e)
            }
        }
        awaitCaption(1200, ::afterSeek)
        ui { vm.audioOnly(true) }
        until { ready() && choices(C.TRACK_TYPE_VIDEO).none { it.selected } }
        awaitCaption(1200, ::afterSeek)
        ui { vm.audioOnly(false) }
        until { ready() && choices(C.TRACK_TYPE_VIDEO).any { it.selected } }
        ui { vm.seekTo(200) }
        awaitCaption(200, ::caption)
    }

    @Test fun selectedCaptionAndDubSurviveExpiryDuringSeek() {
        val server = SabrFixture(extended = true, captions = true)
        fixture = server
        launch(server.origin, autoplay = false)
        ui { vm.play("testvideo01") }
        until { ready() }
        ui { vm.captions("en") }
        fun showing(text: String) = compose.runOnUiThread {
            player!!.currentCues.cues.any { it.text.toString() == text }
        }
        until { showing("Caption survives") }
        select(C.TRACK_TYPE_AUDIO) { !it.original }
        until { showing("Caption survives") }
        assertEquals(1, server.sessions.get())
        server.next.set(Fault.EXPIRE)
        ui { vm.seekTo(100_000) }
        until { ready() && server.sessions.get() == 2 && showing("After renewal") }
        assertFalse(vm.playback.value.playWhenReady)
        assertTrue(choices(C.TRACK_TYPE_AUDIO).any { it.selected && !it.original })
        ui { vm.seekTo(200) }
        until { ready() && showing("Caption survives") }
        assertEquals(2, server.sessions.get())
    }

    @Test fun independentPreviewAndBoundedServiceClip() {
        val args = InstrumentationRegistry.getArguments()
        val id = args.getString("sabrVideoId")
        Assume.assumeNotNull(id)
        val origin = requireNotNull(args.getString("sabrInstance"))
        previewAndClip(origin, requireNotNull(id))
    }

    @Test fun loopbackIndependentPreviewAndBoundedServiceClip() {
        val server = SabrFixture(extended = true, missingDuration = true)
        fixture = server
        previewAndClip(server.origin, "testvideo01")
        assertEquals(3, server.sessions.get())
    }

    @Test fun playbackModesRespectOrderAndAccess() {
        val server = SabrFixture()
        fixture = server
        server.standard = true
        launch(server.origin, autoplay = false)
        assertEquals(PlaybackMode.AUTOMATIC, vm.store.playbackMode())
        fun expect(vararg paths: String) {
            assertEquals(paths.toList(), server.order.toList())
            server.order.clear()
        }
        ui { vm.play("testvideo01") }
        until { ready() && server.order.contains("standard") }
        expect("metadata", "standard")
        vm.store.playbackMode(PlaybackMode.PREFER_SABR)
        server.proxyStatus = 404
        ui { vm.play("testvideo02") }
        until { ready() && server.order.contains("standard") }
        expect("metadata", "discovery", "standard")
        server.proxyStatus = 200
        server.availability = SabrFixture.Availability.UNSUPPORTED
        ui { vm.play("testvideo03") }
        until { ready() && server.order.contains("standard") }
        expect("metadata", "discovery", "player", "standard")
        server.availability = SabrFixture.Availability.LOGIN
        ui { vm.play("testvideo04") }
        until { vm.queue.value.error?.contains("sign-in") == true }
        expect("metadata", "discovery", "player")
        server.availability = SabrFixture.Availability.PROTECTED
        ui { vm.retryPlayback() }
        until { vm.queue.value.error?.contains("protection") == true }
        expect("metadata", "discovery", "player", "protection")
        server.availability = null
        server.proxyStatus = 403
        ui { vm.retryPlayback() }
        until { vm.queue.value.error?.contains("denied") == true }
        expect("metadata", "discovery")
        server.standard = false
        server.proxyStatus = 404
        ui { vm.retryPlayback() }
        until { vm.queue.value.error?.contains("SABR") == true }
        expect("metadata", "discovery")
        vm.store.playbackMode(PlaybackMode.COMPANION_ONLY)
        server.proxyStatus = 200
        ui { vm.retryPlayback() }
        until { vm.queue.value.error?.contains("Companion") == true }
        expect("metadata")
        server.standard = true
        ui { vm.retryPlayback() }
        until { ready() && vm.playback.value.mediaId == "testvideo04" && server.order.contains("standard") }
        expect("metadata", "standard")
    }

    @Test fun preferSabrPreviewIgnoresStandardWhenAvailable() {
        val server = SabrFixture(extended = true)
        fixture = server
        server.standard = true
        previewAndClip(server.origin, "testvideo01", PlaybackMode.PREFER_SABR)
        assertEquals(listOf("metadata", "discovery", "player", "discovery", "player", "metadata", "discovery", "player"),
            server.order.toList())
    }

    private fun previewAndClip(origin: String, id: String, mode: PlaybackMode = PlaybackMode.AUTOMATIC) {
        launch(origin, autoplay = false)
        vm.store.playbackMode(mode)
        ui { vm.play(id, 1) }
        until { ready() && player != null }
        val service = checkNotNull(player)
        val key = vm.queue.value.currentKey.orEmpty()
        val details = requireNotNull(vm.queue.value.details)
        var preview: ExoPlayer? = null
        ui {
            SabrMediaSource.onDebugPlayer = { preview = it }
            vm.clipEditor.value = ClipEditorState(true, details, vm.api.context(), key,
                startMs = 2000, endMs = 9000, startText = "0:02", endText = "0:09")
        }
        assertTrue("Invalid editor range, duration=${details.video.duration}", vm.clipEditor.value.validRange)
        until {
            check(vm.clipEditor.value.open) { "Preview editor closed" }
            check(compose.onAllNodesWithTag("clip-preview-error").fetchSemanticsNodes().isEmpty()) {
                "Preview failed during " + if (preview == null) "discovery" else "playback"
            }
            compose.runOnUiThread { preview?.playbackState == Player.STATE_READY }
        }
        ui {
            val p = checkNotNull(preview)
            assertNotSame(service, p)
            assertNotEquals(service.currentMediaItem?.localConfiguration?.uri, p.currentMediaItem?.localConfiguration?.uri)
            assertEquals(7000L, p.duration)
            p.play()
        }
        until { compose.runOnUiThread { preview!!.currentPosition > 500 } }
        ui {
            assertFalse(service.playWhenReady)
            assertEquals(key, vm.queue.value.currentKey)
            assertTrue(service.currentPosition < 2000)
            vm.closeClipEditor()
            SabrMediaSource.onDebugPlayer = null
            vm.watchClip(Clip("IVCL" + "a".repeat(32), "Example", 2000, 9000, details.video, origin))
        }
        until { ready() && vm.queue.value.current?.clip != null }
        // Clips always autoplay and loop, even when normal video autoplay is disabled.
        ui { vm.controller.value!!.pause() }
        until { ready() && !vm.playback.value.playWhenReady }
        ui {
            assertEquals(7000L, service.duration)
            assertEquals(2000L, service.currentMediaItem!!.clippingConfiguration.startPositionMs)
            assertEquals(9000L, service.currentMediaItem!!.clippingConfiguration.endPositionMs)
            assertFalse(service.currentMediaItem!!.mediaMetadata.extras!!.getBoolean("savePosition"))
            assertFalse(service.currentMediaItem!!.mediaMetadata.extras!!.getBoolean("history"))
            vm.seekTo(5000)
        }
        until { vm.playback.value.position == 5000L }
        ui { activity.startService(Intent(activity, PlaybackService::class.java).setAction("mobivious.rewind")) }
        until { vm.playback.value.position == 0L }
        ui { activity.startService(Intent(activity, PlaybackService::class.java).setAction("mobivious.forward")) }
        until { vm.playback.value.position in 6999L..7000L }
    }

    @Test fun unavailableAndUnsupportedStreamsRecoverOnExplicitRetry() {
        val server = SabrFixture()
        fixture = server
        launch(server.origin, autoplay = false)
        server.availability = SabrFixture.Availability.UPCOMING
        ui { vm.play("testvideo01") }
        until { vm.queue.value.error?.contains("upcoming", true) == true }
        val key = vm.queue.value.currentKey
        server.availability = SabrFixture.Availability.UNAVAILABLE
        ui { vm.retryPlayback() }
        until { vm.queue.value.error?.contains("Private video") == true }
        assertEquals(0, server.sessions.get())
        server.availability = SabrFixture.Availability.UNSUPPORTED
        ui { vm.retryPlayback() }
        until { server.sessions.get() == 1 && vm.queue.value.error?.contains("retry", true) == true }
        assertEquals(0, server.requests.get())
        server.availability = null
        ui { vm.retryPlayback() }
        until { ready() && server.sessions.get() == 2 }
        assertEquals(key, vm.queue.value.currentKey)
        assertFalse(vm.playback.value.playWhenReady)
    }

    @Test fun sponsorSkipHistoryResumeAndPipShareServicePlayback() {
        val server = SabrFixture(extended = true).apply { requireProxyLogin = true }
        fixture = server
        launch(server.origin)
        ui {
            vm.store.save(Account("fixture", "viewer", Long.MAX_VALUE, server.origin))
            vm.refreshSharedSettings()
        }
        until { vm.preferences.value.sponsorBlock.enabled && vm.preferences.value.savePosition }
        ui { vm.play("testvideo01") }
        until { ready() && vm.sponsorBlock.value.segments.size == 1 && server.visits.get() == 1 }
        val key = vm.queue.value.currentKey
        ui { vm.controller.value!!.pause() }
        until { !vm.playback.value.playWhenReady }
        ui { vm.seekTo(12_000) }
        until { ready() && vm.playback.value.position == 25_000L && server.savedSeconds.get() == 25 }
        ui {
            vm.store.pip = true
            vm.controller.value!!.play()
            activity.enterPip()
        }
        until { activity.isInPictureInPictureMode && vm.playback.value.position > 25_500 }
        // Reordering alone can leave the activity pinned on Android 16.
        instrumentation.uiAutomation.waitForIdle(500, 5_000)
        val expand = "am start --windowingMode 1 -n ${activity.packageName}/net.wingress.mobivious.MainActivity " +
            "-a android.intent.action.MAIN -c android.intent.category.LAUNCHER --activity-new-task"
        android.os.ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(expand))
            .use { it.readBytes() }
        ui { activity.startActivity(Intent(activity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)) }
        until { !activity.isInPictureInPictureMode && activity.lifecycle.currentState == Lifecycle.State.RESUMED }
        assertEquals(key, vm.queue.value.currentKey)
        assertEquals(1, server.visits.get())
        ui { vm.controller.value!!.pause() }
        until { !vm.playback.value.playWhenReady }
        ui { vm.seekTo(45_000) }
        until { server.savedSeconds.get() == 45 && vm.store.position("testvideo01") == 45L }
        ui { vm.closePlayer() }
        until { vm.queue.value.token.isEmpty() }
        ui { vm.play("testvideo01") }
        until { ready() && vm.playback.value.position in 45_000L..49_000L && server.visits.get() == 2 }
    }

    @Test fun expiredSessionRenewsOnceAndRetainsPause() {
        val server = fault(Fault.EXPIRE)
        until { ready() && server.sessions.get() == 2 }
        assertFalse(vm.playback.value.playWhenReady)
        assertEquals("testvideo01", vm.playback.value.mediaId)
    }

    @Test fun verificationWhilePausedRestoresTheSameOccurrence() {
        val server = fault(Fault.DENY)
        until { vm.access.issue.value != null && vm.queue.value.error != null }
        val key = vm.queue.value.currentKey
        assertFalse(vm.playback.value.playWhenReady)
        runBlocking { vm.access.complete(vm.api.context(), null, null, enabled = false) }
        until { ready() && server.sessions.get() == 2 }
        assertEquals(key, vm.queue.value.currentKey)
        assertFalse(vm.playback.value.playWhenReady)
    }

    @Test fun transientSegmentFailureUsesServiceBudgetWithoutRediscovery() {
        val server = fault(Fault.UNAVAILABLE)
        until { vm.queue.value.recovering }
        until { ready() }
        assertEquals(1, server.sessions.get())
        assertFalse(vm.playback.value.playWhenReady)
    }

    @Test fun replacementAndInstanceChangeCancelBlockedLoads() {
        val server = fault(Fault.BLOCK)
        ui { vm.play("testvideo02") }
        until { ready() && vm.playback.value.mediaId == "testvideo02" }
        val count = server.requests.get()
        server.next.set(Fault.BLOCK)
        ui { vm.play("testvideo03") }
        until { server.requests.get() >= count + 3 && server.next.get() == null }
        ui { vm.switchServer("http://127.0.0.1:18080") }
        until { vm.queue.value.token.isEmpty() }
        ui { assertEquals(0, vm.controller.value!!.mediaItemCount) }
    }
}
