package com.fretpro.music

import kotlin.test.Test
import kotlin.test.assertEquals

class MusicSymbolsTest {
    @Test
    fun replacesNoteAndDegreeAccidentals() {
        assertEquals("E♭ Major (Ionian)", withAccidentalSigns("Eb Major (Ionian)"))
        assertEquals("C♯ Dorian ♭2", withAccidentalSigns("C# Dorian b2"))
        assertEquals("B♭7 Lydian ♯2", withAccidentalSigns("Bb7 Lydian #2"))
    }

    @Test
    fun keepsOrdinaryWords() {
        assertEquals("Blue Moon · Dorian", withAccidentalSigns("Blue Moon · Dorian"))
        assertEquals("Abbey Road", withAccidentalSigns("Abbey Road"))
    }
}
