package com.fretpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.fretpro.music.Fretboard
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleType

@Composable
fun FretProApp() {
    var root by remember { mutableStateOf(PitchClass.E) }
    var scaleType by remember { mutableStateOf(ScaleType.MINOR_PENTATONIC) }
    var showNoteNames by remember { mutableStateOf(true) }
    val scale = Scale(root, scaleType)
    val fretboard = remember { Fretboard() }

    FretProTheme {
        Surface(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Header()
                ControlBar(
                    root = root,
                    scaleType = scaleType,
                    showNoteNames = showNoteNames,
                    onRootChange = { root = it },
                    onScaleTypeChange = { scaleType = it },
                    onShowNoteNamesChange = { showNoteNames = it },
                )
                Surface(
                    modifier = Modifier.fillMaxWidth().weight(1f),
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
                                    text = "${root.displayName} ${scaleType.displayName}",
                                    color = Cream,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Standard tuning  ·  18 frets",
                                    color = Muted,
                                    fontSize = 13.sp,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            LegendDot(isRoot = true)
                            Text("Root", color = Muted, fontSize = 12.sp)
                            Spacer(Modifier.width(16.dp))
                            LegendDot(isRoot = false)
                            Text("Scale note", color = Muted, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(16.dp))
                        FretboardView(
                            fretboard = fretboard,
                            scale = scale,
                            showNoteNames = showNoteNames,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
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
            Text("See the whole neck.", color = Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(
            onClick = {},
            enabled = false,
        ) {
            Text("Export soon")
        }
    }
}

@Composable
private fun ControlBar(
    root: PitchClass,
    scaleType: ScaleType,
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
                value = root.displayName,
                values = PitchClass.entries,
                itemLabel = { it.displayName },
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
            Switch(
                checked = showNoteNames,
                onCheckedChange = onShowNoteNamesChange,
            )
        }
    }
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = Panel,
                    contentColor = Cream,
                ),
            ) {
                Text(value)
                Spacer(Modifier.width(16.dp))
                Text("⌄", color = Lime)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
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
            .then(
                if (isRoot) Modifier
                else Modifier.border(1.dp, Muted, CircleShape)
            ),
    )
}
