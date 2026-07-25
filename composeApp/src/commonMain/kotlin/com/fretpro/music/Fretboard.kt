package com.fretpro.music

data class FretPosition(
    val stringIndex: Int,
    val fret: Int,
    val note: PitchClass,
)

data class Fretboard(
    val tuningLowToHigh: List<PitchClass> = STANDARD_TUNING,
    val fretCount: Int = 18,
) {
    init {
        require(tuningLowToHigh.isNotEmpty()) { "A fretboard needs at least one string." }
        require(fretCount > 0) { "Fret count must be positive." }
    }

    val stringsHighToLow: List<List<FretPosition>> =
        tuningLowToHigh.asReversed().mapIndexed { visualStringIndex, openNote ->
            (0..fretCount).map { fret ->
                FretPosition(
                    stringIndex = visualStringIndex,
                    fret = fret,
                    note = openNote.transpose(fret),
                )
            }
        }

    companion object {
        val STANDARD_TUNING = listOf(
            PitchClass.E,
            PitchClass.A,
            PitchClass.D,
            PitchClass.G,
            PitchClass.B,
            PitchClass.E,
        )
    }
}
