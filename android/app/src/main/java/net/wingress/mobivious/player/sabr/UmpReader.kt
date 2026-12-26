package net.wingress.mobivious.player.sabr

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okio.Buffer
import okio.BufferedSource

private const val MAX_SEGMENT = 16L * 1024 * 1024

// UMP uses a prefix length and little-endian continuation bytes, unlike protobuf varints.
private fun BufferedSource.umpInt(): Long {
    val first = readByte().toInt() and 255
    if (first < 128) return first.toLong()
    if (first >= 240) return readIntLe().toLong() and 0xffffffffL
    val extra = if (first < 192) 1 else if (first < 224) 2 else 3
    val bits = 7 - extra
    var result = first.toLong() and ((1L shl bits) - 1)
    repeat(extra) { result = result or ((readByte().toLong() and 255) shl (bits + 8 * it)) }
    return result
}

internal fun HttpUrl.validStreamUrl() = isHttps && port == 443 && host.endsWith(".googlevideo.com") &&
    username.isEmpty() && password.isEmpty() && fragment == null && encodedPath == "/videoplayback"

internal class UmpResult(val policy: SabrPolicy, val redirect: HttpUrl?, val media: ByteArray?)

// Keep only the requested segment, but drain the complete response for trailing policy and errors.
internal fun readUmp(
    source: BufferedSource, target: SabrFormat, sequence: Int?, previous: SabrPolicy,
    checkActive: () -> Unit = {}
): UmpResult {
    val policy = SabrPolicy(previous)
    val pending = mutableSetOf<Int>()
    val output = Buffer()
    var wanted: Int? = null
    var expected: Long? = null
    var complete = false
    var redirect: HttpUrl? = null
    var budget = 64L * 1024 * 1024
    var parts = 0
    while (!source.exhausted()) {
        checkActive()
        val type = source.umpInt()
        val length = source.umpInt()
        budget -= length
        valid(++parts <= 16384 && budget >= 0 && length <= MAX_SEGMENT + 1)
        fun message(): Proto {
            valid(length <= 64 * 1024)
            return Proto(source.readByteArray(length))
        }
        when (type) {
            20L -> {
                val header = message()
                val id = header.number(1) ?: -1
                valid(id in 0..255 && pending.add(id.toInt()))
                val format = header.bytes(13)?.let(::Proto) ?: continue
                val init = header.number(8) == 1L
                if (format.number(1) != target.itag.toLong() || format.number(2) != target.lastModified ||
                    format.text(3) != target.xtags || init != (sequence == null) ||
                    (!init && header.number(9) != sequence?.toLong())) continue
                valid(wanted == null && !complete && (header.number(17) ?: 0) == 0L &&
                    (header.number(7) ?: 0) == 0L)
                wanted = id.toInt()
                expected = header.number(14)
                valid(expected == null || expected in 1..MAX_SEGMENT)
            }
            21L -> {
                valid(length >= 1)
                val id = source.readByte().toInt() and 255
                valid(id in pending)
                if (id == wanted) {
                    valid(output.size + length - 1 <= (expected ?: MAX_SEGMENT))
                    source.readFully(output, length - 1)
                } else source.skip(length - 1)
            }
            22L -> {
                valid(length == 1L)
                val id = source.readByte().toInt() and 255
                valid(pending.remove(id))
                if (id == wanted) {
                    valid(output.size > 0 && (expected == null || output.size == expected))
                    complete = true
                    wanted = null
                }
            }
            35L -> policy.next(message())
            43L -> {
                valid(redirect == null)
                redirect = message().text(1)?.toHttpUrlOrNull()?.takeIf { it.validStreamUrl() }
                    ?: throw SabrFailure("Invalid SABR redirect")
            }
            44L -> throw SabrFailure("SABR server error")
            46L -> throw SabrFailure("SABR session reload required", reloadRequired = true)
            57L -> policy.update(message())
            58L -> if (message().number(1) == 3L) throw SabrFailure("SABR protection required", denied = true)
            59L -> policy.sending(message())
            else -> source.skip(length)
        }
    }
    valid(pending.isEmpty())
    return UmpResult(policy, redirect, if (complete) output.readByteArray() else null)
}
