package com.gullycricket.feature.history

import com.gullycricket.R
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.history.InningsTotals
import com.gullycricket.domain.history.MatchHistoryEntry
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.MatchResult
import com.gullycricket.domain.scoring.InningsEnd
import kotlinx.collections.immutable.persistentListOf

/**
 * Fake states for previews: the design's three matches (a chase won with a ball to spare, a total
 * defended and a tie), built by the real mapper so previews show what the app shows.
 */
internal object HistoryPreviews {

    private fun innings(side: TeamSide, runs: Int, wickets: Int, balls: Int, end: InningsEnd) =
        InningsTotals(
            battingSide = side,
            runs = runs,
            wickets = wickets,
            legalBalls = balls,
            wides = 2,
            noBalls = 1,
            byes = 0,
            end = end
        )

    private val chaseWon = MatchHistoryEntry(
        id = MatchId("preview-1"),
        teamOneName = "Gully Kings",
        teamTwoName = "Street Tigers",
        oversPerInnings = 5,
        playersPerSide = 6,
        firstInnings = innings(TeamSide.TEAM_TWO, 74, 5, 30, InningsEnd.OVERS_COMPLETE),
        secondInnings = innings(TeamSide.TEAM_ONE, 75, 4, 29, InningsEnd.TARGET_REACHED),
        result = MatchResult.WonByWickets(winner = TeamSide.TEAM_ONE, wickets = 1),
        finishedAtMillis = 3L
    )

    private val defended = MatchHistoryEntry(
        id = MatchId("preview-2"),
        teamOneName = "Street Tigers",
        teamTwoName = "Gully Kings",
        oversPerInnings = 5,
        playersPerSide = 6,
        firstInnings = innings(TeamSide.TEAM_ONE, 88, 3, 30, InningsEnd.OVERS_COMPLETE),
        secondInnings = innings(TeamSide.TEAM_TWO, 74, 5, 30, InningsEnd.OVERS_COMPLETE),
        result = MatchResult.WonByRuns(winner = TeamSide.TEAM_ONE, runs = 14),
        finishedAtMillis = 2L
    )

    private val tied = MatchHistoryEntry(
        id = MatchId("preview-3"),
        teamOneName = "Red Devils",
        teamTwoName = "Gully Kings",
        oversPerInnings = 4,
        playersPerSide = 5,
        firstInnings = innings(TeamSide.TEAM_ONE, 62, 4, 24, InningsEnd.OVERS_COMPLETE),
        secondInnings = innings(TeamSide.TEAM_TWO, 62, 3, 24, InningsEnd.OVERS_COMPLETE),
        result = MatchResult.Tied,
        finishedAtMillis = 1L
    )

    private val items = listOf(
        HistoryItem(chaseWon, matchCard(chaseWon, today("4:45 PM"))),
        HistoryItem(defended, matchCard(defended, yesterday("5:30 PM"))),
        HistoryItem(tied, matchCard(tied, UiText.Dynamic("Dec 10, 2025, 6:10 PM")))
    )

    fun matches(
        search: String = "",
        team: String? = null,
        screen: HistoryScreenState = HistoryScreenState()
    ): HistoryUiState = buildHistoryUiState(HistoryFeed.Loaded(items), search, team, screen)

    /** A search that matches no team. */
    fun nothingFound(): HistoryUiState = matches(search = "Rangers")

    fun clearDialog(): HistoryUiState =
        matches(screen = HistoryScreenState(dialog = HistoryDialog.ConfirmClear))

    /** One card, for the card's own preview. */
    fun card(): MatchCardUi = items.first().card.copy(isLatest = true)

    fun tiedCard(): MatchCardUi = items.last().card

    private fun today(time: String) =
        UiText.StringResource(R.string.history_today_at, persistentListOf(time))

    private fun yesterday(time: String) =
        UiText.StringResource(R.string.history_yesterday_at, persistentListOf(time))
}
