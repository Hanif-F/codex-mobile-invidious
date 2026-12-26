package net.wingress.mobivious.player.sabr

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.wingress.mobivious.data.ApiContext
import net.wingress.mobivious.data.InstanceAccess
import net.wingress.mobivious.data.InstanceAccessException
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

internal class InvalidIndex : IOException("Unsupported segment index")

private const val UMP = "application/vnd.yt-ump"
private const val PROTOBUF = "application/x-protobuf"

// One policy and request sequence across rendition changes. The owner cancels the calling scope on replacement.
internal class SabrClient(
    private val session: SabrSession, private val audio: SabrFormat, private val video: SabrFormat?,
    private val context: ApiContext, access: InstanceAccess, private val current: () -> Boolean
) {
    private val transport = access.client(OkHttpClient.Builder().followRedirects(false)
        .followSslRedirects(false).retryOnConnectionFailure(false).callTimeout(30, TimeUnit.SECONDS).build())
    private val mutex = Mutex()
    private var url = session.url
    private var requestNumber = 0L
    private var policy = SabrPolicy()
    private val indices = mutableMapOf<SabrFormat, SegmentIndex>()

    init {
        require(audio in session.formats && audio.mimeType.startsWith("audio/"))
        require(video == null || video in session.formats && video.mimeType.startsWith("video/"))
    }

    private fun address(upstream: HttpUrl): HttpUrl {
        require(upstream.validStreamUrl())
        val builder = context.server.toHttpUrl().newBuilder().encodedPath("/proxy/videoplayback")
        for (i in 0 until upstream.querySize) {
            val name = upstream.queryParameterName(i)
            if (name !in setOf("__host", "__path", "__headers", "rn")) {
                builder.addQueryParameter(name, upstream.queryParameterValue(i))
            }
        }
        return builder.addQueryParameter("__host", upstream.host)
            .addQueryParameter("__headers", """[["accept","$UMP"],["accept-encoding","identity"],["content-type","$PROTOBUF"]]""")
            .addQueryParameter("rn", (requestNumber++).toString()).build()
    }

    private fun checkCurrent() {
        if (!current()) throw CancellationException("SABR session replaced")
    }

    suspend fun initialize(track: SabrFormat): SegmentIndex = mutex.withLock {
        checkCurrent()
        indices[track] ?: request(track, null, 1f, emptyList()) { data ->
            try {
                track.segmentIndex(data).also { valid(it.segments.last().startMs <= session.durationMs) }
            } catch (_: SabrFailure) {
                throw InvalidIndex()
            }
        }.also { indices[track] = it }
    }

    suspend fun load(
        track: SabrFormat, segment: SabrSegment, rate: Float = 1f, buffered: List<BufferedRange> = emptyList()
    ): ByteArray = mutex.withLock {
        require(indices[track]?.segments?.getOrNull(segment.sequence - 1) === segment)
        request(track, segment, rate, buffered) { bytes ->
            valid(segment.size == null || bytes.size == segment.size)
            bytes
        }
    }

    private suspend fun <T> request(
        track: SabrFormat, segment: SabrSegment?, rate: Float, buffered: List<BufferedRange>, validate: (ByteArray) -> T
    ): T {
        require(track in session.formats)
        repeat(4) {
            checkCurrent()
            delay(policy.backoffMs)
            checkCurrent()
            val selectedVideo = if (track.audio) null else track
            val selectedAudio = if (track.audio) track else buffered.firstOrNull { it.format.audio }?.format ?: audio
            val body = session.abrRequest(selectedAudio, selectedVideo, indices.keys, segment?.startMs ?: 0, rate, buffered, policy)
            val request = Request.Builder().url(address(url)).tag(ApiContext::class.java, context)
                .header("Accept", UMP).header("Accept-Encoding", "identity")
                .post(body.toRequestBody(PROTOBUF.toMediaType())).build()
            val result = exchange(request, track, segment?.sequence, policy)
            val media = result.media?.let(validate)
            currentCoroutineContext().ensureActive()
            checkCurrent()
            policy = result.policy
            result.redirect?.let { url = it }
            if (media != null) return media
            if (result.redirect == null && policy.backoffMs == 0L) throw SabrFailure("Requested SABR segment missing")
        }
        throw SabrFailure("SABR redirect or backoff limit")
    }

    private suspend fun exchange(request: Request, track: SabrFormat, sequence: Int?, policy: SabrPolicy): UmpResult =
        suspendCancellableCoroutine { continuation ->
            val call = transport.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    continuation.resumeWithException(if (e is InstanceAccessException || e is SabrFailure) e
                        else SabrFailure("SABR transport failure", transient = e !is javax.net.ssl.SSLException))
                }

                override fun onResponse(call: Call, response: Response) {
                    val result = try {
                        response.use {
                            if (it.code != 200) throw SabrFailure("SABR HTTP ${it.code}",
                                denied = it.code.deniesPlayback(), reloadRequired = it.code == 410, transient = it.code == 408 || it.code in 500..599)
                            if (it.header("Content-Type")?.substringBefore(';') != UMP) throw SabrFailure("Expected UMP")
                            readUmp(it.body!!.source(), track, sequence, policy) {
                                continuation.context.ensureActive()
                                checkCurrent()
                            }
                        }
                    } catch (e: IOException) {
                        return onFailure(call, e)
                    } catch (e: CancellationException) {
                        continuation.cancel(e)
                        return
                    } catch (e: RuntimeException) {
                        return onFailure(call, SabrFailure("Invalid SABR response"))
                    }
                    continuation.resume(result)
                }
            })
        }
}
