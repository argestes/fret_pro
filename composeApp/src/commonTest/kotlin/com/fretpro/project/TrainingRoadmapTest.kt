package com.fretpro.project

import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrainingRoadmapTest {
    private fun passage(root: PitchClass, label: String) = ScalePassage(
        chordContext = label,
        chord = SavedChord(root, ChordType.MAJOR),
        scale = SavedScale(root, ScaleType.MAJOR),
    )

    private val verse = SongSection(
        id = "verse",
        title = "Verse",
        scaleRoadmap = listOf(passage(PitchClass.C, "C"), passage(PitchClass.F, "F")),
    )
    private val bridge = SongSection(id = "bridge", title = "Bridge")
    private val chorus = SongSection(
        id = "chorus",
        title = "Chorus",
        scaleRoadmap = listOf(passage(PitchClass.G, "G")),
    )
    private val project = SongProject("song", "Song", listOf(verse, bridge, chorus))

    @Test
    fun stepsFollowSongOrderAndSkipSectionsWithoutPassages() {
        val roadmap = TrainingRoadmap(project)

        assertEquals(listOf("C", "F", "G"), roadmap.steps.map { it.passage.chordContext })
        assertEquals(listOf("verse", "verse", "chorus"), roadmap.steps.map { it.section.id })
        assertEquals(listOf(0, 1, 0), roadmap.steps.map { it.passageIndex })
    }

    @Test
    fun indexOfFindsTheStepForASectionAndPassage() {
        val roadmap = TrainingRoadmap(project)

        assertEquals(1, roadmap.indexOf("verse", 1))
        assertEquals(2, roadmap.indexOf("chorus", 0))
        assertNull(roadmap.indexOf("bridge", 0))
        assertNull(roadmap.indexOf("verse", null))
        assertNull(roadmap.indexOf(null, 0))
    }

    @Test
    fun nextAndPreviousWrapAroundTheSong() {
        val roadmap = TrainingRoadmap(project)

        assertEquals(1, roadmap.nextIndex(0))
        assertEquals(0, roadmap.nextIndex(2))
        assertEquals(2, roadmap.previousIndex(0))
    }

    @Test
    fun nextAndPreviousRejectAnIndexWithoutAStep() {
        val roadmap = TrainingRoadmap(project)

        assertFailsWith<IllegalArgumentException> { roadmap.nextIndex(3) }
        assertFailsWith<IllegalArgumentException> { roadmap.previousIndex(-1) }
        assertFailsWith<IllegalArgumentException> { TrainingRoadmap(null).nextIndex(0) }
    }

    @Test
    fun anIndexWithoutAStepHasNoUpcomingStep() {
        val roadmap = TrainingRoadmap(project)

        assertNull(roadmap.upcomingAfter(3))
        assertNull(roadmap.upcomingAfter(-1))
    }

    @Test
    fun indexOfIsNullForAPassageIndexOutsideTheSection() {
        assertNull(TrainingRoadmap(project).indexOf("verse", 2))
    }

    @Test
    fun upcomingStepWrapsFromTheLastPassageToTheFirst() {
        val roadmap = TrainingRoadmap(project)

        assertEquals("F", roadmap.upcomingAfter(0)?.passage?.chordContext)
        assertEquals("C", roadmap.upcomingAfter(2)?.passage?.chordContext)
    }

    @Test
    fun aSinglePassageHasNoUpcomingStep() {
        val roadmap = TrainingRoadmap(SongProject("song", "Song", listOf(chorus)))

        assertNull(roadmap.upcomingAfter(0))
    }

    @Test
    fun noProjectGivesAnEmptyRoadmap() {
        val roadmap = TrainingRoadmap(null)

        assertTrue(roadmap.steps.isEmpty())
        assertNull(roadmap.indexOf("verse", 0))
        assertNull(roadmap.upcomingAfter(0))
    }

    @Test
    fun blueMoonWrapsFromTheLastPassageToThePickup() {
        val roadmap = TrainingRoadmap(blueMoonTestProject())
        val last = roadmap.steps.lastIndex

        val upcoming = roadmap.upcomingAfter(last)

        assertEquals("section-pre-intro", upcoming?.section?.id)
        assertEquals("Pickup", upcoming?.passage?.phrase)
    }
}
