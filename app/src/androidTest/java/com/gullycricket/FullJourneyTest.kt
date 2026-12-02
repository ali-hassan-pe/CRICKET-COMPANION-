package com.gullycricket

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.pressBack
import androidx.test.platform.app.InstrumentationRegistry
import com.gullycricket.di.CoinTossModule
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.setup.CoinFace
import com.gullycricket.domain.setup.CoinTosser
import com.gullycricket.feature.history.HistoryTestTags
import com.gullycricket.feature.scorepad.PlayerPick
import com.gullycricket.feature.scorepad.ScorepadTestTags
import com.gullycricket.feature.setup.SetupTestTags
import com.gullycricket.feature.summary.SummaryListKeys
import com.gullycricket.feature.summary.SummaryTestTags
import com.gullycricket.testing.FakeCoinTosser
import com.gullycricket.testing.FakeCompletedMatchRepository
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import javax.inject.Inject
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * The end-of-project journey (Screen 4 spec, final release checklist; guidelines §7.3): Setup,
 * the toss, the first innings, the innings break, the chase, the Summary, History, opening the
 * match again, and New match. The real app, with in-memory storage.
 */
@HiltAndroidTest
@UninstallModules(CoinTossModule::class)
class FullJourneyTest {

    /** A coin that always lands the same way, so the journey is the same on every run (§7.2). */
    @BindValue
    @JvmField
    val coinTosser: CoinTosser = FakeCoinTosser(CoinFace.HEADS)

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var history: FakeCompletedMatchRepository

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun inner(tag: String) = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)

    @Test
    fun aWholeMatch_fromSetupToHistory_andBackToANewMatch() {
        // Setup: names, one over, and the toss. The coin is fixed, so the journey is the same
        // every run; which side it gives is read from the screen, as a user would.
        node(SetupTestTags.teamField(TeamSide.TEAM_ONE)).performTextInput(TEAM_ONE)
        node(SetupTestTags.teamField(TeamSide.TEAM_TWO)).performTextInput(TEAM_TWO)
        node(SetupTestTags.OVERS_SLIDER).performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { setProgress -> setProgress(1f) }
        node(SetupTestTags.TOSS_BUTTON).performScrollTo().performClick()
        node(SetupTestTags.TOSS_BAT).performClick()
        val teamOneBats = tossSummary() == string(R.string.setup_toss_summary_bat, TEAM_ONE)
        val chasing = if (teamOneBats) TEAM_TWO else TEAM_ONE
        node(SetupTestTags.START_BUTTON).performScrollTo().performClick()

        // The first innings: six singles, then the innings break.
        pickOpenersAndBowler()
        repeat(BALLS_PER_OVER) { node(ScorepadTestTags.runs(1)).performClick() }
        node(ScorepadTestTags.BREAK_PANEL).assertIsDisplayed()
        node(ScorepadTestTags.START_SECOND_INNINGS).performClick()

        // The chase: a six and a single pass 6 with no wicket down.
        pickOpenersAndBowler()
        node(ScorepadTestTags.runs(6)).performClick()
        node(ScorepadTestTags.runs(1)).performClick()

        // The Summary, saved once to history.
        val result = context.resources.getQuantityString(
            R.plurals.summary_won_by_wickets,
            WICKETS_IN_HAND,
            chasing,
            WICKETS_IN_HAND
        )
        inner(SummaryTestTags.HEADLINE).assertTextEquals(result)
        assertEquals(1, history.storedMatches.size)
        val matchId = history.storedMatches.single().id.value

        // History, with the match just played.
        node(SummaryTestTags.SCROLL).performScrollToKey(SummaryListKeys.HISTORY)
        node(SummaryTestTags.HISTORY).performClick()
        inner(HistoryTestTags.result(matchId)).assertTextEquals(result)

        // Opening it shows its Summary again; back is the list.
        node(HistoryTestTags.card(matchId)).performClick()
        inner(SummaryTestTags.HEADLINE).assertTextEquals(result)
        pressBack()
        node(HistoryTestTags.card(matchId)).performClick()

        // New match goes to Setup, with nothing left to resume.
        node(SummaryTestTags.SCROLL).performScrollToKey(SummaryListKeys.NEW_MATCH)
        node(SummaryTestTags.NEW_MATCH).performClick()
        node(SetupTestTags.SCREEN).assertIsDisplayed()
        node(SetupTestTags.RESUME_CARD).assertDoesNotExist()
        assertEquals("The match is saved once", 1, history.storedMatches.size)
    }

    private fun pickOpenersAndBowler() {
        node(ScorepadTestTags.player(PlayerPick.STRIKER, 0)).performClick()
        node(ScorepadTestTags.player(PlayerPick.NON_STRIKER, 1)).performClick()
        node(ScorepadTestTags.player(PlayerPick.BOWLER, 0)).performClick()
    }

    private fun tossSummary(): String = node(SetupTestTags.TOSS_SUMMARY).performScrollTo()
        .fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }

    private fun string(id: Int, vararg args: Any): String = context.getString(id, *args)

    private companion object {
        const val TEAM_ONE = "Gully Kings"
        const val TEAM_TWO = "Street Tigers"
        const val BALLS_PER_OVER = 6

        /** Six a side is all out at five wickets; the chase lost none. */
        const val WICKETS_IN_HAND = 5
    }
}
