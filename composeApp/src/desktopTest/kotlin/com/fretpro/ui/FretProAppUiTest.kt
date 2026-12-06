package com.fretpro.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.fretpro.music.ChordType
import com.fretpro.music.PitchClass
import com.fretpro.training.VoicingPreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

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

    private fun SemanticsNodeInteractionsProvider.navigatorShows(text: String) =
        onNodeWithText("Training progression", substring = true).assertTextContains(text, substring = true)

    /** Scrolls to the button first when it sits in a scrolling column, as in the compact layout. */
    private fun SemanticsNodeInteractionsProvider.clickButton(label: String, substring: Boolean = true) {
        val button = onNode(hasClickAction() and hasText(label, substring = substring))
        runCatching { button.performScrollTo() }
        button.performClick()
    }

    @Test
    fun theBoardStartsOnTheDefaultScale() = runComposeUiTest {
        setContent { Box(Modifier.size(1280.dp, 800.dp)) { FretProApp(voicingPreferences = prefs) } }

        onNodeWithText("Eb Natural minor", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun blueMoonOpensTheNavigatorAndNextMovesOneStep() = runComposeUiTest {
        setContent { Box(Modifier.size(1280.dp, 800.dp)) { FretProApp(voicingPreferences = prefs) } }

        clickButton("Load Blue Moon test case")
        navigatorShows("1 of")

        clickButton("Next ·")
        navigatorShows("2 of")

        clickButton("Previous ·")
        navigatorShows("1 of")
    }

    @Test
    fun scaleModeHidesTheNavigator() = runComposeUiTest {
        setContent { Box(Modifier.size(1280.dp, 800.dp)) { FretProApp(voicingPreferences = prefs) } }

        clickButton("Load Blue Moon test case")
        navigatorShows("1 of")

        // The roadmap panel switches the active passage between its scale and its chord.
        clickButton("Playable scales", substring = false)
        onNodeWithText("Training progression", substring = true).assertDoesNotExist()

        clickButton("Chord voicings", substring = false)
        navigatorShows("1 of")
    }

    @Test
    fun addingWithoutASongOpensTheStartDialog() = runComposeUiTest {
        setContent { Box(Modifier.size(1280.dp, 800.dp)) { FretProApp(voicingPreferences = prefs) } }

        onNodeWithContentDescription("Start a song & add scale").performClick()

        onNodeWithText("Project name").assertExists()
    }

    @Test
    fun aNewVoicingPickIsSavedAsThePreference() = runComposeUiTest {
        setContent { Box(Modifier.size(1280.dp, 800.dp)) { FretProApp(voicingPreferences = prefs) } }

        clickButton("Load Blue Moon test case")
        // The first passage is Bb7, shown with its first voicing.
        clickButton("›", substring = false)

        val saved = prefs.saved[PitchClass.parse("Bb") to ChordType.DOMINANT_SEVENTH]
        assertNotNull(saved)
        assertEquals(6, saved.size)
    }

    @Test
    fun theCompactLayoutAlsoStepsThroughTheSong() = runComposeUiTest {
        setContent { Box(Modifier.size(700.dp, 1600.dp)) { FretProApp(voicingPreferences = prefs) } }

        clickButton("Load Blue Moon test case")
        navigatorShows("1 of")

        clickButton("Next ·")
        navigatorShows("2 of")
    }
}
