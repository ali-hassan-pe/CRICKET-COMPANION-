package com.gullycricket.feature.setup

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.AppBottomBar
import com.gullycricket.core.designsystem.components.NeonSnackbarHost
import com.gullycricket.core.designsystem.components.SectionHeader
import com.gullycricket.core.designsystem.components.SectionHint
import com.gullycricket.core.designsystem.components.SectionTag
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.UiText
import com.gullycricket.core.ui.asString
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.feature.setup.components.HeroBanner
import com.gullycricket.feature.setup.components.OversCard
import com.gullycricket.feature.setup.components.PlayersCard
import com.gullycricket.feature.setup.components.ResumeMatchCard
import com.gullycricket.feature.setup.components.SetupDialogs
import com.gullycricket.feature.setup.components.SetupTopBar
import com.gullycricket.feature.setup.components.SquadCard
import com.gullycricket.feature.setup.components.StartMatchSection
import com.gullycricket.feature.setup.components.TeamCard
import com.gullycricket.feature.setup.components.TossCard

/**
 * Screen 1, Match Setup. Stateless: it draws [state] and reports every tap through [onAction]
 * (guidelines §3).
 */
@OptIn(ExperimentalLayoutApi::class) // WindowInsets.isImeVisible
@Composable
fun SetupScreen(
    state: SetupUiState,
    onAction: (SetupAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    // While the keyboard is open it covers the tabs, so they step aside and messages show just
    // above the keyboard.
    val typing = WindowInsets.isImeVisible
    Scaffold(
        modifier = modifier.testTag(SetupTestTags.SCREEN),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { SetupTopBar(onProfileClick = { onAction(SetupAction.ProfileClicked) }) },
        bottomBar = {
            if (!typing) {
                AppBottomBar(
                    selected = AppTab.SETUP,
                    onTabSelected = { tab -> onAction(SetupAction.TabSelected(tab)) }
                )
            }
        },
        snackbarHost = { NeonSnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        SetupContent(
            state = state,
            onAction = onAction,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        )
    }
    SetupDialogs(dialog = state.dialog, onAction = onAction)
}

/**
 * The scrolling form. On small phones or with large text, rows that hold two things stack
 * them; on tablets and in landscape the form stays a comfortable reading width, centred.
 */
@Composable
private fun SetupContent(
    state: SetupUiState,
    onAction: (SetupAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    ScrollToNewResumeCard(hasUnfinishedMatch = state.unfinishedMatch != null, scrollState)
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compact = maxWidth < Dimensions.CompactWidth ||
            LocalDensity.current.fontScale >= LARGE_FONT_SCALE
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scrollState)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = Dimensions.ScreenMargin, vertical = Dimensions.SpacingMedium)
                .testTag(SetupTestTags.CONTENT),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = Dimensions.ContentMaxWidth)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingLarge)
            ) {
                state.unfinishedMatch?.let { match ->
                    ResumeMatchCard(
                        match = match,
                        compact = compact,
                        onResume = { onAction(SetupAction.ResumeClicked) },
                        onDiscard = { onAction(SetupAction.DiscardMatchClicked) }
                    )
                }
                HeroBanner()
                TeamsSection(teamOne = state.teamOne, teamTwo = state.teamTwo, onAction = onAction)
                MatchRulesSection(state = state, compact = compact, onAction = onAction)
                SquadsSection(state = state, compact = compact, onAction = onAction)
                Column(verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmallPlus)) {
                    SectionHeader(title = stringResource(R.string.setup_section_toss)) {
                        SectionHint(text = stringResource(R.string.setup_section_toss_hint))
                    }
                    TossCard(
                        toss = state.toss,
                        teamOne = state.teamOne,
                        teamTwo = state.teamTwo,
                        battingFirst = state.battingFirst,
                        compact = compact,
                        onFlip = { onAction(SetupAction.TossClicked) },
                        onBattingFirstSelected = { side ->
                            onAction(SetupAction.BattingFirstSelected(side))
                        }
                    )
                }
                StartMatchSection(
                    start = state.start,
                    onStart = { onAction(SetupAction.StartClicked) }
                )
            }
        }
    }
}

/**
 * Coming back from the Scorepad restores the old scroll position, near Start, so the new
 * Resume card at the top would be off screen. Scroll up to it once when it first appears. A
 * rotation keeps the user's position: the flag survives it.
 */
@Composable
private fun ScrollToNewResumeCard(hasUnfinishedMatch: Boolean, scrollState: ScrollState) {
    var cardShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(hasUnfinishedMatch) {
        if (hasUnfinishedMatch && !cardShown) {
            cardShown = true
            scrollState.animateScrollTo(0)
        } else if (!hasUnfinishedMatch) {
            cardShown = false
        }
    }
}

/** SET-01 and SET-02. "Next" on the keyboard moves from Team 1 to Team 2; "Done" closes it. */
@Composable
private fun TeamsSection(
    teamOne: TeamFieldUi,
    teamTwo: TeamFieldUi,
    onAction: (SetupAction) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val teamTwoFocus = remember { FocusRequester() }
    Column(verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmallPlus)) {
        SectionHeader(title = stringResource(R.string.setup_section_teams)) {
            SectionHint(text = stringResource(R.string.setup_section_teams_hint))
        }
        TeamCard(
            team = teamOne,
            imeAction = ImeAction.Next,
            onNameChange = { name -> onAction(SetupAction.TeamOneNameChanged(name)) },
            onImeAction = { teamTwoFocus.requestFocus() }
        )
        TeamCard(
            team = teamTwo,
            imeAction = ImeAction.Done,
            onNameChange = { name -> onAction(SetupAction.TeamTwoNameChanged(name)) },
            onImeAction = { focusManager.clearFocus() },
            focusRequester = teamTwoFocus
        )
    }
}

/** SET-03 and SET-04, under a tag naming the format they make ("T5 · 6-A-SIDE"). */
@Composable
private fun MatchRulesSection(
    state: SetupUiState,
    compact: Boolean,
    onAction: (SetupAction) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmallPlus)) {
        SectionHeader(title = stringResource(R.string.setup_section_rules)) {
            SectionTag(
                text = state.formatTag.asString(),
                modifier = Modifier.testTag(SetupTestTags.FORMAT_TAG)
            )
        }
        OversCard(
            overs = state.overs,
            onOversChange = { overs -> onAction(SetupAction.OversChanged(overs)) }
        )
        PlayersCard(
            players = state.players,
            compact = compact,
            onDecrease = { onAction(SetupAction.DecreasePlayersClicked) },
            onIncrease = { onAction(SetupAction.IncreasePlayersClicked) }
        )
    }
}

/** Optional player names for each team; the scorepad shows them for batters and bowlers. */
@Composable
private fun SquadsSection(state: SetupUiState, compact: Boolean, onAction: (SetupAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmallPlus)) {
        SectionHeader(title = stringResource(R.string.setup_section_squads)) {
            SectionHint(text = stringResource(R.string.setup_section_squads_hint))
        }
        listOf(state.teamOneSquad, state.teamTwoSquad).forEach { squad ->
            SquadCard(
                squad = squad,
                compact = compact,
                onToggle = { onAction(SetupAction.SquadToggled(squad.side)) },
                onNameChange = { index, name ->
                    onAction(SetupAction.PlayerNameChanged(squad.side, index, name))
                }
            )
        }
    }
}

/** At this text scale and above, side-by-side rows stack (TalkBack's "Huge" is 1.3 to 2.0). */
private const val LARGE_FONT_SCALE = 1.5f

/** A filled-in form with an unfinished match, as the design shows it. */
private fun previewState(): SetupUiState = SetupUiState(
    teamOne = teamFieldUi(TeamSide.TEAM_ONE, "Gully Kings", null, TeamSide.TEAM_TWO),
    teamTwo = teamFieldUi(TeamSide.TEAM_TWO, "Street Tigers", null, TeamSide.TEAM_TWO),
    battingFirst = TeamSide.TEAM_TWO,
    toss = TossUi(summary = UiText.Dynamic("Street Tigers won · chose to bat")),
    start = StartUi(isEnabled = true, hint = null),
    unfinishedMatch = UnfinishedMatchUi(
        teams = UiText.Dynamic("Gully Kings vs Street Tigers"),
        details = UiText.Dynamic("5 overs · 6 a side")
    )
)

@ThemePreviews
@Composable
private fun SetupScreenPreview() {
    CricketCompanionTheme {
        SetupScreen(state = previewState(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun SetupScreenEmptyPreview() {
    CricketCompanionTheme {
        SetupScreen(state = SetupUiState(), onAction = {})
    }
}

@PreviewScreenSizes
@PreviewFontScale
@Composable
private fun SetupScreenResponsivePreview() {
    CricketCompanionTheme {
        SetupScreen(state = previewState(), onAction = {})
    }
}
