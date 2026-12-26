package net.wingress.mobivious.player.sabr

import java.io.IOException
import okio.Buffer

internal class SabrFailure(reason: String, val reloadRequired: Boolean = false, val transient: Boolean = false, val denied: Boolean = false) : IOException(reason)

internal fun valid(condition: Boolean) {
    if (!condition) throw SabrFailure("Malformed SABR response")
}

// Non-negative integers, bytes, messages and float playback rate. See docs/SABR_PROTOCOL.md.
private fun Buffer.varint(value: Long) {
    require(value >= 0)
    var n = value
    while (n >= 128) {
        writeByte(n.toInt() or 128)
        n = n ushr 7
    }
    writeByte(n.toInt())
}

private fun Buffer.varint(): Long {
    var n = 0L
    for (shift in 0..63 step 7) {
        val b = readByte().toInt() and 255
        valid(shift < 63 || b <= 1)
        n = n or ((b and 127).toLong() shl shift)
        if (b < 128) return n
    }
    throw SabrFailure("Invalid protobuf integer")
}

internal class ProtoWriter {
    private val buffer = Buffer()
    fun number(field: Int, value: Long) {
        buffer.varint(field * 8L)
        buffer.varint(value)
    }
    fun float(field: Int, value: Float) {
        buffer.varint(field * 8L + 5)
        buffer.writeIntLe(value.toBits())
    }
    fun bytes(field: Int, value: ByteArray) {
        buffer.varint(field * 8L + 2)
        buffer.varint(value.size.toLong())
        buffer.write(value)
    }
    fun message(field: Int, write: ProtoWriter.() -> Unit) = bytes(field, proto(write))
    fun format(field: Int, track: SabrFormat) = message(field) {
        number(1, track.itag.toLong())
        number(2, track.lastModified)
        track.xtags?.let { bytes(3, it.toByteArray()) }
    }
    fun finish() = buffer.readByteArray()
}

internal fun proto(write: ProtoWriter.() -> Unit) = ProtoWriter().apply(write).finish()

// Only small control messages are materialized. Keep unknown fixed-width fields skippable.
internal class Proto(bytes: ByteArray) {
    private val fields = mutableMapOf<Int, MutableList<Any>>()
    init {
        val data = Buffer().write(bytes)
        var count = 0
        while (!data.exhausted()) {
            val tag = data.varint()
            valid(tag in 8..0xffffffffL && ++count <= 512)
            val value = when (tag.toInt() and 7) {
                0 -> data.varint()
                1 -> { data.skip(8); continue }
                2 -> data.readByteArray(data.varint().also { valid(it in 0..data.size) })
                5 -> { data.skip(4); continue }
                else -> throw SabrFailure("Invalid protobuf wire type")
            }
            fields.getOrPut((tag ushr 3).toInt()) { mutableListOf() }.add(value)
        }
    }
    fun number(field: Int) = fields[field]?.last() as? Long
    fun bytes(field: Int) = fields[field]?.last() as? ByteArray
    fun text(field: Int) = bytes(field)?.decodeToString()
    fun types(field: Int, consume: (Long) -> Unit) {
        fun accept(value: Long) {
            valid(value in 0..Int.MAX_VALUE.toLong())
            consume(value)
        }
        fields[field]?.forEach { value ->
            if (value is Long) accept(value) else {
                val packed = Buffer().write(value as ByteArray)
                while (!packed.exhausted()) accept(packed.varint())
            }
        }
    }
}
