package com.gullycricket.feature.history

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.gullycricket.R
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.history.HistoryTeam
import com.gullycricket.domain.history.InningsTotals
import com.gullycricket.domain.history.MatchHistoryEntry
import com.gullycricket.domain.history.MatchHistoryFilter
import com.gullycricket.domain.history.MatchStory
import com.gullycricket.domain.history.story
import com.gullycricket.domain.history.teamsIn
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.MatchResult
import com.gullycricket.domain.result.winningSide
import com.gullycricket.domain.scoring.RunRate
import com.gullycricket.domain.setup.TeamNameRules
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/**
 * Turns the ViewModel's state into what Match History draws. Pure, so it is unit tested. [search]
 * and [team] are what the user typed and picked.
 */
internal fun buildHistoryUiState(
    feed: HistoryFeed,
    search: String,
    team: String?,
    screen: HistoryScreenState
): HistoryUiState = when (feed) {
    HistoryFeed.Loading -> HistoryUiState.Loading

    HistoryFeed.Failed -> HistoryUiState.Error

    is HistoryFeed.Loaded -> {
        val shown = feed.matches.filter { it.entry.id !in screen.deleting }
        if (shown.isEmpty()) {
            HistoryUiState.Empty(undo = screen.pendingUndo?.value)
        } else {
            matches(shown, search, team, screen)
        }
    }
}

private fun matches(
    items: List<HistoryItem>,
    search: String,
    team: String?,
    screen: HistoryScreenState
): HistoryUiState.Matches {
    val teams = teamsIn(items.map { it.entry })
    // A picked team whose matches have all been deleted no longer filters anything.
    val picked = team?.let { name -> teams.firstOrNull { TeamNameRules.sameTeam(it.name, name) } }
    val filter = MatchHistoryFilter(text = search, team = picked?.name)
    val latest = items.first().entry.id
    return HistoryUiState.Matches(
        search = search,
        filters = filters(items.size, teams, picked),
        cards = items
            .filter { filter.keeps(it.entry) }
            .map { item ->
                if (item.entry.id == latest) item.card.copy(isLatest = true) else item.card
            }
            .toImmutableList(),
        isMenuOpen = screen.isMenuOpen,
        dialog = when (screen.dialog) {
            HistoryDialog.ConfirmClear -> HistoryDialogUi.ConfirmClear(matches = items.size)
            null -> null
        },
        undo = screen.pendingUndo?.value
    )
}

/** "All matches (N)" first, then one pill per team, the busiest first. */
private fun filters(
    total: Int,
    teams: List<HistoryTeam>,
    picked: HistoryTeam?
): ImmutableList<TeamFilterUi> {
    val all = TeamFilterUi(
        key = ALL_MATCHES_KEY,
        team = null,
        label = UiText.StringResource(R.string.history_filter_all, persistentListOf(total)),
        spoken = count(R.plurals.history_filter_all_spoken, total),
        isSelected = picked == null
    )
    val perTeam = teams.map { team ->
        TeamFilterUi(
            key = TEAM_KEY_PREFIX + TeamNameRules.normalize(team.name).lowercase(),
            team = team.name,
            label = UiText.Dynamic(team.name),
            spoken = UiText.PluralResource(
                R.plurals.history_filter_team_spoken,
                team.matches,
                persistentListOf(team.name, team.matches)
            ),
            isSelected = team == picked
        )
    }
    return (listOf(all) + perTeam).toImmutableList()
}

/**
 * HIS-02: the card for one saved match. [finishedAt] is already worded for the phone ("Today,
 * 4:45 PM"); the rest comes from the match. The innings are in batting order, as on the Summary.
 */
internal fun matchCard(entry: MatchHistoryEntry, finishedAt: UiText): MatchCardUi {
    val result = result(entry)
    val story = story(entry)
    val first = InningsText(entry, FIRST)
    val second = InningsText(entry, SECOND)
    return MatchCardUi(
        id = entry.id.value,
        finishedAt = finishedAt,
        isLatest = false,
        format = UiText.StringResource(
            R.string.history_format,
            persistentListOf(
                entry.oversPerInnings,
                count(R.plurals.summary_players, entry.playersPerSide)
            )
        ),
        result = result,
        winner = entry.result.winningSide,
        story = story,
        innings = persistentListOf(first.line, second.line),
        spoken = UiText.StringResource(
            R.string.history_card_spoken,
            persistentListOf(
                finishedAt,
                result,
                story,
                first.spoken,
                second.spoken,
                UiText.StringResource(
                    R.string.summary_format_spoken,
                    persistentListOf(
                        count(R.plurals.summary_overs, entry.oversPerInnings),
                        count(R.plurals.summary_players, entry.playersPerSide)
                    )
                )
            )
        )
    )
}

/** The same words as the Summary's headline (SUM-02): one result reads the same everywhere. */
private fun result(entry: MatchHistoryEntry): UiText = when (val result = entry.result) {
    is MatchResult.WonByWickets -> UiText.PluralResource(
        R.plurals.summary_won_by_wickets,
        result.wickets,
        persistentListOf(team(entry, result.winner), result.wickets)
    )

    is MatchResult.WonByRuns -> UiText.PluralResource(
        R.plurals.summary_won_by_runs,
        result.runs,
        persistentListOf(team(entry, result.winner), result.runs)
    )

    MatchResult.Tied -> UiText.StringResource(R.string.summary_tied)
}

/** The design's story line, in the Summary's words for the same moments. */
private fun story(entry: MatchHistoryEntry): UiText = when (val story = entry.story()) {
    MatchStory.WonOffLastBall -> UiText.StringResource(R.string.summary_won_last_ball)

    is MatchStory.WonWithBallsToSpare -> count(R.plurals.summary_balls_to_spare, story.balls)

    is MatchStory.Defended -> UiText.StringResource(
        R.string.summary_defended,
        persistentListOf(team(entry, story.winner), story.runs)
    )

    is MatchStory.ScoresLevel ->
        UiText.StringResource(R.string.summary_scores_level, persistentListOf(story.runs))

    MatchStory.EndedEarly -> UiText.StringResource(R.string.summary_ended_early)
}

/** One innings, drawn on the card and read out by TalkBack. */
private class InningsText(entry: MatchHistoryEntry, number: Int) {
    private val totals: InningsTotals =
        if (number == FIRST) entry.firstInnings else entry.secondInnings
    private val side = totals.battingSide
    private val team = team(entry, side)
    private val order = UiText.StringResource(
        if (number == FIRST) R.string.history_batted_first else R.string.history_batted_second
    )

    val line = InningsLineUi(
        number = number,
        side = side,
        team = team,
        initials = TeamNameRules.initials(entry.teamName(side))
            .takeIf { it.isNotEmpty() }
            ?.let { UiText.Dynamic(it) }
            ?: UiText.StringResource(side.shortLabel),
        role = UiText.StringResource(
            R.string.history_role_rate,
            persistentListOf(order, runRate(totals.runs, totals.legalBalls))
        ),
        score = UiText.StringResource(
            R.string.history_score,
            persistentListOf(totals.runs, totals.wickets)
        ),
        overs = UiText.StringResource(R.string.history_overs, overs(totals.legalBalls)),
        outcome = when (entry.result.winningSide) {
            null -> InningsOutcome.TIED
            side -> InningsOutcome.WON
            else -> InningsOutcome.LOST
        }
    )

    val spoken = UiText.StringResource(
        R.string.history_innings_spoken,
        persistentListOf(
            team,
            order,
            count(R.plurals.summary_runs, totals.runs),
            count(R.plurals.summary_wickets, totals.wickets),
            UiText.StringResource(R.string.history_overs_value, overs(totals.legalBalls))
        )
    )
}

/** Overs as scorecards write them: 29 balls is 4 overs and 5 balls, "4.5". */
private fun overs(legalBalls: Int): ImmutableList<Any> = persistentListOf(
    legalBalls / CricketConstants.BALLS_PER_OVER,
    legalBalls % CricketConstants.BALLS_PER_OVER
)

/** Runs per over with two decimals: "15.52". */
private fun runRate(runs: Int, legalBalls: Int): UiText {
    val hundredths = RunRate.hundredths(runs, legalBalls)
    return UiText.StringResource(
        R.string.history_rate_value,
        persistentListOf(hundredths / HUNDREDTHS, hundredths % HUNDREDTHS)
    )
}

private fun team(entry: MatchHistoryEntry, side: TeamSide): UiText =
    UiText.Dynamic(entry.teamName(side))

private fun count(@PluralsRes id: Int, quantity: Int): UiText =
    UiText.PluralResource(id, quantity, persistentListOf(quantity))

/** "T1" or "T2", for a team whose name gives no initials. */
@get:StringRes
private val TeamSide.shortLabel: Int
    get() = when (this) {
        TeamSide.TEAM_ONE -> R.string.setup_team_one_short
        TeamSide.TEAM_TWO -> R.string.setup_team_two_short
    }

/** Keys for the team filters; a team's key can never be the "all" key. */
internal const val ALL_MATCHES_KEY = "all"
private const val TEAM_KEY_PREFIX = "team:"
private const val FIRST = 1
private const val SECOND = 2
private const val HUNDREDTHS = 100
