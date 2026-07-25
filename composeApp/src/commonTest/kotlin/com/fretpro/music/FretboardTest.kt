package com.fretpro.music

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FretboardTest {
    @Test
    fun standardTuningIsDisplayedHighToLow() {
        val board = Fretboard(fretCount = 18)

        assertEquals(6, board.stringsHighToLow.size)
        assertEquals(PitchClass.E, board.stringsHighToLow.first().first().note)
        assertEquals(PitchClass.E, board.stringsHighToLow.last().first().note)
        assertEquals(PitchClass.B, board.stringsHighToLow[1].first().note)
    }

    @Test
    fun everyStringIncludesOpenPositionAndLastFret() {
        val board = Fretboard(fretCount = 18)

        board.stringsHighToLow.forEach { string ->
            assertEquals(19, string.size)
            assertEquals(0, string.first().fret)
            assertEquals(18, string.last().fret)
        }
    }

    @Test
    fun eMinorPentatonicContainsExpectedNotesOnly() {
        val scale = Scale(PitchClass.E, ScaleType.MINOR_PENTATONIC)

        assertEquals(
            setOf(PitchClass.E, PitchClass.G, PitchClass.A, PitchClass.B, PitchClass.D),
            scale.notes,
        )
        assertTrue(PitchClass.F !in scale.notes)
        assertTrue(PitchClass.C !in scale.notes)
    }
}
