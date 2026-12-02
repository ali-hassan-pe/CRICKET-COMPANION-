package com.gullycricket.feature.history

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.gullycricket.R
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.MatchDayFormatter
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.common.DataResult
import com.gullycricket.domain.history.ClearMatchHistoryUseCase
import com.gullycricket.domain.history.CompletedMatch
import com.gullycricket.domain.history.CompletedMatchRemover
import com.gullycricket.domain.history.DeleteMatchUseCase
import com.gullycricket.domain.history.ObserveMatchHistoryUseCase
import com.gullycricket.domain.history.RestoreMatchUseCase
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.ObserveActiveMatchUseCase
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.summary.FindLatestFinishedMatchUseCase
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.FakeClock
import com.gullycricket.testing.FakeCompletedMatchRepository
import com.gullycricket.testing.MainDispatcherRule
import com.gullycricket.testing.completed
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The spec's ViewModel tests, plus swipe to delete with Undo, the search and the tabs. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun finished(teamOne: String, teamTwo: String) = matchSettings(
        teamOneName = teamOne,
        teamTwoName = teamTwo,
        oversPerInnings = 1,
        playersPerSide = 4
    ).script().repeat(6, Runs(1)).startChase().bowl(Runs(6), Runs(1))

    private val oldest = finished("Gully Kings", "Street Tigers").completed("match-1", 1_000L)
    private val middle = finished("Red Devils", "Gully Kings").completed("match-2", 2_000L)
    private val newest = finished("Street Tigers", "Red Devils").completed("match-3", 3_000L)

    private var history = FakeCompletedMatchRepository(middle, oldest, newest)
    private val active = FakeActiveMatchRepository()
    private val clock = FakeClock()
    private val formatter = MatchDayFormatter { millis, now ->
        UiText.Dynamic("$millis seen at $now")
    }
    private val effects = mutableListOf<HistoryEffect>()

    private fun createViewModel(
        handle: SavedStateHandle = SavedStateHandle(),
        remover: CompletedMatchRemover = history
    ) = HistoryViewModel(
        savedStateHandle = handle,
        observeMatchHistory = ObserveMatchHistoryUseCase(history),
        deleteMatch = DeleteMatchUseCase(history, remover),
        restoreMatch = RestoreMatchUseCase(history),
        clearMatchHistory = ClearMatchHistoryUseCase(history),
        findLatestFinishedMatch = FindLatestFinishedMatchUseCase(history),
        dayFormatter = formatter,
        clock = clock,
        defaultDispatcher = mainDispatcherRule.testDispatcher,
        observeActiveMatch = ObserveActiveMatchUseCase(active)
    )

    /** Keeps the state flow running and records every effect, as the screen would. */
    private fun TestScope.watch(viewModel: HistoryViewModel = createViewModel()): HistoryViewModel {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects += it }
        }
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.tap(viewModel: HistoryViewModel, vararg actions: HistoryAction) {
        actions.forEach(viewModel::onAction)
        advanceUntilIdle()
    }

    private val HistoryViewModel.matches: HistoryUiState.Matches
        get() = uiState.value as HistoryUiState.Matches

    private val HistoryViewModel.shownIds: List<String>
        get() = matches.cards.map { it.id }

    private fun snackbar(id: Int) = HistoryEffect.ShowSnackbar(UiText.StringResource(id))

    private val CompletedMatch.key: String
        get() = id.value

    // Spec: loading, the list, the empty state and live updates

    @Test
    fun `shows loading, then the matches newest first`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(HistoryUiState.Loading, awaitItem())
            val matches = awaitItem() as HistoryUiState.Matches
            assertEquals(listOf("match-3", "match-2", "match-1"), matches.cards.map { it.id })
        }
    }

    @Test
    fun `each card says when its match finished, counted from now`() = runTest {
        val viewModel = watch()

        assertEquals(
            UiText.Dynamic("3000 seen at ${FakeClock.FIXED_TIME_MILLIS}"),
            viewModel.matches.cards.first().finishedAt
        )
    }

    @Test
    fun `shows the empty state when there are no matches`() = runTest {
        history = FakeCompletedMatchRepository()

        val viewModel = watch()

        assertEquals(HistoryUiState.Empty(), viewModel.uiState.value)
    }

    @Test
    fun `the list updates when a match is saved`() = runTest {
        history = FakeCompletedMatchRepository()
        val viewModel = watch()

        history.saveCompletedMatch(oldest)
        advanceUntilIdle()

        assertEquals(listOf("match-1"), viewModel.shownIds)
    }

    // Spec: navigation

    @Test
    fun `tapping a match sends the navigate-to-Summary effect`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.MatchClicked("match-2"))

        assertEquals(listOf(HistoryEffect.NavigateToSummary("match-2")), effects)
    }

    @Test
    fun `Start a match sends the navigate-to-Setup effect`() = runTest {
        history = FakeCompletedMatchRepository()
        val viewModel = watch()

        tap(viewModel, HistoryAction.NewMatchClicked)

        assertEquals(listOf(HistoryEffect.NavigateToSetup), effects)
    }

    // Spec: Clear history

    @Test
    fun `clear history asks first, then empties the list after confirming`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.MenuClicked)
        assertTrue(viewModel.matches.isMenuOpen)

        tap(viewModel, HistoryAction.ClearHistoryClicked)
        assertFalse("The menu closes", viewModel.matches.isMenuOpen)
        assertEquals(HistoryDialogUi.ConfirmClear(matches = 3), viewModel.matches.dialog)
        assertEquals("Nothing is deleted before confirming", 3, history.storedMatches.size)

        tap(viewModel, HistoryAction.ClearConfirmed)

        assertEquals(HistoryUiState.Empty(), viewModel.uiState.value)
        assertTrue(history.storedMatches.isEmpty())
    }

    @Test
    fun `dismissing the clear dialog keeps everything`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.ClearHistoryClicked, HistoryAction.DialogDismissed)

        assertNull(viewModel.matches.dialog)
        assertEquals(3, viewModel.matches.cards.size)
        assertEquals(3, history.storedMatches.size)
    }

    @Test
    fun `confirming without the dialog clears nothing`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.ClearConfirmed)

        assertEquals(3, history.storedMatches.size)
    }

    @Test
    fun `a failed clear shows a message and keeps the matches`() = runTest {
        history.clearError = AppError.Storage
        val viewModel = watch()

        tap(viewModel, HistoryAction.ClearHistoryClicked, HistoryAction.ClearConfirmed)

        assertEquals(listOf(snackbar(R.string.history_clear_failed)), effects)
        assertEquals(3, viewModel.matches.cards.size)
    }

    @Test
    fun `clearing also clears the search, so new matches all show`() = runTest {
        val viewModel = watch()
        tap(
            viewModel,
            HistoryAction.SearchChanged("Devils"),
            HistoryAction.TeamSelected("Red Devils")
        )

        tap(viewModel, HistoryAction.ClearHistoryClicked, HistoryAction.ClearConfirmed)
        history.saveCompletedMatch(oldest)
        advanceUntilIdle()

        assertEquals("", viewModel.matches.search)
        assertEquals(listOf("match-1"), viewModel.shownIds)
    }

    // Spec: errors

    @Test
    fun `a read error shows the error state, and Try again reloads`() = runTest {
        history.historyError = AppError.Storage
        val viewModel = watch()
        assertEquals(HistoryUiState.Error, viewModel.uiState.value)
        val states = mutableListOf<HistoryUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { states += it }
        }

        history.historyError = null
        tap(viewModel, HistoryAction.RetryClicked)

        assertTrue("Loading shows while it reads again: $states", HistoryUiState.Loading in states)
        assertEquals(3, viewModel.matches.cards.size)
    }

    @Test
    fun `Try again does nothing while the list is fine`() = runTest {
        val viewModel = watch()

        viewModel.uiState.test {
            val before = awaitItem()
            viewModel.onAction(HistoryAction.RetryClicked)
            advanceUntilIdle()
            expectNoEvents()
            assertEquals(before, viewModel.uiState.value)
        }
    }

    // HIS-07: swipe to delete, with Undo

    @Test
    fun `deleting a match removes only that match and offers Undo`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.DeleteMatchClicked("match-2"))

        assertEquals(listOf("match-3", "match-1"), viewModel.shownIds)
        assertEquals(listOf(newest, oldest).toSet(), history.storedMatches.toSet())
        assertEquals("match-2", viewModel.uiState.value.pendingUndo)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `a swiped card goes at once, before storage has caught up`() = runTest {
        val slowStorage = SlowRemover(history)
        val viewModel = watch(createViewModel(remover = slowStorage))

        tap(viewModel, HistoryAction.DeleteMatchClicked("match-2"))

        assertEquals(listOf("match-3", "match-1"), viewModel.shownIds)
        assertEquals("Not deleted yet", 3, history.storedMatches.size)
        assertNull("No Undo before it is deleted", viewModel.uiState.value.pendingUndo)

        slowStorage.finish()
        advanceUntilIdle()

        assertEquals(listOf("match-3", "match-1"), viewModel.shownIds)
        assertEquals(2, history.storedMatches.size)
        assertEquals("match-2", viewModel.uiState.value.pendingUndo)
    }

    @Test
    fun `undo restores the deleted match to its place`() = runTest {
        val viewModel = watch()
        tap(viewModel, HistoryAction.DeleteMatchClicked("match-2"))

        tap(viewModel, HistoryAction.UndoDeleteClicked("match-2"))

        assertEquals(listOf("match-3", "match-2", "match-1"), viewModel.shownIds)
        assertTrue(middle in history.storedMatches)
        assertNull("Undo is no longer offered", viewModel.uiState.value.pendingUndo)
    }

    @Test
    fun `when the Undo message closes on its own, the deletion is final`() = runTest {
        val viewModel = watch()
        tap(viewModel, HistoryAction.DeleteMatchClicked("match-2"))

        tap(viewModel, HistoryAction.UndoExpired("match-2"))
        tap(viewModel, HistoryAction.UndoDeleteClicked("match-2"))

        assertNull(viewModel.uiState.value.pendingUndo)
        assertEquals(listOf("match-3", "match-1"), viewModel.shownIds)
        assertTrue(history.savedMatches.isEmpty())
    }

    @Test
    fun `a newer deletion takes over the Undo, and the older message closing changes nothing`() =
        runTest {
            val viewModel = watch()
            tap(
                viewModel,
                HistoryAction.DeleteMatchClicked(middle.key),
                HistoryAction.DeleteMatchClicked(oldest.key)
            )
            assertEquals(oldest.key, viewModel.uiState.value.pendingUndo)

            tap(viewModel, HistoryAction.UndoExpired(middle.key))
            assertEquals(oldest.key, viewModel.uiState.value.pendingUndo)

            tap(viewModel, HistoryAction.UndoDeleteClicked(oldest.key))
            assertEquals(listOf("match-3", "match-1"), viewModel.shownIds)
        }

    @Test
    fun `only the last deleted match can be brought back`() = runTest {
        val viewModel = watch()
        tap(
            viewModel,
            HistoryAction.DeleteMatchClicked(middle.key),
            HistoryAction.DeleteMatchClicked(oldest.key)
        )

        tap(viewModel, HistoryAction.UndoDeleteClicked(middle.key))
        assertEquals(listOf("match-3"), viewModel.shownIds)

        tap(viewModel, HistoryAction.UndoDeleteClicked(oldest.key))
        assertEquals(listOf("match-3", "match-1"), viewModel.shownIds)

        tap(viewModel, HistoryAction.UndoDeleteClicked(oldest.key))
        assertEquals("Undo works once", listOf(oldest), history.savedMatches)
    }

    @Test
    fun `swiping the same card twice deletes it once`() = runTest {
        val viewModel = watch()

        viewModel.onAction(HistoryAction.DeleteMatchClicked("match-2"))
        viewModel.onAction(HistoryAction.DeleteMatchClicked("match-2"))
        advanceUntilIdle()

        assertEquals(listOf(newest, oldest).toSet(), history.storedMatches.toSet())
        assertEquals("match-2", viewModel.uiState.value.pendingUndo)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `a failed delete shows a message and keeps the match`() = runTest {
        history.deleteError = AppError.Storage
        val viewModel = watch()

        tap(viewModel, HistoryAction.DeleteMatchClicked("match-2"))

        assertEquals(listOf(snackbar(R.string.history_delete_failed)), effects)
        assertEquals(listOf("match-3", "match-2", "match-1"), viewModel.shownIds)
        assertEquals(3, history.storedMatches.size)
    }

    @Test
    fun `deleting a match already gone offers no Undo`() = runTest {
        val viewModel = watch()
        history.deleteCompletedMatch(middle.id)

        tap(viewModel, HistoryAction.DeleteMatchClicked("match-2"))

        assertTrue(effects.isEmpty())
        assertEquals(listOf("match-3", "match-1"), viewModel.shownIds)
    }

    @Test
    fun `a failed undo says so`() = runTest {
        val viewModel = watch()
        tap(viewModel, HistoryAction.DeleteMatchClicked("match-2"))
        history.saveError = AppError.Storage

        tap(viewModel, HistoryAction.UndoDeleteClicked("match-2"))

        assertEquals(snackbar(R.string.history_restore_failed), effects.last())
        assertEquals(listOf("match-3", "match-1"), viewModel.shownIds)
    }

    @Test
    fun `deleting the last match shows the empty state, and Undo brings the list back`() = runTest {
        history = FakeCompletedMatchRepository(oldest)
        val viewModel = watch()

        tap(viewModel, HistoryAction.DeleteMatchClicked("match-1"))
        assertEquals(HistoryUiState.Empty(undo = "match-1"), viewModel.uiState.value)

        tap(viewModel, HistoryAction.UndoDeleteClicked("match-1"))
        assertEquals(listOf("match-1"), viewModel.shownIds)
    }

    // The search and team filters

    @Test
    fun `the search narrows the list as the user types`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.SearchChanged("devils"))

        assertEquals("devils", viewModel.matches.search)
        assertEquals(listOf("match-3", "match-2"), viewModel.shownIds)
    }

    @Test
    fun `a very long search is cut short`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.SearchChanged("x".repeat(500)))

        assertEquals(40, viewModel.matches.search.length)
    }

    @Test
    fun `a team filter keeps that team's matches, and All matches shows them all again`() =
        runTest {
            val viewModel = watch()

            tap(viewModel, HistoryAction.TeamSelected("Gully Kings"))
            assertEquals(listOf("match-2", "match-1"), viewModel.shownIds)

            tap(viewModel, HistoryAction.TeamSelected(null))
            assertEquals(3, viewModel.shownIds.size)
        }

    @Test
    fun `Show all matches clears the search and the team filter`() = runTest {
        val viewModel = watch()
        tap(
            viewModel,
            HistoryAction.SearchChanged("Rangers"),
            HistoryAction.TeamSelected("Gully Kings")
        )
        assertTrue(viewModel.matches.cards.isEmpty())

        tap(viewModel, HistoryAction.ShowAllClicked)

        assertEquals("", viewModel.matches.search)
        assertEquals(3, viewModel.shownIds.size)
        assertTrue(viewModel.matches.filters.first().isSelected)
    }

    @Test
    fun `the search and team filter survive the app being closed in the background`() = runTest {
        val handle = SavedStateHandle()
        tap(watch(createViewModel(handle)), HistoryAction.SearchChanged("street"))
        tap(watch(createViewModel(handle)), HistoryAction.TeamSelected("Red Devils"))

        val restored = watch(createViewModel(handle))

        assertEquals("street", restored.matches.search)
        assertEquals(listOf("match-3"), restored.shownIds)
    }

    @Test
    fun `the menu opens and closes`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.MenuClicked, HistoryAction.MenuDismissed)

        assertFalse(viewModel.matches.isMenuOpen)
    }

    // The tabs and the top bar

    @Test
    fun `the Setup tab goes to Setup and the History tab stays`() = runTest {
        val viewModel = watch()

        tap(
            viewModel,
            HistoryAction.TabSelected(AppTab.HISTORY),
            HistoryAction.TabSelected(AppTab.SETUP)
        )

        assertEquals(listOf(HistoryEffect.NavigateToSetup), effects)
    }

    @Test
    fun `the Live tab opens the match in progress, or says there is none`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.TabSelected(AppTab.LIVE))
        active.saveActiveMatch(match("live-match"))
        advanceUntilIdle()
        tap(viewModel, HistoryAction.TabSelected(AppTab.LIVE))

        assertEquals(
            listOf(
                snackbar(R.string.tab_live_none),
                HistoryEffect.NavigateToScorepad("live-match")
            ),
            effects
        )
    }

    @Test
    fun `the Summary tab opens the newest match, or says why it can't`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.TabSelected(AppTab.SUMMARY))
        history.readError = AppError.Storage
        tap(viewModel, HistoryAction.TabSelected(AppTab.SUMMARY))
        history.readError = null
        tap(viewModel, HistoryAction.ClearHistoryClicked, HistoryAction.ClearConfirmed)
        tap(viewModel, HistoryAction.TabSelected(AppTab.SUMMARY))

        assertEquals(
            listOf(
                HistoryEffect.NavigateToSummary("match-3"),
                snackbar(R.string.tab_summary_failed),
                snackbar(R.string.tab_summary_none)
            ),
            effects
        )
    }

    @Test
    fun `the profile button says profiles are coming soon`() = runTest {
        val viewModel = watch()

        tap(viewModel, HistoryAction.ProfileClicked)

        assertEquals(listOf(snackbar(R.string.profile_coming_soon)), effects)
    }

    /** Storage that deletes only when the test says so, to see the screen in between. */
    private class SlowRemover(private val storage: CompletedMatchRemover) : CompletedMatchRemover {
        private val gate = CompletableDeferred<Unit>()

        fun finish() {
            gate.complete(Unit)
        }

        override suspend fun deleteCompletedMatch(id: MatchId): DataResult<Unit> {
            gate.await()
            return storage.deleteCompletedMatch(id)
        }
    }
}
