package com.fretpro.training

import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass

private const val VoicingKeyPrefix = "fret-pro.training.voicing"

internal expect fun getTrainingPreference(key: String): String?
internal expect fun putTrainingPreference(key: String, value: String)

internal fun loadTrainingVoicing(
    root: PitchClass,
    type: ChordType,
): List<Int?>? = getTrainingPreference(voicingKey(root, type))
    ?.let(::decodeVoicing)

internal fun saveTrainingVoicing(
    root: PitchClass,
    type: ChordType,
    fretsLowToHigh: List<Int?>,
) {
    require(fretsLowToHigh.size == 6) {
        "A saved training voicing needs six string assignments."
    }
    putTrainingPreference(
        voicingKey(root, type),
        encodeVoicing(fretsLowToHigh),
    )
}

private fun voicingKey(root: PitchClass, type: ChordType): String =
    "$VoicingKeyPrefix.${root.name}.${type.name}"

internal fun encodeVoicing(fretsLowToHigh: List<Int?>): String =
    fretsLowToHigh.joinToString(",") { fret -> fret?.toString() ?: "x" }

internal fun decodeVoicing(value: String): List<Int?>? {
    val parts = value.split(",")
    if (parts.size != 6) return null

    return parts.map { part ->
        when {
            part == "x" -> null
            part.toIntOrNull()?.let { it >= 0 } == true -> part.toInt()
            else -> return null
        }
    }
}
