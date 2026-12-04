package com.fretpro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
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
import com.fretpro.music.ScaleMatch
import com.fretpro.music.findScales
import com.fretpro.music.VoicingPosition
import com.fretpro.music.relatedChordType
import com.fretpro.music.relatedScaleType
import com.fretpro.music.scaleMatches
import com.fretpro.music.withAccidentalSigns
import com.fretpro.print.NeckPrintJob
import com.fretpro.print.PrinterSettings
import com.fretpro.print.canPrintNeck
import com.fretpro.print.neckPrinterAddress
import com.fretpro.print.printNeck
import com.fretpro.print.renderNeckPreview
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val DefaultRoot = PitchClass.parse("Eb")

private data class TrainingRoadmapStep(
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
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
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
                                modifier = Modifier.width(270.dp).fillMaxHeight(),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FretProTopBar(onOpenSettings: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Text("Fret Pro", fontWeight = FontWeight.SemiBold) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = Cream,
        ),
        actions = {
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.semantics { contentDescription = "More options" },
                ) {
                    OverflowGlyph(color = Cream, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Settings") },
                        onClick = {
                            menuOpen = false
                            onOpenSettings()
                        },
                    )
                }
            }
        },
    )
}

/** Three vertical dots, the Material overflow icon. */
@Composable
private fun OverflowGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val radius = size.minDimension * 0.1f
        listOf(0.2f, 0.5f, 0.8f).forEach { y ->
            drawCircle(color, radius, Offset(size.width / 2, size.height * y))
        }
    }
}

@Composable
private fun SettingsDialog(
    printerAddress: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var address by remember { mutableStateOf(printerAddress) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column {
                Text("THERMAL PRINTER", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                if (canPrintNeck) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Printer address") },
                        placeholder = { Text(neckPrinterAddress) },
                        supportingText = { Text("host:port of an 80 mm ESC/POS printer. The port is usually 9100.") },
                        singleLine = true,
                    )
                } else {
                    Text("Printing works in the desktop app only.", color = Muted, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(address) },
                enabled = !canPrintNeck || address.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

/** The board panel height below which the fretboard looks squashed. */
private val MinBoardPanelHeight = 430.dp

/** The scale finder row takes the caption line. It is a little taller than the caption text. */
private val ScaleFinderRowHeight = 26.dp

private val BuiltInSongIds = setOf("blue-moon-test", "on-the-sunny-side-of-the-street")

@Composable
private fun ProjectRail(
    project: SongProject?,
    activeSectionId: String?,
    onCreateProject: () -> Unit,
    onLoadTestCase: () -> Unit,
    onLoadSunnySide: () -> Unit,
    onShowScaleRoadmap: () -> Unit,
    onSectionSelected: (SongSection) -> Unit,
    onScaleSelected: (SavedScale) -> Unit,
    onChordSelected: (SavedChord) -> Unit,
    onAddSection: () -> Unit,
    onRenameSection: (SongSection) -> Unit,
    onDeleteSection: (String) -> Unit,
    onMoveSection: (String, Int) -> Unit,
    onCloseProject: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = Panel,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(if (compact) 16.dp else 18.dp)) {
            Text("ARRANGEMENT", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            if (project == null) {
                Text("Build your song", color = Cream, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Create named sections, then collect scale context and chord progressions inside them.",
                    color = Muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(18.dp))
                OutlinedButton(
                    onClick = onCreateProject,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Start a song")
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onLoadTestCase,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LimeDark,
                        contentColor = Lime,
                    ),
                ) {
                    Text("Load Blue Moon test case")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onLoadSunnySide,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("On the Sunny Side of the Street")
                }
                Spacer(if (compact) Modifier.height(20.dp) else Modifier.weight(1f))
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(project.title, color = Cream, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${project.sections.size} ${if (project.sections.size == 1) "section" else "sections"}",
                            color = Muted,
                            fontSize = 12.sp,
                        )
                    }
                    TextButton(onClick = onCloseProject) {
                        Text("Close", color = Muted, fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onAddSection) {
                        Text("+ Section", fontSize = 11.sp)
                    }
                }
                if (project.sections.any { it.scaleRoadmap.isNotEmpty() }) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onShowScaleRoadmap,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LimeDark,
                            contentColor = Lime,
                        ),
                    ) {
                        Text("Show scale roadmap")
                    }
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = if (compact) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                    },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    project.sections.forEachIndexed { index, section ->
                        SectionCard(
                            number = index + 1,
                            section = section,
                            selected = section.id == activeSectionId,
                            onClick = { onSectionSelected(section) },
                            onScaleSelected = { savedScale ->
                                onSectionSelected(section)
                                onScaleSelected(savedScale)
                            },
                            onChordSelected = { savedChord ->
                                onSectionSelected(section)
                                onChordSelected(savedChord)
                            },
                            onRename = { onRenameSection(section) },
                            onDelete = { onDeleteSection(section.id) },
                            onMoveUp = { onMoveSection(section.id, -1) },
                            onMoveDown = { onMoveSection(section.id, 1) },
                            canMoveUp = index > 0,
                            canMoveDown = index < project.sections.lastIndex,
                        )
                    }
                }
                if (compact) {
                    Spacer(Modifier.height(20.dp))
                }
            }
            Text("Changes stay local for now", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SectionCard(
    number: Int,
    section: SongSection,
    selected: Boolean,
    onClick: () -> Unit,
    onScaleSelected: (SavedScale) -> Unit,
    onChordSelected: (SavedChord) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        color = if (selected) LimeDark else PanelRaised,
        shape = RoundedCornerShape(12.dp),
        border = if (selected) {
            androidx.compose.foundation.BorderStroke(1.dp, Lime)
        } else {
            null
        },
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Lime else Panel),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        number.toString(),
                        color = if (selected) Ink else Muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    section.title,
                    modifier = Modifier.weight(1f),
                    color = Cream,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (section.scaleRoadmap.isNotEmpty()) {
                        "${section.scaleRoadmap.size} scales"
                    } else {
                        "${section.itemCount} ${if (section.itemCount == 1) "item" else "items"}"
                    },
                    color = Muted,
                    fontSize = 10.sp,
                )
            }

            Spacer(Modifier.height(10.dp))
            section.scale?.let { savedScale ->
                HarmonyChip(
                    label = "Scale · ${savedScale.label}",
                    highlighted = selected,
                    onClick = { onScaleSelected(savedScale) },
                )
            } ?: Text(
                if (section.scaleRoadmap.isNotEmpty()) {
                    "Scale map · ${section.scaleRoadmap.size} choices"
                } else {
                    "No scale context"
                },
                color = if (section.scaleRoadmap.isNotEmpty() && selected) Lime else Steel,
                fontSize = 11.sp,
            )

            Spacer(Modifier.height(8.dp))
            if (section.scaleRoadmap.isNotEmpty()) {
                Text(
                    "Chord-to-scale passages",
                    color = if (selected) Lime else Muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            } else if (section.chords.isEmpty()) {
                Text("Add chords to build a progression", color = Steel, fontSize = 11.sp)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    section.chords.forEach { savedChord ->
                        HarmonyChip(
                            label = savedChord.symbol,
                            highlighted = false,
                            onClick = { onChordSelected(savedChord) },
                        )
                    }
                }
            }

            if (selected) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RailAction("Up", enabled = canMoveUp, onClick = onMoveUp)
                    RailAction("Down", enabled = canMoveDown, onClick = onMoveDown)
                    Spacer(Modifier.weight(1f))
                    RailAction("Rename", onClick = onRename)
                    RailAction("Delete", destructive = true, onClick = onDelete)
                }
            }
        }
    }
}

@Composable
private fun HarmonyChip(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
        color = if (highlighted) LimeDark else Panel,
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (highlighted) Lime else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            color = if (highlighted) Lime else Cream,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun RailAction(
    label: String,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    Text(
        label,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 4.dp),
        color = when {
            !enabled -> Steel.copy(alpha = 0.35f)
            destructive -> Cream.copy(alpha = 0.72f)
            else -> Muted
        },
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun HiddenRoadmapBar(
    title: String,
    onShow: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Panel,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            Text("Scale roadmap hidden", color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = onShow) { Text("Show", color = Lime) }
        }
    }
}

@Composable
private fun ScaleRoadmapPanel(
    project: SongProject,
    activeSectionId: String?,
    activePassageIndex: Int?,
    harmonyKind: HarmonyKind,
    onPassageSelected: (SongSection, Int, HarmonyKind) -> Unit,
    onHide: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val sections = project.sections.filter { it.scaleRoadmap.isNotEmpty() }
    val activeSection = sections.firstOrNull { it.id == activeSectionId } ?: sections.firstOrNull()

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Panel,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(if (compact) 16.dp else 22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        project.title,
                        color = Cream,
                        fontSize = if (compact) 22.sp else 26.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Scales + chord voicings · melody omitted",
                        color = Muted,
                        fontSize = 13.sp,
                    )
                }
                OutlinedButton(onClick = onHide) {
                    Text("Hide")
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sections.forEach { section ->
                    val selected = section.id == activeSection?.id
                    Button(
                        onClick = { onPassageSelected(section, 0, harmonyKind) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) Lime else PanelRaised,
                            contentColor = if (selected) Ink else Cream,
                        ),
                    ) {
                        Text(
                            "${section.title}  ·  ${section.scaleRoadmap.size} changes",
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "SHOW ON FRETBOARD",
                color = Muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HarmonyKind.entries.forEach { kind ->
                    val selected = kind == harmonyKind
                    Button(
                        onClick = {
                            activeSection?.let { section ->
                                val index = (activePassageIndex ?: 0)
                                    .coerceIn(section.scaleRoadmap.indices)
                                onPassageSelected(section, index, kind)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) Lime else PanelRaised,
                            contentColor = if (selected) Ink else Cream,
                        ),
                    ) {
                        Text(
                            if (kind == HarmonyKind.SCALE) "Playable scales" else "Chord voicings",
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                activeSection?.let {
                    if (harmonyKind == HarmonyKind.SCALE) {
                        "SECTION ${it.title}  ·  CHORD CONTEXT > PLAYABLE SCALE"
                    } else {
                        "SECTION ${it.title}  ·  SELECT A CHORD SHAPE"
                    }
                } ?: "NO SCALE ROADMAP",
                color = Muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                activeSection?.let { section ->
                    section.scaleRoadmap.forEachIndexed { index, passage ->
                        ScalePassageCard(
                            passage = passage,
                            harmonyKind = harmonyKind,
                            selected = index == activePassageIndex,
                            onClick = { onPassageSelected(section, index, harmonyKind) },
                            modifier = Modifier.width(if (compact) 154.dp else 174.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScalePassageCard(
    passage: ScalePassage,
    harmonyKind: HarmonyKind,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(88.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        color = if (selected) LimeDark else PanelRaised,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) Lime else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                passage.phrase?.let { phrase ->
                    Text(
                        phrase,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(LimeDark)
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        color = Lime,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    if (harmonyKind == HarmonyKind.SCALE) {
                        passage.chordContext
                    } else {
                        "${passage.scale.root.displayName(passage.scale.accidentalStyle)} " +
                            passage.scale.type.displayName
                    },
                    color = Muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                if (harmonyKind == HarmonyKind.SCALE) {
                    "${passage.scale.root.displayName(passage.scale.accidentalStyle)} " +
                        passage.scale.type.displayName
                } else {
                    passage.chordContext
                },
                color = Cream,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun FretboardPanel(
    fretboard: Fretboard,
    root: PitchClass,
    highlightedNotes: Set<PitchClass>,
    highlightedPositions: Set<VoicingPosition>?,
    upcomingRoot: PitchClass? = null,
    upcomingPositions: Set<VoicingPosition>? = null,
    upcomingLabel: String? = null,
    selectionLabel: String,
    harmonyKind: HarmonyKind,
    chordVoicings: List<ChordVoicing>,
    selectedVoicing: ChordVoicing?,
    onVoicingSelected: (ChordVoicing) -> Unit,
    /** A tap on the board passes the note under it. Null when taps do nothing. */
    onNoteClick: ((PitchClass) -> Unit)?,
    /** The picked notes and the scales that hold them. Null when the board shows a plain scale. */
    scaleFinder: ScaleFinderState?,
    onMatchSelected: (Scale) -> Unit,
    /** Empties the board. Null hides the Clear button. */
    onClearNotes: (() -> Unit)?,
    showNoteNames: Boolean,
    accidentalStyle: AccidentalStyle,
    targetSectionTitle: String?,
    onAddToProject: () -> Unit,
    printerAddress: String,
    onPrint: (NeckPrintJob) -> Unit,
    compact: Boolean = false,
    phone: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val compactBoardScrollState = rememberScrollState()
    var printJob by remember { mutableStateOf<NeckPrintJob?>(null) }
    val boardCaption = "Standard tuning  ·  ${fretboard.fretCount} frets"

    fun selectVoicing(voicing: ChordVoicing) {
        onVoicingSelected(voicing)
    }

    fun printCurrentNeck() {
        printJob = NeckPrintJob(
            title = selectionLabel,
            fretboard = fretboard,
            root = root,
            highlightedNotes = highlightedNotes,
            highlightedPositions = highlightedPositions,
            accidentalStyle = accidentalStyle,
        )
    }

    printJob?.let { job ->
        PrintNeckDialog(
            initialJob = job,
            printerAddress = printerAddress,
            onPrint = { finalJob ->
                printJob = null
                onPrint(finalJob)
            },
            onDismiss = { printJob = null },
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Panel,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(if (compact) 16.dp else 22.dp)) {
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectionLabel,
                        color = Cream,
                        fontSize = if (phone) 18.sp else 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (harmonyKind == HarmonyKind.CHORD && chordVoicings.isNotEmpty()) {
                        Spacer(Modifier.width(10.dp))
                        VoicingSelector(
                            voicings = chordVoicings,
                            selected = selectedVoicing,
                            onSelected = ::selectVoicing,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (onClearNotes != null) {
                        TextButton(onClick = onClearNotes) { Text("Clear", color = Muted) }
                    }
                    if (canPrintNeck) {
                        PrintNeckButton(onClick = ::printCurrentNeck)
                    }
                    AddHarmonyIconButton(
                        targetSectionTitle = targetSectionTitle,
                        harmonyKind = harmonyKind,
                        onClick = onAddToProject,
                    )
                }
                // The scale finder takes the caption line, so it costs the board almost no height.
                if (scaleFinder != null) {
                    ScaleFinderRow(scaleFinder, accidentalStyle, onMatchSelected)
                } else {
                    Text(boardCaption, color = Muted, fontSize = 13.sp)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectionLabel,
                        color = Cream,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (harmonyKind == HarmonyKind.CHORD && chordVoicings.isNotEmpty()) {
                        Spacer(Modifier.width(12.dp))
                        VoicingSelector(
                            voicings = chordVoicings,
                            selected = selectedVoicing,
                            onSelected = ::selectVoicing,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    if (onClearNotes != null) {
                        TextButton(onClick = onClearNotes) { Text("Clear", color = Muted) }
                    }
                    if (canPrintNeck) {
                        PrintNeckButton(onClick = ::printCurrentNeck)
                    }
                    AddHarmonyIconButton(
                        targetSectionTitle = targetSectionTitle,
                        harmonyKind = harmonyKind,
                        onClick = onAddToProject,
                    )
                }
                // The scale finder takes the caption line, so it costs the board almost no height.
                if (scaleFinder != null) {
                    ScaleFinderRow(scaleFinder, accidentalStyle, onMatchSelected)
                } else {
                    Text(boardCaption, color = Muted, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(if (phone) 8.dp else 12.dp))
            if (compact) {
                Text("Swipe sideways to explore the fretboard", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (phone) 286.dp else 320.dp)
                        .horizontalScroll(compactBoardScrollState),
                ) {
                    FretboardView(
                        fretboard = fretboard,
                        root = root,
                        highlightedNotes = highlightedNotes,
                        highlightedPositions = highlightedPositions,
                        upcomingRoot = upcomingRoot,
                        upcomingPositions = upcomingPositions,
                        showNoteNames = showNoteNames,
                        accidentalStyle = accidentalStyle,
                        onNoteClick = onNoteClick,
                        modifier = Modifier.width(if (phone) 960.dp else 1120.dp).fillMaxHeight(),
                    )
                }
            } else {
                FretboardView(
                    fretboard = fretboard,
                    root = root,
                    highlightedNotes = highlightedNotes,
                    highlightedPositions = highlightedPositions,
                    upcomingRoot = upcomingRoot,
                    upcomingPositions = upcomingPositions,
                    showNoteNames = showNoteNames,
                    accidentalStyle = accidentalStyle,
                    onNoteClick = onNoteClick,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(10.dp))
            FretboardLegend(
                harmonyKind = harmonyKind,
                upcomingPositions = upcomingPositions,
                upcomingLabel = upcomingLabel,
                compact = compact,
            )
        }
    }
}

/** Fewer notes fit too many scales to be useful. */
private const val MinNotesForScaleSearch = 3

/** Most matches the finder shows. */
private const val MaxScaleMatches = 24

class ScaleFinderState(
    val picked: Set<PitchClass>,
    val matches: List<ScaleMatch>,
    /** The found scale the board shows, or null. */
    val shown: Scale?,
)

@Composable
private fun ScaleFinderRow(
    finder: ScaleFinderState,
    accidentalStyle: AccidentalStyle,
    onMatchSelected: (Scale) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(ScaleFinderRowHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = when {
                finder.picked.size < MinNotesForScaleSearch ->
                    "Tap at least $MinNotesForScaleSearch notes to find scales"
                finder.matches.isEmpty() -> "No scale holds all these notes"
                else -> "Scales:"
            },
            color = Muted,
            fontSize = 13.sp,
        )
        if (finder.matches.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                finder.matches.take(MaxScaleMatches).forEach { match ->
                    ScaleMatchChip(
                        match = match,
                        accidentalStyle = accidentalStyle,
                        selected = match.scale == finder.shown,
                        onClick = { onMatchSelected(match.scale) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScaleMatchChip(
    match: ScaleMatch,
    accidentalStyle: AccidentalStyle,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val name = "${match.scale.root.displayName(accidentalStyle)} ${match.scale.type.displayName}"
    val extra = if (match.exact) {
        "exact"
    } else {
        "+ " + match.extraNotes.sortedBy { (it.semitone - match.scale.root.semitone).mod(12) }
            .joinToString(" ") { it.displayName(accidentalStyle) }
    }
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
        color = if (selected) LimeDark else Panel,
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) Lime else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, color = if (selected) Lime else Cream, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(4.dp))
            Text(extra, color = if (match.exact) Lime else Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun PrintNeckButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = "Print neck diagram" },
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .border(1.5.dp, Steel, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            PrinterGlyph(color = Cream, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PrintNeckDialog(
    initialJob: NeckPrintJob,
    printerAddress: String,
    onPrint: (NeckPrintJob) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initialJob.title) }
    val job = initialJob.copy(title = title.trim())
    val preview = remember(job) { renderNeckPreview(job) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(24.dp).widthIn(max = 760.dp),
        title = { Text("Print neck diagram") },
        text = {
            Column {
                preview?.let { bitmap ->
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Print preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(bitmap.width.toFloat() / bitmap.height)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "The neck prints down the 80 mm paper. Turn the paper to read it.",
                        color = Muted,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(14.dp))
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Title") },
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Printer: $printerAddress  ·  Change it in Settings",
                    color = Muted,
                    fontSize = 12.sp,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onPrint(job) }) {
                Text("Print")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun PrinterGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.09f)
        // Paper in the feed slot.
        drawRect(color, topLeft = Offset(w * 0.28f, h * 0.08f), size = Size(w * 0.44f, h * 0.26f), style = stroke)
        // Printer body.
        drawRoundRect(
            color,
            topLeft = Offset(w * 0.08f, h * 0.34f),
            size = Size(w * 0.84f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.08f),
            style = stroke,
        )
        // Paper that comes out.
        drawRect(color, topLeft = Offset(w * 0.28f, h * 0.56f), size = Size(w * 0.44f, h * 0.36f))
    }
}

@Composable
private fun AddHarmonyIconButton(
    targetSectionTitle: String?,
    harmonyKind: HarmonyKind,
    onClick: () -> Unit,
) {
    val label = targetSectionTitle?.let {
        "Add ${harmonyKind.displayName.lowercase()} to $it"
    } ?: "Start a song & add ${harmonyKind.displayName.lowercase()}"

    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = label },
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Lime),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "+",
                color = Ink,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 22.sp,
            )
        }
    }
}

@Composable
private fun FretboardLegend(
    harmonyKind: HarmonyKind,
    upcomingPositions: Set<VoicingPosition>?,
    upcomingLabel: String?,
    compact: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Start else Arrangement.End,
    ) {
        LegendDot(isRoot = true)
        Text("Root", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.width(16.dp))
        LegendDot(isRoot = false)
        Text(
            if (harmonyKind == HarmonyKind.CHORD) "Voicing" else "Scale note",
            color = Muted,
            fontSize = 12.sp,
        )
        if (harmonyKind == HarmonyKind.CHORD) {
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(12.dp)
                    .border(1.5.dp, Color(0xFF8A8E82), CircleShape),
            )
            Text("Scale", color = Muted, fontSize = 12.sp)
        }
        if (upcomingPositions != null) {
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(11.dp)
                    .alpha(0.78f)
                    .clip(CircleShape)
                    .background(Sky),
            )
            Text(
                upcomingLabel?.let { "Next · $it" } ?: "Next",
                color = Muted,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun RoadmapTrainingNavigator(
    steps: List<TrainingRoadmapStep>,
    activeIndex: Int,
    onSelected: (Int) -> Unit,
) {
    val previousIndex = (activeIndex - 1).mod(steps.size)
    val nextIndex = (activeIndex + 1).mod(steps.size)
    val current = steps[activeIndex]

    fun destinationLabel(prefix: String, index: Int): String {
        val destination = steps[index]
        val sectionPrefix = if (destination.section.id == current.section.id) {
            ""
        } else {
            "${destination.section.title} · "
        }
        return "$prefix · $sectionPrefix${destination.passage.chordContext}"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PanelRaised,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "Training progression  ·  ${current.section.title}  ·  " +
                    "${activeIndex + 1} of ${steps.size}  ·  ${current.passage.chordContext}",
                color = Cream,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onSelected(previousIndex) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        destinationLabel("Previous", previousIndex),
                        maxLines = 1,
                        fontSize = 12.sp,
                    )
                }
                Button(
                    onClick = { onSelected(nextIndex) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        destinationLabel("Next", nextIndex),
                        maxLines = 1,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun VoicingSelector(
    voicings: List<ChordVoicing>,
    selected: ChordVoicing?,
    onSelected: (ChordVoicing) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (voicings.isEmpty()) return

    val selectedIndex = selected?.let(voicings::indexOf)
        ?.takeIf { it >= 0 }
        ?: 0
    val current = voicings[selectedIndex]

    fun step(delta: Int) {
        val nextIndex = (selectedIndex + delta).mod(voicings.size)
        onSelected(voicings[nextIndex])
    }

    Surface(
        modifier = modifier,
        color = PanelRaised,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { step(-1) },
                enabled = voicings.size > 1,
                modifier = Modifier.size(36.dp),
            ) {
                Text("‹", color = Lime, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                current.positionLabel,
                modifier = Modifier.weight(1f),
                color = Cream,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
            )
            IconButton(
                onClick = { step(1) },
                enabled = voicings.size > 1,
                modifier = Modifier.size(36.dp),
            ) {
                Text("›", color = Lime, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class HarmonyOption(
    val label: String,
    val scaleType: ScaleType? = null,
    val chordType: ChordType? = null,
)

@Composable
private fun HarmonyKindSelector(
    selected: HarmonyKind,
    onSelected: (HarmonyKind) -> Unit,
) {
    Column {
        Text("EXPLORE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HarmonyKind.entries.forEach { kind ->
                val isSelected = kind == selected
                Button(
                    onClick = { onSelected(kind) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) Lime else Panel,
                        contentColor = if (isSelected) Ink else Cream,
                    ),
                ) {
                    Text(kind.displayName, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun ControlBar(
    root: PitchClass,
    harmonyKind: HarmonyKind,
    scaleType: ScaleType,
    chordType: ChordType,
    accidentalStyle: AccidentalStyle,
    showNoteNames: Boolean,
    onRootChange: (PitchClass) -> Unit,
    onHarmonyKindChange: (HarmonyKind) -> Unit,
    onScaleTypeChange: (ScaleType) -> Unit,
    onChordTypeChange: (ChordType) -> Unit,
    onShowNoteNamesChange: (Boolean) -> Unit,
    compact: Boolean = false,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PanelRaised,
        shape = RoundedCornerShape(16.dp),
    ) {
        if (compact) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HarmonyKindSelector(
                    selected = harmonyKind,
                    onSelected = onHarmonyKindChange,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LabeledDropdown(
                        label = "Root",
                        value = root.displayName(accidentalStyle),
                        values = PitchClass.entries,
                        itemLabel = { it.displayName(accidentalStyle) },
                        onSelected = onRootChange,
                        modifier = Modifier.weight(0.38f),
                        fillWidth = true,
                    )
                    LabeledDropdown(
                        label = harmonyKind.displayName,
                        value = if (harmonyKind == HarmonyKind.SCALE) {
                            scaleType.displayName
                        } else {
                            chordType.displayName
                        },
                        values = if (harmonyKind == HarmonyKind.SCALE) {
                            ScaleType.entries.map { HarmonyOption(it.displayName, scaleType = it) }
                        } else {
                            ChordType.entries.map { HarmonyOption(it.displayName, chordType = it) }
                        },
                        itemLabel = { it.label },
                        searchable = harmonyKind == HarmonyKind.SCALE,
                        itemGroup = { it.scaleType?.family.orEmpty() },
                        matches = { item, query -> item.scaleType?.let { scaleMatches(it, query) } ?: true },
                        onSelected = { option ->
                            option.scaleType?.let(onScaleTypeChange)
                            option.chordType?.let(onChordTypeChange)
                        },
                        modifier = Modifier.weight(0.62f),
                        fillWidth = true,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("NOTE NAMES", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (showNoteNames) "Labels are visible" else "Tap to show labels",
                            color = Cream,
                            fontSize = 13.sp,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Switch(checked = showNoteNames, onCheckedChange = onShowNoteNamesChange)
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LabeledDropdown(
                    label = "Explore",
                    value = harmonyKind.displayName,
                    values = HarmonyKind.entries,
                    itemLabel = { it.displayName },
                    onSelected = onHarmonyKindChange,
                )
                LabeledDropdown(
                    label = "Root",
                    value = root.displayName(accidentalStyle),
                    values = PitchClass.entries,
                    itemLabel = { it.displayName(accidentalStyle) },
                    onSelected = onRootChange,
                )
                LabeledDropdown(
                    label = harmonyKind.displayName,
                    value = if (harmonyKind == HarmonyKind.SCALE) {
                        scaleType.displayName
                    } else {
                        chordType.displayName
                    },
                    values = if (harmonyKind == HarmonyKind.SCALE) {
                        ScaleType.entries.map { HarmonyOption(it.displayName, scaleType = it) }
                    } else {
                        ChordType.entries.map { HarmonyOption(it.displayName, chordType = it) }
                    },
                    itemLabel = { it.label },
                        searchable = harmonyKind == HarmonyKind.SCALE,
                        itemGroup = { it.scaleType?.family.orEmpty() },
                        matches = { item, query -> item.scaleType?.let { scaleMatches(it, query) } ?: true },
                    onSelected = { option ->
                        option.scaleType?.let(onScaleTypeChange)
                        option.chordType?.let(onChordTypeChange)
                    },
                )
                Spacer(Modifier.weight(1f))
                Text("Note names", color = Muted, fontSize = 13.sp)
                Switch(checked = showNoteNames, onCheckedChange = onShowNoteNamesChange)
            }
        }
    }
}

@Composable
private fun CreateProjectDialog(
    selectionLabel: String,
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var sectionTitle by remember { mutableStateOf("Intro") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start a song") },
        text = {
            Column {
                Text(
                    "$selectionLabel will be added to your first named section. " +
                        "Scales set its context; chords build its progression.",
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Project name") },
                    placeholder = { Text("Untitled song") },
                    singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = sectionTitle,
                    onValueChange = { sectionTitle = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("First section") },
                    placeholder = { Text("Intro") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        title.trim().ifEmpty { "Untitled song" },
                        sectionTitle.trim().ifEmpty { "Intro" },
                    )
                },
            ) {
                Text("Create & add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not now")
            }
        },
    )
}

@Composable
private fun SectionNameDialog(
    title: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Section name") },
                placeholder = { Text("Verse") },
                singleLine = true,
            )
        },
        confirmButton = {
            Button(
                enabled = value.isNotBlank(),
                onClick = { onConfirm(value.trim()) },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun <T> LabeledDropdown(
    label: String,
    value: String,
    values: List<T>,
    itemLabel: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
    searchable: Boolean = false,
    itemGroup: (T) -> String = { "" },
    matches: (T, String) -> Boolean = { _, _ -> true },
) {
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label.uppercase(), color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Box {
            Button(
                onClick = { query = ""; expanded = true },
                modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
                colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Cream),
            ) {
                Text(value)
                Spacer(Modifier.width(16.dp))
                Text("v", color = Lime)
            }
            if (expanded && searchable) {
                AlertDialog(
                    onDismissRequest = { expanded = false },
                    title = { Text("Select scale") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                label = { Text("Search scales or modes") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            val results = values.filter { matches(it, query) }
                            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                                if (results.isEmpty()) Text("No matching scales", Modifier.padding(16.dp))
                                results.groupBy(itemGroup).forEach { (group, items) ->
                                    Text(group, color = Lime, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                                    items.forEach { item ->
                                        TextButton(
                                            onClick = { onSelected(item); expanded = false },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) { Text(itemLabel(item), Modifier.fillMaxWidth()) }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { expanded = false }) { Text("Close") } },
                )
            }
            DropdownMenu(
                expanded = expanded && !searchable,
                onDismissRequest = { expanded = false },
                modifier = Modifier.widthIn(min = 160.dp, max = 240.dp).heightIn(max = 360.dp),
            ) {
                values.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(itemLabel(item)) },
                        onClick = {
                            onSelected(item)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(isRoot: Boolean) {
    Box(
        modifier = Modifier
            .padding(end = 6.dp)
            .size(12.dp)
            .clip(CircleShape)
            .background(if (isRoot) Lime else Steel)
            .then(if (isRoot) Modifier else Modifier.border(1.dp, Muted, CircleShape)),
    )
}
