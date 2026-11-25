package com.gullycricket.feature.setup

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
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
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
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
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.setup.PlayerNameError
import com.gullycricket.domain.setup.TeamNameError
import com.gullycricket.domain.setup.TossDecision
import com.gullycricket.feature.setup.SetupTestTags.battingFirst
import com.gullycricket.feature.setup.SetupTestTags.clearButton
import com.gullycricket.feature.setup.SetupTestTags.oversQuickPick
import com.gullycricket.feature.setup.SetupTestTags.teamField
import com.gullycricket.ui.BaseComposeTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** UI tests for the stateless [SetupScreen], fed with fake state (guidelines §7.3). */
class SetupScreenTest : BaseComposeTest() {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val actions = mutableListOf<SetupAction>()

    private fun showScreen(
        state: SetupUiState = SetupUiState(),
        phoneInDarkMode: Boolean = false,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
        screenSize: DpSize? = null
    ) {
        val sizeOverride = screenSize?.let { DeviceConfigurationOverride.ForcedSize(it) }
        val baseOverride = DeviceConfigurationOverride.DarkMode(phoneInDarkMode) then
            DeviceConfigurationOverride.LayoutDirection(layoutDirection)
        composeTestRule.setContent {
            DeviceConfigurationOverride(
                sizeOverride?.let { baseOverride then it } ?: baseOverride
            ) {
                CricketCompanionTheme {
                    SetupScreen(state = state, onAction = { actions += it })
                }
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun string(@StringRes id: Int, vararg args: Any): String = context.getString(id, *args)

    private fun plural(@PluralsRes id: Int, count: Int): String =
        context.resources.getQuantityString(id, count, count)

    private fun filledState(battingFirst: TeamSide = TeamSide.TEAM_ONE) = SetupUiState(
        teamOne = teamFieldUi(TeamSide.TEAM_ONE, TEAM_ONE, null, battingFirst),
        teamTwo = teamFieldUi(TeamSide.TEAM_TWO, TEAM_TWO, null, battingFirst),
        battingFirst = battingFirst,
        start = StartUi(isEnabled = true, hint = null)
    )

    /** Runs [check] and names [tag] in any failure, so a list of checks says which failed. */
    private fun namedCheck(tag: String, check: () -> Unit) {
        runCatching(check).onFailure { failure ->
            throw AssertionError("$tag: ${failure.message}", failure)
        }
    }

    private val unfinishedMatch = UnfinishedMatchUi(
        teams = UiText.Dynamic("$TEAM_ONE vs $TEAM_TWO"),
        details = UiText.Dynamic("5 overs · 6 a side")
    )

    private fun assertNameFieldsAndStartShown() {
        node(teamField(TeamSide.TEAM_ONE)).performScrollTo().assertIsDisplayed()
        node(teamField(TeamSide.TEAM_TWO)).performScrollTo().assertIsDisplayed()
        node(SetupTestTags.START_BUTTON).performScrollTo().assertIsDisplayed()
    }

    // The app looks the same whatever the phone's light/dark setting (guidelines §7.3).

    @Test
    fun nameFieldsAndStartButtonAreShown_phoneInLightMode() {
        showScreen(phoneInDarkMode = false)

        assertNameFieldsAndStartShown()
    }

    @Test
    fun nameFieldsAndStartButtonAreShown_phoneInDarkMode() {
        showScreen(phoneInDarkMode = true)

        assertNameFieldsAndStartShown()
    }

    // SET-01 and SET-02

    @Test
    fun typingInEachField_sendsThatTeamsNameAction() {
        showScreen()

        node(teamField(TeamSide.TEAM_ONE)).performTextInput(TEAM_ONE)
        assertEquals(SetupAction.TeamOneNameChanged(TEAM_ONE), actions.last())

        node(teamField(TeamSide.TEAM_TWO)).performTextInput(TEAM_TWO)
        assertEquals(SetupAction.TeamTwoNameChanged(TEAM_TWO), actions.last())
    }

    @Test
    fun emptyFields_showTheSpecPlaceholders() {
        showScreen()

        composeTestRule.onNodeWithText(string(R.string.setup_team_one_placeholder)).assertExists()
        composeTestRule.onNodeWithText(string(R.string.setup_team_two_placeholder)).assertExists()
    }

    @Test
    fun anErrorIsShownUnderTheFieldAndReadAsAnError() {
        showScreen(
            SetupUiState(
                teamOne = teamFieldUi(TeamSide.TEAM_ONE, "", TeamNameError.BLANK, TeamSide.TEAM_ONE)
            )
        )

        node(SetupTestTags.teamError(TeamSide.TEAM_ONE))
            .assertTextEquals(string(R.string.setup_error_team_name_blank))
        node(teamField(TeamSide.TEAM_ONE))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
    }

    @Test
    fun theCounterAndTheTeamsRoleAreShown() {
        showScreen(filledState())

        node(SetupTestTags.teamCounter(TeamSide.TEAM_ONE))
            .assertTextEquals(string(R.string.setup_team_name_counter, TEAM_ONE.length, 20))
        node(SetupTestTags.teamRole(TeamSide.TEAM_ONE)).assertTextEquals(
            string(R.string.setup_team_role_home, string(R.string.setup_team_role_bats_first))
        )
    }

    @Test
    fun theClearButtonEmptiesTheName_andOnlyShowsWhenThereIsAName() {
        showScreen(
            SetupUiState(
                teamOne = teamFieldUi(TeamSide.TEAM_ONE, TEAM_ONE, null, TeamSide.TEAM_ONE)
            )
        )

        node(clearButton(TeamSide.TEAM_TWO)).assertDoesNotExist()
        node(clearButton(TeamSide.TEAM_ONE)).performClick()

        assertEquals(SetupAction.TeamOneNameChanged(""), actions.last())
    }

    // SET-03

    @Test
    fun theOversValueAndLabelShowTheCurrentValue() {
        showScreen(SetupUiState(overs = OversUi(value = 12, label = oversLabel(12))))

        val twelveOvers = plural(R.plurals.setup_overs_value, 12)
        node(SetupTestTags.OVERS_LABEL).assertTextEquals(twelveOvers.uppercase())
        node(SetupTestTags.OVERS_VALUE).assertContentDescriptionEquals(twelveOvers)
        node(SetupTestTags.FORMAT_TAG)
            .assertTextEquals(string(R.string.setup_format_tag, 5, 6).uppercase())
    }

    @Test
    fun aQuickPickChipShowsItIsSelected_andSendsItsOvers() {
        showScreen()

        node(oversQuickPick(5)).assertIsSelected()
        node(oversQuickPick(16)).assertIsNotSelected().performScrollTo().performClick()

        assertEquals(SetupAction.OversChanged(16), actions.last())
    }

    @Test
    fun theSliderSendsTheNewOvers() {
        showScreen()

        node(SetupTestTags.OVERS_SLIDER).performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { setProgress ->
                setProgress(25f)
            }

        assertEquals(SetupAction.OversChanged(25), actions.last())
    }

    // SET-04

    @Test
    fun theMinusButtonIsDisabledAtTwoPlayers() {
        showScreen(SetupUiState(players = playersUi(2)))

        node(SetupTestTags.PLAYERS_DECREASE).performScrollTo().assertIsNotEnabled()
        node(SetupTestTags.PLAYERS_INCREASE).assertIsEnabled()
    }

    @Test
    fun thePlusButtonIsDisabledAtElevenPlayers() {
        showScreen(SetupUiState(players = playersUi(11)))

        node(SetupTestTags.PLAYERS_INCREASE).performScrollTo().assertIsNotEnabled()
        node(SetupTestTags.PLAYERS_DECREASE).assertIsEnabled()
    }

    @Test
    fun theStepperSendsItsActions_andTheRuleNamesTheWickets() {
        showScreen()

        node(SetupTestTags.PLAYERS_INCREASE).performScrollTo().performClick()
        assertEquals(SetupAction.IncreasePlayersClicked, actions.last())
        node(SetupTestTags.PLAYERS_DECREASE).performClick()
        assertEquals(SetupAction.DecreasePlayersClicked, actions.last())

        node(SetupTestTags.ALL_OUT_RULE)
            .assertTextContains(plural(R.plurals.setup_wickets, 5), substring = true)
    }

    // SET-05 and SET-06

    @Test
    fun selectingTeamTwo_sendsTheBattingFirstAction() {
        showScreen(filledState())

        node(battingFirst(TeamSide.TEAM_ONE)).performScrollTo().assertIsSelected()
        node(battingFirst(TeamSide.TEAM_TWO)).performClick()

        assertEquals(SetupAction.BattingFirstSelected(TeamSide.TEAM_TWO), actions.last())
    }

    @Test
    fun flipSendsTheToss_andTheResultIsShown() {
        val summary = string(R.string.setup_toss_summary_bat, TEAM_TWO)
        showScreen(filledState().copy(toss = TossUi(summary = UiText.Dynamic(summary))))

        node(SetupTestTags.TOSS_SUMMARY).performScrollTo().assertTextEquals(summary)
        node(SetupTestTags.TOSS_BUTTON).performClick()

        assertEquals(SetupAction.TossClicked, actions.last())
    }

    @Test
    fun theTossDialogShowsTheWinner_andSendsTheChoice() {
        showScreen(SetupUiState(dialog = SetupDialogUi.TossResult(UiText.Dynamic(TEAM_TWO))))

        node(SetupTestTags.TOSS_DIALOG).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.setup_toss_result_title, TEAM_TWO))
            .assertIsDisplayed()
        node(SetupTestTags.TOSS_BOWL).performClick()

        assertEquals(SetupAction.TossDecisionSelected(TossDecision.BOWL), actions.last())
    }

    // SET-07

    @Test
    fun startIsDisabledWhileTheFormIsInvalid_andSaysWhy() {
        showScreen()

        node(SetupTestTags.START_BUTTON).performScrollTo().assertIsNotEnabled()
        node(SetupTestTags.START_HINT).assertTextEquals(string(R.string.setup_start_hint))
    }

    @Test
    fun startSendsStartClicked_whenTheFormIsValid() {
        showScreen(filledState())

        node(SetupTestTags.START_BUTTON).performScrollTo().assertIsEnabled().performClick()

        assertEquals(SetupAction.StartClicked, actions.last())
    }

    @Test
    fun whileSaving_startShowsItIsWorking_andIgnoresTaps() {
        showScreen(
            filledState().copy(start = StartUi(isEnabled = false, isSaving = true, hint = null))
        )

        node(SetupTestTags.START_BUTTON).performScrollTo().assertIsNotEnabled().performClick()

        composeTestRule.onNodeWithText(string(R.string.setup_start_saving).uppercase())
            .assertExists()
        assertTrue(actions.isEmpty())
    }

    // SET-08

    @Test
    fun theResumeCardShows_whenThereIsAnUnfinishedMatch() {
        showScreen(SetupUiState(unfinishedMatch = unfinishedMatch))

        node(SetupTestTags.RESUME_CARD).assertIsDisplayed()
        node(SetupTestTags.RESUME_BUTTON).performClick()
        assertEquals(SetupAction.ResumeClicked, actions.last())
        node(SetupTestTags.DISCARD_BUTTON).performClick()
        assertEquals(SetupAction.DiscardMatchClicked, actions.last())
    }

    @Test
    fun thereIsNoResumeCard_withoutAnUnfinishedMatch() {
        showScreen()

        node(SetupTestTags.RESUME_CARD).assertDoesNotExist()
    }

    @Test
    fun theDiscardDialogConfirmsTheDiscard() {
        showScreen(
            SetupUiState(
                unfinishedMatch = unfinishedMatch,
                dialog = SetupDialogUi.ConfirmDiscardMatch(unfinishedMatch.teams)
            )
        )

        node(SetupTestTags.DISCARD_DIALOG).assertIsDisplayed()
        node(SetupTestTags.DISCARD_CONFIRM).performClick()

        assertEquals(SetupAction.DiscardMatchConfirmed, actions.last())
    }

    @Test
    fun theReplaceDialogConfirmsTheNewMatch() {
        showScreen(filledState().copy(dialog = SetupDialogUi.ConfirmReplaceMatch))

        node(SetupTestTags.REPLACE_DIALOG).assertIsDisplayed()
        node(SetupTestTags.REPLACE_CONFIRM).performClick()

        assertEquals(SetupAction.ReplaceMatchConfirmed, actions.last())
    }

    // The design's extras: profile button and bottom tabs

    @Test
    fun theProfileButtonSendsItsAction() {
        showScreen()

        node(SetupTestTags.PROFILE_BUTTON).performClick()

        assertEquals(SetupAction.ProfileClicked, actions.last())
    }

    @Test
    fun setupIsTheSelectedTab_andEachTabSendsItsAction() {
        showScreen()

        node(AppBottomBarTestTags.tab(AppTab.SETUP)).assertIsSelected()
        AppTab.entries.forEach { tab ->
            node(AppBottomBarTestTags.tab(tab)).performClick()
            assertEquals(SetupAction.TabSelected(tab), actions.last())
        }
    }

    // Accessibility and any-language layout

    @Test
    fun smallControlsStillHave48dpTouchTargets() {
        // A screen tall enough for the whole form: no control sits at a scroll edge, where the
        // viewport would clip the touch area it extends beyond its drawn size.
        showScreen(
            filledState().copy(unfinishedMatch = unfinishedMatch),
            screenSize = DpSize(PHONE_WIDTH, TALL_ENOUGH_FOR_WHOLE_FORM)
        )
        // The profile button sits in the fixed top bar, outside the scrolling form.
        node(SetupTestTags.PROFILE_BUTTON)
            .assertTouchHeightIsEqualTo(Dimensions.MinTouchTarget)
            .assertTouchWidthIsEqualTo(Dimensions.MinTouchTarget)
        val squareTargets = listOf(
            SetupTestTags.DISCARD_BUTTON,
            clearButton(TeamSide.TEAM_ONE),
            oversQuickPick(5),
            SetupTestTags.PLAYERS_DECREASE,
            SetupTestTags.PLAYERS_INCREASE
        )
        squareTargets.forEach { tag ->
            namedCheck(tag) {
                node(tag)
                    .assertTouchHeightIsEqualTo(Dimensions.MinTouchTarget)
                    .assertTouchWidthIsEqualTo(Dimensions.MinTouchTarget)
            }
        }
        listOf(SetupTestTags.RESUME_BUTTON, SetupTestTags.TOSS_BUTTON).forEach { tag ->
            namedCheck(tag) {
                node(tag).assertTouchHeightIsEqualTo(Dimensions.MinTouchTarget)
            }
        }
    }

    @Test
    fun rightToLeft_putsTheTeamBadgeOnTheRight() {
        showScreen(filledState(), layoutDirection = LayoutDirection.Rtl)

        val badge = node(SetupTestTags.teamBadge(TeamSide.TEAM_ONE)).fetchSemanticsNode()
        val field = node(teamField(TeamSide.TEAM_ONE)).fetchSemanticsNode()

        assertTrue(badge.boundsInRoot.left > field.boundsInRoot.right)
    }

    // Squads: optional player names

    private fun openSquad(names: List<String>, errors: List<PlayerNameError?> = emptyList()) =
        filledState().copy(
            teamOneSquad = squadUi(
                side = TeamSide.TEAM_ONE,
                teamName = UiText.Dynamic(TEAM_ONE),
                names = names,
                playersPerSide = 6,
                isOpen = true,
                errors = errors
            )
        )

    @Test
    fun aClosedSquadShowsNoFields_andItsToggleSendsTheAction() {
        showScreen(filledState())

        node(SetupTestTags.playerField(TeamSide.TEAM_ONE, 0)).assertDoesNotExist()
        node(SetupTestTags.squadToggle(TeamSide.TEAM_ONE))
            .performScrollTo()
            .assertHeightIsAtLeast(Dimensions.MinTouchTarget)
            .performClick()

        assertEquals(SetupAction.SquadToggled(TeamSide.TEAM_ONE), actions.last())
    }

    @Test
    fun anOpenSquadHasAFieldPerPlayer_andTypingSendsTheName() {
        showScreen(openSquad(names = emptyList()))

        (0 until 6).forEach { index ->
            node(SetupTestTags.playerField(TeamSide.TEAM_ONE, index))
                .performScrollTo()
                .assertIsDisplayed()
        }
        node(SetupTestTags.playerField(TeamSide.TEAM_ONE, 2)).performTextInput("Ali")

        assertEquals(SetupAction.PlayerNameChanged(TeamSide.TEAM_ONE, 2, "Ali"), actions.last())
    }

    @Test
    fun aRepeatedPlayerNameShowsItsErrorUnderBothFields() {
        showScreen(
            openSquad(
                names = listOf("Ali", "", "ali"),
                errors = listOf(PlayerNameError.DUPLICATE, null, PlayerNameError.DUPLICATE)
            )
        )

        node(SetupTestTags.playerError(TeamSide.TEAM_ONE, 0)).performScrollTo().assertIsDisplayed()
        node(SetupTestTags.playerError(TeamSide.TEAM_ONE, 2)).performScrollTo().assertIsDisplayed()
        node(SetupTestTags.playerError(TeamSide.TEAM_ONE, 1)).assertDoesNotExist()
    }

    private companion object {
        val PHONE_WIDTH = 411.dp
        val TALL_ENOUGH_FOR_WHOLE_FORM = 2400.dp
        const val TEAM_ONE = "Gully Kings"
        const val TEAM_TWO = "Street Tigers"
    }
}
