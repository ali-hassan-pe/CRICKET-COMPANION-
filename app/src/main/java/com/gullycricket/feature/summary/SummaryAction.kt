package com.gullycricket.feature.summary

import com.gullycricket.core.navigation.AppTab

/** Everything the user can do on the Summary. */
sealed interface SummaryAction {
    /** SUM-10: load the result again after an error. */
    data object RetryClicked : SummaryAction

    /** SUM-08. */
    data object NewMatchClicked : SummaryAction

    /** HIS-01: the "Match history" button. */
    data object HistoryClicked : SummaryAction

    /** SUM-10, on the error screen. */
    data object BackToSetupClicked : SummaryAction

    /** Asks before taking back the last ball (guidelines §7.4). */
    data object UndoClicked : SummaryAction

    data object UndoConfirmed : SummaryAction

    data object DialogDismissed : SummaryAction

    data object ProfileClicked : SummaryAction

    data class TabSelected(val tab: AppTab) : SummaryAction
}
