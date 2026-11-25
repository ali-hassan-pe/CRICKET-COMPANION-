package com.gullycricket.feature.setup

import androidx.annotation.StringRes
import com.gullycricket.R
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.setup.MatchSetupValidation
import com.gullycricket.domain.setup.PlayerNameError
import com.gullycricket.domain.setup.TeamNameError
import com.gullycricket.domain.setup.TeamNameRules
import com.gullycricket.domain.setup.TossDecision
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/** Turns the ViewModel's internal state into what the screen draws. */
internal fun buildSetupUiState(
    form: SetupForm,
    session: SetupSession,
    activeMatch: ActiveMatchStatus,
    validation: MatchSetupValidation
): SetupUiState {
    val teamOne = teamFieldUi(
        side = TeamSide.TEAM_ONE,
        name = form.teamOneName,
        error = validation.teamOneNameError.takeIf { form.teamOneEdited },
        battingFirst = form.battingFirst
    )
    val teamTwo = teamFieldUi(
        side = TeamSide.TEAM_TWO,
        name = form.teamTwoName,
        error = validation.teamTwoNameError.takeIf { form.teamTwoEdited },
        battingFirst = form.battingFirst
    )
    val unfinished = activeMatch.unfinishedMatch()
    return SetupUiState(
        teamOne = teamOne,
        teamTwo = teamTwo,
        formatTag = formatTag(form.overs, form.playersPerSide),
        overs = OversUi(value = form.overs, label = oversLabel(form.overs)),
        players = playersUi(form.playersPerSide),
        teamOneSquad = squadUi(
            side = TeamSide.TEAM_ONE,
            teamName = teamOne.displayName,
            names = form.teamOnePlayers,
            playersPerSide = form.playersPerSide,
            isOpen = form.teamOneSquadOpen,
            errors = validation.teamOnePlayerErrors
        ),
        teamTwoSquad = squadUi(
            side = TeamSide.TEAM_TWO,
            teamName = teamTwo.displayName,
            names = form.teamTwoPlayers,
            playersPerSide = form.playersPerSide,
            isOpen = form.teamTwoSquadOpen,
            errors = validation.teamTwoPlayerErrors
        ),
        toss = TossUi(
            summary = tossSummary(form, teamOne.displayName, teamTwo.displayName),
            flips = session.tossFlips
        ),
        battingFirst = form.battingFirst,
        start = StartUi(
            isEnabled = validation.isValid &&
                !session.isSaving &&
                activeMatch is ActiveMatchStatus.Loaded,
            isSaving = session.isSaving,
            hint = startHint(validation)
        ),
        unfinishedMatch = unfinished?.toUi(),
        dialog = session.dialog?.toUi(teamOne.displayName, teamTwo.displayName, unfinished)
    )
}

/** Why Start can't be tapped: the team names first, then clashing player names. */
private fun startHint(validation: MatchSetupValidation): UiText? {
    val teamNamesValid = validation.teamOneNameError == null && validation.teamTwoNameError == null
    return when {
        validation.isValid -> null

        teamNamesValid && !validation.playerNamesValid ->
            UiText.StringResource(R.string.setup_start_hint_players)

        else -> UiText.StringResource(R.string.setup_start_hint)
    }
}

internal fun emptySquad(side: TeamSide): SquadUi = squadUi(
    side = side,
    teamName = UiText.StringResource(side.label),
    names = emptyList(),
    playersPerSide = CricketConstants.DEFAULT_PLAYERS_PER_SIDE,
    isOpen = false,
    errors = emptyList()
)

/** One team's squad card: a field per player in use, and how many have names. */
internal fun squadUi(
    side: TeamSide,
    teamName: UiText,
    names: List<String>,
    playersPerSide: Int,
    isOpen: Boolean,
    errors: List<PlayerNameError?>
): SquadUi {
    val squad = List(playersPerSide) { index -> names.getOrElse(index) { "" } }
    val named = squad.count { TeamNameRules.normalize(it).isNotEmpty() }
    return SquadUi(
        side = side,
        teamName = teamName,
        summary = UiText.StringResource(
            R.string.setup_squad_summary,
            persistentListOf(
                playersLabel(playersPerSide),
                UiText.PluralResource(R.plurals.setup_squad_named, named, persistentListOf(named))
            )
        ),
        isOpen = isOpen,
        players = squad.mapIndexed { index, name ->
            PlayerFieldUi(
                index = index,
                name = name,
                placeholder = UiText.StringResource(
                    R.string.setup_player_placeholder,
                    persistentListOf(index + 1)
                ),
                error = errors.getOrNull(index)?.toUiText()
            )
        }.toImmutableList()
    )
}

internal fun emptyTeamField(side: TeamSide): TeamFieldUi =
    teamFieldUi(side = side, name = "", error = null, battingFirst = TeamSide.TEAM_ONE)

internal fun teamFieldUi(
    side: TeamSide,
    name: String,
    error: TeamNameError?,
    battingFirst: TeamSide
): TeamFieldUi {
    val cleaned = TeamNameRules.normalize(name)
    val used = TeamNameRules.length(cleaned)
    val limit = CricketConstants.MAX_TEAM_NAME_LENGTH
    val initials = teamInitials(name)
    return TeamFieldUi(
        side = side,
        name = name,
        error = error?.toUiText(),
        counter = UiText.StringResource(
            R.string.setup_team_name_counter,
            persistentListOf(used, limit)
        ),
        counterSpoken = UiText.PluralResource(
            R.plurals.setup_team_name_counter_spoken,
            quantity = limit,
            args = persistentListOf(used, limit)
        ),
        isOverLimit = used > limit,
        displayName = if (cleaned.isEmpty()) {
            UiText.StringResource(side.label)
        } else {
            UiText.Dynamic(cleaned)
        },
        initials = if (initials.isEmpty()) {
            UiText.StringResource(side.shortLabel)
        } else {
            UiText.Dynamic(initials)
        },
        role = teamRole(side, battingFirst)
    )
}

/** "T5 · 6-a-side": the format the current settings make. */
internal fun formatTag(overs: Int, playersPerSide: Int): UiText =
    UiText.StringResource(R.string.setup_format_tag, persistentListOf(overs, playersPerSide))

internal fun oversLabel(overs: Int): UiText =
    UiText.PluralResource(R.plurals.setup_overs_value, overs, persistentListOf(overs))

internal fun oversMaxLabel(): UiText = UiText.StringResource(
    R.string.setup_overs_max,
    persistentListOf(CricketConstants.MAX_OVERS)
)

internal fun playersLabel(playersPerSide: Int): UiText = UiText.PluralResource(
    R.plurals.setup_players_count,
    playersPerSide,
    persistentListOf(playersPerSide)
)

internal fun wicketsLabel(wickets: Int): UiText =
    UiText.PluralResource(R.plurals.setup_wickets, wickets, persistentListOf(wickets))

internal fun playersUi(playersPerSide: Int): PlayersUi = PlayersUi(
    value = playersPerSide,
    label = playersLabel(playersPerSide),
    allOutWickets = wicketsLabel(CricketConstants.wicketsToAllOut(playersPerSide)),
    canDecrease = playersPerSide > CricketConstants.MIN_PLAYERS_PER_SIDE,
    canIncrease = playersPerSide < CricketConstants.MAX_PLAYERS_PER_SIDE
)

internal fun AppError.toMessage(): UiText = when (this) {
    AppError.InvalidInput -> UiText.StringResource(R.string.setup_error_invalid_form)
    AppError.Storage, AppError.NotFound -> UiText.StringResource(R.string.setup_error_save_failed)
}

/**
 * One or two characters for the team badge. Works in any script: it takes whole code points, so
 * an emoji or a Devanagari letter is never cut in half.
 */
internal fun teamInitials(name: String): String {
    val words = TeamNameRules.normalize(name).split(' ').filter { it.isNotEmpty() }
    val first = words.firstOrNull()?.firstCodePoint().orEmpty()
    val last = words.takeIf { it.size > 1 }?.last()?.firstCodePoint().orEmpty()
    return (first + last).uppercase()
}

private fun String.firstCodePoint(): String = takeIf { it.isNotEmpty() }
    ?.let { substring(0, offsetByCodePoints(0, 1)) }
    .orEmpty()

/** "Home side · Bats first": which end of the order this team is on. */
private fun teamRole(side: TeamSide, battingFirst: TeamSide): UiText {
    val order = if (side == battingFirst) {
        R.string.setup_team_role_bats_first
    } else {
        R.string.setup_team_role_bowls_first
    }
    val template = when (side) {
        TeamSide.TEAM_ONE -> R.string.setup_team_role_home
        TeamSide.TEAM_TWO -> R.string.setup_team_role_away
    }
    return UiText.StringResource(template, persistentListOf(UiText.StringResource(order)))
}

private fun tossSummary(form: SetupForm, teamOneName: UiText, teamTwoName: UiText): UiText {
    val winner = form.tossWinner
    val decision = form.tossDecision
    if (winner == null || decision == null) {
        return UiText.StringResource(R.string.setup_toss_summary_none)
    }
    val winnerName = when (winner) {
        TeamSide.TEAM_ONE -> teamOneName
        TeamSide.TEAM_TWO -> teamTwoName
    }
    val template = when (decision) {
        TossDecision.BAT -> R.string.setup_toss_summary_bat
        TossDecision.BOWL -> R.string.setup_toss_summary_bowl
    }
    return UiText.StringResource(template, persistentListOf(winnerName))
}

@get:StringRes
private val TeamSide.label: Int
    get() = when (this) {
        TeamSide.TEAM_ONE -> R.string.setup_team_one_label
        TeamSide.TEAM_TWO -> R.string.setup_team_two_label
    }

@get:StringRes
private val TeamSide.shortLabel: Int
    get() = when (this) {
        TeamSide.TEAM_ONE -> R.string.setup_team_one_short
        TeamSide.TEAM_TWO -> R.string.setup_team_two_short
    }

private fun TeamNameError.toUiText(): UiText = when (this) {
    TeamNameError.BLANK -> UiText.StringResource(R.string.setup_error_team_name_blank)

    TeamNameError.TOO_LONG -> UiText.PluralResource(
        R.plurals.setup_error_team_name_too_long,
        quantity = CricketConstants.MAX_TEAM_NAME_LENGTH,
        args = persistentListOf(CricketConstants.MAX_TEAM_NAME_LENGTH)
    )

    TeamNameError.SAME_AS_OTHER_TEAM -> UiText.StringResource(R.string.setup_error_team_names_same)
}

private fun PlayerNameError.toUiText(): UiText = when (this) {
    PlayerNameError.DUPLICATE -> UiText.StringResource(R.string.setup_error_player_duplicate)

    PlayerNameError.TOO_LONG -> UiText.PluralResource(
        R.plurals.setup_error_player_too_long,
        quantity = CricketConstants.MAX_PLAYER_NAME_LENGTH,
        args = persistentListOf(CricketConstants.MAX_PLAYER_NAME_LENGTH)
    )
}

private fun Match.teamsText(): UiText = UiText.StringResource(
    R.string.setup_resume_teams,
    persistentListOf(settings.teamOneName, settings.teamTwoName)
)

private fun Match.toUi(): UnfinishedMatchUi = UnfinishedMatchUi(
    teams = teamsText(),
    details = UiText.StringResource(
        R.string.setup_resume_details,
        persistentListOf(
            oversLabel(settings.oversPerInnings),
            UiText.StringResource(
                R.string.setup_resume_players,
                persistentListOf(settings.playersPerSide)
            )
        )
    )
)

private fun SetupDialog.toUi(
    teamOneName: UiText,
    teamTwoName: UiText,
    unfinished: Match?
): SetupDialogUi? = when (this) {
    is SetupDialog.TossResult -> SetupDialogUi.TossResult(
        winnerName = when (winner) {
            TeamSide.TEAM_ONE -> teamOneName
            TeamSide.TEAM_TWO -> teamTwoName
        }
    )

    SetupDialog.ConfirmReplaceMatch -> SetupDialogUi.ConfirmReplaceMatch

    // The match can vanish while the dialog is open; then there is nothing to confirm.
    SetupDialog.ConfirmDiscardMatch -> unfinished?.let { match ->
        SetupDialogUi.ConfirmDiscardMatch(teams = match.teamsText())
    }
}
