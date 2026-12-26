package net.wingress.mobivious.player.sabr

import java.io.IOException
import java.security.SecureRandom
import net.wingress.mobivious.data.ApiContext
import net.wingress.mobivious.data.InvidiousApi
import org.json.JSONArray
import java.util.Base64
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject

private fun JSONObject.string(key: String) = (opt(key) as? String)?.takeIf { it.isNotBlank() }
private fun JSONObject.number(key: String) = opt(key)?.toString()?.toLongOrNull()?.takeIf { it >= 0 }

private fun JSONObject.range(key: String): LongRange? {
    val range = optJSONObject(key) ?: return null
    val start = range.number("start") ?: return null
    val end = range.number("end") ?: return null
    return (start..end).takeIf { start <= end && end < Long.MAX_VALUE }
}

private fun JSONObject.format(): SabrFormat? {
    val itag = number("itag")?.takeIf { it in 1..Int.MAX_VALUE.toLong() } ?: return null
    val modified = number("lastModified")?.takeIf { it > 0 } ?: return null
    val tags = string("xtags")
    if (!isNull("xtags") && tags == null) return null
    val mime = string("mimeType") ?: return null
    if (mime.substringBefore(';') !in setOf("audio/mp4", "audio/webm", "video/mp4", "video/webm")) return null
    val init = range("initRange") ?: return null
    val index = range("indexRange") ?: return null
    if (init.last >= index.first) return null
    fun int(key: String) = number(key)?.takeIf { it <= Int.MAX_VALUE }?.toInt() ?: 0
    val track = optJSONObject("audioTrack")
    val label = track?.string("displayName")?.take(128)
    val language = track?.string("id")?.substringBefore('.')?.takeIf { it.matches(Regex("[a-zA-Z0-9-]{1,35}")) }
    val original = track == null || label?.contains("original", ignoreCase = true) == true ||
        (track.optBoolean("audioIsDefault") && label?.contains("dub", ignoreCase = true) != true)
    return SabrFormat(itag.toInt(), modified, tags, mime, init, index, int("bitrate"), int("width"), int("height"),
        int("fps"), language, label, original, optBoolean("isDrc"))
}

internal fun JSONObject.requirePlayable() {
    when (getJSONObject("playabilityStatus").getString("status")) {
        "OK" -> Unit
        "LOGIN_REQUIRED" -> throw ProbeFailure("The video provider requires sign-in.", denied = true)
        else -> throw ProbeFailure("The video provider restricted playback.", denied = true)
    }
}

internal fun parseSession(response: JSONObject, videoId: String, client: WebClient, nonce: String): SabrSession {
    response.requirePlayable()
    val details = response.getJSONObject("videoDetails")
    require(details.string("videoId") == videoId && !details.optBoolean("isLive") && !details.optBoolean("isPostLiveDvr"))
    val streaming = response.getJSONObject("streamingData")
    val url = streaming.string("serverAbrStreamingUrl")?.toHttpUrlOrNull() ?: throw ProbeFailure("missing or invalid SABR URL")
    require(url.validStreamUrl())
    val config = response.getJSONObject("playerConfig").getJSONObject("mediaCommonConfig")
        .getJSONObject("mediaUstreamerRequestConfig").string("videoPlaybackUstreamerConfig")
    val bytes = Base64.getDecoder().decode(requireNotNull(config).replace('-', '+').replace('_', '/'))
    require(bytes.isNotEmpty())
    val adaptive = streaming.getJSONArray("adaptiveFormats")
    val formats = mutableListOf<SabrFormat>()
    var duration: Long? = null
    for (i in 0 until adaptive.length()) {
        val item = adaptive.optJSONObject(i) ?: continue
        formats += item.format() ?: continue
        item.number("approxDurationMs")?.takeIf { it > 0 }?.let { duration = minOf(duration ?: it, it) }
    }
    if (!formats.any { it.mimeType.startsWith("audio/") } || !formats.any { it.mimeType.startsWith("video/") })
        throw ProbeFailure("missing indexed audio or video")
    val durationMs = duration ?: details.number("lengthSeconds")?.takeIf { it in 1..Long.MAX_VALUE / 1000 }?.times(1000)
    return SabrSession(url.newBuilder().setQueryParameter("alr", "yes").setQueryParameter("cpn", nonce).build(),
        nonce, client, bytes, requireNotNull(durationMs), formats)
}

internal class ProbeFailure(reason: String, val denied: Boolean = false) : IOException(reason)

// youtubei.js 18.3.0 VISIONOS values and sabr_helpers.js fallback. Never forward Android headers.
private const val WEB = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Safari/537.36"
private const val VISION = "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15"

private fun webClient(body: String): WebClient {
    require(body.startsWith(")]}'"))
    val device = JSONArray(body.substring(4)).getJSONArray(0).getJSONArray(2).getJSONArray(0).getJSONArray(0)
    val visitor = requireNotNull(device.opt(13) as? String)
    val version = requireNotNull(device.opt(16) as? String)
    require(visitor.matches(Regex("[A-Za-z0-9_%=+/-]{1,2048}")) && version.isNotBlank())
    return WebClient(visitor, version, device.opt(17) as? String, device.opt(18) as? String)
}

private fun playerBody(id: String, web: WebClient, stamp: Int): JSONObject {
    val client = JSONObject().put("clientName", "VISIONOS").put("clientVersion", "1.02")
        .put("visitorData", web.visitor).put("platform", "MOBILE").put("userAgent", VISION)
        .put("deviceMake", "Apple").put("deviceModel", "RealityDevice17,1")
        .put("osName", "visionOS").put("osVersion", "26.5.23O471").put("hl", "en").put("gl", "US")
    return JSONObject().put("videoId", id).put("context", JSONObject().put("client", client))
        .put("contentCheckOk", true).put("racyCheckOk", true)
        .put("playbackContext", JSONObject().put("contentPlaybackContext", JSONObject().put("signatureTimestamp", stamp)))
}

internal class PlayerResponse(val body: JSONObject, private val id: String, private val web: WebClient) {
    fun vod(): SabrSession {
        val nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(12).also(SecureRandom()::nextBytes))
        return parseSession(body, id, web, nonce)
    }
}

internal suspend fun discoverSession(
    api: InvidiousApi, context: ApiContext, id: String, stage: (String) -> Unit = {}
): SabrSession = discoverPlayer(api, context, id, stage).vod()

internal suspend fun discoverPlayer(
    api: InvidiousApi, context: ApiContext, id: String, stage: (String) -> Unit = {}
): PlayerResponse {
    require(id.matches(Regex("[A-Za-z0-9_-]{11}")))
    suspend fun proxy(path: String, body: JSONObject? = null, web: WebClient? = null): String {
        val headers = JSONArray()
        fun header(key: String, value: String) { headers.put(JSONArray().put(key).put(value)) }
        header("user-agent", if (web == null) WEB else VISION)
        val query = mutableMapOf("__host" to "www.youtube.com")
        if (web != null) {
            header("x-goog-visitor-id", web.visitor)
            header("x-youtube-client-name", "101")
            header("x-youtube-client-version", "1.02")
            query["prettyPrint"] = "false"
            query["alt"] = "json"
        }
        query["__headers"] = headers.toString()
        return api.request("proxy/$path", if (body == null) "GET" else "POST", body,
            query = query, context = context, accept = "*/*", allowCachedFallback = false, maxResponseBytes = 8L shl 20)
    }
    stage("visitor")
    val web = webClient(proxy("sw.js_data"))
    stage("iframe")
    val iframe = proxy("iframe_api").replace("\\/", "/")
    val player = requireNotNull(Regex("/player/([A-Za-z0-9_-]{1,64})/").find(iframe)).groupValues[1]
    stage("timestamp")
    val script = proxy("s/player/$player/player_es6.vflset/en_US/base.js")
    val stamp = requireNotNull(Regex("""\bsignatureTimestamp["']?\s*:\s*(\d+)\b""").find(script))
        .groupValues[1].toInt()
    require(stamp > 0)
    stage("player")
    val response = proxy("youtubei/v1/player", playerBody(id, web, stamp), web)
    return PlayerResponse(JSONObject(response), id, web)
}
