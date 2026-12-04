package com.fretpro.print

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.Fretboard
import com.fretpro.music.PitchClass
import com.fretpro.music.VoicingPosition
import androidx.compose.ui.graphics.ImageBitmap

/** Width of the print area on 80 mm paper at 203 dpi. */
const val THERMAL_WIDTH_DOTS = 576

/** One neck diagram to print, as the fretboard panel shows it. */
data class NeckPrintJob(
    val title: String,
    val fretboard: Fretboard,
    val root: PitchClass,
    val highlightedNotes: Set<PitchClass>,
    val highlightedPositions: Set<VoicingPosition>?,
    val accidentalStyle: AccidentalStyle,
)

/** True when this platform can send a job to the thermal printer. */
expect val canPrintNeck: Boolean

/** The default printer address, as host:port. */
expect val neckPrinterAddress: String

/** Renders the job and sends it to the thermal printer at [address] (host:port). */
expect suspend fun printNeck(job: NeckPrintJob, address: String = neckPrinterAddress): Result<Unit>

/** The neck as it prints, laid out landscape so it reads on screen. Null when printing is not available. */
expect fun renderNeckPreview(job: NeckPrintJob): ImageBitmap?

/**
 * Encodes a 1-bit image as ESC/POS commands: one header, one `GS v 0` raster block
 * for each strip of [stripRows] rows, and one footer that feeds and cuts the paper.
 * Send the blocks one by one with a short pause, so the printer buffer does not overflow.
 */
fun encodeEscPosRaster(
    width: Int,
    height: Int,
    stripRows: Int = 24,
    isBlack: (x: Int, y: Int) -> Boolean,
): List<ByteArray> {
    require(width > 0 && width % 8 == 0) { "Raster width must be a positive multiple of 8." }
    require(height > 0) { "Raster height must be positive." }
    require(stripRows in 1..255) { "Strip rows must be 1 to 255." }

    val bytesPerRow = width / 8
    val blocks = mutableListOf<ByteArray>()
    // ESC @ (reset), ESC a 1 (center).
    blocks += byteArrayOf(0x1B, 0x40, 0x1B, 0x61, 0x01)

    var top = 0
    while (top < height) {
        val rows = minOf(stripRows, height - top)
        val block = ByteArray(8 + bytesPerRow * rows)
        block[0] = 0x1D
        block[1] = 0x76
        block[2] = 0x30
        block[3] = 0x00
        block[4] = (bytesPerRow and 0xFF).toByte()
        block[5] = (bytesPerRow shr 8).toByte()
        block[6] = (rows and 0xFF).toByte()
        block[7] = (rows shr 8).toByte()
        for (row in 0 until rows) {
            for (byteIndex in 0 until bytesPerRow) {
                var value = 0
                for (bit in 0 until 8) {
                    if (isBlack(byteIndex * 8 + bit, top + row)) value = value or (0x80 shr bit)
                }
                block[8 + row * bytesPerRow + byteIndex] = value.toByte()
            }
        }
        blocks += block
        top += rows
    }

    // ESC d 4 (feed four lines), GS V 0 (full cut).
    blocks += byteArrayOf(0x1B, 0x64, 0x04, 0x1D, 0x56, 0x00)
    return blocks
}
