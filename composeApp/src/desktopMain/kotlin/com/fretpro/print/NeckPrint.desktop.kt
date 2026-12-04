package com.fretpro.print

import com.fretpro.music.VoicingPosition
import com.fretpro.music.withAccidentalSigns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.net.InetSocketAddress
import java.net.Socket

private const val DEFAULT_PRINTER = "192.168.1.87:9100"

actual val canPrintNeck: Boolean = true

/** Set FRETPRO_PRINTER=host:port to use another printer. */
actual val neckPrinterAddress: String =
    System.getenv("FRETPRO_PRINTER")?.takeIf { it.isNotBlank() } ?: DEFAULT_PRINTER

actual fun renderNeckPreview(job: NeckPrintJob): ImageBitmap? = renderNeckLandscape(job).toComposeImageBitmap()

actual suspend fun printNeck(job: NeckPrintJob, address: String): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        val image = renderNeckForThermal(job)
        val blocks = encodeEscPosRaster(image.width, image.height) { x, y ->
            image.getRGB(x, y) and 0xFF < 128
        }
        val trimmed = address.trim()
        require(trimmed.isNotEmpty()) { "Printer address is empty." }
        val host = if (':' in trimmed) trimmed.substringBeforeLast(':') else trimmed
        val port = if (':' in trimmed) trimmed.substringAfterLast(':').toIntOrNull() ?: 9100 else 9100
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), 8_000)
            socket.soTimeout = 10_000
            val out = socket.getOutputStream()
            blocks.forEach { block ->
                out.write(block)
                out.flush()
                delay(80)
            }
            delay(500)
        }
    }
}

// Geometry of the landscape layout before the 90° turn. The values match the
// first hand-made print (mi-frigyen-576px.png), so new prints look the same.
private const val HEADER = 250
private const val FIRST_FRET = HEADER + 96
private const val FRET_STEP = 63
private const val TOP_STRING = 61
private const val STRING_STEP = 82
private const val FRET_NUMBER_Y = 527
private const val MARKER_RADIUS = 23
private const val CONTEXT_RADIUS = 9
private const val TITLE_WIDTH = 220

// Helvetica Neue draws ♭ and ♯ tight to the note letter. Arial puts a wide gap after them.
private val PrintFontFamily: String =
    if (Font("Helvetica Neue", Font.BOLD, 12).family == "Helvetica Neue") "Helvetica Neue" else "Arial"

/**
 * Draws the neck as a black-and-white portrait strip, [THERMAL_WIDTH_DOTS] wide.
 * The neck runs down the paper: turn the paper a quarter turn to read it.
 */
fun renderNeckForThermal(job: NeckPrintJob): BufferedImage {
    val landscape = renderNeckLandscape(job)
    val length = landscape.width
    // Turn a quarter turn clockwise and threshold to pure black and white.
    val portrait = BufferedImage(THERMAL_WIDTH_DOTS, length, BufferedImage.TYPE_BYTE_BINARY)
    for (y in 0 until THERMAL_WIDTH_DOTS) {
        for (x in 0 until length) {
            val dark = landscape.getRGB(x, y) and 0xFF < 128
            portrait.setRGB(THERMAL_WIDTH_DOTS - 1 - y, x, if (dark) 0xFF000000.toInt() else -1)
        }
    }
    return portrait
}

/** The neck before the quarter turn: frets run left to right, [THERMAL_WIDTH_DOTS] tall. */
fun renderNeckLandscape(job: NeckPrintJob): BufferedImage {
    val strings = job.fretboard.stringsHighToLow
    val fretCount = job.fretboard.fretCount
    val length = FIRST_FRET + fretCount * FRET_STEP + FRET_STEP / 2 + 40
    val landscape = BufferedImage(length, THERMAL_WIDTH_DOTS, BufferedImage.TYPE_INT_RGB)

    val g = landscape.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g.color = Color.WHITE
    g.fillRect(0, 0, length, THERMAL_WIDTH_DOTS)
    g.color = Color.BLACK

    val noteFont = Font(PrintFontFamily, Font.BOLD, 25)
    val smallNoteFont = Font(PrintFontFamily, Font.BOLD, 19)
    val numberFont = Font(PrintFontFamily, Font.PLAIN, 23)

    fun fretX(fret: Int) = FIRST_FRET + fret * FRET_STEP
    fun stringY(index: Int) = TOP_STRING + index * STRING_STEP
    val lastStringY = stringY(strings.lastIndex)

    drawTitle(g, withAccidentalSigns(job.title), Font(PrintFontFamily, Font.BOLD, 25))

    // Strings, from the open-string column to the last fret.
    g.stroke = BasicStroke(2f)
    strings.indices.forEach { index ->
        g.drawLine(fretX(0), stringY(index), fretX(fretCount), stringY(index))
    }
    // Fret wires; the nut is thicker. One closing line after the last fret.
    (1..fretCount + 1).forEach { fret ->
        val x = fretX(fret) - FRET_STEP / 2
        g.stroke = BasicStroke(if (fret == 1) 4f else 2f)
        g.drawLine(x, stringY(0), x, lastStringY)
    }
    (0..fretCount).forEach { fret ->
        drawCentered(g, fret.toString(), numberFont, fretX(fret), FRET_NUMBER_Y)
    }

    strings.forEachIndexed { index, positions ->
        drawCentered(g, withAccidentalSigns(positions.first().note.displayName(job.accidentalStyle)), noteFont, HEADER + 32, stringY(index))
        positions.forEach { position ->
            val inVoicing = job.highlightedPositions?.contains(VoicingPosition(index, position.fret)) == true
            val inContext = position.note in job.highlightedNotes
            val x = fretX(position.fret)
            val y = stringY(index)
            when {
                inVoicing || (job.highlightedPositions == null && inContext) -> {
                    val label = withAccidentalSigns(position.note.displayName(job.accidentalStyle))
                    val isRoot = position.note == job.root
                    g.stroke = BasicStroke(2f)
                    g.color = if (isRoot) Color.BLACK else Color.WHITE
                    g.fillOval(x - MARKER_RADIUS, y - MARKER_RADIUS, MARKER_RADIUS * 2, MARKER_RADIUS * 2)
                    g.color = Color.BLACK
                    g.drawOval(x - MARKER_RADIUS, y - MARKER_RADIUS, MARKER_RADIUS * 2, MARKER_RADIUS * 2)
                    g.color = if (isRoot) Color.WHITE else Color.BLACK
                    drawCentered(g, label, if (label.length > 1) smallNoteFont else noteFont, x, y)
                    g.color = Color.BLACK
                }
                inContext -> {
                    // Scale notes around a chord voicing: a small ring, filled for the root.
                    g.stroke = BasicStroke(2f)
                    g.color = Color.WHITE
                    g.fillOval(x - CONTEXT_RADIUS, y - CONTEXT_RADIUS, CONTEXT_RADIUS * 2, CONTEXT_RADIUS * 2)
                    g.color = Color.BLACK
                    if (position.note == job.root) {
                        g.fillOval(x - CONTEXT_RADIUS, y - CONTEXT_RADIUS, CONTEXT_RADIUS * 2, CONTEXT_RADIUS * 2)
                    } else {
                        g.drawOval(x - CONTEXT_RADIUS, y - CONTEXT_RADIUS, CONTEXT_RADIUS * 2, CONTEXT_RADIUS * 2)
                    }
                }
            }
        }
    }
    g.dispose()
    return landscape
}

private fun drawCentered(g: Graphics2D, text: String, font: Font, centerX: Int, centerY: Int) {
    g.font = font
    val metrics = g.fontMetrics
    val x = centerX - metrics.stringWidth(text) / 2
    val y = centerY - (metrics.ascent + metrics.descent) / 2 + metrics.ascent
    g.drawString(text, x, y)
}

/** Wraps the title into lines no wider than the header and centers them across the strings. */
private fun drawTitle(g: Graphics2D, title: String, font: Font) {
    g.font = font
    val metrics = g.fontMetrics
    val lines = mutableListOf<String>()
    title.split(' ').filter { it.isNotEmpty() }.forEach { word ->
        val candidate = lines.lastOrNull()?.let { "$it $word" }
        if (candidate != null && metrics.stringWidth(candidate) <= TITLE_WIDTH) {
            lines[lines.lastIndex] = candidate
        } else {
            lines += word
        }
    }
    val lineHeight = metrics.height
    val firstCenter = THERMAL_WIDTH_DOTS / 2 - (lines.size - 1) * lineHeight / 2
    lines.forEachIndexed { index, line ->
        drawCentered(g, line, font, 15 + TITLE_WIDTH / 2, firstCenter + index * lineHeight)
    }
}
