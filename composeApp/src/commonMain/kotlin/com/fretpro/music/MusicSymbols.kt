package com.fretpro.music

private val NoteFlat = Regex("""\b([A-G])b(?![a-z])""")
private val NoteSharp = Regex("""\b([A-G])#""")
private val DegreeFlat = Regex("""\bb(?=\d)""")
private val DegreeSharp = Regex("""#(?=\d)""")

/** Shows accidentals with the real signs: "Eb Dorian b2" becomes "E♭ Dorian ♭2". */
fun withAccidentalSigns(text: String): String = text
    .replace(NoteFlat, "$1♭")
    .replace(NoteSharp, "$1♯")
    .replace(DegreeFlat, "♭")
    .replace(DegreeSharp, "♯")
