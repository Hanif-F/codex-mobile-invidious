package net.wingress.mobivious.player.sabr

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import net.wingress.mobivious.data.*
import net.wingress.mobivious.data.PlaybackMode.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class PlaybackPlanTest {
    private val server = "https://example.org"
    private val missing = ApiParser.details(JSONObject("""{"videoId":"testvideo01","title":"Test"}"""))
    private val both = missing.copy(hls = "/live.m3u8", dash = "/stream.mpd")

    @Test fun automaticAndCompanionOnlyNeverProbeWhenStandardIsAvailable() = runBlocking {
        assertEquals(AUTOMATIC, PlaybackMode.saved(null))
        assertEquals(AUTOMATIC, PlaybackMode.saved("unknown"))
        for (mode in listOf(AUTOMATIC, COMPANION_ONLY)) {
            val result = PlaybackPlan(both, server, mode).resolve { error("unexpected discovery") }
            assertEquals(StreamKind.HLS, (result as PlaybackResolution.Standard).stream.kind)
        }
        val absent = PlaybackPlan(missing, server, COMPANION_ONLY).resolve { error("unexpected discovery") }
        assertEquals(NO_NATIVE_STREAM, (absent as PlaybackResolution.Failure).message)
        assertFalse(absent.retryable)
    }

    @Test fun automaticLiveRequiresHlsToSkipDiscovery() = runBlocking {
        val live = both.copy(video = both.video.copy(live = true))
        for (hls in listOf("", "  ", "data:,invalid")) {
            val details = live.copy(hls = hls)
            val plan = PlaybackPlan(details, server, AUTOMATIC)
            val discovered = PlaybackResolution.Failure("discovery result")
            assertSame(discovered, plan.resolve { discovered })
            assertTrue(plan.resolve { throw ApiException(403, "blocked") } is PlaybackResolution.Failure)
            assertEquals(StreamKind.DASH, (plan.resolve { throw SabrFailure("missing") } as PlaybackResolution.Standard).stream.kind)
            assertTrue(PlaybackPlan(details, server, COMPANION_ONLY).immediate is PlaybackResolution.Standard)
        }
        assertTrue(PlaybackPlan(live, server, AUTOMATIC).immediate is PlaybackResolution.Standard)
        assertTrue(PlaybackPlan(both.copy(hls = ""), server, AUTOMATIC).immediate is PlaybackResolution.Standard)
        assertNull(PlaybackPlan(live.copy(hls = "", dash = "", fallback = "/live.mp4"), server, AUTOMATIC).immediate)
    }

    @Test fun unavailableOrUnsupportedSabrIsAttemptedOnceAndOnlyFallsBackToUsableStreams() = runBlocking {
        for (failure in listOf(ApiException(404, "missing"), ApiException(503, "down"), SabrFailure("unsupported"))) {
            for (mode in listOf(AUTOMATIC, PREFER_SABR)) {
                var calls = 0
                val result = PlaybackPlan(missing.copy(hls = "data:,bad"), server, mode).resolve { calls++; throw failure }
                assertTrue((result as PlaybackResolution.Failure).retryable)
                assertEquals(1, calls)
            }
            var calls = 0
            val fallback = PlaybackPlan(both, server, PREFER_SABR).resolve { calls++; throw failure }
            assertEquals(StreamKind.HLS, (fallback as PlaybackResolution.Standard).stream.kind)
            assertEquals(1, calls)
        }
    }

    @Test fun restrictionsStopBothPathsAndPreserveServerNotices() = runBlocking {
        for (mode in PlaybackMode.entries) {
            for (details in listOf(both.copy(notice = "Sign in first"), both.copy(upcoming = true),
                both.copy(video = both.video.copy(membersOnly = true)), both.copy(video = both.video.copy(unavailable = true)))) {
                val result = PlaybackPlan(details, server, mode).resolve { error("unexpected discovery") }
                assertTrue(result is PlaybackResolution.Failure)
                if (details.notice.isNotBlank()) assertEquals(details.notice, (result as PlaybackResolution.Failure).message)
            }
        }
        val plan = PlaybackPlan(both, server, PREFER_SABR)
        for (status in listOf("LOGIN_REQUIRED", "UNPLAYABLE", "AGE_CHECK_REQUIRED")) {
            val result = plan.resolve {
                JSONObject("""{"playabilityStatus":{"status":"$status"}}""").requirePlayable()
                error("playability check ignored")
            }
            assertTrue(result is PlaybackResolution.Failure)
        }
        for (status in listOf(401, 403, 429, 451)) {
            assertTrue(plan.resolve { throw ApiException(status, "blocked") } is PlaybackResolution.Failure)
        }
        val gate = InstanceAccessException(AccessReason.VERIFICATION)
        assertSame(gate, (plan.resolve { throw gate } as PlaybackResolution.Failure).access)
        assertTrue(plan.resolve { throw SabrFailure("protection", denied = true) } is PlaybackResolution.Failure)
        assertTrue(runCatching { plan.resolve { throw CancellationException() } }.exceptionOrNull() is CancellationException)
    }
}
