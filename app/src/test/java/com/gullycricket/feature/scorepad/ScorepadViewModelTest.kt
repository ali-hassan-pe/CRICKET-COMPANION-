package com.gullycricket.feature.scorepad

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.gullycricket.R
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.match.DiscardActiveMatchUseCase
import com.gullycricket.domain.scoring.BatterEnd
import com.gullycricket.domain.scoring.Dismissal
import com.gullycricket.domain.scoring.LoadMatchUseCase
import com.gullycricket.domain.scoring.MatchEvent
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.scoring.RecordEventUseCase
import com.gullycricket.domain.scoring.ScoringEngine
import com.gullycricket.domain.scoring.UndoLastEventUseCase
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.MainDispatcherRule
import com.gullycricket.testing.MatchScript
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

/** The spec's ViewModel tests, plus the picks the batter and bowler details need. */
@OptIn(ExperimentalCoroutinesApi::class)
class ScorepadViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val engine = ScoringEngine()

    /** 2 overs, 4 a side: all out at 3 wickets, 12 balls an innings. */
    private val settings = matchSettings(
        oversPerInnings = 2,
        playersPerSide = 4,
        teamOnePlayers = listOf("Sameer", "Ali", "", "Bilal")
    )

    private var repository = FakeActiveMatchRepository()
    private val effects = mutableListOf<ScorepadEffect>()

    private fun createViewModel(matchId: String? = MATCH_ID) = ScorepadViewModel(
        savedStateHandle = SavedStateHandle(
            matchId?.let { mapOf(ScorepadViewModel.MATCH_ID_KEY to it) }.orEmpty()
        ),
        loadMatch = LoadMatchUseCase(repository, engine),
        recordEvent = RecordEventUseCase(engine, repository),
        undoLastEvent = UndoLastEventUseCase(engine, repository),
        discardActiveMatch = DiscardActiveMatchUseCase(repository)
    )

    /** Saves a match with [script]'s events, opens it on the scorepad and lets it load. */
    private fun TestScope.open(script: MatchScript = settings.script()): ScorepadViewModel {
        repository = FakeActiveMatchRepository(match(MATCH_ID, script.settings, script.events))
        return watch(createViewModel())
    }

    /** Keeps the state flow running and records every effect, as the screen would. */
    private fun TestScope.watch(viewModel: ScorepadViewModel): ScorepadViewModel {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effects.collect { effects += it }
        }
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.tap(viewModel: ScorepadViewModel, vararg actions: ScorepadAction) {
        actions.forEach(viewModel::onAction)
        advanceUntilIdle()
    }

    private val ScorepadViewModel.ready: ScorepadUiState.Ready
        get() = uiState.value as ScorepadUiState.Ready

    private val savedEvents: List<MatchEvent>
        get() = repository.currentMatch?.events.orEmpty()

    private fun snackbar(id: Int) = ScorepadEffect.ShowSnackbar(UiText.StringResource(id))

    /** Openers and bowler picked: the keypad is showing. */
    private fun readyScript(): MatchScript = settings.script().makePicks()

    // Loading

    @Test
    fun `shows loading, then the current score`() = runTest {
        repository = FakeActiveMatchRepository(
            match(MATCH_ID, settings, readyScript().bowl(Runs(4), Runs(2)).events)
        )
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(ScorepadUiState.Loading, awaitItem())
            val ready = awaitItem() as ScorepadUiState.Ready
            assertEquals(6, ready.scoreboard.runs)
            assertEquals(0, ready.scoreboard.wickets)
        }
    }

    @Test
    fun `shows an error when the match does not exist`() = runTest {
        repository = FakeActiveMatchRepository(match("another-match", settings))
        val viewModel = watch(createViewModel())

        assertEquals(
            ScorepadUiState.Error(UiText.StringResource(R.string.scorepad_error_not_found)),
            viewModel.uiState.value
        )
    }

    @Test
    fun `shows an error when no match id was given`() = runTest {
        val viewModel = watch(createViewModel(matchId = null))

        assertTrue(viewModel.uiState.value is ScorepadUiState.Error)
    }

    @Test
    fun `a storage error while loading says so, and Back to setup goes back`() = runTest {
        repository = FakeActiveMatchRepository(match(MATCH_ID, settings))
        repository.readError = AppError.Storage
        val viewModel = watch(createViewModel())

        assertEquals(
            ScorepadUiState.Error(UiText.StringResource(R.string.scorepad_error_storage)),
            viewModel.uiState.value
        )
        tap(viewModel, ScorepadAction.BackToSetupClicked)
        assertEquals(listOf(ScorepadEffect.NavigateToSetup), effects)
    }

    @Test
    fun `reopening the scorepad shows the saved score, as after a rotation or process death`() =
        runTest {
            val first = open(readyScript())
            tap(first, ScorepadAction.RunsClicked(4), ScorepadAction.WideClicked)

            val reopened = watch(createViewModel())

            assertEquals(5, reopened.ready.scoreboard.runs)
            assertEquals(first.ready.scoreboard, reopened.ready.scoreboard)
        }

    // Scoring

    @Test
    fun `tapping 4 changes the score to 4 for 0`() = runTest {
        val viewModel = open(readyScript())

        tap(viewModel, ScorepadAction.RunsClicked(4))

        assertEquals(4, viewModel.ready.scoreboard.runs)
        assertEquals(0, viewModel.ready.scoreboard.wickets)
        assertEquals(Runs(4), savedEvents.last())
    }

    @Test
    fun `a wide adds a run and does not change the overs`() = runTest {
        val viewModel = open(readyScript().bowl(Runs(1)))
        val oversBefore = viewModel.ready.scoreboard.overs

        tap(viewModel, ScorepadAction.WideClicked)

        assertEquals(2, viewModel.ready.scoreboard.runs)
        assertEquals(oversBefore, viewModel.ready.scoreboard.overs)
    }

    @Test
    fun `a no ball adds a run`() = runTest {
        val viewModel = open(readyScript())

        tap(viewModel, ScorepadAction.NoBallClicked)

        assertEquals(1, viewModel.ready.scoreboard.runs)
        assertEquals(MatchEvent.NoBall, savedEvents.last())
    }

    @Test
    fun `every tap is saved straight away`() = runTest {
        val viewModel = open(readyScript())
        val before = repository.savedMatches.size

        tap(viewModel, ScorepadAction.RunsClicked(1))
        assertEquals(before + 1, repository.savedMatches.size)

        tap(viewModel, ScorepadAction.RunsClicked(6))
        assertEquals(before + 2, repository.savedMatches.size)
    }

    @Test
    fun `two fast taps are both recorded, in order, even while a save is running`() = runTest {
        val viewModel = open(readyScript())
        repository.saveDelayMillis = SLOW_SAVE_MILLIS

        viewModel.onAction(ScorepadAction.RunsClicked(1))
        viewModel.onAction(ScorepadAction.RunsClicked(4))
        advanceUntilIdle()

        assertEquals(listOf(Runs(1), Runs(4)), savedEvents.takeLast(2))
        assertEquals(5, viewModel.ready.scoreboard.runs)
    }

    @Test
    fun `a failed save shows a snackbar and keeps the old score`() = runTest {
        val viewModel = open(readyScript().bowl(Runs(2)))
        repository.saveError = AppError.Storage

        tap(viewModel, ScorepadAction.RunsClicked(4))

        assertEquals(listOf(snackbar(R.string.scorepad_save_failed)), effects)
        assertEquals(2, viewModel.ready.scoreboard.runs)
    }

    // Undo (SCO-05)

    @Test
    fun `undo restores the previous score`() = runTest {
        val viewModel = open(readyScript().bowl(Runs(2)))

        tap(viewModel, ScorepadAction.RunsClicked(6), ScorepadAction.UndoClicked)

        assertEquals(2, viewModel.ready.scoreboard.runs)
        assertEquals(
            UiText.StringResource(
                R.string.scorepad_status_undone,
                persistentListOf(
                    UiText.StringResource(R.string.scorepad_overs, persistentListOf(0, 2))
                )
            ),
            viewModel.ready.status
        )
    }

    @Test
    fun `undo is unavailable with nothing recorded`() = runTest {
        val viewModel = open()

        assertFalse(viewModel.ready.canUndo)
        tap(viewModel, ScorepadAction.UndoClicked)
        assertTrue(repository.savedMatches.isEmpty())
    }

    @Test
    fun `a failed undo shows a snackbar and keeps the score`() = runTest {
        val viewModel = open(readyScript().bowl(Runs(4)))
        repository.saveError = AppError.Storage

        tap(viewModel, ScorepadAction.UndoClicked)

        assertEquals(4, viewModel.ready.scoreboard.runs)
        assertEquals(listOf(snackbar(R.string.scorepad_save_failed)), effects)
    }

    // Picking players

    @Test
    fun `the openers are picked one after the other, and Back undoes the first pick`() = runTest {
        val viewModel = open()
        assertEquals(PlayerPick.STRIKER, (viewModel.ready.deck as DeckUi.PickPlayer).pick)

        tap(viewModel, ScorepadAction.PlayerPicked(PlayerPick.STRIKER, 2))
        val second = viewModel.ready.deck as DeckUi.PickPlayer
        assertEquals(PlayerPick.NON_STRIKER, second.pick)
        assertFalse(second.options.any { it.player == 2 })

        tap(viewModel, ScorepadAction.PickCancelled)
        assertEquals(PlayerPick.STRIKER, (viewModel.ready.deck as DeckUi.PickPlayer).pick)

        tap(
            viewModel,
            ScorepadAction.PlayerPicked(PlayerPick.STRIKER, 2),
            ScorepadAction.PlayerPicked(PlayerPick.NON_STRIKER, 0)
        )
        assertEquals(MatchEvent.OpenersChosen(striker = 2, nonStriker = 0), savedEvents.last())
        assertEquals(PlayerPick.BOWLER, (viewModel.ready.deck as DeckUi.PickPlayer).pick)
    }

    @Test
    fun `a tap meant for an earlier picker is ignored`() = runTest {
        val viewModel = open()

        tap(
            viewModel,
            ScorepadAction.PlayerPicked(PlayerPick.STRIKER, 0),
            ScorepadAction.PlayerPicked(PlayerPick.STRIKER, 1)
        )

        val deck = viewModel.ready.deck as DeckUi.PickPlayer
        assertEquals(PlayerPick.NON_STRIKER, deck.pick)
        assertTrue(savedEvents.isEmpty())
    }

    @Test
    fun `after the sixth ball the next bowler is picked, and last over's bowler can't be`() =
        runTest {
            val viewModel = open(readyScript().repeat(5, Runs(0)))

            tap(viewModel, ScorepadAction.RunsClicked(1))

            val deck = viewModel.ready.deck as DeckUi.PickPlayer
            assertEquals(PlayerPick.BOWLER, deck.pick)
            assertFalse(deck.options.first { it.player == 0 }.enabled)

            tap(viewModel, ScorepadAction.PlayerPicked(PlayerPick.BOWLER, 3))
            assertEquals(MatchEvent.BowlerChosen(3), savedEvents.last())
            assertEquals(DeckUi.Keypad, viewModel.ready.deck)
        }

    @Test
    fun `keypad taps are ignored while a pick is due`() = runTest {
        val viewModel = open(readyScript().repeat(6, Runs(0)))
        val saved = repository.savedMatches.size

        tap(viewModel, ScorepadAction.RunsClicked(4), ScorepadAction.WideClicked)

        assertEquals(saved, repository.savedMatches.size)
        assertEquals(0, viewModel.ready.scoreboard.runs)
    }

    @Test
    fun `wicket asks how the batter was out, then who comes in`() = runTest {
        val viewModel = open(readyScript())

        tap(viewModel, ScorepadAction.WicketClicked)
        assertEquals(DeckUi.PickDismissal, viewModel.ready.deck)

        tap(viewModel, ScorepadAction.DismissalChosen(Dismissal.CAUGHT))
        assertEquals(MatchEvent.Wicket(Dismissal.CAUGHT), savedEvents.last())
        assertEquals(1, viewModel.ready.scoreboard.wickets)
        val deck = viewModel.ready.deck as DeckUi.PickPlayer
        assertEquals(PlayerPick.NEW_BATTER, deck.pick)
        assertEquals(listOf(2, 3), deck.options.map { it.player })

        tap(viewModel, ScorepadAction.PlayerPicked(PlayerPick.NEW_BATTER, 3))
        assertEquals(DeckUi.Keypad, viewModel.ready.deck)
    }

    @Test
    fun `a run out asks which batter was out`() = runTest {
        val viewModel = open(readyScript())

        tap(
            viewModel,
            ScorepadAction.WicketClicked,
            ScorepadAction.DismissalChosen(Dismissal.RUN_OUT)
        )
        assertTrue(viewModel.ready.deck is DeckUi.PickRunOutBatter)

        tap(viewModel, ScorepadAction.RunOutBatterChosen(BatterEnd.NON_STRIKER))
        assertEquals(
            MatchEvent.Wicket(Dismissal.RUN_OUT, BatterEnd.NON_STRIKER),
            savedEvents.last()
        )
    }

    @Test
    fun `cancel closes the dismissal picker without recording anything`() = runTest {
        val viewModel = open(readyScript())
        val saved = repository.savedMatches.size

        tap(viewModel, ScorepadAction.WicketClicked, ScorepadAction.PickCancelled)

        assertEquals(DeckUi.Keypad, viewModel.ready.deck)
        assertEquals(saved, repository.savedMatches.size)
    }

    @Test
    fun `byes are picked from 1 to 4 and count as a ball`() = runTest {
        val viewModel = open(readyScript())

        tap(viewModel, ScorepadAction.ByesClicked)
        assertEquals(DeckUi.PickByes, viewModel.ready.deck)

        tap(viewModel, ScorepadAction.ByesChosen(3))
        assertEquals(MatchEvent.Byes(3), savedEvents.last())
        assertEquals(3, viewModel.ready.scoreboard.runs)
        assertEquals(DeckUi.Keypad, viewModel.ready.deck)
    }

    @Test
    fun `a byes choice without the byes picker open is ignored`() = runTest {
        val viewModel = open(readyScript())

        tap(viewModel, ScorepadAction.ByesChosen(2))

        assertEquals(0, viewModel.ready.scoreboard.runs)
    }

    // Menu (SCO-08)

    @Test
    fun `end innings and quit ask for confirmation first`() = runTest {
        val viewModel = open(readyScript().bowl(Runs(1)))
        val saved = repository.savedMatches.size

        tap(viewModel, ScorepadAction.MenuClicked)
        assertTrue(viewModel.ready.menu.isOpen)

        tap(viewModel, ScorepadAction.EndInningsClicked)
        assertFalse(viewModel.ready.menu.isOpen)
        assertTrue(viewModel.ready.dialog is ScorepadDialogUi.ConfirmEndInnings)
        assertEquals(saved, repository.savedMatches.size)

        tap(viewModel, ScorepadAction.DialogDismissed, ScorepadAction.QuitClicked)
        assertEquals(ScorepadDialogUi.ConfirmQuit, viewModel.ready.dialog)
        assertEquals(0, repository.clearRequests)
        assertEquals(DeckUi.Keypad, viewModel.ready.deck)
    }

    @Test
    fun `confirming end innings shows the innings break`() = runTest {
        val viewModel = open(readyScript().bowl(Runs(4)))

        tap(viewModel, ScorepadAction.EndInningsClicked, ScorepadAction.EndInningsConfirmed)

        assertNull(viewModel.ready.dialog)
        assertTrue(viewModel.ready.deck is DeckUi.InningsBreak)
        assertEquals(MatchEvent.EndInnings, savedEvents.last())
    }

    @Test
    fun `confirming quit deletes the match and goes back to setup`() = runTest {
        val viewModel = open(readyScript().bowl(Runs(4)))

        tap(viewModel, ScorepadAction.QuitClicked, ScorepadAction.QuitConfirmed)

        assertNull(repository.currentMatch)
        assertEquals(listOf(ScorepadEffect.NavigateToSetup), effects)
    }

    @Test
    fun `a failed quit keeps the match and says so`() = runTest {
        val viewModel = open(readyScript())
        repository.clearError = AppError.Storage

        tap(viewModel, ScorepadAction.QuitClicked, ScorepadAction.QuitConfirmed)

        assertEquals(listOf(snackbar(R.string.scorepad_quit_failed)), effects)
    }

    @Test
    fun `swap batters from the menu changes the striker`() = runTest {
        val viewModel = open(readyScript())

        tap(viewModel, ScorepadAction.MenuClicked, ScorepadAction.SwapStrikeClicked)

        assertEquals(MatchEvent.SwapStrike, savedEvents.last())
        assertFalse(viewModel.ready.menu.isOpen)
    }

    @Test
    fun `a second swap tap while the menu closes swaps only once`() = runTest {
        val viewModel = open(readyScript())

        tap(
            viewModel,
            ScorepadAction.MenuClicked,
            ScorepadAction.SwapStrikeClicked,
            ScorepadAction.SwapStrikeClicked
        )

        assertEquals(1, savedEvents.count { it == MatchEvent.SwapStrike })
    }

    @Test
    fun `closing the menu without choosing changes nothing`() = runTest {
        val viewModel = open(readyScript())
        val before = savedEvents

        tap(viewModel, ScorepadAction.MenuClicked, ScorepadAction.MenuDismissed)

        assertFalse(viewModel.ready.menu.isOpen)
        assertEquals(before, savedEvents)
    }

    // Innings break and the end of the match (SCO-06, SCO-07)

    @Test
    fun `start second innings switches the batting team and asks for openers`() = runTest {
        val viewModel = open(readyScript().bowl(Runs(6)).record(MatchEvent.EndInnings))

        tap(viewModel, ScorepadAction.StartSecondInningsClicked)

        assertEquals(MatchEvent.StartSecondInnings, savedEvents.last())
        assertEquals(PlayerPick.STRIKER, (viewModel.ready.deck as DeckUi.PickPlayer).pick)
        assertEquals(settings.battingFirst.opponent, viewModel.ready.header.battingSide)
    }

    @Test
    fun `finishing the second innings opens the summary`() = runTest {
        val viewModel = open(readyScript().bowl(Runs(1)).startChase())

        tap(viewModel, ScorepadAction.RunsClicked(2))

        assertEquals(listOf(ScorepadEffect.NavigateToSummary(MATCH_ID)), effects)
        assertEquals(DeckUi.MatchOver, viewModel.ready.deck)
    }

    @Test
    fun `a finished match opens the summary as soon as it loads`() = runTest {
        open(readyScript().bowl(Runs(1)).startChase().bowl(Runs(4)))

        assertEquals(listOf(ScorepadEffect.NavigateToSummary(MATCH_ID)), effects)
    }

    @Test
    fun `when the match is over, its panel button and the summary tab open the summary`() =
        runTest {
            val viewModel = open(readyScript().bowl(Runs(1)).startChase().bowl(Runs(4)))
            effects.clear()

            tap(
                viewModel,
                ScorepadAction.ViewSummaryClicked,
                ScorepadAction.TabSelected(AppTab.SUMMARY)
            )

            assertEquals(
                listOf(
                    ScorepadEffect.NavigateToSummary(MATCH_ID),
                    ScorepadEffect.NavigateToSummary(MATCH_ID)
                ),
                effects
            )
        }

    @Test
    fun `while the match is on, the summary button does nothing`() = runTest {
        val viewModel = open(readyScript())

        tap(viewModel, ScorepadAction.ViewSummaryClicked)

        assertTrue(effects.isEmpty())
    }

    // Top bar and tabs

    @Test
    fun `the setup and history tabs open their screens and the others explain themselves`() =
        runTest {
            val viewModel = open(readyScript())

            tap(
                viewModel,
                ScorepadAction.TabSelected(AppTab.LIVE),
                ScorepadAction.TabSelected(AppTab.SUMMARY),
                ScorepadAction.TabSelected(AppTab.HISTORY),
                ScorepadAction.ProfileClicked,
                ScorepadAction.TabSelected(AppTab.SETUP)
            )

            assertEquals(
                listOf(
                    snackbar(R.string.tab_summary_after_match),
                    ScorepadEffect.NavigateToHistory,
                    snackbar(R.string.profile_coming_soon),
                    ScorepadEffect.NavigateToSetup
                ),
                effects
            )
        }

    private companion object {
        const val MATCH_ID = "match-1"
        const val SLOW_SAVE_MILLIS = 300L
    }
}
