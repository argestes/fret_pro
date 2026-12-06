package com.fretpro.project

import kotlin.test.Test
import kotlin.test.assertEquals

class PassageVoicingTest {
    private val song = blueMoonTestProject()
    private val section = song.sections.first { it.scaleRoadmap.isNotEmpty() }
    private val chord = section.scaleRoadmap.first().chord
    private val frets = listOf(6, 8, 6, 7, 6, 6)

    @Test
    fun theVoicingGoesIntoTheMatchingPassage() {
        val updated = song.setPassageVoicing(section.id, 0, chord.root, chord.type, frets)
        val passage = updated.sections.first { it.id == section.id }.scaleRoadmap.first()
        assertEquals(frets, passage.chord.voicingFretsLowToHigh)
    }

    @Test
    fun theVoicingSurvivesASaveAndALoad() {
        val updated = song.setPassageVoicing(section.id, 0, chord.root, chord.type, frets)
        assertEquals(updated, decodeSong(encodeSong(updated)))
    }

    @Test
    fun anotherChordOrAMissingPassageChangesNothing() {
        val otherRoot = com.fretpro.music.PitchClass.entries.first { it != chord.root }
        assertEquals(song, song.setPassageVoicing(section.id, 0, otherRoot, chord.type, frets))
        assertEquals(song, song.setPassageVoicing(section.id, 999, chord.root, chord.type, frets))
        assertEquals(song, song.setPassageVoicing("no-such-section", 0, chord.root, chord.type, frets))
    }
}
