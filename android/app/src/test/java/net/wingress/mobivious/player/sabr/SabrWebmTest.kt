package net.wingress.mobivious.player.sabr

import okio.ByteString.Companion.decodeHex
import org.junit.Assert.*
import org.junit.Test

class SabrWebmTest {
    private val init = "1a45dfa38018538067ff1549a9668e2ad7b1831e848044898443960000"
    private val cues = "1c53bb6b4014bb88b38100b783f18164bb88b38164b783f181c8"

    private fun parse(header: String = init, index: String = cues): WebmIndex {
        val bytes = (header + index).decodeHex().toByteArray()
        val boundary = header.length / 2L
        return SabrFormat(247, 1, null, "video/webm", 0L until boundary, boundary until bytes.size.toLong())
            .webmIndex(bytes)
    }

    @Test fun scaledCuesUseSegmentRelativePositionsAndOpenLastRange() {
        val result = parse()
        assertArrayEquals(init.decodeHex().toByteArray(), result.init)
        assertEquals(listOf(1, 2), result.segments.map { it.sequence })
        assertEquals(listOf(0L, 200L), result.segments.map { it.startMs })
        assertEquals(listOf(200L, 600L), result.segments.map { it.endMs })
        assertEquals(listOf(110L, 210L), result.segments.map { it.firstByte })
        assertEquals(listOf(209L, null), result.segments.map { it.lastByte })
    }

    @Test fun rejectsMissingDurationTruncatedCuesAndNonIncreasingRanges() {
        assertThrows(SabrFailure::class.java) { parse(init.replace("4489", "4488")) }
        for (bad in listOf(cues.dropLast(2), cues.replace("b38164", "b38100"), cues.dropLast(2) + "60")) {
            assertThrows(SabrFailure::class.java) { parse(index = bad) }
        }
    }
}
