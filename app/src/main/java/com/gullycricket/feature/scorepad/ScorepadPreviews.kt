package com.gullycricket.feature.scorepad

import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.BowlerChosen
import com.gullycricket.domain.scoring.MatchEvent.OpenersChosen
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.ScoredMatch
import com.gullycricket.domain.scoring.ScoringEngine

/**
 * Real matches for the previews, scored by the real engine and drawn through the real mapper,
 * so a preview always shows what the app would.
 */
internal object ScorepadPreviews {

    private val engine = ScoringEngine()

    private val settings = MatchSettings(
        teamOneName = "Gully Kings",
        teamTwoName = "Street Tigers",
        oversPerInnings = 5,
        playersPerSide = 6,
        battingFirst = TeamSide.TEAM_TWO,
        teamOnePlayers = listOf("Sameer", "Ali", "Bilal", "", "Hamza", "Zain"),
        teamTwoPlayers = listOf("Rohan", "Kabir", "Dev", "Arjun", "", "Vikram")
    )

    private val firstInningsBalls: List<MatchEvent> = listOf(
        OpenersChosen(0, 1), BowlerChosen(0),
        Runs(4), Runs(1), MatchEvent.Wide, Runs(6), Runs(2), Runs(1), Runs(0),
        BowlerChosen(1),
        Runs(4), MatchEvent.Wicket(Dismissal.CAUGHT), MatchEvent.NewBatterChosen(2), Runs(1)
    )

    fun firstInnings(): ScorepadUiState = state(firstInningsBalls)

    fun bowlerDue(): ScorepadUiState = state(
        listOf(OpenersChosen(0, 1), BowlerChosen(0)) + List(6) { Runs(1) }
    )

    fun inningsBreak(): ScorepadUiState = state(firstInningsBalls + MatchEvent.EndInnings)

    fun chasing(): ScorepadUiState = state(
        firstInningsBalls + listOf(
            MatchEvent.EndInnings,
            MatchEvent.StartSecondInnings,
            OpenersChosen(0, 1),
            BowlerChosen(2),
            Runs(4),
            Runs(2),
            MatchEvent.Wicket(Dismissal.BOWLED),
            MatchEvent.NewBatterChosen(2),
            Runs(1),
            MatchEvent.NoBall
        )
    )

    private fun state(events: List<MatchEvent>): ScorepadUiState {
        val match = Match(id = MatchId("preview"), settings = settings, events = events)
        val scored = ScoredMatch(match, engine.replay(settings, events))
        return buildScorepadUiState(ScorepadSession.Active(scored))
    }
}
