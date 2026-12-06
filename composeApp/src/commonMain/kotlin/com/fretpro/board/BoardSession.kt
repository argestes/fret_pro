package com.fretpro.board

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.ChordType
import com.fretpro.music.HarmonyKind
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleType
import com.fretpro.music.relatedChordType
import com.fretpro.music.relatedScaleType
import com.fretpro.project.SavedChord
import com.fretpro.project.SavedScale
import com.fretpro.project.SongProject
import com.fretpro.project.SongSection
import com.fretpro.project.TrainingRoadmap
import com.fretpro.project.append
import com.fretpro.project.moveSection
import com.fretpro.project.setPassageVoicing
import com.fretpro.project.removePassage
import com.fretpro.project.passageFor
import com.fretpro.project.addPassage
import com.fretpro.project.removeSection
import com.fretpro.project.updateSection

/**
 * What the neck shows now, and the song project position that put it there.
 *
 * Each change returns a new session. No change does I/O: the voicing preference is read
 * in [view], and the caller saves a chosen voicing.
 */
data class BoardSession(
    val root: PitchClass = PitchClass.parse("Eb"),
    val harmonyKind: HarmonyKind = HarmonyKind.SCALE,
    val scaleType: ScaleType = ScaleType.NATURAL_MINOR,
    val chordType: ChordType = ChordType.MINOR,
    val accidentalStyle: AccidentalStyle = AccidentalStyle.FLATS,
    /** Notes the user picked on the board. Null shows the scale as it is. */
    val editedNotes: Set<PitchClass>? = null,
    /** True when the board shows a found scale under the picked notes. */
    val previewingMatch: Boolean = false,
    /** The voicing to show for the current chord. Null means the saved preference, else the first voicing. */
    val voicingOverride: List<Int?>? = null,
    val project: SongProject? = null,
    /** The section that edits and "Add" go to. It can differ from the section of [activePassage]. */
    val activeSectionId: String? = null,
    /** The passage on the board and in the training navigator, or null. */
    val activePassage: PassageRef? = null,
) {
    /** The section that "Add" fills: the active one, or else the first. */
    val activeSection: SongSection?
        get() = project?.sections?.let { sections ->
            sections.firstOrNull { it.id == activeSectionId } ?: sections.firstOrNull()
        }

    // Board changes

    /** A new root clears the picked notes. */
    fun pickRoot(newRoot: PitchClass): BoardSession =
        copy(root = newRoot, editedNotes = null, previewingMatch = false, voicingOverride = null)

    fun pickHarmonyKind(kind: HarmonyKind): BoardSession =
        copy(harmonyKind = kind, voicingOverride = if (kind == HarmonyKind.CHORD) null else voicingOverride)

    /** A new scale type clears the picked notes and sets the related chord type. */
    fun pickScaleType(type: ScaleType): BoardSession = copy(
        scaleType = type,
        chordType = type.relatedChordType(),
        editedNotes = null,
        previewingMatch = false,
        voicingOverride = null,
    )

    /** A new chord type sets the related scale type, when there is one, and clears the picked notes. */
    fun pickChordType(type: ChordType): BoardSession = copy(
        chordType = type,
        scaleType = type.relatedScaleType() ?: scaleType,
        editedNotes = null,
        previewingMatch = false,
        voicingOverride = null,
    )

    /** A tap removes the note from the picked notes, or adds it. No other note changes. */
    fun toggleNote(note: PitchClass): BoardSession {
        val shown = Scale(root, scaleType).notes
        val current = editedNotes ?: shown
        val notes = if (note in current) current - note else current + note
        // A note outside the shown scale ends the preview: the scale no longer fits.
        return copy(editedNotes = notes, previewingMatch = previewingMatch && shown.containsAll(notes))
    }

    /** Shows a found scale under the picked notes. The picked notes stay. */
    fun showMatch(match: Scale): BoardSession = copy(
        root = match.root,
        scaleType = match.type,
        chordType = match.type.relatedChordType(),
        previewingMatch = true,
        voicingOverride = null,
    )

    /** Empties the board, so the user can pick notes from nothing. */
    fun clearNotes(): BoardSession = copy(editedNotes = emptySet(), previewingMatch = false)

    /**
     * Shows this voicing for the current chord. When a passage is on the board, the passage keeps it too.
     * The caller saves it as the device preference.
     */
    fun selectVoicing(fretsLowToHigh: List<Int?>): BoardSession {
        val passage = activePassage
        val song = if (passage == null) {
            project
        } else {
            project?.setPassageVoicing(passage.sectionId, passage.index, root, chordType, fretsLowToHigh)
        }
        return copy(voicingOverride = fretsLowToHigh, project = song)
    }

    fun loadScale(saved: SavedScale): BoardSession = copy(
        root = saved.root,
        harmonyKind = HarmonyKind.SCALE,
        scaleType = saved.type,
        chordType = saved.type.relatedChordType(),
        accidentalStyle = saved.accidentalStyle,
        editedNotes = saved.notes,
        previewingMatch = saved.notes != null,
        voicingOverride = null,
    )

    /** Shows the chord with its saved voicing. Without one, the board uses the preference. */
    fun loadChord(saved: SavedChord): BoardSession = copy(
        root = saved.root,
        harmonyKind = HarmonyKind.CHORD,
        chordType = saved.type,
        scaleType = saved.type.relatedScaleType() ?: scaleType,
        accidentalStyle = saved.accidentalStyle,
        editedNotes = null,
        previewingMatch = false,
        voicingOverride = saved.voicingFretsLowToHigh,
    )

    // Song navigation

    /** Opens a song. Its first section becomes active, and the board shows its first passage chord, if any. */
    fun loadSong(song: SongProject): BoardSession {
        val first = song.sections.firstOrNull()
        val opened = copy(project = song, activeSectionId = first?.id, activePassage = null)
        return first?.let { opened.selectPassage(it, 0, HarmonyKind.CHORD) } ?: opened
    }

    fun closeProject(): BoardSession = copy(project = null, activeSectionId = null, activePassage = null)

    /** Makes the section active. It shows the saved scale, else the first passage scale, else the last chord. */
    fun selectSection(section: SongSection): BoardSession {
        val selected = copy(
            activeSectionId = section.id,
            activePassage = if (section.scaleRoadmap.isEmpty()) null else PassageRef(section.id, 0),
        )
        return section.scale?.let(selected::loadScale)
            ?: section.scaleRoadmap.firstOrNull()?.scale?.let(selected::loadScale)
            ?: section.chords.lastOrNull()?.let(selected::loadChord)
            ?: selected
    }

    /** Makes the section the edit target. The board and the training navigator stay as they are. */
    fun focusSection(section: SongSection): BoardSession = copy(activeSectionId = section.id)

    /** Shows the scale or the chord of one passage. An index with no passage changes nothing. */
    fun selectPassage(section: SongSection, passageIndex: Int, kind: HarmonyKind): BoardSession {
        val passage = section.scaleRoadmap.getOrNull(passageIndex) ?: return this
        val selected = copy(activeSectionId = section.id, activePassage = PassageRef(section.id, passageIndex))
        return when (kind) {
            HarmonyKind.SCALE -> selected.loadScale(passage.scale)
            HarmonyKind.CHORD -> selected.loadChord(passage.chord)
        }
    }

    /** Shows one step of the training roadmap in the current mode. An index with no step changes nothing. */
    fun selectTrainingStep(index: Int): BoardSession {
        val step = TrainingRoadmap(project).steps.getOrNull(index) ?: return this
        return selectPassage(step.section, step.passageIndex, harmonyKind)
    }

    // Song editing

    /**
     * Saves what the board shows into the active section, else the first section.
     * [chosenVoicing] is the voicing the board shows, from [BoardView.selectedVoicing].
     */
    fun addCurrentHarmony(chosenVoicing: List<Int?>?): AddHarmonyResult {
        val song = project ?: return AddHarmonyResult.NeedsProject
        val target = activeSection ?: return AddHarmonyResult.NeedsSection
        return AddHarmonyResult.Added(saveCurrentHarmony(song, target.id, chosenVoicing))
    }

    /** Starts a new song with one section, and saves what the board shows into it. */
    fun startProject(
        songId: String,
        projectTitle: String,
        sectionTitle: String,
        chosenVoicing: List<Int?>?,
    ): BoardSession {
        val section = SongSection(id = "section-1", title = sectionTitle)
        val song = SongProject(id = songId, title = projectTitle, sections = listOf(section))
        return copy(project = song, activePassage = null).saveCurrentHarmony(song, section.id, chosenVoicing)
    }

    /** The title the add-section dialog suggests: Intro, Verse, Chorus, Bridge, then "Section N". */
    fun nextSectionTitle(): String = when (val position = (project?.sections?.size ?: 0) + 1) {
        1 -> "Intro"
        2 -> "Verse"
        3 -> "Chorus"
        4 -> "Bridge"
        else -> "Section $position"
    }

    /** Adds an empty section and makes it the edit target. The board stays as it is. */
    fun addSection(title: String): BoardSession {
        val song = project ?: return this
        val section = SongSection(id = nextSectionId(song), title = title)
        return copy(project = song.append(section), activeSectionId = section.id)
    }

    fun renameSection(sectionId: String, title: String): BoardSession =
        copy(project = project?.updateSection(sectionId) { it.copy(title = title) })

    /**
     * Removes the section. The passage on the board clears when it belonged to that section,
     * because a new section can get the same id. When the section was active, the first remaining
     * section becomes active.
     */
    fun deleteSection(sectionId: String): BoardSession {
        val updated = project?.removeSection(sectionId) ?: return this
        val removed = copy(
            project = updated,
            activePassage = activePassage?.takeIf { it.sectionId != sectionId },
        )
        if (activeSectionId != sectionId) return removed
        val replacement = updated.sections.firstOrNull()
            ?: return removed.copy(activeSectionId = null)
        return removed.selectSection(replacement)
    }

    fun moveSection(sectionId: String, offset: Int): BoardSession =
        copy(project = project?.moveSection(sectionId, offset))

    /** Adds a chord with its scale to the end of the section, and shows it on the board in the current mode. */
    fun addPassage(sectionId: String, chord: SavedChord, scaleType: ScaleType): BoardSession {
        val updated = project?.addPassage(sectionId, passageFor(chord, scaleType)) ?: return this
        val section = updated.sections.firstOrNull { it.id == sectionId } ?: return copy(project = updated)
        return copy(project = updated).selectPassage(section, section.scaleRoadmap.lastIndex, harmonyKind)
    }

    /** Removes a passage. The passage on the board keeps pointing at the same chord, or clears when it goes. */
    fun removePassage(sectionId: String, index: Int): BoardSession {
        val updated = project?.removePassage(sectionId, index) ?: return this
        val passage = activePassage
        val moved = when {
            passage == null || passage.sectionId != sectionId -> passage
            passage.index == index -> null
            passage.index > index -> passage.copy(index = passage.index - 1)
            else -> passage
        }
        return copy(project = updated, activePassage = moved)
    }

    private fun saveCurrentHarmony(song: SongProject, sectionId: String, chosenVoicing: List<Int?>?): BoardSession {
        val saved = song.updateSection(sectionId) { section ->
            when (harmonyKind) {
                HarmonyKind.SCALE -> section.copy(
                    scale = SavedScale(root, scaleType, accidentalStyle, notes = editedNotes),
                )
                // A chord goes into the section editor as a passage, with its usual scale.
                HarmonyKind.CHORD -> section.copy(
                    scaleRoadmap = section.scaleRoadmap + passageFor(
                        SavedChord(root, chordType, accidentalStyle, chosenVoicing),
                        chordType.relatedScaleType() ?: ScaleType.MAJOR,
                    ),
                )
            }
        }
        return copy(project = saved, activeSectionId = sectionId)
    }

    private fun nextSectionId(song: SongProject): String {
        var candidate = 1
        while (song.sections.any { it.id == "section-$candidate" }) candidate += 1
        return "section-$candidate"
    }
}

/** One passage of a song: the section that holds it and its index in that section's scale roadmap. */
data class PassageRef(val sectionId: String, val index: Int)

/** What happens when the user adds the board harmony to the song. */
sealed interface AddHarmonyResult {
    /** There is no song yet. The UI asks for one. */
    data object NeedsProject : AddHarmonyResult

    /** The song has no section yet. The UI asks for one. */
    data object NeedsSection : AddHarmonyResult

    data class Added(val session: BoardSession) : AddHarmonyResult
}
