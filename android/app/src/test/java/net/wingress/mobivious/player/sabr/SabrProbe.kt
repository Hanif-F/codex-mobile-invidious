package net.wingress.mobivious.player.sabr

import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import net.wingress.mobivious.data.ApiContext
import net.wingress.mobivious.data.ApiException
import net.wingress.mobivious.data.InstanceAccess
import net.wingress.mobivious.data.InstanceAccessException
import net.wingress.mobivious.data.InvidiousApi
import net.wingress.mobivious.data.playbackStream
import org.json.JSONException

internal class ProbeOwner(val context: ApiContext, val occurrence: Long)

internal class SabrProbe(private val owner: StateFlow<ProbeOwner>, access: InstanceAccess) {
    private val api = InvidiousApi({ owner.value.context.server }, { owner.value.context.account },
        generation = { owner.value.context.generation }, access = access)

    suspend fun discover(id: String, timeoutMs: Long = 60_000): SabrSession =
        withTimeoutOrNull(timeoutMs) { requestSession(id) } ?: throw ProbeFailure("discovery timeout")

    private suspend fun requestSession(id: String): SabrSession = coroutineScope {
        val initial = owner.value
        val context = initial.context
        val watcher = launch {
            owner.first { it !== initial }
            this@coroutineScope.cancel("Discovery replaced")
        }
        var stage = "metadata"
        fun checkOwner() {
            if (owner.value !== initial) throw CancellationException("Discovery replaced")
        }
        try {
            require(id.matches(Regex("[A-Za-z0-9_-]{11}")))
            InvidiousApi.normalizeServer(context.server, debug = true)
            val details = api.video(id, context = context)
            require(details.video.id == id && !details.video.live && !details.video.unavailable && details.upcoming != true)
            if (details.playbackStream(context.server, true) != null) throw ProbeFailure("native streams available")
            discoverSession(api, context, id) { stage = it }.also { checkOwner() }
        } catch (e: Exception) {
            checkOwner()
            val message = when (e) {
                is CancellationException -> throw e
                is ProbeFailure -> e.message
                is InstanceAccessException -> e.reason.name
                is ApiException -> when (e.status) {
                    404, 405 -> "unsupported HTTP ${e.status}"
                    403 -> "forbidden or disabled proxy"
                    else -> "HTTP ${e.status}"
                }
                is InterruptedIOException -> "timeout"
                is IOException -> "transport failure"
                is JSONException, is IllegalArgumentException -> "invalid response"
                else -> throw e
            }
            throw ProbeFailure("$stage: $message")
        } finally {
            watcher.cancel()
        }
    }
}
