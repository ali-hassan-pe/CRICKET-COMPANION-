package com.gullycricket.feature.scorepad

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.gullycricket.core.designsystem.components.AppBottomBarTestTags
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.ScoredMatch
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Responsiveness: a busy chase (long names, a wicket, extras) at the sizes and text scales people
 * use. Every key must be reachable, whole and at least 72dp tall; on phones the keys must stay
 * on screen without scrolling, and in landscape the score must sit beside them.
 */
@RunWith(Parameterized::class)
class ScorepadResponsiveTest(private val screen: ScreenConfig) {

    @get:Rule
    val composeTestRule = createComposeRule()

    data class ScreenConfig(val name: String, val width: Dp, val height: Dp, val fontScale: Float) {
        override fun toString() = name
    }

    private val settings = matchSettings(
        teamOneName = "Royal Challengers XI",
        teamTwoName = "Lahore Street Kings",
        oversPerInnings = 20,
        playersPerSide = 11,
        teamOnePlayers = List(11) { "Muhammad Abdullah ${it + 1}" },
        teamTwoPlayers = List(11) { "Venkatesh Iyer ${it + 1}" }
    )

    private fun showBusyChase() {
        val script = settings.script()
            .makePicks()
            .bowl(Runs(6), Runs(4), Runs(1), MatchEvent.Wide)
            .startChase()
            .bowl(Runs(4), MatchEvent.NoBall, MatchEvent.Wicket(Dismissal.CAUGHT))
            .makePicks()
            .bowl(Runs(2))
        val state = buildScorepadUiState(
            ScorepadSession.Active(
                ScoredMatch(match(settings = settings, events = script.events), script.state)
            )
        )
        composeTestRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(screen.width, screen.height)) then
                    DeviceConfigurationOverride.FontScale(screen.fontScale)
            ) {
                CricketCompanionTheme {
                    ScorepadScreen(state = state, onAction = {})
                }
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    /**
     * Scrolls [tag] into view when it sits in something that scrolls. On phones the keys are
     * fixed at the bottom, with nothing to scroll.
     */
    private fun reveal(tag: String): SemanticsNodeInteraction {
        val interaction = node(tag)
        var parent = interaction.fetchSemanticsNode().parent
        while (parent != null) {
            if (SemanticsActions.ScrollBy in parent.config) return interaction.performScrollTo()
            parent = parent.parent
        }
        return interaction
    }

    private fun rootWidth(): Float =
        node(ScorepadTestTags.SCREEN).fetchSemanticsNode().boundsInRoot.width

    private val keypadStaysPut: Boolean
        get() = screen.fontScale < LARGE_FONT_SCALE &&
            (screen.height >= PHONE_MIN_HEIGHT || screen.width > screen.height)

    private val sideBySide: Boolean
        get() = screen.width >= Dimensions.ScorepadTwoPaneMinWidth && screen.width > screen.height

    @Test
    fun everyKeyCanBeReached_isWhole_andIsAtLeast72dpTall() {
        showBusyChase()
        val width = rootWidth()

        KEYS.forEach { tag ->
            reveal(tag).assertIsDisplayed()
            val bounds = node(tag).fetchSemanticsNode().boundsInRoot
            assertTrue("$tag starts off screen on ${screen.name}", bounds.left >= 0f)
            assertTrue("$tag runs off screen on ${screen.name}", bounds.right <= width + EDGE_SLACK)
            node(tag).assertHeightIsAtLeast(Dimensions.KeyMinHeight)
        }
        AppTab.entries.forEach { tab -> node(AppBottomBarTestTags.tab(tab)).assertIsDisplayed() }
    }

    @Test
    fun theScoreAndTheChaseCanBeSeen() {
        showBusyChase()

        reveal(ScorepadTestTags.SCORE).assertIsDisplayed()
        reveal(ScorepadTestTags.CHASE).assertIsDisplayed()
        reveal(ScorepadTestTags.THIS_OVER).assertIsDisplayed()
    }

    @Test
    fun onPhonesAndInLandscape_theKeysAreOnScreenWithoutScrolling() {
        if (!keypadStaysPut) return
        showBusyChase()

        listOf(ScorepadTestTags.runs(0), ScorepadTestTags.WICKET, ScorepadTestTags.UNDO)
            .forEach { tag -> node(tag).assertIsDisplayed() }
    }

    @Test
    fun inLandscape_theScoreSitsBesideTheKeys() {
        if (!sideBySide) return
        showBusyChase()

        val score = node(ScorepadTestTags.INFO).fetchSemanticsNode().boundsInRoot
        val keys = node(ScorepadTestTags.KEYPAD).fetchSemanticsNode().boundsInRoot
        assertTrue("Score and keys overlap on ${screen.name}", score.right <= keys.left)
    }

    companion object {
        private const val EDGE_SLACK = 1f
        private const val LARGE_FONT_SCALE = 1.5f

        /** Matches [Dimensions.ScorepadSplitMinHeight] plus the top and bottom bars. */
        private val PHONE_MIN_HEIGHT = 720.dp

        private val KEYS = listOf(
            ScorepadTestTags.WIDE,
            ScorepadTestTags.NO_BALL,
            ScorepadTestTags.BYES,
            ScorepadTestTags.MENU_BUTTON,
            ScorepadTestTags.runs(0),
            ScorepadTestTags.runs(1),
            ScorepadTestTags.runs(2),
            ScorepadTestTags.runs(3),
            ScorepadTestTags.runs(4),
            ScorepadTestTags.runs(6),
            ScorepadTestTags.WICKET,
            ScorepadTestTags.UNDO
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
