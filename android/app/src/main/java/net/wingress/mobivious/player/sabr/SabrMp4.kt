package net.wingress.mobivious.player.sabr

import java.nio.ByteBuffer

internal class SabrSegment(val sequence: Int, val startMs: Long, val endMs: Long, val size: Int?)
internal class SegmentIndex(val init: ByteArray, val segments: List<SabrSegment>) {
    fun at(positionMs: Long) = segments.first { positionMs in it.startMs until it.endMs }
}

private fun ByteBuffer.uint() = int.toLong() and 0xffffffffL

private fun ByteBuffer.box(name: String): ByteBuffer {
    while (remaining() >= 8) {
        val size = int
        val type = ByteArray(4).also { get(it) }.decodeToString()
        valid(size >= 8 && size - 8 <= remaining())
        if (type == name) return slice().apply { limit(size - 8) }
        position(position() + size - 8)
    }
    throw SabrFailure("Missing MP4 $name box")
}

// The initialization response includes the movie header and a separate, inclusive index range.
internal fun SabrFormat.index(data: ByteArray): SegmentIndex {
    valid(initRange.first == 0L && initRange.last < indexRange.first && indexRange.last < data.size)
    val init = data.copyOfRange(0, initRange.last.toInt() + 1)
    valid(ByteBuffer.wrap(init).box("ftyp").remaining() >= 8)
    valid(ByteBuffer.wrap(init).box("moov").box("trak").remaining() > 0)
    val sidx = ByteBuffer.wrap(data, indexRange.first.toInt(), (indexRange.last - indexRange.first + 1).toInt())
        .box("sidx")
    with(sidx) {
        valid(remaining() >= 24)
        val version = int ushr 24
        valid(version == 0 || version == 1 && remaining() >= 28)
        int // reference ID
        val scale = uint()
        var start = if (version == 0) uint() else long
        if (version == 0) int else long // first offset is irrelevant to sequence-based requests
        val count = int and 0xffff
        valid(scale > 0 && count > 0 && remaining() == count * 12)
        fun millis(ticks: Long): Long {
            valid(ticks in 0..(Long.MAX_VALUE - scale) / 1000)
            return (ticks * 1000 + scale / 2) / scale
        }
        return SegmentIndex(init, List(count) { i ->
            val size = int
            val startMs = millis(start)
            start += uint()
            val endMs = millis(start)
            int // SAP flags
            valid(size > 0 && endMs > startMs) // Reject hierarchical references.
            SabrSegment(i + 1, startMs, endMs, size)
        })
    }
}
