package com.gullycricket.domain.scoring

import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.match.MatchSettings
import javax.inject.Inject

/**
 * Every cricket rule the scorepad follows, in plain Kotlin with no Android code (guidelines §1).
 *
 * A match is a list of [MatchEvent]s. [replay] works out the score from that list, [record]
 * checks and applies one more event, and [undo] works out the list after Undo. Nothing here is
 * stored, so the same events always give the same score.
 */
class ScoringEngine @Inject constructor() {

    /** A new match: the first innings, waiting for the opening batters. */
    fun start(settings: MatchSettings): MatchState = MatchState(
        settings = settings,
        phase = MatchPhase.FIRST_INNINGS,
        firstInnings = InningsState(battingSide = settings.battingFirst),
        pending = PendingChoice.OPENERS
    )

    /** The match after every event in [events], in order. An event the rules refuse is skipped. */
    fun replay(settings: MatchSettings, events: List<MatchEvent>): MatchState =
        events.fold(start(settings)) { state, event -> record(state, event) ?: state }

    /** The match after [event], or null when the rules don't allow it now. */
    fun record(state: MatchState, event: MatchEvent): MatchState? {
        val next = when (event) {
            is MatchEvent.Delivery -> bowl(state, event)
            is MatchEvent.OpenersChosen -> chooseOpeners(state, event)
            is MatchEvent.BowlerChosen -> chooseBowler(state, event)
            is MatchEvent.NewBatterChosen -> chooseNewBatter(state, event)
            MatchEvent.SwapStrike -> swapStrike(state)
            MatchEvent.EndInnings -> endInnings(state)
            MatchEvent.StartSecondInnings -> startSecondInnings(state)
        }
        return next?.copy(eventCount = state.eventCount + 1)
    }

    fun canRecord(state: MatchState, event: MatchEvent): Boolean = record(state, event) != null

    /**
     * The events left after Undo (SCO-05). Undo takes back the last thing the umpire did: a ball,
     * "End innings", "Start second innings" or a strike swap. Picks made because of that ball
     * (the next bowler, the new batter) go with it, so Undo after a wicket brings the wicket back
     * rather than only the new batter. Picks at the start of an innings, before any ball, are
     * taken back on their own, so the umpire can choose again.
     */
    fun undo(events: List<MatchEvent>): List<MatchEvent> {
        var end = events.size
        while (end > 0 && events[end - 1] is MatchEvent.Lineup) end--
        val removedPicks = end < events.size
        val opensInnings =
            removedPicks && events.getOrNull(end - 1) == MatchEvent.StartSecondInnings
        if (end > 0 && !opensInnings) end--
        return events.take(end)
    }

    private fun bowl(state: MatchState, delivery: MatchEvent.Delivery): MatchState? {
        val innings = state.currentInnings
        val striker = innings.striker
        val bowler = innings.bowler
        if (!state.isReadyToScore || striker == null || bowler == null || !delivery.isValid) {
            return null
        }

        val ball = BallInOver(
            delivery,
            over = innings.completedOvers,
            ball =
                innings.ballsIntoOver + 1
        )
        val bowled = innings.copy(
            runs = innings.runs + delivery.teamRuns,
            wickets = innings.wickets + if (delivery is MatchEvent.Wicket) 1 else 0,
            legalBalls = innings.legalBalls + if (delivery.isLegal) 1 else 0,
            wides = innings.wides + if (delivery == MatchEvent.Wide) delivery.teamRuns else 0,
            noBalls = innings.noBalls + if (delivery == MatchEvent.NoBall) delivery.teamRuns else 0,
            byes = innings.byes + if (delivery is MatchEvent.Byes) delivery.runs else 0,
            batters = innings.batters.map {
                it.afterBall(delivery, striker, innings.nonStriker, bowler)
            },
            bowlers = innings.bowlers.map { it.afterBall(delivery, bowler) },
            thisOver = innings.thisOver + ball,
            overRunsConceded = innings.overRunsConceded + delivery.bowlerRuns,
            lastBall = ball
        ).afterRunning(delivery)

        val overComplete = delivery.isLegal && bowled.ballsIntoOver == 0
        val afterOver = if (overComplete) bowled.completeOver() else bowled
        val end = inningsEnd(state, afterOver)
        return if (end == null) {
            state.withInnings(afterOver).copy(pending = afterOver.nextChoice())
        } else {
            finishInnings(state, afterOver.copy(end = end))
        }
    }

    private fun chooseOpeners(state: MatchState, event: MatchEvent.OpenersChosen): MatchState? {
        val valid = state.pending == PendingChoice.OPENERS &&
            event.striker != event.nonStriker &&
            state.isInSquad(event.striker) &&
            state.isInSquad(event.nonStriker)
        if (!valid) return null
        val innings = state.currentInnings.copy(
            striker = event.striker,
            nonStriker = event.nonStriker,
            batters = listOf(BatterScore(event.striker), BatterScore(event.nonStriker))
        )
        return state.withInnings(innings).copy(pending = innings.nextChoice())
    }

    private fun chooseBowler(state: MatchState, event: MatchEvent.BowlerChosen): MatchState? {
        val current = state.currentInnings
        val valid = state.pending == PendingChoice.BOWLER &&
            state.isInSquad(event.bowler) &&
            event.bowler != current.lastOverBowler
        if (!valid) return null
        val bowlers = if (current.figures(event.bowler) == null) {
            current.bowlers + BowlerFigures(event.bowler)
        } else {
            current.bowlers
        }
        val innings = current.copy(bowler = event.bowler, bowlers = bowlers)
        return state.withInnings(innings).copy(pending = innings.nextChoice())
    }

    private fun chooseNewBatter(state: MatchState, event: MatchEvent.NewBatterChosen): MatchState? {
        val current = state.currentInnings
        val valid = state.pending == PendingChoice.NEW_BATTER &&
            state.isInSquad(event.batter) &&
            current.batter(event.batter) == null
        if (!valid) return null
        val atCrease = if (current.striker == null) {
            current.copy(striker = event.batter)
        } else {
            current.copy(nonStriker = event.batter)
        }
        val innings = atCrease.copy(batters = current.batters + BatterScore(event.batter))
        return state.withInnings(innings).copy(pending = innings.nextChoice())
    }

    private fun swapStrike(state: MatchState): MatchState? {
        val innings = state.currentInnings
        if (!state.isInningsInProgress || innings.striker == null || innings.nonStriker == null) {
            return null
        }
        return state.withInnings(
            innings.copy(striker = innings.nonStriker, nonStriker = innings.striker)
        )
    }

    private fun endInnings(state: MatchState): MatchState? {
        if (!state.isInningsInProgress) return null
        return finishInnings(state, state.currentInnings.copy(end = InningsEnd.ENDED_BY_UMPIRE))
    }

    private fun startSecondInnings(state: MatchState): MatchState? {
        if (state.phase != MatchPhase.INNINGS_BREAK) return null
        return state.copy(
            phase = MatchPhase.SECOND_INNINGS,
            secondInnings = InningsState(battingSide = state.firstInnings.battingSide.opponent),
            pending = PendingChoice.OPENERS
        )
    }

    /** The spec's ways an innings ends, checked after every ball. */
    private fun inningsEnd(state: MatchState, innings: InningsState): InningsEnd? {
        val settings = state.settings
        val chasing = state.phase == MatchPhase.SECOND_INNINGS
        return when {
            chasing && innings.runs > state.firstInnings.runs -> InningsEnd.TARGET_REACHED

            innings.wickets >= CricketConstants.wicketsToAllOut(settings.playersPerSide) ->
                InningsEnd.ALL_OUT

            innings.legalBalls >= CricketConstants.ballsInInnings(settings.oversPerInnings) ->
                InningsEnd.OVERS_COMPLETE

            else -> null
        }
    }

    private fun finishInnings(state: MatchState, innings: InningsState): MatchState =
        when (state.phase) {
            MatchPhase.FIRST_INNINGS ->
                state.copy(phase = MatchPhase.INNINGS_BREAK, firstInnings = innings, pending = null)

            MatchPhase.SECOND_INNINGS ->
                state.copy(phase = MatchPhase.FINISHED, secondInnings = innings, pending = null)

            // No innings is being played, so there is nothing to finish.
            MatchPhase.INNINGS_BREAK, MatchPhase.FINISHED -> state
        }

    private fun MatchState.withInnings(innings: InningsState): MatchState =
        if (secondInnings == null) copy(firstInnings = innings) else copy(secondInnings = innings)

    private fun MatchState.isInSquad(player: Int): Boolean =
        player in 0 until settings.playersPerSide

    /** Who has to be picked next: openers, then a batter for an empty end, then a bowler. */
    private fun InningsState.nextChoice(): PendingChoice? = when {
        striker == null && nonStriker == null -> PendingChoice.OPENERS
        striker == null || nonStriker == null -> PendingChoice.NEW_BATTER
        bowler == null -> PendingChoice.BOWLER
        else -> null
    }

    /** Batters who ran an odd number of runs end up at the other end; a wicket empties an end. */
    private fun InningsState.afterRunning(delivery: MatchEvent.Delivery): InningsState {
        val crossed = if (delivery.runsRun % 2 == 1) {
            copy(striker = nonStriker, nonStriker = striker)
        } else {
            this
        }
        if (delivery !is MatchEvent.Wicket) return crossed
        return when (delivery.batterOut) {
            BatterEnd.STRIKER -> crossed.copy(striker = null)
            BatterEnd.NON_STRIKER -> crossed.copy(nonStriker = null)
        }
    }

    /**
     * After the sixth legal ball: a maiden if the bowler gave nothing away, the batters change
     * ends, the "This over" strip clears, and the next over needs a different bowler.
     */
    private fun InningsState.completeOver(): InningsState {
        val maiden = overRunsConceded == 0
        return copy(
            striker = nonStriker,
            nonStriker = striker,
            bowler = null,
            lastOverBowler = bowler,
            bowlers = bowlers.map { figures ->
                if (maiden && figures.player == bowler) {
                    figures.copy(maidens = figures.maidens + 1)
                } else {
                    figures
                }
            },
            thisOver = emptyList(),
            overRunsConceded = 0
        )
    }

    private fun BatterScore.afterBall(
        delivery: MatchEvent.Delivery,
        striker: Int,
        nonStriker: Int?,
        bowler: Int
    ): BatterScore {
        val faced = if (player == striker) {
            copy(
                runs = runs + delivery.batterRuns,
                balls = balls + if (delivery.isFacedByBatter) 1 else 0,
                fours = fours + if (delivery.isBoundary(CricketConstants.FOUR)) 1 else 0,
                sixes = sixes + if (delivery.isBoundary(CricketConstants.SIX)) 1 else 0
            )
        } else {
            this
        }
        if (delivery !is MatchEvent.Wicket) return faced
        val outPlayer = when (delivery.batterOut) {
            BatterEnd.STRIKER -> striker
            BatterEnd.NON_STRIKER -> nonStriker
        }
        if (player != outPlayer) return faced
        val credited = if (delivery.dismissal.creditsBowler) bowler else null
        return faced.copy(dismissal = delivery.dismissal, dismissedBy = credited)
    }

    private fun BowlerFigures.afterBall(delivery: MatchEvent.Delivery, bowler: Int): BowlerFigures {
        if (player != bowler) return this
        val wicket = delivery is MatchEvent.Wicket && delivery.dismissal.creditsBowler
        return copy(
            legalBalls = legalBalls + if (delivery.isLegal) 1 else 0,
            runs = runs + delivery.bowlerRuns,
            wickets = wickets + if (wicket) 1 else 0
        )
    }

    private fun MatchEvent.Delivery.isBoundary(runs: Int): Boolean =
        this is MatchEvent.Runs && this.runs == runs
}
