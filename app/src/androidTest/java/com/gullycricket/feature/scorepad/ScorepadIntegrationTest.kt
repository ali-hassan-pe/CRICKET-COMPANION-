package com.gullycricket.feature.scorepad

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.pressBack
import androidx.test.platform.app.InstrumentationRegistry
import com.gullycricket.MainActivity
import com.gullycricket.R
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.feature.setup.SetupTestTags
import com.gullycricket.feature.summary.SUMMARY_PLACEHOLDER_TAG
import com.gullycricket.testing.FakeActiveMatchRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * The real app, from Setup into the scorepad and on to the Summary, with an in-memory
 * repository (spec, integration tests; guidelines §7.3's end-to-end navigation test).
 */
@HiltAndroidTest
class ScorepadIntegrationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var repository: FakeActiveMatchRepository

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    @Test
    fun scoringAFullFirstInnings_showsTheInningsBreak() {
        startOneOverMatch()

        repeat(BALLS_PER_OVER) { node(ScorepadTestTags.runs(1)).performClick() }

        node(ScorepadTestTags.BREAK_PANEL).assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.scorepad_break_summary,
                TEAM_ONE,
                BALLS_PER_OVER,
                0,
                context.getString(R.string.scorepad_overs, 1, 0)
            )
        ).assertIsDisplayed()
        node(ScorepadTestTags.KEYPAD).assertDoesNotExist()
    }

    @Test
    fun rotatingTheScreen_keepsTheScore() {
        startOneOverMatch()
        node(ScorepadTestTags.runs(4)).performClick()
        node(ScorepadTestTags.WIDE).performClick()
        val spoken = scoreSpoken(runs = 5, wickets = 0, legalBalls = 1)
        node(ScorepadTestTags.SCORE).assertContentDescriptionEquals(spoken)

        composeTestRule.activityRule.scenario.recreate()

        node(ScorepadTestTags.SCORE).assertContentDescriptionEquals(spoken)
    }

    @Test
    fun pressingBack_showsTheResumeCardOnSetup() {
        startOneOverMatch()
        node(ScorepadTestTags.runs(2)).performClick()

        pressBack()

        node(SetupTestTags.RESUME_CARD).assertIsDisplayed()
        node(SetupTestTags.RESUME_BUTTON).performClick()
        node(ScorepadTestTags.SCORE).assertContentDescriptionEquals(
            scoreSpoken(runs = 2, wickets = 0, legalBalls = 1)
        )
    }

    @Test
    fun passingTheTarget_opensTheSummary_andBackGoesToSetup() {
        startOneOverMatch()
        repeat(BALLS_PER_OVER) { node(ScorepadTestTags.runs(1)).performClick() }
        node(ScorepadTestTags.START_SECOND_INNINGS).performClick()
        pickOpenersAndBowler()

        node(ScorepadTestTags.runs(6)).performClick()
        node(ScorepadTestTags.runs(1)).performClick()

        node(SUMMARY_PLACEHOLDER_TAG).assertIsDisplayed()
        pressBack()
        node(SetupTestTags.SCREEN).assertIsDisplayed()
        node(ScorepadTestTags.SCREEN).assertDoesNotExist()
    }

    @Test
    fun theScreenStaysOnWhileScoring_andNotAfterLeaving() {
        startOneOverMatch()
        assertTrue("the scorepad should keep the screen on", screenKeptOn())

        pressBack()

        node(SetupTestTags.SCREEN).assertIsDisplayed()
        assertFalse("Setup should let the screen sleep", screenKeptOn())
    }

    @Test
    fun quittingFromTheMenu_deletesTheMatch() {
        startOneOverMatch()
        node(ScorepadTestTags.runs(4)).performClick()

        node(ScorepadTestTags.MENU_BUTTON).performClick()
        node(ScorepadTestTags.MENU_QUIT).performClick()
        node(ScorepadTestTags.QUIT_CONFIRM).performClick()

        node(SetupTestTags.SCREEN).assertIsDisplayed()
        node(SetupTestTags.RESUME_CARD).assertDoesNotExist()
        assertNull(repository.currentMatch)
    }

    @Test
    fun aWicket_asksHowAndWhoIsNext_thenUndoBringsTheBatterBack() {
        startOneOverMatch()

        node(ScorepadTestTags.WICKET).performClick()
        node(ScorepadTestTags.dismissal(Dismissal.CAUGHT)).performClick()
        node(ScorepadTestTags.player(PlayerPick.NEW_BATTER, 2)).performClick()
        node(ScorepadTestTags.SCORE).assertContentDescriptionEquals(
            scoreSpoken(runs = 0, wickets = 1, legalBalls = 1)
        )

        node(ScorepadTestTags.UNDO).performClick()

        node(ScorepadTestTags.SCORE).assertContentDescriptionEquals(
            scoreSpoken(runs = 0, wickets = 0, legalBalls = 0)
        )
        assertEquals(2, repository.currentMatch?.events?.size)
    }

    /** Setup with two team names and one over, then Start, openers and bowler. */
    private fun startOneOverMatch() {
        node(SetupTestTags.teamField(TeamSide.TEAM_ONE)).performTextInput(TEAM_ONE)
        node(SetupTestTags.teamField(TeamSide.TEAM_TWO)).performTextInput(TEAM_TWO)
        node(SetupTestTags.OVERS_SLIDER).performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> setProgress(1f) }
        node(SetupTestTags.START_BUTTON).performScrollTo().performClick()
        pickOpenersAndBowler()
        node(ScorepadTestTags.KEYPAD).assertIsDisplayed()
    }

    private fun pickOpenersAndBowler() {
        node(ScorepadTestTags.player(PlayerPick.STRIKER, 0)).performClick()
        node(ScorepadTestTags.player(PlayerPick.NON_STRIKER, 1)).performClick()
        node(ScorepadTestTags.player(PlayerPick.BOWLER, 0)).performClick()
    }

    private fun scoreSpoken(runs: Int, wickets: Int, legalBalls: Int): String = context.getString(
        R.string.scorepad_score_spoken,
        context.resources.getQuantityString(R.plurals.scorepad_runs, runs, runs),
        context.resources.getQuantityString(R.plurals.scorepad_wickets, wickets, wickets),
        context.getString(
            R.string.scorepad_overs,
            legalBalls / BALLS_PER_OVER,
            legalBalls % BALLS_PER_OVER
        )
    )

    /** SCO-11: some view in the window asks for the screen to stay on. */
    private fun screenKeptOn(): Boolean {
        var keptOn = false
        composeTestRule.runOnUiThread {
            keptOn = composeTestRule.activity.window.decorView.keepsScreenOn()
        }
        return keptOn
    }

    private fun View.keepsScreenOn(): Boolean = keepScreenOn ||
        (this is ViewGroup && (0 until childCount).any { getChildAt(it).keepsScreenOn() })

    private companion object {
        const val TEAM_ONE = "Street Kings"
        const val TEAM_TWO = "Lane Legends"
        const val BALLS_PER_OVER = 6
    }
}
