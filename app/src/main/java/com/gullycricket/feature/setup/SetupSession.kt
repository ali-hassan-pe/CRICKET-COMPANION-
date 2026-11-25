package com.gullycricket.feature.setup

import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.TeamSide

/** Screen state that does not need to survive process death. */
internal data class SetupSession(
    val isSaving: Boolean = false,
    val dialog: SetupDialog? = null,
    /** How many times the coin has been tossed, so the coin can spin on each toss. */
    val tossFlips: Int = 0
)

internal sealed interface SetupDialog {
    data class TossResult(val winner: TeamSide) : SetupDialog

    data object ConfirmReplaceMatch : SetupDialog

    data object ConfirmDiscardMatch : SetupDialog
}

/** Whether we know yet if an unfinished match exists (SET-08). */
internal sealed interface ActiveMatchStatus {
    data object Loading : ActiveMatchStatus

    data class Loaded(val match: Match?) : ActiveMatchStatus
}

internal fun ActiveMatchStatus.unfinishedMatch(): Match? = when (this) {
    ActiveMatchStatus.Loading -> null
    is ActiveMatchStatus.Loaded -> match
}
