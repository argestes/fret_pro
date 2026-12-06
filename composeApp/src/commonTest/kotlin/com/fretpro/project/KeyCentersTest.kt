package com.fretpro.project

import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KeyCentersTest {
    private val eb = PitchClass.parse("Eb")

    @Test
    fun modesOfAMajorScaleGiveThatKey() {
        assertEquals(eb, SavedScale(PitchClass.F, ScaleType.DORIAN).parentMajorKey())
        assertEquals(eb, SavedScale(PitchClass.parse("Bb"), ScaleType.MIXOLYDIAN).parentMajorKey())
        assertEquals(eb, SavedScale(PitchClass.C, ScaleType.NATURAL_MINOR).parentMajorKey())
        assertEquals(eb, SavedScale(eb, ScaleType.MAJOR).parentMajorKey())
    }

    @Test
    fun aScaleOutsideTheMajorModesHasNoKey() {
        assertNull(SavedScale(PitchClass.A, ScaleType.LYDIAN_DOMINANT).parentMajorKey())
        assertNull(SavedScale(PitchClass.C, ScaleType.MINOR_PENTATONIC).parentMajorKey())
    }

    @Test
    fun aChordIsInTheKeyWhenAllItsNotesAre() {
        val bb7 = SavedChord(PitchClass.parse("Bb"), ChordType.DOMINANT_SEVENTH)
        val eb7 = SavedChord(eb, ChordType.DOMINANT_SEVENTH)
        assertEquals(emptyList(), bb7.notesOutside(eb))
        assertEquals(listOf(PitchClass.parse("Db")), eb7.notesOutside(eb))
    }

    @Test
    fun blueMoonIsInEbAndItsBridgeLeavesTheKeyFiveTimes() {
        val song = blueMoonTestProject()
        val bridge = song.sections.first { it.title == "B" }
        assertEquals(eb, song.songKey())
        assertEquals(eb, bridge.homeKey(song))

        val outside = bridge.scaleRoadmap.filter { it.chord.notesOutside(eb).isNotEmpty() }.map { it.chordContext }
        assertEquals(listOf("(A9(#11))", "AbMI7", "Db7", "GbMA7", "Gb6", "F7"), outside)
    }
}
