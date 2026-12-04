package com.fretpro.music

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScaleSearchTest {
    @Test
    fun findsAliasesAbbreviationsAndTypos() {
        assertTrue(scaleMatches(ScaleType.NATURAL_MINOR, "aeolian"))
        assertTrue(scaleMatches(ScaleType.MIXOLYDIAN, "mixolydan"))
        assertTrue(scaleMatches(ScaleType.LYDIAN_DOMINANT, "lyddom"))
        assertTrue(scaleMatches(ScaleType.DORIAN, "  DORIAN  "))
        assertFalse(scaleMatches(ScaleType.DORIAN, "xyzxyz"))
        assertTrue(scaleMatches(ScaleType.DORIAN, ""))
    }

    @Test
    fun eachModalFamilyContainsAllSevenRotations() {
        val parents = listOf(ScaleType.MAJOR, ScaleType.MELODIC_MINOR, ScaleType.HARMONIC_MINOR)
        parents.forEach { parent ->
            val modes = ScaleType.entries.filter { it.family == parent.family }
            assertEquals(7, modes.size)
            val pitches = parent.intervals.sorted()
            modes.forEachIndexed { index, mode ->
                assertEquals(pitches.map { (it - pitches[index] + 12) % 12 }.toSet(), mode.intervals)
            }
        }
        assertEquals(ChordType.DIMINISHED, ScaleType.LOCRIAN.relatedChordType())
        assertEquals(ChordType.AUGMENTED, ScaleType.LYDIAN_AUGMENTED.relatedChordType())
    }
}
