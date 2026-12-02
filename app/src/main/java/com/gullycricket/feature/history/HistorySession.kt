package com.gullycricket.feature.history

import com.gullycricket.domain.history.MatchHistoryEntry
import com.gullycricket.domain.match.MatchId

/** History as last read from storage. Cards are built once per read, not on every keystroke. */
internal sealed interface HistoryFeed {
    data object Loading : HistoryFeed

    data object Failed : HistoryFeed

    /** Newest first. */
    data class Loaded(val matches: List<HistoryItem>) : HistoryFeed
}

/** A saved match and the card that shows it. */
internal data class HistoryItem(val entry: MatchHistoryEntry, val card: MatchCardUi)

/** The rest of the screen's state, owned by the ViewModel. */
internal data class HistoryScreenState(
    val isMenuOpen: Boolean = false,
    val dialog: HistoryDialog? = null,
    /**
     * Matches swiped away whose deletion is still on its way to the list. Hidden at once, so a
     * swiped card never springs back while storage catches up.
     */
    val deleting: Set<MatchId> = emptySet(),
    /** HIS-07: the match just deleted, while its Undo is offered. */
    val pendingUndo: MatchId? = null
)

internal enum class HistoryDialog {
    ConfirmClear
}
