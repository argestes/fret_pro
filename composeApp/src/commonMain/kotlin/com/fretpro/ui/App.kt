package com.fretpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.fretpro.music.Fretboard
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleType
import com.fretpro.project.SongProject
import com.fretpro.project.SongSection
import com.fretpro.project.append

private val DefaultRoot = PitchClass.parse("Eb")

@Composable
fun FretProApp() {
    var root by remember { mutableStateOf(DefaultRoot) }
    var scaleType by remember { mutableStateOf(ScaleType.NATURAL_MINOR) }
    var accidentalStyle by remember { mutableStateOf(AccidentalStyle.FLATS) }
    var showNoteNames by remember { mutableStateOf(true) }
    var project by remember { mutableStateOf<SongProject?>(null) }
    var activeSectionId by remember { mutableStateOf<String?>(null) }
    var showCreateProject by remember { mutableStateOf(false) }
    val scale = Scale(root, scaleType)
    val fretboard = remember { Fretboard() }

    fun addCurrentScaleToProject(existingProject: SongProject) {
        val position = existingProject.sections.size + 1
        val section = SongSection(
            id = "section-$position",
            title = "Section $position",
            root = root,
            scaleType = scaleType,
            accidentalStyle = accidentalStyle,
        )
        project = existingProject.append(section)
        activeSectionId = section.id
    }

    FretProTheme {
        Surface(Modifier.fillMaxSize()) {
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
                        onSectionSelected = { section ->
                            activeSectionId = section.id
                            root = section.root
                            scaleType = section.scaleType
                            accidentalStyle = section.accidentalStyle
                        },
                        modifier = Modifier.width(270.dp).fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ControlBar(
                            root = root,
                            scaleType = scaleType,
                            accidentalStyle = accidentalStyle,
                            showNoteNames = showNoteNames,
                            onRootChange = { root = it },
                            onScaleTypeChange = { scaleType = it },
                            onShowNoteNamesChange = { showNoteNames = it },
                        )
                        FretboardPanel(
                            fretboard = fretboard,
                            scale = scale,
                            showNoteNames = showNoteNames,
                            accidentalStyle = accidentalStyle,
                            onAddToProject = {
                                project?.let(::addCurrentScaleToProject)
                                    ?: run { showCreateProject = true }
                            },
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        )
                    }
                }
            }
        }

        if (showCreateProject) {
            CreateProjectDialog(
                scaleLabel = "${root.displayName(accidentalStyle)} ${scaleType.displayName}",
                onDismiss = { showCreateProject = false },
                onCreate = { title ->
                    val newProject = SongProject(id = "local-project", title = title)
                    addCurrentScaleToProject(newProject)
                    showCreateProject = false
                },
            )
        }
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Lime),
            contentAlignment = Alignment.Center,
        ) {
            Text("F", color = Ink, fontWeight = FontWeight.Black, fontSize = 22.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text("Fret Pro", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Build the song. Follow the changes.", color = Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = {}, enabled = false) {
            Text("Share soon")
        }
    }
}

@Composable
private fun ProjectRail(
    project: SongProject?,
    activeSectionId: String?,
    onCreateProject: () -> Unit,
    onSectionSelected: (SongSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = Panel,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text("SONG PROJECT", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            if (project == null) {
                Text("No project yet", color = Cream, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Turn the scale on the fretboard into the first section of a song.",
                    color = Muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(18.dp))
                OutlinedButton(
                    onClick = onCreateProject,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Create a project")
                }
                Spacer(Modifier.weight(1f))
            } else {
                Text(project.title, color = Cream, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "${project.sections.size} ${if (project.sections.size == 1) "section" else "sections"}",
                    color = Muted,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(18.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    project.sections.forEachIndexed { index, section ->
                        SectionCard(
                            number = index + 1,
                            section = section,
                            selected = section.id == activeSectionId,
                            onClick = { onSectionSelected(section) },
                        )
                    }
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
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(28.dp).clip(CircleShape)
                    .background(if (selected) Lime else Panel),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    number.toString(),
                    color = if (selected) Ink else Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(section.title, color = Cream, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                    "${section.root.displayName(section.accidentalStyle)} · ${section.scaleType.displayName}",
                    color = if (selected) Lime else Muted,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
private fun FretboardPanel(
    fretboard: Fretboard,
    scale: Scale,
    showNoteNames: Boolean,
    accidentalStyle: AccidentalStyle,
    onAddToProject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Panel,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "${scale.root.displayName(accidentalStyle)} ${scale.type.displayName}",
                        color = Cream,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("Standard tuning  ·  18 frets", color = Muted, fontSize = 13.sp)
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = onAddToProject) {
                    Text("Add this scale to project")
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                LegendDot(isRoot = true)
                Text("Root", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.width(16.dp))
                LegendDot(isRoot = false)
                Text("Scale note", color = Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            FretboardView(
                fretboard = fretboard,
                scale = scale,
                showNoteNames = showNoteNames,
                accidentalStyle = accidentalStyle,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun ControlBar(
    root: PitchClass,
    scaleType: ScaleType,
    accidentalStyle: AccidentalStyle,
    showNoteNames: Boolean,
    onRootChange: (PitchClass) -> Unit,
    onScaleTypeChange: (ScaleType) -> Unit,
    onShowNoteNamesChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PanelRaised,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LabeledDropdown(
                label = "Root",
                value = root.displayName(accidentalStyle),
                values = PitchClass.entries,
                itemLabel = { it.displayName(accidentalStyle) },
                onSelected = onRootChange,
            )
            LabeledDropdown(
                label = "Scale",
                value = scaleType.displayName,
                values = ScaleType.entries,
                itemLabel = { it.displayName },
                onSelected = onScaleTypeChange,
            )
            Spacer(Modifier.weight(1f))
            Text("Note names", color = Muted, fontSize = 13.sp)
            Switch(checked = showNoteNames, onCheckedChange = onShowNoteNamesChange)
        }
    }
}

@Composable
private fun CreateProjectDialog(
    scaleLabel: String,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start a song project") },
        text = {
            Column {
                Text("$scaleLabel will become Section 1. You can add and revisit scale changes as the song grows.")
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Project name") },
                    placeholder = { Text("Untitled song") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(title.trim().ifEmpty { "Untitled song" }) }) {
                Text("Create project & add")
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
private fun <T> LabeledDropdown(
    label: String,
    value: String,
    values: List<T>,
    itemLabel: (T) -> String,
    onSelected: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label.uppercase(), color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Box {
            Button(
                onClick = { expanded = true },
                colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Cream),
            ) {
                Text(value)
                Spacer(Modifier.width(16.dp))
                Text("v", color = Lime)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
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
