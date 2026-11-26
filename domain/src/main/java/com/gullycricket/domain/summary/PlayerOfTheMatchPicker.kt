package com.gullycricket.domain.summary

import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.MatchResult
import com.gullycricket.domain.result.winningSide
import com.gullycricket.domain.scoring.BatterScore
import com.gullycricket.domain.scoring.BowlerFigures
import com.gullycricket.domain.scoring.InningsState
import com.gullycricket.domain.scoring.MatchState
import javax.inject.Inject

/**
 * Picks the player of the match with a simple points formula, so the choice is easy to explain:
 * a point per run, a bonus point per four and two per six, 25 per wicket and 12 per maiden.
 * Equal points go to the winning side's player, then to more runs, then to more wickets, and
 * finally to whoever comes first in the squads, so the same match always gives the same pick.
 */
class PlayerOfTheMatchPicker @Inject constructor() {

    /** The pick, or null if nobody scored a point. */
    fun pick(state: MatchState, result: MatchResult): PlayerOfTheMatch? {
        val chase = state.secondInnings ?: return null
        val winner = result.winningSide
        val ranking = compareBy<PlayerOfTheMatch> { it.points }
            .thenBy { it.side == winner }
            .thenBy { it.batting?.runs ?: 0 }
            .thenBy { it.bowling?.wickets ?: 0 }
            .thenByDescending { it.side.ordinal }
            .thenByDescending { it.player }
        return TeamSide.entries
            .flatMap { side -> candidates(state.firstInnings, chase, side) }
            .filter { it.points > 0 }
            .maxWithOrNull(ranking)
    }

    /** Everyone on [side] who batted or bowled. */
    private fun candidates(
        first: InningsState,
        second: InningsState,
        side: TeamSide
    ): List<PlayerOfTheMatch> {
        val battedFirst = first.battingSide == side
        val batting = if (battedFirst) first else second
        val bowling = if (battedFirst) second else first
        val players = (batting.batters.map { it.player } + bowling.bowlers.map { it.player })
            .distinct()
        return players.map { player ->
            val batted = batting.batter(player)
            val bowled = bowling.figures(player)
            PlayerOfTheMatch(
                side = side,
                player = player,
                batting = batted,
                bowling = bowled,
                points = battingPoints(batted) + bowlingPoints(bowled)
            )
        }
    }

    private fun battingPoints(score: BatterScore?): Int = if (score == null) {
        0
    } else {
        score.runs * CricketConstants.POINTS_PER_RUN +
            score.fours * CricketConstants.POINTS_PER_FOUR +
            score.sixes * CricketConstants.POINTS_PER_SIX
    }

    private fun bowlingPoints(figures: BowlerFigures?): Int = if (figures == null) {
        0
    } else {
        figures.wickets * CricketConstants.POINTS_PER_WICKET +
            figures.maidens * CricketConstants.POINTS_PER_MAIDEN
    }
}
