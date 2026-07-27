package com.fretpro.project

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType

private val Flats = AccidentalStyle.FLATS

private fun passage(
    chord: String,
    root: PitchClass,
    chordType: ChordType,
    scaleType: ScaleType,
    phrase: String? = null,
) = ScalePassage(
    chordContext = chord,
    chord = SavedChord(root, chordType, Flats),
    scale = SavedScale(root, scaleType, Flats),
    phrase = phrase,
)

/**
 * A compact chord-scale reading of the supplied Blue Moon lead sheet.
 *
 * The melody is intentionally omitted. Chord symbols are retained only as
 * context for the scale choice a player can use over each harmonic passage.
 */
fun blueMoonTestProject(): SongProject {
    val preIntro = SongSection(
        id = "section-pre-intro",
        title = "Pre-intro",
        scale = SavedScale(PitchClass.parse("Bb"), ScaleType.MIXOLYDIAN, Flats),
        scaleRoadmap = listOf(
            passage(
                "Bb7",
                PitchClass.parse("Bb"),
                ChordType.DOMINANT_SEVENTH,
                ScaleType.MIXOLYDIAN,
                "Pickup",
            ),
        ),
    )
    val aCycle = listOf(
        passage(
            "Ebmaj7",
            PitchClass.parse("Eb"),
            ChordType.MAJOR_SEVENTH,
            ScaleType.MAJOR,
            "A1",
        ),
        passage("Cm7", PitchClass.C, ChordType.MINOR_SEVENTH, ScaleType.NATURAL_MINOR),
        passage("Fm7", PitchClass.F, ChordType.MINOR_SEVENTH, ScaleType.DORIAN),
        passage("Bb7", PitchClass.parse("Bb"), ChordType.DOMINANT_SEVENTH, ScaleType.MIXOLYDIAN),
    )
    val sectionA = SongSection(
        id = "section-a",
        title = "A",
        scale = SavedScale(PitchClass.parse("Eb"), ScaleType.MAJOR, Flats),
        scaleRoadmap = aCycle + aCycle.mapIndexed { index, item ->
            item.copy(phrase = if (index == 0) "A2" else null)
        },
    )
    val sectionB = SongSection(
        id = "section-b",
        title = "B",
        scaleRoadmap = listOf(
            passage("Fm7", PitchClass.F, ChordType.MINOR_SEVENTH, ScaleType.DORIAN, "B1"),
            passage(
                "Bb7",
                PitchClass.parse("Bb"),
                ChordType.DOMINANT_SEVENTH,
                ScaleType.MIXOLYDIAN,
            ),
            passage("Eb6", PitchClass.parse("Eb"), ChordType.MAJOR_SIXTH, ScaleType.MAJOR),
            passage("Cm7", PitchClass.C, ChordType.MINOR_SEVENTH, ScaleType.NATURAL_MINOR),
            passage("Fm7", PitchClass.F, ChordType.MINOR_SEVENTH, ScaleType.DORIAN, "B2"),
            passage(
                "Bb7",
                PitchClass.parse("Bb"),
                ChordType.DOMINANT_SEVENTH,
                ScaleType.MIXOLYDIAN,
            ),
            passage("Eb6", PitchClass.parse("Eb"), ChordType.MAJOR_SIXTH, ScaleType.MAJOR),
            passage(
                "A7(#11)",
                PitchClass.A,
                ChordType.DOMINANT_SEVENTH_SHARP_ELEVENTH,
                ScaleType.LYDIAN_DOMINANT,
            ),
            passage(
                "Abm7",
                PitchClass.parse("Ab"),
                ChordType.MINOR_SEVENTH,
                ScaleType.DORIAN,
                "B3",
            ),
            passage(
                "Db7",
                PitchClass.parse("Db"),
                ChordType.DOMINANT_SEVENTH,
                ScaleType.MIXOLYDIAN,
            ),
            passage("Gbmaj7", PitchClass.parse("Gb"), ChordType.MAJOR_SEVENTH, ScaleType.MAJOR),
            passage("F7", PitchClass.F, ChordType.DOMINANT_SEVENTH, ScaleType.MIXOLYDIAN),
            passage(
                "Bb7sus",
                PitchClass.parse("Bb"),
                ChordType.DOMINANT_SEVENTH_SUSPENDED_FOURTH,
                ScaleType.MIXOLYDIAN,
            ),
        ),
    )
    val sectionC = SongSection(
        id = "section-c",
        title = "C",
        scale = SavedScale(PitchClass.parse("Eb"), ScaleType.MAJOR, Flats),
        scaleRoadmap = aCycle.mapIndexed { index, item ->
            item.copy(phrase = if (index == 0) "C1" else null)
        } + listOf(
            passage(
                "Eb6",
                PitchClass.parse("Eb"),
                ChordType.MAJOR_SIXTH,
                ScaleType.MAJOR,
                "Ending",
            ),
            passage("Abm7", PitchClass.parse("Ab"), ChordType.MINOR_SEVENTH, ScaleType.DORIAN),
            passage(
                "Db7",
                PitchClass.parse("Db"),
                ChordType.DOMINANT_SEVENTH,
                ScaleType.MIXOLYDIAN,
            ),
            passage("Eb6", PitchClass.parse("Eb"), ChordType.MAJOR_SIXTH, ScaleType.MAJOR),
        ),
    )

    return SongProject(
        id = "blue-moon-test",
        title = "Blue Moon",
        sections = listOf(preIntro, sectionA, sectionB, sectionC),
    )
}
