package com.gullycricket.domain.scoring

import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide

enum class MatchPhase {
    FIRST_INNINGS,
    INNINGS_BREAK,
    SECOND_INNINGS,
    FINISHED
}

/** Why an innings ended (the spec's four ways). */
enum class InningsEnd {
    OVERS_COMPLETE,
    ALL_OUT,
    TARGET_REACHED,
    ENDED_BY_UMPIRE
}

/** What the umpire has to choose before the next ball can be bowled. */
enum class PendingChoice {
    OPENERS,
    NEW_BATTER,
    BOWLER
}

/**
 * A ball in the "This over" strip (SCO-04). [over] is the number of overs completed before it
 * and [ball] the legal ball it was (or, for a wide or no ball, the one being attempted): the
 * first ball of the match is 0.1, the last ball of the third over is 2.6.
 */
data class BallInOver(val delivery: MatchEvent.Delivery, val over: Int, val ball: Int)

data class BatterScore(
    val player: Int,
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    /** Null while the batter is not out. */
    val dismissal: Dismissal? = null,
    /** The bowler credited with the wicket: null while not out, and for a run out. */
    val dismissedBy: Int? = null
)

/** A bowler's figures: overs (as legal balls), maidens, runs and wickets. */
data class BowlerFigures(
    val player: Int,
    val legalBalls: Int = 0,
    val maidens: Int = 0,
    val runs: Int = 0,
    val wickets: Int = 0
)

data class InningsState(
    val battingSide: TeamSide,
    val runs: Int = 0,
    val wickets: Int = 0,
    val legalBalls: Int = 0,
    val wides: Int = 0,
    val noBalls: Int = 0,
    val byes: Int = 0,
    val striker: Int? = null,
    val nonStriker: Int? = null,
    val bowler: Int? = null,
    /** Bowled the over just finished, so may not bowl the next one. */
    val lastOverBowler: Int? = null,
    /** In batting order. */
    val batters: List<BatterScore> = emptyList(),
    /** In the order they first bowled. */
    val bowlers: List<BowlerFigures> = emptyList(),
    /** The over being bowled; empty again after its sixth legal ball (SCO-04). */
    val thisOver: List<BallInOver> = emptyList(),
    /** Runs the current bowler has given away this over, to spot a maiden. */
    val overRunsConceded: Int = 0,
    /** The latest ball of this innings. */
    val lastBall: BallInOver? = null,
    /** Null while the innings is being played. */
    val end: InningsEnd? = null
) {
    val bowlingSide: TeamSide
        get() = battingSide.opponent

    val extras: Int
        get() = wides + noBalls + byes

    val completedOvers: Int
        get() = legalBalls / CricketConstants.BALLS_PER_OVER

    /** Legal balls bowled in the over being bowled: 26 balls is 4 overs and 2 balls. */
    val ballsIntoOver: Int
        get() = legalBalls % CricketConstants.BALLS_PER_OVER

    fun batter(player: Int?): BatterScore? = batters.firstOrNull { it.player == player }

    fun figures(player: Int?): BowlerFigures? = bowlers.firstOrNull { it.player == player }
}

/** The second innings' chase (SCO-02). */
data class Chase(val target: Int, val runsNeeded: Int, val ballsLeft: Int)

/** Everything [ScoringEngine] works out from a match's events. */
data class MatchState(
    val settings: MatchSettings,
    val phase: MatchPhase,
    val firstInnings: InningsState,
    val secondInnings: InningsState? = null,
    val pending: PendingChoice? = null,
    /** How many events have been recorded; Undo needs at least one (SCO-05). */
    val eventCount: Int = 0
) {
    val currentInnings: InningsState
        get() = secondInnings ?: firstInnings

    val isInningsInProgress: Boolean
        get() = phase == MatchPhase.FIRST_INNINGS || phase == MatchPhase.SECOND_INNINGS

    /** A ball can be recorded: an innings is on and nobody has to be picked first. */
    val isReadyToScore: Boolean
        get() = isInningsInProgress && pending == null

    /** The first innings score plus one, once the first innings is over. */
    val target: Int?
        get() = if (firstInnings.end == null) null else firstInnings.runs + 1

    val chase: Chase?
        get() {
            val second = secondInnings ?: return null
            val target = firstInnings.runs + 1
            val balls = CricketConstants.ballsInInnings(settings.oversPerInnings)
            return Chase(
                target = target,
                runsNeeded = (target - second.runs).coerceAtLeast(0),
                ballsLeft = (balls - second.legalBalls).coerceAtLeast(0)
            )
        }

    val canUndo: Boolean
        get() = eventCount > 0
}
