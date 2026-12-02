package com.gullycricket.feature.setup

import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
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
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.match.TeamSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Responsiveness: the whole screen, filled in, at the sizes and text scales people really use.
 * Every control must be reachable, fully on screen, and the layout must adapt where it should.
 */
@RunWith(Parameterized::class)
class SetupResponsiveTest(private val screen: ScreenConfig) {

    @get:Rule
    val composeTestRule = createComposeRule()

    data class ScreenConfig(val name: String, val width: Dp, val height: Dp, val fontScale: Float) {
        override fun toString() = name
    }

    private fun showFilledScreen() {
        composeTestRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(screen.width, screen.height)) then
                    DeviceConfigurationOverride.FontScale(screen.fontScale)
            ) {
                CricketCompanionTheme {
                    SetupScreen(state = filledState(), onAction = {})
                }
            }
        }
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    private fun rootWidth(): Float =
        node(SetupTestTags.SCREEN).fetchSemanticsNode().boundsInRoot.width

    private fun dpToPx(value: Dp): Float = with(composeTestRule.density) { value.toPx() }

    @Test
    fun everyControlCanBeReachedAndIsFullyOnScreen() {
        showFilledScreen()
        val width = rootWidth()

        SCROLLING_CONTROLS.forEach { tag ->
            node(tag).performScrollTo().assertIsDisplayed()
            val bounds = node(tag).fetchSemanticsNode().boundsInRoot
            assertTrue("$tag starts off screen on ${screen.name}", bounds.left >= 0f)
            assertTrue("$tag runs off screen on ${screen.name}", bounds.right <= width + EDGE_SLACK)
        }
        AppTab.entries.forEach { tab ->
            node(AppBottomBarTestTags.tab(tab)).assertIsDisplayed()
        }
    }

    @Test
    fun theFormKeepsAReadableWidth() {
        showFilledScreen()

        val start = node(SetupTestTags.START_BUTTON).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Start is ${start.width}px wide on ${screen.name}",
            start.width <= dpToPx(Dimensions.ContentMaxWidth) + EDGE_SLACK
        )
    }

    @Test
    fun theBattingChoicesStackOnlyWhenTheyHaveTo() {
        showFilledScreen()
        val shouldStack = screen.width < Dimensions.CompactWidth || screen.fontScale >= 1.5f

        // Scroll once, then measure both at the same scroll position (unclipped).
        node(SetupTestTags.battingFirst(TeamSide.TEAM_TWO)).performScrollTo()
        val first = node(SetupTestTags.battingFirst(TeamSide.TEAM_ONE)).fetchSemanticsNode()
        val second = node(SetupTestTags.battingFirst(TeamSide.TEAM_TWO)).fetchSemanticsNode()
        val firstTop = first.positionInRoot.y
        val secondTop = second.positionInRoot.y

        if (shouldStack) {
            assertTrue(
                "Choices overlap on ${screen.name}",
                secondTop >= firstTop + first.size.height
            )
        } else {
            assertEquals("Choices not side by side on ${screen.name}", firstTop, secondTop, 1f)
        }
    }

    private fun filledState() = SetupUiState(
        teamOne = teamFieldUi(TeamSide.TEAM_ONE, "Gully Kings", null, TeamSide.TEAM_TWO),
        teamTwo = teamFieldUi(TeamSide.TEAM_TWO, "Royal Challengers XI", null, TeamSide.TEAM_TWO),
        battingFirst = TeamSide.TEAM_TWO,
        toss = TossUi(summary = UiText.Dynamic("Royal Challengers XI won · chose to bat")),
        start = StartUi(isEnabled = true, hint = null),
        unfinishedMatch = UnfinishedMatchUi(
            teams = UiText.Dynamic("Gully Kings vs Royal Challengers XI"),
            details = UiText.Dynamic("5 overs · 6 a side")
        )
    )

    companion object {
        /** Rounding between dp and px can put an edge a fraction of a pixel out. */
        private const val EDGE_SLACK = 1f

        private val SCROLLING_CONTROLS = listOf(
            SetupTestTags.RESUME_BUTTON,
            SetupTestTags.DISCARD_BUTTON,
            SetupTestTags.teamField(TeamSide.TEAM_ONE),
            SetupTestTags.teamField(TeamSide.TEAM_TWO),
            SetupTestTags.OVERS_SLIDER,
            SetupTestTags.PLAYERS_DECREASE,
            SetupTestTags.PLAYERS_INCREASE,
            SetupTestTags.TOSS_BUTTON,
            SetupTestTags.battingFirst(TeamSide.TEAM_ONE),
            SetupTestTags.battingFirst(TeamSide.TEAM_TWO),
            SetupTestTags.START_BUTTON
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
