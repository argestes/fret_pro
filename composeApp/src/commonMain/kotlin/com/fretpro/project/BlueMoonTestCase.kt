package com.fretpro.project

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType

private val Flats = AccidentalStyle.FLATS

private fun passage(
    root: PitchClass,
    chordType: ChordType,
    scaleType: ScaleType,
    phrase: String? = null,
): ScalePassage {
    val chord = SavedChord(root, chordType, Flats)
    return ScalePassage(
        chordContext = chord.symbol,
        chord = chord,
        scale = SavedScale(root, scaleType, Flats),
        phrase = phrase,
    )
}

/**
 * A compact chord-scale reading of the New Real Book 3 Blue Moon lead sheet.
 *
 * The melody is intentionally omitted. Chord symbols keep Brandt-Roemer
 * notation (MA / MI) as printed on the chart.
 */
fun blueMoonTestProject(): SongProject {
    val preIntro = SongSection(
        id = "section-pre-intro",
        title = "Pre-intro",
        scale = SavedScale(PitchClass.parse("Bb"), ScaleType.MIXOLYDIAN, Flats),
        scaleRoadmap = listOf(
            passage(
                PitchClass.parse("Bb"),
                ChordType.DOMINANT_SEVENTH,
                ScaleType.MIXOLYDIAN,
                "Pickup",
            ),
        ),
    )
    val aCycle = listOf(
        passage(
            PitchClass.parse("Eb"),
            ChordType.MAJOR_SEVENTH,
            ScaleType.MAJOR,
            "A1",
        ),
        passage(PitchClass.C, ChordType.MINOR_SEVENTH, ScaleType.NATURAL_MINOR),
        passage(PitchClass.F, ChordType.MINOR_SEVENTH, ScaleType.DORIAN),
        passage(PitchClass.parse("Bb"), ChordType.DOMINANT_SEVENTH, ScaleType.MIXOLYDIAN),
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
            passage(PitchClass.F, ChordType.MINOR_SEVENTH, ScaleType.DORIAN, "B1"),
            passage(
                PitchClass.parse("Bb"),
                ChordType.DOMINANT_SEVENTH,
                ScaleType.MIXOLYDIAN,
            ),
            passage(PitchClass.parse("Eb"), ChordType.MAJOR_SIXTH, ScaleType.MAJOR),
            passage(PitchClass.C, ChordType.MINOR_SEVENTH, ScaleType.NATURAL_MINOR),
            passage(PitchClass.F, ChordType.MINOR_SEVENTH, ScaleType.DORIAN, "B2"),
            passage(
                PitchClass.parse("Bb"),
                ChordType.DOMINANT_SEVENTH,
                ScaleType.MIXOLYDIAN,
            ),
            passage(PitchClass.parse("Eb"), ChordType.MAJOR_SIXTH, ScaleType.MAJOR),
            passage(
                PitchClass.A,
                ChordType.DOMINANT_SEVENTH_SHARP_ELEVENTH,
                ScaleType.LYDIAN_DOMINANT,
            ),
            passage(
                PitchClass.parse("Ab"),
                ChordType.MINOR_SEVENTH,
                ScaleType.DORIAN,
                "B3",
            ),
            passage(
                PitchClass.parse("Db"),
                ChordType.DOMINANT_SEVENTH,
                ScaleType.MIXOLYDIAN,
            ),
            passage(PitchClass.parse("Gb"), ChordType.MAJOR_SEVENTH, ScaleType.MAJOR),
            passage(PitchClass.F, ChordType.DOMINANT_SEVENTH, ScaleType.MIXOLYDIAN),
            passage(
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
                PitchClass.parse("Eb"),
                ChordType.MAJOR_SIXTH,
                ScaleType.MAJOR,
                "Ending",
            ),
            passage(PitchClass.parse("Ab"), ChordType.MINOR_SEVENTH, ScaleType.DORIAN),
            passage(
                PitchClass.parse("Db"),
                ChordType.DOMINANT_SEVENTH,
                ScaleType.MIXOLYDIAN,
            ),
            passage(PitchClass.parse("Eb"), ChordType.MAJOR_SIXTH, ScaleType.MAJOR),
        ),
    )

    return SongProject(
        id = "blue-moon-test",
        title = "Blue Moon",
        sections = listOf(preIntro, sectionA, sectionB, sectionC),
    )
}
