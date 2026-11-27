package com.gullycricket.feature.setup

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gullycricket.R
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.CricketConstants.MAX_OVERS
import com.gullycricket.domain.common.CricketConstants.MAX_PLAYERS_PER_SIDE
import com.gullycricket.domain.common.CricketConstants.MAX_PLAYER_NAME_LENGTH
import com.gullycricket.domain.common.CricketConstants.MIN_OVERS
import com.gullycricket.domain.common.CricketConstants.MIN_PLAYERS_PER_SIDE
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.DiscardActiveMatchUseCase
import com.gullycricket.domain.match.Match
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.ObserveActiveMatchUseCase
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.setup.CreateMatchUseCase
import com.gullycricket.domain.setup.DecideBattingFirstUseCase
import com.gullycricket.domain.setup.MatchSetupValidator
import com.gullycricket.domain.setup.TeamNameRules
import com.gullycricket.domain.setup.TossCoinUseCase
import com.gullycricket.domain.setup.TossDecision
import com.gullycricket.domain.summary.FindLatestFinishedMatchUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SetupViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val validator: MatchSetupValidator,
    private val createMatch: CreateMatchUseCase,
    private val tossCoin: TossCoinUseCase,
    private val decideBattingFirst: DecideBattingFirstUseCase,
    private val discardActiveMatch: DiscardActiveMatchUseCase,
    private val findLatestFinishedMatch: FindLatestFinishedMatchUseCase,
    observeActiveMatch: ObserveActiveMatchUseCase
) : ViewModel() {

    private val form: StateFlow<SetupForm> = savedStateHandle.getStateFlow(KEY_FORM, SetupForm())

    private val session = MutableStateFlow(SetupSession())

    private val activeMatch: StateFlow<ActiveMatchStatus> = observeActiveMatch()
        .map { result -> result.toActiveMatchStatus() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ActiveMatchStatus.Loading)

    private val effectChannel = Channel<SetupEffect>(Channel.BUFFERED)

    /** Navigation and snackbar events, each delivered once. */
    val effects: Flow<SetupEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<SetupUiState> = combine(form, session, activeMatch, ::toUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = toUiState(form.value, session.value, activeMatch.value)
        )

    fun onAction(action: SetupAction) {
        when (action) {
            is SetupAction.TeamOneNameChanged ->
                updateForm { it.copy(teamOneName = action.name, teamOneEdited = true) }

            is SetupAction.TeamTwoNameChanged ->
                updateForm { it.copy(teamTwoName = action.name, teamTwoEdited = true) }

            is SetupAction.OversChanged ->
                updateForm { it.copy(overs = action.overs.coerceIn(MIN_OVERS, MAX_OVERS)) }

            SetupAction.DecreasePlayersClicked -> changePlayers(by = -PLAYERS_STEP)

            is SetupAction.PlayerNameChanged -> updateForm {
                val name = TeamNameRules.truncate(action.name, MAX_PLAYER_NAME_LENGTH)
                it.withPlayerName(action.side, action.index, name)
            }

            is SetupAction.SquadToggled -> updateForm { it.withSquadToggled(action.side) }

            SetupAction.IncreasePlayersClicked -> changePlayers(by = PLAYERS_STEP)

            is SetupAction.BattingFirstSelected -> selectBattingFirst(action.side)

            SetupAction.TossClicked -> tossTheCoin()

            is SetupAction.TossDecisionSelected -> onTossDecision(action.decision)

            SetupAction.DialogDismissed -> showDialog(null)

            SetupAction.StartClicked -> onStartClicked()

            SetupAction.ReplaceMatchConfirmed -> {
                showDialog(null)
                startMatch()
            }

            SetupAction.ResumeClicked -> resumeUnfinishedMatch()

            SetupAction.DiscardMatchClicked -> onDiscardClicked()

            SetupAction.DiscardMatchConfirmed -> discardUnfinishedMatch()

            SetupAction.ProfileClicked -> showSnackbar(R.string.profile_coming_soon)

            is SetupAction.TabSelected -> onTabSelected(action.tab)
        }
    }

    private fun updateForm(transform: (SetupForm) -> SetupForm) {
        savedStateHandle[KEY_FORM] = transform(form.value)
    }

    private fun changePlayers(by: Int) = updateForm { current ->
        val players = (current.playersPerSide + by)
            .coerceIn(MIN_PLAYERS_PER_SIDE, MAX_PLAYERS_PER_SIDE)
        current.copy(playersPerSide = players)
    }

    /** Picking by hand overrides the toss, so its result no longer describes the match. */
    private fun selectBattingFirst(side: TeamSide) = updateForm { current ->
        if (current.battingFirst == side) {
            current
        } else {
            current.copy(battingFirst = side, tossWinner = null, tossDecision = null)
        }
    }

    private fun tossTheCoin() {
        val winner = tossCoin()
        session.update {
            it.copy(dialog = SetupDialog.TossResult(winner = winner), tossFlips = it.tossFlips + 1)
        }
    }

    private fun showDialog(dialog: SetupDialog?) {
        session.update { it.copy(dialog = dialog) }
    }

    private fun onTossDecision(decision: TossDecision) {
        val dialog = session.value.dialog
        if (dialog is SetupDialog.TossResult) {
            updateForm {
                it.copy(
                    battingFirst = decideBattingFirst(dialog.winner, decision),
                    tossWinner = dialog.winner,
                    tossDecision = decision
                )
            }
        }
        showDialog(null)
    }

    private fun onStartClicked() {
        if (!canStart()) return
        when (val status = activeMatch.value) {
            ActiveMatchStatus.Loading -> Unit

            is ActiveMatchStatus.Loaded -> if (status.match == null) {
                startMatch()
            } else {
                showDialog(SetupDialog.ConfirmReplaceMatch)
            }
        }
    }

    /** Saves the match once: while a save is running, further taps are ignored (SET-07). */
    private fun startMatch() {
        if (!canStart()) return
        val settings = form.value.toMatchSettings()
        session.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = createMatch(settings)
            session.update { it.copy(isSaving = false) }
            when (result) {
                is DataResult.Success ->
                    effectChannel.send(SetupEffect.NavigateToScorepad(result.data.value))

                is DataResult.Error ->
                    effectChannel.send(SetupEffect.ShowSnackbar(result.error.toMessage()))
            }
        }
    }

    private fun canStart(): Boolean =
        !session.value.isSaving && validator.validate(form.value.toMatchSettings()).isValid

    private fun resumeUnfinishedMatch() {
        val unfinished = activeMatch.value.unfinishedMatch() ?: return
        viewModelScope.launch {
            effectChannel.send(SetupEffect.NavigateToScorepad(unfinished.id.value))
        }
    }

    private fun onDiscardClicked() {
        if (activeMatch.value.unfinishedMatch() != null) {
            showDialog(SetupDialog.ConfirmDiscardMatch)
        }
    }

    private fun discardUnfinishedMatch() {
        showDialog(null)
        viewModelScope.launch {
            val message = when (discardActiveMatch()) {
                is DataResult.Success -> R.string.setup_discard_done
                is DataResult.Error -> R.string.setup_discard_failed
            }
            effectChannel.send(SetupEffect.ShowSnackbar(UiText.StringResource(message)))
        }
    }

    /**
     * The Live tab resumes the unfinished match, the Summary tab opens the latest result and the
     * History tab opens Match History (HIS-01).
     */
    private fun onTabSelected(tab: AppTab) {
        when (tab) {
            AppTab.SETUP -> Unit

            AppTab.LIVE -> if (activeMatch.value.unfinishedMatch() != null) {
                resumeUnfinishedMatch()
            } else {
                showSnackbar(R.string.tab_live_no_match)
            }

            AppTab.SUMMARY -> openLatestSummary()

            AppTab.HISTORY -> viewModelScope.launch {
                effectChannel.send(SetupEffect.NavigateToHistory)
            }
        }
    }

    private fun openLatestSummary() {
        viewModelScope.launch {
            val effect = when (val latest = findLatestFinishedMatch()) {
                is DataResult.Success -> latestSummaryEffect(latest.data)
                is DataResult.Error -> snackbarEffect(R.string.tab_summary_failed)
            }
            effectChannel.send(effect)
        }
    }

    private fun latestSummaryEffect(id: MatchId?): SetupEffect = if (id == null) {
        snackbarEffect(R.string.tab_summary_none)
    } else {
        SetupEffect.NavigateToSummary(id.value)
    }

    private fun snackbarEffect(@StringRes message: Int): SetupEffect =
        SetupEffect.ShowSnackbar(UiText.StringResource(message))

    private fun showSnackbar(@StringRes message: Int) {
        viewModelScope.launch {
            effectChannel.send(SetupEffect.ShowSnackbar(UiText.StringResource(message)))
        }
    }

    private fun toUiState(
        form: SetupForm,
        session: SetupSession,
        activeMatch: ActiveMatchStatus
    ): SetupUiState = buildSetupUiState(
        form = form,
        session = session,
        activeMatch = activeMatch,
        validation = validator.validate(form.toMatchSettings())
    )

    private fun DataResult<Match?>.toActiveMatchStatus(): ActiveMatchStatus = when (this) {
        is DataResult.Success -> ActiveMatchStatus.Loaded(match = data)

        // If storage can't be read, carry on as if there were no unfinished match.
        is DataResult.Error -> ActiveMatchStatus.Loaded(match = null)
    }

    private companion object {
        const val KEY_FORM = "setup_form"
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val PLAYERS_STEP = 1
    }
}
