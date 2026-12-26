package net.wingress.mobivious.player.sabr

import java.nio.ByteBuffer
import kotlin.math.roundToLong

internal class WebmSegment(
    val sequence: Int, val startMs: Long, val endMs: Long,
    val firstByte: Long, val lastByte: Long?
)

internal class WebmIndex(val init: ByteArray, val segments: List<WebmSegment>)

private const val SEGMENT = 0x18538067
private const val INFO = 0x1549a966
private const val SCALE = 0x2ad7b1
private const val DURATION = 0x4489
private const val CUES = 0x1c53bb6b
private const val POINT = 0xbb
private const val TIME = 0xb3
private const val POSITIONS = 0xb7
private const val CLUSTER = 0xf1

// EBML IDs retain the width marker. Sizes drop it and reserve all ones for unknown size.
private fun ByteBuffer.vint(id: Boolean, allowUnknown: Boolean = false): Long {
    valid(hasRemaining())
    val first = get().toInt() and 255
    val width = Integer.numberOfLeadingZeros(first) - 23
    valid(width <= (if (id) 4 else 8) && remaining() >= width - 1)
    var value = (if (id) first else first and (255 ushr width)).toLong()
    repeat(width - 1) { value = (value shl 8) or (get().toLong() and 255) }
    if (!id && value == (1L shl (7 * width)) - 1) {
        valid(allowUnknown)
        return Long.MAX_VALUE
    }
    return value
}

private fun ByteBuffer.elements(visit: (Int, ByteBuffer) -> Unit) {
    while (hasRemaining()) {
        val id = vint(true).toInt()
        val size = vint(false)
        valid(size <= remaining())
        visit(id, slice().apply { limit(size.toInt()) })
        position(position() + size.toInt())
    }
}

private fun ByteBuffer.child(target: Int): ByteBuffer {
    var result: ByteBuffer? = null
    elements { id, payload -> if (id == target && result == null) result = payload }
    return result ?: throw SabrFailure("Missing WebM element")
}

private fun ByteBuffer.unsigned(): Long {
    valid(remaining() in 1..8)
    var value = 0L
    while (hasRemaining()) value = (value shl 8) or (get().toLong() and 255)
    valid(value >= 0)
    return value
}

// Like sabr_webm_index.js, use one cue per SABR sequence and leave the last range open.
internal fun SabrFormat.webmIndex(data: ByteArray): WebmIndex {
    valid(initRange.first == 0L && !initRange.isEmpty() && initRange.last < indexRange.first &&
        !indexRange.isEmpty() && indexRange.last < data.size)
    val init = data.copyOf(initRange.last.toInt() + 1)
    val header = ByteBuffer.wrap(init)
    valid(header.vint(true) == 0x1a45dfa3L)
    val length = header.vint(false)
    valid(length <= header.remaining())
    header.position(header.position() + length.toInt())
    valid(header.vint(true) == SEGMENT.toLong())
    // Only the Segment is allowed to extend beyond the initialization bytes.
    val size = header.vint(false, allowUnknown = true)
    val base = header.position().toLong()
    valid(size >= indexRange.last + 1 - base)
    var scale = 1_000_000L
    var duration = Double.NaN
    header.child(INFO).elements { id, payload ->
        when (id) {
            SCALE -> scale = payload.unsigned()
            DURATION -> duration = when (payload.remaining()) {
                4 -> payload.float.toDouble()
                8 -> payload.double
                else -> throw SabrFailure("Invalid WebM duration")
            }
        }
    }
    fun millis(ticks: Double): Long {
        val ms = ticks * scale / 1_000_000
        valid(ms >= 0 && ms < Long.MAX_VALUE.toDouble())
        return ms.roundToLong()
    }
    val end = millis(duration)
    val index = ByteBuffer.wrap(data, indexRange.first.toInt(), (indexRange.last - indexRange.first + 1).toInt())
    val segments = mutableListOf<WebmSegment>()
    var start = -1L
    var offset = -1L
    index.child(CUES).elements { id, point ->
        if (id == POINT) {
            val time = millis(point.duplicate().child(TIME).unsigned().toDouble())
            val relative = point.child(POSITIONS).child(CLUSTER).unsigned()
            valid(relative < size && relative <= Long.MAX_VALUE - base)
            val position = base + relative
            valid(time > start && time < end && position > offset && position > indexRange.last)
            if (start >= 0) segments.add(WebmSegment(segments.size + 1, start, time, offset, position - 1))
            start = time
            offset = position
        }
    }
    valid(start >= 0)
    segments.add(WebmSegment(segments.size + 1, start, end, offset, null))
    return WebmIndex(init, segments)
}

internal fun SabrFormat.segmentIndex(data: ByteArray): SegmentIndex {
    if (mimeType.substringBefore(';').endsWith("/mp4")) return index(data)
    val webm = webmIndex(data)
    return SegmentIndex(webm.init, webm.segments.map { segment ->
        val size = segment.lastByte?.let {
            val length = it - segment.firstByte + 1
            valid(length in 1..Int.MAX_VALUE.toLong())
            length.toInt()
        }
        SabrSegment(segment.sequence, segment.startMs, segment.endMs, size)
    })
}
