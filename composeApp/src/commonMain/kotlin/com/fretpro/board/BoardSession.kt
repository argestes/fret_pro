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
    val activeSectionId: String? = null,
    val activePassageIndex: Int? = null,
) {
    val activeSection: SongSection?
        get() = project?.sections?.firstOrNull { it.id == activeSectionId }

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

    /** Shows this voicing for the current chord. The caller saves it as the preference. */
    fun selectVoicing(fretsLowToHigh: List<Int?>): BoardSession = copy(voicingOverride = fretsLowToHigh)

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

    /** Opens a song and shows the chord of the first passage of its first section, if it has one. */
    fun loadSong(song: SongProject): BoardSession {
        val opened = copy(project = song)
        val first = song.sections.firstOrNull() ?: return opened
        return opened.selectPassage(first, 0, HarmonyKind.CHORD)
    }

    fun closeProject(): BoardSession = copy(project = null, activeSectionId = null, activePassageIndex = null)

    /** Makes the section active. It shows the saved scale, else the first passage scale, else the last chord. */
    fun selectSection(section: SongSection): BoardSession {
        val selected = copy(
            activeSectionId = section.id,
            activePassageIndex = if (section.scaleRoadmap.isEmpty()) null else 0,
        )
        return section.scale?.let(selected::loadScale)
            ?: section.scaleRoadmap.firstOrNull()?.scale?.let(selected::loadScale)
            ?: section.chords.lastOrNull()?.let(selected::loadChord)
            ?: selected
    }

    /** Shows the scale or the chord of one passage. An index with no passage changes nothing. */
    fun selectPassage(section: SongSection, passageIndex: Int, kind: HarmonyKind): BoardSession {
        val passage = section.scaleRoadmap.getOrNull(passageIndex) ?: return this
        val selected = copy(activeSectionId = section.id, activePassageIndex = passageIndex)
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
        val targetId = activeSectionId ?: song.sections.firstOrNull()?.id
            ?: return AddHarmonyResult.NeedsSection
        return AddHarmonyResult.Added(saveCurrentHarmony(song, targetId, chosenVoicing))
    }

    /** Starts a new song with one section, and saves what the board shows into it. */
    fun startProject(projectTitle: String, sectionTitle: String, chosenVoicing: List<Int?>?): BoardSession {
        val section = SongSection(id = "section-1", title = sectionTitle)
        val song = SongProject(id = "local-project", title = projectTitle, sections = listOf(section))
        return copy(project = song).saveCurrentHarmony(song, section.id, chosenVoicing)
    }

    /** The title the add-section dialog suggests: Intro, Verse, Chorus, Bridge, then "Section N". */
    fun nextSectionTitle(): String = when (val position = (project?.sections?.size ?: 0) + 1) {
        1 -> "Intro"
        2 -> "Verse"
        3 -> "Chorus"
        4 -> "Bridge"
        else -> "Section $position"
    }

    fun addSection(title: String): BoardSession {
        val song = project ?: return this
        val section = SongSection(id = nextSectionId(song), title = title)
        return copy(project = song.append(section), activeSectionId = section.id, activePassageIndex = null)
    }

    fun renameSection(sectionId: String, title: String): BoardSession =
        copy(project = project?.updateSection(sectionId) { it.copy(title = title) })

    /** Removes the section. When it was active, the first remaining section becomes active. */
    fun deleteSection(sectionId: String): BoardSession {
        val updated = project?.removeSection(sectionId) ?: return this
        val removed = copy(project = updated)
        if (activeSectionId != sectionId) return removed
        val replacement = updated.sections.firstOrNull()
            ?: return removed.copy(activeSectionId = null)
        return removed.selectSection(replacement)
    }

    fun moveSection(sectionId: String, offset: Int): BoardSession =
        copy(project = project?.moveSection(sectionId, offset))

    private fun saveCurrentHarmony(song: SongProject, sectionId: String, chosenVoicing: List<Int?>?): BoardSession {
        val saved = song.updateSection(sectionId) { section ->
            when (harmonyKind) {
                HarmonyKind.SCALE -> section.copy(
                    scale = SavedScale(root, scaleType, accidentalStyle, notes = editedNotes),
                )
                HarmonyKind.CHORD -> section.copy(
                    chords = section.chords + SavedChord(root, chordType, accidentalStyle, chosenVoicing),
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

/** What happens when the user adds the board harmony to the song. */
sealed interface AddHarmonyResult {
    /** There is no song yet. The UI asks for one. */
    data object NeedsProject : AddHarmonyResult

    /** The song has no section yet. The UI asks for one. */
    data object NeedsSection : AddHarmonyResult

    data class Added(val session: BoardSession) : AddHarmonyResult
}
