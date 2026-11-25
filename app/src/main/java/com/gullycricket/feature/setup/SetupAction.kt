package com.gullycricket.feature.setup

import com.gullycricket.core.navigation.AppTab
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.setup.TossDecision

/** Everything the user can do on the setup screen. */
sealed interface SetupAction {
    data class TeamOneNameChanged(val name: String) : SetupAction

    data class TeamTwoNameChanged(val name: String) : SetupAction

    /** From the slider or a quick-pick chip. */
    data class OversChanged(val overs: Int) : SetupAction

    data object DecreasePlayersClicked : SetupAction

    data object IncreasePlayersClicked : SetupAction

    data class BattingFirstSelected(val side: TeamSide) : SetupAction

    data object TossClicked : SetupAction

    data class TossDecisionSelected(val decision: TossDecision) : SetupAction

    data object DialogDismissed : SetupAction

    data object StartClicked : SetupAction

    data object ReplaceMatchConfirmed : SetupAction

    data object ResumeClicked : SetupAction

    data object DiscardMatchClicked : SetupAction

    data object DiscardMatchConfirmed : SetupAction

    data object ProfileClicked : SetupAction

    data class TabSelected(val tab: AppTab) : SetupAction
}
