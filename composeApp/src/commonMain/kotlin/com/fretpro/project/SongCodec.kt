package com.fretpro.project

import com.fretpro.music.AccidentalStyle
import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.music.ScaleType

/**
 * A plain text format for a saved song. One record per line, with tab-separated fields:
 *
 *     fret-pro-song  1
 *     saved    <epoch milliseconds>      (optional)
 *     project  <id>  <title>
 *     section  <id>  <title>  <notes>
 *     scale    <root>  <type>  <style>  <notes>
 *     chord    <root>  <type>  <style>  <voicing>
 *     passage  <chord context>  <phrase>  <chord fields>  <scale fields>
 *
 * A scale, chord or passage line belongs to the section above it. Text fields escape
 * backslash, tab and line breaks. An empty notes or phrase field means none.
 * A scale stores "*" for the full scale, or the pitch classes the user kept.
 * A chord stores "-" for no voicing, or six frets from low to high ("x" is a muted string).
 */
private const val Header = "fret-pro-song"
private const val FormatVersion = 1
private const val FullScale = "*"
private const val NoVoicing = "-"

fun encodeSong(project: SongProject, savedAtMillis: Long? = null): String = buildString {
    line(Header, FormatVersion.toString())
    savedAtMillis?.let { line("saved", it.toString()) }
    line("project", project.id, project.title)
    project.sections.forEach { section ->
        line("section", section.id, section.title, section.notes.orEmpty())
        section.scale?.let { line("scale", *scaleFields(it)) }
        section.chords.forEach { line("chord", *chordFields(it)) }
        section.scaleRoadmap.forEach { passage ->
            line(
                "passage",
                passage.chordContext,
                passage.phrase.orEmpty(),
                *chordFields(passage.chord),
                *scaleFields(passage.scale),
            )
        }
    }
}

/** Returns null when [text] is not a song in a format this version can read. */
fun decodeSong(text: String): SongProject? = runCatching { decodeOrThrow(text) }.getOrNull()

/** The time of the last save, or null when the text does not record it. */
fun decodeSavedAt(text: String): Long? =
    records(text).firstOrNull { it.firstOrNull() == "saved" }?.getOrNull(1)?.toLongOrNull()

private fun records(text: String): List<List<String>> =
    text.lines().filter { it.isNotEmpty() }.map { line -> line.split('\t').map(::unescape) }

private fun decodeOrThrow(text: String): SongProject {
    val records = records(text).filterNot { it[0] == "saved" }
    val header = records.first()
    require(header[0] == Header && header[1].toInt() <= FormatVersion)
    val projectRecord = records[1]
    require(projectRecord[0] == "project")

    val sections = mutableListOf<SongSection>()
    fun updateLast(transform: (SongSection) -> SongSection) {
        sections[sections.lastIndex] = transform(sections.last())
    }
    records.drop(2).forEach { fields ->
        when (fields[0]) {
            "section" -> sections += SongSection(
                id = fields[1],
                title = fields[2],
                notes = fields.getOrNull(3)?.ifEmpty { null },
            )
            "scale" -> updateLast { it.copy(scale = parseScale(fields, 1)) }
            "chord" -> updateLast { it.copy(chords = it.chords + parseChord(fields, 1)) }
            "passage" -> updateLast {
                it.copy(
                    scaleRoadmap = it.scaleRoadmap + ScalePassage(
                        chordContext = fields[1],
                        phrase = fields[2].ifEmpty { null },
                        chord = parseChord(fields, 3),
                        scale = parseScale(fields, 7),
                    ),
                )
            }
            else -> error("Unknown record ${fields[0]}")
        }
    }
    return SongProject(id = projectRecord[1], title = projectRecord[2], sections = sections)
}

private fun scaleFields(scale: SavedScale): Array<String> = arrayOf(
    scale.root.name,
    scale.type.name,
    scale.accidentalStyle.name,
    scale.notes?.joinToString(",") { it.name } ?: FullScale,
)

private fun chordFields(chord: SavedChord): Array<String> = arrayOf(
    chord.root.name,
    chord.type.name,
    chord.accidentalStyle.name,
    chord.voicingFretsLowToHigh?.joinToString(",") { it?.toString() ?: "x" } ?: NoVoicing,
)

private fun parseScale(fields: List<String>, start: Int): SavedScale {
    val notes = fields[start + 3]
    return SavedScale(
        root = PitchClass.valueOf(fields[start]),
        type = ScaleType.valueOf(fields[start + 1]),
        accidentalStyle = AccidentalStyle.valueOf(fields[start + 2]),
        notes = when (notes) {
            FullScale -> null
            "" -> emptySet()
            else -> notes.split(',').map(PitchClass::valueOf).toSet()
        },
    )
}

private fun parseChord(fields: List<String>, start: Int): SavedChord {
    val voicing = fields[start + 3]
    return SavedChord(
        root = PitchClass.valueOf(fields[start]),
        type = ChordType.valueOf(fields[start + 1]),
        accidentalStyle = AccidentalStyle.valueOf(fields[start + 2]),
        voicingFretsLowToHigh = if (voicing == NoVoicing) {
            null
        } else {
            voicing.split(',').map { if (it == "x") null else it.toInt() }
        },
    )
}

private fun StringBuilder.line(vararg fields: String) {
    fields.joinTo(this, "\t", transform = ::escape)
    append('\n')
}

private fun escape(value: String): String = buildString {
    value.forEach { char ->
        when (char) {
            '\\' -> append("\\\\")
            '\t' -> append("\\t")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            else -> append(char)
        }
    }
}

private fun unescape(value: String): String = buildString {
    var index = 0
    while (index < value.length) {
        val char = value[index]
        if (char == '\\' && index + 1 < value.length) {
            when (value[index + 1]) {
                't' -> append('\t')
                'n' -> append('\n')
                'r' -> append('\r')
                else -> append(value[index + 1])
            }
            index += 2
        } else {
            append(char)
            index += 1
        }
    }
}
