package net.wingress.mobivious.player.sabr

internal class BufferedRange(
    val format: SabrFormat, val startMs: Long, val durationMs: Long, val sequences: IntRange
)

// Session-local control state. Each response operates on a copy until framing and ownership checks pass.
internal class SabrPolicy(previous: SabrPolicy? = null) {
    private val values: MutableMap<Long, ByteArray> = previous?.values?.toMutableMap() ?: mutableMapOf<Long, ByteArray>()
    private val active: MutableSet<Long> = previous?.active?.toMutableSet() ?: mutableSetOf<Long>()
    private var cookie: ByteArray? = previous?.cookie
    var backoffMs = 0L
        private set

    fun next(message: Proto) {
        backoffMs = message.number(4) ?: 0
        if (backoffMs !in 0..10_000) throw SabrFailure("Excessive SABR backoff")
        cookie = message.bytes(7)
    }

    fun update(message: Proto) {
        val type = message.number(1) ?: return
        valid(type in 0..Int.MAX_VALUE.toLong())
        if (message.number(5) == 2L && type in values) return
        values[type] = message.bytes(3) ?: return
        if (message.number(4) == 1L) active.add(type)
        valid(values.size <= 64 && values.values.sumOf { it.size } <= 512 * 1024 && active.size <= 64)
    }

    fun sending(message: Proto) {
        message.types(1) { active.add(it); valid(active.size <= 64) }
        message.types(2) { active.remove(it) }
        message.types(3) { values.remove(it); active.remove(it) }
    }

    fun encode(writer: ProtoWriter) = with(writer) {
        cookie?.let { bytes(3, it) }
        values.forEach { (type, value) ->
            if (type in active) message(5) {
                number(1, type)
                bytes(2, value)
            } else number(6, type)
        }
    }
}

internal fun SabrSession.abrRequest(
    audio: SabrFormat, video: SabrFormat?, initialized: Set<SabrFormat>,
    timeMs: Long, rate: Float, buffered: List<BufferedRange>, policy: SabrPolicy
): ByteArray = proto {
    require(timeMs in 0..durationMs && rate.isFinite() && rate > 0 && buffered.size <= 128)
    message(1) { // ClientAbrState
        number(28, timeMs)
        float(35, rate)
        number(40, if (video == null) 1 else 0)
    }
    initialized.forEach { format(2, it) }
    buffered.forEach { range ->
        require(range.format in initialized && range.startMs >= 0 && range.durationMs > 0 &&
            !range.sequences.isEmpty() && range.sequences.first > 0)
        message(3) {
            format(1, range.format)
            number(2, range.startMs)
            number(3, range.durationMs)
            number(4, range.sequences.first.toLong())
            number(5, range.sequences.last.toLong())
        }
    }
    bytes(5, ustreamer)
    format(16, audio)
    video?.let { format(17, it) }
    message(19) {
        message(1) {
            number(16, client.clientName.toLong())
            bytes(17, client.version.toByteArray())
            client.osName?.let { bytes(18, it.toByteArray()) }
            client.osVersion?.let { bytes(19, it.toByteArray()) }
        }
        policy.encode(this)
    }
}.also { require(it.size <= 2 * 1024 * 1024) }
