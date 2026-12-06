package com.fretpro.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.fretpro.music.Chord
import com.fretpro.music.ChordType
import com.fretpro.music.ChordVoicingGenerator
import com.fretpro.music.Fretboard
import com.fretpro.music.PitchClass
import com.fretpro.project.SongStore
import com.fretpro.project.TrainingRoadmap
import com.fretpro.project.blueMoonTestProject
import com.fretpro.training.VoicingPreferences
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

private class InMemoryVoicingPreferences : VoicingPreferences {
    val saved = mutableMapOf<Pair<PitchClass, ChordType>, List<Int?>>()

    override fun load(root: PitchClass, type: ChordType): List<Int?>? = saved[root to type]

    override fun save(root: PitchClass, type: ChordType, fretsLowToHigh: List<Int?>) {
        saved[root to type] = fretsLowToHigh
    }
}

/** Drives the whole app screen, so the board session and the layouts are tested together. */
@OptIn(ExperimentalTestApi::class)
class FretProAppUiTest {
    private val prefs = InMemoryVoicingPreferences()

    private val blueMoonSteps = TrainingRoadmap(blueMoonTestProject()).steps.size

    /** The app autosaves songs. Stop before any composition when the run uses the real home folder. */
    @BeforeTest
    fun requireTestHome() {
        check(System.getProperty("user.home").endsWith("test-home")) {
            "Run these tests through the Gradle desktopTest task. It gives them their own home folder."
        }
    }

    /** The test surface has density 1, so its size in pixels is also its size in dp. */
    private fun runAppTest(width: Int = 1280, height: Int = 800, block: suspend ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = width, height = height, testTimeout = 60.seconds, block = block)

    // The leading space and the total keep "1 of" from matching "11 of" or "21 of".
    private fun SemanticsNodeInteractionsProvider.navigatorShowsStep(step: Int) =
        onNodeWithText("Training progression", substring = true)
            .assertTextContains(" $step of $blueMoonSteps", substring = true)

    /** Scrolls to the button first when it sits in a scrolling column, as in the compact layout. */
    private fun SemanticsNodeInteractionsProvider.clickButton(label: String, substring: Boolean = true) {
        val button = onNode(hasClickAction() and hasText(label, substring = substring))
        runCatching { button.performScrollTo() }
        button.performClick()
    }

    /**
     * Opens the Blue Moon example. The compact layout has a button for it. The wide layout
     * opens it from the song list of the Song tab.
     */
    private fun SemanticsNodeInteractionsProvider.openBlueMoon() {
        val button = onAllNodes(hasClickAction() and hasText("Load Blue Moon test case", substring = true))
        if (button.fetchSemanticsNodes().isNotEmpty()) {
            clickButton("Load Blue Moon test case")
        } else {
            clickButton("Song", substring = false)
            // An earlier test can save Blue Moon as a song. Pick the example card.
            val example = onNode(
                hasClickAction() and hasText("Blue Moon") and hasText("opens as a new copy", substring = true),
            )
            runCatching { example.performScrollTo() }
            example.performClick()
        }
    }

    @Test
    fun theBoardStartsOnTheDefaultScale() = runAppTest {
        setContent { FretProApp(voicingPreferences = prefs) }

        onNodeWithText("Eb Natural minor", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun blueMoonOpensTheNavigatorAndNextMovesOneStep() = runAppTest {
        setContent { FretProApp(voicingPreferences = prefs) }

        openBlueMoon()
        navigatorShowsStep(1)

        clickButton("Next ·")
        navigatorShowsStep(2)

        clickButton("Previous ·")
        navigatorShowsStep(1)
    }

    @Test
    fun scaleModeHidesTheNavigator() = runAppTest {
        setContent { FretProApp(voicingPreferences = prefs) }

        openBlueMoon()
        navigatorShowsStep(1)

        // The roadmap panel switches the active passage between its scale and its chord.
        clickButton("Playable scales", substring = false)
        onNodeWithText("Training progression", substring = true).assertDoesNotExist()

        clickButton("Chord voicings", substring = false)
        navigatorShowsStep(1)
    }

    @Test
    fun addingWithoutASongOpensTheStartDialog() = runAppTest {
        setContent { FretProApp(voicingPreferences = prefs) }

        onNodeWithContentDescription("Start a song & add scale").performClick()

        onNodeWithText("Project name").assertExists()
    }

    @Test
    fun aNewVoicingPickIsSavedAsThePreferenceAndInTheSong() = runAppTest {
        setContent { FretProApp(voicingPreferences = prefs) }

        openBlueMoon()
        assertTrue(prefs.saved.isEmpty())
        // The first passage is Bb7, shown with its first voicing. The arrow moves to the second.
        onNodeWithContentDescription("Next voicing").performClick()

        val bb7 = Chord(PitchClass.parse("Bb"), ChordType.DOMINANT_SEVENTH)
        val secondVoicing = ChordVoicingGenerator.generate(Fretboard(), bb7)[1]
        assertEquals(secondVoicing.fretsLowToHigh, prefs.saved[bb7.root to bb7.type])

        // The changed example saves as a song after the autosave wait, into the test home folder.
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        // Only this test changes a song, so exactly one Blue Moon is saved.
        val entry = SongStore.list().single { it.title == "Blue Moon" }
        val passage = SongStore.load(entry.id)!!.sections.first().scaleRoadmap.first()
        assertEquals(secondVoicing.fretsLowToHigh, passage.chord.voicingFretsLowToHigh)
    }

    @Test
    fun theCompactLayoutAlsoStepsThroughTheSong() = runAppTest(width = 700, height = 1000) {
        setContent { FretProApp(voicingPreferences = prefs) }

        openBlueMoon()
        navigatorShowsStep(1)

        clickButton("Next ·")
        navigatorShowsStep(2)
    }
}
