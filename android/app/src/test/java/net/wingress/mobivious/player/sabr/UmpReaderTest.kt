package net.wingress.mobivious.player.sabr

import java.io.IOException
import okio.Buffer
import okio.ForwardingSource
import okio.buffer
import org.junit.Assert.*
import org.junit.Test

internal val videoTrack = SabrFormat(134, 1234, null, "video/mp4", 0L..775L, 776L..839L)
internal val audioTrack = SabrFormat(140, 5678, "lang=en", "audio/mp4", 0L..24L, 25L..48L)
internal fun localMp4() = checkNotNull(UmpReaderTest::class.java.getResourceAsStream("/sabr-color.mp4")).use { it.readBytes() }

internal fun Buffer.part(type: Int, bytes: ByteArray): Buffer {
    writeByte(type)
    val n = bytes.size
    if (n < 128) writeByte(n) else {
        require(n < 16384)
        writeByte(128 or (n and 63))
        writeByte(n ushr 6)
    }
    return write(bytes)
}

internal fun Buffer.header(id: Int, track: SabrFormat, sequence: Int = 0, size: Int? = null) = part(20, proto {
    number(1, id.toLong())
    number(8, if (sequence == 0) 1 else 0)
    number(9, sequence.toLong())
    format(13, track)
    size?.let { number(14, it.toLong()) }
})

internal fun Buffer.fragment(bytes: ByteArray, sequence: Int = 0): Buffer =
    header(1, videoTrack, sequence, bytes.size).part(21, byteArrayOf(1) + bytes).part(22, byteArrayOf(1))

class UmpReaderTest {
    @Test fun splitFramesWithInterleavedTracksAndRealIndex() {
        val file = localMp4()
        val stream = Buffer().header(10, audioTrack).header(200, videoTrack)
            .part(21, byteArrayOf(10, 1, 2)).part(21, byteArrayOf(200.toByte()) + file.copyOf(300))
            .part(22, byteArrayOf(10)).part(21, byteArrayOf(200.toByte()) + file.copyOfRange(300, 840))
            .part(22, byteArrayOf(200.toByte()))
        val split = object : ForwardingSource(stream) {
            override fun read(sink: Buffer, byteCount: Long) = super.read(sink, minOf(1L, byteCount))
        }.buffer()
        val index = videoTrack.index(readUmp(split, videoTrack, null, SabrPolicy()).media!!)
        assertArrayEquals(file.copyOf(776), index.init)
        assertEquals(1, index.at(999).sequence)
        assertEquals(2, index.at(1000).sequence)
        assertEquals(2000L, index.at(1500).endMs)
        assertEquals(157, index.at(1500).size)
        assertEquals(782, index.at(0).size)
        for (bad in listOf(file.copyOf(839), file.clone().apply { this[792 + 2] = 0 },
            file.clone().apply { this[816] = 128.toByte() }, file.clone().apply { this[4] = 0 })) {
            assertThrows(SabrFailure::class.java) { videoTrack.index(bad) }
        }
    }

    @Test fun wrongSequenceModificationOrTagsCannotMatch() {
        val other = SabrFormat(140, 5678, "lang=de", "audio/mp4", 0L..24L, 25L..48L)
        val modified = SabrFormat(140, 5679, "lang=en", "audio/mp4", 0L..24L, 25L..48L)
        for ((track, seq) in listOf(other to 2, modified to 2, audioTrack to 1, audioTrack to 0)) {
            val stream = Buffer().header(1, track, seq).part(21, byteArrayOf(1, 42)).part(22, byteArrayOf(1))
            assertNull(readUmp(stream, audioTrack, 2, SabrPolicy()).media)
        }
    }

    @Test fun invalidLengthsTruncationMissingEndsAndTerminalErrorsFailClosed() {
        val complete = Buffer().fragment(byteArrayOf(42)).readByteArray()
        for (n in 1 until complete.size) {
            assertThrows(IOException::class.java) { readUmp(Buffer().write(complete.copyOf(n)), videoTrack, null, SabrPolicy()) }
        }
        for (stream in listOf(
            Buffer().writeByte(21).writeByte(240).writeIntLe(-1),
            Buffer().writeByte(20).writeByte(224).writeByte(0).writeByte(0).writeByte(1),
            Buffer().part(21, byteArrayOf()), Buffer().part(22, byteArrayOf(1)),
            Buffer().header(1, videoTrack).header(1, videoTrack),
            Buffer().header(1, videoTrack, size = 2).part(21, byteArrayOf(1, 5)).part(22, byteArrayOf(1)),
            Buffer().write(complete).part(58, byteArrayOf(8, 3)),
            Buffer().write(complete).part(44, byteArrayOf()), Buffer().part(46, byteArrayOf()),
            Buffer().part(43, proto { bytes(1, "https://example.com/videoplayback".toByteArray()) }),
            Buffer().part(35, proto { number(4, 10001) }),
            Buffer().part(57, proto { number(1, Long.MAX_VALUE); bytes(3, byteArrayOf(1)) }),
            Buffer().part(59, proto { number(1, Long.MAX_VALUE) })
        )) assertThrows(IOException::class.java) { readUmp(stream, videoTrack, null, SabrPolicy()) }
    }
}
