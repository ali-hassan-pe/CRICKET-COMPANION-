package com.gullycricket.feature.summary

import com.gullycricket.core.ui.UiText

/** One-time events, sent once and not kept in [SummaryUiState] (guidelines §1). */
sealed interface SummaryEffect {
    data object NavigateToSetup : SummaryEffect

    /** HIS-01: the "Match history" button and the History tab. */
    data object NavigateToHistory : SummaryEffect

    /** After Undo, or the Live tab: the match to open on the scorepad. */
    data class NavigateToScorepad(val matchId: String) : SummaryEffect

    data class ShowSnackbar(val message: UiText) : SummaryEffect
}
