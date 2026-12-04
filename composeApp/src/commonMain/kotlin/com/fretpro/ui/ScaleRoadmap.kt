package com.fretpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fretpro.music.Chord
import com.fretpro.music.HarmonyKind
import com.fretpro.music.Scale
import com.fretpro.project.ScalePassage
import com.fretpro.project.SongProject
import com.fretpro.project.SongSection

@Composable
internal fun HiddenRoadmapBar(
    title: String,
    onShow: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            Text("Scale roadmap hidden", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = onShow) { Text("Show", color = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
internal fun ScaleRoadmapPanel(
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
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(if (compact) 16.dp else 22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        project.title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = if (compact) 22.sp else 26.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Scales + chord voicings · melody omitted",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    FilterChip(
                        selected = selected,
                        onClick = { onPassageSelected(section, 0, harmonyKind) },
                        label = { Text("${section.title}  ·  ${section.scaleRoadmap.size} changes") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                            selectedBorderWidth = 1.dp,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "SHOW ON FRETBOARD",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            SegmentedChoice(
                options = HarmonyKind.entries,
                selected = harmonyKind,
                label = { if (it == HarmonyKind.SCALE) "Playable scales" else "Chord voicings" },
                onSelected = { kind ->
                    activeSection?.let { section ->
                        val index = (activePassageIndex ?: 0).coerceIn(section.scaleRoadmap.indices)
                        onPassageSelected(section, index, kind)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                activeSection?.let {
                    if (harmonyKind == HarmonyKind.SCALE) {
                        "SECTION ${it.title}  ·  CHORD CONTEXT > PLAYABLE SCALE"
                    } else {
                        "SECTION ${it.title}  ·  SELECT A CHORD SHAPE"
                    }
                } ?: "NO SCALE ROADMAP",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
internal fun ScalePassageCard(
    passage: ScalePassage,
    harmonyKind: HarmonyKind,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(88.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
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
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        color = MaterialTheme.colorScheme.primary,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 18.sp,
            )
        }
    }
}


@Composable
internal fun RoadmapTrainingNavigator(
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
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "Training progression  ·  ${current.section.title}  ·  " +
                    "${activeIndex + 1} of ${steps.size}  ·  ${current.passage.chordContext}",
                color = MaterialTheme.colorScheme.onSurface,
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
