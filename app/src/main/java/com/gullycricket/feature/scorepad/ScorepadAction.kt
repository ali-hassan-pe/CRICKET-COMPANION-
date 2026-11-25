package com.gullycricket.feature.scorepad

import com.gullycricket.core.navigation.AppTab
import com.gullycricket.domain.scoring.BatterEnd
import com.gullycricket.domain.scoring.Dismissal

/** Everything the umpire can do on the scorepad. */
sealed interface ScorepadAction {
    /** 0, 1, 2, 3, 4 or 6 off the bat. */
    data class RunsClicked(val runs: Int) : ScorepadAction

    data object WideClicked : ScorepadAction

    data object NoBallClicked : ScorepadAction

    /** Opens the byes picker. */
    data object ByesClicked : ScorepadAction

    data class ByesChosen(val runs: Int) : ScorepadAction

    /** Opens the "How was the batter out?" picker. */
    data object WicketClicked : ScorepadAction

    data class DismissalChosen(val dismissal: Dismissal) : ScorepadAction

    /** For a run out: which batter was out. */
    data class RunOutBatterChosen(val batter: BatterEnd) : ScorepadAction

    /** Closes the byes, dismissal or run-out picker, or steps back from picking the openers. */
    data object PickCancelled : ScorepadAction

    /** A player tapped in a picker; [pick] says which picker, so a stale tap is ignored. */
    data class PlayerPicked(val pick: PlayerPick, val player: Int) : ScorepadAction

    data object UndoClicked : ScorepadAction

    data object MenuClicked : ScorepadAction

    data object MenuDismissed : ScorepadAction

    data object SwapStrikeClicked : ScorepadAction

    data object EndInningsClicked : ScorepadAction

    data object EndInningsConfirmed : ScorepadAction

    data object QuitClicked : ScorepadAction

    data object QuitConfirmed : ScorepadAction

    data object DialogDismissed : ScorepadAction

    data object StartSecondInningsClicked : ScorepadAction

    data object ViewSummaryClicked : ScorepadAction

    data object BackToSetupClicked : ScorepadAction

    data object ProfileClicked : ScorepadAction

    data class TabSelected(val tab: AppTab) : ScorepadAction
}
