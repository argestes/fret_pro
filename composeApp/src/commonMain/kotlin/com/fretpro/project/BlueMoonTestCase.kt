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
    /** The chord as the chart prints it, when the chord type cannot show it (a slash chord or an option). */
    printedAs: String? = null,
): ScalePassage {
    val chord = SavedChord(root, chordType, Flats)
    return ScalePassage(
        chordContext = printedAs ?: chord.symbol,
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
    // The bridge, as New Real Book 3 page 47 prints it: four phrases of two bars.
    // B1 and B2 are in Eb major, B3 moves to Gb major, and B4 leads back to Eb.
    val Bb = PitchClass.parse("Bb")
    val Eb = PitchClass.parse("Eb")
    val Ab = PitchClass.parse("Ab")
    val Db = PitchClass.parse("Db")
    val Gb = PitchClass.parse("Gb")
    val sectionB = SongSection(
        id = "section-b",
        title = "B",
        scale = SavedScale(Eb, ScaleType.MAJOR, Flats),
        scaleRoadmap = listOf(
            passage(PitchClass.F, ChordType.MINOR_SEVENTH, ScaleType.DORIAN, "B1"),
            passage(Bb, ChordType.DOMINANT_SEVENTH, ScaleType.MIXOLYDIAN),
            passage(Eb, ChordType.MAJOR_SIXTH, ScaleType.MAJOR),
            passage(PitchClass.C, ChordType.MINOR_SEVENTH, ScaleType.NATURAL_MINOR),
            passage(PitchClass.F, ChordType.MINOR_SEVENTH, ScaleType.DORIAN, "B2"),
            passage(Bb, ChordType.DOMINANT_SEVENTH, ScaleType.MIXOLYDIAN),
            passage(Eb, ChordType.MAJOR_SIXTH, ScaleType.MAJOR),
            // The chart prints A9(#11) in parentheses: an optional chord. The app has no 9(#11) type.
            passage(
                PitchClass.A,
                ChordType.DOMINANT_SEVENTH_SHARP_ELEVENTH,
                ScaleType.LYDIAN_DOMINANT,
                printedAs = "(A9(#11))",
            ),
            passage(Ab, ChordType.MINOR_SEVENTH, ScaleType.DORIAN, "B3"),
            passage(Db, ChordType.DOMINANT_SEVENTH, ScaleType.MIXOLYDIAN),
            passage(Gb, ChordType.MAJOR_SEVENTH, ScaleType.MAJOR),
            passage(Gb, ChordType.MAJOR_SIXTH, ScaleType.MAJOR),
            // Bb/F: a Bb triad over an F bass. The app has no slash chords, so only the label shows the bass.
            passage(Bb, ChordType.MAJOR, ScaleType.MIXOLYDIAN, "B4", printedAs = "Bb/F"),
            passage(PitchClass.F, ChordType.DOMINANT_SEVENTH, ScaleType.MIXOLYDIAN),
            passage(Bb, ChordType.DOMINANT_SEVENTH_SUSPENDED_FOURTH, ScaleType.MIXOLYDIAN),
            passage(Bb, ChordType.DOMINANT_SEVENTH, ScaleType.MIXOLYDIAN),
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
