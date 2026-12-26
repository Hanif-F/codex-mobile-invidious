package net.wingress.mobivious.player.sabr

import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import net.wingress.mobivious.data.Account
import net.wingress.mobivious.data.ApiContext
import net.wingress.mobivious.data.InstanceAccess
import net.wingress.mobivious.data.InvidiousApi
import net.wingress.mobivious.data.VerificationPass
import net.wingress.mobivious.data.VerificationPersistence
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SabrMediaTest {
    private fun access(context: ApiContext, pass: VerificationPass? = null) = InstanceAccess({ context }, object : VerificationPersistence {
        override fun read(origin: String): VerificationPass? = pass
        override fun write(origin: String, pass: VerificationPass?) = Unit
    })

    @Test fun liveMedia() = runBlocking {
        val server = System.getenv("SABR_INSTANCE")
        val videoId = System.getenv("SABR_VIDEO_ID")
        if (server == null && videoId == null) {
            println("Local UMP fixture only")
            fixtureMedia()
            return@runBlocking
        }
        val origin = runCatching { InvidiousApi.normalizeServer(requireNotNull(server), true) }
            .getOrElse { error("Invalid SABR_INSTANCE") }
        val context = ApiContext(origin, null)
        val initial = ProbeOwner(context, 1)
        val owner = MutableStateFlow(initial)
        val access = access(context)
        val session = SabrProbe(owner, access).discover(requireNotNull(videoId))
        check(session.url.queryParameter("sabr") == "1")
        val audio = session.formats.first { it.itag == 140 && "mp4a" in it.mimeType }
        val video = session.formats.first { it.itag == 134 && "avc1" in it.mimeType }
        val client = SabrClient(session, audio, video, context, access) { owner.value === initial }
        for (track in listOf(audio, video)) {
            println("SABR itag=${track.itag} initialization")
            val index = client.initialize(track)
            val later = index.at(session.durationMs * 3 / 4)
            check(later.sequence > 1)
            for (segment in listOf(index.segments.first(), later)) {
                println("SABR itag=${track.itag} sq=${segment.sequence} startMs=${segment.startMs}")
                val bytes = client.load(track, segment)
                decode(index.init + bytes, segment, if (track === audio) "aac" else "h264")
            }
        }
    }

    @Test fun webmMedia() = runBlocking {
        val server = System.getenv("SABR_INSTANCE")
        org.junit.Assume.assumeNotNull(server)
        val context = ApiContext(InvidiousApi.normalizeServer(requireNotNull(server), true), null)
        val owner = ProbeOwner(context, 1)
        val access = access(context)
        val session = SabrProbe(MutableStateFlow(owner), access).discover(requireNotNull(System.getenv("SABR_VIDEO_ID")))
        println(session.summary())
        val audio = session.formats.first { it.itag == 140 }
        val video = session.formats.first { it.mimeType.startsWith("video/webm") && it.codec.substringBefore('.') in listOf("vp9", "vp09") }
        val client = SabrClient(session, audio, video, context, access) { true }
        val index = client.initialize(video)
        for (segment in listOf(index.segments.first(), index.segments.last())) {
            decode(index.init + client.load(video, segment), segment, "vp9")
        }
    }

    private fun decode(bytes: ByteArray, segment: SabrSegment, codec: String) {
        val file = Files.createTempFile("sabr-", ".mp4").toFile()
        try {
            file.writeBytes(bytes)
            val process = ProcessBuilder("ffprobe", "-v", if (codec == "vp9") "quiet" else "error", "-protocol_whitelist", "file",
                "-show_frames", "-show_entries", "stream=codec_name:frame=pts_time,nb_samples",
                "-of", "json", file.absolutePath).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            check(process.waitFor() == 0)
            val info = runCatching { JSONObject(output) }.getOrElse { error("Decoder reported errors") }
            check(info.getJSONArray("streams").getJSONObject(0).getString("codec_name") == codec)
            val frames = info.getJSONArray("frames")
            check(frames.length() > 0)
            val samples = (0 until frames.length()).sumOf {
                if (codec == "aac") frames.getJSONObject(it).getInt("nb_samples") else 1
            }
            val first = frames.getJSONObject(0).getDouble("pts_time")
            val last = frames.getJSONObject(frames.length() - 1).getDouble("pts_time")
            println("Decoded $codec samples=$samples frames=${frames.length()} pts=$first..$last")
            check(samples > 0 && abs(first * 1000 - segment.startMs) < 250 && last >= first &&
                abs(last * 1000 - segment.endMs) < 250)
        } finally {
            file.delete()
        }
    }
    private val source = "https://rr.googlevideo.com/videoplayback?sabr=1&__host=bad&__path=bad&__headers=bad&rn=54"

    private fun MockWebServer.client(current: () -> Boolean = { true }): SabrClient {
        val origin = url("/").toString().trimEnd('/')
        val context = ApiContext(origin, Account("secret", "user", Long.MAX_VALUE, origin))
        val session = SabrSession(source.toHttpUrl(), "nonce", WebClient("visitor", "2.0", null, null),
            byteArrayOf(4), 2000, listOf(audioTrack, videoTrack))
        return SabrClient(session, audioTrack, videoTrack, context,
            access(context, VerificationPass("pass", Long.MAX_VALUE)), current)
    }

    private fun MockWebServer.ump(body: Buffer) = enqueue(MockResponse()
        .setHeader("Content-Type", "application/vnd.yt-ump").setChunkedBody(body, 17))

    private suspend fun fixtureMedia() = MockWebServer().use { server ->
        val file = localMp4()
        val client = server.client()
        val redirected = source.replace("rr.", "new.")
        server.ump(Buffer().part(43, proto { bytes(1, redirected.toByteArray()) })
            .part(35, proto { number(4, 1); bytes(7, byteArrayOf(9)) })
            .part(57, proto { number(1, 11); bytes(3, byteArrayOf(5)); number(4, 1) })
            .part(57, proto { number(1, 11); bytes(3, byteArrayOf(6)); number(5, 2) }))
        server.ump(Buffer().fragment(file.copyOf(840)).part(59, byteArrayOf(16, 11)))
        server.ump(Buffer().fragment(file.copyOfRange(840, 1622), 1).part(59, byteArrayOf(10, 1, 11)))
        server.ump(Buffer().fragment(file.copyOfRange(1622, 1779), 2))
        val index = client.initialize(videoTrack)
        assertArrayEquals(file.copyOfRange(840, 1622), client.load(videoTrack, index.at(0)))
        val buffered = BufferedRange(videoTrack, 0, 1000, 1..1)
        assertArrayEquals(file.copyOfRange(1622, 1779), client.load(videoTrack, index.at(1500), 1.25f, listOf(buffered)))
        for (rn in 0..3) {
            val request = server.takeRequest()
            val url = requireNotNull(request.requestUrl)
            assertEquals("POST", request.method)
            assertEquals("/proxy/videoplayback", url.encodedPath)
            assertEquals(rn.toString(), url.queryParameter("rn"))
            assertEquals(listOf(if (rn == 0) "rr.googlevideo.com" else "new.googlevideo.com"), url.queryParameterValues("__host"))
            assertNull(url.queryParameter("__path"))
            assertEquals("Bearer secret", request.getHeader("Authorization"))
            assertEquals("pass", request.getHeader(InstanceAccess.HEADER))
            for (sensitive in listOf("secret", "pass", "bad", "cookie", "authorization"))
                assertFalse(url.toString().contains(sensitive, ignoreCase = true))
            val body = Proto(request.body.readByteArray())
            val streamer = Proto(body.bytes(19)!!)
            assertEquals(140L, Proto(body.bytes(16)!!).number(1))
            assertEquals(134L, Proto(body.bytes(17)!!).number(1))
            if (rn < 2) assertNull(body.bytes(2)) else assertEquals(134L, Proto(body.bytes(2)!!).number(1))
            if (rn > 0) assertArrayEquals(byteArrayOf(9), streamer.bytes(3))
            if (rn == 1 || rn == 3) assertArrayEquals(byteArrayOf(5), Proto(streamer.bytes(5)!!).bytes(2))
            if (rn == 2) {
                assertNull(streamer.bytes(5))
                assertEquals(11L, streamer.number(6))
            }
            if (rn == 3) {
                assertEquals(1000L, Proto(body.bytes(1)!!).number(28))
                val range = Proto(body.bytes(3)!!)
                assertEquals(1000L, range.number(3))
                assertEquals(1L, range.number(4))
                assertEquals(1L, range.number(5))
            }
        }
    }

    @Test fun boundsRedirectsRejectsHttpRedirectAndCancelsBlockedBody() = runBlocking {
        MockWebServer().use { server ->
            val client = server.client()
            repeat(4) { server.ump(Buffer().part(43, proto { bytes(1, source.toByteArray()) })) }
            assertEquals("SABR redirect or backoff limit", runCatching { client.initialize(videoTrack) }.exceptionOrNull()?.message)
            assertEquals(4, server.requestCount)
            server.enqueue(MockResponse().setResponseCode(307).setHeader("Location", "https://example.com/"))
            assertEquals("SABR HTTP 307", runCatching { client.initialize(videoTrack) }.exceptionOrNull()?.message)
            repeat(5) { server.takeRequest() }
            server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
            val loading = async(Dispatchers.IO) { client.initialize(videoTrack) }
            assertNotNull(server.takeRequest(5, TimeUnit.SECONDS))
            withTimeout(2000) { loading.cancelAndJoin() }
            assertTrue(loading.isCancelled)
            val stale = server.client { false }
            assertTrue(runCatching { stale.initialize(videoTrack) }.exceptionOrNull() is java.util.concurrent.CancellationException)
            assertEquals(6, server.requestCount)
        }
    }

    @Test fun timelineUsesIndexedDurationsAndAdvertisesOnlyFullyBufferedSegments() {
        val track = IndexedTrack(videoTrack, videoTrack.index(localMp4()))
        val timeline = listOf(track).timeline().decodeToString()
        assertTrue(timeline.contains("""mediaPresentationDuration="PT2.000S""""))
        assertTrue(timeline.contains("""<S t="0" d="1000"/><S t="1000" d="1000"/>"""))
        assertFalse(timeline.contains("googlevideo.com"))
        assertNull(track.buffered(1, 1999))
        assertEquals(2..2, track.buffered(1, 2000)?.sequences)
        assertEquals(1..2, track.buffered(0, 2000)?.sequences)
    }

    @Test fun renewalBudgetSpansInitializationAndLaterSegments() = runBlocking {
        MockWebServer().use { server ->
            val file = localMp4()
            var attempts = 0
            val session = AdaptiveSession {
                attempts++
                val client = server.client()
                IndexedTracks(listOf(IndexedTrack(videoTrack, client.initialize(videoTrack))), client)
            }
            server.ump(Buffer().part(46, byteArrayOf()))
            server.ump(Buffer().fragment(file.copyOf(840)))
            server.ump(Buffer().fragment(file.copyOfRange(840, 1622), 1))
            server.ump(Buffer().part(46, byteArrayOf()))
            session.prepare()
            assertArrayEquals(file.copyOfRange(840, 1622), session.load(134, 1, 1f, 0, 0, setOf(134)))
            val failure = runCatching { session.load(134, 2, 1f, 0, 1000, setOf(134)) }.exceptionOrNull()
            assertTrue(failure is SabrFailure && failure.reloadRequired && !failure.transient)
            assertEquals(2, attempts)
            assertEquals(4, server.requestCount)
        }
    }

    @Test fun renewalRejectsChangedInitializationBeforeLoadingAnotherSegment() = runBlocking {
        MockWebServer().use { server ->
            val session = AdaptiveSession {
                val client = server.client()
                IndexedTracks(listOf(IndexedTrack(videoTrack, client.initialize(videoTrack))), client)
            }
            server.ump(Buffer().fragment(localMp4().copyOf(840)))
            server.enqueue(MockResponse().setResponseCode(410))
            server.ump(Buffer().fragment(localMp4().copyOf(840).apply { this[14] = 7 }))
            session.prepare()
            val failure = runCatching { session.load(134, 2, 1f, 0, 1000, setOf(134)) }.exceptionOrNull()
            assertTrue(failure is SabrFailure && !failure.reloadRequired && !failure.transient)
            assertEquals(3, server.requestCount)
        }
    }
}
