package com.fretpro.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fretpro.project.SavedSongEntry
import com.fretpro.project.SongProject
import com.fretpro.project.SongSection

/**
 * Collapses the arrangement bar when the main column scrolls down, and opens it again
 * when the user scrolls up past the top. Put it on the column before verticalScroll.
 */
@Composable
internal fun rememberCollapseOnScroll(
    collapsed: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
): NestedScrollConnection {
    val isCollapsed by rememberUpdatedState(collapsed)
    val setCollapsed by rememberUpdatedState(onCollapsedChange)
    return remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && !isCollapsed) {
                    setCollapsed(true)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f && isCollapsed) {
                    setCollapsed(false)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }
        }
    }
}

/** Every segment gets this weight on top of its item count. */
private const val SegmentBaseWeight = 4

/** The song at the top of the main column: the full card, or a thin strip of its sections. */
@Composable
internal fun ArrangementBar(
    project: SongProject?,
    activeSectionId: String?,
    collapsed: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
    onCreateProject: () -> Unit,
    onLoadTestCase: () -> Unit,
    onLoadSunnySide: () -> Unit,
    savedSongs: List<SavedSongEntry>,
    onOpenSavedSong: (String) -> Unit,
    onDeleteSavedSong: (SavedSongEntry) -> Unit,
    saveStatus: String,
    onShowScaleRoadmap: () -> Unit,
    onSectionSelected: (SongSection) -> Unit,
    onAddSection: () -> Unit,
    onRenameSection: (SongSection) -> Unit,
    onDeleteSection: (String) -> Unit,
    onMoveSection: (String, Int) -> Unit,
    onCloseProject: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    // A song with no sections has nothing to show in the strip.
    val showStrip = collapsed && project != null && project.sections.isNotEmpty()
    OutlinedCard(
        modifier = modifier,
        shape = if (showStrip) MaterialTheme.shapes.medium else MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        AnimatedContent(
            targetState = showStrip,
            transitionSpec = { fadeIn() togetherWith fadeOut() using SizeTransform(clip = true) },
            label = "arrangement",
        ) { strip ->
            if (strip && project != null) {
                SectionStrip(
                    project = project,
                    activeSectionId = activeSectionId,
                    onSectionSelected = onSectionSelected,
                    onExpand = { onCollapsedChange(false) },
                    onBack = onCloseProject,
                )
            } else {
                ArrangementCard(
                    project = project,
                    activeSectionId = activeSectionId,
                    onCollapse = { onCollapsedChange(true) },
                    onCreateProject = onCreateProject,
                    onLoadTestCase = onLoadTestCase,
                    onLoadSunnySide = onLoadSunnySide,
                    savedSongs = savedSongs,
                    onOpenSavedSong = onOpenSavedSong,
                    onDeleteSavedSong = onDeleteSavedSong,
                    saveStatus = saveStatus,
                    onShowScaleRoadmap = onShowScaleRoadmap,
                    onSectionSelected = onSectionSelected,
                    onAddSection = onAddSection,
                    onRenameSection = onRenameSection,
                    onDeleteSection = onDeleteSection,
                    onMoveSection = onMoveSection,
                    onCloseProject = onCloseProject,
                    compact = compact,
                )
            }
        }
    }
}

/**
 * The collapsed song: one segment for each section, in song order. A section with more chords
 * and scales gets a longer segment. A base length keeps the name of a short section readable. The segments before the active one stay tinted, so the
 * strip shows where the user is in the song. A tap on a segment selects that section.
 * A selection does not change the notes on the board.
 */
@Composable
internal fun SectionStrip(
    project: SongProject,
    activeSectionId: String?,
    onSectionSelected: (SongSection) -> Unit,
    onExpand: () -> Unit,
    onBack: () -> Unit,
) {
    val activeIndex = project.sections.indexOfFirst { it.id == activeSectionId }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(FretProIcons.ChevronLeft, contentDescription = "All songs")
        }
        Text(
            project.title,
            modifier = Modifier.widthIn(max = 220.dp),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(14.dp))
        Row(
            modifier = Modifier.weight(1f).height(28.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            project.sections.forEachIndexed { index, section ->
                val container = when {
                    index == activeIndex -> MaterialTheme.colorScheme.primary
                    index < activeIndex -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                }
                val content = when {
                    index == activeIndex -> MaterialTheme.colorScheme.onPrimary
                    index < activeIndex -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight((section.itemCount + SegmentBaseWeight).toFloat())
                        .fillMaxHeight()
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(container)
                        .clickable { onSectionSelected(section) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        section.title,
                        color = content,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (index == activeIndex) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        IconButton(onClick = onExpand) {
            Icon(FretProIcons.ChevronDown, contentDescription = "Show the arrangement")
        }
    }
}

/** The open song: its title and actions in one row, and its sections side by side. */
@Composable
internal fun ArrangementCard(
    project: SongProject?,
    activeSectionId: String?,
    onCollapse: () -> Unit,
    onCreateProject: () -> Unit,
    onLoadTestCase: () -> Unit,
    onLoadSunnySide: () -> Unit,
    savedSongs: List<SavedSongEntry>,
    onOpenSavedSong: (String) -> Unit,
    onDeleteSavedSong: (SavedSongEntry) -> Unit,
    saveStatus: String,
    onShowScaleRoadmap: () -> Unit,
    onSectionSelected: (SongSection) -> Unit,
    onAddSection: () -> Unit,
    onRenameSection: (SongSection) -> Unit,
    onDeleteSection: (String) -> Unit,
    onMoveSection: (String, Int) -> Unit,
    onCloseProject: () -> Unit,
    compact: Boolean,
) {
    Column(Modifier.fillMaxWidth().padding(if (compact) 16.dp else 18.dp)) {
        if (project == null) {
            SectionLabel("Arrangement")
            Spacer(Modifier.height(6.dp))
            Text("Build your song", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Create named sections, then collect scale context and chord progressions inside them.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(onClick = onCreateProject) { Text("Start a song") }
                OutlinedButton(onClick = onLoadTestCase) { Text("Load Blue Moon test case") }
                OutlinedButton(onClick = onLoadSunnySide) { Text("On the Sunny Side of the Street") }
            }
            if (savedSongs.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                SectionLabel("Saved on this device")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    savedSongs.forEach { entry ->
                        SavedSongCard(
                            entry = entry,
                            onOpen = { onOpenSavedSong(entry.id) },
                            onDelete = { onDeleteSavedSong(entry) },
                        )
                    }
                }
            }
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Back to the song list, like the home button of a document editor.
            IconButton(onClick = onCloseProject) {
                Icon(FretProIcons.ChevronLeft, contentDescription = "All songs")
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                SectionLabel("Arrangement")
                Text(
                    project.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${project.sections.size} ${if (project.sections.size == 1) "section" else "sections"}" +
                        "  ·  $saveStatus",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (project.sections.any { it.scaleRoadmap.isNotEmpty() }) {
                Button(
                    onClick = onShowScaleRoadmap,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Text("Show scale roadmap")
                }
                Spacer(Modifier.width(8.dp))
            }
            OutlinedButton(onClick = onAddSection) { Text("+ Section") }
            if (project.sections.isNotEmpty()) {
                IconButton(onClick = onCollapse) {
                    Icon(FretProIcons.ChevronUp, contentDescription = "Collapse the arrangement")
                }
            }
        }
        if (project.sections.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                project.sections.forEachIndexed { index, section ->
                    Box(Modifier.width(if (compact) 240.dp else 270.dp)) {
                        SectionCard(
                            number = index + 1,
                            section = section,
                            selected = section.id == activeSectionId,
                            onClick = { onSectionSelected(section) },
                            onRename = { onRenameSection(section) },
                            onDelete = { onDeleteSection(section.id) },
                            onMoveUp = { onMoveSection(section.id, -1) },
                            onMoveDown = { onMoveSection(section.id, 1) },
                            canMoveUp = index > 0,
                            canMoveDown = index < project.sections.lastIndex,
                        )
                    }
                }
            }
        }
    }
}

/** One saved song on the start card: a tap opens it, the cross deletes it. */
@Composable
private fun SavedSongCard(
    entry: SavedSongEntry,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    OutlinedCard(
        onClick = onOpen,
        modifier = Modifier.width(220.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${entry.sectionTitles.size} ${if (entry.sectionTitles.size == 1) "section" else "sections"}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(FretProIcons.Close, contentDescription = "Delete ${entry.title}")
            }
        }
    }
}
