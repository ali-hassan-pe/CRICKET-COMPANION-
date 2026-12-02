package com.gullycricket.feature.summary

import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.gullycricket.core.designsystem.components.AppBottomBarTestTags
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.domain.scoring.ScoringEngine
import com.gullycricket.domain.summary.FinishDetailsCalculator
import com.gullycricket.domain.summary.MatchSummaryBuilder
import com.gullycricket.domain.summary.PlayerOfTheMatchPicker
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Responsiveness: a busy finished match (the longest names, eleven a side, wickets and extras) at
 * the sizes and text scales people use. Every card must be reachable and fit the width, and the
 * main button must stay full size; in landscape the result sits beside the scorecards.
 */
@RunWith(Parameterized::class)
class SummaryResponsiveTest(private val screen: ScreenConfig) {

    @get:Rule
    val composeTestRule = createComposeRule()

    data class ScreenConfig(val name: String, val width: Dp, val height: Dp, val fontScale: Float) {
        override fun toString() = name
    }

    private val settings = matchSettings(
        teamOneName = "Royal Challengers XI",
        teamTwoName = "Lahore Street Kings",
        oversPerInnings = 2,
        playersPerSide = 11,
        teamOnePlayers = List(11) { "Muhammad Abdullah ${it + 1}" },
        teamTwoPlayers = List(11) { "Venkatesh Iyer ${it + 1}" }
    )

    private fun showBusyMatch() {
        val engine = ScoringEngine()
        val builder = MatchSummaryBuilder(
            engine,
            FinishDetailsCalculator(engine),
            PlayerOfTheMatchPicker()
        )
        val match = settings.script()
            .bowl(Runs(6), Runs(4), Wicket(Dismissal.CAUGHT), MatchEvent.Wide, Runs(1), Runs(0))
            .bowl(Runs(2), MatchEvent.NoBall, Wicket(Dismissal.LBW), Runs(4), Runs(1), Runs(1))
            .bowl(MatchEvent.Byes(1))
            .startChase()
            .bowl(Runs(4), Wicket(Dismissal.BOWLED), Runs(6), Runs(6), Runs(4), Runs(2))
            .bowl(Runs(1))
        val state = buildSummaryUiState(
            SummarySession.Loaded(
                builder.build(match.completed()),
                finishedAt = UiText.Dynamic("Nov 26, 2026, 4:45 PM")
            ),
            undoAllowed = true
        )
        composeTestRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(screen.width, screen.height)) then
                    DeviceConfigurationOverride.FontScale(screen.fontScale)
            ) {
                CricketCompanionTheme {
                    SummaryScreen(state = state, onAction = {})
                }
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    /** The lazy lists on screen: one on a phone, two side by side in landscape. */
    private fun lists(): List<String> =
        listOf(SummaryTestTags.SCROLL, SummaryTestTags.RESULT_PANE).filter { list ->
            composeTestRule.onAllNodesWithTag(list).fetchSemanticsNodes().isNotEmpty()
        }

    /** Scrolls the list holding the item with [key] to it. */
    private fun revealItem(key: String, tag: String): SemanticsNodeInteraction {
        lists().forEach { list ->
            if (runCatching { node(list).performScrollToKey(key) }.isSuccess) return node(tag)
        }
        throw AssertionError("No list holds $key on ${screen.name}")
    }

    /**
     * Scrolls to [tag] inside innings [number]'s card. A lazy list may build the next card
     * before placing it, so scroll to the card first, then to the row within it.
     */
    private fun revealInInnings(number: Int, tag: String): SemanticsNodeInteraction {
        revealItem(SummaryListKeys.innings(number), tag)
        return node(tag).performScrollTo()
    }

    private fun rootWidth(): Float =
        node(SummaryTestTags.SCREEN).fetchSemanticsNode().boundsInRoot.width

    private val twoPanes: Boolean
        get() = screen.width >= Dimensions.SummaryTwoPaneMinWidth && screen.width > screen.height

    @Test
    fun everyCardCanBeReached_andFitsTheWidth() {
        showBusyMatch()
        val width = rootWidth()

        CARDS.forEach { (key, tag) ->
            revealItem(key, tag).assertIsDisplayed()
            val bounds = node(tag).fetchSemanticsNode().boundsInRoot
            assertTrue("$tag starts off screen on ${screen.name}", bounds.left >= 0f)
            assertTrue("$tag runs off screen on ${screen.name}", bounds.right <= width + EDGE_SLACK)
        }
        AppTab.entries.forEach { tab -> node(AppBottomBarTestTags.tab(tab)).assertIsDisplayed() }
        node(SummaryTestTags.UNDO_BUTTON).assertIsDisplayed()
    }

    @Test
    fun everyBatterAndBowlerRow_fitsTheWidth() {
        showBusyMatch()
        val width = rootWidth()

        ROWS.forEach { (innings, tag) ->
            revealInInnings(innings, tag).assertIsDisplayed()
            val bounds = node(tag).fetchSemanticsNode().boundsInRoot
            assertTrue("$tag runs off screen on ${screen.name}", bounds.right <= width + EDGE_SLACK)
        }
    }

    @Test
    fun newMatch_staysFullSize() {
        showBusyMatch()

        revealItem(SummaryListKeys.NEW_MATCH, SummaryTestTags.NEW_MATCH)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(Dimensions.ActionButtonHeight)
    }

    @Test
    fun inLandscape_theResultSitsBesideTheScorecards() {
        if (!twoPanes) return
        showBusyMatch()

        val result = node(SummaryTestTags.RESULT_CARD).fetchSemanticsNode().boundsInRoot
        val innings = node(SummaryTestTags.innings(1)).fetchSemanticsNode().boundsInRoot
        assertTrue("Result and scorecards overlap on ${screen.name}", result.right <= innings.left)
        // The two halves share the width evenly.
        val difference = kotlin.math.abs(result.width - innings.width)
        assertTrue("Uneven halves on ${screen.name}: $difference px", difference <= EDGE_SLACK)
        node(SummaryTestTags.HEADLINE).assertIsDisplayed()
        node(SummaryTestTags.innings(1)).assertIsDisplayed()
    }

    companion object {
        private const val EDGE_SLACK = 1f

        /** Each card's list key and test tag. */
        private val CARDS = listOf(
            SummaryListKeys.RESULT to SummaryTestTags.RESULT_CARD,
            SummaryListKeys.FORMAT to SummaryTestTags.FORMAT,
            SummaryListKeys.innings(1) to SummaryTestTags.innings(1),
            SummaryListKeys.innings(2) to SummaryTestTags.innings(2),
            SummaryListKeys.PLAYER_OF_THE_MATCH to SummaryTestTags.PLAYER_OF_THE_MATCH,
            SummaryListKeys.NEW_MATCH to SummaryTestTags.NEW_MATCH,
            SummaryListKeys.HISTORY to SummaryTestTags.HISTORY
        )

        /** Rows inside the innings cards, with their innings. */
        private val ROWS = listOf(
            1 to SummaryTestTags.batter(1, 0),
            1 to SummaryTestTags.batter(1, 3),
            1 to SummaryTestTags.bowler(1, 0),
            1 to SummaryTestTags.bowler(1, 1),
            1 to SummaryTestTags.extras(1),
            2 to SummaryTestTags.batter(2, 2),
            2 to SummaryTestTags.bowler(2, 0),
            2 to SummaryTestTags.extras(2)
        )

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun screens() = listOf(
            ScreenConfig("small phone", 320.dp, 568.dp, 1f),
            ScreenConfig("small phone, text 200%", 320.dp, 568.dp, 2f),
            ScreenConfig("phone", 411.dp, 891.dp, 1f),
            ScreenConfig("phone, text 150%", 411.dp, 891.dp, 1.5f),
            ScreenConfig("phone landscape", 891.dp, 411.dp, 1f),
            ScreenConfig("foldable", 673.dp, 841.dp, 1f),
            ScreenConfig("tablet", 800.dp, 1280.dp, 1f),
            ScreenConfig("tablet landscape, text 130%", 1280.dp, 800.dp, 1.3f)
        )
    }
}
