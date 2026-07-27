package com.fretpro.music

enum class HarmonyKind(val displayName: String) {
    SCALE("Scale"),
    CHORD("Chord"),
}

enum class ChordType(
    val displayName: String,
    /**
     * New Real Book / Brandt-Roemer chord-symbol suffix (root excluded).
     * Examples: "", "MI", "MA7", "7", "7sus", "7(#11)".
     */
    val symbolSuffix: String,
    val intervals: Set<Int>,
) {
    MAJOR("Major", "", setOf(0, 4, 7)),
    MINOR("Minor", "MI", setOf(0, 3, 7)),
    DIMINISHED("Diminished", "dim", setOf(0, 3, 6)),
    AUGMENTED("Augmented", "+", setOf(0, 4, 8)),
    SUSPENDED_SECOND("Suspended 2", "sus2", setOf(0, 2, 7)),
    SUSPENDED_FOURTH("Suspended 4", "sus", setOf(0, 5, 7)),
    MAJOR_SIXTH("Major 6", "6", setOf(0, 4, 7, 9)),
    DOMINANT_SEVENTH("Dominant 7", "7", setOf(0, 4, 7, 10)),
    DOMINANT_SEVENTH_SUSPENDED_FOURTH("Dominant 7 suspended 4", "7sus", setOf(0, 5, 7, 10)),
    DOMINANT_SEVENTH_SHARP_ELEVENTH("Dominant 7 sharp 11", "7(#11)", setOf(0, 4, 6, 7, 10)),
    MAJOR_SEVENTH("Major 7", "MA7", setOf(0, 4, 7, 11)),
    MINOR_SEVENTH("Minor 7", "MI7", setOf(0, 3, 7, 10));
}

fun ChordType.symbol(root: PitchClass, accidentalStyle: AccidentalStyle = AccidentalStyle.SHARPS): String =
    root.displayName(accidentalStyle) + symbolSuffix

fun ScaleType.relatedChordType(): ChordType =
    when (this) {
        ScaleType.MINOR_PENTATONIC,
        ScaleType.NATURAL_MINOR,
        ScaleType.DORIAN,
        -> ChordType.MINOR

        ScaleType.MAJOR_PENTATONIC,
        ScaleType.MAJOR,
        -> ChordType.MAJOR

        ScaleType.MIXOLYDIAN,
        ScaleType.LYDIAN_DOMINANT,
        ScaleType.ALTERED,
        -> ChordType.DOMINANT_SEVENTH
    }

fun ChordType.relatedScaleType(): ScaleType? =
    when (this) {
        ChordType.MINOR,
        ChordType.MINOR_SEVENTH,
        -> ScaleType.NATURAL_MINOR

        ChordType.MAJOR,
        ChordType.MAJOR_SIXTH,
        ChordType.MAJOR_SEVENTH,
        ChordType.SUSPENDED_SECOND,
        ChordType.SUSPENDED_FOURTH,
        -> ScaleType.MAJOR

        ChordType.DOMINANT_SEVENTH,
        ChordType.DOMINANT_SEVENTH_SUSPENDED_FOURTH,
        -> ScaleType.MIXOLYDIAN

        ChordType.DOMINANT_SEVENTH_SHARP_ELEVENTH,
        -> ScaleType.LYDIAN_DOMINANT

        ChordType.DIMINISHED,
        ChordType.AUGMENTED,
        -> null
    }

data class Chord(
    val root: PitchClass,
    val type: ChordType,
) {
    val notes: Set<PitchClass> =
        type.intervals.mapTo(linkedSetOf()) { root.transpose(it) }

    fun contains(note: PitchClass): Boolean = note in notes
}
