package com.gullycricket.feature.history

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gullycricket.R
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.MatchDayFormatter
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.Clock
import com.gullycricket.domain.common.CricketConstants
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.common.DefaultDispatcher
import com.gullycricket.domain.history.ClearMatchHistoryUseCase
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.DeleteMatchUseCase
import com.gullycricket.domain.history.MatchHistoryEntry
import com.gullycricket.domain.history.ObserveMatchHistoryUseCase
import com.gullycricket.domain.history.RestoreMatchUseCase
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.ObserveActiveMatchUseCase
import com.gullycricket.domain.setup.TeamNameRules
import com.gullycricket.domain.summary.FindLatestFinishedMatchUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Screen 4, Match History. It watches history, so the list changes by itself as matches are saved
 * or deleted (HIS-03), and builds each match's card once per change, off the main thread. The
 * search and team filter survive the app being closed in the background.
 */
@OptIn(ExperimentalCoroutinesApi::class) // flatMapLatest
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val observeMatchHistory: ObserveMatchHistoryUseCase,
    private val deleteMatch: DeleteMatchUseCase,
    private val restoreMatch: RestoreMatchUseCase,
    private val clearMatchHistory: ClearMatchHistoryUseCase,
    private val findLatestFinishedMatch: FindLatestFinishedMatchUseCase,
    private val dayFormatter: MatchDayFormatter,
    private val clock: Clock,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    observeActiveMatch: ObserveActiveMatchUseCase
) : ViewModel() {

    /** Counts "Try again" taps: each one reads history afresh. */
    private val reads = MutableStateFlow(FIRST_READ)

    private val feed: StateFlow<HistoryFeed> = reads
        .flatMapLatest { read ->
            observeMatchHistory()
                .map(::toFeed)
                .flowOn(defaultDispatcher)
                .onStart { if (read > FIRST_READ) emit(HistoryFeed.Loading) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, HistoryFeed.Loading)

    private val search: StateFlow<String> = savedStateHandle.getStateFlow(KEY_SEARCH, "")

    private val team: StateFlow<String?> = savedStateHandle.getStateFlow(KEY_TEAM, null)

    private val screen = MutableStateFlow(HistoryScreenState())

    /** The match being played, for the Live tab. */
    private val activeMatchId: StateFlow<MatchId?> = observeActiveMatch()
        .map { result -> (result as? DataResult.Success)?.data?.id }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The match deleted last: its snackbar's Undo puts it back (HIS-07). */
    private var lastDeleted: CompletedMatch? = null

    private val effectChannel = Channel<HistoryEffect>(Channel.BUFFERED)

    /** Navigation and snackbar events, each delivered once. */
    val effects: Flow<HistoryEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<HistoryUiState> = combine(
        feed,
        search,
        team,
        screen,
        ::buildHistoryUiState
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = buildHistoryUiState(feed.value, search.value, team.value, screen.value)
    )

    init {
        // A swiped match stays hidden until the list itself no longer has it.
        viewModelScope.launch {
            feed.collect { current ->
                if (current is HistoryFeed.Loaded) {
                    val listed = current.matches.map { it.entry.id }.toSet()
                    screen.update { it.copy(deleting = it.deleting intersect listed) }
                }
            }
        }
    }

    fun onAction(action: HistoryAction) {
        when (action) {
            is HistoryAction.MatchClicked -> send(HistoryEffect.NavigateToSummary(action.matchId))

            is HistoryAction.DeleteMatchClicked -> delete(MatchId(action.matchId))

            is HistoryAction.UndoDeleteClicked -> undoDelete(MatchId(action.matchId))

            is HistoryAction.UndoExpired -> undoExpired(MatchId(action.matchId))

            HistoryAction.NewMatchClicked -> send(HistoryEffect.NavigateToSetup)

            is HistoryAction.SearchChanged -> changeSearch(action.text)

            is HistoryAction.TeamSelected -> savedStateHandle[KEY_TEAM] = action.team

            HistoryAction.ShowAllClicked -> showAllMatches()

            HistoryAction.MenuClicked -> screen.update { it.copy(isMenuOpen = true) }

            HistoryAction.MenuDismissed -> screen.update { it.copy(isMenuOpen = false) }

            HistoryAction.ClearHistoryClicked -> screen.update {
                it.copy(isMenuOpen = false, dialog = HistoryDialog.ConfirmClear)
            }

            HistoryAction.ClearConfirmed -> clearHistory()

            HistoryAction.DialogDismissed -> screen.update { it.copy(dialog = null) }

            HistoryAction.RetryClicked -> if (feed.value is HistoryFeed.Failed) {
                reads.update { it + 1 }
            }

            HistoryAction.ProfileClicked -> showSnackbar(R.string.profile_coming_soon)

            is HistoryAction.TabSelected -> onTabSelected(action.tab)
        }
    }

    /** Cards for every match, with "Today" and "Yesterday" counted from now. */
    private fun toFeed(result: DataResult<List<MatchHistoryEntry>>): HistoryFeed = when (result) {
        is DataResult.Success -> {
            val now = clock.nowMillis()
            HistoryFeed.Loaded(
                result.data.map { entry ->
                    HistoryItem(
                        entry = entry,
                        card = matchCard(entry, dayFormatter.format(entry.finishedAtMillis, now))
                    )
                }
            )
        }

        is DataResult.Error -> HistoryFeed.Failed
    }

    /** HIS-07: the card goes at once; the snackbar offers Undo. A failure brings it back. */
    private fun delete(id: MatchId) {
        if (id in screen.value.deleting) return
        screen.update { it.copy(deleting = it.deleting + id) }
        viewModelScope.launch {
            when (val result = deleteMatch(id)) {
                is DataResult.Success -> result.data?.let { match ->
                    lastDeleted = match
                    screen.update { it.copy(pendingUndo = id) }
                }

                is DataResult.Error -> {
                    screen.update { it.copy(deleting = it.deleting - id) }
                    effectChannel.send(snackbar(R.string.history_delete_failed))
                }
            }
        }
    }

    /** Puts the last deleted match back, with its id and finish time, so it returns in place. */
    private fun undoDelete(id: MatchId) {
        val match = lastDeleted?.takeIf { it.id == id } ?: return
        lastDeleted = null
        screen.update { it.copy(pendingUndo = null) }
        viewModelScope.launch {
            when (restoreMatch(match)) {
                is DataResult.Success -> screen.update { it.copy(deleting = it.deleting - id) }
                is DataResult.Error -> effectChannel.send(snackbar(R.string.history_restore_failed))
            }
        }
    }

    /** The Undo message closed on its own: that deletion is final. */
    private fun undoExpired(id: MatchId) {
        if (screen.value.pendingUndo != id) return
        lastDeleted = null
        screen.update { it.copy(pendingUndo = null) }
    }

    /** HIS-06: only after "Delete all" in the dialog, and only once. */
    private fun clearHistory() {
        if (screen.value.dialog != HistoryDialog.ConfirmClear) return
        screen.update { it.copy(dialog = null) }
        viewModelScope.launch {
            when (clearMatchHistory()) {
                // The next saved match starts a list with no search left over.
                is DataResult.Success -> showAllMatches()

                is DataResult.Error -> effectChannel.send(snackbar(R.string.history_clear_failed))
            }
        }
    }

    private fun changeSearch(text: String) {
        savedStateHandle[KEY_SEARCH] = TeamNameRules.truncate(text, MAX_SEARCH_LENGTH)
    }

    private fun showAllMatches() {
        savedStateHandle[KEY_SEARCH] = ""
        savedStateHandle[KEY_TEAM] = null
    }

    private fun onTabSelected(tab: AppTab) {
        when (tab) {
            AppTab.SETUP -> send(HistoryEffect.NavigateToSetup)

            AppTab.LIVE -> {
                val active = activeMatchId.value
                if (active == null) {
                    showSnackbar(R.string.tab_live_none)
                } else {
                    send(HistoryEffect.NavigateToScorepad(active.value))
                }
            }

            AppTab.SUMMARY -> openLatestSummary()

            AppTab.HISTORY -> Unit
        }
    }

    /** The Summary tab: the match that finished most recently. */
    private fun openLatestSummary() {
        viewModelScope.launch {
            val effect = when (val latest = findLatestFinishedMatch()) {
                is DataResult.Success ->
                    latest.data
                        ?.let { HistoryEffect.NavigateToSummary(it.value) }
                        ?: snackbar(R.string.tab_summary_none)

                is DataResult.Error -> snackbar(R.string.tab_summary_failed)
            }
            effectChannel.send(effect)
        }
    }

    private fun send(effect: HistoryEffect) {
        viewModelScope.launch { effectChannel.send(effect) }
    }

    private fun showSnackbar(@StringRes message: Int) = send(snackbar(message))

    private fun snackbar(@StringRes message: Int): HistoryEffect =
        HistoryEffect.ShowSnackbar(UiText.StringResource(message))

    internal companion object {
        const val KEY_SEARCH = "history_search"
        const val KEY_TEAM = "history_team"
        private const val FIRST_READ = 0
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        /**
         * Twice the longest team name: room for stray spaces, and never a huge pasted text in the
         * state Android saves for the screen.
         */
        private const val MAX_SEARCH_LENGTH = CricketConstants.MAX_TEAM_NAME_LENGTH * 2
    }
}
