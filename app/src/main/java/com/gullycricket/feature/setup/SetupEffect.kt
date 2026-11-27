package com.gullycricket.feature.setup

import com.gullycricket.core.ui.UiText

/** One-time events, sent once and not kept in [SetupUiState] (guidelines §1). */
sealed interface SetupEffect {
    data class NavigateToScorepad(val matchId: String) : SetupEffect

    /** The Summary tab: the match that finished most recently. */
    data class NavigateToSummary(val matchId: String) : SetupEffect

    /** HIS-01: the History tab. */
    data object NavigateToHistory : SetupEffect

    data class ShowSnackbar(val message: UiText) : SetupEffect
}
