package com.fretpro.music

enum class AccidentalStyle {
    SHARPS,
    FLATS,
}

enum class PitchClass(val semitone: Int, val displayName: String) {
    C(0, "C"),
    C_SHARP(1, "C♯"),
    D(2, "D"),
    D_SHARP(3, "D♯"),
    E(4, "E"),
    F(5, "F"),
    F_SHARP(6, "F♯"),
    G(7, "G"),
    G_SHARP(8, "G♯"),
    A(9, "A"),
    A_SHARP(10, "A♯"),
    B(11, "B");

    fun transpose(semitones: Int): PitchClass =
        entries.first { it.semitone == (this.semitone + semitones).mod(12) }

    fun displayName(style: AccidentalStyle): String =
        if (style == AccidentalStyle.SHARPS) {
            displayName
        } else {
            when (this) {
                C_SHARP -> "Db"
                D_SHARP -> "Eb"
                F_SHARP -> "Gb"
                G_SHARP -> "Ab"
                A_SHARP -> "Bb"
                else -> displayName
            }
        }

    companion object {
        fun parse(value: String): PitchClass {
            val normalized = value.trim()
                .replace("♯", "#")
                .replace("♭", "b")
            require(normalized.isNotEmpty()) { "A note name cannot be empty." }

            val natural = when (normalized.first().uppercaseChar()) {
                'C' -> 0
                'D' -> 2
                'E' -> 4
                'F' -> 5
                'G' -> 7
                'A' -> 9
                'B' -> 11
                else -> throw IllegalArgumentException("Invalid note name: $value")
            }
            val accidental = when (normalized.drop(1)) {
                "" -> 0
                "#" -> 1
                "b" -> -1
                else -> throw IllegalArgumentException("Invalid accidental: $value")
            }
            return entries.first { it.semitone == (natural + accidental).mod(12) }
        }
    }
}
