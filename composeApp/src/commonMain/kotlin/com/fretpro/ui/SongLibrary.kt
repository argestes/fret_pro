package com.fretpro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fretpro.project.SavedSongEntry
import com.fretpro.project.SongProject
import com.fretpro.project.chordSymbols
import com.fretpro.project.savedAgoLabel

private val SongCardWidth = 232.dp

/**
 * The Song tab before a song is open, like a document list: a button for a new song,
 * the example songs, and the songs saved on this device with the most recent save first.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SongLibrary(
    savedSongs: List<SavedSongEntry>,
    examples: List<SongProject>,
    onNewSong: () -> Unit,
    onOpenExample: (SongProject) -> Unit,
    onOpenSavedSong: (String) -> Unit,
    onDeleteSavedSong: (SavedSongEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Songs", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "A song keeps its sections, scales, chords and chord positions.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(onClick = onNewSong) {
                Icon(FretProIcons.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("New song")
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionLabel("Your songs")
        Spacer(Modifier.height(10.dp))
        if (savedSongs.isEmpty()) {
            Text(
                "No saved songs on this device. Start a new song, or open an example below and save it.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                savedSongs.forEach { entry ->
                    SongCard(
                        title = entry.title,
                        sectionTitles = entry.sectionTitles,
                        chordSymbols = entry.chordSymbols,
                        detail = savedAgoLabel(entry.savedAtMillis) ?: "Saved on this device",
                        onOpen = { onOpenSavedSong(entry.id) },
                        onDelete = { onDeleteSavedSong(entry) },
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        SectionLabel("Examples")
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            examples.forEach { example ->
                SongCard(
                    title = example.title,
                    sectionTitles = example.sections.map { it.title },
                    chordSymbols = example.chordSymbols(),
                    detail = "Example · opens as a new copy",
                    onOpen = { onOpenExample(example) },
                    onDelete = null,
                )
            }
        }
    }
}

/**
 * One song as a card. The top part is a small preview: the sections as a strip and the first chords.
 * The bottom part gives the title and a detail line. A delete button shows only when [onDelete] is set.
 */
@Composable
private fun SongCard(
    title: String,
    sectionTitles: List<String>,
    chordSymbols: List<String>,
    detail: String,
    onOpen: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    OutlinedCard(
        onClick = onOpen,
        modifier = Modifier.width(SongCardWidth),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(18.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (sectionTitles.isEmpty()) {
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    )
                }
                sectionTitles.forEachIndexed { index, section ->
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight().clip(MaterialTheme.shapes.extraSmall)
                            .background(
                                if (index == 0) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            section,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 3.dp),
                        )
                    }
                }
            }
            Text(
                chordSymbols.take(8).joinToString("  ").ifEmpty { "No chords yet" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(34.dp),
            )
        }
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(vertical = if (onDelete == null) 6.dp else 0.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    detail,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            onDelete?.let {
                IconButton(onClick = it) {
                    Icon(FretProIcons.Close, contentDescription = "Delete $title")
                }
            }
        }
    }
}
