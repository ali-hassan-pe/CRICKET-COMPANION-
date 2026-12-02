package com.gullycricket.feature.summary

import android.content.Context
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.espresso.Espresso.pressBack
import androidx.test.platform.app.InstrumentationRegistry
import com.gullycricket.MainActivity
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.AppBottomBarTestTags
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.feature.scorepad.ScorepadTestTags
import com.gullycricket.feature.setup.SetupTestTags
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.FakeCompletedMatchRepository
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * The spec's integration tests: the real app from the last ball to the Summary and beyond, with
 * in-memory storage for the unfinished match and for history.
 */
@HiltAndroidTest
class SummaryIntegrationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var active: FakeActiveMatchRepository

    @Inject
    lateinit var history: FakeCompletedMatchRepository

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    /** One over, 4 a side. Street Kings make 6; Lane Legends hit a six and need 1 off 5. */
    private val settings = matchSettings(
        teamOneName = TEAM_ONE,
        teamTwoName = TEAM_TWO,
        oversPerInnings = 1,
        playersPerSide = 4
    )
    private val oneBallFromTheEnd = settings.script().repeat(6, Runs(1)).startChase().bowl(Runs(6))

    private val wonByThreeWickets: String
        get() = context.resources.getQuantityString(
            R.plurals.summary_won_by_wickets,
            3,
            TEAM_TWO,
            3
        )

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun inner(tag: String) = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)

    /** Resumes the nearly finished match from Setup and scores the winning single. */
    private fun bowlTheLastBall() {
        runBlocking {
            active.saveActiveMatch(match(MATCH_ID, settings, oneBallFromTheEnd.events))
        }
        node(SetupTestTags.RESUME_BUTTON).performScrollTo().performClick()
        node(ScorepadTestTags.runs(1)).performClick()
    }

    private fun finishTheMatch() {
        bowlTheLastBall()
        inner(SummaryTestTags.HEADLINE).assertIsDisplayed()
    }

    @Test
    fun finishingAMatch_showsTheRightWinner_andSavesItOnce() {
        finishTheMatch()

        inner(SummaryTestTags.HEADLINE).assertTextEquals(wonByThreeWickets)
        assertEquals(1, history.savedMatches.size)
        assertEquals(1, history.storedMatches.size)
        assertNull("SUM-07: the unfinished match is cleared", active.currentMatch)
    }

    @Test
    fun pressingBack_opensSetup_withNoResumeCard() {
        finishTheMatch()

        pressBack()

        node(SetupTestTags.SCREEN).assertIsDisplayed()
        node(SetupTestTags.RESUME_CARD).assertDoesNotExist()
        node(SummaryTestTags.SCREEN).assertDoesNotExist()
    }

    @Test
    fun rotating_keepsTheResult_andAddsNoSecondRow() {
        finishTheMatch()

        composeTestRule.activityRule.scenario.recreate()

        inner(SummaryTestTags.HEADLINE).assertTextEquals(wonByThreeWickets)
        assertEquals(1, history.savedMatches.size)
        assertEquals(1, history.storedMatches.size)
    }

    @Test
    fun newMatch_goesToSetup() {
        finishTheMatch()

        node(SummaryTestTags.SCROLL).performScrollToNode(hasTestTag(SummaryTestTags.NEW_MATCH))
        node(SummaryTestTags.NEW_MATCH).performClick()

        node(SetupTestTags.SCREEN).assertIsDisplayed()
        node(SetupTestTags.RESUME_CARD).assertDoesNotExist()
    }

    @Test
    fun undoFromTheFinalResult_reopensTheMatchOneBallEarlier_andRemovesTheResult() {
        finishTheMatch()

        node(SummaryTestTags.UNDO_BUTTON).performClick()
        node(SummaryTestTags.UNDO_CONFIRM).performClick()

        node(ScorepadTestTags.SCORE).assertContentDescriptionEquals(
            context.getString(
                R.string.scorepad_score_spoken,
                context.resources.getQuantityString(R.plurals.scorepad_runs, 6, 6),
                context.resources.getQuantityString(R.plurals.scorepad_wickets, 0, 0),
                context.getString(R.string.scorepad_overs, 0, 1)
            )
        )
        assertTrue("The result leaves history", history.storedMatches.isEmpty())
        assertNotNull("The match is unfinished again", active.currentMatch)

        // Finishing it again saves it again, still as one row.
        node(ScorepadTestTags.runs(4)).performClick()
        inner(SummaryTestTags.HEADLINE).assertTextEquals(wonByThreeWickets)
        assertEquals(1, history.storedMatches.size)

        // Back from the reopened match's summary is Setup, never the finished scorepad.
        pressBack()
        node(SetupTestTags.SCREEN).assertIsDisplayed()
    }

    @Test
    fun theSummaryTab_onSetup_opensTheLatestResult() {
        finishTheMatch()
        pressBack()

        node(AppBottomBarTestTags.tab(AppTab.SUMMARY)).performClick()

        inner(SummaryTestTags.HEADLINE).assertTextEquals(wonByThreeWickets)
        assertEquals(1, history.savedMatches.size)
    }

    @Test
    fun aFailedSave_keepsTheMatch_andTryAgainSavesIt() {
        history.saveError = AppError.Storage

        bowlTheLastBall()

        node(SummaryTestTags.ERROR).assertIsDisplayed()
        assertNotNull("SUM-07: nothing is lost", active.currentMatch)
        assertTrue(history.storedMatches.isEmpty())

        history.saveError = null
        node(SummaryTestTags.ERROR_RETRY).performClick()

        inner(SummaryTestTags.HEADLINE).assertTextEquals(wonByThreeWickets)
        assertEquals(1, history.storedMatches.size)
        assertNull(active.currentMatch)
    }

    @Test
    fun backToSetup_afterAFailedSave_offersTheMatchAgain() {
        history.saveError = AppError.Storage
        bowlTheLastBall()

        node(SummaryTestTags.ERROR_BACK).performClick()

        node(SetupTestTags.SCREEN).assertIsDisplayed()
        node(SetupTestTags.RESUME_CARD).assertIsDisplayed()
    }

    private companion object {
        const val MATCH_ID = "match-1"
        const val TEAM_ONE = "Street Kings"
        const val TEAM_TWO = "Lane Legends"
    }
}
