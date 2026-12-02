package com.gullycricket.feature.summary

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.gullycricket.R
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.MatchTimeFormatter
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.match.MatchId
import com.gullycricket.domain.match.ObserveActiveMatchUseCase
import com.gullycricket.domain.result.ResultCalculator
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.MatchPhase
import com.gullycricket.domain.scoring.ScoringEngine
import com.gullycricket.domain.summary.FinishDetailsCalculator
import com.gullycricket.domain.summary.FinishMatchUseCase
import com.gullycricket.domain.summary.LoadSummaryUseCase
import com.gullycricket.domain.summary.MatchSummaryBuilder
import com.gullycricket.domain.summary.PlayerOfTheMatchPicker
import com.gullycricket.domain.summary.UndoMatchResultUseCase
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.FakeClock
import com.gullycricket.testing.FakeCompletedMatchRepository
import com.gullycricket.testing.MainDispatcherRule
import com.gullycricket.testing.completed
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.collections.immutable.persistentListOf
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

/** The spec's ViewModel tests, plus Undo from the final result and the tabs. */
@OptIn(ExperimentalCoroutinesApi::class)
class SummaryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val engine = ScoringEngine()

    /** One over, 4 a side. Gully Boys make 6; Royal Challengers win with a six and a single. */
    private val settings = matchSettings(oversPerInnings = 1, playersPerSide = 4)
    private val finished = settings.script().repeat(6, Runs(1)).startChase().bowl(Runs(6), Runs(1))
    private val finishedMatch = match(MATCH_ID, settings, finished.events)

    private var active = FakeActiveMatchRepository(finishedMatch)
    private var history = FakeCompletedMatchRepository()
    private val formatter = MatchTimeFormatter { millis -> UiText.Dynamic("time $millis") }
    private val effects = mutableListOf<SummaryEffect>()

    private fun createViewModel(matchId: String? = MATCH_ID): SummaryViewModel {
        val finishMatch = FinishMatchUseCase(
            activeMatchReader = active,
            activeMatchWriter = active,
            completedMatchWriter = history,
            engine = engine,
            resultCalculator = ResultCalculator(),
            clock = FakeClock()
        )
        val builder = MatchSummaryBuilder(
            engine,
            FinishDetailsCalculator(engine),
            PlayerOfTheMatchPicker()
        )
        return SummaryViewModel(
            savedStateHandle = SavedStateHandle(
                matchId?.let { mapOf(SummaryViewModel.MATCH_ID_KEY to it) }.orEmpty()
            ),
            loadSummary = LoadSummaryUseCase(history, finishMatch, active, active, engine, builder),
            undoMatchResult = UndoMatchResultUseCase(history, history, active, active, engine),
            timeFormatter = formatter,
            observeActiveMatch = ObserveActiveMatchUseCase(active)
        )
    }

    /** Keeps the state flow running and records every effect, as the screen would. */
    private fun TestScope.watch(viewModel: SummaryViewModel = createViewModel()): SummaryViewModel {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects += it }
        }
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.tap(viewModel: SummaryViewModel, vararg actions: SummaryAction) {
        actions.forEach(viewModel::onAction)
        advanceUntilIdle()
    }

    private val SummaryViewModel.ready: SummaryUiState.Ready
        get() = uiState.value as SummaryUiState.Ready

    private fun snackbar(id: Int) = SummaryEffect.ShowSnackbar(UiText.StringResource(id))

    // Loading (spec, ViewModel tests)

    @Test
    fun `shows loading, then the result`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(SummaryUiState.Loading, awaitItem())
            val ready = awaitItem() as SummaryUiState.Ready
            assertEquals(
                UiText.PluralResource(
                    R.plurals.summary_won_by_wickets,
                    3,
                    persistentListOf(UiText.Dynamic("Royal Challengers"), 3)
                ),
                ready.result.headline
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the match that just ended is saved once and the unfinished match is cleared`() = runTest {
        val viewModel = watch()

        assertEquals(1, history.savedMatches.size)
        assertNull(active.currentMatch)
        assertEquals(
            UiText.Dynamic("time ${FakeClock.FIXED_TIME_MILLIS}"),
            viewModel.ready.format.finishedAt
        )
    }

    @Test
    fun `a new ViewModel for the same match, as after process death, does not save it again`() =
        runTest {
            watch()
            watch(createViewModel())

            assertEquals(1, history.savedMatches.size)
            assertEquals(1, history.storedMatches.size)
        }

    @Test
    fun `a match opened from history is shown without saving`() = runTest {
        history = FakeCompletedMatchRepository(finished.completed(MATCH_ID))
        active = FakeActiveMatchRepository()

        val viewModel = watch()

        assertTrue(viewModel.uiState.value is SummaryUiState.Ready)
        assertTrue(history.savedMatches.isEmpty())
    }

    // SUM-10

    @Test
    fun `shows the error when saving fails, and Try again loads again`() = runTest {
        history.saveError = AppError.Storage
        val viewModel = watch()

        assertEquals(
            SummaryUiState.Error(UiText.StringResource(R.string.summary_error_not_saved), true),
            viewModel.uiState.value
        )
        assertEquals(finishedMatch, active.currentMatch)

        history.saveError = null
        tap(viewModel, SummaryAction.RetryClicked)

        assertTrue(viewModel.uiState.value is SummaryUiState.Ready)
        assertEquals(1, history.storedMatches.size)
        assertNull(active.currentMatch)
    }

    @Test
    fun `Try again does nothing while the result is showing`() = runTest {
        val viewModel = watch()

        tap(viewModel, SummaryAction.RetryClicked)

        assertEquals(1, history.savedMatches.size)
        assertTrue(viewModel.uiState.value is SummaryUiState.Ready)
    }

    @Test
    fun `a match that is not finished, or no match id, is not found`() = runTest {
        active = FakeActiveMatchRepository(
            match(MATCH_ID, settings, settings.script().bowl(Runs(4)).events)
        )
        val notFinished = watch()
        val noId = watch(createViewModel(matchId = null))

        val notFound =
            SummaryUiState.Error(UiText.StringResource(R.string.summary_error_not_found), false)
        assertEquals(notFound, notFinished.uiState.value)
        assertEquals(notFound, noId.uiState.value)
    }

    // SUM-08

    @Test
    fun `New match and Back to setup go to Setup`() = runTest {
        val viewModel = watch()

        tap(viewModel, SummaryAction.NewMatchClicked, SummaryAction.BackToSetupClicked)

        assertEquals(
            listOf(SummaryEffect.NavigateToSetup, SummaryEffect.NavigateToSetup),
            effects
        )
    }

    // Undo from the final result (guidelines §7.4)

    @Test
    fun `Undo asks first, and cancelling keeps the result`() = runTest {
        val viewModel = watch()
        assertTrue(viewModel.ready.canUndo)

        tap(viewModel, SummaryAction.UndoClicked)
        assertEquals(SummaryDialogUi.ConfirmUndo, viewModel.ready.dialog)

        tap(viewModel, SummaryAction.DialogDismissed)
        assertNull(viewModel.ready.dialog)
        assertEquals(1, history.storedMatches.size)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `confirming Undo removes the result and reopens the match on the scorepad`() = runTest {
        val viewModel = watch()

        tap(viewModel, SummaryAction.UndoClicked, SummaryAction.UndoConfirmed)

        assertEquals(listOf(SummaryEffect.NavigateToScorepad(MATCH_ID)), effects)
        assertTrue(history.storedMatches.isEmpty())
        val reopened = active.currentMatch
        assertEquals(finished.events.dropLast(1), reopened?.events)
        assertEquals(
            MatchPhase.SECOND_INNINGS,
            engine.replay(settings, reopened?.events.orEmpty()).phase
        )
        // We are leaving, so the button stays busy.
        assertTrue(viewModel.ready.isUndoing)
    }

    @Test
    fun `a failed Undo says so and keeps the result`() = runTest {
        val viewModel = watch()
        history.deleteError = AppError.Storage

        tap(viewModel, SummaryAction.UndoClicked, SummaryAction.UndoConfirmed)

        assertEquals(listOf(snackbar(R.string.summary_undo_failed)), effects)
        assertFalse(viewModel.ready.isUndoing)
        assertEquals(1, history.storedMatches.size)
        assertNull(active.currentMatch)
    }

    @Test
    fun `Undo is not offered while a different match is being played`() = runTest {
        history = FakeCompletedMatchRepository(finished.completed(MATCH_ID))
        active = FakeActiveMatchRepository(match("other-match", settings))
        val viewModel = watch()

        assertFalse(viewModel.ready.canUndo)
        tap(viewModel, SummaryAction.UndoClicked, SummaryAction.UndoConfirmed)

        assertNull(viewModel.ready.dialog)
        assertTrue(effects.isEmpty())
        assertEquals(1, history.storedMatches.size)
        assertEquals("other-match", active.currentMatch?.id?.value)
    }

    @Test
    fun `Undo refused because a match started meanwhile says why`() = runTest {
        val viewModel = watch()
        tap(viewModel, SummaryAction.UndoClicked)
        // Another match starts while the dialog is open.
        active.saveActiveMatch(match("other-match", settings))
        advanceUntilIdle()

        tap(viewModel, SummaryAction.UndoConfirmed)

        assertNull(viewModel.ready.dialog)
        assertEquals(listOf(snackbar(R.string.summary_undo_blocked)), effects)
        assertEquals("other-match", active.currentMatch?.id?.value)
        assertEquals(1, history.storedMatches.size)
    }

    @Test
    fun `a confirm without the dialog open, like a second tap, does nothing`() = runTest {
        val viewModel = watch()

        tap(viewModel, SummaryAction.UndoConfirmed)

        assertTrue(effects.isEmpty())
        assertEquals(1, history.storedMatches.size)
    }

    @Test
    fun `Undo of a result no longer in history says it failed`() = runTest {
        val viewModel = watch()
        // The match in history disappears, as if History deleted it meanwhile.
        history.deleteCompletedMatch(MatchId(MATCH_ID))

        tap(viewModel, SummaryAction.UndoClicked, SummaryAction.UndoConfirmed)

        assertEquals(listOf(snackbar(R.string.summary_undo_failed)), effects)
    }

    // Top bar and tabs

    @Test
    fun `the profile button says profiles are coming soon`() = runTest {
        val viewModel = watch()

        tap(viewModel, SummaryAction.ProfileClicked)

        assertEquals(listOf(snackbar(R.string.profile_coming_soon)), effects)
    }

    @Test
    fun `the tabs go to Setup and History, and stay on Summary`() = runTest {
        val viewModel = watch()

        tap(
            viewModel,
            SummaryAction.TabSelected(AppTab.SETUP),
            SummaryAction.TabSelected(AppTab.SUMMARY),
            SummaryAction.TabSelected(AppTab.HISTORY)
        )

        assertEquals(
            listOf(SummaryEffect.NavigateToSetup, SummaryEffect.NavigateToHistory),
            effects
        )
    }

    @Test
    fun `the Match history button opens Match History`() = runTest {
        val viewModel = watch()

        tap(viewModel, SummaryAction.HistoryClicked)

        assertEquals(listOf(SummaryEffect.NavigateToHistory), effects)
    }

    @Test
    fun `the Live tab opens the match in progress, or says there is none`() = runTest {
        val viewModel = watch()

        tap(viewModel, SummaryAction.TabSelected(AppTab.LIVE))
        active.saveActiveMatch(match("next-match", settings))
        advanceUntilIdle()
        tap(viewModel, SummaryAction.TabSelected(AppTab.LIVE))

        assertEquals(
            listOf(
                snackbar(R.string.tab_live_none),
                SummaryEffect.NavigateToScorepad("next-match")
            ),
            effects
        )
    }

    @Test
    fun `while the unfinished match can't be read, Undo and Live hold back`() = runTest {
        history = FakeCompletedMatchRepository(finished.completed(MATCH_ID))
        active = FakeActiveMatchRepository()
        active.readError = AppError.Storage
        val viewModel = watch()

        assertFalse(viewModel.ready.canUndo)
        tap(viewModel, SummaryAction.TabSelected(AppTab.LIVE))
        assertEquals(listOf(snackbar(R.string.tab_live_none)), effects)
    }

    private companion object {
        const val MATCH_ID = "match-1"
    }
}
