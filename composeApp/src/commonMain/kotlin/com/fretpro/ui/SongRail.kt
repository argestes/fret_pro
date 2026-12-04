package com.fretpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fretpro.music.Chord
import com.fretpro.music.Scale
import com.fretpro.project.SavedChord
import com.fretpro.project.SavedScale
import com.fretpro.project.SongProject
import com.fretpro.project.SongSection

@Composable
internal fun ProjectRail(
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
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(if (compact) 16.dp else 18.dp)) {
            Text("ARRANGEMENT", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            if (project == null) {
                Text("Build your song", color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Create named sections, then collect scale context and chord progressions inside them.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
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
                        Text(project.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${project.sections.size} ${if (project.sections.size == 1) "section" else "sections"}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                    TextButton(onClick = onCloseProject) {
                        Text("Close", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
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
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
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
            Text("Changes stay local for now", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}

@Composable
internal fun SectionCard(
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
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        border = if (selected) {
            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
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
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        number.toString(),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    section.title,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (section.scaleRoadmap.isNotEmpty()) {
                        "${section.scaleRoadmap.size} scales"
                    } else {
                        "${section.itemCount} ${if (section.itemCount == 1) "item" else "items"}"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                color = if (section.scaleRoadmap.isNotEmpty() && selected) MaterialTheme.colorScheme.primary else Steel,
                fontSize = 11.sp,
            )

            Spacer(Modifier.height(8.dp))
            if (section.scaleRoadmap.isNotEmpty()) {
                Text(
                    "Chord-to-scale passages",
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
internal fun HarmonyChip(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
internal fun RailAction(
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
            destructive -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
    )
}
