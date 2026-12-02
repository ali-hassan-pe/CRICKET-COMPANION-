package com.gullycricket.feature.history

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DarkMode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.LayoutDirection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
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
import com.gullycricket.core.ui.asString
import com.gullycricket.domain.history.MatchHistoryEntry
import com.gullycricket.domain.history.toHistoryEntry
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import com.gullycricket.ui.BaseComposeTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The spec's UI tests: the stateless History screen, fed with real finished matches through the
 * real mapper, plus swipe to delete, the search and filters, and accessibility.
 */
class HistoryScreenTest : BaseComposeTest() {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val actions = mutableListOf<HistoryAction>()

    /** One over, 4 a side: [teamOne] makes 6, [teamTwo] wins with a six and a single. */
    private fun chaseWon(
        id: String,
        finishedAt: Long,
        teamOne: String = TEAM_ONE,
        teamTwo: String = TEAM_TWO
    ): MatchHistoryEntry = matchSettings(
        teamOneName = teamOne,
        teamTwoName = teamTwo,
        oversPerInnings = 1,
        playersPerSide = 4
    ).script().repeat(6, Runs(1)).startChase().bowl(Runs(6), Runs(1))
        .completed(id, finishedAtMillis = finishedAt)
        .toHistoryEntry()

    private val newest = chaseWon("match-new", 2_000L)
    private val older = chaseWon("match-old", 1_000L, teamOne = "Red Devils")

    private fun state(
        vararg entries: MatchHistoryEntry = arrayOf(newest, older),
        search: String = "",
        team: String? = null,
        screen: HistoryScreenState = HistoryScreenState()
    ): HistoryUiState = buildHistoryUiState(
        HistoryFeed.Loaded(
            entries.map { HistoryItem(it, matchCard(it, UiText.Dynamic(FINISHED_AT))) }
        ),
        search,
        team,
        screen
    )

    private fun showScreen(
        state: HistoryUiState = state(),
        phoneInDarkMode: Boolean = false,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr
    ) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.DarkMode(phoneInDarkMode) then
                    DeviceConfigurationOverride.LayoutDirection(layoutDirection) then
                    DeviceConfigurationOverride.ForcedSize(TALL_PHONE)
            ) {
                CricketCompanionTheme {
                    HistoryScreen(state = state, onAction = { actions += it })
                }
            }
        }
    }

    /** The stateless content alone, as the spec asks. */
    private fun showContent(state: HistoryUiState) {
        composeTestRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(TALL_PHONE)) {
                CricketCompanionTheme {
                    HistoryContent(state = state, onAction = { actions += it })
                }
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun inner(tag: String) = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)

    private fun string(@StringRes id: Int, vararg args: Any): String = context.getString(id, *args)

    private fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String =
        context.resources.getQuantityString(id, count, *args)

    private fun card(entry: MatchHistoryEntry) = (state(entry) as HistoryUiState.Matches).cards[0]

    // HIS-02: cards show the date, the result and the scores, whatever the phone's dark setting

    @Test
    fun cardsShowDateResultAndScores_phoneInLightMode() {
        showScreen()
        assertCardShowsTheMatch()
    }

    @Test
    fun cardsShowDateResultAndScores_phoneInDarkMode() {
        showScreen(phoneInDarkMode = true)
        assertCardShowsTheMatch()
    }

    private fun assertCardShowsTheMatch() {
        val id = newest.id.value
        inner(HistoryTestTags.date(id)).assertTextEquals(FINISHED_AT)
        inner(HistoryTestTags.format(id)).assertTextEquals(
            string(R.string.history_format, 1, plural(R.plurals.summary_players, 4, 4))
        )
        inner(HistoryTestTags.result(id))
            .assertTextEquals(plural(R.plurals.summary_won_by_wickets, 3, TEAM_TWO, 3))
        inner(HistoryTestTags.story(id))
            .assertTextEquals(plural(R.plurals.summary_balls_to_spare, 4, 4))
        node(HistoryTestTags.card(id))
            .assertIsDisplayed()
            .assert(hasText(TEAM_ONE))
            .assert(hasText(TEAM_TWO))
            .assert(hasText(string(R.string.history_score, 6, 0)))
            .assert(hasText(string(R.string.history_score, 7, 0)))
            .assert(hasText(string(R.string.history_overs, 1, 0)))
            .assert(hasText(string(R.string.history_overs, 0, 2)))
    }

    @Test
    fun bothInnings_areInBattingOrder() {
        showScreen()
        val id = newest.id.value

        val first = inner(HistoryTestTags.innings(id, 1)).fetchSemanticsNode().boundsInRoot
        val second = inner(HistoryTestTags.innings(id, 2)).fetchSemanticsNode().boundsInRoot
        assertTrue("1st innings above the 2nd", first.bottom <= second.top)
        composeTestRule.onNode(
            hasTestTag(HistoryTestTags.innings(id, 1)) and hasAnyDescendant(hasText(TEAM_ONE)),
            useUnmergedTree = true
        ).assertExists()
    }

    @Test
    fun onlyTheNewestMatch_isMarkedLatest() {
        showScreen()

        inner(HistoryTestTags.latest(newest.id.value)).assertIsDisplayed()
        inner(HistoryTestTags.latest(older.id.value)).assertDoesNotExist()
    }

    @Test
    fun aTie_saysMatchTied_withNoWinner() {
        val tie = matchSettings(oversPerInnings = 1, playersPerSide = 4).script()
            .repeat(6, Runs(1)).startChase().repeat(6, Runs(1))
            .completed("tie").toHistoryEntry()
        showScreen(state(tie))

        inner(HistoryTestTags.result("tie")).assertTextEquals(string(R.string.summary_tied))
        node(HistoryTestTags.card("tie"))
            .assert(hasText(string(R.string.history_tied).uppercase()))
            .assert(hasText(string(R.string.history_won).uppercase()).not())
    }

    // HIS-04

    @Test
    fun tappingACard_sendsItsMatchId() {
        showContent(state())

        node(HistoryTestTags.card(older.id.value)).performClick()

        assertEquals(listOf(HistoryAction.MatchClicked(older.id.value)), actions)
    }

    // HIS-10

    @Test
    fun eachCard_isOneAccessibleItem_withAClickLabel() {
        showScreen()
        val id = newest.id.value
        val spoken = card(newest).spoken

        node(HistoryTestTags.card(id))
            .assertContentDescriptionEquals(spoken.asString(context.resources))
            .assert(
                SemanticsMatcher("opens with \"Open scorecard\"") { node ->
                    node.config.getOrNull(SemanticsActions.OnClick)?.label ==
                        string(R.string.history_open_action)
                }
            )
        // Its texts are merged into it: TalkBack has no separate stops inside a card.
        val holders = composeTestRule
            .onAllNodesWithText(plural(R.plurals.summary_balls_to_spare, 4, 4))
            .assertCountEquals(2)
            .fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.TestTag] }
        assertEquals(
            setOf(HistoryTestTags.card(newest.id.value), HistoryTestTags.card(older.id.value)),
            holders.toSet()
        )
    }

    @Test
    fun talkBacksDeleteAction_deletesTheMatch() {
        showScreen()
        val id = newest.id.value
        val delete = node(HistoryTestTags.card(id)).fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
            .single { it.label == string(R.string.history_delete_action) }

        composeTestRule.runOnIdle { delete.action() }

        assertEquals(listOf(HistoryAction.DeleteMatchClicked(id)), actions)
    }

    // HIS-07

    @Test
    fun swipingACardTowardsTheStart_deletesIt() {
        showContent(state())

        node(HistoryTestTags.card(older.id.value)).performTouchInput { swipeLeft() }

        assertEquals(listOf(HistoryAction.DeleteMatchClicked(older.id.value)), actions)
    }

    @Test
    fun swipingTheOtherWay_deletesNothing() {
        showContent(state())

        node(HistoryTestTags.card(older.id.value)).performTouchInput { swipeRight() }

        assertTrue(actions.isEmpty())
        node(HistoryTestTags.card(older.id.value)).assertIsDisplayed()
    }

    @Test
    fun rightToLeft_swipingRightDeletes() {
        showScreen(layoutDirection = LayoutDirection.Rtl)

        node(HistoryTestTags.card(older.id.value)).performTouchInput { swipeRight() }

        assertEquals(listOf(HistoryAction.DeleteMatchClicked(older.id.value)), actions)
    }

    // HIS-05

    @Test
    fun theEmptyState_showsTheMessage_andStartsAMatch() {
        showContent(HistoryUiState.Empty())

        composeTestRule.onNodeWithText(string(R.string.history_empty_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.history_empty_message)).assertIsDisplayed()
        node(HistoryTestTags.EMPTY_START).performClick()

        assertEquals(listOf(HistoryAction.NewMatchClicked), actions)
    }

    // HIS-06

    @Test
    fun clearHistory_isHiddenWhenTheListIsEmpty() {
        showScreen(HistoryUiState.Empty())

        node(HistoryTestTags.EMPTY).assertIsDisplayed()
        node(HistoryTestTags.MENU_BUTTON).assertDoesNotExist()
        node(HistoryTestTags.SEARCH).assertDoesNotExist()
        node(HistoryTestTags.NEW_MATCH).assertDoesNotExist()
    }

    @Test
    fun theMenuButton_opensTheMenu() {
        showScreen()

        node(HistoryTestTags.MENU_BUTTON).performClick()

        assertEquals(listOf(HistoryAction.MenuClicked), actions)
    }

    @Test
    fun theMenu_offersClearHistory() {
        showScreen(state(screen = HistoryScreenState(isMenuOpen = true)))

        node(HistoryTestTags.MENU_CLEAR).performClick()

        assertEquals(listOf(HistoryAction.ClearHistoryClicked), actions)
    }

    @Test
    fun theClearDialog_asksFirst_andSendsTheConfirmAction() {
        showScreen(state(screen = HistoryScreenState(dialog = HistoryDialog.ConfirmClear)))

        node(HistoryTestTags.CLEAR_DIALOG).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.history_clear_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(plural(R.plurals.history_clear_message, 2, 2))
            .assertIsDisplayed()
        node(HistoryTestTags.CLEAR_CONFIRM).performClick()

        assertEquals(listOf(HistoryAction.ClearConfirmed), actions)
    }

    @Test
    fun theClearDialog_cancelKeepsEverything() {
        showScreen(state(screen = HistoryScreenState(dialog = HistoryDialog.ConfirmClear)))

        node(HistoryTestTags.CLEAR_CANCEL).performClick()

        assertEquals(listOf(HistoryAction.DialogDismissed), actions)
    }

    // HIS-08

    @Test
    fun aListOf100Matches_scrollsToTheLastOne() {
        val hundred = (0 until 100).map { index ->
            chaseWon("match-$index", finishedAt = index.toLong())
        }
        showContent(state(*hundred.toTypedArray()))

        node(HistoryTestTags.LIST).performScrollToKey("match-0")

        node(HistoryTestTags.card("match-0")).assertIsDisplayed()
        node(HistoryTestTags.card("match-99")).assertDoesNotExist()
    }

    // HIS-09

    @Test
    fun theErrorState_showsTryAgain() {
        showContent(HistoryUiState.Error)

        composeTestRule.onNodeWithText(string(R.string.history_error)).assertIsDisplayed()
        node(HistoryTestTags.ERROR_RETRY).performClick()

        assertEquals(listOf(HistoryAction.RetryClicked), actions)
    }

    @Test
    fun loading_saysTheMatchesAreComing() {
        showContent(HistoryUiState.Loading)

        node(HistoryTestTags.LOADING).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.history_loading)).assertIsDisplayed()
    }

    // The search and team filters

    @Test
    fun typingInTheSearch_sendsTheText() {
        showContent(state())

        node(HistoryTestTags.SEARCH).performTextInput("Devils")

        assertEquals(listOf(HistoryAction.SearchChanged("Devils")), actions)
    }

    @Test
    fun theClearButton_emptiesTheSearch() {
        showContent(state(search = "Devils"))

        node(HistoryTestTags.SEARCH_CLEAR).performClick()

        assertEquals(listOf(HistoryAction.SearchChanged("")), actions)
    }

    @Test
    fun allMatchesIsPicked_andATeamPillFiltersByThatTeam() {
        showContent(state())

        node(HistoryTestTags.filter(ALL_MATCHES_KEY))
            .assertIsSelected()
            .assertContentDescriptionEquals(
                plural(R.plurals.history_filter_all_spoken, 2, 2)
            )
        node(HistoryTestTags.filter("team:red devils")).assertIsNotSelected().performClick()

        assertEquals(listOf(HistoryAction.TeamSelected("Red Devils")), actions)
    }

    @Test
    fun aSearchThatFindsNothing_offersEveryMatchAgain() {
        showContent(state(search = "Rangers"))

        node(HistoryTestTags.NO_RESULTS).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.history_no_results)).assertIsDisplayed()
        node(HistoryTestTags.SHOW_ALL).performClick()

        assertEquals(listOf(HistoryAction.ShowAllClicked), actions)
    }

    // The New match button and the app bars

    @Test
    fun theNewMatchButton_isFullSize_andSendsItsAction() {
        showScreen()

        node(HistoryTestTags.NEW_MATCH)
            .assertTouchHeightIsEqualTo(Dimensions.ActionButtonHeight)
            .performClick()

        assertEquals(listOf(HistoryAction.NewMatchClicked), actions)
    }

    @Test
    fun theHistoryTabIsSelected_andTheOtherTabsSendTheirAction() {
        showScreen()

        node(AppBottomBarTestTags.tab(AppTab.HISTORY)).assertIsSelected()
        node(AppBottomBarTestTags.tab(AppTab.SETUP)).performClick()
        node(AppBottomBarTestTags.tab(AppTab.LIVE)).performClick()
        node(AppBottomBarTestTags.tab(AppTab.SUMMARY)).performClick()
        node(HistoryTestTags.PROFILE_BUTTON).performClick()

        assertEquals(
            listOf(
                HistoryAction.TabSelected(AppTab.SETUP),
                HistoryAction.TabSelected(AppTab.LIVE),
                HistoryAction.TabSelected(AppTab.SUMMARY),
                HistoryAction.ProfileClicked
            ),
            actions
        )
    }

    @Test
    fun rightToLeft_putsTheScoreOnTheLeft() {
        showScreen(layoutDirection = LayoutDirection.Rtl)
        val id = newest.id.value

        val row = inner(HistoryTestTags.innings(id, 1)).fetchSemanticsNode().boundsInRoot
        val score = inner(HistoryTestTags.score(id, 1)).fetchSemanticsNode().boundsInRoot
        assertTrue("The score should sit at the left in RTL", score.right < row.center.x)
    }

    private companion object {
        const val TEAM_ONE = "Gully Kings"
        const val TEAM_TWO = "Street Tigers"
        const val FINISHED_AT = "Today, 4:45 PM"

        /** Tall enough to show two cards and the bars without scrolling. */
        val TALL_PHONE = DpSize(411.dp, 1600.dp)
    }
}
