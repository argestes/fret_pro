package com.fretpro.music

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PitchClassTest {
    @Test
    fun parsesSharpsFlatsAndUnicodeAccidentals() {
        assertEquals(PitchClass.C_SHARP, PitchClass.parse("C#"))
        assertEquals(PitchClass.C_SHARP, PitchClass.parse("D♭"))
        assertEquals(PitchClass.D_SHARP, PitchClass.parse("Eb"))
        assertEquals(PitchClass.A_SHARP, PitchClass.parse("Bb"))
        assertEquals(PitchClass.F_SHARP, PitchClass.parse("F♯"))
    }

    @Test
    fun rendersEnharmonicPitchNamesForTheRequestedStyle() {
        assertEquals("D♯", PitchClass.D_SHARP.displayName(AccidentalStyle.SHARPS))
        assertEquals("Eb", PitchClass.D_SHARP.displayName(AccidentalStyle.FLATS))
        assertEquals("C", PitchClass.C.displayName(AccidentalStyle.FLATS))
    }

    @Test
    fun rejectsMalformedNotes() {
        listOf("", "H", "C##", "nope").forEach {
            assertFailsWith<IllegalArgumentException> { PitchClass.parse(it) }
        }
    }

    @Test
    fun transpositionWrapsInBothDirections() {
        assertEquals(PitchClass.C, PitchClass.B.transpose(1))
        assertEquals(PitchClass.B, PitchClass.C.transpose(-1))
        assertEquals(PitchClass.E, PitchClass.E.transpose(12))
    }
}
