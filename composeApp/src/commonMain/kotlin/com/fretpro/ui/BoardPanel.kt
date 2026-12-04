package com.fretpro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.fretpro.music.AccidentalStyle
import com.fretpro.music.ChordVoicing
import com.fretpro.music.Fretboard
import com.fretpro.music.HarmonyKind
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleMatch
import com.fretpro.music.VoicingPosition
import com.fretpro.print.NeckPrintJob
import com.fretpro.print.canPrintNeck
import com.fretpro.print.renderNeckPreview

@Composable
internal fun FretboardPanel(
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

    OutlinedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(if (compact) 16.dp else 22.dp)) {
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectionLabel,
                        style = if (phone) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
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
                        TextButton(onClick = onClearNotes) { Text("Clear") }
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
                    Text(boardCaption, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectionLabel,
                        style = MaterialTheme.typography.headlineSmall,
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
                        TextButton(onClick = onClearNotes) { Text("Clear") }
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
                    Text(boardCaption, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(if (phone) 8.dp else 12.dp))
            if (compact) {
                Text("Swipe sideways to explore the fretboard", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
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

/** The scale finder row takes the caption line. It is a little taller than the caption text. */
internal val ScaleFinderRowHeight = 26.dp

/** Fewer notes fit too many scales to be useful. */
internal const val MinNotesForScaleSearch = 3

/** Most matches the finder shows. */
internal const val MaxScaleMatches = 24

class ScaleFinderState(
    val picked: Set<PitchClass>,
    val matches: List<ScaleMatch>,
    /** The found scale the board shows, or null. */
    val shown: Scale?,
)

@Composable
internal fun ScaleFinderRow(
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
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (finder.matches.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            // The chips must fit the caption line, so they skip the 48 dp touch padding.
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
}

@Composable
internal fun ScaleMatchChip(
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
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.height(24.dp),
        shape = MaterialTheme.shapes.extraSmall,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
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
        label = {
            Text(name, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(4.dp))
            Text(
                extra,
                color = if (match.exact) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
            )
        },
    )
}

@Composable
internal fun PrintNeckButton(onClick: () -> Unit) {
    OutlinedIconButton(onClick = onClick) {
        Icon(FretProIcons.Print, contentDescription = "Print neck diagram", modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun PrintNeckDialog(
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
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
internal fun AddHarmonyIconButton(
    targetSectionTitle: String?,
    harmonyKind: HarmonyKind,
    onClick: () -> Unit,
) {
    val label = targetSectionTitle?.let {
        "Add ${harmonyKind.displayName.lowercase()} to $it"
    } ?: "Start a song & add ${harmonyKind.displayName.lowercase()}"

    FilledIconButton(onClick = onClick) {
        Icon(FretProIcons.Add, contentDescription = label)
    }
}

@Composable
internal fun FretboardLegend(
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
        Text("Root", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.width(16.dp))
        LegendDot(isRoot = false)
        Text(
            if (harmonyKind == HarmonyKind.CHORD) "Voicing" else "Scale note",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        if (harmonyKind == HarmonyKind.CHORD) {
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(12.dp)
                    .border(1.5.dp, Color(0xFF8A8E82), CircleShape),
            )
            Text("Scale", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
        if (upcomingPositions != null) {
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(11.dp)
                    .alpha(0.78f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary),
            )
            Text(
                upcomingLabel?.let { "Next · $it" } ?: "Next",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}


@Composable
internal fun LegendDot(isRoot: Boolean) {
    Box(
        modifier = Modifier
            .padding(end = 6.dp)
            .size(12.dp)
            .clip(CircleShape)
            .background(if (isRoot) MaterialTheme.colorScheme.primary else Steel)
            .then(if (isRoot) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)),
    )
}
