package com.fretpro.project

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType
import com.fretpro.music.symbol

/**
 * A song section is an arrangement container, not a single saved harmony.
 *
 * Each section can hold one scale context and an ordered chord progression.
 * Persistence and sync deliberately live outside these immutable UI contracts.
 */
data class SongProject(
    val id: String,
    val title: String,
    val sections: List<SongSection> = emptyList(),
)

data class SongSection(
    val id: String,
    val title: String,
    val scale: SavedScale? = null,
    val chords: List<SavedChord> = emptyList(),
    val scaleRoadmap: List<ScalePassage> = emptyList(),
    val notes: String? = null,
) {
    val itemCount: Int
        get() = (if (scale == null) 0 else 1) + chords.size + scaleRoadmap.size
}

data class SavedScale(
    val root: PitchClass,
    val type: ScaleType,
    val accidentalStyle: AccidentalStyle = AccidentalStyle.SHARPS,
    /** The notes the user turned on or off on the board. Null means the full scale. */
    val notes: Set<PitchClass>? = null,
) {
    /** The name the board shows: "Eb Natural minor (Aeolian)" or "Custom · Eb F Gb Ab B Db". */
    val label: String
        get() = notes?.let { customNotesLabel(it, root, accidentalStyle) }
            ?: "${root.displayName(accidentalStyle)} ${type.displayName}"
}

/** "Custom · " and the notes in order from [root]. "No notes" for an empty set. */
fun customNotesLabel(notes: Set<PitchClass>, root: PitchClass, style: AccidentalStyle): String =
    if (notes.isEmpty()) {
        "No notes"
    } else {
        "Custom · " + notes.sortedBy { (it.semitone - root.semitone).mod(12) }
            .joinToString(" ") { it.displayName(style) }
    }

data class ScalePassage(
    val chordContext: String,
    val chord: SavedChord,
    val scale: SavedScale,
    val phrase: String? = null,
)

data class SavedChord(
    val root: PitchClass,
    val type: ChordType,
    val accidentalStyle: AccidentalStyle = AccidentalStyle.SHARPS,
    val voicingFretsLowToHigh: List<Int?>? = null,
) {
    init {
        require(voicingFretsLowToHigh == null || voicingFretsLowToHigh.size == 6) {
            "A saved standard-tuning voicing needs six string assignments."
        }
    }

    /** New Real Book style chord symbol, e.g. EbMA7, CMI7, Bb7sus. */
    val symbol: String
        get() = type.symbol(root, accidentalStyle)

    val fingering: String?
        get() = voicingFretsLowToHigh?.joinToString(" ") { it?.toString() ?: "x" }
}

fun SongProject.append(section: SongSection): SongProject =
    copy(sections = sections + section)

fun SongProject.updateSection(
    sectionId: String,
    transform: (SongSection) -> SongSection,
): SongProject = copy(
    sections = sections.map { section ->
        if (section.id == sectionId) transform(section) else section
    },
)

fun SongProject.removeSection(sectionId: String): SongProject =
    copy(sections = sections.filterNot { it.id == sectionId })

fun SongProject.moveSection(sectionId: String, offset: Int): SongProject {
    val from = sections.indexOfFirst { it.id == sectionId }
    if (from == -1) return this
    val to = (from + offset).coerceIn(sections.indices)
    if (from == to) return this

    val reordered = sections.toMutableList()
    val section = reordered.removeAt(from)
    reordered.add(to, section)
    return copy(sections = reordered)
}
