package com.gullycricket.feature.scorepad

import com.gullycricket.core.ui.UiText

/** One-time events, sent once and not kept in [ScorepadUiState] (guidelines §1). */
sealed interface ScorepadEffect {
    /** The match is over (SCO-07). */
    data class NavigateToSummary(val matchId: String) : ScorepadEffect

    data object NavigateToSetup : ScorepadEffect

    data class ShowSnackbar(val message: UiText) : ScorepadEffect
}
