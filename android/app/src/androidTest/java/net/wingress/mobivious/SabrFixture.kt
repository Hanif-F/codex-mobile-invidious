package net.wingress.mobivious

import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import net.wingress.mobivious.player.sabr.*
import okhttp3.mockwebserver.*
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject

/** Loopback-only VISIONOS discovery plus an interleaved UMP response from generated MP4s. */
internal class SabrFixture(
    private val captions: Boolean = false,
    private val extended: Boolean = false,
    private val liveDash: Boolean = false,
    private val missingDuration: Boolean = false
) : Dispatcher() {
    private val server = MockWebServer().apply { dispatcher = this@SabrFixture }
    val origin = server.url("/").toString().trimEnd('/')
    fun close() = server.shutdown()
    private val seconds = if (extended) 120 else 2
    val order = java.util.concurrent.ConcurrentLinkedQueue<String>()
    @Volatile var standard = false
    @Volatile var proxyStatus = 200
    val sessions = AtomicInteger()
    val requests = AtomicInteger()
    val manifests = AtomicInteger()
    @Volatile var requireProxyLogin = false
    val visits = AtomicInteger()
    val savedSeconds = AtomicInteger()
    enum class Availability { UPCOMING, UNAVAILABLE, UNSUPPORTED, LOGIN, PROTECTED }
    @Volatile var availability: Availability? = null
    private val liveStart by lazy { Instant.now().minusSeconds(40) }
    private val liveTracks = mutableListOf<IndexedTrack>()
    private val liveBytes = mutableMapOf<String, ByteArray>()
    enum class Fault { BLOCK, EXPIRE, DENY, UNAVAILABLE }
    val next = AtomicReference<Fault?>()
    private val visitor = ")]}'\n" + JSONArray().put(JSONArray().put(0).put(0).put(JSONArray().put(
        JSONArray().put(JSONArray().put(13, "visitor").put(16, "2.0")))))
    private val formats = JSONArray()
    private val media = Buffer()

    private fun part(type: Int, bytes: ByteArray) {
        media.writeByte(type)
        val n = bytes.size
        if (n < 128) media.writeByte(n)
        else { require(n < 16384); media.writeByte(128 or (n and 63)).writeByte(n ushr 6) }
        media.write(bytes)
    }

    private fun add(file: String, itag: Int, mime: String, language: String? = null) {
        val bytes = InstrumentationRegistry.getInstrumentation().context.assets.open(file).use { it.readBytes() }
        val boxes = java.nio.ByteBuffer.wrap(bytes)
        var indexStart = 0
        val offsets = mutableListOf(0)
        while (boxes.hasRemaining()) {
            val start = boxes.position()
            val length = boxes.int
            when (boxes.int) {
                0x73696478 -> indexStart = start // sidx
                0x6d6f6f66, 0x6d667261 -> offsets.add(start) // moof or trailing mfra
            }
            boxes.position(start + length)
        }
        val format = SabrFormat(itag, 1234, language, mime, 0L until indexStart.toLong(), indexStart.toLong() until offsets[1].toLong())
        if (liveDash) {
            val index = format.index(bytes)
            liveTracks += IndexedTrack(format, index)
            liveBytes["/videoplayback/$itag/0"] = index.init
            for (segment in index.segments) {
                val i = segment.sequence
                liveBytes["/videoplayback/$itag/$i"] = bytes.copyOfRange(offsets[i], offsets[i + 1])
            }
            return
        }
        formats.put(JSONObject().put("itag", itag).put("lastModified", "1234").put("mimeType", mime)
            .put("xtags", language).apply {
                if (language != null) put("audioTrack", JSONObject().put("id", "$language.0")
                    .put("displayName", if (language == "en") "English original" else "French dubbed")
                    .put("audioIsDefault", language == "en"))
            }
            .put("initRange", JSONObject().put("start", 0).put("end", indexStart - 1))
            .put("indexRange", JSONObject().put("start", indexStart).put("end", offsets[1] - 1)))
        offsets.zipWithNext().forEachIndexed { sequence, (start, end) ->
            val id = itag + sequence
            part(20, proto {
                number(1, id.toLong()); number(8, if (sequence == 0) 1 else 0)
                number(9, sequence.toLong()); format(13, format); number(14, (end - start).toLong())
            })
            part(21, byteArrayOf(id.toByte()) + bytes.copyOfRange(start, end))
            part(22, byteArrayOf(id.toByte()))
        }
    }

    init {
        if (liveDash) {
            add("sabr-long-silence.mp4", 140, "audio/mp4")
            add("sabr-long-color.mp4", 134, "video/mp4")
        } else if (extended) {
            add("sabr-long-silence.mp4", 140, "audio/mp4", "en")
            add("sabr-long-silence.mp4", 140, "audio/mp4", "fr")
            add("sabr-long-color.mp4", 134, "video/mp4")
        } else {
            add("sabr-silence.mp4", 140, "audio/mp4")
            add("sabr-color.mp4", 134, "video/mp4")
        }
    }

    // Publish only complete fragments from the generated 120 s media. The MPD is refreshed
    // by Media3, and relative segment URLs must resolve against the upstream manifest.
    private fun liveResponse(path: String?): MockResponse {
        val response = MockResponse()
        if (path != "/api/manifest/live.mpd") {
            val bytes = liveBytes[path] ?: return response.setResponseCode(404)
            return response.setBody(Buffer().write(bytes))
        }
        manifests.incrementAndGet()
        val elapsed = System.currentTimeMillis() - liveStart.toEpochMilli()
        val available = liveTracks.map { track ->
            IndexedTrack(track.format, SegmentIndex(track.index.init, track.index.segments.filter {
                it.endMs <= elapsed && it.endMs > elapsed - 30000
            }))
        }
        var period = available.timeline().decodeToString().substringAfter("<Period").substringBefore("</MPD>")
            .replaceFirst(">", "><BaseURL>/videoplayback/</BaseURL>")
        // The VOD timeline writer starts every track at one. Retain the original fragment IDs as the window slides.
        for (track in available) {
            val template = """initialization="${track.id}/0" media="${track.id}/${'$'}Number${'$'}" startNumber="""
            period = period.replace("$template\"1\"", "$template\"${track.index.segments.first().sequence}\"")
        }
        return response.setHeader("Content-Type", "application/dash+xml").setBody(
            """<MPD type="dynamic" availabilityStartTime="$liveStart" minimumUpdatePeriod="PT2S"
                timeShiftBufferDepth="PT30S" suggestedPresentationDelay="PT10S" minBufferTime="PT1S"><Period$period</MPD>""")
    }

    override fun dispatch(request: RecordedRequest): MockResponse {
        val path = request.requestUrl!!.encodedPath
        val response = MockResponse()
        if (requireProxyLogin && path.startsWith("/proxy/") && request.getHeader("Authorization") != "Bearer fixture")
            return response.setResponseCode(401).setBody("""{"error":"login_required"}""")
        return when {
            path.startsWith("/api/v1/videos/") -> {
                val metadata = JSONObject().put("videoId", path.substringAfterLast('/')).put("title", "test").put("lengthSeconds", if (missingDuration) 0 else seconds)
                order.add("metadata")
                if (standard) metadata.put("formatStreams", JSONArray().put(JSONObject().put("url", "/fixture.mp4")))
                if (liveDash) metadata.put("liveNow", true).put("dashUrl", "/unavailable.mpd")
                when (availability) {
                    Availability.UPCOMING -> metadata.put("isUpcoming", true)
                    Availability.UNAVAILABLE -> metadata.put("title", "[Private video]").put("error", "Private video")
                    else -> Unit
                }
                if (captions) metadata.put("captions", JSONArray().put(JSONObject().put("label", "English")
                    .put("languageCode", "en").put("url", "/fixture.vtt")))
                response.setBody(metadata.toString())
            }
            path == "/fixture.vtt" -> response.setHeader("Content-Type", "text/vtt")
                .setBody("WEBVTT\n\n00:00:00.000 --> 00:00:00.800\nCaption survives\n\n" +
                    "00:00:01.000 --> 00:00:02.000\nAfter seek\n\n" +
                    if (extended) "00:01:35.000 --> 00:01:45.000\nAfter renewal\n\n" else "")
            path == "/api/v1/auth/preferences" -> response.setBody("""{"watch_history":true,"save_player_pos":true,
                "sponsorblock_enabled":true,"sponsorblock_modes":{"sponsor":"auto"}}""")
            path == "/api/v1/auth/playback" ->
                response.setBody("""{"positions":{},"watched":[],"completed":[],"historyEvents":true}""")
            path == "/api/v1/auth/playback/testvideo01" -> {
                if (request.method == "PUT") savedSeconds.set(JSONObject(request.body.readUtf8()).getInt("position"))
                response.setBody("""{"position":${savedSeconds.get()}}""")
            }
            path == "/api/v1/auth/history/testvideo01" && request.method == "POST" -> {
                if (request.requestUrl!!.queryParameter("event") == "visit") visits.incrementAndGet()
                response.setBody("{}")
            }
            path == "/api/v1/sponsorblock/testvideo01" ->
                response.setBody("""{"segments":[{"id":"ad","category":"sponsor","start":10,"end":25}]}""")
            path == "/proxy/live" && liveDash -> liveResponse(request.requestUrl!!.queryParameter("__path"))
            path == "/api/v1/verification" ->
                response.setBody("""{"enabled":false,"required":false,"verified":true}""")
            path == "/fixture.mp4" -> {
                order.add("standard")
                val asset = InstrumentationRegistry.getInstrumentation().context.assets.open("sabr-silence.mp4")
                response.setHeader("Content-Type", "video/mp4").setBody(Buffer().write(asset.use { it.readBytes() }))
            }
            path == "/proxy/sw.js_data" -> {
                order.add("discovery")
                response.setResponseCode(proxyStatus).setBody(if (proxyStatus == 200) visitor else "Unavailable")
            }
            path == "/proxy/iframe_api" -> response.setBody("/s/player/fake/player.js")
            path == "/proxy/s/player/fake/player_es6.vflset/en_US/base.js" -> response.setBody("signatureTimestamp:123")
            path == "/proxy/youtubei/v1/player" -> {
                order.add("player")
                sessions.incrementAndGet()
                if (availability == Availability.LOGIN) return response.setBody("""{"playabilityStatus":{"status":"LOGIN_REQUIRED"}}""")
                val id = JSONObject(request.body.readUtf8()).getString("videoId")
                if (liveDash) return response.setBody("""{"playabilityStatus":{"status":"OK"},
                    "videoDetails":{"videoId":"$id","isLive":true},
                    "streamingData":{"dashManifestUrl":"https://rr.googlevideo.com/api/manifest/live.mpd"}}""")
                val available = if (availability == Availability.UNSUPPORTED)
                    JSONArray(formats.toString()).apply {
                        getJSONObject(length() - 1).put("mimeType", """video/mp4; codecs="unknown" """)
                    }.toString() else formats.toString()
                response.setBody("""{"playabilityStatus":{"status":"OK"},"videoDetails":{"videoId":"$id","lengthSeconds":"$seconds"},
                    "playerConfig":{"mediaCommonConfig":{"mediaUstreamerRequestConfig":{"videoPlaybackUstreamerConfig":"AQI="}}},
                    "streamingData":{"serverAbrStreamingUrl":"https://rr.googlevideo.com/videoplayback?sabr=1","adaptiveFormats":$available}}""")
            }
            path == "/proxy/videoplayback" -> {
                if (availability == Availability.PROTECTED) {
                    order.add("protection")
                    return response.setHeader("Content-Type", "application/vnd.yt-ump")
                        .setBody(Buffer().writeByte(58).writeByte(2).writeByte(8).writeByte(3))
                }
                val fault = if (extended) {
                    val state = Proto(Proto(request.body.readByteArray()).bytes(1)!!)
                    if ((state.number(28) ?: 0L) >= 90_000) next.getAndSet(null) else null
                } else if (request.requestUrl!!.queryParameter("rn") == "2") next.getAndSet(null) else null
                requests.incrementAndGet()
                when (fault) {
                    Fault.BLOCK -> response.setSocketPolicy(SocketPolicy.NO_RESPONSE)
                    Fault.DENY -> response.setResponseCode(403).setBody("""{"error":"verification_required"}""")
                    Fault.EXPIRE -> response.setHeader("Content-Type", "application/vnd.yt-ump").setBody(Buffer().writeByte(46).writeByte(0))
                    Fault.UNAVAILABLE -> response.setResponseCode(503)
                    null -> response.setHeader("Content-Type", "application/vnd.yt-ump").setBody(media.clone())
                }
            }
            else -> response.setResponseCode(404)
        }
    }
}
