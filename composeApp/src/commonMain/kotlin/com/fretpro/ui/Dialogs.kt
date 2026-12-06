package com.fretpro.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fretpro.project.SavedChord
import com.fretpro.music.symbol
import com.fretpro.music.relatedScaleType
import com.fretpro.music.ScaleType
import com.fretpro.music.Scale
import com.fretpro.music.PitchClass
import com.fretpro.music.ChordType
import com.fretpro.music.Chord
import com.fretpro.music.AccidentalStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement

@Composable
internal fun CreateProjectDialog(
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
internal fun SectionNameDialog(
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

/**
 * Adds a chord to a section. The scale list holds only the scales that contain every chord note,
 * and it starts on the usual scale for the chord. The dialog opens on the chord of the board.
 */
@Composable
internal fun AddPassageDialog(
    sectionTitle: String,
    initialRoot: PitchClass,
    initialChordType: ChordType,
    accidentalStyle: AccidentalStyle,
    onDismiss: () -> Unit,
    onAdd: (SavedChord, ScaleType) -> Unit,
) {
    var root by remember { mutableStateOf(initialRoot) }
    var chordType by remember { mutableStateOf(initialChordType) }
    val fittingScales = remember(root, chordType) {
        val chordNotes = Chord(root, chordType).notes
        ScaleType.entries.filter { Scale(root, it).notes.containsAll(chordNotes) }
    }
    var scaleType by remember(root, chordType) {
        mutableStateOf(chordType.relatedScaleType()?.takeIf { it in fittingScales } ?: fittingScales.firstOrNull())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a chord to $sectionTitle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledDropdown(
                        label = "Root",
                        value = root.displayName(accidentalStyle),
                        values = PitchClass.entries,
                        itemLabel = { it.displayName(accidentalStyle) },
                        onSelected = { root = it },
                        modifier = Modifier.width(110.dp),
                    )
                    LabeledDropdown(
                        label = "Chord",
                        value = chordType.displayName,
                        values = ChordType.entries,
                        itemLabel = { it.displayName },
                        onSelected = { chordType = it },
                        modifier = Modifier.weight(1f),
                    )
                }
                LabeledDropdown(
                    label = "Scale over the chord",
                    value = scaleType?.let { "${root.displayName(accidentalStyle)} ${it.displayName}" } ?: "No scale fits",
                    values = fittingScales,
                    itemLabel = { "${root.displayName(accidentalStyle)} ${it.displayName}" },
                    itemGroup = { it.family },
                    onSelected = { scaleType = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "${fittingScales.size} scales contain every note of ${chordType.symbol(root, accidentalStyle)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                enabled = scaleType != null,
                onClick = { scaleType?.let { onAdd(SavedChord(root, chordType, accidentalStyle), it) } },
            ) { Text("Add chord") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
