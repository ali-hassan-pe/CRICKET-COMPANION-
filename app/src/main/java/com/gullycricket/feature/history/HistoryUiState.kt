package com.gullycricket.feature.history

import androidx.compose.runtime.Immutable
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.match.TeamSide
import kotlinx.collections.immutable.ImmutableList

/** What Match History draws. Every text is a [UiText] the UI resolves (guidelines §5). */
@Immutable
sealed interface HistoryUiState {
    @Immutable
    data object Loading : HistoryUiState

    /** HIS-09: history couldn't be read; "Try again" reads it again. */
    @Immutable
    data object Error : HistoryUiState

    /** HIS-05: no finished match is saved yet. [undo] as in [Matches]. */
    @Immutable
    data class Empty(val undo: String? = null) : HistoryUiState

    /** HIS-02: the saved matches, newest first, narrowed by the search and team filters. */
    @Immutable
    data class Matches(
        val search: String,
        /** "All matches (N)" first, then one per team. */
        val filters: ImmutableList<TeamFilterUi>,
        /** Empty when the search and filter leave nothing. */
        val cards: ImmutableList<MatchCardUi>,
        val isMenuOpen: Boolean,
        val dialog: HistoryDialogUi?,
        /**
         * HIS-07: the match just deleted, while "Match deleted" with Undo shows; null otherwise.
         * Kept in the state, so the message comes back when the screen is rebuilt (rotation).
         */
        val undo: String? = null
    ) : HistoryUiState
}

/** The match whose deletion can still be undone, whatever the screen shows. */
val HistoryUiState.pendingUndo: String?
    get() = when (this) {
        is HistoryUiState.Empty -> undo
        is HistoryUiState.Matches -> undo
        HistoryUiState.Loading, HistoryUiState.Error -> null
    }

/** One team filter pill. */
@Immutable
data class TeamFilterUi(
    /** Unique among the filters, for the list key. */
    val key: String,
    /** The team, or null for "All matches". */
    val team: String?,
    val label: UiText,
    /** The label with the number of matches, for TalkBack. */
    val spoken: UiText,
    val isSelected: Boolean
)

/** HIS-02: one match card. */
@Immutable
data class MatchCardUi(
    val id: String,
    /** "Today, 4:45 PM". */
    val finishedAt: UiText,
    /** The most recent match of all gets a "Latest" chip. */
    val isLatest: Boolean,
    /** "5 ov · 6 players". */
    val format: UiText,
    /** "Gully Kings won by 3 wickets" or "Match tied". */
    val result: UiText,
    /** Null for a tie. */
    val winner: TeamSide?,
    /** "With 7 balls to spare". */
    val story: UiText,
    /** Both innings, in batting order (as SUM-04). */
    val innings: ImmutableList<InningsLineUi>,
    /** The whole card for TalkBack, which reads it as one item (HIS-10). */
    val spoken: UiText
)

/** One team's innings on a card: team, how it batted and its score. */
@Immutable
data class InningsLineUi(
    val number: Int,
    val side: TeamSide,
    val team: UiText,
    val initials: UiText,
    /** "Batted 1st · RR 12.40". */
    val role: UiText,
    /** "75/5". */
    val score: UiText,
    /** "(4.5)". */
    val overs: UiText,
    val outcome: InningsOutcome
)

/** How a team's innings turned out, which sets how strongly it is drawn. */
enum class InningsOutcome {
    WON,
    LOST,
    TIED
}

@Immutable
sealed interface HistoryDialogUi {
    /** HIS-06: "Delete all matches?" for this many matches. */
    @Immutable
    data class ConfirmClear(val matches: Int) : HistoryDialogUi
}
