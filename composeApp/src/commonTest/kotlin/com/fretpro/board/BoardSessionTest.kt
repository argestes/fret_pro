package com.fretpro.board

import com.fretpro.music.ChordType
import com.fretpro.music.ChordVoicingGenerator
import com.fretpro.music.Chord
import com.fretpro.music.Fretboard
import com.fretpro.music.HarmonyKind
import com.fretpro.music.PitchClass
import com.fretpro.music.Scale
import com.fretpro.music.ScaleType
import com.fretpro.project.SavedChord
import com.fretpro.project.SavedScale
import com.fretpro.project.ScalePassage
import com.fretpro.project.SongProject
import com.fretpro.project.SongSection
import com.fretpro.training.VoicingPreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class InMemoryVoicingPreferences : VoicingPreferences {
    val saved = mutableMapOf<Pair<PitchClass, ChordType>, List<Int?>>()

    override fun load(root: PitchClass, type: ChordType): List<Int?>? = saved[root to type]

    override fun save(root: PitchClass, type: ChordType, fretsLowToHigh: List<Int?>) {
        saved[root to type] = fretsLowToHigh
    }
}

class BoardSessionTest {
    private val fretboard = Fretboard()
    private val prefs = InMemoryVoicingPreferences()

    private fun cMajorVoicings() =
        ChordVoicingGenerator.generate(fretboard, Chord(PitchClass.C, ChordType.MAJOR))

    private fun chordSession() = BoardSession()
        .pickRoot(PitchClass.C)
        .pickChordType(ChordType.MAJOR)
        .pickHarmonyKind(HarmonyKind.CHORD)

    @Test
    fun aNewRootOrScaleTypeClearsThePickedNotesAndStopsThePreview() {
        val previewing = BoardSession().loadScale(
            SavedScale(PitchClass.C, ScaleType.MAJOR, notes = setOf(PitchClass.C, PitchClass.E, PitchClass.G)),
        )
        assertTrue(previewing.previewingMatch)

        val newRoot = previewing.pickRoot(PitchClass.D)
        assertNull(newRoot.editedNotes)
        assertFalse(newRoot.previewingMatch)

        val newType = previewing.pickScaleType(ScaleType.DORIAN)
        assertNull(newType.editedNotes)
        assertFalse(newType.previewingMatch)
    }

    @Test
    fun scaleTypeAndChordTypeKeepEachOtherRelated() {
        val session = BoardSession().pickScaleType(ScaleType.MAJOR)
        assertEquals(ChordType.MAJOR, session.chordType)

        val minor = session.pickChordType(ChordType.MINOR)
        assertEquals(ScaleType.NATURAL_MINOR, minor.scaleType)
    }

    @Test
    fun theFirstTapOnAPlainScaleRemovesOnlyThatNote() {
        val session = BoardSession().pickRoot(PitchClass.C).pickScaleType(ScaleType.MAJOR)

        val tapped = session.toggleNote(PitchClass.E)

        assertEquals(Scale(PitchClass.C, ScaleType.MAJOR).notes - PitchClass.E, tapped.editedNotes)
        assertEquals(tapped.editedNotes, tapped.view(fretboard, prefs).highlightedNotes)
    }

    @Test
    fun aNoteOutsideTheShownScaleStopsThePreview() {
        val previewing = BoardSession().loadScale(
            SavedScale(PitchClass.C, ScaleType.MAJOR, notes = setOf(PitchClass.C, PitchClass.E, PitchClass.G)),
        )

        val inside = previewing.toggleNote(PitchClass.A)
        assertTrue(inside.previewingMatch)
        assertEquals(setOf(PitchClass.C, PitchClass.E, PitchClass.G, PitchClass.A), inside.editedNotes)

        val outside = previewing.toggleNote(PitchClass.parse("F#"))
        assertFalse(outside.previewingMatch)
    }

    @Test
    fun showMatchKeepsThePickedNotesAndChangesRootAndType() {
        val picked = setOf(PitchClass.D, PitchClass.F, PitchClass.A)
        val session = BoardSession().clearNotes()
            .toggleNote(PitchClass.D).toggleNote(PitchClass.F).toggleNote(PitchClass.A)

        val shown = session.showMatch(Scale(PitchClass.D, ScaleType.DORIAN))

        assertEquals(picked, shown.editedNotes)
        assertEquals(PitchClass.D, shown.root)
        assertEquals(ScaleType.DORIAN, shown.scaleType)
        assertTrue(shown.previewingMatch)
        assertTrue(shown.view(fretboard, prefs).showingMatch)
    }

    @Test
    fun theVoicingComesFromTheOverrideThenThePreferenceThenTheFirstVoicing() {
        val voicings = cMajorVoicings()
        assertTrue(voicings.size >= 3)

        assertEquals(voicings.first(), chordSession().view(fretboard, prefs).selectedVoicing)

        prefs.save(PitchClass.C, ChordType.MAJOR, voicings[1].fretsLowToHigh)
        assertEquals(voicings[1], chordSession().view(fretboard, prefs).selectedVoicing)

        val overridden = chordSession().selectVoicing(voicings[2].fretsLowToHigh)
        assertEquals(voicings[2], overridden.view(fretboard, prefs).selectedVoicing)

        // A new root drops the override, so C major shows the preference again.
        assertEquals(voicings[1], overridden.pickRoot(PitchClass.D).pickRoot(PitchClass.C).view(fretboard, prefs).selectedVoicing)
    }

    @Test
    fun selectSectionLoadsTheSavedScaleThenThePassageScaleThenTheLastChord() {
        val savedScale = SavedScale(PitchClass.E, ScaleType.NATURAL_MINOR)
        val passage = ScalePassage("G", SavedChord(PitchClass.G, ChordType.MAJOR), SavedScale(PitchClass.G, ScaleType.MAJOR))
        val lastChord = SavedChord(PitchClass.A, ChordType.MINOR)

        val withScale = BoardSession().selectSection(
            SongSection("a", "A", scale = savedScale, scaleRoadmap = listOf(passage)),
        )
        assertEquals(PitchClass.E, withScale.root)
        assertEquals(HarmonyKind.SCALE, withScale.harmonyKind)
        assertEquals(PassageRef("a", 0), withScale.activePassage)

        val withPassage = BoardSession().selectSection(SongSection("b", "B", scaleRoadmap = listOf(passage)))
        assertEquals(PitchClass.G, withPassage.root)
        assertEquals(ScaleType.MAJOR, withPassage.scaleType)

        val withChords = BoardSession().selectSection(
            SongSection("c", "C", chords = listOf(SavedChord(PitchClass.F, ChordType.MAJOR), lastChord)),
        )
        assertEquals(PitchClass.A, withChords.root)
        assertEquals(HarmonyKind.CHORD, withChords.harmonyKind)
        assertNull(withChords.activePassage)
        assertEquals("c", withChords.activeSectionId)
    }

    @Test
    fun addCurrentHarmonyAsksForAProjectThenASectionThenAppendsTheChordAsAPassage() {
        val voicing = cMajorVoicings()[1].fretsLowToHigh

        assertIs<AddHarmonyResult.NeedsProject>(chordSession().addCurrentHarmony(voicing))

        val empty = chordSession().loadSong(SongProject("song", "Song"))
        assertIs<AddHarmonyResult.NeedsSection>(empty.addCurrentHarmony(voicing))

        val withSection = chordSession().loadSong(SongProject("song", "Song", listOf(SongSection("verse", "Verse"))))
        val added = assertIs<AddHarmonyResult.Added>(withSection.addCurrentHarmony(voicing))
        val passage = added.session.project!!.sections.single().scaleRoadmap.single()
        val chord = passage.chord
        assertEquals(SavedScale(PitchClass.C, ScaleType.MAJOR, chord.accidentalStyle), passage.scale)
        assertEquals(PitchClass.C, chord.root)
        assertEquals(ChordType.MAJOR, chord.type)
        assertEquals(voicing, chord.voicingFretsLowToHigh)
        assertEquals("verse", added.session.activeSectionId)
    }

    @Test
    fun deletingTheActiveSectionSelectsTheFirstRemainingSection() {
        val intro = SongSection("intro", "Intro", scale = SavedScale(PitchClass.D, ScaleType.DORIAN))
        val verse = SongSection("verse", "Verse", scale = SavedScale(PitchClass.E, ScaleType.NATURAL_MINOR))
        val session = BoardSession()
            .loadSong(SongProject("song", "Song", listOf(intro, verse)))
            .selectSection(verse)

        val deleted = session.deleteSection("verse")

        assertEquals(listOf("intro"), deleted.project!!.sections.map { it.id })
        assertEquals("intro", deleted.activeSectionId)
        assertEquals(PitchClass.D, deleted.root)
    }

    @Test
    fun aSavedChordVoicingWinsOverThePreference() {
        val voicings = cMajorVoicings()
        prefs.save(PitchClass.C, ChordType.MAJOR, voicings[1].fretsLowToHigh)

        val saved = BoardSession().loadChord(SavedChord(PitchClass.C, ChordType.MAJOR, voicingFretsLowToHigh = voicings[2].fretsLowToHigh))
        assertEquals(voicings[2], saved.view(fretboard, prefs).selectedVoicing)

        val unsaved = BoardSession().loadChord(SavedChord(PitchClass.C, ChordType.MAJOR))
        assertEquals(voicings[1], unsaved.view(fretboard, prefs).selectedVoicing)
    }

    @Test
    fun switchingToChordModeShowsThePreference() {
        val voicings = cMajorVoicings()
        prefs.save(PitchClass.C, ChordType.MAJOR, voicings[1].fretsLowToHigh)
        val overridden = chordSession().selectVoicing(voicings[2].fretsLowToHigh)

        val back = overridden.pickHarmonyKind(HarmonyKind.SCALE).pickHarmonyKind(HarmonyKind.CHORD)

        assertEquals(voicings[1], back.view(fretboard, prefs).selectedVoicing)
    }

    @Test
    fun theNavigatorAndTheUpcomingChordShowOnlyInChordMode() {
        val voicings = cMajorVoicings()
        val first = ScalePassage("Am", SavedChord(PitchClass.A, ChordType.MINOR), SavedScale(PitchClass.A, ScaleType.NATURAL_MINOR))
        val second = ScalePassage(
            "C",
            SavedChord(PitchClass.C, ChordType.MAJOR, voicingFretsLowToHigh = voicings[2].fretsLowToHigh),
            SavedScale(PitchClass.C, ScaleType.MAJOR),
        )
        val song = SongProject("song", "Song", listOf(SongSection("verse", "Verse", scaleRoadmap = listOf(first, second))))

        val chordView = BoardSession().loadSong(song).view(fretboard, prefs)
        assertEquals(0, chordView.trainingStepIndex)
        val upcoming = chordView.upcoming!!
        assertEquals(PitchClass.C, upcoming.root)
        assertEquals(voicings[2].positions, upcoming.positions)
        assertEquals("C", upcoming.label)

        val scaleView = BoardSession().loadSong(song).pickHarmonyKind(HarmonyKind.SCALE).view(fretboard, prefs)
        assertNull(scaleView.trainingStepIndex)
        assertNull(scaleView.upcoming)
    }

    @Test
    fun selectTrainingStepShowsThePassageInTheCurrentMode() {
        val first = ScalePassage("Am", SavedChord(PitchClass.A, ChordType.MINOR), SavedScale(PitchClass.A, ScaleType.NATURAL_MINOR))
        val second = ScalePassage("G", SavedChord(PitchClass.G, ChordType.MAJOR), SavedScale(PitchClass.G, ScaleType.MAJOR))
        val song = SongProject(
            "song",
            "Song",
            listOf(SongSection("intro", "Intro", scaleRoadmap = listOf(first)), SongSection("verse", "Verse", scaleRoadmap = listOf(second))),
        )
        val session = BoardSession().loadSong(song)

        val chord = session.selectTrainingStep(1)
        assertEquals("verse", chord.activeSectionId)
        assertEquals(PassageRef("verse", 0), chord.activePassage)
        assertEquals(HarmonyKind.CHORD, chord.harmonyKind)
        assertEquals(PitchClass.G, chord.root)

        val scale = session.pickHarmonyKind(HarmonyKind.SCALE).selectTrainingStep(1)
        assertEquals(HarmonyKind.SCALE, scale.harmonyKind)
        assertEquals(ScaleType.MAJOR, scale.scaleType)

        assertEquals(session, session.selectTrainingStep(5))
    }

    @Test
    fun startProjectSavesTheBoardIntoTheFirstSection() {
        val voicing = cMajorVoicings()[1].fretsLowToHigh

        val started = chordSession().startProject("song-1", "My song", "Intro", voicing)

        val song = started.project!!
        assertEquals("song-1", song.id)
        assertEquals("My song", song.title)
        val section = song.sections.single()
        assertEquals("Intro", section.title)
        assertEquals(section.id, started.activeSectionId)
        assertEquals(SavedChord(PitchClass.C, ChordType.MAJOR, started.accidentalStyle, voicing), section.scaleRoadmap.single().chord)
    }

    @Test
    fun addSectionSuggestsATitleAndPicksAFreeId() {
        val song = SongProject("song", "Song", listOf(SongSection("section-2", "Verse")))
        val session = BoardSession().loadSong(song)
        assertEquals("Verse", session.nextSectionTitle())

        val added = session.addSection("Chorus")

        assertEquals(listOf("section-2", "section-1"), added.project!!.sections.map { it.id })
        assertEquals("section-1", added.activeSectionId)
        assertNull(added.activePassage)
        assertEquals("Section 5", added.addSection("Bridge").addSection("Outro").nextSectionTitle())
    }

    @Test
    fun pickedNotesShowAndFindScalesOnlyInScaleMode() {
        val picked = setOf(PitchClass.C, PitchClass.E, PitchClass.G)
        val session = BoardSession().clearNotes()
            .toggleNote(PitchClass.C).toggleNote(PitchClass.E).toggleNote(PitchClass.G)

        val scaleView = session.view(fretboard, prefs)
        assertEquals(picked, scaleView.pickedNotes)
        assertEquals(picked, scaleView.highlightedNotes)
        assertNull(scaleView.highlightedPositions)
        assertTrue(scaleView.selectionLabel.startsWith("Custom"))
        assertTrue(scaleView.scaleMatches.any { it.scale == Scale(PitchClass.C, ScaleType.MAJOR) })

        val twoNotes = session.toggleNote(PitchClass.G).view(fretboard, prefs)
        assertTrue(twoNotes.scaleMatches.isEmpty())

        val chordView = session.pickHarmonyKind(HarmonyKind.CHORD).view(fretboard, prefs)
        assertNull(chordView.pickedNotes)
        assertEquals(chordView.selectedVoicing!!.positions, chordView.highlightedPositions)
        assertTrue(chordView.scaleMatches.isEmpty())
        assertFalse(chordView.selectionLabel.startsWith("Custom"))
    }

    @Test
    fun addCurrentHarmonyInScaleModeSavesTheScaleWithThePickedNotes() {
        val picked = setOf(PitchClass.C, PitchClass.E, PitchClass.G)
        val session = BoardSession()
            .loadSong(SongProject("song", "Song", listOf(SongSection("verse", "Verse"))))
            .pickRoot(PitchClass.C)
            .pickScaleType(ScaleType.MAJOR)
            .clearNotes()
            .toggleNote(PitchClass.C).toggleNote(PitchClass.E).toggleNote(PitchClass.G)

        val added = assertIs<AddHarmonyResult.Added>(session.addCurrentHarmony(chosenVoicing = null))

        val section = added.session.project!!.sections.single()
        assertEquals(SavedScale(PitchClass.C, ScaleType.MAJOR, session.accidentalStyle, notes = picked), section.scale)
        assertTrue(section.chords.isEmpty())
    }

    @Test
    fun theUpcomingChordWithoutASavedVoicingUsesThePreference() {
        val voicings = cMajorVoicings()
        prefs.save(PitchClass.C, ChordType.MAJOR, voicings[1].fretsLowToHigh)
        val first = ScalePassage("Am", SavedChord(PitchClass.A, ChordType.MINOR), SavedScale(PitchClass.A, ScaleType.NATURAL_MINOR))
        val second = ScalePassage("C", SavedChord(PitchClass.C, ChordType.MAJOR), SavedScale(PitchClass.C, ScaleType.MAJOR))
        val song = SongProject("song", "Song", listOf(SongSection("verse", "Verse", scaleRoadmap = listOf(first, second))))

        val upcoming = BoardSession().loadSong(song).view(fretboard, prefs).upcoming!!

        assertEquals(voicings[1].positions, upcoming.positions)
    }

    private fun twoChordSong(): SongProject {
        val am = ScalePassage("Am", SavedChord(PitchClass.A, ChordType.MINOR), SavedScale(PitchClass.A, ScaleType.NATURAL_MINOR))
        val g = ScalePassage("G", SavedChord(PitchClass.G, ChordType.MAJOR), SavedScale(PitchClass.G, ScaleType.MAJOR))
        val c = ScalePassage("C", SavedChord(PitchClass.C, ChordType.MAJOR), SavedScale(PitchClass.C, ScaleType.MAJOR))
        return SongProject(
            "song",
            "Song",
            listOf(SongSection("intro", "Intro", scaleRoadmap = listOf(am, g)), SongSection("verse", "Verse", scaleRoadmap = listOf(c))),
        )
    }

    @Test
    fun loadSongShowsTheFirstChordAndDropsThePassageOfTheEarlierSong() {
        val earlier = BoardSession().loadSong(twoChordSong()).selectTrainingStep(2)
        assertEquals(PassageRef("verse", 0), earlier.activePassage)

        val loaded = earlier.loadSong(SongProject("other", "Other", listOf(SongSection("verse", "Verse"))))

        assertEquals("verse", loaded.activeSectionId)
        assertNull(loaded.activePassage)
    }

    @Test
    fun focusSectionChangesOnlyTheEditTarget() {
        val session = BoardSession().loadSong(twoChordSong())
        val verse = session.project!!.sections[1]

        val focused = session.focusSection(verse)

        assertEquals(session.copy(activeSectionId = "verse"), focused)
    }

    @Test
    fun addPassageShowsTheNewPassageInTheCurrentMode() {
        val session = BoardSession().loadSong(twoChordSong())

        val added = session.addPassage("verse", SavedChord(PitchClass.D, ChordType.MINOR), ScaleType.DORIAN)

        assertEquals(PassageRef("verse", 1), added.activePassage)
        assertEquals(HarmonyKind.CHORD, added.harmonyKind)
        assertEquals(PitchClass.D, added.root)
        assertEquals(ScaleType.DORIAN, added.project!!.sections[1].scaleRoadmap[1].scale.type)
    }

    @Test
    fun removePassageKeepsTheActivePassageOnTheSameChord() {
        val onG = BoardSession().loadSong(twoChordSong()).selectTrainingStep(1)
        assertEquals(PassageRef("intro", 1), onG.activePassage)

        assertEquals(PassageRef("intro", 0), onG.removePassage("intro", 0).activePassage)
        assertNull(onG.removePassage("intro", 1).activePassage)
        assertEquals(PassageRef("intro", 1), onG.removePassage("verse", 0).activePassage)
    }

    @Test
    fun aVoicingPickIsKeptInTheActivePassage() {
        val session = BoardSession().loadSong(twoChordSong()).selectTrainingStep(2)
        val frets = cMajorVoicings()[1].fretsLowToHigh

        val picked = session.selectVoicing(frets)

        assertEquals(frets, picked.project!!.sections[1].scaleRoadmap[0].chord.voicingFretsLowToHigh)
        assertEquals(frets, picked.voicingOverride)
    }

    @Test
    fun deletingTheSectionOfTheActivePassageClearsThePassage() {
        val session = BoardSession().loadSong(twoChordSong()).selectTrainingStep(2)
        val intro = session.project!!.sections[0]
        // The edit target is the intro, and the board shows the verse passage.
        val focused = session.focusSection(intro)

        val deleted = focused.deleteSection("verse")

        assertNull(deleted.activePassage)
        assertEquals("intro", deleted.activeSectionId)
    }

    @Test
    fun aVoicingForAnotherChordDoesNotChangeTheActivePassage() {
        // The board shows the verse C passage, then the user picks another root.
        val session = BoardSession().loadSong(twoChordSong()).selectTrainingStep(2).pickRoot(PitchClass.D)
        assertEquals(PassageRef("verse", 0), session.activePassage)
        val frets = ChordVoicingGenerator.generate(fretboard, Chord(PitchClass.D, ChordType.MAJOR))[1].fretsLowToHigh

        val picked = session.selectVoicing(frets)

        assertEquals(session.project, picked.project)
        assertEquals(session.activePassage, picked.activePassage)
        assertEquals(frets, picked.voicingOverride)
    }

    @Test
    fun deletingTheLastSectionClearsTheTargetAndThePassage() {
        val song = SongProject("song", "Song", listOf(twoChordSong().sections[0]))
        val session = BoardSession().loadSong(song)

        val deleted = session.deleteSection("intro")

        assertTrue(deleted.project!!.sections.isEmpty())
        assertNull(deleted.activeSectionId)
        assertNull(deleted.activePassage)
    }

    @Test
    fun aNewRootKeepsTheActivePassage() {
        val session = BoardSession().loadSong(twoChordSong()).selectTrainingStep(1)

        val moved = session.pickRoot(PitchClass.D)

        assertEquals(PassageRef("intro", 1), moved.activePassage)
        assertEquals(1, moved.view(fretboard, prefs).trainingStepIndex)
    }
}
