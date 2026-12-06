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
import com.fretpro.music.ChordType
import com.fretpro.music.ChordVoicing
import com.fretpro.music.Fretboard
import com.fretpro.music.HarmonyKind
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleType
import com.fretpro.music.withAccidentalSigns
import com.fretpro.board.AddHarmonyResult
import com.fretpro.board.BoardSession
import com.fretpro.board.view
import com.fretpro.training.PlatformVoicingPreferences
import com.fretpro.training.VoicingPreferences
import com.fretpro.print.NeckPrintJob
import com.fretpro.print.PrinterSettings
import com.fretpro.print.printNeck
import com.fretpro.project.SavedChord
import com.fretpro.project.SavedSongEntry
import com.fretpro.project.SongProject
import com.fretpro.project.SongStore
import com.fretpro.project.chordsAsPassages
import com.fretpro.project.SongSection
import com.fretpro.project.blueMoonTestProject
import com.fretpro.project.onTheSunnySideProject
import kotlin.random.Random
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The board panel height below which the fretboard looks squashed. */
internal val MinBoardPanelHeight = 430.dp


/** The wait after a change before the open song saves. */
private const val AutosaveDelayMillis = 800L

@Composable
fun FretProApp(voicingPreferences: VoicingPreferences = PlatformVoicingPreferences) {
    // What the board shows and the song position. Each handler reads the latest session.
    var session by remember { mutableStateOf(BoardSession()) }
    fun update(change: (BoardSession) -> BoardSession) {
        session = change(session)
    }
    var showNoteNames by remember { mutableStateOf(true) }
    // The song as it was when it was last opened or saved. A difference means unsaved changes.
    var baselineProject by remember { mutableStateOf<SongProject?>(null) }
    var projectSavedLocally by remember { mutableStateOf(false) }
    var savedSongs by remember { mutableStateOf(SongStore.list()) }
    var savedSongToDelete by remember { mutableStateOf<SavedSongEntry?>(null) }
    var sectionForNewPassage by remember { mutableStateOf<SongSection?>(null) }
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
    val fretboard = remember { Fretboard() }
    val view = remember(session, fretboard, voicingPreferences) { session.view(fretboard, voicingPreferences) }

    val project = session.project
    val root = session.root
    val harmonyKind = session.harmonyKind
    val scaleType = session.scaleType
    val chordType = session.chordType
    val accidentalStyle = session.accidentalStyle
    val activeSectionId = session.activeSectionId
    // The roadmap panel marks the passage only when it is in the section that the panel shows.
    val roadmapPassageIndex = session.activePassage?.takeIf { it.sectionId == activeSectionId }?.index
    val trainingStepIndex = view.trainingStepIndex

    fun selectRoadmapPassage(section: SongSection, passageIndex: Int, kind: HarmonyKind) =
        update { it.selectPassage(section, passageIndex, kind) }

    fun selectTrainingStep(index: Int) = update { it.selectTrainingStep(index) }

    fun focusSection(section: SongSection) = update { it.focusSection(section) }

    fun addPassage(sectionId: String, chord: SavedChord, scale: ScaleType) =
        update { it.addPassage(sectionId, chord, scale) }

    fun removePassage(section: SongSection, index: Int) = update { it.removePassage(section.id, index) }

    // The voicing the board shows now. A tap can come before the next composition, so do not use view.
    fun shownVoicing(): List<Int?>? = session.view(fretboard, voicingPreferences).selectedVoicing?.fretsLowToHigh

    fun addCurrentHarmony() {
        when (val result = session.addCurrentHarmony(shownVoicing())) {
            AddHarmonyResult.NeedsProject -> showCreateProject = true
            AddHarmonyResult.NeedsSection -> showAddSection = true
            is AddHarmonyResult.Added -> session = result.session
        }
    }

    fun updateRoot(newRoot: PitchClass) = update { it.pickRoot(newRoot) }

    fun updateHarmonyKind(kind: HarmonyKind) = update { it.pickHarmonyKind(kind) }

    fun updateScaleType(type: ScaleType) = update { it.pickScaleType(type) }

    fun updateChordType(type: ChordType) = update { it.pickChordType(type) }

    fun toggleNote(note: PitchClass) = update { it.toggleNote(note) }

    fun showMatch(match: Scale) = update { it.showMatch(match) }

    fun clearNotes() = update { it.clearNotes() }

    // The choice is the default for this chord type on this device. When a song passage is
    // on the board, the passage also keeps the choice, and a song save stores it.
    fun selectTrainingVoicing(voicing: ChordVoicing) {
        voicingPreferences.save(session.root, session.chordType, voicing.fretsLowToHigh)
        update { it.selectVoicing(voicing.fretsLowToHigh) }
    }

    fun addSection(title: String) = update { it.addSection(title) }

    fun renameSection(sectionId: String, title: String) = update { it.renameSection(sectionId, title) }

    fun deleteSection(sectionId: String) = update { it.deleteSection(sectionId) }

    fun moveSection(sectionId: String, offset: Int) = update { it.moveSection(sectionId, offset) }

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
    fun hasUnsavedChanges() = session.project != null && session.project != baselineProject
    val saveStatus = when {
        saveFailed -> "Cannot save on this device"
        hasUnsavedChanges() -> "Saving…"
        projectSavedLocally -> "Saved on this device"
        else -> "Example · a change saves it as your song"
    }

    /** Saves the open song now. A failure shows a snackbar. */
    fun saveProject(): Boolean {
        val current = session.project ?: return false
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
        if (session.project?.id == entry.id) projectSavedLocally = false
        savedSongToDelete = null
    }

    fun closeProject() {
        update { it.closeProject() }
        baselineProject = null
        projectSavedLocally = false
        showScaleRoadmap = false
        saveFailed = false
    }

    // Back to the song list. A change that is still in the wait saves first.
    // When the save fails, the song stays open, so no change is lost.
    fun requestCloseProject() {
        if (session.project == null) return
        if (!hasUnsavedChanges() || saveProject()) closeProject()
    }

    fun loadSong(testProject: SongProject, savedLocally: Boolean = false) {
        update { it.loadSong(testProject) }
        baselineProject = testProject
        projectSavedLocally = savedLocally
        saveFailed = false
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
                                activePassageIndex = roadmapPassageIndex,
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
                            highlightedNotes = view.highlightedNotes,
                            highlightedPositions = view.highlightedPositions,
                            upcomingRoot = view.upcoming?.root,
                            upcomingPositions = view.upcoming?.positions,
                            upcomingLabel = view.upcoming?.label,
                            selectionLabel = view.selectionLabel,
                            harmonyKind = harmonyKind,
                            chordVoicings = view.chordVoicings,
                            selectedVoicing = view.selectedVoicing,
                            onVoicingSelected = ::selectTrainingVoicing,
                            onNoteClick = ::toggleNote.takeIf { harmonyKind == HarmonyKind.SCALE },
                            scaleFinder = view.pickedNotes?.let { ScaleFinderState(it, view.scaleMatches, view.scale.takeIf { view.showingMatch }) },
                            onMatchSelected = ::showMatch,
                            onClearNotes = ::clearNotes.takeIf { harmonyKind == HarmonyKind.SCALE },
                            showNoteNames = showNoteNames,
                            accidentalStyle = accidentalStyle,
                            targetSectionTitle = view.activeSection?.title,
                            onAddToProject = ::addCurrentHarmony,
                            printerAddress = printerAddress,
                            onPrint = ::startPrint,
                            compact = true,
                            phone = isPhone,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (trainingStepIndex != null) {
                            RoadmapTrainingNavigator(
                                roadmap = view.trainingRoadmap,
                                activeIndex = trainingStepIndex,
                                onSelected = ::selectTrainingStep,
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
                                val showNavigator = trainingStepIndex != null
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
                                                activePassageIndex = roadmapPassageIndex,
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
                                        highlightedNotes = view.highlightedNotes,
                                        highlightedPositions = view.highlightedPositions,
                                        upcomingRoot = view.upcoming?.root,
                                        upcomingPositions = view.upcoming?.positions,
                                        upcomingLabel = view.upcoming?.label,
                                        selectionLabel = view.selectionLabel,
                                        harmonyKind = harmonyKind,
                                        chordVoicings = view.chordVoicings,
                                        selectedVoicing = view.selectedVoicing,
                                        onVoicingSelected = ::selectTrainingVoicing,
                                        onNoteClick = ::toggleNote.takeIf { harmonyKind == HarmonyKind.SCALE },
                                        scaleFinder = view.pickedNotes?.let { ScaleFinderState(it, view.scaleMatches, view.scale.takeIf { view.showingMatch }) },
                                        onMatchSelected = ::showMatch,
                                        onClearNotes = ::clearNotes.takeIf { harmonyKind == HarmonyKind.SCALE },
                                        showNoteNames = showNoteNames,
                                        accidentalStyle = accidentalStyle,
                                        targetSectionTitle = view.activeSection?.title,
                                        onAddToProject = ::addCurrentHarmony,
                                        printerAddress = printerAddress,
                                        onPrint = ::startPrint,
                                        modifier = Modifier.fillMaxWidth().height(boardPanelHeight),
                                    )
                                    if (trainingStepIndex != null) {
                                        Box(
                                            Modifier.fillMaxWidth().onSizeChanged {
                                                navigatorHeight = with(density) { it.height.toDp() }
                                            },
                                        ) {
                                            RoadmapTrainingNavigator(
                                                roadmap = view.trainingRoadmap,
                                                activeIndex = trainingStepIndex,
                                                onSelected = ::selectTrainingStep,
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
                selectionLabel = view.selectionLabel,
                onDismiss = { showCreateProject = false },
                onCreate = { projectTitle, sectionTitle ->
                    update {
                        it.startProject(newSongId(), projectTitle, sectionTitle, shownVoicing())
                    }
                    // A new song has no saved version yet, so the autosave saves it at once.
                    baselineProject = null
                    projectSavedLocally = false
                    saveFailed = false
                    showScaleRoadmap = true
                    showCreateProject = false
                },
            )
        }

        if (showAddSection) {
            SectionNameDialog(
                title = "Add song section",
                initialValue = session.nextSectionTitle(),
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
