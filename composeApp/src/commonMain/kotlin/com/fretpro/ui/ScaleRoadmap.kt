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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedCard
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import com.fretpro.project.parentMajorKey
import com.fretpro.project.homeKey
import com.fretpro.project.notesOutside
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fretpro.music.AccidentalStyle
import com.fretpro.music.Chord
import com.fretpro.music.HarmonyKind
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.project.ScalePassage
import com.fretpro.project.SongProject
import com.fretpro.project.SongSection
import com.fretpro.project.TrainingRoadmap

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

/**
 * The editor of the selected section: its name, its chords with their scales, and a filter by key.
 * A tile shows a passage on the board. The cross on a tile removes it. "Add chord" adds one.
 */
@Composable
internal fun ScaleRoadmapPanel(
    project: SongProject,
    activeSectionId: String?,
    activePassageIndex: Int?,
    harmonyKind: HarmonyKind,
    onPassageSelected: (SongSection, Int, HarmonyKind) -> Unit,
    onRenameSection: (SongSection) -> Unit,
    onAddPassage: (SongSection) -> Unit,
    onRemovePassage: (SongSection, Int) -> Unit,
    onHide: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val activeSection = project.sections.firstOrNull { it.id == activeSectionId } ?: project.sections.firstOrNull()
    // One question per chord: are all its notes in the key of the section? The chips split on that.
    val homeKey = activeSection?.homeKey(project)
    val keyStyle = activeSection?.scale?.accidentalStyle
        ?: activeSection?.scaleRoadmap?.firstOrNull()?.scale?.accidentalStyle
        ?: AccidentalStyle.FLATS
    val outsideNotes: List<List<PitchClass>> = remember(activeSection, homeKey) {
        activeSection?.scaleRoadmap?.map { passage -> homeKey?.let { passage.chord.notesOutside(it) }.orEmpty() }.orEmpty()
    }
    val inKey = outsideNotes.indices.filter { outsideNotes[it].isEmpty() }
    val outside = outsideNotes.indices.filter { outsideNotes[it].isNotEmpty() }
    // The chips only mark chords. Every chord stays in song order, so the training progression does not change.
    var keyFilter by remember(activeSection?.id) { mutableStateOf(KeyFilter.ALL) }
    // The chips show only when the section has chords on both sides of the key. Without the chips,
    // an old filter could dim every tile with no way to reset it, so all chords stay marked.
    val showKeyChips = homeKey != null && inKey.isNotEmpty() && outside.isNotEmpty()
    val markedPassages = when (if (showKeyChips) keyFilter else KeyFilter.ALL) {
        KeyFilter.ALL -> outsideNotes.indices.toSet()
        KeyFilter.IN_KEY -> inKey.toSet()
        KeyFilter.OUTSIDE -> outside.toSet()
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(if (compact) 16.dp else 22.dp)) {
            if (activeSection == null) {
                Text("Add a section to start this song.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            val position = project.sections.indexOf(activeSection) + 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        activeSection.title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = if (compact) 22.sp else 26.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    val changes = activeSection.scaleRoadmap.size
                    Text(
                        "${project.title}  ·  section $position of ${project.sections.size}  ·  " +
                            "$changes ${if (changes == 1) "chord" else "chords"}" +
                            (activeSection.scale?.let { "  ·  ${it.label}" } ?: ""),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                }
                TextButton(onClick = { onRenameSection(activeSection) }) { Text("Rename") }
                Spacer(Modifier.width(4.dp))
                OutlinedButton(onClick = onHide) { Text("Hide") }
            }

            if (showKeyChips && homeKey != null) {
                val keyName = "${homeKey.displayName(keyStyle)} major"
                Spacer(Modifier.height(12.dp))
                SectionLabel("Key of this section: $keyName")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KeyChip("All  ·  ${outsideNotes.size}", keyFilter == KeyFilter.ALL) { keyFilter = KeyFilter.ALL }
                    KeyChip("In $keyName  ·  ${inKey.size}", keyFilter == KeyFilter.IN_KEY) { keyFilter = KeyFilter.IN_KEY }
                    KeyChip("Outside the key  ·  ${outside.size}", keyFilter == KeyFilter.OUTSIDE) {
                        keyFilter = KeyFilter.OUTSIDE
                    }
                }
            }

            if (activeSection.scaleRoadmap.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                SectionLabel("Show on fretboard")
                Spacer(Modifier.height(6.dp))
                SegmentedChoice(
                    options = HarmonyKind.entries,
                    selected = harmonyKind,
                    label = { if (it == HarmonyKind.SCALE) "Playable scales" else "Chord voicings" },
                    onSelected = { kind ->
                        val index = (activePassageIndex ?: 0).coerceIn(activeSection.scaleRoadmap.indices)
                        onPassageSelected(activeSection, index, kind)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel(
                if (activeSection.scaleRoadmap.isEmpty()) {
                    "No chords yet  ·  add the first one"
                } else if (harmonyKind == HarmonyKind.SCALE) {
                    "Chord > playable scale"
                } else {
                    "Select a chord shape"
                },
            )
            Spacer(Modifier.height(8.dp))
            val tileWidth = if (compact) 154.dp else 174.dp
            val rowScroll = rememberScrollState()
            val tileStepPx = with(LocalDensity.current) { (tileWidth + 8.dp).roundToPx() }
            // The training progression moves the active chord. Keep its tile on the screen, with one tile before it.
            LaunchedEffect(activeSection.id, activePassageIndex) {
                val index = activePassageIndex ?: return@LaunchedEffect
                rowScroll.animateScrollTo(((index - 1).coerceAtLeast(0) * tileStepPx).coerceAtMost(rowScroll.maxValue))
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rowScroll),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                activeSection.scaleRoadmap.indices.forEach { index ->
                    ScalePassageCard(
                        passage = activeSection.scaleRoadmap[index],
                        harmonyKind = harmonyKind,
                        selected = index == activePassageIndex,
                        onClick = { onPassageSelected(activeSection, index, harmonyKind) },
                        onRemove = { onRemovePassage(activeSection, index) },
                        outsideNote = homeKey?.let { key ->
                            outsideNotes[index].takeIf { it.isNotEmpty() }?.let { notes ->
                                notes.joinToString(" ") { it.displayName(keyStyle) } +
                                    " not in ${key.displayName(keyStyle)} major"
                            }
                        },
                        modifier = Modifier.width(tileWidth).alpha(if (index in markedPassages) 1f else 0.35f),
                    )
                }
                AddPassageTile(onClick = { onAddPassage(activeSection) }, modifier = Modifier.width(tileWidth))
            }
        }
    }
}

/** The last tile of the row: it opens the dialog that adds a chord to the section. */
@Composable
private fun AddPassageTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier.height(96.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(FretProIcons.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text("Add chord", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** A filter chip for one key of the section, in the colors of the section chips. */
@Composable
private fun KeyChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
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

@Composable
internal fun ScalePassageCard(
    passage: ScalePassage,
    harmonyKind: HarmonyKind,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
    /** For a chord outside the key: the notes that leave it, as "Db not in Eb major". */
    outsideNote: String? = null,
) {
    Surface(
        modifier = modifier.height(96.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                onRemove?.let {
                    Icon(
                        FretProIcons.Close,
                        contentDescription = "Remove this chord",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).clickable(onClick = it),
                    )
                }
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
            outsideNote?.let { note ->
                Text(
                    note,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Which chords of the section the key chips show. */
private enum class KeyFilter { ALL, IN_KEY, OUTSIDE }


@Composable
internal fun RoadmapTrainingNavigator(
    roadmap: TrainingRoadmap,
    activeIndex: Int,
    onSelected: (Int) -> Unit,
) {
    val steps = roadmap.steps
    val previousIndex = roadmap.previousIndex(activeIndex)
    val nextIndex = roadmap.nextIndex(activeIndex)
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
