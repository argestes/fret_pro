package com.fretpro.project

import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType

fun onTheSunnySideProject(): SongProject {
    val chords = listOf(
        SavedChord(PitchClass.C, ChordType.MAJOR_SIXTH),
        SavedChord(PitchClass.E, ChordType.DOMINANT_SEVENTH),
        SavedChord(PitchClass.F, ChordType.MAJOR_SEVENTH),
    )
    return SongProject(
        id = "on-the-sunny-side-of-the-street",
        title = "On the Sunny Side of the Street",
        sections = listOf(
            SongSection(
                id = "section-a",
                title = "A",
                scale = SavedScale(PitchClass.C, ScaleType.MAJOR),
                scaleRoadmap = chords.map { chord ->
                    ScalePassage(
                        chordContext = chord.symbol,
                        chord = chord,
                        scale = SavedScale(
                            chord.root,
                            if (chord.type == ChordType.DOMINANT_SEVENTH) {
                                ScaleType.MIXOLYDIAN
                            } else {
                                ScaleType.MAJOR
                            },
                        ),
                    )
                },
            ),
        ),
    )
}
