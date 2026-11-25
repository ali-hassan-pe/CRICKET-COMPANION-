package com.gullycricket.domain.scoring

import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.scoring.MatchEvent.Byes
import com.gullycricket.domain.scoring.MatchEvent.Delivery
import com.gullycricket.domain.scoring.MatchEvent.NoBall
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.domain.scoring.MatchEvent.Wide

// The spec's rules table, one question at a time, for each kind of ball.

/** Counts towards the over: everything except a wide and a no ball. */
val Delivery.isLegal: Boolean
    get() = when (this) {
        is Runs, is Byes, is Wicket -> true
        Wide, NoBall -> false
    }

/** Runs added to the team's score. */
val Delivery.teamRuns: Int
    get() = when (this) {
        is Runs -> runs
        is Byes -> runs
        Wide -> CricketConstants.WIDE_RUNS
        NoBall -> CricketConstants.NO_BALL_RUNS
        is Wicket -> 0
    }

/** Runs credited to the batter on strike. */
val Delivery.batterRuns: Int
    get() = when (this) {
        is Runs -> runs
        is Byes, Wide, NoBall, is Wicket -> 0
    }

/** Runs charged to the bowler: byes are the keeper's, not the bowler's. */
val Delivery.bowlerRuns: Int
    get() = when (this) {
        is Runs -> runs
        Wide -> CricketConstants.WIDE_RUNS
        NoBall -> CricketConstants.NO_BALL_RUNS
        is Byes, is Wicket -> 0
    }

/** Runs the batters ran between the wickets. An odd number means they swapped ends. */
val Delivery.runsRun: Int
    get() = when (this) {
        is Runs -> runs
        is Byes -> runs
        Wide, NoBall, is Wicket -> 0
    }

/** Counts as a ball faced by the striker: every ball except a wide. */
val Delivery.isFacedByBatter: Boolean
    get() = when (this) {
        is Runs, is Byes, is Wicket, NoBall -> true
        Wide -> false
    }

/** Whether the keypad could have produced this ball. */
internal val Delivery.isValid: Boolean
    get() = when (this) {
        is Runs -> runs in CricketConstants.SCORING_RUNS
        is Byes -> runs in CricketConstants.MIN_BYES..CricketConstants.MAX_BYES
        is Wicket -> batterOut == BatterEnd.STRIKER || dismissal == Dismissal.RUN_OUT
        Wide, NoBall -> true
    }
