package com.fretpro.training

import java.util.prefs.Preferences

private val trainingPreferences: Preferences =
    Preferences.userRoot().node("com/fretpro/training")

internal actual fun getTrainingPreference(key: String): String? =
    runCatching { trainingPreferences.get(key, null) }.getOrNull()

internal actual fun putTrainingPreference(key: String, value: String) {
    runCatching { trainingPreferences.put(key, value) }
}
