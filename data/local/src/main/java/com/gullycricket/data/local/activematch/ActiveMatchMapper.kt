package com.gullycricket.data.local.activematch

import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.BatterEnd
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent

internal fun Match.toStored(): StoredMatch = StoredMatch(
    id = id.value,
    teamOneName = settings.teamOneName,
    teamTwoName = settings.teamTwoName,
    oversPerInnings = settings.oversPerInnings,
    playersPerSide = settings.playersPerSide,
    battingFirst = settings.battingFirst.toStored(),
    teamOnePlayers = settings.teamOnePlayers,
    teamTwoPlayers = settings.teamTwoPlayers,
    events = events.map { it.toStored() }
)

internal fun StoredMatch.toDomain(): Match = Match(
    id = MatchId(id),
    settings = MatchSettings(
        teamOneName = teamOneName,
        teamTwoName = teamTwoName,
        oversPerInnings = oversPerInnings,
        playersPerSide = playersPerSide,
        battingFirst = battingFirst.toDomain(),
        teamOnePlayers = teamOnePlayers,
        teamTwoPlayers = teamTwoPlayers
    ),
    events = events.map { it.toDomain() }
)

private fun TeamSide.toStored(): StoredTeamSide = when (this) {
    TeamSide.TEAM_ONE -> StoredTeamSide.TEAM_ONE
    TeamSide.TEAM_TWO -> StoredTeamSide.TEAM_TWO
}

private fun StoredTeamSide.toDomain(): TeamSide = when (this) {
    StoredTeamSide.TEAM_ONE -> TeamSide.TEAM_ONE
    StoredTeamSide.TEAM_TWO -> TeamSide.TEAM_TWO
}

/** Shared with history, which saves events in the same JSON format. */
internal fun MatchEvent.toStored(): StoredEvent = when (this) {
    is MatchEvent.Runs -> StoredEvent.Runs(runs)
    is MatchEvent.Byes -> StoredEvent.Byes(runs)
    MatchEvent.Wide -> StoredEvent.Wide
    MatchEvent.NoBall -> StoredEvent.NoBall
    is MatchEvent.Wicket -> StoredEvent.Wicket(dismissal.toStored(), batterOut.toStored())
    is MatchEvent.OpenersChosen -> StoredEvent.Openers(striker, nonStriker)
    is MatchEvent.BowlerChosen -> StoredEvent.Bowler(bowler)
    is MatchEvent.NewBatterChosen -> StoredEvent.NewBatter(batter)
    MatchEvent.SwapStrike -> StoredEvent.SwapStrike
    MatchEvent.EndInnings -> StoredEvent.EndInnings
    MatchEvent.StartSecondInnings -> StoredEvent.StartSecondInnings
}

internal fun StoredEvent.toDomain(): MatchEvent = when (this) {
    is StoredEvent.Runs -> MatchEvent.Runs(runs)
    is StoredEvent.Byes -> MatchEvent.Byes(runs)
    StoredEvent.Wide -> MatchEvent.Wide
    StoredEvent.NoBall -> MatchEvent.NoBall
    is StoredEvent.Wicket -> MatchEvent.Wicket(dismissal.toDomain(), batterOut.toDomain())
    is StoredEvent.Openers -> MatchEvent.OpenersChosen(striker, nonStriker)
    is StoredEvent.Bowler -> MatchEvent.BowlerChosen(bowler)
    is StoredEvent.NewBatter -> MatchEvent.NewBatterChosen(batter)
    StoredEvent.SwapStrike -> MatchEvent.SwapStrike
    StoredEvent.EndInnings -> MatchEvent.EndInnings
    StoredEvent.StartSecondInnings -> MatchEvent.StartSecondInnings
}

private fun Dismissal.toStored(): StoredDismissal = when (this) {
    Dismissal.BOWLED -> StoredDismissal.BOWLED
    Dismissal.CAUGHT -> StoredDismissal.CAUGHT
    Dismissal.LBW -> StoredDismissal.LBW
    Dismissal.STUMPED -> StoredDismissal.STUMPED
    Dismissal.RUN_OUT -> StoredDismissal.RUN_OUT
    Dismissal.HIT_WICKET -> StoredDismissal.HIT_WICKET
}

private fun StoredDismissal.toDomain(): Dismissal = when (this) {
    StoredDismissal.BOWLED -> Dismissal.BOWLED
    StoredDismissal.CAUGHT -> Dismissal.CAUGHT
    StoredDismissal.LBW -> Dismissal.LBW
    StoredDismissal.STUMPED -> Dismissal.STUMPED
    StoredDismissal.RUN_OUT -> Dismissal.RUN_OUT
    StoredDismissal.HIT_WICKET -> Dismissal.HIT_WICKET
}

private fun BatterEnd.toStored(): StoredBatterEnd = when (this) {
    BatterEnd.STRIKER -> StoredBatterEnd.STRIKER
    BatterEnd.NON_STRIKER -> StoredBatterEnd.NON_STRIKER
}

private fun StoredBatterEnd.toDomain(): BatterEnd = when (this) {
    StoredBatterEnd.STRIKER -> BatterEnd.STRIKER
    StoredBatterEnd.NON_STRIKER -> BatterEnd.NON_STRIKER
}
