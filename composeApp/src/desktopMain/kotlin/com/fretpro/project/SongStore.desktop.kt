package com.fretpro.project

import java.io.File

private const val Extension = "fretsong"

/** ~/.fretpro/songs, one file for each song. */
private val songsDirectory: File =
    File(System.getProperty("user.home"), ".fretpro/songs")

/** A song id becomes a file name, so keep only safe characters. */
private fun songFile(id: String): File =
    File(songsDirectory, id.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".$Extension")

internal actual fun savedSongIds(): List<String> =
    songsDirectory.listFiles { file -> file.extension == Extension }
        ?.mapNotNull { file -> runCatching { decodeSong(file.readText())?.id }.getOrNull() }
        .orEmpty()

internal actual fun readSavedSong(id: String): String? =
    runCatching { songFile(id).takeIf(File::exists)?.readText() }.getOrNull()

internal actual fun writeSavedSong(id: String, text: String): Boolean = runCatching {
    songsDirectory.mkdirs()
    // Write a temporary file first, so a failed write does not destroy the last save.
    val target = songFile(id)
    val temporary = File(songsDirectory, target.name + ".tmp")
    temporary.writeText(text)
    if (!temporary.renameTo(target)) {
        target.delete()
        check(temporary.renameTo(target))
    }
}.isSuccess

internal actual fun deleteSavedSong(id: String) {
    runCatching { songFile(id).delete() }
}
