package net.wingress.mobivious.player.sabr

import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.Consumer
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.SubtitleParser
import javax.xml.parsers.DocumentBuilderFactory
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SabrTracksTest {
    private fun audio(tag: String, language: String, original: Boolean, stable: Boolean) =
        SabrFormat(140, 1, tag, "audio/mp4", 0L..1, 2L..3, 128000, language = language,
            label = "A & B <Test>", original = original, stable = stable)

    private fun video(itag: Int, codec: String, height: Int) =
        SabrFormat(itag, 1, null, """video/mp4; codecs="$codec"""", 0L..1, 2L..3, height * 1000, height * 2, height, 30)

    @Test fun groupsAdaptiveVideoAndPreservesAudioIdentityAndEscapedLabels() {
        val original = audio("a", "en", true, false)
        val stable = audio("b", "en", true, true)
        val dubbed = audio("c", "fr", false, false)
        val low = video(134, "avc1.4d401e", 360)
        val high = video(136, "avc1.4d401f", 720)
        val av1 = video(397, "av01.0.05M.08", 480)
        val formats = listOf(dubbed, original, low, stable, high, low, av1, video(500, "unknown", 720))
        val selected = formats.renditions { it !== av1 }
        assertEquals(listOf(original, stable, dubbed, low, high), selected)
        assertThrows(SabrFailure::class.java) { formats.renditions { it.audio } }
        val index = SegmentIndex(byteArrayOf(), listOf(SabrSegment(1, 0, 1000, 500)))
        val xml = selected.mapIndexed { i, f -> IndexedTrack(f, index, i + 1) }.timeline()
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml.inputStream())
        assertEquals(4, doc.getElementsByTagName("AdaptationSet").length)
        val representations = doc.getElementsByTagName("Representation")
        assertEquals(5, representations.length)
        assertEquals(5, (0..4).map { representations.item(it).attributes.getNamedItem("id").nodeValue }.distinct().size)
        assertEquals("720", representations.item(4).attributes.getNamedItem("height").nodeValue)
        assertEquals("A & B <Test> · Stable Volume", doc.getElementsByTagName("Label").item(1).textContent)
        assertEquals("dub", doc.getElementsByTagName("Role").item(2).attributes.getNamedItem("value").nodeValue)
    }

    @Test fun sidecarMarksLatestCueEndEvenWhenSeekOutputsEarlierCuesLast() {
        val later = CuesWithTiming(emptyList(), 1_000_000, 2_000_000)
        val earlier = CuesWithTiming(emptyList(), 0, 500_000)
        val input = mutableListOf(later, earlier)
        val delegate = object : SubtitleParser.Factory by SubtitleParser.Factory.UNSUPPORTED {
            override fun create(format: Format) = object : SubtitleParser {
                override fun getCueReplacementBehavior() = Format.CUE_REPLACEMENT_BEHAVIOR_REPLACE
                override fun parse(data: ByteArray, offset: Int, length: Int, options: SubtitleParser.OutputOptions,
                    output: Consumer<CuesWithTiming>) = input.forEach(output::accept)
            }
        }
        val parser = SabrMediaSource.SidecarParserFactory(delegate)
            .create(Format.Builder().setSampleMimeType(MimeTypes.TEXT_VTT).build())
        fun samples() = mutableListOf<CuesWithTiming>().also { result ->
            parser.parse(byteArrayOf(), 0, 0, SubtitleParser.OutputOptions.allCues()) { result.add(it) }
        }
        val output = samples()
        assertEquals(input, output.take(2))
        assertEquals(3_000_000L, output.single { it.durationUs == 0L }.startTimeUs)
        input.clear()
        assertTrue(samples().isEmpty())
    }

    @Test fun liveOnlyPrefersHlsThenFallsBackToDashAndRejectsForeignSources() {
        val body = JSONObject("""{"playabilityStatus":{"status":"OK"},"videoDetails":{"videoId":"test"},
            "streamingData":{"hlsManifestUrl":"https://manifest.googlevideo.com/api/manifest/hls",
            "dashManifestUrl":"https://manifest.googlevideo.com/api/manifest/dash"}}""")
        assertNull(liveManifest(body, "test"))
        body.getJSONObject("videoDetails").put("isLive", true)
        assertEquals(MimeTypes.APPLICATION_M3U8, liveManifest(body, "test")!!.mime)
        body.getJSONObject("streamingData").put("hlsManifestUrl", "https://googlevideo.com.evil/api/manifest/hls")
        body.getJSONObject("videoDetails").put("isLive", false).put("isPostLiveDvr", true)
        val replay = liveManifest(body, "test")!!
        assertFalse(replay.active)
        assertEquals(MimeTypes.APPLICATION_MPD, replay.mime)
        body.getJSONObject("streamingData").remove("dashManifestUrl")
        assertThrows(SabrFailure::class.java) { liveManifest(body, "test") }
    }

    @Test fun liveMediaKeepsSignedPathAndRebuildsProxyControls() {
        val origin = "https://instance.test".toHttpUrl()
        val url = "https://r.googlevideo.com/videoplayback/id/a%2Fb/sq/4?sig=test&__headers=bad&__host=bad&__path=bad".toHttpUrl()
        val result = url.liveProxy(origin, "bytes=50-99")
        assertEquals(origin.host, result.host)
        assertEquals(listOf(url.host), result.queryParameterValues("__host"))
        assertEquals(listOf(url.encodedPath), result.queryParameterValues("__path"))
        assertEquals(listOf("""[["range","bytes=50-99"]]"""), result.queryParameterValues("__headers"))
        assertEquals("test", result.queryParameter("sig"))
        for (address in listOf("http://r.googlevideo.com", "https://r.googlevideo.com:8000",
            "https://r.googlevideo.com.invalid", "https://user@r.googlevideo.com", "https://localhost")) {
            assertThrows(SabrFailure::class.java) { "$address/videoplayback".toHttpUrl().liveProxy(origin, null) }
        }
    }
}
