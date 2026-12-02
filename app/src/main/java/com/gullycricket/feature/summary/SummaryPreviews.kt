package com.gullycricket.feature.summary

import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.totals
import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.ResultCalculator
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.BowlerChosen
import com.gullycricket.domain.scoring.MatchEvent.NewBatterChosen
import com.gullycricket.domain.scoring.MatchEvent.OpenersChosen
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchEvent.Wicket
import com.gullycricket.domain.scoring.ScoringEngine
import com.gullycricket.domain.summary.FinishDetailsCalculator
import com.gullycricket.domain.summary.MatchSummaryBuilder
import com.gullycricket.domain.summary.PlayerOfTheMatchPicker

/**
 * Real matches for the previews, scored by the real engine and summarised by the real rules,
 * so a preview always shows what the app would. One over a side keeps the event lists short.
 */
internal object SummaryPreviews {

    private val engine = ScoringEngine()
    private val builder = MatchSummaryBuilder(
        engine = engine,
        finishDetailsCalculator = FinishDetailsCalculator(engine),
        playerOfTheMatchPicker = PlayerOfTheMatchPicker()
    )

    private val settings = MatchSettings(
        teamOneName = "Gully Kings",
        teamTwoName = "Street Tigers",
        oversPerInnings = 1,
        playersPerSide = 6,
        battingFirst = TeamSide.TEAM_TWO,
        teamOnePlayers = listOf("Sameer", "Zubair", "Vicky", "Arjun", "", "Bilal"),
        teamTwoPlayers = listOf("Farhan", "Bunty", "Rahul", "Dinesh", "", "Kabir")
    )

    /** Street Tigers make 13/1 off their over. */
    private val firstInnings: List<MatchEvent> = listOf(
        OpenersChosen(0, 1),
        BowlerChosen(3),
        Runs(4),
        Runs(1),
        MatchEvent.Wide,
        Wicket(Dismissal.CAUGHT),
        NewBatterChosen(2),
        Runs(6),
        Runs(0),
        Runs(1),
        MatchEvent.StartSecondInnings
    )

    /** Gully Kings chase 14 and win with a six, two balls to spare. */
    fun chaseWon(): SummaryUiState = state(
        firstInnings + listOf(
            OpenersChosen(0, 1),
            BowlerChosen(0),
            Runs(6),
            Runs(2),
            Wicket(Dismissal.BOWLED),
            NewBatterChosen(3),
            Runs(6)
        )
    )

    /** Gully Kings fall short by 7 runs. */
    fun defended(): SummaryUiState = state(
        firstInnings + listOf(OpenersChosen(0, 1), BowlerChosen(1)) + List(6) { Runs(1) }
    )

    /** Gully Kings finish level on 13. */
    fun tied(): SummaryUiState = state(
        firstInnings + listOf(
            OpenersChosen(0, 1),
            BowlerChosen(1),
            Runs(6),
            Runs(4),
            Runs(1),
            Runs(2),
            Runs(0),
            Runs(0)
        )
    )

    fun saveFailed(): SummaryUiState = buildSummaryUiState(
        SummarySession.Failed(AppError.Storage),
        undoAllowed = false
    )

    private fun state(events: List<MatchEvent>): SummaryUiState {
        val match = Match(id = MatchId("preview"), settings = settings, events = events)
        val scorecard = engine.replay(settings, events)
        val result = ResultCalculator().resultOf(scorecard)
        val first = scorecard.firstInnings.totals()
        val second = scorecard.secondInnings?.totals()
        if (result == null || first == null || second == null) return SummaryUiState.Loading
        val completed = CompletedMatch(match, first, second, result, PREVIEW_TIME_MILLIS)
        return buildSummaryUiState(
            SummarySession.Loaded(summary = builder.build(completed), finishedAt = PREVIEW_TIME),
            undoAllowed = true
        )
    }

    private const val PREVIEW_TIME_MILLIS = 1_795_711_500_000L
    private val PREVIEW_TIME = UiText.Dynamic("Nov 26, 2026, 4:45 PM")
}
