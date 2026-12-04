package com.fretpro.print

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.ChordVoicing
import com.fretpro.music.Fretboard
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleType
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NeckRenderTest {
    private val fretboard = Fretboard()

    @Test
    fun rendersScaleAsPrinterWidthStrip() {
        val job = NeckPrintJob(
            title = "Eb Major (Ionian)",
            fretboard = fretboard,
            root = PitchClass.E,
            highlightedNotes = Scale(PitchClass.E, ScaleType.PHRYGIAN).notes,
            highlightedPositions = null,
            accidentalStyle = AccidentalStyle.FLATS,
        )
        val image = renderNeckForThermal(job)

        assertEquals(THERMAL_WIDTH_DOTS, image.width)
        assertTrue(image.height > 1000)
        save(image, "neck-scale.png")
    }

    @Test
    fun rendersChordVoicingOverScale() {
        val job = NeckPrintJob(
            title = "C#m7 Dorian b2 Bb notes",
            fretboard = fretboard,
            root = PitchClass.C_SHARP,
            highlightedNotes = Scale(PitchClass.C_SHARP, ScaleType.DORIAN).notes,
            highlightedPositions = ChordVoicing(listOf(null, 4, 6, 4, 5, 4)).positions,
            accidentalStyle = AccidentalStyle.SHARPS,
        )
        save(renderNeckForThermal(job), "neck-chord.png")
    }

    private fun save(image: java.awt.image.BufferedImage, name: String) {
        val dir = File("build/print-previews").apply { mkdirs() }
        ImageIO.write(image, "png", File(dir, name))
    }
}
