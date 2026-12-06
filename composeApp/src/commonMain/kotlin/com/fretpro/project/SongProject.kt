package com.fretpro.project

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType
import com.fretpro.music.relatedScaleType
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

/**
 * Stores [fretsLowToHigh] as the voicing of one roadmap passage. Nothing changes when the
 * passage does not exist, or when its chord is not [root] and [type]: the board then shows
 * another chord, and its voicing does not belong to this passage.
 */
fun SongProject.setPassageVoicing(
    sectionId: String,
    passageIndex: Int,
    root: PitchClass,
    type: ChordType,
    fretsLowToHigh: List<Int?>,
): SongProject = updateSection(sectionId) { section ->
    val passage = section.scaleRoadmap.getOrNull(passageIndex)
    if (passage == null || passage.chord.root != root || passage.chord.type != type) {
        section
    } else {
        val roadmap = section.scaleRoadmap.toMutableList()
        roadmap[passageIndex] = passage.copy(chord = passage.chord.copy(voicingFretsLowToHigh = fretsLowToHigh))
        section.copy(scaleRoadmap = roadmap)
    }
}

/** A passage for [chord] with [scaleType] on the same root. The chord symbol is its label. */
fun passageFor(chord: SavedChord, scaleType: ScaleType): ScalePassage = ScalePassage(
    chordContext = chord.symbol,
    chord = chord,
    scale = SavedScale(chord.root, scaleType, chord.accidentalStyle),
)

/** Adds [passage] at the end of the section's roadmap. */
fun SongProject.addPassage(sectionId: String, passage: ScalePassage): SongProject =
    updateSection(sectionId) { it.copy(scaleRoadmap = it.scaleRoadmap + passage) }

/** Removes the passage at [passageIndex]. Nothing changes for an index that does not exist. */
fun SongProject.removePassage(sectionId: String, passageIndex: Int): SongProject =
    updateSection(sectionId) { section ->
        if (passageIndex !in section.scaleRoadmap.indices) {
            section
        } else {
            section.copy(scaleRoadmap = section.scaleRoadmap.filterIndexed { index, _ -> index != passageIndex })
        }
    }

/**
 * Moves the chords of an older song into the roadmap, so the section editor shows and edits them.
 * Each chord gets its related scale, or the major scale. The chords come before the existing passages.
 */
fun SongProject.chordsAsPassages(): SongProject = copy(
    sections = sections.map { section ->
        if (section.chords.isEmpty()) {
            section
        } else {
            section.copy(
                chords = emptyList(),
                scaleRoadmap = section.chords.map { passageFor(it, it.type.relatedScaleType() ?: ScaleType.MAJOR) } +
                    section.scaleRoadmap,
            )
        }
    },
)
