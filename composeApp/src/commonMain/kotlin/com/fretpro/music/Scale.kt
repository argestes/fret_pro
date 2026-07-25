package com.fretpro.music

enum class ScaleType(
    val displayName: String,
    val intervals: Set<Int>,
) {
    MINOR_PENTATONIC("Minor pentatonic", setOf(0, 3, 5, 7, 10)),
    MAJOR_PENTATONIC("Major pentatonic", setOf(0, 2, 4, 7, 9)),
    NATURAL_MINOR("Natural minor", setOf(0, 2, 3, 5, 7, 8, 10)),
    MAJOR("Major", setOf(0, 2, 4, 5, 7, 9, 11));
}

data class Scale(
    val root: PitchClass,
    val type: ScaleType,
) {
    val notes: Set<PitchClass> =
        type.intervals.mapTo(linkedSetOf()) { root.transpose(it) }

    fun contains(note: PitchClass): Boolean = note in notes
}
