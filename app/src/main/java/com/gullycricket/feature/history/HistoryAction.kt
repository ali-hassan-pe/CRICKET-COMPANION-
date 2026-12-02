package com.gullycricket.feature.history

import com.gullycricket.core.navigation.AppTab

/** Everything the user can do on Match History. */
sealed interface HistoryAction {
    /** HIS-04: open this match's scorecard. */
    data class MatchClicked(val matchId: String) : HistoryAction

    /** HIS-07: a swipe across the card, or TalkBack's "Delete match" action. */
    data class DeleteMatchClicked(val matchId: String) : HistoryAction

    /** HIS-07: "Undo" on the "Match deleted" snackbar. */
    data class UndoDeleteClicked(val matchId: String) : HistoryAction

    /** HIS-07: "Match deleted" closed without Undo; the match can no longer come back. */
    data class UndoExpired(val matchId: String) : HistoryAction

    /** HIS-05's "Start a match", and the floating "New match" button. */
    data object NewMatchClicked : HistoryAction

    data class SearchChanged(val text: String) : HistoryAction

    /** A team filter; null is "All matches". */
    data class TeamSelected(val team: String?) : HistoryAction

    /** "Show all matches", when the search and team filter leave nothing. */
    data object ShowAllClicked : HistoryAction

    data object MenuClicked : HistoryAction

    data object MenuDismissed : HistoryAction

    /** HIS-06: the menu item. It asks first. */
    data object ClearHistoryClicked : HistoryAction

    data object ClearConfirmed : HistoryAction

    data object DialogDismissed : HistoryAction

    /** HIS-09: read history again after an error. */
    data object RetryClicked : HistoryAction

    data object ProfileClicked : HistoryAction

    data class TabSelected(val tab: AppTab) : HistoryAction
}
