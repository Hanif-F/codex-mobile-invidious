package net.wingress.mobivious

import kotlinx.coroutines.runBlocking
import net.wingress.mobivious.data.*
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class InvidiousCompatibilityTest {
    @Test fun metadataOnlyVideoAndInvalidUrlsCannotBecomeMediaRequests() {
        val base = "https://example.org"
        val metadata = JSONObject("""{"videoId":"testvideo01","title":"SABR video","adaptiveFormats":[],"formatStreams":[]}""")
        assertNull(ApiParser.details(metadata).playbackStream(base, false))
        metadata.put("dashUrl", "http://example.org/insecure").put("hlsUrl", " ")
        assertNull(ApiParser.details(metadata).playbackStream(base, false))
        metadata.put("formatStreams", org.json.JSONArray("""[{"url":"/fixture.mp4"},{"url":""}]"""))
        assertEquals(PlaybackStream("$base/fixture.mp4", StreamKind.PROGRESSIVE), ApiParser.details(metadata).playbackStream(base, false))
        metadata.put("dashUrl", "/api/manifest/dash/id/testvideo01")
        assertEquals(StreamKind.DASH, ApiParser.details(metadata).playbackStream(base, false)?.kind)
        metadata.put("hlsUrl", "/live.m3u8")
        assertEquals(StreamKind.HLS, ApiParser.details(metadata).playbackStream(base, false)?.kind)
    }

    @Test fun captionOnlyAndEmptyCatalogsCannotStartDownloads() {
        val catalog = DownloadCatalog.parse(JSONObject("""{"video":{"videoId":"testvideo01"},"allowed":true,"choices":[{"kind":"caption","key":"en","url":"/caption"}]}"""))
        assertFalse(catalog.allowed)
        assertTrue(catalog.choices.isEmpty())
        assertTrue(catalog.reason.contains("Companion"))
    }

    @Test fun titleHashtagsFollowWebBoundariesAndUnicode() {
        val title = "#music (#日本語) word#internal https://example.org/#fragment &#34; #café #á"
        val tags = TitleHashtags.find(title)
        assertEquals(listOf("music", "日本語", "café", "á"), tags.map { it.tag })
        tags.forEach { assertEquals("#" + it.tag, title.substring(it.start, it.end)) }
        assertTrue(TitleHashtags.find("#" + "a".repeat(101)).isEmpty())
    }

    @Test fun ageRestrictedSearchAndUnavailableVideoPreserveServerMessages() = runBlocking {
        MockWebServer().use { server ->
            val api = InvidiousApi({ server.url("/").toString().trimEnd('/') }, { null })
            val message = "Youtube requires age verification for this search. Try rephrasing your search query to get results."
            server.enqueue(MockResponse().setResponseCode(400).setBody(JSONObject().put("error", message).toString()))
            val error = runCatching { api.searchResults("query", 1, SearchType.ALL, "relevance", "", "") }.exceptionOrNull() as ApiException
            assertEquals(400, error.status)
            assertEquals(message, error.message)
            server.enqueue(MockResponse().setResponseCode(500).setBody("""{"error":"Video unavailable"}"""))
            assertEquals("Video unavailable", runCatching { api.video("testvideo01") }.exceptionOrNull()?.message)
        }
    }

    @Test fun nativeRevisionAndExplicitConfirmationAreSentOnlyForSupportedServers() = runBlocking {
        MockWebServer().use { server ->
            val address = server.url("/").toString().trimEnd('/')
            val api = InvidiousApi({ address }, { Account("token", "Viewer", Long.MAX_VALUE, address) })
            server.enqueue(MockResponse().setBody("""{"ready":true,"configured":true,"revision":"opaque"}"""))
            val identity = api.dearrowIdentity()
            assertEquals("true", server.takeRequest().requestUrl?.queryParameter("revision"))
            assertTrue(runCatching { api.importDeArrowIdentity("a".repeat(64), api.context(), identity) }.isFailure)
            assertEquals(1, server.requestCount)
            server.enqueue(MockResponse().setResponseCode(409).setBody("""{"error":"The contribution identity changed. Refresh and try again."}"""))
            val error = runCatching { api.importDeArrowIdentity("a".repeat(64), api.context(), identity, true) }.exceptionOrNull()
            assertEquals(409, (error as ApiException).status)
            val fields = JSONObject(server.takeRequest().body.readUtf8())
            assertEquals("opaque", fields.getString("revision"))
            assertTrue(fields.getBoolean("confirmed"))
            server.enqueue(MockResponse().setBody("""{"ok":true}"""))
            api.importDeArrowIdentity("b".repeat(64), api.context(), DeArrowIdentity(true, true), true)
            assertEquals(setOf("privateId"), JSONObject(server.takeRequest().body.readUtf8()).keys().asSequence().toSet())
        }
    }
}
