package com.fretpro.print

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EscPosRasterTest {
    @Test
    fun splitsImageIntoStripsWithHeaderAndFooter() {
        val blocks = encodeEscPosRaster(width = 16, height = 50, stripRows = 24) { _, _ -> false }

        assertEquals(5, blocks.size)
        assertContentEquals(byteArrayOf(0x1B, 0x40, 0x1B, 0x61, 0x01), blocks.first())
        assertContentEquals(byteArrayOf(0x1B, 0x64, 0x04, 0x1D, 0x56, 0x00), blocks.last())
        assertEquals(listOf(24, 24, 2), blocks.subList(1, 4).map { it[6].toInt() })
        assertEquals(8 + 2 * 2, blocks[3].size)
    }

    @Test
    fun packsPixelsMostSignificantBitFirst() {
        val block = encodeEscPosRaster(width = 16, height = 1) { x, _ -> x == 0 || x == 9 }[1]

        assertContentEquals(byteArrayOf(0x1D, 0x76, 0x30, 0x00, 2, 0, 1, 0), block.copyOfRange(0, 8))
        assertEquals(0x80.toByte(), block[8])
        assertEquals(0x40.toByte(), block[9])
    }

    @Test
    fun rejectsWidthThatIsNotAMultipleOfEight() {
        assertFailsWith<IllegalArgumentException> {
            encodeEscPosRaster(width = 10, height = 1) { _, _ -> false }
        }
    }
}
