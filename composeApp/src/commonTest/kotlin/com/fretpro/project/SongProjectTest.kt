package com.fretpro.project

import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SongProjectTest {
    @Test
    fun sectionsContainScaleContextAndChordProgression() {
        val verse = SongSection(
            id = "section-1",
            title = "Verse",
            scale = SavedScale(PitchClass.E, ScaleType.NATURAL_MINOR),
        )
        val project = SongProject(id = "song-1", title = "Night Drive")
            .append(verse)
            .updateSection("section-1") { section ->
                section.copy(
                    chords = section.chords +
                        SavedChord(PitchClass.E, ChordType.MINOR) +
                        SavedChord(PitchClass.C, ChordType.MAJOR),
                )
            }

        val savedVerse = project.sections.single()
        assertEquals("Verse", savedVerse.title)
        assertEquals(3, savedVerse.itemCount)
        assertEquals(listOf(PitchClass.E, PitchClass.C), savedVerse.chords.map { it.root })
    }

    @Test
    fun sectionsCanBeRenamedReorderedAndRemoved() {
        val intro = SongSection("intro", "Intro")
        val verse = SongSection("verse", "Verse")
        val chorus = SongSection("chorus", "Chorus")
        val project = SongProject("song-1", "Night Drive", listOf(intro, verse, chorus))

        val updated = project
            .updateSection("verse") { it.copy(title = "Verse 1") }
            .moveSection("chorus", -1)
            .removeSection("intro")

        assertEquals(listOf("Chorus", "Verse 1"), updated.sections.map { it.title })
    }

    @Test
    fun savedChordRetainsItsVoicing() {
        val chord = SavedChord(
            root = PitchClass.B,
            type = ChordType.DOMINANT_SEVENTH,
            voicingFretsLowToHigh = listOf(null, 2, 1, 2, 0, 2),
        )

        assertEquals("x 2 1 2 0 2", chord.fingering)
    }

    @Test
    fun blueMoonTestCaseUsesScaleRoadmapsInsteadOfMelodyNotes() {
        val project = blueMoonTestProject()

        assertEquals("Blue Moon", project.title)
        assertEquals(listOf("Pre-intro", "A", "B", "C"), project.sections.map { it.title })
        assertTrue(project.sections.all { it.scaleRoadmap.isNotEmpty() })
        assertEquals(listOf("Bb7"), project.sections.first().scaleRoadmap.map { it.chordContext })
        assertEquals(
            ChordType.DOMINANT_SEVENTH,
            project.sections.first().scaleRoadmap.single().chord.type,
        )
        assertTrue(project.sections.flatMap { it.scaleRoadmap }.any {
            it.scale.type == ScaleType.LYDIAN_DOMINANT
        })
        assertTrue(project.sections.flatMap { it.scaleRoadmap }.all {
            it.chord.root == it.scale.root
        })
        assertTrue(project.sections.flatMap { it.scaleRoadmap }.any {
            it.chord.type == ChordType.DOMINANT_SEVENTH_SHARP_ELEVENTH
        })
        assertEquals(
            listOf("EbMA7", "CMI7", "FMI7", "Bb7", "EbMA7", "CMI7", "FMI7", "Bb7"),
            project.sections.first { it.title == "A" }.scaleRoadmap.map { it.chordContext },
        )
    }

    @Test
    fun blueMoonBridgeFollowsTheNewRealBookChart() {
        val bridge = blueMoonTestProject().sections.first { it.title == "B" }

        assertEquals(ScaleType.MAJOR, bridge.scale?.type)
        assertEquals(PitchClass.parse("Eb"), bridge.scale?.root)
        assertEquals(
            listOf(
                "FMI7", "Bb7", "Eb6", "CMI7",
                "FMI7", "Bb7", "Eb6", "(A9(#11))",
                "AbMI7", "Db7", "GbMA7", "Gb6",
                "Bb/F", "F7", "Bb7sus", "Bb7",
            ),
            bridge.scaleRoadmap.map { it.chordContext },
        )
        assertEquals(listOf("B1", "B2", "B3", "B4"), bridge.scaleRoadmap.mapNotNull { it.phrase })
    }
}
