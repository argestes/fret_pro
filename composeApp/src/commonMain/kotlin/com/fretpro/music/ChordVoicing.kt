package com.fretpro.music

data class VoicingPosition(
    val stringIndexHighToLow: Int,
    val fret: Int,
)

data class ChordVoicing(
    val fretsLowToHigh: List<Int?>,
) {
    init {
        require(fretsLowToHigh.size == Fretboard.STANDARD_TUNING.size) {
            "A standard-tuning voicing needs six string assignments."
        }
        require(fretsLowToHigh.any { it != null }) {
            "A chord voicing needs at least one played string."
        }
    }

    val fingering: String
        get() = fretsLowToHigh.joinToString(" ") { it?.toString() ?: "x" }

    val positionLabel: String
        get() {
            val playedFrets = fretsLowToHigh.filterNotNull()
            val lowestFretted = playedFrets.filter { it > 0 }.minOrNull() ?: 0
            return if (0 in playedFrets && playedFrets.maxOrNull()!! <= 4) {
                "Open"
            } else {
                "${lowestFretted}${ordinalSuffix(lowestFretted)} position"
            }
        }

    val focusFret: Int
        get() {
            val played = fretsLowToHigh.filterNotNull()
            return if (0 in played) 0 else played.filter { it > 0 }.minOrNull() ?: 0
        }

    val positions: Set<VoicingPosition>
        get() = fretsLowToHigh
            .asReversed()
            .mapIndexedNotNullTo(linkedSetOf()) { stringIndex, fret ->
                fret?.let { VoicingPosition(stringIndex, it) }
            }
}

object ChordVoicingGenerator {
    fun generate(
        fretboard: Fretboard,
        chord: Chord,
        maxResults: Int = 8,
    ): List<ChordVoicing> {
        require(maxResults > 0) { "At least one voicing must be requested." }

        val candidates = linkedSetOf<List<Int?>>()
        val highestStart = minOf(15, fretboard.fretCount)

        for (windowStart in 0..highestStart) {
            val windowEnd = if (windowStart == 0) {
                minOf(4, fretboard.fretCount)
            } else {
                minOf(windowStart + 3, fretboard.fretCount)
            }
            val fretRange = windowStart..windowEnd
            val optionsByString = fretboard.tuningLowToHigh.map { openNote ->
                buildList<Int?> {
                    add(null)
                    fretRange.forEach { fret ->
                        if (chord.contains(openNote.transpose(fret))) {
                            add(fret)
                        }
                    }
                }
            }

            collectCandidates(
                optionsByString = optionsByString,
                stringIndex = 0,
                current = mutableListOf(),
                chord = chord,
                tuningLowToHigh = fretboard.tuningLowToHigh,
                destination = candidates,
            )
        }

        val sorted = candidates
            .map(::ChordVoicing)
            .sortedWith(
                compareBy<ChordVoicing> { ergonomicScore(it, chord) }
                    .thenBy { it.fingering },
            )

        val selected = mutableListOf<ChordVoicing>()
        sorted.forEach { candidate ->
            val anchor = positionAnchor(candidate)
            val isFarEnoughAway = selected.none { existing ->
                val existingAnchor = positionAnchor(existing)
                anchor == 0 && existingAnchor == 0 ||
                    anchor > 0 && existingAnchor > 0 && kotlin.math.abs(anchor - existingAnchor) < 2
            }
            if (isFarEnoughAway) {
                selected += candidate
            }
            if (selected.size == maxResults) {
                return selected
            }
        }

        sorted.forEach { candidate ->
            if (candidate !in selected) {
                selected += candidate
            }
            if (selected.size == maxResults) {
                return selected
            }
        }
        return selected
    }

    private fun collectCandidates(
        optionsByString: List<List<Int?>>,
        stringIndex: Int,
        current: MutableList<Int?>,
        chord: Chord,
        tuningLowToHigh: List<PitchClass>,
        destination: MutableSet<List<Int?>>,
    ) {
        if (stringIndex == optionsByString.size) {
            if (isPlayable(current, chord, tuningLowToHigh)) {
                destination += current.toList()
            }
            return
        }

        optionsByString[stringIndex].forEach { fret ->
            current += fret
            collectCandidates(
                optionsByString = optionsByString,
                stringIndex = stringIndex + 1,
                current = current,
                chord = chord,
                tuningLowToHigh = tuningLowToHigh,
                destination = destination,
            )
            current.removeAt(current.lastIndex)
        }
    }

    private fun isPlayable(
        fretsLowToHigh: List<Int?>,
        chord: Chord,
        tuningLowToHigh: List<PitchClass>,
    ): Boolean {
        val playedIndices = fretsLowToHigh.indices.filter { fretsLowToHigh[it] != null }
        if (playedIndices.size < chord.notes.size || playedIndices.size < 3) {
            return false
        }

        val firstPlayed = playedIndices.first()
        val lastPlayed = playedIndices.last()
        if ((firstPlayed..lastPlayed).any { fretsLowToHigh[it] == null }) {
            return false
        }

        val playedNotes = playedIndices.mapTo(linkedSetOf()) { index ->
            tuningLowToHigh[index].transpose(requireNotNull(fretsLowToHigh[index]))
        }
        if (!playedNotes.containsAll(chord.notes)) {
            return false
        }

        val bassFret = requireNotNull(fretsLowToHigh[firstPlayed])
        if (tuningLowToHigh[firstPlayed].transpose(bassFret) != chord.root) {
            return false
        }

        val fretted = fretsLowToHigh.filterNotNull().filter { it > 0 }
        if (fretted.isNotEmpty() && requireNotNull(fretted.maxOrNull()) - requireNotNull(fretted.minOrNull()) > 4) {
            return false
        }

        val estimatedFingers = if (fretted.isEmpty()) {
            0
        } else {
            val lowestFret = requireNotNull(fretted.minOrNull())
            fretted.size - (fretted.count { it == lowestFret } - 1)
        }
        return estimatedFingers <= 4
    }

    private fun ergonomicScore(voicing: ChordVoicing, chord: Chord): Int {
        val played = voicing.fretsLowToHigh.filterNotNull()
        val fretted = played.filter { it > 0 }
        val mutedCount = voicing.fretsLowToHigh.count { it == null }
        val openCount = played.count { it == 0 }
        val span = if (fretted.isEmpty()) 0 else requireNotNull(fretted.maxOrNull()) - requireNotNull(fretted.minOrNull())
        val anchor = positionAnchor(voicing)
        val rootCount = voicing.fretsLowToHigh.mapIndexedNotNull { index, fret ->
            fret?.let { Fretboard.STANDARD_TUNING[index].transpose(it) }
        }.count { it == chord.root }

        return anchor * 5 +
            mutedCount * 10 +
            span * 4 -
            played.size * 3 -
            openCount * 3 -
            rootCount
    }

    private fun positionAnchor(voicing: ChordVoicing): Int {
        return voicing.focusFret
    }
}

private fun ordinalSuffix(value: Int): String =
    if (value.mod(100) in 11..13) {
        "th"
    } else {
        when (value.mod(10)) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
    }

