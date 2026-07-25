package com.fretpro.project

import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType
import kotlin.test.Test
import kotlin.test.assertEquals

class SongProjectTest {
    @Test
    fun appendingSectionsPreservesTimelineOrder() {
        val project = SongProject(id = "song-1", title = "Night Drive")
        val verse = SongSection("section-1", "Verse", PitchClass.E, ScaleType.NATURAL_MINOR)
        val chorus = SongSection("section-2", "Chorus", PitchClass.G, ScaleType.MAJOR)

        val updated = project.append(verse).append(chorus)

        assertEquals(listOf("Verse", "Chorus"), updated.sections.map { it.title })
    }
}
