package com.gullycricket.feature.summary

import androidx.compose.runtime.Immutable
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.match.TeamSide
import kotlinx.collections.immutable.ImmutableList

/** What the Summary draws: loading, an error, or the result (spec "ViewModel"). */
@Immutable
sealed interface SummaryUiState {
    data object Loading : SummaryUiState

    /** SUM-10. [canRetry] is false when there is nothing to try again, like a missing match. */
    @Immutable
    data class Error(val message: UiText, val canRetry: Boolean) : SummaryUiState

    /** Every number is formatted here; the composables only draw. */
    @Immutable
    data class Ready(
        val result: ResultUi,
        val format: FormatUi,
        /** Both innings, in batting order (SUM-04). */
        val innings: ImmutableList<InningsUi>,
        val playerOfTheMatch: PlayerOfTheMatchUi?,
        /** Undo from the final result is offered unless a different match is being played. */
        val canUndo: Boolean,
        val isUndoing: Boolean,
        val dialog: SummaryDialogUi?
    ) : SummaryUiState
}

/** SUM-02 and the finish details. */
@Immutable
data class ResultUi(
    /** "Gully Boys won by 3 wickets", "Royal Challengers won by 12 runs" or "Match tied". */
    val headline: UiText,
    /** Null for a tie: nobody won (SUM-05). */
    val winner: TeamSide?,
    /** "With 5 balls to spare", "Gully Kings defended 74", "Scores level on 74"... */
    val finish: UiText?,
    /** "Needed 3 runs off the last 2 balls"; null if the umpire ended the match. */
    val lastBall: UiText?
)

/** SUM-03, and when the match finished. */
@Immutable
data class FormatUi(
    /** "5 ov / side". */
    val overs: UiText,
    /** "6 players (all out at 5)". */
    val players: UiText,
    /** The format as one line, for TalkBack: "5 overs per side, 6 players per team". */
    val spoken: UiText,
    /** "Nov 26, 2026, 4:45 PM". */
    val finishedAt: UiText
)

/** One innings' card (SUM-04, SUM-05). */
@Immutable
data class InningsUi(
    /** 1 or 2. */
    val number: Int,
    /** "1st innings". */
    val label: UiText,
    val side: TeamSide,
    val team: UiText,
    val isWinner: Boolean,
    /** The losing side's innings. Neither innings is in a tie. */
    val isRunnerUp: Boolean,
    /** "Batted first" or "Chased". */
    val role: UiText,
    /** "Set a target of 75", or "Target 75 · Required rate 15.00". */
    val detail: UiText,
    val runs: Int,
    val wickets: Int,
    /** "4.5 / 5.0 ov". */
    val overs: UiText,
    /** "(RR 15.51)". */
    val runRate: UiText,
    /** "Extras: 3". */
    val extras: UiText,
    /** "(2 wd, 1 nb, 0 b)". */
    val extrasDetail: UiText,
    /** The extras strip as TalkBack reads it: "3 extras: 2 wides, 1 no ball, 0 byes. All out". */
    val extrasSpoken: UiText,
    /** "All out", "Overs done", "Target reached" or "Ended early". */
    val end: UiText,
    /** The card's header as TalkBack reads it. */
    val spoken: UiText,
    val batters: ImmutableList<BatterRowUi>,
    val bowlers: ImmutableList<BowlerRowUi>
)

@Immutable
data class BatterRowUi(
    val player: Int,
    val name: UiText,
    /** "caught b Farhan", "run out" or "not out". */
    val howOut: UiText,
    val runs: Int,
    /** "(11)". */
    val balls: UiText,
    /** Fours and sixes: "2/3". */
    val boundaries: UiText,
    /** "254.5", or "–" before the first ball faced. */
    val strikeRate: UiText,
    /** "Winning four", on the batter who hit the winning runs. */
    val winningHit: UiText?,
    val spoken: UiText
)

@Immutable
data class BowlerRowUi(
    val player: Int,
    val name: UiText,
    /** "2.0". */
    val overs: UiText,
    val maidens: Int,
    val runs: Int,
    val wickets: Int,
    /** "9.00". */
    val economy: UiText,
    /** Overs-maidens-runs-wickets for narrow screens: "2.0-0-18-2". */
    val figures: UiText,
    val spoken: UiText
)

@Immutable
data class PlayerOfTheMatchUi(
    val side: TeamSide,
    /** "Arjun (Gully Kings)". */
    val name: UiText,
    /** "24* (8) · 2/18 (2.0 ov)". */
    val performance: UiText,
    val points: Int,
    val spoken: UiText
)

@Immutable
sealed interface SummaryDialogUi {
    data object ConfirmUndo : SummaryDialogUi
}
