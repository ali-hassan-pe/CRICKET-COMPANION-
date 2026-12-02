package com.gullycricket.feature.scorepad

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DarkMode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.LayoutDirection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.AppBottomBarTestTags
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.scoring.BatterEnd
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.ScoredMatch
import com.gullycricket.testing.MatchScript
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import com.gullycricket.ui.BaseComposeTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** UI tests for the stateless scorepad, fed with real scored matches (spec, UI tests). */
class ScorepadScreenTest : BaseComposeTest() {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val actions = mutableListOf<ScorepadAction>()

    /** 5 overs, 6 a side, with some players named. */
    private val settings = matchSettings(
        teamOneName = "Gully Kings",
        teamTwoName = "Street Tigers",
        oversPerInnings = 5,
        playersPerSide = 6,
        teamOnePlayers = listOf("Sameer", "Ali", "", "Bilal", "", ""),
        teamTwoPlayers = listOf("Rohan", "Kabir", "", "", "", "")
    )

    private fun ready(): MatchScript = settings.script().makePicks()

    private fun MatchScript.ui(
        input: KeypadInput = KeypadInput.None,
        menuOpen: Boolean = false,
        dialog: ScorepadDialog? = null
    ): ScorepadUiState = buildScorepadUiState(
        ScorepadSession.Active(
            scored = ScoredMatch(match(settings = settings, events = events), state),
            input = input,
            menuOpen = menuOpen,
            dialog = dialog
        )
    )

    private fun showScreen(
        state: ScorepadUiState,
        phoneInDarkMode: Boolean = false,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        screenSize: DpSize = PHONE
    ) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.DarkMode(phoneInDarkMode) then
                    DeviceConfigurationOverride.LayoutDirection(layoutDirection) then
                    DeviceConfigurationOverride.ForcedSize(screenSize)
            ) {
                CricketCompanionTheme {
                    ScorepadScreen(state = state, onAction = { actions += it })
                }
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun inner(tag: String) = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)

    private fun string(@StringRes id: Int, vararg args: Any): String = context.getString(id, *args)

    private fun plural(@PluralsRes id: Int, count: Int): String =
        context.resources.getQuantityString(id, count, count)

    private fun namedCheck(tag: String, check: () -> Unit) {
        runCatching(check).onFailure { failure ->
            throw AssertionError("$tag: ${failure.message}", failure)
        }
    }

    // The app looks the same whatever the phone's light/dark setting.

    @Test
    fun theScoreboardShowsTheScoreOversAndRunRate_phoneInLightMode() {
        showScreen(ready().bowl(Runs(4), Runs(6), MatchEvent.Wide).ui(), phoneInDarkMode = false)
        assertScoreboardShows11For0()
    }

    @Test
    fun theScoreboardShowsTheScoreOversAndRunRate_phoneInDarkMode() {
        showScreen(ready().bowl(Runs(4), Runs(6), MatchEvent.Wide).ui(), phoneInDarkMode = true)
        assertScoreboardShows11For0()
    }

    private fun assertScoreboardShows11For0() {
        val overs = string(R.string.scorepad_overs, 0, 2)
        node(ScorepadTestTags.SCORE).assertContentDescriptionEquals(
            string(
                R.string.scorepad_score_spoken,
                plural(R.plurals.scorepad_runs, 11),
                plural(R.plurals.scorepad_wickets, 0),
                overs
            )
        )
        inner(ScorepadTestTags.OVERS).assertTextEquals(overs)
        // 11 runs off 2 balls is 33.00 an over.
        node(ScorepadTestTags.RUN_RATE).assert(hasText(string(R.string.scorepad_rate, 33, 0)))
        node(ScorepadTestTags.MAX_OVERS).assertIsDisplayed()
    }

    @Test
    fun theBattersAndBowlerAreNamed_andTheStrikerIsMarked() {
        showScreen(ready().bowl(Runs(4)).ui())

        node(ScorepadTestTags.STRIKER).assert(hasText("Sameer"))
        node(ScorepadTestTags.NON_STRIKER).assert(hasText("Ali"))
        node(ScorepadTestTags.BOWLER).assert(hasText("Rohan"))
        inner(ScorepadTestTags.STRIKER).assertIsDisplayed()
        node(ScorepadTestTags.STRIKER).assert(
            hasContentDescriptionPart(string(R.string.scorepad_on_strike, "Sameer"))
        )
    }

    // SCO-02: the chase line shows only in the second innings

    @Test
    fun theChaseLineIsHiddenInTheFirstInnings() {
        showScreen(ready().bowl(Runs(4)).ui())

        node(ScorepadTestTags.CHASE).assertDoesNotExist()
        node(ScorepadTestTags.TARGET).assertDoesNotExist()
        node(ScorepadTestTags.REQUIRED_RATE).assertDoesNotExist()
    }

    @Test
    fun theChaseLineShowsInTheSecondInnings() {
        // Tall enough for everything: this test is about what shows, not where.
        showScreen(
            ready().bowl(Runs(6), Runs(4)).startChase().bowl(Runs(1)).ui(),
            screenSize = TALL_PHONE
        )

        node(ScorepadTestTags.CHASE).assertIsDisplayed()
        // The design's one-line shorthand on screen, the full sentence for TalkBack.
        node(ScorepadTestTags.CHASE).assert(
            hasText(string(R.string.scorepad_need_short, 10, 29).uppercase())
        )
        node(ScorepadTestTags.CHASE).assert(
            hasContentDescriptionPart(
                string(
                    R.string.scorepad_need,
                    plural(R.plurals.scorepad_runs, 10),
                    plural(R.plurals.scorepad_balls, 29)
                )
            )
        )
        // The target and the first innings sit inside the header, which TalkBack reads as one.
        inner(ScorepadTestTags.TARGET).assertTextEquals(string(R.string.scorepad_target_short, 11))
        node(ScorepadTestTags.REQUIRED_RATE).assertIsDisplayed()
        inner(ScorepadTestTags.OTHER_INNINGS).assertIsDisplayed()
    }

    // SCO-03: the keys send their actions and are at least 72dp tall

    @Test
    fun eachRunKeySendsItsRuns() {
        showScreen(ready().ui())

        listOf(0, 1, 2, 3, 4, 6).forEach { runs ->
            node(ScorepadTestTags.runs(runs)).performClick()
        }

        assertEquals(listOf(0, 1, 2, 3, 4, 6).map { ScorepadAction.RunsClicked(it) }, actions)
    }

    @Test
    fun wicketWideNoBallAndByesSendTheirActions() {
        showScreen(ready().ui())

        node(ScorepadTestTags.WICKET).performClick()
        node(ScorepadTestTags.WIDE).performClick()
        node(ScorepadTestTags.NO_BALL).performClick()
        node(ScorepadTestTags.BYES).performClick()

        assertEquals(
            listOf(
                ScorepadAction.WicketClicked,
                ScorepadAction.WideClicked,
                ScorepadAction.NoBallClicked,
                ScorepadAction.ByesClicked
            ),
            actions
        )
    }

    @Test
    fun scoringKeysAreAtLeast72dpTall() {
        showScreen(ready().ui())

        val keys = listOf(0, 1, 2, 3, 4, 6).map(ScorepadTestTags::runs) + listOf(
            ScorepadTestTags.WIDE,
            ScorepadTestTags.NO_BALL,
            ScorepadTestTags.BYES,
            ScorepadTestTags.WICKET,
            ScorepadTestTags.UNDO
        )
        keys.forEach { tag ->
            namedCheck(tag) { node(tag).assertHeightIsAtLeast(Dimensions.KeyMinHeight) }
        }
    }

    // SCO-04: ball chips are described for TalkBack

    @Test
    fun ballChipsInThisOverHaveContentDescriptions() {
        showScreen(
            ready().bowl(
                Runs(1),
                MatchEvent.Wide,
                MatchEvent.Wicket(Dismissal.CAUGHT)
            ).makePicks().ui()
        )

        val firstBall = string(R.string.scorepad_overs, 0, 1)
        node(ScorepadTestTags.ball(0)).assertContentDescriptionEquals(
            string(R.string.scorepad_ball_spoken, firstBall, plural(R.plurals.scorepad_runs, 1))
        )
        node(ScorepadTestTags.ball(1)).assertContentDescriptionEquals(
            string(
                R.string.scorepad_ball_spoken,
                string(R.string.scorepad_overs, 0, 2),
                string(R.string.scorepad_ball_wide)
            )
        )
        node(ScorepadTestTags.ball(2)).assertContentDescriptionEquals(
            string(
                R.string.scorepad_ball_spoken,
                string(R.string.scorepad_overs, 0, 2),
                string(R.string.scorepad_ball_wicket, string(R.string.scorepad_dismissal_caught))
            )
        )
        // Four legal balls still to come, each described too.
        node(ScorepadTestTags.ball(6)).assertContentDescriptionEquals(
            string(
                R.string.scorepad_ball_spoken,
                string(R.string.scorepad_overs, 0, 6),
                string(R.string.scorepad_ball_upcoming)
            )
        )
    }

    // SCO-05: undo

    @Test
    fun undoIsDisabledWhenThereIsNothingToUndo() {
        showScreen(settings.script().makePicks().ui().withNoUndo())

        node(ScorepadTestTags.UNDO).assertIsNotEnabled()
        node(ScorepadTestTags.UNDO).performClick()
        assertTrue(actions.isEmpty())
    }

    @Test
    fun undoOnTheKeyAndOnTheStatusStripSendUndo() {
        showScreen(ready().bowl(Runs(2)).ui())

        node(ScorepadTestTags.UNDO).assertIsEnabled().performClick()
        // On a phone the score area keeps its bottom in view, so the strip may start scrolled up.
        node(ScorepadTestTags.STATUS_UNDO).performScrollTo().performClick()

        assertEquals(listOf(ScorepadAction.UndoClicked, ScorepadAction.UndoClicked), actions)
        composeTestRule.onNodeWithText(
            string(
                R.string.scorepad_status_ball,
                string(R.string.scorepad_overs, 0, 1),
                plural(R.plurals.scorepad_runs, 2)
            )
        ).assertIsDisplayed()
    }

    // SCO-06: innings break

    @Test
    fun theInningsBreakPanelReplacesTheScoringKeys() {
        showScreen(ready().bowl(Runs(6)).record(MatchEvent.EndInnings).ui())

        node(ScorepadTestTags.BREAK_PANEL).assertIsDisplayed()
        node(ScorepadTestTags.KEYPAD).assertDoesNotExist()
        node(ScorepadTestTags.THIS_OVER).assertDoesNotExist()

        node(ScorepadTestTags.START_SECOND_INNINGS).performClick()
        node(ScorepadTestTags.BREAK_UNDO).performClick()
        assertEquals(
            listOf(ScorepadAction.StartSecondInningsClicked, ScorepadAction.UndoClicked),
            actions
        )
    }

    @Test
    fun endInningsIsHiddenDuringTheBreak() {
        showScreen(ready().bowl(Runs(6)).record(MatchEvent.EndInnings).ui(menuOpen = true))

        node(ScorepadTestTags.MENU_END_INNINGS).assertDoesNotExist()
        node(ScorepadTestTags.MENU_SWAP).assertDoesNotExist()
        node(ScorepadTestTags.MENU_QUIT).assertIsDisplayed()
    }

    // SCO-08: menu and confirmations

    @Test
    fun theMenuOffersSwapEndInningsAndQuit_andSendsEach() {
        showScreen(ready().ui(menuOpen = true))

        node(ScorepadTestTags.MENU_SWAP).performClick()
        node(ScorepadTestTags.MENU_END_INNINGS).performClick()
        node(ScorepadTestTags.MENU_QUIT).performClick()

        assertEquals(
            listOf(
                ScorepadAction.SwapStrikeClicked,
                ScorepadAction.EndInningsClicked,
                ScorepadAction.QuitClicked
            ),
            actions
        )
    }

    @Test
    fun theMenuButtonOpensTheMenu() {
        showScreen(ready().ui())

        node(ScorepadTestTags.MENU_BUTTON).performClick()

        assertEquals(listOf(ScorepadAction.MenuClicked), actions)
    }

    @Test
    fun endInningsAsksFirst() {
        showScreen(ready().bowl(Runs(4)).ui(dialog = ScorepadDialog.ConfirmEndInnings))

        node(ScorepadTestTags.END_INNINGS_DIALOG).assertIsDisplayed()
        node(ScorepadTestTags.END_INNINGS_CONFIRM).performClick()
        node(ScorepadTestTags.DIALOG_DISMISS).performClick()

        assertEquals(
            listOf(ScorepadAction.EndInningsConfirmed, ScorepadAction.DialogDismissed),
            actions
        )
    }

    @Test
    fun quitAsksFirst() {
        showScreen(ready().ui(dialog = ScorepadDialog.ConfirmQuit))

        node(ScorepadTestTags.QUIT_DIALOG).assertIsDisplayed()
        node(ScorepadTestTags.QUIT_CONFIRM).performClick()

        assertEquals(listOf(ScorepadAction.QuitConfirmed), actions)
    }

    // Picking players, the dismissal and byes

    @Test
    fun theOpenersPickerSendsTheTappedPlayer() {
        showScreen(settings.script().ui())

        node(ScorepadTestTags.PICKER).assertIsDisplayed()
        node(ScorepadTestTags.KEYPAD).assertDoesNotExist()
        node(ScorepadTestTags.player(PlayerPick.STRIKER, 0)).assert(hasText("Sameer"))
        node(ScorepadTestTags.player(PlayerPick.STRIKER, 2))
            .assert(hasText(string(R.string.scorepad_player_default, 3)))
            .performClick()

        assertEquals(listOf(ScorepadAction.PlayerPicked(PlayerPick.STRIKER, 2)), actions)
    }

    @Test
    fun lastOversBowlerCannotBePicked() {
        showScreen(ready().repeat(6, Runs(1)).ui())

        node(ScorepadTestTags.player(PlayerPick.BOWLER, 0)).assertIsNotEnabled()
        node(ScorepadTestTags.player(PlayerPick.BOWLER, 1)).assertIsEnabled().performClick()
        node(ScorepadTestTags.PICKER_UNDO).performClick()

        assertEquals(
            listOf(ScorepadAction.PlayerPicked(PlayerPick.BOWLER, 1), ScorepadAction.UndoClicked),
            actions
        )
    }

    @Test
    fun theDismissalPickerSendsEachWayOut_andCancel() {
        showScreen(ready().ui(input = KeypadInput.Dismissal))

        Dismissal.entries.forEach { dismissal ->
            node(ScorepadTestTags.dismissal(dismissal)).performClick()
        }
        node(ScorepadTestTags.PICK_CANCEL).performClick()

        assertEquals(
            Dismissal.entries.map { ScorepadAction.DismissalChosen(it) } +
                ScorepadAction.PickCancelled,
            actions
        )
    }

    @Test
    fun systemBack_onAPicker_cancelsIt_asItsCancelButtonDoes() {
        showScreen(ready().ui(input = KeypadInput.Byes))

        Espresso.pressBack()

        assertEquals(listOf(ScorepadAction.PickCancelled), actions)
    }

    @Test
    fun theMatchOverPanel_opensTheSummary() {
        showScreen(ready().bowl(Runs(1)).startChase().bowl(Runs(2)).ui())

        node(ScorepadTestTags.MATCH_OVER).assertIsDisplayed()
        node(ScorepadTestTags.VIEW_SUMMARY).performClick()

        assertEquals(listOf(ScorepadAction.ViewSummaryClicked), actions)
    }

    @Test
    fun theRunOutPickerNamesBothBatters() {
        showScreen(ready().ui(input = KeypadInput.RunOutBatter))

        node(ScorepadTestTags.runOut(BatterEnd.STRIKER)).assert(hasText("Sameer"))
        node(ScorepadTestTags.runOut(BatterEnd.NON_STRIKER)).assert(hasText("Ali")).performClick()

        assertEquals(listOf(ScorepadAction.RunOutBatterChosen(BatterEnd.NON_STRIKER)), actions)
    }

    @Test
    fun theByesPickerOffersOneToFour() {
        showScreen(ready().ui(input = KeypadInput.Byes))

        (1..4).forEach { runs ->
            node(ScorepadTestTags.byes(runs))
                .assertHeightIsAtLeast(Dimensions.KeyMinHeight)
                .performClick()
        }

        assertEquals((1..4).map { ScorepadAction.ByesChosen(it) }, actions)
    }

    // Loading, errors, top bar and tabs

    @Test
    fun loadingShowsAProgressMessage() {
        showScreen(ScorepadUiState.Loading)

        node(ScorepadTestTags.LOADING).assertIsDisplayed()
    }

    @Test
    fun anErrorExplains_andBackToSetupSendsItsAction() {
        showScreen(ScorepadUiState.Error(UiText.StringResource(R.string.scorepad_error_not_found)))

        node(ScorepadTestTags.ERROR).assertIsDisplayed()
        composeTestRule.onNodeWithText(
            string(R.string.scorepad_error_not_found)
        ).assertIsDisplayed()
        node(ScorepadTestTags.ERROR_BACK).performClick()

        assertEquals(listOf(ScorepadAction.BackToSetupClicked), actions)
    }

    @Test
    fun liveIsTheSelectedTab_andTheProfileAndTabsSendTheirActions() {
        showScreen(ready().ui())

        node(AppBottomBarTestTags.tab(AppTab.LIVE)).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)
        )
        node(ScorepadTestTags.PROFILE_BUTTON).performClick()
        node(AppBottomBarTestTags.tab(AppTab.SETUP)).performClick()

        assertEquals(
            listOf(ScorepadAction.ProfileClicked, ScorepadAction.TabSelected(AppTab.SETUP)),
            actions
        )
    }

    // Accessibility and any-language layout

    @Test
    fun smallControlsStillHave48dpTouchTargets() {
        // Tall enough that nothing scrolls: a control at a scroll edge has its touch area clipped.
        showScreen(ready().bowl(Runs(1)).ui(), screenSize = TALL_PHONE)

        namedCheck(ScorepadTestTags.PROFILE_BUTTON) {
            node(ScorepadTestTags.PROFILE_BUTTON)
                .assertTouchHeightIsEqualTo(Dimensions.MinTouchTarget)
                .assertTouchWidthIsEqualTo(Dimensions.MinTouchTarget)
        }
        namedCheck(ScorepadTestTags.STATUS_UNDO) {
            node(ScorepadTestTags.STATUS_UNDO).assertTouchHeightIsEqualTo(Dimensions.MinTouchTarget)
        }
    }

    @Test
    fun rightToLeft_mirrorsTheKeypad() {
        showScreen(ready().ui(), layoutDirection = LayoutDirection.Rtl)

        val dot = node(ScorepadTestTags.runs(0)).fetchSemanticsNode().boundsInRoot
        val single = node(ScorepadTestTags.runs(1)).fetchSemanticsNode().boundsInRoot
        val wicket = node(ScorepadTestTags.WICKET).fetchSemanticsNode().boundsInRoot
        val undo = node(ScorepadTestTags.UNDO).fetchSemanticsNode().boundsInRoot

        assertTrue("0 should be right of 1 in RTL", dot.left > single.right)
        assertTrue("Undo should be left of Wicket in RTL", undo.right < wicket.left)
    }

    @Test
    fun anUrduTeamNameAndPlayerNamesShowAsTyped() {
        val urdu = matchSettings(
            teamOneName = "گلی بوائز",
            playersPerSide = 4,
            teamOnePlayers = listOf("سمیر", "علی", "", "")
        )
        val script = urdu.script().makePicks().bowl(Runs(1))
        showScreen(
            buildScorepadUiState(
                ScorepadSession.Active(
                    ScoredMatch(match(settings = urdu, events = script.events), script.state)
                )
            ),
            layoutDirection = LayoutDirection.Rtl
        )

        node(ScorepadTestTags.HEADER).assert(hasText("گلی بوائز"))
        node(ScorepadTestTags.STRIKER).assert(hasText("علی"))
    }

    @Test
    fun onAPhone_theWholeScoreAndThisOverStayAboveTheKeys_inTheChase() {
        showScreen(ready().bowl(Runs(6), Runs(4)).startChase().bowl(Runs(1), MatchEvent.Wide).ui())

        listOf(
            ScorepadTestTags.SCORE,
            ScorepadTestTags.CHASE,
            ScorepadTestTags.THIS_OVER,
            ScorepadTestTags.KEYPAD
        ).forEach { tag ->
            namedCheck(tag) {
                val node = node(tag).assertIsDisplayed().fetchSemanticsNode()
                // Clipped bounds as tall as the node itself: nothing of it is scrolled away.
                assertEquals(node.size.height.toFloat(), node.boundsInRoot.height, EDGE_SLACK)
            }
        }
    }

    @Test
    fun aLongInningsScoreStillFitsOnASmallPhone() {
        val ready = ready().ui() as ScorepadUiState.Ready
        val longInnings = ready.copy(
            scoreboard = ready.scoreboard.copy(
                runs = 125,
                wickets = 10,
                overs = UiText.Dynamic("12.4"),
                maxOvers = UiText.Dynamic("Max 20.0 ov")
            )
        )
        showScreen(longInnings, screenSize = DpSize(320.dp, 640.dp))

        val width = node(ScorepadTestTags.SCREEN).fetchSemanticsNode().boundsInRoot.width
        val score = node(ScorepadTestTags.SCORE).fetchSemanticsNode().boundsInRoot
        val limit = node(ScorepadTestTags.MAX_OVERS).fetchSemanticsNode().boundsInRoot
        assertTrue("the score runs off screen", score.right <= width)
        assertTrue("the overs limit runs off screen", limit.right <= width)
        assertTrue("the score and the overs limit overlap", !score.overlaps(limit))
    }

    private fun ScorepadUiState.withNoUndo(): ScorepadUiState =
        (this as ScorepadUiState.Ready).copy(canUndo = false)

    /** Matches a node whose text, merged from its children, contains [text]. */
    private fun hasText(text: String) = androidx.compose.ui.test.hasText(text, substring = true)

    private fun hasContentDescriptionPart(text: String) =
        androidx.compose.ui.test.hasContentDescription(text, substring = true)

    private companion object {
        val PHONE = DpSize(411.dp, 891.dp)
        val TALL_PHONE = DpSize(411.dp, 1600.dp)

        /** Rounding between dp and px can put an edge a fraction of a pixel out. */
        const val EDGE_SLACK = 1f
    }
}
