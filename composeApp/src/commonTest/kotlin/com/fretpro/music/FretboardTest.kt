package com.fretpro.music

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FretboardTest {
    @Test
    fun standardTuningIsDisplayedHighToLow() {
        val board = Fretboard(fretCount = 18)

        assertEquals(6, board.stringsHighToLow.size)
        assertEquals(PitchClass.E, board.stringsHighToLow.first().first().note)
        assertEquals(PitchClass.E, board.stringsHighToLow.last().first().note)
        assertEquals(PitchClass.B, board.stringsHighToLow[1].first().note)
    }

    @Test
    fun everyStringIncludesOpenPositionAndLastFret() {
        val board = Fretboard(fretCount = 18)

        board.stringsHighToLow.forEach { string ->
            assertEquals(19, string.size)
            assertEquals(0, string.first().fret)
            assertEquals(18, string.last().fret)
        }
    }

    @Test
    fun eMinorPentatonicContainsExpectedNotesOnly() {
        val scale = Scale(PitchClass.E, ScaleType.MINOR_PENTATONIC)

        assertEquals(
            setOf(PitchClass.E, PitchClass.G, PitchClass.A, PitchClass.B, PitchClass.D),
            scale.notes,
        )
        assertTrue(PitchClass.F !in scale.notes)
        assertTrue(PitchClass.C !in scale.notes)
    }

    @Test
    fun chordQualitiesContainExpectedPitchClasses() {
        val cMajor = Chord(PitchClass.C, ChordType.MAJOR)
        val dMinorSeventh = Chord(PitchClass.D, ChordType.MINOR_SEVENTH)

        assertEquals(
            setOf(PitchClass.C, PitchClass.E, PitchClass.G),
            cMajor.notes,
        )
        assertEquals(
            setOf(PitchClass.D, PitchClass.F, PitchClass.A, PitchClass.C),
            dMinorSeventh.notes,
        )
    }

    @Test
    fun chordSymbolsFollowNewRealBookNotation() {
        assertEquals("C", ChordType.MAJOR.symbol(PitchClass.C))
        assertEquals("CMI", ChordType.MINOR.symbol(PitchClass.C))
        assertEquals("EbMA7", ChordType.MAJOR_SEVENTH.symbol(PitchClass.D_SHARP, AccidentalStyle.FLATS))
        assertEquals("CMI7", ChordType.MINOR_SEVENTH.symbol(PitchClass.C))
        assertEquals("Bb7", ChordType.DOMINANT_SEVENTH.symbol(PitchClass.A_SHARP, AccidentalStyle.FLATS))
        assertEquals("Bb7sus", ChordType.DOMINANT_SEVENTH_SUSPENDED_FOURTH.symbol(PitchClass.A_SHARP, AccidentalStyle.FLATS))
        assertEquals("A7(#11)", ChordType.DOMINANT_SEVENTH_SHARP_ELEVENTH.symbol(PitchClass.A))
    }

    @Test
    fun generatorIncludesFamiliarOpenChordVoicings() {
        val fretboard = Fretboard()
        val cMajor = ChordVoicingGenerator.generate(fretboard, Chord(PitchClass.C, ChordType.MAJOR))
        val eMajor = ChordVoicingGenerator.generate(fretboard, Chord(PitchClass.E, ChordType.MAJOR))

        assertTrue(cMajor.any { it.fretsLowToHigh == listOf(null, 3, 2, 0, 1, 0) })
        assertTrue(eMajor.any { it.fretsLowToHigh == listOf(0, 2, 2, 1, 0, 0) })
    }

    @Test
    fun generatorFindsPlayableShapesForEverySupportedChord() {
        val fretboard = Fretboard()

        PitchClass.entries.forEach { root ->
            ChordType.entries.forEach { type ->
                val chord = Chord(root, type)
                val voicings = ChordVoicingGenerator.generate(fretboard, chord)

                assertTrue(voicings.isNotEmpty(), "Expected a voicing for $root $type")
                voicings.forEach { voicing ->
                    val playedNotes = voicing.fretsLowToHigh.mapIndexedNotNullTo(linkedSetOf()) { index, fret ->
                        fret?.let { fretboard.tuningLowToHigh[index].transpose(it) }
                    }
                    assertTrue(playedNotes.containsAll(chord.notes))
                }
            }
        }
    }

    @Test
    fun scaleAndChordTypesShareTheirMajorOrMinorFamily() {
        assertEquals(ChordType.MINOR, ScaleType.NATURAL_MINOR.relatedChordType())
        assertEquals(ChordType.MINOR, ScaleType.MINOR_PENTATONIC.relatedChordType())
        assertEquals(ChordType.MINOR, ScaleType.DORIAN.relatedChordType())
        assertEquals(ChordType.MAJOR, ScaleType.MAJOR.relatedChordType())
        assertEquals(ChordType.MAJOR, ScaleType.MAJOR_PENTATONIC.relatedChordType())
        assertEquals(ChordType.DOMINANT_SEVENTH, ScaleType.MIXOLYDIAN.relatedChordType())
        assertEquals(ChordType.DOMINANT_SEVENTH, ScaleType.LYDIAN_DOMINANT.relatedChordType())

        assertEquals(ScaleType.NATURAL_MINOR, ChordType.MINOR.relatedScaleType())
        assertEquals(ScaleType.NATURAL_MINOR, ChordType.MINOR_SEVENTH.relatedScaleType())
        assertEquals(ScaleType.MAJOR, ChordType.MAJOR.relatedScaleType())
        assertEquals(ScaleType.MAJOR, ChordType.MAJOR_SIXTH.relatedScaleType())
        assertEquals(ScaleType.MAJOR, ChordType.MAJOR_SEVENTH.relatedScaleType())
        assertEquals(ScaleType.MIXOLYDIAN, ChordType.DOMINANT_SEVENTH.relatedScaleType())
        assertEquals(
            ScaleType.LYDIAN_DOMINANT,
            ChordType.DOMINANT_SEVENTH_SHARP_ELEVENTH.relatedScaleType(),
        )
        assertEquals(null, ChordType.DIMINISHED.relatedScaleType())
    }
}
