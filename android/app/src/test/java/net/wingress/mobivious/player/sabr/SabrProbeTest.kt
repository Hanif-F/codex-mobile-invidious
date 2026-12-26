package net.wingress.mobivious.player.sabr

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import net.wingress.mobivious.data.Account
import net.wingress.mobivious.data.ApiContext
import net.wingress.mobivious.data.InstanceAccess
import net.wingress.mobivious.data.InvidiousApi
import net.wingress.mobivious.data.VerificationPass
import net.wingress.mobivious.data.VerificationPersistence
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SabrProbeTest {
    private val id = "public12345"
    private val metadata = MockResponse().setBody("""{"videoId":"$id","title":"fixture","lengthSeconds":9}""")
    private val visitor = ")]}'\n" + JSONArray().put(JSONArray().put(0).put(0).put(JSONArray().put(
        JSONArray().put(JSONArray().put(13, "visitor").put(16, "2.0").put(17, "OS").put(18, "1")))))
    private val response = """
        {"playabilityStatus":{"status":"OK"},"videoDetails":{"videoId":"$id","lengthSeconds":"9"},
         "playerConfig":{"mediaCommonConfig":{"mediaUstreamerRequestConfig":{"videoPlaybackUstreamerConfig":"AQI="}}},
         "streamingData":{"serverAbrStreamingUrl":"https://rr.example.googlevideo.com/videoplayback?n=private&sig=signed",
           "adaptiveFormats":[
             {"itag":140,"lastModified":"1234567890123456","mimeType":"audio/mp4","xtags":"en",
              "initRange":{"start":"0","end":"19"},"indexRange":{"start":"20","end":"39"},"approxDurationMs":"8999"},
             {"itag":137,"lastModified":"123","mimeType":"video/mp4",
              "initRange":{"start":"0","end":"10"},"indexRange":{"start":"11","end":"30"}}
           ]}}
    """.trimIndent()

    private fun probe(owner: MutableStateFlow<ProbeOwner>, pass: VerificationPass? = null) =
        SabrProbe(owner, InstanceAccess({ owner.value.context }, object : VerificationPersistence {
            override fun read(origin: String) = pass
            override fun write(origin: String, pass: VerificationPass?) = Unit
        }))

    private fun MockWebServer.owner() = MutableStateFlow(ProbeOwner(ApiContext(url("/").toString().trimEnd('/'), null), 1))

    // Explicit opt-in only. With no inputs this exercises the same guest path against a local server.
    @Test fun liveDiscovery() = runBlocking {
        val server = System.getenv("SABR_INSTANCE")
        val video = System.getenv("SABR_VIDEO_ID")
        if (server == null && video == null) {
            MockWebServer().use {
                it.success()
                assertEquals(8999L, probe(it.owner()).discover(id).durationMs)
                println("Local fixture only")
            }
        } else {
            val origin = runCatching { InvidiousApi.normalizeServer(requireNotNull(server), true) }
                .getOrElse { error("Invalid SABR_INSTANCE") }
            val guest = MutableStateFlow(ProbeOwner(ApiContext(origin, null), 1))
            val result = probe(guest).discover(requireNotNull(video))
            println("Live metadata-only VISIONOS ${result.summary()}")
        }
    }

    private fun MockWebServer.success() {
        enqueue(metadata)
        enqueue(MockResponse().setBody(visitor))
        enqueue(MockResponse().setBody("""var url="\/s\/player\/abc123\/www-widgetapi.js";"""))
        enqueue(MockResponse().setBody("var player={signatureTimestamp:23456}"))
        enqueue(MockResponse().setBody(response))
    }

    @Test fun discoveryScopesCredentialsAndRetainsCandidate() = runBlocking {
        MockWebServer().use { server ->
            server.success()
            val context = server.owner().value.context
            val account = Account("secret", "user", Long.MAX_VALUE, context.server)
            val owner = MutableStateFlow(ProbeOwner(context.copy(account = account), 1))
            val session = probe(owner, VerificationPass("private-pass", Long.MAX_VALUE)).discover(id)
            assertEquals(16, session.nonce.length)
            assertEquals(session.nonce, session.url.queryParameter("cpn"))
            assertEquals("yes", session.url.queryParameter("alr"))
            assertEquals("signed", session.url.queryParameter("sig"))
            assertEquals("2.0", session.client.version)
            assertArrayEquals(byteArrayOf(1, 2), session.ustreamer)
            assertEquals(listOf(140, 137), session.formats.map { it.itag })
            assertEquals(1234567890123456L, session.formats.first().lastModified)
            assertEquals("en", session.formats.first().xtags)
            assertEquals(20L..39L, session.formats.first().indexRange)
            assertFalse(session.summary().contains("private"))
            assertFalse(session.toString().contains("signed"))
            server.takeRequest()
            for (path in listOf("sw.js_data", "iframe_api", "s/player/abc123/player_es6.vflset/en_US/base.js", "youtubei/v1/player")) {
                val request = server.takeRequest()
                val url = requireNotNull(request.requestUrl)
                assertEquals("/proxy/$path", url.encodedPath)
                assertEquals("www.youtube.com", url.queryParameter("__host"))
                assertEquals("Bearer secret", request.getHeader("Authorization"))
                assertEquals("private-pass", request.getHeader(InstanceAccess.HEADER))
                val body = request.body.readUtf8()
                for (sensitive in listOf("secret", "private-pass", "cookie", "authorization"))
                    assertFalse((url.toString() + body).contains(sensitive, ignoreCase = true))
                if (path.endsWith("/player")) {
                    assertEquals("POST", request.method)
                    val json = JSONObject(body)
                    val client = json.getJSONObject("context").getJSONObject("client")
                    assertEquals("VISIONOS", client.getString("clientName"))
                    assertEquals("visitor", client.getString("visitorData"))
                    assertEquals(23456, json.getJSONObject("playbackContext").getJSONObject("contentPlaybackContext").getInt("signatureTimestamp"))
                }
            }
        }
    }

    @Test fun rejectsInvalidCandidates() {
        val web = WebClient("visitor", "2.0", null, null)
        for ((old, new) in listOf(
            "serverAbrStreamingUrl" to "url", "https://" to "http://", ".googlevideo.com" to ".googlevideo.com.evil",
            "AQI=" to "??", "lastModified" to "absent", "1234567890123456" to "-1", "indexRange" to "other",
            "39" to "12", "audio/mp4" to "invalid", "video/mp4" to "audio/mp4", id to "other",
            "OK" to "LOGIN_REQUIRED", "8999" to "-1"
        )) {
            val changed = response.replace(old, new)
            if (old == "8999") {
                assertEquals(9000L, parseSession(JSONObject(changed), id, web, "nonce").durationMs)
                assertThrows(IllegalArgumentException::class.java) {
                    parseSession(JSONObject(changed.replace("lengthSeconds", "absent")), id, web, "nonce")
                }
            } else assertThrows(old, Exception::class.java) { parseSession(JSONObject(changed), id, web, "nonce") }
        }
    }

    @Test fun proxyFailuresStopDiscoveryAndRedactBodies() = runBlocking {
        MockWebServer().use { other ->
            for ((answer, reason) in listOf(
                MockResponse().setResponseCode(404) to "unsupported",
                MockResponse().setResponseCode(403).setBody("Proxying is disabled on this instance.") to "forbidden or disabled",
                MockResponse().setResponseCode(401).setBody("""{"error":"login_required"}""") to "LOGIN",
                MockResponse().setResponseCode(403).setBody("""{"error":"verification_required"}""") to "VERIFICATION",
                MockResponse().setResponseCode(503).setHeader("cf-mitigated", "challenge") to "CLOUDFLARE",
                MockResponse().setResponseCode(302).setHeader("Location", other.url("/")) to "HTTP 302",
                MockResponse().setBody("private data") to "invalid response",
                MockResponse().setBody(")]}'\n[]") to "invalid response"
            )) {
                MockWebServer().use { server ->
                    server.enqueue(metadata)
                    server.enqueue(answer)
                    val failure = try {
                        probe(server.owner()).discover(id)
                        error("Expected discovery failure")
                    } catch (e: ProbeFailure) { e }
                    assertTrue(failure.message, failure.message.orEmpty().startsWith("visitor: $reason"))
                    assertFalse(failure.message.orEmpty().contains("private"))
                    assertEquals(2, server.requestCount)
                }
            }
            assertEquals(0, other.requestCount)
        }
    }

    @Test fun deadlineAndOwnerChangesCancelPendingCalls() = runBlocking {
        for (change in listOf("deadline", "account", "instance", "occurrence")) {
            MockWebServer().use { server ->
                server.enqueue(metadata)
                server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
                val owner = server.owner()
                val context = owner.value.context
                val task = async(Dispatchers.IO) {
                    if (change == "deadline") {
                        try {
                            probe(owner).discover(id, timeoutMs = 1000)
                            error("Expected discovery timeout")
                        } catch (failure: ProbeFailure) {
                            assertEquals("discovery timeout", failure.message)
                        }
                    } else probe(owner).discover(id)
                }
                assertNotNull(server.takeRequest(3, TimeUnit.SECONDS))
                assertNotNull(server.takeRequest(3, TimeUnit.SECONDS))
                when (change) {
                    "account" -> owner.value = ProbeOwner(context.copy(account = Account("t", "u", 0, context.server)), 1)
                    "instance" -> owner.value = ProbeOwner(context.copy(server = "https://other.invalid"), 1)
                    "occurrence" -> owner.value = ProbeOwner(context, 2)
                }
                assertNotNull(withTimeoutOrNull(2000) { task.join() })
                assertEquals(change != "deadline", task.isCancelled)
                assertEquals(2, server.requestCount)
            }
        }
    }
}
