package com.gullycricket.feature.scorepad

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.gullycricket.R
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.match.MatchSettings
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.BallInOver
import com.gullycricket.domain.scoring.BatterScore
import com.gullycricket.domain.scoring.BowlerFigures
import com.gullycricket.domain.scoring.Chase
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.InningsState
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchPhase
import com.gullycricket.domain.scoring.MatchState
import com.gullycricket.domain.scoring.PendingChoice
import com.gullycricket.domain.scoring.RunRate
import com.gullycricket.domain.scoring.teamRuns
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/** Turns the ViewModel's state into what the scorepad draws. Pure, so it is unit tested. */
internal fun buildScorepadUiState(session: ScorepadSession): ScorepadUiState = when (session) {
    ScorepadSession.Loading -> ScorepadUiState.Loading
    is ScorepadSession.Failed -> ScorepadUiState.Error(session.error.toLoadMessage())
    is ScorepadSession.Active -> session.toReady()
}

private fun AppError.toLoadMessage(): UiText = when (this) {
    AppError.NotFound, AppError.InvalidInput ->
        UiText.StringResource(R.string.scorepad_error_not_found)

    AppError.Storage -> UiText.StringResource(R.string.scorepad_error_storage)
}

private fun ScorepadSession.Active.toReady(): ScorepadUiState.Ready {
    val state = scored.state
    val innings = state.currentInnings
    return ScorepadUiState.Ready(
        header = header(state),
        scoreboard = scoreboard(state),
        thisOver = thisOver(state),
        status = status(state, undoneBall),
        deck = deck(this),
        canUndo = state.canUndo,
        menu = MenuUi(
            isOpen = menuOpen,
            canSwapStrike = state.isInningsInProgress &&
                innings.striker != null &&
                innings.nonStriker != null,
            canEndInnings = state.isInningsInProgress
        ),
        dialog = dialog?.toUi(state)
    )
}

// SCO-01 and SCO-02

private fun header(state: MatchState): InningsHeaderUi {
    val innings = state.currentInnings
    val chasing = state.secondInnings != null
    val tag = when (state.phase) {
        MatchPhase.FIRST_INNINGS -> R.string.scorepad_tag_batting
        MatchPhase.SECOND_INNINGS -> R.string.scorepad_tag_chasing
        MatchPhase.INNINGS_BREAK -> R.string.scorepad_tag_break
        MatchPhase.FINISHED -> R.string.scorepad_tag_finished
    }
    return InningsHeaderUi(
        battingSide = innings.battingSide,
        battingTeam = teamName(state.settings, innings.battingSide),
        tag = UiText.StringResource(tag),
        target = state.target?.takeIf { chasing }?.let { target ->
            UiText.StringResource(R.string.scorepad_target_short, persistentListOf(target))
        },
        otherInnings = if (chasing) inningsLine(state.settings, state.firstInnings) else null
    )
}

private fun scoreboard(state: MatchState): ScoreboardUi {
    val innings = state.currentInnings
    val chase = state.chase?.takeIf { state.phase == MatchPhase.SECOND_INNINGS }
    val fullInnings = CricketConstants.ballsInInnings(state.settings.oversPerInnings)
    return ScoreboardUi(
        runs = innings.runs,
        wickets = innings.wickets,
        overs = overs(innings.legalBalls),
        maxOvers = UiText.StringResource(
            R.string.scorepad_max_overs,
            persistentListOf(overs(fullInnings))
        ),
        spoken = UiText.StringResource(
            R.string.scorepad_score_spoken,
            persistentListOf(
                runsText(innings.runs),
                wicketsText(innings.wickets),
                overs(innings.legalBalls)
            )
        ),
        chase = chase?.let {
            ChaseUi(
                equation = UiText.StringResource(
                    R.string.scorepad_need_short,
                    persistentListOf(it.runsNeeded, it.ballsLeft)
                ),
                spoken = need(it),
                requiredChip = UiText.StringResource(
                    R.string.scorepad_required_chip,
                    persistentListOf(requiredRate(it))
                )
            )
        },
        runRate = rate(innings.runs, innings.legalBalls),
        requiredRate = chase?.let(::requiredRate),
        extras = innings.extras,
        extrasDetail = UiText.StringResource(
            R.string.scorepad_extras_detail,
            persistentListOf(innings.wides, innings.noBalls, innings.byes)
        ),
        extrasSpoken = UiText.StringResource(
            R.string.scorepad_extras_spoken,
            persistentListOf(
                count(R.plurals.scorepad_extras_count, innings.extras),
                count(R.plurals.scorepad_wides, innings.wides),
                count(R.plurals.scorepad_no_balls, innings.noBalls),
                count(R.plurals.scorepad_ball_byes, innings.byes)
            )
        ),
        atCrease = atCrease(state)
    )
}

private fun atCrease(state: MatchState): AtCreaseUi? {
    val innings = state.currentInnings
    if (!state.isInningsInProgress || innings.batters.isEmpty()) return null
    val settings = state.settings
    return AtCreaseUi(
        striker = innings.batter(innings.striker)?.let {
            batter(settings, innings.battingSide, it)
        },
        nonStriker = innings.batter(innings.nonStriker)?.let {
            batter(settings, innings.battingSide, it)
        },
        bowler = innings.figures(innings.bowler)?.let { bowler(settings, innings.bowlingSide, it) }
    )
}

private fun batter(settings: MatchSettings, side: TeamSide, score: BatterScore): BatterUi =
    BatterUi(
        name = playerName(settings, side, score.player),
        score = UiText.StringResource(
            R.string.scorepad_batter_score,
            persistentListOf(score.runs, score.balls)
        ),
        boundaries = if (score.fours + score.sixes > 0) {
            UiText.StringResource(
                R.string.scorepad_batter_boundaries,
                persistentListOf(score.fours, score.sixes)
            )
        } else {
            null
        }
    )

private fun bowler(settings: MatchSettings, side: TeamSide, figures: BowlerFigures): BowlerUi =
    BowlerUi(name = playerName(settings, side, figures.player), figures = figuresText(figures))

private fun figuresText(figures: BowlerFigures): UiText = UiText.StringResource(
    R.string.scorepad_bowler_figures,
    persistentListOf(overs(figures.legalBalls), figures.maidens, figures.runs, figures.wickets)
)

// SCO-04

private fun thisOver(state: MatchState): ThisOverUi? {
    if (!state.isInningsInProgress) return null
    val innings = state.currentInnings
    val balls = innings.thisOver
    val bowled = balls.mapIndexed { index, ball -> ballChip(index, ball) }
    val upcoming = (innings.ballsIntoOver + 1..CricketConstants.BALLS_PER_OVER).map { ball ->
        val label = ballLabel(innings.completedOvers, ball)
        BallChipUi(
            key = "upcoming_${innings.completedOvers}_$ball",
            text = UiText.StringResource(R.string.scorepad_chip_upcoming),
            label = label,
            kind = BallKind.UPCOMING,
            spoken = UiText.StringResource(
                R.string.scorepad_ball_spoken,
                persistentListOf(label, UiText.StringResource(R.string.scorepad_ball_upcoming))
            )
        )
    }
    val runs = balls.sumOf { it.delivery.teamRuns }
    val wickets = balls.count { it.delivery is MatchEvent.Wicket }
    return ThisOverUi(
        title = UiText.StringResource(
            R.string.scorepad_this_over,
            persistentListOf(ordinal(innings.completedOvers + 1))
        ),
        summary = UiText.StringResource(
            R.string.scorepad_over_summary,
            persistentListOf(
                runsText(runs),
                UiText.PluralResource(
                    R.plurals.scorepad_wickets_short,
                    wickets,
                    persistentListOf(wickets)
                )
            )
        ),
        balls = (bowled + upcoming).toImmutableList()
    )
}

private fun ballChip(index: Int, ball: BallInOver): BallChipUi {
    val label = ballLabel(ball.over, ball.ball)
    val (text, kind) = when (val delivery = ball.delivery) {
        is MatchEvent.Runs -> when (delivery.runs) {
            0 -> UiText.StringResource(R.string.scorepad_chip_dot) to BallKind.DOT
            CricketConstants.FOUR -> UiText.Dynamic(delivery.runs.toString()) to BallKind.FOUR
            CricketConstants.SIX -> UiText.Dynamic(delivery.runs.toString()) to BallKind.SIX
            else -> UiText.Dynamic(delivery.runs.toString()) to BallKind.RUNS
        }

        is MatchEvent.Byes -> UiText.StringResource(
            R.string.scorepad_chip_byes,
            persistentListOf(delivery.runs)
        ) to BallKind.EXTRA

        MatchEvent.Wide -> UiText.StringResource(R.string.scorepad_chip_wide) to BallKind.EXTRA

        MatchEvent.NoBall -> UiText.StringResource(R.string.scorepad_chip_no_ball) to BallKind.EXTRA

        is MatchEvent.Wicket -> UiText.StringResource(R.string.scorepad_chip_wicket) to
            BallKind.WICKET
    }
    return BallChipUi(
        key = "ball_${ball.over}_$index",
        text = text,
        label = label,
        kind = kind,
        spoken = UiText.StringResource(
            R.string.scorepad_ball_spoken,
            persistentListOf(label, outcome(ball.delivery))
        )
    )
}

/** What a ball was, in words: "2 runs", "dot ball", "wide, 1 run", "wicket, Caught". */
private fun outcome(delivery: MatchEvent.Delivery): UiText = when (delivery) {
    is MatchEvent.Runs -> if (delivery.runs == 0) {
        UiText.StringResource(R.string.scorepad_ball_dot)
    } else {
        runsText(delivery.runs)
    }

    is MatchEvent.Byes -> UiText.PluralResource(
        R.plurals.scorepad_ball_byes,
        delivery.runs,
        persistentListOf(delivery.runs)
    )

    MatchEvent.Wide -> UiText.StringResource(R.string.scorepad_ball_wide)

    MatchEvent.NoBall -> UiText.StringResource(R.string.scorepad_ball_no_ball)

    is MatchEvent.Wicket -> UiText.StringResource(
        R.string.scorepad_ball_wicket,
        persistentListOf(UiText.StringResource(delivery.dismissal.label))
    )
}

/** SCO-05: what the strip above the score says. */
private fun status(state: MatchState, undoneBall: BallInOver?): UiText? {
    if (undoneBall != null) {
        return UiText.StringResource(
            R.string.scorepad_status_undone,
            persistentListOf(ballLabel(undoneBall.over, undoneBall.ball))
        )
    }
    val last = state.currentInnings.lastBall ?: return null
    return UiText.StringResource(
        R.string.scorepad_status_ball,
        persistentListOf(ballLabel(last.over, last.ball), outcome(last.delivery))
    )
}

// The bottom of the screen

private fun deck(session: ScorepadSession.Active): DeckUi {
    val state = session.scored.state
    return when (state.phase) {
        MatchPhase.FINISHED -> DeckUi.MatchOver

        MatchPhase.INNINGS_BREAK -> inningsBreak(state)

        MatchPhase.FIRST_INNINGS, MatchPhase.SECOND_INNINGS -> when (state.pending) {
            PendingChoice.OPENERS -> openersPicker(state, session.pickedStriker)
            PendingChoice.NEW_BATTER -> newBatterPicker(state)
            PendingChoice.BOWLER -> bowlerPicker(state)
            null -> keypadInput(state, session.input)
        }
    }
}

private fun keypadInput(state: MatchState, input: KeypadInput): DeckUi = when (input) {
    KeypadInput.None -> DeckUi.Keypad

    KeypadInput.Byes -> DeckUi.PickByes

    KeypadInput.Dismissal -> DeckUi.PickDismissal

    KeypadInput.RunOutBatter -> {
        val innings = state.currentInnings
        val side = innings.battingSide
        DeckUi.PickRunOutBatter(
            striker = playerName(state.settings, side, innings.striker ?: 0),
            nonStriker = playerName(state.settings, side, innings.nonStriker ?: 0)
        )
    }
}

private fun openersPicker(state: MatchState, pickedStriker: Int?): DeckUi.PickPlayer {
    val side = state.currentInnings.battingSide
    val squad = squad(state.settings)
    return if (pickedStriker == null) {
        DeckUi.PickPlayer(
            pick = PlayerPick.STRIKER,
            title = UiText.StringResource(R.string.scorepad_pick_striker),
            team = fromTeam(state.settings, side),
            options = squad.map { option(state.settings, side, it) }.toImmutableList()
        )
    } else {
        DeckUi.PickPlayer(
            pick = PlayerPick.NON_STRIKER,
            title = UiText.StringResource(R.string.scorepad_pick_non_striker),
            team = fromTeam(state.settings, side),
            options = squad.filter { it != pickedStriker }
                .map { option(state.settings, side, it) }
                .toImmutableList()
        )
    }
}

/** Only players who haven't batted yet can come in. */
private fun newBatterPicker(state: MatchState): DeckUi.PickPlayer {
    val innings = state.currentInnings
    val side = innings.battingSide
    return DeckUi.PickPlayer(
        pick = PlayerPick.NEW_BATTER,
        title = UiText.StringResource(R.string.scorepad_pick_new_batter),
        team = fromTeam(state.settings, side),
        options = squad(state.settings)
            .filter { innings.batter(it) == null }
            .map { option(state.settings, side, it) }
            .toImmutableList()
    )
}

/** Everyone can bowl except whoever bowled the last over; figures help the choice. */
private fun bowlerPicker(state: MatchState): DeckUi.PickPlayer {
    val innings = state.currentInnings
    val side = innings.bowlingSide
    val title = if (innings.legalBalls == 0) {
        UiText.StringResource(R.string.scorepad_pick_first_bowler)
    } else {
        UiText.StringResource(
            R.string.scorepad_pick_next_bowler,
            persistentListOf(innings.completedOvers + 1)
        )
    }
    return DeckUi.PickPlayer(
        pick = PlayerPick.BOWLER,
        title = title,
        team = fromTeam(state.settings, side),
        options = squad(state.settings).map { player ->
            val bowledLast = player == innings.lastOverBowler
            PlayerOptionUi(
                player = player,
                name = playerName(state.settings, side, player),
                detail = if (bowledLast) {
                    UiText.StringResource(R.string.scorepad_pick_bowled_last)
                } else {
                    innings.figures(player)?.let(::figuresText)
                },
                enabled = !bowledLast
            )
        }.toImmutableList()
    )
}

private fun inningsBreak(state: MatchState): DeckUi.InningsBreak {
    val first = state.firstInnings
    val target = first.runs + 1
    val fullInnings = CricketConstants.ballsInInnings(state.settings.oversPerInnings)
    return DeckUi.InningsBreak(
        summary = UiText.StringResource(
            R.string.scorepad_break_summary,
            persistentListOf(
                teamName(state.settings, first.battingSide),
                first.runs,
                first.wickets,
                overs(first.legalBalls)
            )
        ),
        target = UiText.StringResource(R.string.scorepad_break_target, persistentListOf(target)),
        chase = UiText.StringResource(
            R.string.scorepad_break_chase,
            persistentListOf(
                teamName(state.settings, first.bowlingSide),
                runsText(target),
                ballsText(fullInnings)
            )
        )
    )
}

private fun ScorepadDialog.toUi(state: MatchState): ScorepadDialogUi = when (this) {
    ScorepadDialog.ConfirmQuit -> ScorepadDialogUi.ConfirmQuit

    ScorepadDialog.ConfirmEndInnings -> {
        val innings = state.currentInnings
        val team = teamName(state.settings, innings.battingSide)
        if (state.phase == MatchPhase.SECOND_INNINGS) {
            ScorepadDialogUi.ConfirmEndInnings(
                title = UiText.StringResource(R.string.scorepad_end_match_title),
                message = UiText.StringResource(
                    R.string.scorepad_end_match_message,
                    persistentListOf(team, innings.runs, innings.wickets)
                )
            )
        } else {
            ScorepadDialogUi.ConfirmEndInnings(
                title = UiText.StringResource(R.string.scorepad_end_innings_title),
                message = UiText.StringResource(
                    R.string.scorepad_end_innings_message,
                    persistentListOf(team, innings.runs, innings.wickets, overs(innings.legalBalls))
                )
            )
        }
    }
}

// Formatting

/** Overs as the scoreboard writes them: 26 balls is "4.2". */
internal fun overs(legalBalls: Int): UiText = ballLabel(
    legalBalls / CricketConstants.BALLS_PER_OVER,
    legalBalls % CricketConstants.BALLS_PER_OVER
)

private fun ballLabel(over: Int, ball: Int): UiText =
    UiText.StringResource(R.string.scorepad_overs, persistentListOf(over, ball))

/** Runs per over with two decimals: "10.38". */
internal fun rate(runs: Int, legalBalls: Int): UiText {
    val hundredths = RunRate.hundredths(runs, legalBalls)
    return UiText.StringResource(
        R.string.scorepad_rate,
        persistentListOf(hundredths / HUNDREDTHS, hundredths % HUNDREDTHS)
    )
}

private fun requiredRate(chase: Chase): UiText = if (chase.ballsLeft == 0) {
    UiText.StringResource(R.string.scorepad_rate_none)
} else {
    rate(chase.runsNeeded, chase.ballsLeft)
}

private fun need(chase: Chase): UiText = UiText.StringResource(
    R.string.scorepad_need,
    persistentListOf(runsText(chase.runsNeeded), ballsText(chase.ballsLeft))
)

private fun inningsLine(settings: MatchSettings, innings: InningsState): UiText =
    UiText.StringResource(
        R.string.scorepad_innings_line,
        persistentListOf(
            teamName(settings, innings.battingSide),
            innings.runs,
            innings.wickets,
            overs(innings.legalBalls)
        )
    )

private fun count(@PluralsRes id: Int, quantity: Int): UiText =
    UiText.PluralResource(id, quantity, persistentListOf(quantity))

private fun runsText(runs: Int): UiText =
    UiText.PluralResource(R.plurals.scorepad_runs, runs, persistentListOf(runs))

private fun wicketsText(wickets: Int): UiText =
    UiText.PluralResource(R.plurals.scorepad_wickets, wickets, persistentListOf(wickets))

private fun ballsText(balls: Int): UiText =
    UiText.PluralResource(R.plurals.scorepad_balls, balls, persistentListOf(balls))

private fun teamName(settings: MatchSettings, side: TeamSide): UiText =
    UiText.Dynamic(settings.teamName(side))

private fun fromTeam(settings: MatchSettings, side: TeamSide): UiText =
    UiText.StringResource(R.string.scorepad_pick_from, persistentListOf(teamName(settings, side)))

/** The typed name, or "Player 3" for a place left blank on the setup screen. */
internal fun playerName(settings: MatchSettings, side: TeamSide, player: Int): UiText =
    settings.playerName(side, player)?.let { UiText.Dynamic(it) }
        ?: UiText.StringResource(R.string.scorepad_player_default, persistentListOf(player + 1))

private fun squad(settings: MatchSettings): List<Int> = (0 until settings.playersPerSide).toList()

private fun option(settings: MatchSettings, side: TeamSide, player: Int): PlayerOptionUi =
    PlayerOptionUi(
        player = player,
        name = playerName(settings, side, player),
        detail = null,
        enabled = true
    )

/** "1st", "2nd", "3rd", "4th", "11th", "21st": English ordinals for the over number. */
internal fun ordinal(number: Int): UiText {
    val lastTwoDigits = number % ORDINAL_HUNDRED
    val lastDigit = number % ORDINAL_TEN
    val suffix = when {
        lastTwoDigits in ORDINAL_TEENS -> R.string.scorepad_ordinal_th
        lastDigit == ORDINAL_FIRST -> R.string.scorepad_ordinal_st
        lastDigit == ORDINAL_SECOND -> R.string.scorepad_ordinal_nd
        lastDigit == ORDINAL_THIRD -> R.string.scorepad_ordinal_rd
        else -> R.string.scorepad_ordinal_th
    }
    return UiText.StringResource(suffix, persistentListOf(number))
}

@get:StringRes
internal val Dismissal.label: Int
    get() = when (this) {
        Dismissal.BOWLED -> R.string.scorepad_dismissal_bowled
        Dismissal.CAUGHT -> R.string.scorepad_dismissal_caught
        Dismissal.LBW -> R.string.scorepad_dismissal_lbw
        Dismissal.STUMPED -> R.string.scorepad_dismissal_stumped
        Dismissal.RUN_OUT -> R.string.scorepad_dismissal_run_out
        Dismissal.HIT_WICKET -> R.string.scorepad_dismissal_hit_wicket
    }

private const val HUNDREDTHS = 100
private const val ORDINAL_HUNDRED = 100
private const val ORDINAL_TEN = 10
private val ORDINAL_TEENS = 11..13
private const val ORDINAL_FIRST = 1
private const val ORDINAL_SECOND = 2
private const val ORDINAL_THIRD = 3
