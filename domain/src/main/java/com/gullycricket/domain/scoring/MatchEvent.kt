package com.gullycricket.domain.scoring

/**
 * Something the umpire recorded. A saved match is the list of these, in order; [ScoringEngine]
 * works out the score from it (spec: "Don't save the score itself"). Players are numbered by
 * their place in the squad: 0 is the first name on the setup screen.
 */
sealed interface MatchEvent {

    /** One ball bowled. */
    sealed interface Delivery : MatchEvent

    /** Runs off the bat: 0, 1, 2, 3, 4 or 6. A legal ball. */
    data class Runs(val runs: Int) : Delivery

    /** Runs taken without the bat touching the ball. A legal ball; the runs are extras. */
    data class Byes(val runs: Int) : Delivery

    /** One run, and the ball is bowled again. */
    data object Wide : Delivery

    /** One run, and the ball is bowled again. */
    data object NoBall : Delivery

    /** A batter is out. A legal ball with no runs. Only a run out can dismiss the non-striker. */
    data class Wicket(val dismissal: Dismissal, val batterOut: BatterEnd = BatterEnd.STRIKER) :
        Delivery

    /**
     * Who bats and who bowls. Never a ball. Undo takes these back together with the ball that
     * made them necessary (see [ScoringEngine.undo]).
     */
    sealed interface Lineup : MatchEvent

    data class OpenersChosen(val striker: Int, val nonStriker: Int) : Lineup

    data class BowlerChosen(val bowler: Int) : Lineup

    /** Walks in after a wicket, at the end the out batter left. */
    data class NewBatterChosen(val batter: Int) : Lineup

    /** The batters change ends, for example after crossing on a wide. */
    data object SwapStrike : MatchEvent

    /** The umpire ends the innings from the menu (SCO-08). */
    data object EndInnings : MatchEvent

    /** "Start second innings" on the innings break panel (SCO-06). */
    data object StartSecondInnings : MatchEvent
}

/** How a batter got out. */
enum class Dismissal {
    BOWLED,
    CAUGHT,
    LBW,
    STUMPED,
    RUN_OUT,
    HIT_WICKET;

    /** Every wicket counts for the bowler except a run out. */
    val creditsBowler: Boolean
        get() = this != RUN_OUT
}

/** The two batters: the one facing the bowler, and the one at the other end. */
enum class BatterEnd {
    STRIKER,
    NON_STRIKER
}
