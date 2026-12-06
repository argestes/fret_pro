package com.fretpro.project

import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType
import kotlin.test.Test
import kotlin.test.assertEquals

class SectionEditTest {
    private val song = SongProject(
        id = "song",
        title = "klkk",
        sections = listOf(SongSection(id = "verse", title = "Verse")),
    )
    private val c6 = SavedChord(PitchClass.C, ChordType.MAJOR_SIXTH)
    private val e7 = SavedChord(PitchClass.E, ChordType.DOMINANT_SEVENTH)

    @Test
    fun passagesGoInInOrderAndComeOutByIndex() {
        val added = song
            .addPassage("verse", passageFor(c6, ScaleType.MAJOR))
            .addPassage("verse", passageFor(e7, ScaleType.MIXOLYDIAN))
        assertEquals(listOf("C6", "E7"), added.sections.single().scaleRoadmap.map { it.chordContext })
        assertEquals(ScaleType.MIXOLYDIAN, added.sections.single().scaleRoadmap[1].scale.type)

        val removed = added.removePassage("verse", 0)
        assertEquals(listOf("E7"), removed.sections.single().scaleRoadmap.map { it.chordContext })
        assertEquals(added, added.removePassage("verse", 5))
    }

    @Test
    fun olderChordsMoveIntoTheRoadmap() {
        val older = song.updateSection("verse") { it.copy(chords = listOf(c6, e7)) }
        val section = older.chordsAsPassages().sections.single()
        assertEquals(emptyList(), section.chords)
        assertEquals(listOf("C6", "E7"), section.scaleRoadmap.map { it.chordContext })
        assertEquals(listOf(ScaleType.MAJOR, ScaleType.MIXOLYDIAN), section.scaleRoadmap.map { it.scale.type })
    }
}
