package com.fretpro.project

import com.fretpro.music.Chord
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleType

/**
 * The major key that has the same seven notes as this scale, or null.
 * F Dorian, Bb Mixolydian and C Aeolian all give Eb: they are Eb major from another start note.
 * A scale from another family, such as Lydian dominant, gives null.
 */
fun SavedScale.parentMajorKey(): PitchClass? {
    val scaleNotes = Scale(root, type).notes
    return PitchClass.entries.firstOrNull { key -> Scale(key, ScaleType.MAJOR).notes == scaleNotes }
}

/**
 * The key of the whole song: the major key that most passage scales belong to.
 * Blue Moon gives Eb. A song with no passages in a major key gives null.
 */
fun SongProject.songKey(): PitchClass? =
    sections.flatMap { it.scaleRoadmap }
        .mapNotNull { it.scale.parentMajorKey() }
        .groupingBy { it }.eachCount()
        .maxByOrNull { it.value }?.key

/** The key a section is in: the key of its own scale, or else the key of the song. */
fun SongSection.homeKey(song: SongProject): PitchClass? = scale?.parentMajorKey() ?: song.songKey()

/**
 * The chord notes that are not in [key] major, in chord order. An empty list means the chord is in the key.
 * Bb7 in Eb gives nothing. Eb7 in Eb gives Db.
 */
fun SavedChord.notesOutside(key: PitchClass): List<PitchClass> {
    val keyNotes = Scale(key, ScaleType.MAJOR).notes
    return Chord(root, type).notes.filterNot { it in keyNotes }
}
