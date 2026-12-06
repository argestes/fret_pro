package com.fretpro.project

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SongCodecTest {
    @Test
    fun builtInSongsSurviveARoundTrip() {
        listOf(blueMoonTestProject(), onTheSunnySideProject()).forEach { project ->
            assertEquals(project, decodeSong(encodeSong(project)))
        }
    }

    @Test
    fun customNotesVoicingsAndAwkwardTextSurviveARoundTrip() {
        val project = SongProject(
            id = "song-1",
            title = "Tabs\tand\\slashes\nand lines",
            sections = listOf(
                SongSection(
                    id = "section-1",
                    title = "Intro",
                    scale = SavedScale(PitchClass.D_SHARP, ScaleType.NATURAL_MINOR, AccidentalStyle.FLATS, setOf(PitchClass.D_SHARP, PitchClass.F)),
                    chords = listOf(
                        SavedChord(PitchClass.C, ChordType.MINOR, voicingFretsLowToHigh = listOf(null, 3, 5, 5, 4, 3)),
                        SavedChord(PitchClass.G, ChordType.MINOR),
                    ),
                    notes = "Play softly",
                ),
                SongSection(
                    id = "section-2",
                    title = "Empty",
                    scale = SavedScale(PitchClass.A, ScaleType.NATURAL_MINOR, notes = emptySet()),
                ),
                SongSection(id = "section-3", title = "Nothing yet"),
            ),
        )
        assertEquals(project, decodeSong(encodeSong(project)))
    }

    @Test
    fun unreadableTextGivesNull() {
        assertNull(decodeSong(""))
        assertNull(decodeSong("not a song"))
        assertNull(decodeSong("fret-pro-song\t99\nproject\tid\ttitle\n"))
        assertNull(decodeSong("fret-pro-song\t1\nproject\tid\ttitle\nchord\tC\tMINOR\tSHARPS\t-\n"))
    }

    @Test
    fun theSaveTimeIsStoredApartFromTheSong() {
        val song = blueMoonTestProject()
        val text = encodeSong(song, savedAtMillis = 1_765_000_000_000L)
        assertEquals(song, decodeSong(text))
        assertEquals(1_765_000_000_000L, decodeSavedAt(text))
        assertNull(decodeSavedAt(encodeSong(song)))
    }

    @Test
    fun theSaveTimeReadsAsAnAge() {
        val day = 86_400_000L
        val now = 100 * day
        assertEquals("Saved today", savedAgoLabel(now - 1000, now))
        assertEquals("Saved yesterday", savedAgoLabel(now - day, now))
        assertEquals("Saved 3 days ago", savedAgoLabel(now - 3 * day, now))
        assertEquals("Saved 3 weeks ago", savedAgoLabel(now - 21 * day, now))
        assertNull(savedAgoLabel(null, now))
    }
}
