package com.gullycricket.feature.summary

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DarkMode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.LayoutDirection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.AppBottomBarTestTags
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.domain.scoring.ScoringEngine
import com.gullycricket.domain.summary.FinishDetailsCalculator
import com.gullycricket.domain.summary.MatchSummaryBuilder
import com.gullycricket.domain.summary.PlayerOfTheMatchPicker
import com.gullycricket.testing.MatchScript
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import com.gullycricket.ui.BaseComposeTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The spec's UI tests: the stateless Summary, fed with real finished matches through the real
 * mapper, plus the finish details, scorecards, Undo and accessibility.
 */
class SummaryScreenTest : BaseComposeTest() {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val actions = mutableListOf<SummaryAction>()
    private val engine = ScoringEngine()
    private val builder = MatchSummaryBuilder(
        engine,
        FinishDetailsCalculator(engine),
        PlayerOfTheMatchPicker()
    )

    /** One over, 4 a side; Gully Boys bat first. */
    private val settings = matchSettings(
        oversPerInnings = 1,
        playersPerSide = 4,
        teamOnePlayers = listOf("Sameer", "Zubair", "", ""),
        teamTwoPlayers = listOf("Farhan", "Bunty", "", "")
    )

    private fun chase(): MatchScript = settings.script().repeat(6, Runs(1)).startChase()

    /** Royal Challengers win by 3 wickets with a six and a single. */
    private fun chaseWon(): MatchScript = chase().bowl(Runs(6), Runs(1))

    private fun MatchScript.ui(undoAllowed: Boolean = true, dialog: SummaryDialog? = null) =
        buildSummaryUiState(
            SummarySession.Loaded(builder.build(completed()), UiText.Dynamic(FINISHED_AT), dialog),
            undoAllowed
        )

    private fun showScreen(
        state: SummaryUiState,
        phoneInDarkMode: Boolean = false,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        screenSize: DpSize = TALL_PHONE
    ) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.DarkMode(phoneInDarkMode) then
                    DeviceConfigurationOverride.LayoutDirection(layoutDirection) then
                    DeviceConfigurationOverride.ForcedSize(screenSize)
            ) {
                CricketCompanionTheme {
                    SummaryScreen(state = state, onAction = { actions += it })
                }
            }
        }
    }

    /** The stateless content alone, as the spec asks. */
    private fun showContent(state: SummaryUiState) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(TALL_PHONE)) {
                CricketCompanionTheme {
                    SummaryContent(state = state, onAction = { actions += it })
                }
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    /** Scrolls the lazy result list to the item with [key]. */
    private fun revealItem(key: String, tag: String): SemanticsNodeInteraction {
        node(SummaryTestTags.SCROLL).performScrollToKey(key)
        return node(tag)
    }

    /** Scrolls to innings [number]'s card, then to [tag] inside it. */
    private fun revealInInnings(number: Int, tag: String): SemanticsNodeInteraction {
        revealItem(SummaryListKeys.innings(number), tag)
        return node(tag).performScrollTo()
    }

    private fun inner(tag: String) = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)

    private fun string(@StringRes id: Int, vararg args: Any): String = context.getString(id, *args)

    private fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String =
        context.resources.getQuantityString(id, count, *args)

    // The headline and the format line (spec UI tests), whatever the phone's dark setting

    @Test
    fun theHeadlineAndFormatLineAreShown_phoneInLightMode() {
        showContent(chaseWon().ui())
        assertHeadlineAndFormat()
    }

    @Test
    fun theHeadlineAndFormatLineAreShown_phoneInDarkMode() {
        showScreen(chaseWon().ui(), phoneInDarkMode = true)
        assertHeadlineAndFormat()
    }

    private fun assertHeadlineAndFormat() {
        inner(SummaryTestTags.HEADLINE)
            .assertIsDisplayed()
            .assertTextEquals(
                plural(R.plurals.summary_won_by_wickets, 3, "Royal Challengers", 3)
            )
        node(SummaryTestTags.FORMAT).assertContentDescriptionEquals(
            string(
                R.string.summary_format_spoken,
                plural(R.plurals.summary_overs, 1, 1),
                plural(R.plurals.summary_players, 4, 4)
            )
        )
        node(SummaryTestTags.FINISHED_AT)
            .assertContentDescriptionEquals(string(R.string.summary_finished_spoken, FINISHED_AT))
    }

    @Test
    fun oneWicketAndOneRun_useTheSingular() {
        showContent(
            chase()
                .bowl(Wicket(Dismissal.BOWLED), Wicket(Dismissal.BOWLED), Runs(6), Runs(1))
                .ui()
        )
        inner(SummaryTestTags.HEADLINE)
            .assertTextEquals(plural(R.plurals.summary_won_by_wickets, 1, "Royal Challengers", 1))
    }

    @Test
    fun aOneRunWin_usesTheSingular() {
        showContent(chase().repeat(5, Runs(1)).bowl(Runs(0)).ui())
        inner(SummaryTestTags.HEADLINE)
            .assertTextEquals(plural(R.plurals.summary_won_by_runs, 1, "Gully Boys", 1))
    }

    @Test
    fun aTie_saysMatchTied() {
        showContent(chase().bowl(Runs(6)).repeat(5, Runs(0)).ui())
        inner(SummaryTestTags.HEADLINE).assertTextEquals(string(R.string.summary_tied))
    }

    @Test
    fun theFinishDetails_showBallsToSpareAndTheLastBallChase() {
        showContent(chaseWon().ui())

        inner(SummaryTestTags.FINISH)
            .assertTextEquals(plural(R.plurals.summary_balls_to_spare, 4, 4))
        node(SummaryTestTags.LAST_BALL).assert(
            hasText(
                string(
                    R.string.summary_needed,
                    plural(R.plurals.summary_runs, 1, 1),
                    plural(R.plurals.summary_last_balls, 5, 5)
                ).uppercase()
            )
        )
    }

    // SUM-04 and SUM-05

    @Test
    fun bothInningsAreShown_inBattingOrder() {
        showContent(chaseWon().ui())

        // On this tall screen both cards are on screen at once, so compare them at one scroll.
        val first = revealInInnings(1, SummaryTestTags.innings(1))
            .fetchSemanticsNode().boundsInRoot
        val second = node(SummaryTestTags.innings(2)).fetchSemanticsNode().boundsInRoot
        assertTrue("Both cards should be placed", second.height > 0f)
        assertTrue("1st innings should come first", first.bottom <= second.top)
        node(SummaryTestTags.inningsHeader(1)).assert(hasText("Gully Boys"))
        node(SummaryTestTags.inningsHeader(2)).assert(hasText("Royal Challengers"))
        node(SummaryTestTags.inningsHeader(1)).assert(hasText("6"))
        node(SummaryTestTags.inningsHeader(2)).assert(hasText("7"))
    }

    @Test
    fun theWinnerRow_showsWinner_andTheOtherShowsRunnerUp() {
        showContent(chaseWon().ui())
        val winner = string(R.string.summary_winner).uppercase()
        val runnerUp = string(R.string.summary_runner_up).uppercase()

        revealInInnings(1, SummaryTestTags.inningsHeader(1))
            .assert(hasText(runnerUp))
            .assert(hasText(winner).not())
        revealInInnings(2, SummaryTestTags.inningsHeader(2)).assert(hasText(winner))
        inner(SummaryTestTags.winnerChip(2)).assertIsDisplayed()
        node(SummaryTestTags.inningsHeader(2)).assertContentDescriptionEquals(
            string(
                R.string.summary_innings_spoken_status,
                string(
                    R.string.summary_innings_spoken,
                    string(R.string.summary_innings_second),
                    "Royal Challengers",
                    plural(R.plurals.summary_runs, 7, 7),
                    plural(R.plurals.summary_wickets, 0, 0),
                    string(R.string.summary_overs_value, 0, 2)
                ),
                string(R.string.summary_winner)
            )
        )
    }

    @Test
    fun aTie_showsNoWinner() {
        showContent(chase().bowl(Runs(6)).repeat(5, Runs(0)).ui())
        val winner = string(R.string.summary_winner).uppercase()

        revealInInnings(1, SummaryTestTags.inningsHeader(1)).assert(hasText(winner).not())
        inner(SummaryTestTags.winnerChip(1)).assertDoesNotExist()
        revealInInnings(2, SummaryTestTags.inningsHeader(2)).assert(hasText(winner).not())
        inner(SummaryTestTags.winnerChip(2)).assertDoesNotExist()
    }

    @Test
    fun theScorecards_showEachBatterAndBowler_andHowTheyWereOut() {
        // Farhan is bowled by Sameer; Player 3 takes a single, then Bunty hits the winning six.
        showContent(chase().bowl(Wicket(Dismissal.BOWLED), Runs(1), Runs(6)).ui())

        revealInInnings(1, SummaryTestTags.batter(1, 0)).assert(hasText("Sameer"))
        val farhan = revealInInnings(2, SummaryTestTags.batter(2, 0))
        farhan.assert(hasText("Farhan"))
        farhan.assert(hasText(string(R.string.summary_out_bowled, "Sameer")))
        val hitter = node(SummaryTestTags.batter(2, 1))
        hitter.assert(hasText("Bunty"))
        hitter.assert(hasText(string(R.string.summary_winning_six).uppercase()))
        node(SummaryTestTags.batter(2, 2))
            .assert(hasText(string(R.string.summary_player_default, 3)))
            .assert(hasText(string(R.string.summary_not_out)))
        revealInInnings(2, SummaryTestTags.bowler(2, 0)).assert(hasText("Sameer"))
    }

    @Test
    fun aBatterRow_isReadAsOneSentence() {
        showContent(chaseWon().ui())

        revealInInnings(1, SummaryTestTags.batter(1, 0)).assertContentDescriptionEquals(
            string(
                R.string.summary_batter_spoken,
                "Sameer",
                string(R.string.summary_not_out),
                plural(R.plurals.summary_runs, 3, 3),
                plural(R.plurals.summary_balls, 3, 3),
                plural(R.plurals.summary_fours, 0, 0),
                plural(R.plurals.summary_sixes, 0, 0),
                string(R.string.summary_one_decimal, 100, 0)
            )
        )
    }

    @Test
    fun thePlayerOfTheMatch_isShownWithTheirPoints() {
        showContent(chaseWon().ui())

        revealItem(
            SummaryListKeys.PLAYER_OF_THE_MATCH,
            SummaryTestTags.PLAYER_OF_THE_MATCH
        ).assertIsDisplayed()
        val description = node(SummaryTestTags.PLAYER_OF_THE_MATCH).fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription].single()
        val expected = "Player of the match: Farhan, Royal Challengers"
        assertTrue(description, description.startsWith(expected))
    }

    // SUM-08

    @Test
    fun newMatch_sendsItsAction() {
        showContent(chaseWon().ui())

        revealItem(SummaryListKeys.NEW_MATCH, SummaryTestTags.NEW_MATCH).performClick()

        assertEquals(listOf(SummaryAction.NewMatchClicked), actions)
    }

    @Test
    fun newMatch_hasAFullSizeTouchTarget() {
        showContent(chaseWon().ui())

        revealItem(SummaryListKeys.NEW_MATCH, SummaryTestTags.NEW_MATCH)
            .assertTouchHeightIsEqualTo(Dimensions.ActionButtonHeight)
    }

    // HIS-01: the way into Match History

    @Test
    fun matchHistory_sendsItsAction_andCanBeTouched() {
        showContent(chaseWon().ui())

        revealItem(SummaryListKeys.HISTORY, SummaryTestTags.HISTORY)
            .assertTextEquals(string(R.string.summary_history).uppercase())
            .assertTouchHeightIsEqualTo(Dimensions.MinTouchTarget)
            .performClick()

        assertEquals(listOf(SummaryAction.HistoryClicked), actions)
    }

    // SUM-10

    @Test
    fun theErrorState_showsTryAgainAndBackToSetup() {
        showContent(buildSummaryUiState(SummarySession.Failed(AppError.Storage), true))

        composeTestRule.onNodeWithText(string(R.string.summary_error_not_saved)).assertIsDisplayed()
        node(SummaryTestTags.ERROR_RETRY).assertIsDisplayed().performClick()
        node(SummaryTestTags.ERROR_BACK).assertIsDisplayed().performClick()

        assertEquals(listOf(SummaryAction.RetryClicked, SummaryAction.BackToSetupClicked), actions)
    }

    @Test
    fun aMissingMatch_hasNoTryAgain() {
        showContent(buildSummaryUiState(SummarySession.Failed(AppError.NotFound), true))

        composeTestRule.onNodeWithText(string(R.string.summary_error_not_found)).assertIsDisplayed()
        node(SummaryTestTags.ERROR_RETRY).assertDoesNotExist()
        node(SummaryTestTags.ERROR_BACK).assertIsDisplayed()
    }

    @Test
    fun loading_saysTheResultIsComing() {
        showContent(SummaryUiState.Loading)

        node(SummaryTestTags.LOADING).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.summary_loading)).assertIsDisplayed()
    }

    // Undo from the final result

    @Test
    fun theUndoButton_asksFirst() {
        showScreen(chaseWon().ui())

        node(SummaryTestTags.UNDO_BUTTON)
            .assertIsDisplayed()
            .assertContentDescriptionEquals(string(R.string.summary_undo))
            .assertTouchHeightIsEqualTo(Dimensions.MinTouchTarget)
            .performClick()

        assertEquals(listOf(SummaryAction.UndoClicked), actions)
    }

    @Test
    fun theUndoDialog_confirmsOrKeepsTheResult() {
        showScreen(chaseWon().ui(dialog = SummaryDialog.ConfirmUndo))

        node(SummaryTestTags.UNDO_DIALOG).assertIsDisplayed()
        node(SummaryTestTags.UNDO_DISMISS).performClick()
        node(SummaryTestTags.UNDO_CONFIRM).performClick()

        assertEquals(listOf(SummaryAction.DialogDismissed, SummaryAction.UndoConfirmed), actions)
    }

    @Test
    fun undoIsHidden_whileAnotherMatchIsBeingPlayed() {
        showScreen(chaseWon().ui(undoAllowed = false))

        node(SummaryTestTags.UNDO_BUTTON).assertDoesNotExist()
    }

    @Test
    fun undoWaits_whileItIsRunning() {
        val ready = chaseWon().ui() as SummaryUiState.Ready
        showScreen(ready.copy(isUndoing = true))

        node(SummaryTestTags.UNDO_BUTTON).assertIsNotEnabled()
    }

    // App bars

    @Test
    fun theSummaryTabIsSelected_andTheOtherTabsSendTheirAction() {
        showScreen(chaseWon().ui())

        node(AppBottomBarTestTags.tab(AppTab.SUMMARY)).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)
        )
        node(AppBottomBarTestTags.tab(AppTab.SETUP)).performClick()
        node(SummaryTestTags.PROFILE_BUTTON).performClick()

        assertEquals(
            listOf(SummaryAction.TabSelected(AppTab.SETUP), SummaryAction.ProfileClicked),
            actions
        )
    }

    // Accessibility

    @Test
    fun theHeadline_isAnnouncedFirst() {
        showScreen(chaseWon().ui())

        inner(SummaryTestTags.HEADLINE)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            )
        // The result's scroll column is read before the app bars.
        node(SummaryTestTags.SCROLL)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.TraversalIndex, -1f))
    }

    @Test
    fun rightToLeft_putsTheScoreOnTheLeft() {
        showScreen(chaseWon().ui(), layoutDirection = LayoutDirection.Rtl)

        val header = revealInInnings(1, SummaryTestTags.inningsHeader(1))
            .fetchSemanticsNode().boundsInRoot
        val score = inner(SummaryTestTags.inningsScore(1)).fetchSemanticsNode().boundsInRoot
        assertTrue("The score should sit at the left in RTL", score.right < header.center.x)
    }

    private companion object {
        const val FINISHED_AT = "Nov 26, 2026, 4:45 PM"

        /** Tall enough that nothing scrolls under the bars while touch targets are measured. */
        val TALL_PHONE = DpSize(411.dp, 1600.dp)
    }
}
