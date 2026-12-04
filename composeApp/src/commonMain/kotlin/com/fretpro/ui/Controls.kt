package com.fretpro.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fretpro.music.AccidentalStyle
import com.fretpro.music.ChordType
import com.fretpro.music.ChordVoicing
import com.fretpro.music.HarmonyKind
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType
import com.fretpro.music.scaleMatches

@Composable
internal fun VoicingSelector(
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

    OutlinedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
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
                Icon(FretProIcons.ChevronLeft, contentDescription = "Previous voicing", tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                current.positionLabel,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            IconButton(
                onClick = { step(1) },
                enabled = voicings.size > 1,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(FretProIcons.ChevronRight, contentDescription = "Next voicing", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

internal data class HarmonyOption(
    val label: String,
    val scaleType: ScaleType? = null,
    val chordType: ChordType? = null,
)

/** A small caps caption above a control. */
@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
    )
}

/** A Material 3 segmented button row: one choice from a few options. */
@Composable
internal fun <T> SegmentedChoice(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelected(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    activeBorderColor = MaterialTheme.colorScheme.outline,
                    inactiveContainerColor = Color.Transparent,
                    inactiveBorderColor = MaterialTheme.colorScheme.outline,
                ),
                label = { Text(label(option), maxLines = 1) },
            )
        }
    }
}

@Composable
internal fun HarmonyKindSelector(
    selected: HarmonyKind,
    onSelected: (HarmonyKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        SectionLabel("Explore")
        Spacer(Modifier.height(4.dp))
        SegmentedChoice(
            options = HarmonyKind.entries,
            selected = selected,
            label = { it.displayName },
            onSelected = onSelected,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun ControlBar(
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
    @Composable
    fun RootPicker(modifier: Modifier) = LabeledDropdown(
        label = "Root",
        value = root.displayName(accidentalStyle),
        values = PitchClass.entries,
        itemLabel = { it.displayName(accidentalStyle) },
        onSelected = onRootChange,
        modifier = modifier,
    )

    @Composable
    fun HarmonyPicker(modifier: Modifier) = LabeledDropdown(
        label = harmonyKind.displayName,
        value = if (harmonyKind == HarmonyKind.SCALE) scaleType.displayName else chordType.displayName,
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
        modifier = modifier,
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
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
                    RootPicker(Modifier.weight(0.38f))
                    HarmonyPicker(Modifier.weight(0.62f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        SectionLabel("Note names")
                        Text(
                            if (showNoteNames) "Labels are visible" else "Tap to show labels",
                            style = MaterialTheme.typography.bodyMedium,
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
                SegmentedChoice(
                    options = HarmonyKind.entries,
                    selected = harmonyKind,
                    label = { it.displayName },
                    onSelected = onHarmonyKindChange,
                    modifier = Modifier.width(220.dp),
                )
                RootPicker(Modifier.width(112.dp))
                HarmonyPicker(Modifier.width(260.dp))
                Spacer(Modifier.weight(1f))
                Text(
                    "Note names",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(checked = showNoteNames, onCheckedChange = onShowNoteNamesChange)
            }
        }
    }
}

/**
 * A Material 3 exposed dropdown. With [searchable], a tap opens a search dialog in place of the menu,
 * because the scale list is too long to scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> LabeledDropdown(
    label: String,
    value: String,
    values: List<T>,
    itemLabel: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    searchable: Boolean = false,
    itemGroup: (T) -> String = { "" },
    matches: (T, String) -> Boolean = { _, _ -> true },
) {
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = {
            query = ""
            expanded = it
        },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded && !searchable,
            onDismissRequest = { expanded = false },
        ) {
            values.forEach { item ->
                DropdownMenuItem(
                    text = { Text(itemLabel(item)) },
                    onClick = {
                        onSelected(item)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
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
                            Text(
                                group,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                            )
                            items.forEach { item ->
                                ListItem(
                                    headlineContent = { Text(itemLabel(item)) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable {
                                        onSelected(item)
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { expanded = false }) { Text("Close") } },
        )
    }
}
