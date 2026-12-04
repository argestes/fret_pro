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
import com.fretpro.project.SongProject
import com.fretpro.project.SongSection
import com.fretpro.project.append
import com.fretpro.project.blueMoonTestProject
import com.fretpro.project.moveSection
import com.fretpro.project.onTheSunnySideProject
import com.fretpro.project.removeSection
import com.fretpro.project.updateSection
import com.fretpro.training.loadTrainingVoicing
import com.fretpro.training.saveTrainingVoicing
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The board panel height below which the fretboard looks squashed. */
internal val MinBoardPanelHeight = 430.dp

internal val BuiltInSongIds = setOf("blue-moon-test", "on-the-sunny-side-of-the-street")

internal val DefaultRoot = PitchClass.parse("Eb")

internal data class TrainingRoadmapStep(
    val section: SongSection,
    val passageIndex: Int,
    val passage: ScalePassage,
)

@Composable
fun FretProApp() {
    var root by remember { mutableStateOf(DefaultRoot) }
    var harmonyKind by remember { mutableStateOf(HarmonyKind.SCALE) }
    var scaleType by remember { mutableStateOf(ScaleType.NATURAL_MINOR) }
    var chordType by remember { mutableStateOf(ChordType.MINOR) }
    var accidentalStyle by remember { mutableStateOf(AccidentalStyle.FLATS) }
    var showNoteNames by remember { mutableStateOf(true) }
    var project by remember { mutableStateOf<SongProject?>(null) }
    var activeSectionId by remember { mutableStateOf<String?>(null) }
    var showCreateProject by remember { mutableStateOf(false) }
    var showAddSection by remember { mutableStateOf(false) }
    var showScaleRoadmap by remember { mutableStateOf(false) }
    var showCloseProject by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var destination by remember { mutableStateOf(Destination.EXPLORE) }
    var printerAddress by remember { mutableStateOf(PrinterSettings.loadAddress()) }
    val appScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    // One print at a time: two jobs on the same socket mix their raster blocks.
    val printMutex = remember { Mutex() }
    var sectionToRename by remember { mutableStateOf<SongSection?>(null) }
    var activePassageIndex by remember { mutableStateOf<Int?>(null) }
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
        step.section.id == activeSectionId && step.passageIndex == activePassageIndex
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
        section.scale?.let(::loadScale)
            ?: section.scaleRoadmap.firstOrNull()?.scale?.let(::loadScale)
            ?: section.chords.lastOrNull()?.let(::loadChord)
    }

    fun selectRoadmapPassage(
        section: SongSection,
        passageIndex: Int,
        kind: HarmonyKind,
    ) {
        val passage = section.scaleRoadmap.getOrNull(passageIndex) ?: return
        activeSectionId = section.id
        activePassageIndex = passageIndex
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
                section.copy(
                    chords = section.chords + SavedChord(
                        root = root,
                        type = chordType,
                        accidentalStyle = accidentalStyle,
                        voicingFretsLowToHigh = selectedVoicing?.fretsLowToHigh,
                    ),
                )
            }
        }
        activeSectionId = sectionId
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

    fun selectTrainingVoicing(voicing: ChordVoicing) {
        selectedVoicingFrets = voicing.fretsLowToHigh
        saveTrainingVoicing(root, chordType, voicing.fretsLowToHigh)
    }

    fun addSection(title: String) {
        val existingProject = project ?: return
        val section = SongSection(
            id = nextSectionId(existingProject),
            title = title,
        )
        project = existingProject.append(section)
        activeSectionId = section.id
        activePassageIndex = null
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

    fun closeProject() {
        project = null
        activeSectionId = null
        activePassageIndex = null
        showScaleRoadmap = false
        showCloseProject = false
    }

    // Built-in songs reload from the start screen, so they close at once.
    // A song the user built is only in memory, so ask first.
    fun requestCloseProject() {
        val current = project ?: return
        if (current.id in BuiltInSongIds) closeProject() else showCloseProject = true
    }

    fun loadSong(testProject: SongProject) {
        project = testProject
        testProject.sections.firstOrNull()?.let { section ->
            selectRoadmapPassage(section, 0, HarmonyKind.CHORD)
        }
        showScaleRoadmap = true
        destination = Destination.SONG
    }

    FretProTheme {
        Scaffold(
            topBar = { FretProTopBar(onOpenSettings = { showSettings = true }) },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { scaffoldPadding ->
        Surface(Modifier.fillMaxSize().padding(scaffoldPadding)) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val isCompact = maxWidth < 900.dp
                val isPhone = maxWidth < 600.dp

                if (isCompact) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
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
                                activePassageIndex = activePassageIndex,
                                harmonyKind = harmonyKind,
                                onPassageSelected = ::selectRoadmapPassage,
                                onHide = { showScaleRoadmap = false },
                                compact = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            // A hidden roadmap leaves a thin bar here, so the user can show it again.
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (project?.sections?.any { it.scaleRoadmap.isNotEmpty() } == true) {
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
                        ProjectRail(
                            project = project,
                            activeSectionId = activeSectionId,
                            onCreateProject = { showCreateProject = true },
                            onLoadTestCase = { loadSong(blueMoonTestProject()) },
                            onLoadSunnySide = { loadSong(onTheSunnySideProject()) },
                            onShowScaleRoadmap = { showScaleRoadmap = true },
                            onSectionSelected = ::selectSection,
                            onScaleSelected = ::loadScale,
                            onChordSelected = ::loadChord,
                            onAddSection = { showAddSection = true },
                            onRenameSection = { sectionToRename = it },
                            onDeleteSection = ::deleteSection,
                            onMoveSection = ::moveSection,
                            onCloseProject = ::requestCloseProject,
                            compact = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                } else {
                    Row(Modifier.fillMaxSize()) {
                        FretProNavigationRail(
                            destination = destination,
                            onDestinationChange = { destination = it },
                            onOpenSettings = { showSettings = true },
                        )
                        Row(
                            modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 24.dp, vertical = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            // Song opens the song sections in a pane. Explore gives the board the full width.
                            if (destination == Destination.SONG) ProjectRail(
                                project = project,
                                activeSectionId = activeSectionId,
                                onCreateProject = { showCreateProject = true },
                                onLoadTestCase = { loadSong(blueMoonTestProject()) },
                                onLoadSunnySide = { loadSong(onTheSunnySideProject()) },
                                onShowScaleRoadmap = { showScaleRoadmap = true },
                                onSectionSelected = ::selectSection,
                                onScaleSelected = ::loadScale,
                                onChordSelected = ::loadChord,
                                onAddSection = { showAddSection = true },
                                onRenameSection = { sectionToRename = it },
                                onDeleteSection = ::deleteSection,
                                onMoveSection = ::moveSection,
                                onCloseProject = ::requestCloseProject,
                                modifier = Modifier.width(300.dp).fillMaxHeight(),
                            )
                            // The board fills the free height, but never goes below
                            // MinBoardPanelHeight. When the window is too short, the column scrolls.
                            BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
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
                                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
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
                                                activePassageIndex = activePassageIndex,
                                                harmonyKind = harmonyKind,
                                                onPassageSelected = ::selectRoadmapPassage,
                                                onHide = { showScaleRoadmap = false },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        } else {
                                            // A hidden roadmap leaves a thin bar here, so the user can show it again.
                                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                if (project?.sections?.any { it.scaleRoadmap.isNotEmpty() } == true) {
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
        if (showCloseProject) {
            AlertDialog(
                onDismissRequest = { showCloseProject = false },
                title = { Text("Close ${project?.title ?: "song"}?") },
                text = { Text("This song is not saved. Closing it removes its sections and chords.") },
                confirmButton = {
                    Button(onClick = ::closeProject) { Text("Close song") }
                },
                dismissButton = {
                    TextButton(onClick = { showCloseProject = false }) { Text("Keep it") }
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
                        id = "local-project",
                        title = projectTitle,
                        sections = listOf(section),
                    )
                    project = newProject
                    activeSectionId = section.id
                    saveCurrentHarmony(newProject, section.id)
                    showScaleRoadmap = false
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
