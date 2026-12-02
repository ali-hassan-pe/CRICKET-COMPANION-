package com.gullycricket.feature.history

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.espresso.Espresso.pressBack
import androidx.test.platform.app.InstrumentationRegistry
import com.gullycricket.MainActivity
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.AppBottomBarTestTags
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.feature.scorepad.ScorepadTestTags
import com.gullycricket.feature.setup.SetupTestTags
import com.gullycricket.feature.summary.SummaryListKeys
import com.gullycricket.feature.summary.SummaryTestTags
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.FakeCompletedMatchRepository
import com.gullycricket.testing.MatchScript
import com.gullycricket.testing.completed
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * The spec's integration tests: the real app, from Setup and the Summary into History and back,
 * with in-memory storage for the unfinished match and for history.
 */
@HiltAndroidTest
class HistoryIntegrationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var active: FakeActiveMatchRepository

    @Inject
    lateinit var history: FakeCompletedMatchRepository

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    /** One over, 4 a side: [teamOne] makes 6, [teamTwo] chases with a six and a single. */
    private fun finished(teamOne: String, teamTwo: String) = matchSettings(
        teamOneName = teamOne,
        teamTwoName = teamTwo,
        oversPerInnings = 1,
        playersPerSide = 4
    ).script().repeat(6, Runs(1)).startChase()

    private val oldest = finished("Gully Kings", "Street Tigers")
        .bowl(Runs(6), Runs(1))
        .completed("match-1", finishedAtMillis = 1_000L)
    private val middle = finished("Red Devils", "Gully Kings")
        .repeat(6, Runs(0))
        .completed("match-2", finishedAtMillis = 2_000L)
    private val newest = finished("Street Tigers", "Red Devils")
        .repeat(6, Runs(1))
        .completed("match-3", finishedAtMillis = 3_000L)

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun inner(tag: String) = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)

    private fun save(vararg matches: CompletedMatch) = runBlocking {
        matches.forEach { history.saveCompletedMatch(it) }
    }

    private fun openHistoryFromSetup() {
        node(AppBottomBarTestTags.tab(AppTab.HISTORY)).performClick()
        node(HistoryTestTags.SCREEN).assertIsDisplayed()
    }

    private fun top(tag: String) = node(tag).fetchSemanticsNode().boundsInRoot.top

    private fun wonByWickets(team: String, wickets: Int) = context.resources
        .getQuantityString(R.plurals.summary_won_by_wickets, wickets, team, wickets)

    private fun play(id: String, script: MatchScript) = runBlocking {
        active.saveActiveMatch(match(id, script.settings, script.events))
    }

    @Test
    fun theHistoryIcon_onSetup_opensHistory() {
        save(oldest)

        openHistoryFromSetup()

        node(HistoryTestTags.card("match-1")).assertIsDisplayed()
        node(SetupTestTags.SCREEN).assertDoesNotExist()
    }

    @Test
    fun theHistoryButton_onSummary_opensHistory_withTheMatchJustPlayed() {
        val nearlyDone = finished("Gully Kings", "Street Tigers").bowl(Runs(6))
        play("just-played", nearlyDone)
        node(SetupTestTags.RESUME_BUTTON).performScrollTo().performClick()
        node(ScorepadTestTags.runs(1)).performClick()
        inner(SummaryTestTags.HEADLINE).assertIsDisplayed()

        node(SummaryTestTags.SCROLL).performScrollToKey(SummaryListKeys.HISTORY)
        node(SummaryTestTags.HISTORY).performClick()

        node(HistoryTestTags.SCREEN).assertIsDisplayed()
        inner(HistoryTestTags.result("just-played"))
            .assertTextEquals(wonByWickets("Street Tigers", 3))
        // History sits straight above Setup: back is Setup, never the finished match.
        pressBack()
        node(SetupTestTags.SCREEN).assertIsDisplayed()
    }

    @Test
    fun finishedMatches_appearNewestFirst() {
        save(middle, oldest, newest)

        openHistoryFromSetup()

        assertTrue(top(HistoryTestTags.card("match-3")) < top(HistoryTestTags.card("match-2")))
        node(HistoryTestTags.LIST).performScrollToKey("match-1")
        assertTrue(top(HistoryTestTags.card("match-2")) < top(HistoryTestTags.card("match-1")))
    }

    @Test
    fun tappingAMatch_opensItsSummary_andBackReturnsToTheList() {
        save(oldest, newest)
        openHistoryFromSetup()

        node(HistoryTestTags.LIST).performScrollToKey("match-1")
        node(HistoryTestTags.card("match-1")).performClick()

        inner(SummaryTestTags.HEADLINE).assertTextEquals(wonByWickets("Street Tigers", 3))
        pressBack()
        node(HistoryTestTags.SCREEN).assertIsDisplayed()
        node(HistoryTestTags.card("match-3")).assertIsDisplayed()
    }

    @Test
    fun clearingHistory_showsTheEmptyState() {
        save(oldest, newest)
        openHistoryFromSetup()

        node(HistoryTestTags.MENU_BUTTON).performClick()
        node(HistoryTestTags.MENU_CLEAR).performClick()
        node(HistoryTestTags.CLEAR_CONFIRM).performClick()

        node(HistoryTestTags.EMPTY).assertIsDisplayed()
        node(HistoryTestTags.MENU_BUTTON).assertDoesNotExist()
        assertTrue(history.storedMatches.isEmpty())
    }

    @Test
    fun swipingAMatchAway_deletesIt_andUndoBringsItBack() {
        save(oldest, newest)
        openHistoryFromSetup()

        node(HistoryTestTags.card("match-3")).performTouchInput { swipeLeft() }

        node(HistoryTestTags.card("match-3")).assertDoesNotExist()
        assertEquals(listOf(oldest), history.storedMatches)
        composeTestRule.onNodeWithText(context.getString(R.string.history_deleted))
            .assertIsDisplayed()

        composeTestRule.onNodeWithText(context.getString(R.string.history_undo)).performClick()

        node(HistoryTestTags.card("match-3")).assertIsDisplayed()
        assertEquals(setOf(oldest, newest), history.storedMatches.toSet())
    }

    @Test
    fun turningThePhone_whileUndoShows_keepsUndo() {
        save(oldest, newest)
        openHistoryFromSetup()
        node(HistoryTestTags.card("match-3")).performTouchInput { swipeLeft() }
        composeTestRule.onNodeWithText(context.getString(R.string.history_deleted))
            .assertIsDisplayed()

        composeTestRule.activityRule.scenario.recreate()

        composeTestRule.onNodeWithText(context.getString(R.string.history_undo)).performClick()
        node(HistoryTestTags.card("match-3")).assertIsDisplayed()
        assertEquals(setOf(oldest, newest), history.storedMatches.toSet())
    }

    @Test
    fun theSearch_narrowsTheList() {
        save(oldest, middle, newest)
        openHistoryFromSetup()

        node(HistoryTestTags.SEARCH).performTextInput("devils")

        node(HistoryTestTags.card("match-3")).assertIsDisplayed()
        node(HistoryTestTags.card("match-1")).assertDoesNotExist()
    }

    @Test
    fun startAMatch_onAnEmptyHistory_opensSetup() {
        openHistoryFromSetup()

        node(HistoryTestTags.EMPTY_START).performClick()

        node(SetupTestTags.SCREEN).assertIsDisplayed()
        node(HistoryTestTags.SCREEN).assertDoesNotExist()
    }

    @Test
    fun theLiveTab_onHistory_resumesTheMatchInProgress() {
        val inProgress = finished("Gully Kings", "Street Tigers")
        play("live", inProgress)
        openHistoryFromSetup()

        node(AppBottomBarTestTags.tab(AppTab.LIVE)).performClick()

        node(ScorepadTestTags.SCREEN).assertIsDisplayed()
    }

    @Test
    fun pressingBack_onHistory_returnsToSetup() {
        openHistoryFromSetup()

        pressBack()

        node(SetupTestTags.SCREEN).assertIsDisplayed()
    }
}
