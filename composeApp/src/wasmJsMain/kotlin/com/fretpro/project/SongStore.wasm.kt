package com.fretpro.project

import kotlinx.browser.localStorage

private const val KeyPrefix = "fret-pro.song."

internal actual fun savedSongIds(): List<String> = runCatching {
    (0 until localStorage.length)
        .mapNotNull { index -> localStorage.key(index) }
        .filter { it.startsWith(KeyPrefix) }
        .map { it.removePrefix(KeyPrefix) }
}.getOrDefault(emptyList())

internal actual fun readSavedSong(id: String): String? =
    runCatching { localStorage.getItem(KeyPrefix + id) }.getOrNull()

internal actual fun writeSavedSong(id: String, text: String): Boolean =
    runCatching { localStorage.setItem(KeyPrefix + id, text) }.isSuccess

internal actual fun deleteSavedSong(id: String) {
    runCatching { localStorage.removeItem(KeyPrefix + id) }
}
