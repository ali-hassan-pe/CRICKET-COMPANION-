package com.gullycricket.feature.history

import com.gullycricket.core.ui.UiText

/** One-time events, sent once and not kept in [HistoryUiState] (guidelines §1). */
sealed interface HistoryEffect {
    /** HIS-04 and the Summary tab: the match whose scorecard to open. */
    data class NavigateToSummary(val matchId: String) : HistoryEffect

    /** HIS-05, "New match" and the Setup tab. */
    data object NavigateToSetup : HistoryEffect

    /** The Live tab: the match being played. */
    data class NavigateToScorepad(val matchId: String) : HistoryEffect

    data class ShowSnackbar(val message: UiText) : HistoryEffect

    /**
     * HIS-07: "Match deleted", with an Undo action that sends
     * [HistoryAction.UndoDeleteClicked] for [matchId].
     */
    data class ShowUndoSnackbar(val matchId: String) : HistoryEffect
}
