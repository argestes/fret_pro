package com.fretpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.fretpro.music.VoicingPosition
import com.fretpro.music.relatedChordType
import com.fretpro.music.relatedScaleType
import com.fretpro.project.SavedChord
import com.fretpro.project.SavedScale
import com.fretpro.project.ScalePassage
import com.fretpro.project.SongProject
import com.fretpro.project.SongSection
import com.fretpro.project.append
import com.fretpro.project.blueMoonTestProject
import com.fretpro.project.moveSection
import com.fretpro.project.removeSection
import com.fretpro.project.updateSection
import com.fretpro.training.loadTrainingVoicing
import com.fretpro.training.saveTrainingVoicing

private val DefaultRoot = PitchClass.parse("Eb")

private data class TrainingRoadmapStep(
    val section: SongSection,
    val passageIndex: Int,
    val passage: ScalePassage,
)

private val ChordType.shortLabel: String
    get() = when (this) {
        ChordType.MAJOR -> ""
        ChordType.MINOR -> "m"
        ChordType.DIMINISHED -> "dim"
        ChordType.AUGMENTED -> "+"
        ChordType.SUSPENDED_SECOND -> "sus2"
        ChordType.SUSPENDED_FOURTH -> "sus4"
        ChordType.MAJOR_SIXTH -> "6"
        ChordType.DOMINANT_SEVENTH -> "7"
        ChordType.DOMINANT_SEVENTH_SUSPENDED_FOURTH -> "7sus4"
        ChordType.DOMINANT_SEVENTH_SHARP_ELEVENTH -> "7(#11)"
        ChordType.MAJOR_SEVENTH -> "maj7"
        ChordType.MINOR_SEVENTH -> "m7"
    }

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
    var sectionToRename by remember { mutableStateOf<SongSection?>(null) }
    var activePassageIndex by remember { mutableStateOf<Int?>(null) }
    var selectedVoicingFrets by remember { mutableStateOf<List<Int?>?>(null) }
    val fretboard = remember { Fretboard() }
    val scale = Scale(root, scaleType)
    val chord = Chord(root, chordType)
    val chordVoicings = remember(root, chordType) {
        ChordVoicingGenerator.generate(fretboard, chord)
    }
    val selectedVoicing = chordVoicings.firstOrNull { it.fretsLowToHigh == selectedVoicingFrets }
        ?: chordVoicings.firstOrNull()
    val highlightedNotes = if (harmonyKind == HarmonyKind.SCALE) scale.notes else chord.notes
    val highlightedPositions = selectedVoicing?.positions.takeIf { harmonyKind == HarmonyKind.CHORD }
    val harmonyTypeName = if (harmonyKind == HarmonyKind.SCALE) scaleType.displayName else chordType.displayName
    val selectionLabel = "${root.displayName(accidentalStyle)} $harmonyTypeName"
    val activeSection = project?.sections?.firstOrNull { it.id == activeSectionId }
    val trainingRoadmap = project?.sections.orEmpty().flatMap { section ->
        section.scaleRoadmap.mapIndexed { index, passage ->
            TrainingRoadmapStep(section, index, passage)
        }
    }
    val activeTrainingStepIndex = trainingRoadmap.indexOfFirst { step ->
        step.section.id == activeSectionId && step.passageIndex == activePassageIndex
    }.takeIf { it >= 0 }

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
    }

    fun loadChord(savedChord: SavedChord) {
        root = savedChord.root
        harmonyKind = HarmonyKind.CHORD
        chordType = savedChord.type
        savedChord.type.relatedScaleType()?.let { scaleType = it }
        accidentalStyle = savedChord.accidentalStyle
        selectedVoicingFrets = savedChord.voicingFretsLowToHigh
            ?: loadTrainingVoicing(savedChord.root, savedChord.type)
    }

    fun updateRoot(newRoot: PitchClass) {
        root = newRoot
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
        chordType = type.relatedChordType()
    }

    fun updateChordType(type: ChordType) {
        chordType = type
        type.relatedScaleType()?.let { scaleType = it }
        selectedVoicingFrets = loadTrainingVoicing(root, type)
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

    fun loadBlueMoonTestCase() {
        val testProject = blueMoonTestProject()
        project = testProject
        testProject.sections.firstOrNull()?.let { section ->
            selectRoadmapPassage(section, 0, HarmonyKind.CHORD)
        }
        showScaleRoadmap = true
    }

    FretProTheme {
        Surface(Modifier.fillMaxSize()) {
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
                        Header(compact = isPhone)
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
                        FretboardPanel(
                            fretboard = fretboard,
                            root = root,
                            highlightedNotes = highlightedNotes,
                            highlightedPositions = highlightedPositions,
                            selectionLabel = selectionLabel,
                            harmonyKind = harmonyKind,
                            chordVoicings = chordVoicings,
                            selectedVoicing = selectedVoicing,
                            onVoicingSelected = ::selectTrainingVoicing,
                            trainingRoadmap = trainingRoadmap,
                            activeTrainingStepIndex = activeTrainingStepIndex,
                            onTrainingStepSelected = { index ->
                                trainingRoadmap.getOrNull(index)?.let { step ->
                                    selectRoadmapPassage(step.section, step.passageIndex, harmonyKind)
                                }
                            },
                            showNoteNames = showNoteNames,
                            accidentalStyle = accidentalStyle,
                            targetSectionTitle = activeSection?.title,
                            onAddToProject = ::addCurrentHarmony,
                            compact = true,
                            phone = isPhone,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ProjectRail(
                            project = project,
                            activeSectionId = activeSectionId,
                            onCreateProject = { showCreateProject = true },
                            onLoadTestCase = ::loadBlueMoonTestCase,
                            onShowScaleRoadmap = { showScaleRoadmap = true },
                            onSectionSelected = ::selectSection,
                            onScaleSelected = ::loadScale,
                            onChordSelected = ::loadChord,
                            onAddSection = { showAddSection = true },
                            onRenameSection = { sectionToRename = it },
                            onDeleteSection = ::deleteSection,
                            onMoveSection = ::moveSection,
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
                        Header()
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            ProjectRail(
                                project = project,
                                activeSectionId = activeSectionId,
                                onCreateProject = { showCreateProject = true },
                                onLoadTestCase = ::loadBlueMoonTestCase,
                                onShowScaleRoadmap = { showScaleRoadmap = true },
                                onSectionSelected = ::selectSection,
                                onScaleSelected = ::loadScale,
                                onChordSelected = ::loadChord,
                                onAddSection = { showAddSection = true },
                                onRenameSection = { sectionToRename = it },
                                onDeleteSection = ::deleteSection,
                                onMoveSection = ::moveSection,
                                modifier = Modifier.width(270.dp).fillMaxHeight(),
                            )
                            Column(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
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
                                FretboardPanel(
                                    fretboard = fretboard,
                                    root = root,
                                    highlightedNotes = highlightedNotes,
                                    highlightedPositions = highlightedPositions,
                                    selectionLabel = selectionLabel,
                                    harmonyKind = harmonyKind,
                                    chordVoicings = chordVoicings,
                                    selectedVoicing = selectedVoicing,
                                    onVoicingSelected = ::selectTrainingVoicing,
                                    trainingRoadmap = trainingRoadmap,
                                    activeTrainingStepIndex = activeTrainingStepIndex,
                                    onTrainingStepSelected = { index ->
                                        trainingRoadmap.getOrNull(index)?.let { step ->
                                            selectRoadmapPassage(step.section, step.passageIndex, harmonyKind)
                                        }
                                    },
                                    showNoteNames = showNoteNames,
                                    accidentalStyle = accidentalStyle,
                                    targetSectionTitle = activeSection?.title,
                                    onAddToProject = ::addCurrentHarmony,
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                )
                            }
                        }
                    }
                }
            }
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

@Composable
private fun Header(compact: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 38.dp else 42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Lime),
            contentAlignment = Alignment.Center,
        ) {
            Text("F", color = Ink, fontWeight = FontWeight.Black, fontSize = if (compact) 20.sp else 22.sp)
        }
        Spacer(Modifier.width(if (compact) 10.dp else 12.dp))
        Column {
            Text(
                "Fret Pro",
                color = Cream,
                fontSize = if (compact) 21.sp else 24.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Build the song. Follow the changes.",
                color = Muted,
                fontSize = if (compact) 11.sp else 13.sp,
            )
        }
    }
}

@Composable
private fun ProjectRail(
    project: SongProject?,
    activeSectionId: String?,
    onCreateProject: () -> Unit,
    onLoadTestCase: () -> Unit,
    onShowScaleRoadmap: () -> Unit,
    onSectionSelected: (SongSection) -> Unit,
    onScaleSelected: (SavedScale) -> Unit,
    onChordSelected: (SavedChord) -> Unit,
    onAddSection: () -> Unit,
    onRenameSection: (SongSection) -> Unit,
    onDeleteSection: (String) -> Unit,
    onMoveSection: (String, Int) -> Unit,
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
                    label = "Scale · ${savedScale.root.displayName(savedScale.accidentalStyle)} " +
                        savedScale.type.displayName,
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
                            label = savedChord.root.displayName(savedChord.accidentalStyle) +
                                savedChord.type.shortLabel,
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
    selectionLabel: String,
    harmonyKind: HarmonyKind,
    chordVoicings: List<ChordVoicing>,
    selectedVoicing: ChordVoicing?,
    onVoicingSelected: (ChordVoicing) -> Unit,
    trainingRoadmap: List<TrainingRoadmapStep>,
    activeTrainingStepIndex: Int?,
    onTrainingStepSelected: (Int) -> Unit,
    showNoteNames: Boolean,
    accidentalStyle: AccidentalStyle,
    targetSectionTitle: String?,
    onAddToProject: () -> Unit,
    compact: Boolean = false,
    phone: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val compactBoardScrollState = rememberScrollState()

    fun selectVoicing(voicing: ChordVoicing) {
        onVoicingSelected(voicing)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Panel,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(if (compact) 16.dp else 22.dp)) {
            if (compact) {
                Column {
                    Text(
                        text = selectionLabel,
                        color = Cream,
                        fontSize = if (phone) 20.sp else 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("Standard tuning  ·  18 frets", color = Muted, fontSize = 13.sp)
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onAddToProject,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        targetSectionTitle?.let {
                            "Add ${harmonyKind.displayName.lowercase()} to $it"
                        } ?: "Start a song & add ${harmonyKind.displayName.lowercase()}",
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = selectionLabel,
                            color = Cream,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text("Standard tuning  ·  18 frets", color = Muted, fontSize = 13.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    if (harmonyKind == HarmonyKind.CHORD && selectedVoicing != null) {
                        VoicingDropdown(
                            voicings = chordVoicings,
                            selected = selectedVoicing,
                            onSelected = ::selectVoicing,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Button(onClick = onAddToProject) {
                        Text(
                            targetSectionTitle?.let {
                                "Add to $it"
                            } ?: "Start song & add",
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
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
                    if (harmonyKind == HarmonyKind.CHORD) "Played note" else "Scale note",
                    color = Muted,
                    fontSize = 12.sp,
                )
            }
            if (
                harmonyKind == HarmonyKind.CHORD &&
                activeTrainingStepIndex != null &&
                activeTrainingStepIndex in trainingRoadmap.indices
            ) {
                Spacer(Modifier.height(12.dp))
                RoadmapTrainingNavigator(
                    steps = trainingRoadmap,
                    activeIndex = activeTrainingStepIndex,
                    onSelected = onTrainingStepSelected,
                )
            }
            if (compact && harmonyKind == HarmonyKind.CHORD && chordVoicings.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                VoicingSelector(
                    voicings = chordVoicings,
                    selected = selectedVoicing,
                    onSelected = ::selectVoicing,
                )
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
                        showNoteNames = showNoteNames,
                        accidentalStyle = accidentalStyle,
                        modifier = Modifier.width(if (phone) 960.dp else 1120.dp).fillMaxHeight(),
                    )
                }
            } else {
                FretboardView(
                    fretboard = fretboard,
                    root = root,
                    highlightedNotes = highlightedNotes,
                    highlightedPositions = highlightedPositions,
                    showNoteNames = showNoteNames,
                    accidentalStyle = accidentalStyle,
                    modifier = Modifier.fillMaxSize(),
                )
            }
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
private fun VoicingDropdown(
    voicings: List<ChordVoicing>,
    selected: ChordVoicing,
    onSelected: (ChordVoicing) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Button(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PanelRaised,
                contentColor = Cream,
            ),
        ) {
            Text(selected.fingering, fontSize = 12.sp)
            Spacer(Modifier.width(8.dp))
            Text("v", color = Lime, fontSize = 13.sp)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            voicings.forEach { voicing ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                voicing.positionLabel,
                                color = Cream,
                                fontSize = 12.sp,
                                fontWeight = if (voicing == selected) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Medium
                                },
                            )
                            Text(voicing.fingering, color = Muted, fontSize = 10.sp)
                        }
                    },
                    onClick = {
                        onSelected(voicing)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun VoicingSelector(
    voicings: List<ChordVoicing>,
    selected: ChordVoicing?,
    onSelected: (ChordVoicing) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PanelRaised,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "Chord voicings",
                        color = Cream,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Choose a shape; your last choice is saved for training",
                        color = Muted,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("${voicings.size} shapes", color = Steel, fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                voicings.forEach { voicing ->
                    val isSelected = voicing == selected
                    Button(
                        onClick = { onSelected(voicing) },
                        modifier = Modifier.widthIn(min = 116.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) Lime else Panel,
                            contentColor = if (isSelected) Ink else Cream,
                        ),
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                if (isSelected) {
                                    "Saved · ${voicing.positionLabel}"
                                } else {
                                    voicing.positionLabel
                                },
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                            Text(
                                voicing.fingering,
                                color = if (isSelected) Ink else Muted,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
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
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label.uppercase(), color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Box {
            Button(
                onClick = { expanded = true },
                modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
                colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Cream),
            ) {
                Text(value)
                Spacer(Modifier.width(16.dp))
                Text("v", color = Lime)
            }
            DropdownMenu(
                expanded = expanded,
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
