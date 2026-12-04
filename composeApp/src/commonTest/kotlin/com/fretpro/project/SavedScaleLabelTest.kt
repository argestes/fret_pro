package com.fretpro.project

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleType
import kotlin.test.Test
import kotlin.test.assertEquals

class SavedScaleLabelTest {
    @Test
    fun aFullScaleShowsItsName() {
        val saved = SavedScale(PitchClass.D_SHARP, ScaleType.NATURAL_MINOR, AccidentalStyle.FLATS)
        assertEquals("Eb Natural minor (Aeolian)", saved.label)
    }

    @Test
    fun editedNotesShowAsCustomInOrderFromTheRoot() {
        val notes = Scale(PitchClass.D_SHARP, ScaleType.NATURAL_MINOR).notes - PitchClass.A_SHARP
        val saved = SavedScale(PitchClass.D_SHARP, ScaleType.NATURAL_MINOR, AccidentalStyle.FLATS, notes)
        assertEquals("Custom · Eb F Gb Ab B Db", saved.label)
    }

    @Test
    fun noNotesShowsNoNotes() {
        assertEquals("No notes", SavedScale(PitchClass.C, ScaleType.MAJOR, notes = emptySet()).label)
    }
}
