package com.fretpro.board

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.Chord
import com.fretpro.music.ChordVoicing
import com.fretpro.music.ChordVoicingGenerator
import com.fretpro.music.Fretboard
import com.fretpro.music.HarmonyKind
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleMatch
import com.fretpro.music.VoicingPosition
import com.fretpro.music.findScales
import com.fretpro.project.SongSection
import com.fretpro.project.TrainingRoadmap
import com.fretpro.project.customNotesLabel
import com.fretpro.training.VoicingPreferences

/** Fewer notes fit too many scales to be useful. */
const val MinNotesForScaleSearch = 3

/** The next chord of the training roadmap, drawn faintly on the board. */
data class UpcomingOverlay(
    val root: PitchClass,
    val positions: Set<VoicingPosition>?,
    val label: String,
)

/** Everything the board screens show for one [BoardSession]. */
data class BoardView(
    val scale: Scale,
    val chord: Chord,
    val harmonyKind: HarmonyKind,
    val accidentalStyle: AccidentalStyle,
    val chordVoicings: List<ChordVoicing>,
    /** The voicing the board shows for [chord], or null when the chord has no voicing. */
    val selectedVoicing: ChordVoicing?,
    /** The picked notes in scale mode, or null when the board shows the scale as it is. */
    val pickedNotes: Set<PitchClass>?,
    /** True when the board shows a found scale under the picked notes. */
    val showingMatch: Boolean,
    val scaleMatches: List<ScaleMatch>,
    val highlightedNotes: Set<PitchClass>,
    /** The marked positions, or null to mark every highlighted note. */
    val highlightedPositions: Set<VoicingPosition>?,
    val selectionLabel: String,
    val activeSection: SongSection?,
    val trainingRoadmap: TrainingRoadmap,
    /** The active roadmap step in chord mode, or null. The navigator shows only for a step. */
    val trainingStepIndex: Int?,
    val upcoming: UpcomingOverlay?,
)

/** Works out what the board shows. It reads the voicing preference, and it does not write. */
fun BoardSession.view(fretboard: Fretboard, prefs: VoicingPreferences): BoardView {
    val scale = Scale(root, scaleType)
    val chord = Chord(root, chordType)
    val chordVoicings = ChordVoicingGenerator.generate(fretboard, chord)
    val selectedVoicing = chordVoicings.pick(voicingOverride ?: prefs.load(root, chordType))

    val pickedNotes = editedNotes.takeIf { harmonyKind == HarmonyKind.SCALE }
    val showingMatch = pickedNotes != null && previewingMatch && scale.notes.containsAll(pickedNotes)
    val highlightedNotes = if (pickedNotes != null && !showingMatch) pickedNotes else scale.notes
    // A found scale shows the picked notes as markers and its other notes as small rings.
    val pickedPositions = pickedNotes?.takeIf { showingMatch }?.let { notes ->
        fretboard.stringsHighToLow.flatMapIndexed { stringIndex, positions ->
            positions.filter { it.note in notes }.map { VoicingPosition(stringIndex, it.fret) }
        }.toSet()
    }
    val highlightedPositions = selectedVoicing?.positions.takeIf { harmonyKind == HarmonyKind.CHORD }
        ?: pickedPositions
    val scaleMatches = pickedNotes?.takeIf { it.size >= MinNotesForScaleSearch }
        ?.let { findScales(it, root) }
        .orEmpty()
    val harmonyTypeName = if (harmonyKind == HarmonyKind.SCALE) scaleType.displayName else chordType.displayName
    val selectionLabel = pickedNotes
        ?.takeIf { !showingMatch }
        ?.let { customNotesLabel(it, root, accidentalStyle) }
        ?: "${root.displayName(accidentalStyle)} $harmonyTypeName"

    val roadmap = TrainingRoadmap(project)
    // The navigator and the upcoming voicing show only in chord mode.
    val trainingStepIndex = roadmap.indexOf(activeSectionId, activePassageIndex)
        .takeIf { harmonyKind == HarmonyKind.CHORD }
    val upcoming = trainingStepIndex?.let(roadmap::upcomingAfter)?.passage?.let { passage ->
        val saved = passage.chord
        val options = ChordVoicingGenerator.generate(fretboard, Chord(saved.root, saved.type))
        val voicing = options.pick(saved.voicingFretsLowToHigh ?: prefs.load(saved.root, saved.type))
        UpcomingOverlay(saved.root, voicing?.positions, passage.chordContext)
    }

    return BoardView(
        scale = scale,
        chord = chord,
        harmonyKind = harmonyKind,
        accidentalStyle = accidentalStyle,
        chordVoicings = chordVoicings,
        selectedVoicing = selectedVoicing,
        pickedNotes = pickedNotes,
        showingMatch = showingMatch,
        scaleMatches = scaleMatches,
        highlightedNotes = highlightedNotes,
        highlightedPositions = highlightedPositions,
        selectionLabel = selectionLabel,
        activeSection = activeSection,
        trainingRoadmap = roadmap,
        trainingStepIndex = trainingStepIndex,
        upcoming = upcoming,
    )
}

/** The voicing with these frets, else the first voicing. */
private fun List<ChordVoicing>.pick(fretsLowToHigh: List<Int?>?): ChordVoicing? =
    firstOrNull { it.fretsLowToHigh == fretsLowToHigh } ?: firstOrNull()
