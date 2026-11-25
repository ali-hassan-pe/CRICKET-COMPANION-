package com.gullycricket.testing

import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchState
import com.gullycricket.domain.scoring.PendingChoice
import com.gullycricket.domain.scoring.ScoringEngine

/**
 * Builds a match ball by ball, the way an umpire would, so tests can say "bowl these six balls"
 * without spelling out every pick. Before each ball it makes whatever pick is due: players 0
 * and 1 open, bowlers 0 and 1 take turns, and new batters come in in squad order.
 */
class MatchScript(
    val settings: MatchSettings,
    private val engine: ScoringEngine = ScoringEngine()
) {
    private val recorded = mutableListOf<MatchEvent>()

    var state: MatchState = engine.start(settings)
        private set

    val events: List<MatchEvent>
        get() = recorded.toList()

    /** Records exactly [event]; fails the test if the rules refuse it. */
    fun record(event: MatchEvent): MatchScript = apply {
        state = checkNotNull(engine.record(state, event)) {
            "The rules refused $event in phase ${state.phase}, waiting for ${state.pending}"
        }
        recorded += event
    }

    /** Makes the pending picks, then records each ball. Picks due after the last ball wait. */
    fun bowl(vararg deliveries: MatchEvent.Delivery): MatchScript = apply {
        deliveries.forEach { delivery ->
            makePicks()
            record(delivery)
        }
    }

    /** Bowls [count] balls of [delivery]. */
    fun repeat(count: Int, delivery: MatchEvent.Delivery): MatchScript =
        bowl(*Array(count) { delivery })

    /** Makes every pick that is due, so the next ball can be bowled. */
    fun makePicks(): MatchScript = apply {
        var pending = state.pending
        while (pending != null) {
            record(pick(pending))
            pending = state.pending
        }
    }

    private fun pick(choice: PendingChoice): MatchEvent = when (choice) {
        PendingChoice.OPENERS -> MatchEvent.OpenersChosen(striker = 0, nonStriker = 1)
        PendingChoice.NEW_BATTER -> MatchEvent.NewBatterChosen(nextNewBatter())
        PendingChoice.BOWLER -> MatchEvent.BowlerChosen(nextBowler())
    }

    /** Ends the first innings and starts the second, ready for the first chasing ball. */
    fun startChase(): MatchScript = apply {
        if (state.isInningsInProgress) record(MatchEvent.EndInnings)
        record(MatchEvent.StartSecondInnings)
        makePicks()
    }

    private fun nextNewBatter(): Int {
        val innings = state.currentInnings
        return (0 until settings.playersPerSide).first { innings.batter(it) == null }
    }

    private fun nextBowler(): Int =
        if (state.currentInnings.lastOverBowler == FIRST_BOWLER) SECOND_BOWLER else FIRST_BOWLER

    private companion object {
        const val FIRST_BOWLER = 0
        const val SECOND_BOWLER = 1
    }
}

/** Starts a [MatchScript] for these settings. */
fun MatchSettings.script(): MatchScript = MatchScript(this)
