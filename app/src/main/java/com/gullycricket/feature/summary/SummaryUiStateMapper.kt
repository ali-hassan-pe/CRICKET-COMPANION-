package com.gullycricket.feature.summary

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.gullycricket.R
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.history.InningsTotals
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.result.MatchResult
import com.gullycricket.domain.result.winningSide
import com.gullycricket.domain.scoring.BatterScore
import com.gullycricket.domain.scoring.BowlerFigures
import com.gullycricket.domain.scoring.Chase
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.InningsEnd
import com.gullycricket.domain.scoring.InningsState
import com.gullycricket.domain.scoring.RunRate
import com.gullycricket.domain.scoring.StrikeRate
import com.gullycricket.domain.summary.MatchSummary
import com.gullycricket.domain.summary.PlayerOfTheMatch
import com.gullycricket.domain.summary.WinningHit
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/**
 * Turns the ViewModel's state into what the Summary draws. Pure, so it is unit tested.
 * [undoAllowed] is false while a different match is being played.
 */
internal fun buildSummaryUiState(session: SummarySession, undoAllowed: Boolean): SummaryUiState =
    when (session) {
        SummarySession.Loading -> SummaryUiState.Loading
        is SummarySession.Failed -> session.error.toErrorState()
        is SummarySession.Loaded -> session.toReady(undoAllowed)
    }

/** SUM-10: a failed save can be tried again; a match that isn't there can't. */
private fun AppError.toErrorState(): SummaryUiState.Error = when (this) {
    AppError.Storage -> SummaryUiState.Error(
        message = UiText.StringResource(R.string.summary_error_not_saved),
        canRetry = true
    )

    AppError.NotFound, AppError.InvalidInput -> SummaryUiState.Error(
        message = UiText.StringResource(R.string.summary_error_not_found),
        canRetry = false
    )
}

private fun SummarySession.Loaded.toReady(undoAllowed: Boolean): SummaryUiState.Ready {
    val settings = summary.completed.settings
    return SummaryUiState.Ready(
        result = result(summary),
        format = format(settings, finishedAt),
        innings = persistentListOf(innings(summary, FIRST), innings(summary, SECOND)),
        playerOfTheMatch = summary.playerOfTheMatch?.let { playerOfTheMatch(settings, it) },
        canUndo = undoAllowed,
        isUndoing = isUndoing,
        dialog = when (dialog) {
            SummaryDialog.ConfirmUndo -> SummaryDialogUi.ConfirmUndo
            null -> null
        }
    )
}

// SUM-02: the result and how the match ended

private fun result(summary: MatchSummary): ResultUi {
    val completed = summary.completed
    val settings = completed.settings
    val headline = when (val result = completed.result) {
        is MatchResult.WonByWickets -> UiText.PluralResource(
            R.plurals.summary_won_by_wickets,
            result.wickets,
            persistentListOf(team(settings, result.winner), result.wickets)
        )

        is MatchResult.WonByRuns -> UiText.PluralResource(
            R.plurals.summary_won_by_runs,
            result.runs,
            persistentListOf(team(settings, result.winner), result.runs)
        )

        MatchResult.Tied -> UiText.StringResource(R.string.summary_tied)
    }
    return ResultUi(
        headline = headline,
        winner = completed.result.winningSide,
        finish = finishLine(summary),
        lastBall = summary.finish.beforeLastBall?.let(::lastBallLine)
    )
}

/** "With 5 balls to spare", "Gully Kings defended 74", "Scores level on 74"... */
private fun finishLine(summary: MatchSummary): UiText? {
    val completed = summary.completed
    val endedEarly = completed.secondInnings.end == InningsEnd.ENDED_BY_UMPIRE
    val firstInningsRuns = completed.firstInnings.runs
    return when (val result = completed.result) {
        is MatchResult.WonByWickets -> summary.finish.ballsToSpare?.let { spare ->
            if (spare == 0) {
                UiText.StringResource(R.string.summary_won_last_ball)
            } else {
                count(R.plurals.summary_balls_to_spare, spare)
            }
        }

        is MatchResult.WonByRuns -> if (endedEarly) {
            UiText.StringResource(R.string.summary_ended_early)
        } else {
            UiText.StringResource(
                R.string.summary_defended,
                persistentListOf(team(completed.settings, result.winner), firstInningsRuns)
            )
        }

        MatchResult.Tied -> if (endedEarly) {
            UiText.StringResource(R.string.summary_ended_early)
        } else {
            UiText.StringResource(R.string.summary_scores_level, persistentListOf(firstInningsRuns))
        }
    }
}

/** "Needed 3 runs off the last 2 balls". */
private fun lastBallLine(chase: Chase): UiText = UiText.StringResource(
    R.string.summary_needed,
    persistentListOf(
        count(R.plurals.summary_runs, chase.runsNeeded),
        count(R.plurals.summary_last_balls, chase.ballsLeft)
    )
)

// SUM-03

private fun format(settings: MatchSettings, finishedAt: String): FormatUi {
    val overs = settings.oversPerInnings
    val players = settings.playersPerSide
    return FormatUi(
        overs = UiText.StringResource(R.string.summary_format_overs, persistentListOf(overs)),
        players = UiText.PluralResource(
            R.plurals.summary_format_players,
            players,
            persistentListOf(players, CricketConstants.wicketsToAllOut(players))
        ),
        spoken = UiText.StringResource(
            R.string.summary_format_spoken,
            persistentListOf(
                count(R.plurals.summary_overs, overs),
                count(R.plurals.summary_players, players)
            )
        ),
        finishedAt = UiText.Dynamic(finishedAt)
    )
}

// SUM-04 and SUM-05: the two innings

private fun innings(summary: MatchSummary, number: Int): InningsUi {
    val completed = summary.completed
    val settings = completed.settings
    val first = number == FIRST
    val totals = if (first) completed.firstInnings else completed.secondInnings
    val scorecard = if (first) summary.scorecard.firstInnings else summary.scorecard.secondInnings
    val winner = completed.result.winningSide
    val isWinner = winner == totals.battingSide
    val isRunnerUp = winner != null && !isWinner
    val label = UiText.StringResource(
        if (first) R.string.summary_innings_first else R.string.summary_innings_second
    )
    val team = team(settings, totals.battingSide)
    val fullInnings = CricketConstants.ballsInInnings(settings.oversPerInnings)
    val target = completed.firstInnings.runs + 1
    val spoken = UiText.StringResource(
        R.string.summary_innings_spoken,
        persistentListOf(
            label,
            team,
            count(R.plurals.summary_runs, totals.runs),
            count(R.plurals.summary_wickets, totals.wickets),
            overs(totals.legalBalls)
        )
    )
    val status = when {
        isWinner -> R.string.summary_winner
        isRunnerUp -> R.string.summary_runner_up
        else -> null
    }
    val winningHit = summary.finish.winningHit.takeIf { !first }
    return InningsUi(
        number = number,
        label = label,
        side = totals.battingSide,
        team = team,
        isWinner = isWinner,
        isRunnerUp = isRunnerUp,
        role = UiText.StringResource(
            if (first) R.string.summary_batted_first else R.string.summary_chased
        ),
        detail = if (first) {
            UiText.StringResource(R.string.summary_set_target, persistentListOf(target))
        } else {
            UiText.StringResource(
                R.string.summary_chase_detail,
                persistentListOf(target, rate(target, fullInnings))
            )
        },
        runs = totals.runs,
        wickets = totals.wickets,
        overs = UiText.StringResource(
            R.string.summary_overs_of,
            persistentListOf(overs(totals.legalBalls), overs(fullInnings))
        ),
        runRate = UiText.StringResource(
            R.string.summary_run_rate,
            persistentListOf(rate(totals.runs, totals.legalBalls))
        ),
        extras = UiText.StringResource(R.string.summary_extras, persistentListOf(totals.extras)),
        extrasDetail = extrasDetail(totals),
        extrasSpoken = UiText.StringResource(
            R.string.summary_extras_spoken,
            persistentListOf(
                count(R.plurals.summary_extras_count, totals.extras),
                count(R.plurals.summary_wides, totals.wides),
                count(R.plurals.summary_no_balls, totals.noBalls),
                count(R.plurals.summary_byes, totals.byes),
                UiText.StringResource(totals.end.label)
            )
        ),
        end = UiText.StringResource(totals.end.label),
        spoken = status?.let {
            UiText.StringResource(
                R.string.summary_innings_spoken_status,
                persistentListOf(spoken, UiText.StringResource(it))
            )
        } ?: spoken,
        batters = scorecard?.let { innings ->
            innings.batters.map { batterRow(settings, innings, it, winningHit) }
        }.orEmpty().toImmutableList(),
        bowlers = scorecard?.let { innings ->
            innings.bowlers
                // A bowler picked for an over that never started bowled nothing.
                .filter { it.legalBalls > 0 || it.runs > 0 }
                .map { bowlerRow(settings, innings, it) }
        }.orEmpty().toImmutableList()
    )
}

private fun extrasDetail(totals: InningsTotals): UiText = UiText.StringResource(
    R.string.summary_extras_detail,
    persistentListOf(totals.wides, totals.noBalls, totals.byes)
)

private fun batterRow(
    settings: MatchSettings,
    innings: InningsState,
    score: BatterScore,
    winningHit: WinningHit?
): BatterRowUi {
    val name = playerName(settings, innings.battingSide, score.player)
    val howOut = howOut(settings, innings.bowlingSide, score)
    val strikeRate = strikeRate(score.runs, score.balls)
    val hit = winningHit?.takeIf { it.batter == score.player }?.let { hitLabel(it.runs) }
    val spoken = UiText.StringResource(
        R.string.summary_batter_spoken,
        persistentListOf(
            name,
            howOut,
            count(R.plurals.summary_runs, score.runs),
            count(R.plurals.summary_balls, score.balls),
            count(R.plurals.summary_fours, score.fours),
            count(R.plurals.summary_sixes, score.sixes),
            strikeRate
        )
    )
    return BatterRowUi(
        player = score.player,
        name = name,
        howOut = howOut,
        runs = score.runs,
        balls = UiText.StringResource(R.string.summary_balls_faced, persistentListOf(score.balls)),
        boundaries = UiText.StringResource(
            R.string.summary_boundaries,
            persistentListOf(score.fours, score.sixes)
        ),
        strikeRate = strikeRate,
        winningHit = hit,
        spoken = hit?.let {
            UiText.StringResource(
                R.string.summary_batter_spoken_winning,
                persistentListOf(spoken, it)
            )
        } ?: spoken
    )
}

/** "caught b Farhan", "run out" or "not out". The bowler's name is the bowling side's. */
private fun howOut(settings: MatchSettings, bowlingSide: TeamSide, score: BatterScore): UiText {
    val dismissal = score.dismissal ?: return UiText.StringResource(R.string.summary_not_out)
    val byBowler = when (dismissal) {
        Dismissal.BOWLED -> R.string.summary_out_bowled
        Dismissal.CAUGHT -> R.string.summary_out_caught
        Dismissal.LBW -> R.string.summary_out_lbw
        Dismissal.STUMPED -> R.string.summary_out_stumped
        Dismissal.HIT_WICKET -> R.string.summary_out_hit_wicket
        Dismissal.RUN_OUT -> return UiText.StringResource(R.string.summary_out_run_out)
    }
    val bowler = score.dismissedBy ?: return UiText.StringResource(R.string.summary_out_unknown)
    return UiText.StringResource(
        byBowler,
        persistentListOf(playerName(settings, bowlingSide, bowler))
    )
}

private fun hitLabel(runs: Int): UiText = UiText.StringResource(
    when (runs) {
        CricketConstants.FOUR -> R.string.summary_winning_four
        CricketConstants.SIX -> R.string.summary_winning_six
        else -> R.string.summary_winning_runs
    }
)

private fun bowlerRow(
    settings: MatchSettings,
    innings: InningsState,
    figures: BowlerFigures
): BowlerRowUi {
    val name = playerName(settings, innings.bowlingSide, figures.player)
    val overs = overs(figures.legalBalls)
    val economy = if (figures.legalBalls == 0) noRate() else rate(figures.runs, figures.legalBalls)
    return BowlerRowUi(
        player = figures.player,
        name = name,
        overs = overs,
        maidens = figures.maidens,
        runs = figures.runs,
        wickets = figures.wickets,
        economy = economy,
        figures = UiText.StringResource(
            R.string.summary_bowler_figures,
            persistentListOf(overs, figures.maidens, figures.runs, figures.wickets)
        ),
        spoken = UiText.StringResource(
            R.string.summary_bowler_spoken,
            persistentListOf(
                name,
                overs,
                count(R.plurals.summary_maidens, figures.maidens),
                count(R.plurals.summary_runs, figures.runs),
                count(R.plurals.summary_wickets, figures.wickets),
                economy
            )
        )
    )
}

// Player of the match

private fun playerOfTheMatch(settings: MatchSettings, pick: PlayerOfTheMatch): PlayerOfTheMatchUi {
    val name = playerName(settings, pick.side, pick.player)
    val team = team(settings, pick.side)
    val batting = pick.batting?.takeIf { it.runs > 0 || it.balls > 0 }
    val bowling = pick.bowling?.takeIf { it.legalBalls > 0 || it.runs > 0 }
    val shown = listOfNotNull(batting?.let(::battingShort), bowling?.let(::bowlingShort))
    val spokenParts = listOfNotNull(batting?.let(::battingSpoken), bowling?.let(::bowlingSpoken))
    return PlayerOfTheMatchUi(
        side = pick.side,
        name = UiText.StringResource(R.string.summary_player_team, persistentListOf(name, team)),
        performance = join(shown, R.string.summary_potm_both),
        points = pick.points,
        spoken = UiText.StringResource(
            R.string.summary_potm_spoken,
            persistentListOf(
                name,
                team,
                join(spokenParts, R.string.summary_spoken_join),
                count(R.plurals.summary_points_spoken, pick.points)
            )
        )
    )
}

/** "24* (8)". */
private fun battingShort(score: BatterScore): UiText = UiText.StringResource(
    R.string.summary_potm_batting,
    persistentListOf(score.runs, notOutMark(score), score.balls)
)

/** "2/18 (2.0 ov)". */
private fun bowlingShort(figures: BowlerFigures): UiText = UiText.StringResource(
    R.string.summary_potm_bowling,
    persistentListOf(figures.wickets, figures.runs, overs(figures.legalBalls))
)

private fun battingSpoken(score: BatterScore): UiText = UiText.StringResource(
    if (score.dismissal == null) {
        R.string.summary_potm_batting_spoken_not_out
    } else {
        R.string.summary_potm_batting_spoken
    },
    persistentListOf(
        count(R.plurals.summary_runs, score.runs),
        count(R.plurals.summary_balls, score.balls)
    )
)

private fun bowlingSpoken(figures: BowlerFigures): UiText = UiText.StringResource(
    R.string.summary_potm_bowling_spoken,
    persistentListOf(
        count(R.plurals.summary_wickets, figures.wickets),
        count(R.plurals.summary_runs, figures.runs),
        overs(figures.legalBalls)
    )
)

private fun notOutMark(score: BatterScore): UiText = if (score.dismissal == null) {
    UiText.StringResource(R.string.summary_not_out_mark)
} else {
    UiText.Dynamic("")
}

/** Two parts joined with [joiner] ("%1$s · %2$s"), or the only part. */
private fun join(parts: List<UiText>, @StringRes joiner: Int): UiText = parts
    .reduceOrNull { joined, next -> UiText.StringResource(joiner, persistentListOf(joined, next)) }
    ?: UiText.Dynamic("")

// Formatting

/** Overs as scorecards write them: 26 balls is "4.2". */
internal fun overs(legalBalls: Int): UiText = UiText.StringResource(
    R.string.summary_overs_value,
    persistentListOf(
        legalBalls / CricketConstants.BALLS_PER_OVER,
        legalBalls % CricketConstants.BALLS_PER_OVER
    )
)

/** Runs per over with two decimals: "15.51". */
private fun rate(runs: Int, legalBalls: Int): UiText {
    val hundredths = RunRate.hundredths(runs, legalBalls)
    return UiText.StringResource(
        R.string.summary_two_decimals,
        persistentListOf(hundredths / HUNDREDTHS, hundredths % HUNDREDTHS)
    )
}

/** "254.5", or "–" before the first ball faced. */
private fun strikeRate(runs: Int, balls: Int): UiText =
    StrikeRate.tenths(runs, balls)?.let { tenths ->
        UiText.StringResource(
            R.string.summary_one_decimal,
            persistentListOf(tenths / TENTHS, tenths % TENTHS)
        )
    } ?: noRate()

private fun noRate(): UiText = UiText.StringResource(R.string.summary_no_rate)

private fun count(@PluralsRes id: Int, quantity: Int): UiText =
    UiText.PluralResource(id, quantity, persistentListOf(quantity))

private fun team(settings: MatchSettings, side: TeamSide): UiText =
    UiText.Dynamic(settings.teamName(side))

/** The typed name, or "Player 3" for a place left blank on the setup screen. */
private fun playerName(settings: MatchSettings, side: TeamSide, player: Int): UiText =
    settings.playerName(side, player)?.let { UiText.Dynamic(it) }
        ?: UiText.StringResource(R.string.summary_player_default, persistentListOf(player + 1))

@get:StringRes
private val InningsEnd.label: Int
    get() = when (this) {
        InningsEnd.OVERS_COMPLETE -> R.string.summary_end_overs
        InningsEnd.ALL_OUT -> R.string.summary_end_all_out
        InningsEnd.TARGET_REACHED -> R.string.summary_end_target
        InningsEnd.ENDED_BY_UMPIRE -> R.string.summary_end_umpire
    }

private const val FIRST = 1
private const val SECOND = 2
private const val HUNDREDTHS = 100
private const val TENTHS = 10
