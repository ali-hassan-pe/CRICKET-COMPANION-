package com.gullycricket.feature.history

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.gullycricket.core.designsystem.components.AppBottomBarTestTags
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.history.toHistoryEntry
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.testing.completed
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Responsiveness: a long history (the longest team names, big scores, every kind of result) at
 * the sizes and text scales people use. Every card and row must fit the width, the search, menu,
 * filters and New match button must stay reachable and full size, and the New match button must
 * never cover the last card. In landscape the search and filters sit beside the list.
 */
@RunWith(Parameterized::class)
class HistoryResponsiveTest(private val screen: ScreenConfig) {

    @get:Rule
    val composeTestRule = createComposeRule()

    data class ScreenConfig(val name: String, val width: Dp, val height: Dp, val fontScale: Float) {
        override fun toString() = name
    }

    /** Six matches between teams with 20-character names, eleven a side, two overs each. */
    private fun showLongHistory() {
        val teams = listOf(
            "Royal Challengers XI",
            "Lahore Street Kings",
            "Karachi Gully Strike",
            "Mumbai Maidan Masters"
        )
        val entries = (0 until MATCHES).map { index ->
            val settings = matchSettings(
                teamOneName = teams[index % teams.size].take(MAX_NAME),
                teamTwoName = teams[(index + 1) % teams.size].take(MAX_NAME),
                oversPerInnings = 2,
                playersPerSide = 11,
                battingFirst = if (index % 2 == 0) TeamSide.TEAM_ONE else TeamSide.TEAM_TWO
            )
            val chase = settings.script()
                .bowl(Runs(6), Runs(6), Runs(6), Runs(4), MatchEvent.Wide, Runs(6), Runs(6))
                .bowl(Runs(6), Runs(6), Runs(6), Runs(6), Runs(6), Runs(6))
                .startChase()
            val finished = when (index % 3) {
                0 -> chase.bowl(Runs(6), Runs(6), Runs(6), Runs(6), Runs(6), Runs(6))
                    .bowl(Runs(6), Runs(6), Runs(6), Runs(6), Runs(6), Runs(6))

                1 -> chase.bowl(Wicket(Dismissal.BOWLED), Runs(1), Runs(1), Runs(1))
                    .record(MatchEvent.EndInnings)

                else -> chase.bowl(Runs(6), Runs(6), Runs(6), Runs(4), MatchEvent.Wide, Runs(6))
                    .bowl(Runs(6), Runs(6), Runs(6), Runs(6), Runs(6), Runs(6), Runs(6))
            }
            finished.completed("match-$index", finishedAtMillis = (MATCHES - index).toLong())
                .toHistoryEntry()
        }
        val state = buildHistoryUiState(
            HistoryFeed.Loaded(
                entries.map { HistoryItem(it, matchCard(it, UiText.Dynamic(FINISHED_AT))) }
            ),
            search = "",
            team = null,
            screen = HistoryScreenState()
        )
        composeTestRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(screen.width, screen.height)) then
                    DeviceConfigurationOverride.FontScale(screen.fontScale)
            ) {
                CricketCompanionTheme {
                    HistoryScreen(state = state, onAction = {})
                }
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun inner(tag: String) = composeTestRule.onNodeWithTag(tag, useUnmergedTree = true)

    private fun bounds(tag: String, unmerged: Boolean = false): Rect =
        (if (unmerged) inner(tag) else node(tag)).fetchSemanticsNode().boundsInRoot

    private fun rootWidth(): Float = bounds(HistoryTestTags.SCREEN).width

    private val twoPanes: Boolean
        get() = screen.width >= Dimensions.HistoryTwoPaneMinWidth && screen.width > screen.height

    private fun assertFits(tag: String, width: Float, unmerged: Boolean = false) {
        val box = bounds(tag, unmerged)
        assertTrue("$tag starts off screen on ${screen.name}", box.left >= 0f)
        assertTrue("$tag runs off screen on ${screen.name}", box.right <= width + EDGE_SLACK)
    }

    /**
     * A control drawn smaller than 48dp still has to be touchable at 48dp or more. Measured in the
     * screen's own density, which the forced sizes change.
     */
    private fun assertTouchHeightIsAtLeast(tag: String, minimum: Dp) {
        val semantics = node(tag).fetchSemanticsNode()
        val height = with(semantics.layoutInfo.density) {
            semantics.touchBoundsInRoot.height.toDp()
        }
        assertTrue(
            "$tag is $height tall to touch on ${screen.name}",
            height >= minimum - TOUCH_TOLERANCE
        )
    }

    @Test
    fun everyCardAndInningsRow_fitsTheWidth() {
        showLongHistory()
        val width = rootWidth()

        (0 until MATCHES).forEach { index ->
            val id = "match-$index"
            node(HistoryTestTags.LIST).performScrollToKey(id)
            node(HistoryTestTags.card(id)).assertIsDisplayed()
            assertFits(HistoryTestTags.card(id), width)
            listOf(1, 2).forEach { number ->
                // Bounds are clipped to what is on screen: bring the score into view first.
                inner(HistoryTestTags.score(id, number)).performScrollTo()
                val card = bounds(HistoryTestTags.card(id))
                val score = bounds(HistoryTestTags.score(id, number), unmerged = true)
                assertTrue(
                    "$id's score $number spills out of its card on ${screen.name}",
                    score.right <= card.right + EDGE_SLACK && score.left >= card.left - EDGE_SLACK
                )
                assertFits(HistoryTestTags.innings(id, number), width, unmerged = true)
            }
        }
    }

    @Test
    fun theSearchMenuAndFilters_fitAndCanBeTouched() {
        showLongHistory()
        val width = rootWidth()

        listOf(HistoryTestTags.SEARCH, HistoryTestTags.MENU_BUTTON).forEach { tag ->
            node(tag).assertIsDisplayed()
            assertFits(tag, width)
        }
        node(HistoryTestTags.SEARCH).assertHeightIsAtLeast(Dimensions.MinTouchTarget)
        assertTouchHeightIsAtLeast(HistoryTestTags.MENU_BUTTON, Dimensions.MinTouchTarget)
        val allMatches = HistoryTestTags.filter(ALL_MATCHES_KEY)
        node(allMatches).assertIsDisplayed()
        assertTouchHeightIsAtLeast(allMatches, Dimensions.MinTouchTarget)
        AppTab.entries.forEach { tab -> node(AppBottomBarTestTags.tab(tab)).assertIsDisplayed() }
    }

    @Test
    fun theNewMatchButton_staysFullSize_andNeverCoversTheLastCard() {
        showLongHistory()
        val last = "match-${MATCHES - 1}"

        node(HistoryTestTags.NEW_MATCH)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(Dimensions.ActionButtonHeight)
        assertFits(HistoryTestTags.NEW_MATCH, rootWidth())
        node(HistoryTestTags.LIST).performScrollToKey(last)
        repeat(SWIPES_TO_THE_END) { node(HistoryTestTags.LIST).performTouchInput { swipeUp() } }

        val card = bounds(HistoryTestTags.card(last))
        val button = bounds(HistoryTestTags.NEW_MATCH)
        if (twoPanes) {
            // Beside the list, never over it.
            val list = bounds(HistoryTestTags.LIST)
            assertTrue("New match is over the list on ${screen.name}", button.right <= list.left)
        } else {
            assertTrue(
                "The New match button covers the last card on ${screen.name}",
                card.bottom <= button.top + EDGE_SLACK
            )
        }
    }

    @Test
    fun inLandscape_theSearchSitsBesideTheList() {
        if (!twoPanes) return
        showLongHistory()

        val side = bounds(HistoryTestTags.SIDE_PANE)
        val list = bounds(HistoryTestTags.LIST)
        assertTrue("Search and list overlap on ${screen.name}", side.right <= list.left)
        val button = bounds(HistoryTestTags.NEW_MATCH)
        assertTrue("New match is not beside the list on ${screen.name}", button.right <= side.right)
        node(HistoryTestTags.card("match-0")).assertIsDisplayed()
    }

    companion object {
        private const val EDGE_SLACK = 1f

        /** The same rounding Compose's own touch-size assertions allow. */
        private val TOUCH_TOLERANCE = 0.5.dp
        private const val MATCHES = 6
        private const val MAX_NAME = 20
        private const val SWIPES_TO_THE_END = 3
        private const val FINISHED_AT = "Yesterday, 11:59 PM"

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
