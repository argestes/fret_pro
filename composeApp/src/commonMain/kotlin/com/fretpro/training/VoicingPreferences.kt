package com.fretpro.training

import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass

/** The voicing the player chose for each chord, kept between visits. */
interface VoicingPreferences {
    /** The chosen frets for this chord, low string first, or null when there is no choice. */
    fun load(root: PitchClass, type: ChordType): List<Int?>?

    fun save(root: PitchClass, type: ChordType, fretsLowToHigh: List<Int?>)
}

/** Keeps the voicing choices in the platform store. */
object PlatformVoicingPreferences : VoicingPreferences {
    override fun load(root: PitchClass, type: ChordType): List<Int?>? = loadTrainingVoicing(root, type)

    override fun save(root: PitchClass, type: ChordType, fretsLowToHigh: List<Int?>) =
        saveTrainingVoicing(root, type, fretsLowToHigh)
}
