package com.gullycricket.feature.summary

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gullycricket.R
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.MatchTimeFormatter
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.ObserveActiveMatchUseCase
import com.gullycricket.domain.summary.LoadSummaryUseCase
import com.gullycricket.domain.summary.UndoMatchResultUseCase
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

/**
 * Screen 3, the Scorecard Summary. It loads the result once: a match that has just ended is saved
 * to history then (SUM-06), and one already there is shown as saved. Rotation keeps this
 * ViewModel, and a new one finds the match in history, so the result is never saved twice.
 */
@HiltViewModel
class SummaryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val loadSummary: LoadSummaryUseCase,
    private val undoMatchResult: UndoMatchResultUseCase,
    private val timeFormatter: MatchTimeFormatter,
    observeActiveMatch: ObserveActiveMatchUseCase
) : ViewModel() {

    /** From the navigation route, [com.gullycricket.core.navigation.SummaryRoute]. */
    private val matchId: String? = savedStateHandle[MATCH_ID_KEY]

    private val session = MutableStateFlow<SummarySession>(SummarySession.Loading)

    private val activeMatch: StateFlow<ActiveMatchSlot> = observeActiveMatch()
        .map { result ->
            when (result) {
                is DataResult.Success -> ActiveMatchSlot.Known(result.data?.id)
                is DataResult.Error -> ActiveMatchSlot.Unknown
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ActiveMatchSlot.Unknown)

    private val effectChannel = Channel<SummaryEffect>(Channel.BUFFERED)

    /** Navigation and snackbar events, each delivered once. */
    val effects: Flow<SummaryEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<SummaryUiState> = combine(session, activeMatch) { session, active ->
        buildSummaryUiState(session, undoAllowed(active))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = buildSummaryUiState(session.value, undoAllowed = false)
    )

    init {
        load()
    }

    fun onAction(action: SummaryAction) {
        when (action) {
            SummaryAction.RetryClicked -> if (session.value is SummarySession.Failed) load()

            SummaryAction.NewMatchClicked, SummaryAction.BackToSetupClicked ->
                send(SummaryEffect.NavigateToSetup)

            SummaryAction.HistoryClicked -> send(SummaryEffect.NavigateToHistory)

            SummaryAction.UndoClicked -> updateLoaded { loaded ->
                if (loaded.isUndoing || !undoAllowed(activeMatch.value)) {
                    loaded
                } else {
                    loaded.copy(dialog = SummaryDialog.ConfirmUndo)
                }
            }

            SummaryAction.UndoConfirmed -> undo()

            SummaryAction.DialogDismissed -> updateLoaded { it.copy(dialog = null) }

            SummaryAction.ProfileClicked -> showSnackbar(R.string.profile_coming_soon)

            is SummaryAction.TabSelected -> onTabSelected(action.tab)
        }
    }

    private fun load() {
        val id = matchId
        if (id == null) {
            session.value = SummarySession.Failed(AppError.NotFound)
            return
        }
        session.value = SummarySession.Loading
        viewModelScope.launch {
            session.value = when (val result = loadSummary(MatchId(id))) {
                is DataResult.Success -> SummarySession.Loaded(
                    summary = result.data,
                    finishedAt = timeFormatter.format(result.data.completed.finishedAtMillis)
                )

                is DataResult.Error -> SummarySession.Failed(result.error)
            }
        }
    }

    /**
     * Undo from the final result (guidelines §7.4): the match goes back to the scorepad one ball
     * earlier and its result leaves history. On success the button stays busy: we are leaving.
     */
    private fun undo() {
        val loaded = session.value as? SummarySession.Loaded ?: return
        // Only from the dialog, and only once.
        if (loaded.dialog != SummaryDialog.ConfirmUndo || loaded.isUndoing) return
        if (!undoAllowed(activeMatch.value)) {
            // A match was started while the dialog was open.
            session.value = loaded.copy(dialog = null)
            showSnackbar(R.string.summary_undo_blocked)
            return
        }
        session.value = loaded.copy(dialog = null, isUndoing = true)
        viewModelScope.launch {
            when (val result = undoMatchResult(loaded.summary.completed.id)) {
                is DataResult.Success ->
                    effectChannel.send(SummaryEffect.NavigateToScorepad(result.data.value))

                is DataResult.Error -> {
                    updateLoaded { it.copy(isUndoing = false) }
                    val message = when (result.error) {
                        AppError.InvalidInput -> R.string.summary_undo_blocked
                        AppError.Storage, AppError.NotFound -> R.string.summary_undo_failed
                    }
                    effectChannel.send(SummaryEffect.ShowSnackbar(UiText.StringResource(message)))
                }
            }
        }
    }

    /** Undo may replace only this match, or nothing: never a match someone is playing. */
    private fun undoAllowed(active: ActiveMatchSlot): Boolean = when (active) {
        ActiveMatchSlot.Unknown -> false
        is ActiveMatchSlot.Known -> active.id == null || active.id.value == matchId
    }

    private fun onTabSelected(tab: AppTab) {
        when (tab) {
            AppTab.SETUP -> send(SummaryEffect.NavigateToSetup)

            AppTab.LIVE -> {
                val active = (activeMatch.value as? ActiveMatchSlot.Known)?.id
                if (active == null) {
                    showSnackbar(R.string.tab_live_none)
                } else {
                    send(SummaryEffect.NavigateToScorepad(active.value))
                }
            }

            AppTab.SUMMARY -> Unit

            AppTab.HISTORY -> send(SummaryEffect.NavigateToHistory)
        }
    }

    private fun updateLoaded(transform: (SummarySession.Loaded) -> SummarySession.Loaded) {
        session.update { current ->
            if (current is SummarySession.Loaded) transform(current) else current
        }
    }

    private fun send(effect: SummaryEffect) {
        viewModelScope.launch { effectChannel.send(effect) }
    }

    private fun showSnackbar(@StringRes message: Int) =
        send(SummaryEffect.ShowSnackbar(UiText.StringResource(message)))

    internal companion object {
        /** The name of [com.gullycricket.core.navigation.SummaryRoute]'s argument. */
        const val MATCH_ID_KEY = "matchId"
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
