package net.wingress.mobivious.player.sabr

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import java.util.UUID
import net.wingress.mobivious.BuildConfig
import net.wingress.mobivious.data.ApiContext
import net.wingress.mobivious.data.InstanceAccess
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import org.json.JSONObject

internal class LiveManifest(val url: HttpUrl, val mime: String, val active: Boolean)

private fun HttpUrl.liveTarget() = isHttps && port == 443 && host.endsWith(".googlevideo.com") &&
    username.isEmpty() && password.isEmpty() && fragment == null &&
    (encodedPath.startsWith("/api/manifest/") || encodedPath.startsWith("/videoplayback/") || encodedPath == "/videoplayback")

internal fun liveManifest(response: JSONObject, id: String): LiveManifest? {
    val details = response.optJSONObject("videoDetails") ?: return null
    val active = details.optBoolean("isLive")
    if (!active && !details.optBoolean("isPostLiveDvr")) return null
    valid(details.optString("videoId") == id && response.optJSONObject("playabilityStatus")?.optString("status") == "OK")
    val streams = response.optJSONObject("streamingData")
    for ((field, mime) in listOf("hlsManifestUrl" to MimeTypes.APPLICATION_M3U8, "dashManifestUrl" to MimeTypes.APPLICATION_MPD)) {
        val url = streams?.optString(field)?.toHttpUrlOrNull() ?: continue
        if (url.liveTarget() && url.encodedPath.startsWith("/api/manifest/")) return LiveManifest(url, mime, active)
    }
    throw SabrFailure("Live manifest unavailable")
}

internal fun HttpUrl.liveProxy(server: HttpUrl, range: String?): HttpUrl {
    if (!liveTarget()) throw SabrFailure("Unsupported live media address")
    val proxy = server.newBuilder().encodedPath("/proxy/live").query(null)
        .addQueryParameter("__host", host).addQueryParameter("__path", encodedPath)
        .addQueryParameter("__headers", if (range == null) "[]" else """[["range","$range"]]""")
    for (i in 0 until querySize) {
        val name = queryParameterName(i)
        if (!name.startsWith("__")) proxy.addQueryParameter(name, queryParameterValue(i))
    }
    return proxy.build()
}

// Keep the signed address out of the MediaItem. Media3 needs the upstream base URI to resolve
// relative playlists, segments and manifest refreshes. Every open is independently proxied.
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal class LivePlayback(val manifest: LiveManifest, private val context: ApiContext, private val access: InstanceAccess) {
    val uri: Uri = Uri.parse("sabr://${UUID.randomUUID()}/live")

    fun install(player: ExoPlayer, item: MediaItem, positionMs: Long) {
        if (BuildConfig.DEBUG) SabrMediaSource.onDebugPlayer?.invoke(player)
        val server = context.server.toHttpUrl()
        val http = OkHttpDataSource.Factory(access.client(OkHttpClient.Builder().followRedirects(false).build()) { context })
        val subtitles = item.localConfiguration?.subtitleConfigurations.orEmpty().map { it.uri }
        val factory = DataSource.Factory {
            val transport = http.createDataSource()
            object : DataSource by transport {
                private var resolved: Uri? = null
                override fun getUri() = resolved
                override fun open(dataSpec: DataSpec): Long {
                    val target = if (dataSpec.uri == this@LivePlayback.uri) manifest.url else dataSpec.uri.toString().toHttpUrlOrNull()
                        ?: throw SabrFailure("Invalid live URI")
                    resolved = Uri.parse(target.toString())
                    if (dataSpec.uri in subtitles && target.scheme == server.scheme && target.host == server.host &&
                        target.port == server.port) return transport.open(dataSpec)
                    val range = when {
                        dataSpec.length != C.LENGTH_UNSET.toLong() -> "bytes=${dataSpec.position}-${dataSpec.position + dataSpec.length - 1}"
                        dataSpec.position != 0L -> "bytes=${dataSpec.position}-"
                        else -> null
                    }
                    return transport.open(dataSpec.withUri(Uri.parse(target.liveProxy(server, range).toString())))
                }
            }
        }
        val source = DefaultMediaSourceFactory(factory).createMediaSource(item)
        if (manifest.active && positionMs == 0L) player.setMediaSource(source) else player.setMediaSource(source, positionMs)
    }
}
