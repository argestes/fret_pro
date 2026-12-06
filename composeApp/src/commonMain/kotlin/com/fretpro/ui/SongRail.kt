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
import com.fretpro.project.SongProject
import com.fretpro.project.SongSection

@Composable
internal fun SectionCard(
    number: Int,
    section: SongSection,
    selected: Boolean,
    onClick: () -> Unit,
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
            // A roadmap section shows the chords of its passages, in order.
            val chordSymbols = if (section.scaleRoadmap.isNotEmpty()) {
                section.scaleRoadmap.map { it.chord.symbol }
            } else {
                section.chords.map { it.symbol }
            }
            if (chordSymbols.isEmpty()) {
                Text("Add chords to build a progression", color = Steel, fontSize = 11.sp)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    chordSymbols.forEach { symbol ->
                        HarmonyChip(label = symbol, highlighted = false)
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
) {
    // A label only: a tap passes through to the section card.
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(8.dp)),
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
