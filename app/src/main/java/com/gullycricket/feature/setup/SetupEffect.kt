package com.gullycricket.feature.setup

import com.gullycricket.core.ui.UiText

/** One-time events, sent once and not kept in [SetupUiState] (guidelines §1). */
sealed interface SetupEffect {
    data class NavigateToScorepad(val matchId: String) : SetupEffect

    data class ShowSnackbar(val message: UiText) : SetupEffect
}
