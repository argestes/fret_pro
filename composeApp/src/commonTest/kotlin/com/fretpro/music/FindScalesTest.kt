package com.fretpro.music

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FindScalesTest {
    private val c = PitchClass.C
    private val db = PitchClass.C_SHARP
    private val e = PitchClass.E
    private val f = PitchClass.F
    private val a = PitchClass.A
    private val b = PitchClass.B

    @Test
    fun everyMatchHoldsAllPickedNotes() {
        val picked = setOf(e, f, a, b, db)
        val matches = findScales(picked)
        assertTrue(matches.isNotEmpty())
        matches.forEach { assertTrue(it.scale.notes.containsAll(picked), it.toString()) }
    }

    @Test
    fun theNotesFromTheScreenshotFitDMelodicMinor() {
        val matches = findScales(setOf(e, f, a, b, db)).map { it.scale }
        assertTrue(Scale(PitchClass.D, ScaleType.MELODIC_MINOR) in matches)
        assertTrue(Scale(PitchClass.A, ScaleType.MIXOLYDIAN_FLAT_SIXTH) in matches)
    }

    @Test
    fun anExactMatchComesFirst() {
        val cMajor = Scale(c, ScaleType.MAJOR)
        val first = findScales(cMajor.notes, preferredRoot = c).first()
        assertTrue(first.exact)
        assertEquals(cMajor, first.scale)
    }

    @Test
    fun thePreferredRootWinsAmongEqualMatches() {
        val first = findScales(Scale(c, ScaleType.MAJOR).notes, preferredRoot = PitchClass.D).first()
        assertEquals(Scale(PitchClass.D, ScaleType.DORIAN), first.scale)
    }

    @Test
    fun fewerExtraNotesComeFirst() {
        val matches = findScales(setOf(c, e, PitchClass.G, a))
        val sizes = matches.map { it.extraNotes.size }
        assertEquals(sizes.sorted(), sizes)
        // C E G A fits C Major pentatonic with one extra note, D.
        assertEquals(1, matches.first().extraNotes.size)
    }

    @Test
    fun noNotesFindNoScales() {
        assertTrue(findScales(emptySet()).isEmpty())
    }
}
