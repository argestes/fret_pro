package com.fretpro.project

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** The raw storage on this device: a file for each song on desktop, localStorage in the browser. */
internal expect fun savedSongIds(): List<String>
internal expect fun readSavedSong(id: String): String?
internal expect fun writeSavedSong(id: String, text: String): Boolean
internal expect fun deleteSavedSong(id: String)

/** A song saved on this device, as the song list shows it. */
data class SavedSongEntry(
    val id: String,
    val title: String,
    val sectionTitles: List<String>,
    val chordSymbols: List<String>,
    /** Null for a song that an older version saved. */
    val savedAtMillis: Long?,
)

/** Songs that are saved on this device. Songs on a server come later. */
object SongStore {
    /** The most recent save first, like a document list. */
    fun list(): List<SavedSongEntry> = savedSongIds()
        .mapNotNull { id ->
            val text = readSavedSong(id) ?: return@mapNotNull null
            val song = decodeSong(text) ?: return@mapNotNull null
            SavedSongEntry(
                id = song.id,
                title = song.title,
                sectionTitles = song.sections.map { it.title },
                chordSymbols = song.chordSymbols(),
                savedAtMillis = decodeSavedAt(text),
            )
        }
        .sortedWith(compareByDescending<SavedSongEntry> { it.savedAtMillis ?: 0L }.thenBy { it.title.lowercase() })

    fun load(id: String): SongProject? = readSavedSong(id)?.let(::decodeSong)

    /** Returns false when the device refuses the write. */
    @OptIn(ExperimentalTime::class)
    fun save(project: SongProject): Boolean =
        writeSavedSong(project.id, encodeSong(project, Clock.System.now().toEpochMilliseconds()))

    fun delete(id: String) = deleteSavedSong(id)
}

/** The chord symbols of a song in order: the section chords, then the roadmap chords. */
fun SongProject.chordSymbols(): List<String> = sections.flatMap { section ->
    section.chords.map { it.symbol } + section.scaleRoadmap.map { it.chord.symbol }
}

/** "Saved today", "Saved yesterday", "Saved 3 days ago", or "Saved 2 weeks ago". */
@OptIn(ExperimentalTime::class)
fun savedAgoLabel(savedAtMillis: Long?, nowMillis: Long = Clock.System.now().toEpochMilliseconds()): String? {
    savedAtMillis ?: return null
    val days = ((nowMillis - savedAtMillis) / 86_400_000L).coerceAtLeast(0)
    return when {
        days == 0L -> "Saved today"
        days == 1L -> "Saved yesterday"
        days < 14L -> "Saved $days days ago"
        days < 60L -> "Saved ${days / 7} weeks ago"
        else -> "Saved ${days / 30} months ago"
    }
}
