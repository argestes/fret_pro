package com.fretpro.music

private fun normalized(text: String): String = text.lowercase().filter { it.isLetterOrDigit() }

fun scaleMatches(scale: ScaleType, query: String): Boolean {
    val needle = normalized(query)
    if (needle.isEmpty()) return true
    val candidates = listOf(scale.displayName, scale.family) +
        scale.displayName.split(' ', '(', ')')
    return candidates.any { candidate ->
        val text = normalized(candidate)
        if (text.contains(needle)) return@any true
        var matched = 0
        for (letter in text) {
            if (matched < needle.length && letter == needle[matched]) matched++
        }
        if (matched == needle.length) return@any true
        if (needle.length < 4) return@any false
        var previous = IntArray(text.length + 1) { it }
        needle.forEachIndexed { i, left ->
            val current = IntArray(text.length + 1)
            current[0] = i + 1
            text.forEachIndexed { j, right ->
                current[j + 1] = minOf(current[j] + 1, previous[j + 1] + 1,
                    previous[j] + if (left == right) 0 else 1)
            }
            previous = current
        }
        previous.last() <= if (needle.length >= 7) 2 else 1
    }
}
