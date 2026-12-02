package com.gullycricket.feature.summary

import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.summary.MatchSummary

/** The ViewModel's own state. The result itself is saved in history (SUM-06). */
internal sealed interface SummarySession {
    data object Loading : SummarySession

    data class Failed(val error: AppError) : SummarySession

    data class Loaded(
        val summary: MatchSummary,
        /** When the match finished, already formatted for the phone's language and zone. */
        val finishedAt: UiText,
        val dialog: SummaryDialog? = null,
        /** Undo is running; the button waits. */
        val isUndoing: Boolean = false
    ) : SummarySession
}

internal enum class SummaryDialog {
    ConfirmUndo
}

/** What we know about the unfinished match: Undo must never replace a different one. */
internal sealed interface ActiveMatchSlot {
    /** Not read yet, or it couldn't be read. */
    data object Unknown : ActiveMatchSlot

    /** [id] is the unfinished match, or null when there is none. */
    data class Known(val id: MatchId?) : ActiveMatchSlot
}
