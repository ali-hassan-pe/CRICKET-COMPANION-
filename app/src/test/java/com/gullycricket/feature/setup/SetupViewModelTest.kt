package com.gullycricket.feature.setup

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.gullycricket.R
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.UiText
import com.gullycricket.domain.common.AppError
import com.gullycricket.domain.match.DiscardActiveMatchUseCase
import com.gullycricket.domain.match.ObserveActiveMatchUseCase
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.domain.scoring.MatchEvent.Runs
import com.gullycricket.domain.setup.CoinFace
import com.gullycricket.domain.setup.CreateMatchUseCase
import com.gullycricket.domain.setup.DecideBattingFirstUseCase
import com.gullycricket.domain.setup.MatchSetupValidator
import com.gullycricket.domain.setup.TossCoinUseCase
import com.gullycricket.domain.setup.TossDecision
import com.gullycricket.domain.summary.FindLatestFinishedMatchUseCase
import com.gullycricket.testing.FakeActiveMatchRepository
import com.gullycricket.testing.FakeCoinTosser
import com.gullycricket.testing.FakeCompletedMatchRepository
import com.gullycricket.testing.FakeMatchIdGenerator
import com.gullycricket.testing.MainDispatcherRule
import com.gullycricket.testing.completed
import com.gullycricket.testing.match
import com.gullycricket.testing.matchSettings
import com.gullycricket.testing.script
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SetupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeActiveMatchRepository()
    private var history = FakeCompletedMatchRepository()
    private val coinTosser = FakeCoinTosser()
    private val validator = MatchSetupValidator()

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        SetupViewModel(
            savedStateHandle = savedStateHandle,
            validator = validator,
            createMatch = CreateMatchUseCase(validator, repository, FakeMatchIdGenerator()),
            tossCoin = TossCoinUseCase(coinTosser),
            decideBattingFirst = DecideBattingFirstUseCase(),
            discardActiveMatch = DiscardActiveMatchUseCase(repository),
            findLatestFinishedMatch = FindLatestFinishedMatchUseCase(history),
            observeActiveMatch = ObserveActiveMatchUseCase(repository)
        )

    /** Creates the ViewModel and lets it finish loading the unfinished match. */
    private fun TestScope.loadedViewModel(): SetupViewModel =
        createViewModel().also { advanceUntilIdle() }

    private fun SetupViewModel.enterNames(
        teamOne: String = "Gully Boys",
        teamTwo: String = "Royal Challengers"
    ) {
        onAction(SetupAction.TeamOneNameChanged(teamOne))
        onAction(SetupAction.TeamTwoNameChanged(teamTwo))
    }

    private fun snackbar(id: Int) = SetupEffect.ShowSnackbar(UiText.StringResource(id))

    // Initial state

    @Test
    fun `initial state has 5 overs, 6 players and Team 1 batting first`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(5, state.overs.value)
            assertEquals(6, state.players.value)
            assertEquals(TeamSide.TEAM_ONE, state.battingFirst)
        }
    }

    // SET-02: name validation

    @Test
    fun `Start is disabled until both names are valid`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            assertFalse(expectMostRecentItem().start.isEnabled)

            viewModel.onAction(SetupAction.TeamOneNameChanged("Gully Boys"))
            advanceUntilIdle()
            assertFalse(expectMostRecentItem().start.isEnabled)

            viewModel.onAction(SetupAction.TeamTwoNameChanged("Royal Challengers"))
            advanceUntilIdle()
            val ready = expectMostRecentItem()
            assertTrue(ready.start.isEnabled)
            assertNull(ready.start.hint)
        }
    }

    @Test
    fun `no error is shown before the user types`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            assertNull(state.teamOne.error)
            assertNull(state.teamTwo.error)
        }
    }

    @Test
    fun `clearing a typed name shows the blank error`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.TeamOneNameChanged("G"))
            viewModel.onAction(SetupAction.TeamOneNameChanged(""))
            advanceUntilIdle()

            assertEquals(
                UiText.StringResource(R.string.setup_error_team_name_blank),
                expectMostRecentItem().teamOne.error
            )
        }
    }

    @Test
    fun `duplicate names show an error and disable Start`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.enterNames(teamOne = "Gully Boys", teamTwo = "gully boys")
            advanceUntilIdle()

            val state = expectMostRecentItem()
            val sameNames = UiText.StringResource(R.string.setup_error_team_names_same)
            assertEquals(sameNames, state.teamOne.error)
            assertEquals(sameNames, state.teamTwo.error)
            assertFalse(state.start.isEnabled)
        }
    }

    @Test
    fun `a name over 20 characters shows the length error and turns the counter red`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.TeamTwoNameChanged("a".repeat(21)))
            advanceUntilIdle()

            val team = expectMostRecentItem().teamTwo
            assertEquals(
                UiText.PluralResource(
                    R.plurals.setup_error_team_name_too_long,
                    quantity = 20,
                    args = persistentListOf(20)
                ),
                team.error
            )
            assertTrue(team.isOverLimit)
        }
    }

    // SET-03 and SET-04: overs and players

    @Test
    fun `players stepper stops at 2 and 11`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            repeat(10) { viewModel.onAction(SetupAction.DecreasePlayersClicked) }
            advanceUntilIdle()
            val atMinimum = expectMostRecentItem()
            assertEquals(2, atMinimum.players.value)
            assertFalse(atMinimum.players.canDecrease)

            repeat(20) { viewModel.onAction(SetupAction.IncreasePlayersClicked) }
            advanceUntilIdle()
            val atMaximum = expectMostRecentItem()
            assertEquals(11, atMaximum.players.value)
            assertFalse(atMaximum.players.canIncrease)
        }
    }

    @Test
    fun `overs are kept between 1 and 25`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.OversChanged(0))
            advanceUntilIdle()
            assertEquals(1, expectMostRecentItem().overs.value)

            viewModel.onAction(SetupAction.OversChanged(30))
            advanceUntilIdle()
            assertEquals(25, expectMostRecentItem().overs.value)
        }
    }

    @Test
    fun `a quick-pick chip sets the overs and their spoken label`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.OversChanged(12))
            advanceUntilIdle()

            val overs = expectMostRecentItem().overs
            assertEquals(12, overs.value)
            assertEquals(
                UiText.PluralResource(R.plurals.setup_overs_value, 12, persistentListOf(12)),
                overs.label
            )
        }
    }

    @Test
    fun `the format tag follows the overs and players`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.OversChanged(16))
            viewModel.onAction(SetupAction.IncreasePlayersClicked)
            advanceUntilIdle()

            assertEquals(
                UiText.StringResource(R.string.setup_format_tag, persistentListOf(16, 7)),
                expectMostRecentItem().formatTag
            )
        }
    }

    @Test
    fun `the all-out rule follows the players per side`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.DecreasePlayersClicked)
            advanceUntilIdle()

            assertEquals(
                UiText.PluralResource(R.plurals.setup_wickets, 4, persistentListOf(4)),
                expectMostRecentItem().players.allOutWickets
            )
        }
    }

    // SET-05 and SET-06: batting first and the toss

    @Test
    fun `selecting Team 2 makes it bat first and updates both cards`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.BattingFirstSelected(TeamSide.TEAM_TWO))
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertEquals(TeamSide.TEAM_TWO, state.battingFirst)
            assertEquals(
                UiText.StringResource(
                    R.string.setup_team_role_home,
                    persistentListOf(UiText.StringResource(R.string.setup_team_role_bowls_first))
                ),
                state.teamOne.role
            )
            assertEquals(
                UiText.StringResource(
                    R.string.setup_team_role_away,
                    persistentListOf(UiText.StringResource(R.string.setup_team_role_bats_first))
                ),
                state.teamTwo.role
            )
        }
    }

    @Test
    fun `toss result updates who bats first`() = runTest {
        coinTosser.nextFace = CoinFace.TAILS
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.enterNames()
            viewModel.onAction(SetupAction.TossClicked)
            advanceUntilIdle()
            assertEquals(
                SetupDialogUi.TossResult(winnerName = UiText.Dynamic("Royal Challengers")),
                expectMostRecentItem().dialog
            )

            viewModel.onAction(SetupAction.TossDecisionSelected(TossDecision.BAT))
            advanceUntilIdle()
            val state = expectMostRecentItem()
            assertEquals(TeamSide.TEAM_TWO, state.battingFirst)
            assertNull(state.dialog)
        }
    }

    @Test
    fun `toss winner choosing to bowl makes the other team bat first`() = runTest {
        coinTosser.nextFace = CoinFace.HEADS
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.TossClicked)
            viewModel.onAction(SetupAction.TossDecisionSelected(TossDecision.BOWL))
            advanceUntilIdle()

            assertEquals(TeamSide.TEAM_TWO, expectMostRecentItem().battingFirst)
        }
    }

    @Test
    fun `the toss card shows who won and what they chose`() = runTest {
        coinTosser.nextFace = CoinFace.TAILS
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.enterNames()
            viewModel.onAction(SetupAction.TossClicked)
            viewModel.onAction(SetupAction.TossDecisionSelected(TossDecision.BOWL))
            advanceUntilIdle()

            assertEquals(
                UiText.StringResource(
                    R.string.setup_toss_summary_bowl,
                    persistentListOf(UiText.Dynamic("Royal Challengers"))
                ),
                expectMostRecentItem().toss.summary
            )
        }
    }

    @Test
    fun `a toss won by an unnamed team names it Team 1`() = runTest {
        coinTosser.nextFace = CoinFace.HEADS
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.TossClicked)
            advanceUntilIdle()

            assertEquals(
                SetupDialogUi.TossResult(
                    winnerName = UiText.StringResource(R.string.setup_team_one_label)
                ),
                expectMostRecentItem().dialog
            )
        }
    }

    @Test
    fun `picking who bats first by hand clears the toss result`() = runTest {
        coinTosser.nextFace = CoinFace.HEADS
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.TossClicked)
            viewModel.onAction(SetupAction.TossDecisionSelected(TossDecision.BAT))
            viewModel.onAction(SetupAction.BattingFirstSelected(TeamSide.TEAM_TWO))
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertEquals(TeamSide.TEAM_TWO, state.battingFirst)
            assertEquals(
                UiText.StringResource(R.string.setup_toss_summary_none),
                state.toss.summary
            )
        }
    }

    @Test
    fun `picking the team the toss already chose keeps the toss result`() = runTest {
        coinTosser.nextFace = CoinFace.HEADS
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.TossClicked)
            viewModel.onAction(SetupAction.TossDecisionSelected(TossDecision.BAT))
            viewModel.onAction(SetupAction.BattingFirstSelected(TeamSide.TEAM_ONE))
            advanceUntilIdle()

            assertEquals(
                UiText.StringResource(
                    R.string.setup_toss_summary_bat,
                    persistentListOf(UiText.StringResource(R.string.setup_team_one_label))
                ),
                expectMostRecentItem().toss.summary
            )
        }
    }

    @Test
    fun `closing the toss dialog keeps who bats first`() = runTest {
        coinTosser.nextFace = CoinFace.TAILS
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.TossClicked)
            viewModel.onAction(SetupAction.DialogDismissed)
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertEquals(TeamSide.TEAM_ONE, state.battingFirst)
            assertNull(state.dialog)
            assertEquals(
                UiText.StringResource(R.string.setup_toss_summary_none),
                state.toss.summary
            )
        }
    }

    @Test
    fun `every toss spins the coin again`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.TossClicked)
            viewModel.onAction(SetupAction.DialogDismissed)
            viewModel.onAction(SetupAction.TossClicked)
            advanceUntilIdle()

            assertEquals(2, expectMostRecentItem().toss.flips)
        }
    }

    @Test
    fun `a bat or bowl choice with no toss open changes nothing`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.TossDecisionSelected(TossDecision.BOWL))
            advanceUntilIdle()

            assertEquals(TeamSide.TEAM_ONE, expectMostRecentItem().battingFirst)
        }
    }

    // SET-07: start

    @Test
    fun `Start saves the match and sends the navigate effect`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.enterNames(teamOne = " Gully Boys ", teamTwo = "Royal Challengers")
        viewModel.onAction(SetupAction.OversChanged(8))

        viewModel.effects.test {
            viewModel.onAction(SetupAction.StartClicked)

            assertEquals(SetupEffect.NavigateToScorepad("match-1"), awaitItem())
        }
        // Nobody was named, so each squad is six blank places.
        assertEquals(
            match(
                id = "match-1",
                settings = matchSettings(
                    oversPerInnings = 8,
                    teamOnePlayers = List(6) { "" },
                    teamTwoPlayers = List(6) { "" }
                )
            ),
            repository.currentMatch
        )
    }

    @Test
    fun `a 25-over match can be started`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.enterNames()
        viewModel.onAction(SetupAction.OversChanged(25))

        viewModel.effects.test {
            viewModel.onAction(SetupAction.StartClicked)

            assertEquals(SetupEffect.NavigateToScorepad("match-1"), awaitItem())
        }
        assertEquals(25, repository.currentMatch?.settings?.oversPerInnings)
    }

    @Test
    fun `tapping Start twice creates only one match`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.enterNames()

        viewModel.effects.test {
            viewModel.onAction(SetupAction.StartClicked)
            viewModel.onAction(SetupAction.StartClicked)

            assertEquals(SetupEffect.NavigateToScorepad("match-1"), awaitItem())
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(1, repository.savedMatches.size)
    }

    @Test
    fun `Start with an invalid form does nothing`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.enterNames(teamTwo = "")

        viewModel.effects.test {
            viewModel.onAction(SetupAction.StartClicked)
            advanceUntilIdle()

            expectNoEvents()
        }
        assertTrue(repository.savedMatches.isEmpty())
    }

    // SET-08: the unfinished match

    @Test
    fun `Start with an unfinished match shows the confirm dialog first`() = runTest {
        repository.saveActiveMatch(match(id = "old-match"))
        val viewModel = loadedViewModel()
        viewModel.enterNames()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.StartClicked)
            advanceUntilIdle()

            assertEquals(SetupDialogUi.ConfirmReplaceMatch, expectMostRecentItem().dialog)
            assertEquals(1, repository.savedMatches.size)
        }
    }

    @Test
    fun `confirming the dialog replaces the unfinished match and navigates`() = runTest {
        repository.saveActiveMatch(match(id = "old-match"))
        val viewModel = loadedViewModel()
        viewModel.enterNames()
        viewModel.onAction(SetupAction.StartClicked)

        viewModel.effects.test {
            viewModel.onAction(SetupAction.ReplaceMatchConfirmed)

            assertEquals(SetupEffect.NavigateToScorepad("match-1"), awaitItem())
        }
        assertEquals("match-1", repository.currentMatch?.id?.value)
    }

    @Test
    fun `dismissing the confirm dialog keeps the unfinished match`() = runTest {
        repository.saveActiveMatch(match(id = "old-match"))
        val viewModel = loadedViewModel()
        viewModel.enterNames()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.StartClicked)
            viewModel.onAction(SetupAction.DialogDismissed)
            advanceUntilIdle()

            assertNull(expectMostRecentItem().dialog)
            assertEquals("old-match", repository.currentMatch?.id?.value)
        }
    }

    @Test
    fun `the unfinished match shows on the resume card and resume opens it`() = runTest {
        repository.saveActiveMatch(
            match(
                id = "old-match",
                settings = matchSettings(teamOneName = "Street Kings", oversPerInnings = 8)
            )
        )
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            advanceUntilIdle()
            assertEquals(
                UnfinishedMatchUi(
                    teams = UiText.StringResource(
                        R.string.setup_resume_teams,
                        persistentListOf("Street Kings", "Royal Challengers")
                    ),
                    details = UiText.StringResource(
                        R.string.setup_resume_details,
                        persistentListOf(
                            UiText.PluralResource(
                                R.plurals.setup_overs_value,
                                8,
                                persistentListOf(8)
                            ),
                            UiText.StringResource(
                                R.string.setup_resume_players,
                                persistentListOf(6)
                            )
                        )
                    )
                ),
                expectMostRecentItem().unfinishedMatch
            )
        }
        viewModel.effects.test {
            viewModel.onAction(SetupAction.ResumeClicked)

            assertEquals(SetupEffect.NavigateToScorepad("old-match"), awaitItem())
        }
    }

    @Test
    fun `there is no resume card without an unfinished match`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            advanceUntilIdle()
            assertNull(expectMostRecentItem().unfinishedMatch)
        }
    }

    @Test
    fun `the trash button asks before discarding the unfinished match`() = runTest {
        repository.saveActiveMatch(match(id = "old-match"))
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.DiscardMatchClicked)
            advanceUntilIdle()

            assertEquals(
                SetupDialogUi.ConfirmDiscardMatch(
                    teams = UiText.StringResource(
                        R.string.setup_resume_teams,
                        persistentListOf("Gully Boys", "Royal Challengers")
                    )
                ),
                expectMostRecentItem().dialog
            )
            assertEquals("old-match", repository.currentMatch?.id?.value)
        }
    }

    @Test
    fun `confirming the discard removes the match and says so`() = runTest {
        repository.saveActiveMatch(match(id = "old-match"))
        val viewModel = loadedViewModel()
        viewModel.onAction(SetupAction.DiscardMatchClicked)

        viewModel.effects.test {
            viewModel.onAction(SetupAction.DiscardMatchConfirmed)

            assertEquals(snackbar(R.string.setup_discard_done), awaitItem())
        }
        assertNull(repository.currentMatch)
        viewModel.uiState.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            assertNull(state.unfinishedMatch)
            assertNull(state.dialog)
        }
    }

    @Test
    fun `a failed discard keeps the match and says so`() = runTest {
        repository.saveActiveMatch(match(id = "old-match"))
        repository.clearError = AppError.Storage
        val viewModel = loadedViewModel()
        viewModel.onAction(SetupAction.DiscardMatchClicked)

        viewModel.effects.test {
            viewModel.onAction(SetupAction.DiscardMatchConfirmed)

            assertEquals(snackbar(R.string.setup_discard_failed), awaitItem())
        }
        assertEquals("old-match", repository.currentMatch?.id?.value)
    }

    @Test
    fun `the trash button does nothing without an unfinished match`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            viewModel.onAction(SetupAction.DiscardMatchClicked)
            advanceUntilIdle()

            assertNull(expectMostRecentItem().dialog)
        }
    }

    // SET-09: rotation

    @Test
    fun `typed values and the toss are restored after the screen is recreated`() = runTest {
        coinTosser.nextFace = CoinFace.TAILS
        val savedStateHandle = SavedStateHandle()
        val first = createViewModel(savedStateHandle)
        first.enterNames()
        first.onAction(SetupAction.OversChanged(12))
        first.onAction(SetupAction.IncreasePlayersClicked)
        first.onAction(SetupAction.TossClicked)
        first.onAction(SetupAction.TossDecisionSelected(TossDecision.BAT))

        val recreated = createViewModel(savedStateHandle)

        recreated.uiState.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            assertEquals("Gully Boys", state.teamOne.name)
            assertEquals("Royal Challengers", state.teamTwo.name)
            assertEquals(12, state.overs.value)
            assertEquals(7, state.players.value)
            assertEquals(TeamSide.TEAM_TWO, state.battingFirst)
            assertEquals(
                UiText.StringResource(
                    R.string.setup_toss_summary_bat,
                    persistentListOf(UiText.Dynamic("Royal Challengers"))
                ),
                state.toss.summary
            )
        }
    }

    // SET-10: save error

    @Test
    fun `a save failure sends a snackbar effect and enables Start again`() = runTest {
        repository.saveError = AppError.Storage
        val viewModel = loadedViewModel()
        viewModel.enterNames()

        viewModel.effects.test {
            viewModel.onAction(SetupAction.StartClicked)

            assertEquals(snackbar(R.string.setup_error_save_failed), awaitItem())
        }
        viewModel.uiState.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            assertTrue(state.start.isEnabled)
            assertFalse(state.start.isSaving)
            assertEquals("Gully Boys", state.teamOne.name)
        }
    }

    // The design's extras: profile button and bottom tabs

    @Test
    fun `the profile button says profiles are coming soon`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(SetupAction.ProfileClicked)

            assertEquals(snackbar(R.string.profile_coming_soon), awaitItem())
        }
    }

    @Test
    fun `the Live tab opens the unfinished match`() = runTest {
        repository.saveActiveMatch(match(id = "old-match"))
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(SetupAction.TabSelected(AppTab.LIVE))

            assertEquals(SetupEffect.NavigateToScorepad("old-match"), awaitItem())
        }
    }

    @Test
    fun `the Live tab with no match says there is none`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(SetupAction.TabSelected(AppTab.LIVE))

            assertEquals(snackbar(R.string.tab_live_no_match), awaitItem())
        }
    }

    @Test
    fun `the Summary tab opens the latest finished match`() = runTest {
        val finished = matchSettings(oversPerInnings = 1, playersPerSide = 4).script()
            .repeat(6, Runs(1))
            .startChase()
            .bowl(Runs(6), Runs(1))
        history = FakeCompletedMatchRepository(
            finished.completed("older", finishedAtMillis = 1_000L),
            finished.completed("latest", finishedAtMillis = 2_000L)
        )
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(SetupAction.TabSelected(AppTab.SUMMARY))

            assertEquals(SetupEffect.NavigateToSummary("latest"), awaitItem())
        }
    }

    @Test
    fun `the Summary tab with no finished matches says so`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(SetupAction.TabSelected(AppTab.SUMMARY))
            assertEquals(snackbar(R.string.tab_summary_none), awaitItem())

            history.readError = AppError.Storage
            viewModel.onAction(SetupAction.TabSelected(AppTab.SUMMARY))
            assertEquals(snackbar(R.string.tab_summary_failed), awaitItem())
        }
    }

    @Test
    fun `the History tab says it is coming soon`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(SetupAction.TabSelected(AppTab.HISTORY))
            assertEquals(snackbar(R.string.tab_history_coming_soon), awaitItem())
        }
    }

    @Test
    fun `the Setup tab does nothing because it is already open`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.effects.test {
            viewModel.onAction(SetupAction.TabSelected(AppTab.SETUP))
            advanceUntilIdle()

            expectNoEvents()
        }
    }

    // Squads: optional player names for the scorepad's batter and bowler details

    @Test
    fun `typed player names show in the squad and are saved with the match`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.enterNames()
        viewModel.onAction(SetupAction.DecreasePlayersClicked)
        viewModel.onAction(SetupAction.PlayerNameChanged(TeamSide.TEAM_ONE, 0, "Sameer"))
        viewModel.onAction(SetupAction.PlayerNameChanged(TeamSide.TEAM_TWO, 4, " Rohan "))

        viewModel.uiState.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            assertEquals(5, state.teamOneSquad.players.size)
            assertEquals("Sameer", state.teamOneSquad.players[0].name)
            assertEquals(" Rohan ", state.teamTwoSquad.players[4].name)

            viewModel.onAction(SetupAction.StartClicked)
            advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }

        val saved = repository.currentMatch?.settings
        assertEquals(listOf("Sameer", "", "", "", ""), saved?.teamOnePlayers)
        assertEquals(listOf("", "", "", "", "Rohan"), saved?.teamTwoPlayers)
    }

    @Test
    fun `a player name stops at 20 characters, counting an emoji as one`() = runTest {
        val viewModel = loadedViewModel()
        val nineteen = "A".repeat(19)

        viewModel.onAction(SetupAction.PlayerNameChanged(TeamSide.TEAM_ONE, 1, "$nineteen🏏🏏"))

        viewModel.uiState.test {
            advanceUntilIdle()
            assertEquals("$nineteen🏏", expectMostRecentItem().teamOneSquad.players[1].name)
        }
    }

    @Test
    fun `the same name twice in a squad shows errors and stops Start`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.enterNames()
        viewModel.onAction(SetupAction.PlayerNameChanged(TeamSide.TEAM_TWO, 0, "Ali"))
        viewModel.onAction(SetupAction.PlayerNameChanged(TeamSide.TEAM_TWO, 2, "ali"))

        viewModel.uiState.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            val duplicate = UiText.StringResource(R.string.setup_error_player_duplicate)
            assertEquals(duplicate, state.teamTwoSquad.players[0].error)
            assertEquals(duplicate, state.teamTwoSquad.players[2].error)
            assertNull(state.teamTwoSquad.players[1].error)
            assertFalse(state.start.isEnabled)
            assertEquals(
                UiText.StringResource(R.string.setup_start_hint_players),
                state.start.hint
            )
        }
    }

    @Test
    fun `a squad card opens and closes`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.uiState.test {
            assertFalse(expectMostRecentItem().teamOneSquad.isOpen)

            viewModel.onAction(SetupAction.SquadToggled(TeamSide.TEAM_ONE))
            advanceUntilIdle()
            val open = expectMostRecentItem()
            assertTrue(open.teamOneSquad.isOpen)
            assertFalse(open.teamTwoSquad.isOpen)

            viewModel.onAction(SetupAction.SquadToggled(TeamSide.TEAM_ONE))
            advanceUntilIdle()
            assertFalse(expectMostRecentItem().teamOneSquad.isOpen)
        }
    }

    @Test
    fun `fewer players hides the last names but keeps them for later`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onAction(SetupAction.PlayerNameChanged(TeamSide.TEAM_ONE, 5, "Zain"))
        viewModel.onAction(SetupAction.DecreasePlayersClicked)

        viewModel.uiState.test {
            advanceUntilIdle()
            assertEquals(5, expectMostRecentItem().teamOneSquad.players.size)

            viewModel.onAction(SetupAction.IncreasePlayersClicked)
            advanceUntilIdle()
            assertEquals("Zain", expectMostRecentItem().teamOneSquad.players[5].name)
        }
    }

    @Test
    fun `a name for a place past the eleventh player is ignored`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onAction(SetupAction.PlayerNameChanged(TeamSide.TEAM_ONE, 11, "Twelfth"))

        viewModel.uiState.test {
            advanceUntilIdle()
            assertTrue(expectMostRecentItem().teamOneSquad.players.none { it.name == "Twelfth" })
        }
    }
}
