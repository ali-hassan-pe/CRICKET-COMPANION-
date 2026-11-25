package com.gullycricket.feature.setup

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.test.espresso.Espresso.pressBack
import com.gullycricket.MainActivity
import com.gullycricket.core.designsystem.components.AppBottomBarTestTags
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.feature.scorepad.SCOREPAD_PLACEHOLDER_TAG
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Runs the real app (with an in-memory repository) through Match Setup. */
@HiltAndroidTest
class SetupNavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    private fun node(tag: String) = composeTestRule.onNodeWithTag(tag)

    @Test
    fun validNames_thenStart_opensTheScorepad() {
        enterNames()

        node(SetupTestTags.START_BUTTON).performScrollTo().performClick()

        node(SCOREPAD_PLACEHOLDER_TAG).assertIsDisplayed()
    }

    @Test
    fun typedNames_surviveActivityRecreation() {
        enterNames()

        composeTestRule.activityRule.scenario.recreate()

        node(SetupTestTags.teamField(TeamSide.TEAM_ONE)).assert(hasTypedText(TEAM_ONE))
        node(SetupTestTags.teamField(TeamSide.TEAM_TWO)).assert(hasTypedText(TEAM_TWO))
    }

    @Test
    fun aStartedMatch_canBeResumedFromTheCardAndTheLiveTab() {
        startAMatchAndComeBack()

        node(SetupTestTags.RESUME_BUTTON).performClick()
        node(SCOREPAD_PLACEHOLDER_TAG).assertIsDisplayed()

        pressBack()
        node(AppBottomBarTestTags.tab(AppTab.LIVE)).performClick()
        node(SCOREPAD_PLACEHOLDER_TAG).assertIsDisplayed()
    }

    @Test
    fun discardingTheUnfinishedMatch_removesTheResumeCard() {
        startAMatchAndComeBack()

        node(SetupTestTags.DISCARD_BUTTON).performClick()
        node(SetupTestTags.DISCARD_CONFIRM).performClick()

        node(SetupTestTags.RESUME_CARD).assertDoesNotExist()
    }

    private fun startAMatchAndComeBack() {
        enterNames()
        node(SetupTestTags.START_BUTTON).performScrollTo().performClick()
        node(SCOREPAD_PLACEHOLDER_TAG).assertIsDisplayed()
        pressBack()
        node(SetupTestTags.RESUME_CARD).assertIsDisplayed()
    }

    private fun enterNames() {
        node(SetupTestTags.teamField(TeamSide.TEAM_ONE)).performTextInput(TEAM_ONE)
        node(SetupTestTags.teamField(TeamSide.TEAM_TWO)).performTextInput(TEAM_TWO)
    }

    /** Matches the field's typed value only, never its label or placeholder. */
    private fun hasTypedText(text: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    private companion object {
        const val TEAM_ONE = "Street Kings"
        const val TEAM_TWO = "Lane Legends"
    }
}
