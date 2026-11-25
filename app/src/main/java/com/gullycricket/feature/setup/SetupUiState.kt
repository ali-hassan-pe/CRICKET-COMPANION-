package com.gullycricket.feature.setup

import androidx.compose.runtime.Immutable
import com.gullycricket.R
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.match.TeamSide
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

/**
 * Everything the setup screen draws. The defaults are the empty form. It is split into one
 * object per card, so typing in a name redraws that card and leaves the others alone.
 */
@Immutable
data class SetupUiState(
    val teamOne: TeamFieldUi = emptyTeamField(TeamSide.TEAM_ONE),
    val teamTwo: TeamFieldUi = emptyTeamField(TeamSide.TEAM_TWO),
    /** "T5 · 6-a-side", beside the Match rules title. */
    val formatTag: UiText = formatTag(
        CricketConstants.DEFAULT_OVERS,
        CricketConstants.DEFAULT_PLAYERS_PER_SIDE
    ),
    val overs: OversUi = OversUi(),
    val players: PlayersUi = PlayersUi(),
    /** Optional player names, used for the batter and bowler details on the scorepad. */
    val teamOneSquad: SquadUi = emptySquad(TeamSide.TEAM_ONE),
    val teamTwoSquad: SquadUi = emptySquad(TeamSide.TEAM_TWO),
    val toss: TossUi = TossUi(),
    val battingFirst: TeamSide = TeamSide.TEAM_ONE,
    val start: StartUi = StartUi(),
    /** The unfinished match, or null when there is none (SET-08). */
    val unfinishedMatch: UnfinishedMatchUi? = null,
    val dialog: SetupDialogUi? = null
)

@Immutable
data class TeamFieldUi(
    val side: TeamSide,
    val name: String,
    /** Shown under the field once the user has typed in it (SET-02). */
    val error: UiText?,
    /** "11/20". */
    val counter: UiText,
    /** The counter as TalkBack reads it: "11 of 20 characters used". */
    val counterSpoken: UiText,
    val isOverLimit: Boolean,
    /** The typed name, or "Team 1" while the field is empty. */
    val displayName: UiText,
    /** Initials for the badge, or "T1" while the field is empty. */
    val initials: UiText,
    /** "Home side · Bats first". */
    val role: UiText
)

@Immutable
data class OversUi(
    val value: Int = CricketConstants.DEFAULT_OVERS,
    /** "5 overs": the slider's centre label and its spoken value. */
    val label: UiText = oversLabel(CricketConstants.DEFAULT_OVERS),
    val min: Int = CricketConstants.MIN_OVERS,
    val max: Int = CricketConstants.MAX_OVERS,
    val minLabel: UiText = oversLabel(CricketConstants.MIN_OVERS),
    val maxLabel: UiText = oversMaxLabel(),
    val quickPicks: ImmutableList<Int> = CricketConstants.OVERS_QUICK_PICKS.toImmutableList()
)

@Immutable
data class PlayersUi(
    val value: Int = CricketConstants.DEFAULT_PLAYERS_PER_SIDE,
    /** "6 players", for TalkBack. */
    val label: UiText = playersLabel(CricketConstants.DEFAULT_PLAYERS_PER_SIDE),
    /** "5 wickets": when the innings ends (SET-04). */
    val allOutWickets: UiText = wicketsLabel(
        CricketConstants.wicketsToAllOut(CricketConstants.DEFAULT_PLAYERS_PER_SIDE)
    ),
    val canDecrease: Boolean = true,
    val canIncrease: Boolean = true
)

@Immutable
data class SquadUi(
    val side: TeamSide,
    /** The typed team name, or "Team 1" while it is empty. */
    val teamName: UiText,
    /** "6 players · 2 named". */
    val summary: UiText,
    val isOpen: Boolean,
    /** One field per player in use (players per side). */
    val players: ImmutableList<PlayerFieldUi>
)

@Immutable
data class PlayerFieldUi(
    /** The player's place in the squad: 0 is the first. */
    val index: Int,
    val name: String,
    /** "Player 3", shown while the field is empty and used on the scorepad. */
    val placeholder: UiText,
    val error: UiText?
)

@Immutable
data class TossUi(
    /** "Street Tigers won · chose to bat", or "Not tossed yet". */
    val summary: UiText = UiText.StringResource(R.string.setup_toss_summary_none),
    /** Goes up by one on every toss, so the coin spins each time. */
    val flips: Int = 0
)

@Immutable
data class StartUi(
    val isEnabled: Boolean = false,
    /** True while the match is being saved, so the button can show it is working. */
    val isSaving: Boolean = false,
    /** Why Start cannot be tapped yet, or null when it can. */
    val hint: UiText? = UiText.StringResource(R.string.setup_start_hint)
)

@Immutable
data class UnfinishedMatchUi(
    /** "Gully Kings vs Street Tigers". */
    val teams: UiText,
    /** "5 overs · 6 a side". */
    val details: UiText
)

@Immutable
sealed interface SetupDialogUi {
    @Immutable
    data class TossResult(val winnerName: UiText) : SetupDialogUi

    data object ConfirmReplaceMatch : SetupDialogUi

    @Immutable
    data class ConfirmDiscardMatch(val teams: UiText) : SetupDialogUi
}
