package com.gullycricket.feature.scorepad

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gullycricket.R
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.DiscardActiveMatchUseCase
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.scoring.BallInOver
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.LoadMatchUseCase
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchPhase
import com.gullycricket.domain.scoring.PendingChoice
import com.gullycricket.domain.scoring.RecordEventUseCase
import com.gullycricket.domain.scoring.ScoredMatch
import com.gullycricket.domain.scoring.UndoLastEventUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Screen 2, the Live Scorepad. Every tap goes into a queue and is handled one at a time, in the
 * order it was made (SCO-10): a ball is saved before the next tap is looked at (SCO-09), and if
 * saving fails the score stays as it was and a snackbar says so (SCO-12).
 */
@HiltViewModel
class ScorepadViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val loadMatch: LoadMatchUseCase,
    private val recordEvent: RecordEventUseCase,
    private val undoLastEvent: UndoLastEventUseCase,
    private val discardActiveMatch: DiscardActiveMatchUseCase
) : ViewModel() {

    /** From the navigation route, [com.gullycricket.core.navigation.ScorepadRoute]. */
    private val matchId: String? = savedStateHandle[MATCH_ID_KEY]

    private val session = MutableStateFlow<ScorepadSession>(ScorepadSession.Loading)

    private val actions = Channel<ScorepadAction>(Channel.UNLIMITED)

    private val effectChannel = Channel<ScorepadEffect>(Channel.BUFFERED)

    /** Navigation and snackbar events, each delivered once. */
    val effects: Flow<ScorepadEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<ScorepadUiState> = session
        .map(::buildScorepadUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = buildScorepadUiState(session.value)
        )

    init {
        viewModelScope.launch {
            load()
            for (action in actions) handle(action)
        }
    }

    fun onAction(action: ScorepadAction) {
        actions.trySend(action)
    }

    private suspend fun handle(action: ScorepadAction) {
        when (action) {
            is ScorepadAction.RunsClicked -> fromKeypad { record(MatchEvent.Runs(action.runs)) }

            ScorepadAction.WideClicked -> fromKeypad { record(MatchEvent.Wide) }

            ScorepadAction.NoBallClicked -> fromKeypad { record(MatchEvent.NoBall) }

            ScorepadAction.ByesClicked -> fromKeypad { openInput(KeypadInput.Byes) }

            is ScorepadAction.ByesChosen -> whenPicking(KeypadInput.Byes) {
                record(MatchEvent.Byes(action.runs))
            }

            ScorepadAction.WicketClicked -> fromKeypad { openInput(KeypadInput.Dismissal) }

            is ScorepadAction.DismissalChosen -> whenPicking(KeypadInput.Dismissal) {
                if (action.dismissal == Dismissal.RUN_OUT) {
                    openInput(KeypadInput.RunOutBatter)
                } else {
                    record(MatchEvent.Wicket(action.dismissal))
                }
            }

            is ScorepadAction.RunOutBatterChosen -> whenPicking(KeypadInput.RunOutBatter) {
                record(MatchEvent.Wicket(Dismissal.RUN_OUT, action.batter))
            }

            ScorepadAction.PickCancelled ->
                updateActive { it.copy(input = KeypadInput.None, pickedStriker = null) }

            is ScorepadAction.PlayerPicked -> pickPlayer(action.pick, action.player)

            ScorepadAction.UndoClicked -> undo()

            ScorepadAction.MenuClicked -> updateActive { it.copy(menuOpen = true) }

            ScorepadAction.MenuDismissed -> updateActive { it.copy(menuOpen = false) }

            ScorepadAction.SwapStrikeClicked -> {
                // Only from the open menu: a second tap while it closes would swap them back.
                if (active()?.menuOpen != true) return
                updateActive { it.copy(menuOpen = false) }
                record(MatchEvent.SwapStrike)
            }

            ScorepadAction.EndInningsClicked -> updateActive {
                it.copy(menuOpen = false, dialog = ScorepadDialog.ConfirmEndInnings)
            }

            ScorepadAction.EndInningsConfirmed -> {
                updateActive { it.copy(dialog = null) }
                record(MatchEvent.EndInnings)
            }

            ScorepadAction.QuitClicked -> updateActive {
                it.copy(menuOpen = false, dialog = ScorepadDialog.ConfirmQuit)
            }

            ScorepadAction.QuitConfirmed -> {
                updateActive { it.copy(dialog = null) }
                quit()
            }

            ScorepadAction.DialogDismissed -> updateActive { it.copy(dialog = null) }

            ScorepadAction.StartSecondInningsClicked -> record(MatchEvent.StartSecondInnings)

            ScorepadAction.ViewSummaryClicked -> openSummaryIfFinished()

            ScorepadAction.BackToSetupClicked -> effectChannel.send(ScorepadEffect.NavigateToSetup)

            ScorepadAction.ProfileClicked -> showSnackbar(R.string.profile_coming_soon)

            is ScorepadAction.TabSelected -> onTabSelected(action.tab)
        }
    }

    private suspend fun load() {
        val id = matchId
        if (id == null) {
            session.value = ScorepadSession.Failed(AppError.NotFound)
            return
        }
        when (val result = loadMatch(MatchId(id))) {
            is DataResult.Success -> {
                session.value = ScorepadSession.Active(result.data)
                // A finished match reopened from Setup goes straight to its summary (SCO-07).
                openSummaryIfFinished()
            }

            is DataResult.Error -> session.value = ScorepadSession.Failed(result.error)
        }
    }

    /** Keypad taps count only while the keypad is showing; a late tap on a picker is ignored. */
    private suspend fun fromKeypad(block: suspend () -> Unit) {
        val active = active() ?: return
        if (active.input == KeypadInput.None && active.scored.state.isReadyToScore) block()
    }

    private suspend fun whenPicking(input: KeypadInput, block: suspend () -> Unit) {
        if (active()?.input == input) block()
    }

    private fun openInput(input: KeypadInput) = updateActive { it.copy(input = input) }

    private suspend fun pickPlayer(pick: PlayerPick, player: Int) {
        val active = active() ?: return
        val pending = active.scored.state.pending
        val striker = active.pickedStriker
        when (pick) {
            PlayerPick.STRIKER -> if (pending == PendingChoice.OPENERS && striker == null) {
                updateActive { it.copy(pickedStriker = player) }
            }

            PlayerPick.NON_STRIKER -> if (pending == PendingChoice.OPENERS && striker != null) {
                record(MatchEvent.OpenersChosen(striker = striker, nonStriker = player))
            }

            PlayerPick.NEW_BATTER -> if (pending == PendingChoice.NEW_BATTER) {
                record(MatchEvent.NewBatterChosen(player))
            }

            PlayerPick.BOWLER -> if (pending == PendingChoice.BOWLER) {
                record(MatchEvent.BowlerChosen(player))
            }
        }
    }

    /** Saves [event]; only a successful save changes the score (SCO-09, SCO-12). */
    private suspend fun record(event: MatchEvent) {
        val active = active() ?: return
        when (val result = recordEvent(active.scored.match, event)) {
            is DataResult.Success -> {
                session.value = active.copy(
                    scored = result.data,
                    input = KeypadInput.None,
                    pickedStriker = null,
                    undoneBall = null,
                    menuOpen = false
                )
                openSummaryIfFinished()
            }

            is DataResult.Error -> when (result.error) {
                // Not allowed now (a late tap): there is nothing to record or report.
                AppError.InvalidInput -> Unit

                AppError.Storage, AppError.NotFound -> showSnackbar(R.string.scorepad_save_failed)
            }
        }
    }

    /** SCO-05: takes back the last ball, even across the innings break. */
    private suspend fun undo() {
        val active = active() ?: return
        if (!active.scored.state.canUndo) return
        when (val result = undoLastEvent(active.scored.match)) {
            is DataResult.Success -> session.value = active.copy(
                scored = result.data,
                input = KeypadInput.None,
                pickedStriker = null,
                undoneBall = undoneBall(before = active.scored, after = result.data),
                menuOpen = false
            )

            is DataResult.Error -> showSnackbar(R.string.scorepad_save_failed)
        }
    }

    /** The ball Undo took back, or null if it took back something else, like a pick. */
    private fun undoneBall(before: ScoredMatch, after: ScoredMatch): BallInOver? {
        val removed = before.match.events.drop(after.match.events.size)
        return if (removed.any { it is MatchEvent.Delivery }) {
            before.state.currentInnings.lastBall
        } else {
            null
        }
    }

    /** SCO-08: Quit deletes the match and goes back to Setup. */
    private suspend fun quit() {
        when (discardActiveMatch()) {
            is DataResult.Success -> effectChannel.send(ScorepadEffect.NavigateToSetup)
            is DataResult.Error -> showSnackbar(R.string.scorepad_quit_failed)
        }
    }

    private suspend fun openSummaryIfFinished() {
        val active = active() ?: return
        if (active.scored.state.phase == MatchPhase.FINISHED) {
            effectChannel.send(ScorepadEffect.NavigateToSummary(active.scored.match.id.value))
        }
    }

    private suspend fun onTabSelected(tab: AppTab) {
        when (tab) {
            AppTab.SETUP -> effectChannel.send(ScorepadEffect.NavigateToSetup)

            AppTab.LIVE -> Unit

            AppTab.SUMMARY -> if (active()?.scored?.state?.phase == MatchPhase.FINISHED) {
                openSummaryIfFinished()
            } else {
                showSnackbar(R.string.tab_summary_after_match)
            }

            AppTab.HISTORY -> effectChannel.send(ScorepadEffect.NavigateToHistory)
        }
    }

    private fun active(): ScorepadSession.Active? = session.value as? ScorepadSession.Active

    private fun updateActive(transform: (ScorepadSession.Active) -> ScorepadSession.Active) {
        session.update { current ->
            if (current is ScorepadSession.Active) transform(current) else current
        }
    }

    private suspend fun showSnackbar(@StringRes message: Int) {
        effectChannel.send(ScorepadEffect.ShowSnackbar(UiText.StringResource(message)))
    }

    internal companion object {
        /** The name of [com.gullycricket.core.navigation.ScorepadRoute]'s argument. */
        const val MATCH_ID_KEY = "matchId"
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
