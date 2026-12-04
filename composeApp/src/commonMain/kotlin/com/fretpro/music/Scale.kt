package com.fretpro.music

enum class ScaleType(
    val displayName: String,
    val intervals: Set<Int>,
    val family: String,
) {
    MAJOR("Major (Ionian)", setOf(0, 2, 4, 5, 7, 9, 11), "Major modes"),
    DORIAN("Dorian", setOf(0, 2, 3, 5, 7, 9, 10), "Major modes"),
    PHRYGIAN("Phrygian", setOf(0, 1, 3, 5, 7, 8, 10), "Major modes"),
    LYDIAN("Lydian", setOf(0, 2, 4, 6, 7, 9, 11), "Major modes"),
    MIXOLYDIAN("Mixolydian", setOf(0, 2, 4, 5, 7, 9, 10), "Major modes"),
    NATURAL_MINOR("Natural minor (Aeolian)", setOf(0, 2, 3, 5, 7, 8, 10), "Major modes"),
    LOCRIAN("Locrian", setOf(0, 1, 3, 5, 6, 8, 10), "Major modes"),
    MELODIC_MINOR("Melodic minor", setOf(0, 2, 3, 5, 7, 9, 11), "Melodic minor modes"),
    DORIAN_FLAT_SECOND("Dorian b2", setOf(0, 1, 3, 5, 7, 9, 10), "Melodic minor modes"),
    LYDIAN_AUGMENTED("Lydian augmented", setOf(0, 2, 4, 6, 8, 9, 11), "Melodic minor modes"),
    LYDIAN_DOMINANT("Lydian dominant", setOf(0, 2, 4, 6, 7, 9, 10), "Melodic minor modes"),
    MIXOLYDIAN_FLAT_SIXTH("Mixolydian b6", setOf(0, 2, 4, 5, 7, 8, 10), "Melodic minor modes"),
    LOCRIAN_NATURAL_SECOND("Locrian natural 2", setOf(0, 2, 3, 5, 6, 8, 10), "Melodic minor modes"),
    ALTERED("Altered (Super Locrian)", setOf(0, 1, 3, 4, 6, 8, 10), "Melodic minor modes"),
    HARMONIC_MINOR("Harmonic minor", setOf(0, 2, 3, 5, 7, 8, 11), "Harmonic minor modes"),
    LOCRIAN_NATURAL_SIXTH("Locrian natural 6", setOf(0, 1, 3, 5, 6, 9, 10), "Harmonic minor modes"),
    IONIAN_AUGMENTED("Ionian augmented", setOf(0, 2, 4, 5, 8, 9, 11), "Harmonic minor modes"),
    DORIAN_SHARP_FOURTH("Dorian #4", setOf(0, 2, 3, 6, 7, 9, 10), "Harmonic minor modes"),
    PHRYGIAN_DOMINANT("Phrygian dominant", setOf(0, 1, 4, 5, 7, 8, 10), "Harmonic minor modes"),
    LYDIAN_SHARP_SECOND("Lydian #2", setOf(0, 3, 4, 6, 7, 9, 11), "Harmonic minor modes"),
    ULTRALOCRIAN("Ultralocrian", setOf(0, 1, 3, 4, 6, 8, 9), "Harmonic minor modes"),
    MINOR_PENTATONIC("Minor pentatonic", setOf(0, 3, 5, 7, 10), "Pentatonic scales"),
    MAJOR_PENTATONIC("Major pentatonic", setOf(0, 2, 4, 7, 9), "Pentatonic scales");
}

data class Scale(
    val root: PitchClass,
    val type: ScaleType,
) {
    val notes: Set<PitchClass> =
        type.intervals.mapTo(linkedSetOf()) { root.transpose(it) }

    fun contains(note: PitchClass): Boolean = note in notes
}

/** A scale that holds every note the user picked. [extraNotes] are the scale notes the user did not pick. */
data class ScaleMatch(
    val scale: Scale,
    val extraNotes: Set<PitchClass>,
) {
    val exact: Boolean get() = extraNotes.isEmpty()
}

/**
 * Every scale (root and type) that holds all of [picked], best match first:
 * fewer extra notes, then a root the user picked, then [preferredRoot], then the
 * order of [ScaleType] (major modes before melodic and harmonic minor modes).
 */
fun findScales(picked: Set<PitchClass>, preferredRoot: PitchClass? = null): List<ScaleMatch> {
    if (picked.isEmpty()) return emptyList()
    return PitchClass.entries.flatMap { root ->
        ScaleType.entries.map { type -> Scale(root, type) }
    }
        .filter { it.notes.containsAll(picked) }
        .map { ScaleMatch(it, it.notes - picked) }
        .sortedWith(
            compareBy<ScaleMatch> { it.extraNotes.size }
                .thenBy { if (it.scale.root in picked) 0 else 1 }
                .thenBy { if (it.scale.root == preferredRoot) 0 else 1 }
                .thenBy { it.scale.type.ordinal }
                .thenBy { it.scale.root.semitone },
        )
}
