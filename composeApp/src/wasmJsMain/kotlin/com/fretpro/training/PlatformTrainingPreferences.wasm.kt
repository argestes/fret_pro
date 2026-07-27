package com.fretpro.training

import kotlinx.browser.localStorage

internal actual fun getTrainingPreference(key: String): String? =
    runCatching { localStorage.getItem(key) }.getOrNull()

internal actual fun putTrainingPreference(key: String, value: String) {
    runCatching { localStorage.setItem(key, value) }
}
