package com.fretpro.project

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType

/**
 * Immutable shared contracts for the song-project UI.
 *
 * Persistence and sync deliberately live outside these types so they can be
 * reused by desktop, web, and a future save-and-sync client.
 */
data class SongProject(
    val id: String,
    val title: String,
    val sections: List<SongSection> = emptyList(),
)

data class SongSection(
    val id: String,
    val title: String,
    val root: PitchClass,
    val scaleType: ScaleType,
    val accidentalStyle: AccidentalStyle = AccidentalStyle.SHARPS,
    val notes: String? = null,
)

fun SongProject.append(section: SongSection): SongProject =
    copy(sections = sections + section)
