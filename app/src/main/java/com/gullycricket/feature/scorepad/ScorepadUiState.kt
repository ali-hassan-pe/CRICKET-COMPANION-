package com.gullycricket.feature.scorepad

import androidx.compose.runtime.Immutable
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.match.TeamSide
import kotlinx.collections.immutable.ImmutableList

/** What the scorepad draws: loading, an error, or the match. */
@Immutable
sealed interface ScorepadUiState {
    data object Loading : ScorepadUiState

    @Immutable
    data class Error(val message: UiText) : ScorepadUiState

    /**
     * The match, split into one object per card so a ball redraws only what changed. Every
     * number is already formatted here; the composables only draw.
     */
    @Immutable
    data class Ready(
        val header: InningsHeaderUi,
        val scoreboard: ScoreboardUi,
        /** Null when no over is being bowled: the break, or after the match. */
        val thisOver: ThisOverUi?,
        /** "Ball 4.2 recorded (2 runs). Tap Undo anytime.", or null before the first ball. */
        val status: UiText?,
        /** What fills the bottom of the screen: the keypad, a picker or a panel. */
        val deck: DeckUi,
        val canUndo: Boolean,
        val menu: MenuUi,
        val dialog: ScorepadDialogUi?
    ) : ScorepadUiState
}

/** The strip above the score: "CHASING Gully Kings · Tgt 75 · Tigers 74/5 (5.0)". */
@Immutable
data class InningsHeaderUi(
    val battingSide: TeamSide,
    val battingTeam: UiText,
    /** "Batting", "Chasing", "Innings break" or "Match over". */
    val tag: UiText,
    /** "Tgt 75" from the second innings on. */
    val target: UiText?,
    /** The first innings' score while the second is played: "Tigers 74/5 (5.0)". */
    val otherInnings: UiText?
)

@Immutable
data class ScoreboardUi(
    val runs: Int,
    val wickets: Int,
    /** "4.2". */
    val overs: UiText,
    /** "Max 5.0 ov". */
    val maxOvers: UiText,
    /** The score as TalkBack reads it: "68 runs for 4 wickets, after 4.2 overs". */
    val spoken: UiText,
    /** Second innings only (SCO-02). */
    val chase: ChaseUi?,
    val runRate: UiText,
    /** Second innings only. */
    val requiredRate: UiText?,
    val extras: Int,
    /** "(w2, nb2, b0)". */
    val extrasDetail: UiText,
    val extrasSpoken: UiText,
    /** Null until the openers are picked. */
    val atCrease: AtCreaseUi?
)

@Immutable
data class ChaseUi(
    /** "Need 7 off 4b", the design's one-line shorthand. */
    val equation: UiText,
    /** "Need 7 runs off 4 balls", as TalkBack reads it. */
    val spoken: UiText,
    /** "Req 10.50". */
    val requiredChip: UiText
)

/** The two batters and the bowler. An empty end or no bowler means a pick is due. */
@Immutable
data class AtCreaseUi(val striker: BatterUi?, val nonStriker: BatterUi?, val bowler: BowlerUi?)

@Immutable
data class BatterUi(
    val name: UiText,
    /** "24 (11b)". */
    val score: UiText,
    /** "2×4 1×6", or null before the first boundary. */
    val boundaries: UiText?
)

@Immutable
data class BowlerUi(
    val name: UiText,
    /** Overs-maidens-runs-wickets: "0.2-0-3-1". */
    val figures: UiText
)

@Immutable
data class ThisOverUi(
    /** "This over (5th)". */
    val title: UiText,
    /** "3 runs · 1 wk". */
    val summary: UiText,
    /** The balls so far, then a placeholder for each legal ball still to come. */
    val balls: ImmutableList<BallChipUi>
)

enum class BallKind {
    DOT,
    RUNS,
    FOUR,
    SIX,
    WICKET,
    EXTRA,
    UPCOMING
}

@Immutable
data class BallChipUi(
    /** Stable across recompositions, for the lazy row. */
    val key: String,
    /** "1", "W", "Wd", "2b", "•". */
    val text: UiText,
    /** "4.1". */
    val label: UiText,
    val kind: BallKind,
    /** "Ball 4.1: 1 run". */
    val spoken: UiText
)

/** Which player a picker is asking for. */
enum class PlayerPick {
    STRIKER,
    NON_STRIKER,
    NEW_BATTER,
    BOWLER
}

@Immutable
data class PlayerOptionUi(
    val player: Int,
    val name: UiText,
    /** The bowler's figures so far, or why they can't be picked. */
    val detail: UiText?,
    val enabled: Boolean
)

/** The bottom of the screen. */
@Immutable
sealed interface DeckUi {
    /** SCO-03: the scoring keys. */
    data object Keypad : DeckUi

    @Immutable
    data class PickPlayer(
        val pick: PlayerPick,
        val title: UiText,
        /** "From Gully Kings". */
        val team: UiText,
        val options: ImmutableList<PlayerOptionUi>
    ) : DeckUi

    data object PickDismissal : DeckUi

    @Immutable
    data class PickRunOutBatter(val striker: UiText, val nonStriker: UiText) : DeckUi

    data object PickByes : DeckUi

    /** SCO-06. */
    @Immutable
    data class InningsBreak(
        /** "Gully Kings scored 45/2 in 5.0 overs". */
        val summary: UiText,
        /** "Target 46". */
        val target: UiText,
        /** "Street Tigers need 46 runs from 30 balls". */
        val chase: UiText
    ) : DeckUi

    /** SCO-07: shown only for the moment before the Summary opens. */
    data object MatchOver : DeckUi
}

/** SCO-08. "End innings" is hidden during the break. */
@Immutable
data class MenuUi(val isOpen: Boolean, val canSwapStrike: Boolean, val canEndInnings: Boolean)

@Immutable
sealed interface ScorepadDialogUi {
    @Immutable
    data class ConfirmEndInnings(
        /** "End this innings?", or "End the match?" in the second innings. */
        val title: UiText,
        val message: UiText
    ) : ScorepadDialogUi

    data object ConfirmQuit : ScorepadDialogUi
}
