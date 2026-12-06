package com.fretpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.fretpro.music.AccidentalStyle
import com.fretpro.music.Chord
import com.fretpro.music.ChordType
import com.fretpro.music.ChordVoicing
import com.fretpro.music.ChordVoicingGenerator
import com.fretpro.music.Fretboard
import com.fretpro.music.HarmonyKind
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleType
import com.fretpro.music.findScales
import com.fretpro.music.VoicingPosition
import com.fretpro.music.relatedChordType
import com.fretpro.music.relatedScaleType
import com.fretpro.music.scaleMatches
import com.fretpro.music.withAccidentalSigns
import com.fretpro.print.NeckPrintJob
import com.fretpro.print.PrinterSettings
import com.fretpro.print.printNeck
import com.fretpro.project.SavedChord
import com.fretpro.project.SavedScale
import com.fretpro.project.customNotesLabel
import com.fretpro.project.ScalePassage
import com.fretpro.project.SavedSongEntry
import com.fretpro.project.SongProject
import com.fretpro.project.SongStore
import com.fretpro.project.chordsAsPassages
import com.fretpro.project.passageFor
import com.fretpro.project.removePassage
import com.fretpro.project.addPassage
import com.fretpro.project.SongSection
import com.fretpro.project.append
import com.fretpro.project.blueMoonTestProject
import com.fretpro.project.moveSection
import com.fretpro.project.onTheSunnySideProject
import com.fretpro.project.removeSection
import com.fretpro.project.setPassageVoicing
import com.fretpro.project.updateSection
import kotlin.random.Random
import com.fretpro.training.loadTrainingVoicing
import com.fretpro.training.saveTrainingVoicing
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The board panel height below which the fretboard looks squashed. */
internal val MinBoardPanelHeight = 430.dp


internal val DefaultRoot = PitchClass.parse("Eb")

internal data class TrainingRoadmapStep(
    val section: SongSection,
    val passageIndex: Int,
    val passage: ScalePassage,
)

/** The wait after a change before the open song saves. */
private const val AutosaveDelayMillis = 800L

@Composable
fun FretProApp() {
    var root by remember { mutableStateOf(DefaultRoot) }
    var harmonyKind by remember { mutableStateOf(HarmonyKind.SCALE) }
    var scaleType by remember { mutableStateOf(ScaleType.NATURAL_MINOR) }
    var chordType by remember { mutableStateOf(ChordType.MINOR) }
    var accidentalStyle by remember { mutableStateOf(AccidentalStyle.FLATS) }
    var showNoteNames by remember { mutableStateOf(true) }
    var project by remember { mutableStateOf<SongProject?>(null) }
    // The song as it was when it was last opened or saved. A difference means unsaved changes.
    var baselineProject by remember { mutableStateOf<SongProject?>(null) }
    var projectSavedLocally by remember { mutableStateOf(false) }
    var savedSongs by remember { mutableStateOf(SongStore.list()) }
    var savedSongToDelete by remember { mutableStateOf<SavedSongEntry?>(null) }
    var sectionForNewPassage by remember { mutableStateOf<SongSection?>(null) }
    var activeSectionId by remember { mutableStateOf<String?>(null) }
    var showCreateProject by remember { mutableStateOf(false) }
    var showAddSection by remember { mutableStateOf(false) }
    var showScaleRoadmap by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var destination by remember { mutableStateOf(Destination.EXPLORE) }
    var arrangementCollapsed by remember { mutableStateOf(false) }
    var printerAddress by remember { mutableStateOf(PrinterSettings.loadAddress()) }
    val appScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    // One print at a time: two jobs on the same socket mix their raster blocks.
    val printMutex = remember { Mutex() }
    var sectionToRename by remember { mutableStateOf<SongSection?>(null) }
    var activePassageIndex by remember { mutableStateOf<Int?>(null) }
    // The section of the passage on the board. The selected section can differ from it.
    var activePassageSectionId by remember { mutableStateOf<String?>(null) }
    var selectedVoicingFrets by remember { mutableStateOf<List<Int?>?>(null) }
    val fretboard = remember { Fretboard() }
    val scale = Scale(root, scaleType)
    // Notes the user picked on the board. Null shows the scale as it is.
    // A new root or scale type from the pickers sets it back to null.
    var editedNotes by remember { mutableStateOf<Set<PitchClass>?>(null) }
    // True when the board shows a found scale under the picked notes.
    var previewingMatch by remember { mutableStateOf(false) }
    val chord = Chord(root, chordType)
    val chordVoicings = remember(root, chordType) {
        ChordVoicingGenerator.generate(fretboard, chord)
    }
    val selectedVoicing = chordVoicings.firstOrNull { it.fretsLowToHigh == selectedVoicingFrets }
        ?: chordVoicings.firstOrNull()
    // Always keep the related scale on the board; a selected voicing draws on top of it.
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
    val scaleMatches = remember(pickedNotes, root) {
        pickedNotes?.takeIf { it.size >= MinNotesForScaleSearch }?.let { findScales(it, root) }.orEmpty()
    }
    val harmonyTypeName = if (harmonyKind == HarmonyKind.SCALE) scaleType.displayName else chordType.displayName
    val selectionLabel = pickedNotes
        ?.takeIf { !showingMatch }
        ?.let { customNotesLabel(it, root, accidentalStyle) }
        ?: "${root.displayName(accidentalStyle)} $harmonyTypeName"
    val activeSection = project?.sections?.firstOrNull { it.id == activeSectionId }
    val trainingRoadmap = project?.sections.orEmpty().flatMap { section ->
        section.scaleRoadmap.mapIndexed { index, passage ->
            TrainingRoadmapStep(section, index, passage)
        }
    }
    val activeTrainingStepIndex = trainingRoadmap.indexOfFirst { step ->
        step.section.id == activePassageSectionId && step.passageIndex == activePassageIndex
    }.takeIf { it >= 0 }
    val upcomingTrainingStep = activeTrainingStepIndex
        ?.takeIf { harmonyKind == HarmonyKind.CHORD && trainingRoadmap.size > 1 }
        ?.let { index -> trainingRoadmap[(index + 1) % trainingRoadmap.size] }
    val upcomingChord = upcomingTrainingStep?.passage?.chord
    val upcomingVoicing = remember(upcomingChord, fretboard) {
        upcomingChord?.let { saved ->
            val chordModel = Chord(saved.root, saved.type)
            val options = ChordVoicingGenerator.generate(fretboard, chordModel)
            val preferred = saved.voicingFretsLowToHigh
                ?: loadTrainingVoicing(saved.root, saved.type)
            options.firstOrNull { it.fretsLowToHigh == preferred } ?: options.firstOrNull()
        }
    }
    val upcomingPositions = upcomingVoicing?.positions
    val upcomingRoot = upcomingChord?.root
    val upcomingLabel = upcomingTrainingStep?.passage?.chordContext

    fun nextSectionId(existingProject: SongProject): String {
        var candidate = 1
        while (existingProject.sections.any { it.id == "section-$candidate" }) candidate += 1
        return "section-$candidate"
    }

    fun defaultSectionTitle(position: Int): String = when (position) {
        1 -> "Intro"
        2 -> "Verse"
        3 -> "Chorus"
        4 -> "Bridge"
        else -> "Section $position"
    }

    fun loadScale(savedScale: SavedScale) {
        root = savedScale.root
        harmonyKind = HarmonyKind.SCALE
        scaleType = savedScale.type
        chordType = savedScale.type.relatedChordType()
        accidentalStyle = savedScale.accidentalStyle
        editedNotes = savedScale.notes
        previewingMatch = savedScale.notes != null
    }

    fun loadChord(savedChord: SavedChord) {
        root = savedChord.root
        harmonyKind = HarmonyKind.CHORD
        chordType = savedChord.type
        savedChord.type.relatedScaleType()?.let { scaleType = it }
        accidentalStyle = savedChord.accidentalStyle
        editedNotes = null
        previewingMatch = false
        selectedVoicingFrets = savedChord.voicingFretsLowToHigh
            ?: loadTrainingVoicing(savedChord.root, savedChord.type)
    }

    fun updateRoot(newRoot: PitchClass) {
        root = newRoot
        editedNotes = null
        previewingMatch = false
        if (harmonyKind == HarmonyKind.CHORD) {
            selectedVoicingFrets = loadTrainingVoicing(newRoot, chordType)
        }
    }

    fun updateHarmonyKind(kind: HarmonyKind) {
        harmonyKind = kind
        if (kind == HarmonyKind.CHORD) {
            selectedVoicingFrets = loadTrainingVoicing(root, chordType)
        }
    }

    fun selectSection(section: SongSection) {
        activeSectionId = section.id
        activePassageIndex = if (section.scaleRoadmap.isEmpty()) null else 0
        activePassageSectionId = section.id
        section.scale?.let(::loadScale)
            ?: section.scaleRoadmap.firstOrNull()?.scale?.let(::loadScale)
            ?: section.chords.lastOrNull()?.let(::loadChord)
    }

    /** Marks a section as active for editing. The board and the training progression stay as they are. */
    fun focusSection(section: SongSection) {
        activeSectionId = section.id
    }

    fun selectRoadmapPassage(
        section: SongSection,
        passageIndex: Int,
        kind: HarmonyKind,
    ) {
        val passage = section.scaleRoadmap.getOrNull(passageIndex) ?: return
        activeSectionId = section.id
        activePassageIndex = passageIndex
        activePassageSectionId = section.id
        when (kind) {
            HarmonyKind.SCALE -> loadScale(passage.scale)
            HarmonyKind.CHORD -> loadChord(passage.chord)
        }
    }

    fun saveCurrentHarmony(existingProject: SongProject, sectionId: String) {
        project = existingProject.updateSection(sectionId) { section ->
            if (harmonyKind == HarmonyKind.SCALE) {
                section.copy(
                    scale = SavedScale(
                        root = root,
                        type = scaleType,
                        accidentalStyle = accidentalStyle,
                        notes = editedNotes,
                    ),
                )
            } else {
                // A chord goes into the section editor as a passage, with its usual scale.
                val chord = SavedChord(
                    root = root,
                    type = chordType,
                    accidentalStyle = accidentalStyle,
                    voicingFretsLowToHigh = selectedVoicing?.fretsLowToHigh,
                )
                section.copy(
                    scaleRoadmap = section.scaleRoadmap + passageFor(chord, chordType.relatedScaleType() ?: ScaleType.MAJOR),
                )
            }
        }
        activeSectionId = sectionId
    }

    /** Adds a chord from the dialog to the end of the section, and shows it on the board. */
    fun addPassage(sectionId: String, chord: SavedChord, scale: ScaleType) {
        val updated = project?.addPassage(sectionId, passageFor(chord, scale)) ?: return
        project = updated
        updated.sections.firstOrNull { it.id == sectionId }?.let { section ->
            selectRoadmapPassage(section, section.scaleRoadmap.lastIndex, harmonyKind)
        }
    }

    /** Removes a passage. The active passage keeps pointing at the same chord, or clears when it goes. */
    fun removePassage(section: SongSection, index: Int) {
        project = project?.removePassage(section.id, index)
        if (activePassageSectionId == section.id) {
            val active = activePassageIndex ?: return
            activePassageIndex = when {
                active == index -> null
                active > index -> active - 1
                else -> active
            }
        }
    }

    fun addCurrentHarmony() {
        val existingProject = project
        if (existingProject == null) {
            showCreateProject = true
            return
        }
        val targetId = activeSectionId ?: existingProject.sections.firstOrNull()?.id
        if (targetId == null) {
            showAddSection = true
            return
        }
        saveCurrentHarmony(existingProject, targetId)
    }

    fun updateScaleType(type: ScaleType) {
        scaleType = type
        editedNotes = null
        previewingMatch = false
        chordType = type.relatedChordType()
    }

    fun updateChordType(type: ChordType) {
        chordType = type
        type.relatedScaleType()?.let { scaleType = it }
        editedNotes = null
        previewingMatch = false
        selectedVoicingFrets = loadTrainingVoicing(root, type)
    }

    /** A tap removes the note from the picked notes, or adds it. No other note changes. */
    fun toggleNote(note: PitchClass) {
        // Read the state now, not the values from the last composition: a tap handler
        // can outlive that composition and hold an old note set.
        val current = editedNotes ?: Scale(root, scaleType).notes
        val notes = if (note in current) current - note else current + note
        editedNotes = notes
        // A note outside the shown scale ends the preview: the scale no longer fits.
        if (!Scale(root, scaleType).notes.containsAll(notes)) previewingMatch = false
    }

    /** Shows a found scale under the picked notes. The picked notes stay. */
    fun showMatch(match: Scale) {
        root = match.root
        scaleType = match.type
        chordType = match.type.relatedChordType()
        previewingMatch = true
    }

    /** Empties the board, so the user can pick notes from nothing. */
    fun clearNotes() {
        editedNotes = emptySet()
        previewingMatch = false
    }

    // The choice is the default for this chord type on this device. When a song passage is
    // on the board, the passage also keeps the choice, and a song save stores it.
    fun selectTrainingVoicing(voicing: ChordVoicing) {
        selectedVoicingFrets = voicing.fretsLowToHigh
        saveTrainingVoicing(root, chordType, voicing.fretsLowToHigh)
        val sectionId = activePassageSectionId
        val passageIndex = activePassageIndex
        if (sectionId != null && passageIndex != null) {
            project = project?.setPassageVoicing(sectionId, passageIndex, root, chordType, voicing.fretsLowToHigh)
        }
    }

    fun addSection(title: String) {
        val existingProject = project ?: return
        val section = SongSection(
            id = nextSectionId(existingProject),
            title = title,
        )
        project = existingProject.append(section)
        activeSectionId = section.id
    }

    fun renameSection(sectionId: String, title: String) {
        project = project?.updateSection(sectionId) { it.copy(title = title) }
    }

    fun deleteSection(sectionId: String) {
        val updated = project?.removeSection(sectionId) ?: return
        project = updated
        if (activeSectionId == sectionId) {
            val replacement = updated.sections.firstOrNull()
            activeSectionId = replacement?.id
            replacement?.let(::selectSection)
        }
    }

    fun moveSection(sectionId: String, offset: Int) {
        project = project?.moveSection(sectionId, offset)
    }

    // Printing runs in the background. The dialog is already closed, and a snackbar shows the result.
    fun startPrint(job: NeckPrintJob) {
        val address = printerAddress
        appScope.launch {
            val progress = launch {
                snackbarHostState.showSnackbar(
                    withAccidentalSigns("Printing ${job.title}…"),
                    duration = SnackbarDuration.Indefinite,
                )
            }
            val result = printMutex.withLock { printNeck(job, address) }
            progress.cancel()
            if (result.isSuccess) {
                snackbarHostState.showSnackbar(withAccidentalSigns("Printed ${job.title}"))
            } else {
                val reason = result.exceptionOrNull()?.message?.let { ": $it" } ?: ""
                val choice = snackbarHostState.showSnackbar(
                    "Cannot print at $address$reason",
                    actionLabel = "Settings",
                    duration = SnackbarDuration.Long,
                )
                if (choice == SnackbarResult.ActionPerformed) showSettings = true
            }
        }
    }

    // Songs save on their own, like documents. An example becomes a saved song at its first change.
    val hasUnsavedChanges = project != null && project != baselineProject
    val saveStatus = when {
        saveFailed -> "Cannot save on this device"
        hasUnsavedChanges -> "Saving…"
        projectSavedLocally -> "Saved on this device"
        else -> "Example · a change saves it as your song"
    }

    /** Saves the open song now. A failure shows a snackbar. */
    fun saveProject(): Boolean {
        val current = project ?: return false
        val saved = SongStore.save(current)
        saveFailed = !saved
        if (saved) {
            baselineProject = current
            projectSavedLocally = true
            savedSongs = SongStore.list()
        } else {
            appScope.launch {
                snackbarHostState.showSnackbar(withAccidentalSigns("Cannot save ${current.title}"))
            }
        }
        return saved
    }

    // Each change starts a short wait. A new change in that time starts the wait again,
    // so a quick series of changes gives one save.
    LaunchedEffect(project) {
        if (project != null && project != baselineProject) {
            delay(AutosaveDelayMillis)
            saveProject()
        }
    }

    // When the window closes during the wait, save at once.
    val latestProject by rememberUpdatedState(project)
    val latestBaseline by rememberUpdatedState(baselineProject)
    DisposableEffect(Unit) {
        onDispose {
            latestProject?.takeIf { it != latestBaseline }?.let(SongStore::save)
        }
    }

    fun deleteSavedSong(entry: SavedSongEntry) {
        SongStore.delete(entry.id)
        savedSongs = SongStore.list()
        if (project?.id == entry.id) projectSavedLocally = false
        savedSongToDelete = null
    }

    fun closeProject() {
        project = null
        baselineProject = null
        projectSavedLocally = false
        activeSectionId = null
        activePassageIndex = null
        activePassageSectionId = null
        showScaleRoadmap = false
        saveFailed = false
    }

    // Back to the song list. A change that is still in the wait saves first.
    // When the save fails, the song stays open, so no change is lost.
    fun requestCloseProject() {
        if (project == null) return
        if (!hasUnsavedChanges || saveProject()) closeProject()
    }

    fun loadSong(testProject: SongProject, savedLocally: Boolean = false) {
        project = testProject
        baselineProject = testProject
        projectSavedLocally = savedLocally
        saveFailed = false
        testProject.sections.firstOrNull()?.let { section ->
            selectRoadmapPassage(section, 0, HarmonyKind.CHORD)
        }
        showScaleRoadmap = true
        destination = Destination.SONG
        arrangementCollapsed = false
    }

    fun newSongId(): String = "song-" + Random.nextLong().toULong().toString(36)

    fun openSavedSong(id: String) {
        val song = SongStore.load(id)
        if (song != null) {
            // An older save keeps chords outside the roadmap. Move them in, so the editor shows them.
            // The moved version differs from the file, so the autosave writes it back.
            loadSong(song.chordsAsPassages(), savedLocally = true)
            baselineProject = song
        } else {
            savedSongs = SongStore.list()
            appScope.launch { snackbarHostState.showSnackbar("Cannot open this song") }
        }
    }

    FretProTheme {
        Scaffold(
            topBar = { FretProTopBar(onOpenSettings = { showSettings = true }) },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { scaffoldPadding ->
        Surface(Modifier.fillMaxSize().padding(scaffoldPadding)) {
            val collapseOnScroll = rememberCollapseOnScroll(arrangementCollapsed) { arrangementCollapsed = it }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val isCompact = maxWidth < 900.dp
                val isPhone = maxWidth < 600.dp

                if (isCompact) {
                    val horizontalPadding = if (isPhone) 14.dp else 24.dp
                    Column(Modifier.fillMaxSize()) {
                    ArrangementBar(
                        project = project,
                        activeSectionId = activeSectionId,
                        collapsed = arrangementCollapsed,
                        onCollapsedChange = { arrangementCollapsed = it },
                        onCreateProject = { showCreateProject = true },
                        onLoadTestCase = { loadSong(blueMoonTestProject().copy(id = newSongId())) },
                        onLoadSunnySide = { loadSong(onTheSunnySideProject().copy(id = newSongId())) },
                        savedSongs = savedSongs,
                        onOpenSavedSong = ::openSavedSong,
                        onDeleteSavedSong = { savedSongToDelete = it },
                        saveStatus = saveStatus,
                        onShowScaleRoadmap = { showScaleRoadmap = true },
                        onSectionSelected = ::focusSection,
                        onAddSection = { showAddSection = true },
                        onRenameSection = { sectionToRename = it },
                        onDeleteSection = ::deleteSection,
                        onMoveSection = ::moveSection,
                        onCloseProject = ::requestCloseProject,
                        compact = true,
                        modifier = Modifier.fillMaxWidth().padding(
                            start = horizontalPadding,
                            end = horizontalPadding,
                            top = if (isPhone) 14.dp else 20.dp,
                        ),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(collapseOnScroll)
                            .verticalScroll(rememberScrollState())
                            .padding(
                                horizontal = if (isPhone) 14.dp else 24.dp,
                                vertical = if (isPhone) 14.dp else 20.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (isPhone) 12.dp else 16.dp),
                    ) {
                        if (showScaleRoadmap && project != null) {
                            ScaleRoadmapPanel(
                                project = requireNotNull(project),
                                activeSectionId = activeSectionId,
                                activePassageIndex = activePassageIndex.takeIf { activePassageSectionId == activeSectionId },
                                harmonyKind = harmonyKind,
                                onPassageSelected = ::selectRoadmapPassage,
                                onRenameSection = { sectionToRename = it },
                                onAddPassage = { sectionForNewPassage = it },
                                onRemovePassage = ::removePassage,
                                onHide = { showScaleRoadmap = false },
                                compact = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            // A hidden roadmap leaves a thin bar here, so the user can show it again.
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (project != null) {
                                    HiddenRoadmapBar(
                                        title = requireNotNull(project).title,
                                        onShow = { showScaleRoadmap = true },
                                    )
                                }
                                ControlBar(
                                    root = root,
                                    harmonyKind = harmonyKind,
                                    scaleType = scaleType,
                                    chordType = chordType,
                                    accidentalStyle = accidentalStyle,
                                    showNoteNames = showNoteNames,
                                    onRootChange = ::updateRoot,
                                    onHarmonyKindChange = ::updateHarmonyKind,
                                    onScaleTypeChange = ::updateScaleType,
                                    onChordTypeChange = ::updateChordType,
                                    onShowNoteNamesChange = { showNoteNames = it },
                                    compact = true,
                                )
                            }
                        }
                        FretboardPanel(
                            fretboard = fretboard,
                            root = root,
                            highlightedNotes = highlightedNotes,
                            highlightedPositions = highlightedPositions,
                            upcomingRoot = upcomingRoot,
                            upcomingPositions = upcomingPositions,
                            upcomingLabel = upcomingLabel,
                            selectionLabel = selectionLabel,
                            harmonyKind = harmonyKind,
                            chordVoicings = chordVoicings,
                            selectedVoicing = selectedVoicing,
                            onVoicingSelected = ::selectTrainingVoicing,
                            onNoteClick = ::toggleNote.takeIf { harmonyKind == HarmonyKind.SCALE },
                            scaleFinder = pickedNotes?.let { ScaleFinderState(it, scaleMatches, scale.takeIf { showingMatch }) },
                            onMatchSelected = ::showMatch,
                            onClearNotes = ::clearNotes.takeIf { harmonyKind == HarmonyKind.SCALE },
                            showNoteNames = showNoteNames,
                            accidentalStyle = accidentalStyle,
                            targetSectionTitle = activeSection?.title,
                            onAddToProject = ::addCurrentHarmony,
                            printerAddress = printerAddress,
                            onPrint = ::startPrint,
                            compact = true,
                            phone = isPhone,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (
                            harmonyKind == HarmonyKind.CHORD &&
                            activeTrainingStepIndex != null &&
                            activeTrainingStepIndex in trainingRoadmap.indices
                        ) {
                            RoadmapTrainingNavigator(
                                steps = trainingRoadmap,
                                activeIndex = activeTrainingStepIndex,
                                onSelected = { index ->
                                    trainingRoadmap.getOrNull(index)?.let { step ->
                                        selectRoadmapPassage(step.section, step.passageIndex, harmonyKind)
                                    }
                                },
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                    }
                } else {
                    Row(Modifier.fillMaxSize()) {
                        FretProNavigationRail(
                            destination = destination,
                            onDestinationChange = { destination = it },
                            onOpenSettings = { showSettings = true },
                        )
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 24.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // With no song open, the Song tab lists the songs, like a document list.
                            if (destination == Destination.SONG && project == null) {
                                SongLibrary(
                                    savedSongs = savedSongs,
                                    examples = remember { listOf(blueMoonTestProject(), onTheSunnySideProject()) },
                                    onNewSong = { showCreateProject = true },
                                    onOpenExample = { loadSong(it.copy(id = newSongId())) },
                                    onOpenSavedSong = ::openSavedSong,
                                    onDeleteSavedSong = { savedSongToDelete = it },
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                )
                            } else {
                            // Song puts the arrangement on top of the main column. It collapses to a strip on scroll.
                            if (destination == Destination.SONG) ArrangementBar(
                                project = project,
                                activeSectionId = activeSectionId,
                                collapsed = arrangementCollapsed,
                                onCollapsedChange = { arrangementCollapsed = it },
                                onCreateProject = { showCreateProject = true },
                                onLoadTestCase = { loadSong(blueMoonTestProject().copy(id = newSongId())) },
                                onLoadSunnySide = { loadSong(onTheSunnySideProject().copy(id = newSongId())) },
                                savedSongs = savedSongs,
                                onOpenSavedSong = ::openSavedSong,
                                onDeleteSavedSong = { savedSongToDelete = it },
                                saveStatus = saveStatus,
                                onShowScaleRoadmap = { showScaleRoadmap = true },
                                onSectionSelected = ::focusSection,
                                onAddSection = { showAddSection = true },
                                onRenameSection = { sectionToRename = it },
                                onDeleteSection = ::deleteSection,
                                onMoveSection = ::moveSection,
                                onCloseProject = ::requestCloseProject,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            // The board fills the free height, but never goes below
                            // MinBoardPanelHeight. When the window is too short, the column scrolls.
                            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                                val density = LocalDensity.current
                                val columnHeight = maxHeight
                                var topPanelHeight by remember { mutableStateOf(0.dp) }
                                var navigatorHeight by remember { mutableStateOf(0.dp) }
                                val showNavigator = harmonyKind == HarmonyKind.CHORD &&
                                    activeTrainingStepIndex != null &&
                                    activeTrainingStepIndex in trainingRoadmap.indices
                                val gaps = if (showNavigator) 32.dp else 16.dp
                                val boardPanelHeight = maxOf(
                                    MinBoardPanelHeight,
                                    columnHeight - topPanelHeight - (if (showNavigator) navigatorHeight else 0.dp) - gaps,
                                )
                                Column(
                                    modifier = Modifier.fillMaxSize().nestedScroll(collapseOnScroll).verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth().onSizeChanged {
                                            topPanelHeight = with(density) { it.height.toDp() }
                                        },
                                    ) {
                                        if (showScaleRoadmap && project != null) {
                                            ScaleRoadmapPanel(
                                                project = requireNotNull(project),
                                                activeSectionId = activeSectionId,
                                                activePassageIndex = activePassageIndex.takeIf { activePassageSectionId == activeSectionId },
                                                harmonyKind = harmonyKind,
                                                onPassageSelected = ::selectRoadmapPassage,
                                                onRenameSection = { sectionToRename = it },
                                                onAddPassage = { sectionForNewPassage = it },
                                                onRemovePassage = ::removePassage,
                                                onHide = { showScaleRoadmap = false },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        } else {
                                            // A hidden roadmap leaves a thin bar here, so the user can show it again.
                                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                if (project != null) {
                                                    HiddenRoadmapBar(
                                                        title = requireNotNull(project).title,
                                                        onShow = { showScaleRoadmap = true },
                                                    )
                                                }
                                                ControlBar(
                                                    root = root,
                                                    harmonyKind = harmonyKind,
                                                    scaleType = scaleType,
                                                    chordType = chordType,
                                                    accidentalStyle = accidentalStyle,
                                                    showNoteNames = showNoteNames,
                                                    onRootChange = ::updateRoot,
                                                    onHarmonyKindChange = ::updateHarmonyKind,
                                                    onScaleTypeChange = ::updateScaleType,
                                                    onChordTypeChange = ::updateChordType,
                                                    onShowNoteNamesChange = { showNoteNames = it },
                                                )
                                            }
                                        }
                                    }
                                    FretboardPanel(
                                        fretboard = fretboard,
                                        root = root,
                                        highlightedNotes = highlightedNotes,
                                        highlightedPositions = highlightedPositions,
                                        upcomingRoot = upcomingRoot,
                                        upcomingPositions = upcomingPositions,
                                        upcomingLabel = upcomingLabel,
                                        selectionLabel = selectionLabel,
                                        harmonyKind = harmonyKind,
                                        chordVoicings = chordVoicings,
                                        selectedVoicing = selectedVoicing,
                                        onVoicingSelected = ::selectTrainingVoicing,
                                        onNoteClick = ::toggleNote.takeIf { harmonyKind == HarmonyKind.SCALE },
                                        scaleFinder = pickedNotes?.let { ScaleFinderState(it, scaleMatches, scale.takeIf { showingMatch }) },
                                        onMatchSelected = ::showMatch,
                                        onClearNotes = ::clearNotes.takeIf { harmonyKind == HarmonyKind.SCALE },
                                        showNoteNames = showNoteNames,
                                        accidentalStyle = accidentalStyle,
                                        targetSectionTitle = activeSection?.title,
                                        onAddToProject = ::addCurrentHarmony,
                                        printerAddress = printerAddress,
                                        onPrint = ::startPrint,
                                        modifier = Modifier.fillMaxWidth().height(boardPanelHeight),
                                    )
                                    if (showNavigator) {
                                        Box(
                                            Modifier.fillMaxWidth().onSizeChanged {
                                                navigatorHeight = with(density) { it.height.toDp() }
                                            },
                                        ) {
                                            RoadmapTrainingNavigator(
                                                steps = trainingRoadmap,
                                                activeIndex = activeTrainingStepIndex,
                                                onSelected = { index ->
                                                    trainingRoadmap.getOrNull(index)?.let { step ->
                                                        selectRoadmapPassage(step.section, step.passageIndex, harmonyKind)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            }
        }
        }

        if (showSettings) {
            SettingsDialog(
                printerAddress = printerAddress,
                onSave = { address ->
                    printerAddress = address.trim()
                    PrinterSettings.saveAddress(address)
                    showSettings = false
                },
                onDismiss = { showSettings = false },
            )
        }
        sectionForNewPassage?.let { section ->
            AddPassageDialog(
                sectionTitle = section.title,
                initialRoot = root,
                initialChordType = chordType,
                accidentalStyle = accidentalStyle,
                onDismiss = { sectionForNewPassage = null },
                onAdd = { chord, scale ->
                    addPassage(section.id, chord, scale)
                    sectionForNewPassage = null
                },
            )
        }
        savedSongToDelete?.let { entry ->
            AlertDialog(
                onDismissRequest = { savedSongToDelete = null },
                title = { Text("Delete ${entry.title}?") },
                text = { Text("This removes the song from this device. You cannot undo this.") },
                confirmButton = {
                    Button(onClick = { deleteSavedSong(entry) }) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { savedSongToDelete = null }) { Text("Keep it") }
                },
            )
        }
        if (showCreateProject) {
            CreateProjectDialog(
                selectionLabel = selectionLabel,
                onDismiss = { showCreateProject = false },
                onCreate = { projectTitle, sectionTitle ->
                    val section = SongSection(id = "section-1", title = sectionTitle)
                    val newProject = SongProject(
                        id = newSongId(),
                        title = projectTitle,
                        sections = listOf(section),
                    )
                    project = newProject
                    // A new song has no saved version yet, so the autosave saves it at once.
                    baselineProject = null
                    projectSavedLocally = false
                    saveFailed = false
                    activeSectionId = section.id
                    saveCurrentHarmony(newProject, section.id)
                    showScaleRoadmap = true
                    showCreateProject = false
                },
            )
        }

        if (showAddSection) {
            SectionNameDialog(
                title = "Add song section",
                initialValue = defaultSectionTitle((project?.sections?.size ?: 0) + 1),
                confirmLabel = "Add section",
                onDismiss = { showAddSection = false },
                onConfirm = { title ->
                    addSection(title)
                    showAddSection = false
                },
            )
        }

        sectionToRename?.let { section ->
            SectionNameDialog(
                title = "Rename section",
                initialValue = section.title,
                confirmLabel = "Save name",
                onDismiss = { sectionToRename = null },
                onConfirm = { title ->
                    renameSection(section.id, title)
                    sectionToRename = null
                },
            )
        }
    }
}
