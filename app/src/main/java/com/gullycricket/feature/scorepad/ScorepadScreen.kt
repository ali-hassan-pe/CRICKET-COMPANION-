package com.gullycricket.feature.scorepad

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.AppBottomBar
import com.gullycricket.core.designsystem.components.AppTopBar
import com.gullycricket.core.designsystem.components.BrandMark
import com.gullycricket.core.designsystem.components.GradientButton
import com.gullycricket.core.designsystem.components.NeonSnackbarHost
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.Motion
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.UiText
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.scorepad.components.ByesPicker
import com.gullycricket.feature.scorepad.components.DismissalPicker
import com.gullycricket.feature.scorepad.components.InningsBreakPanel
import com.gullycricket.feature.scorepad.components.InningsHeader
import com.gullycricket.feature.scorepad.components.Keypad
import com.gullycricket.feature.scorepad.components.MatchOverPanel
import com.gullycricket.feature.scorepad.components.PlayerPicker
import com.gullycricket.feature.scorepad.components.RunOutPicker
import com.gullycricket.feature.scorepad.components.ScoreboardCard
import com.gullycricket.feature.scorepad.components.ScorepadDialogs
import com.gullycricket.feature.scorepad.components.StatusStrip
import com.gullycricket.feature.scorepad.components.ThisOverCard
import kotlin.math.roundToInt

/**
 * Screen 2, the Live Scorepad. Stateless: it draws [state] and reports every tap through
 * [onAction] (guidelines §3).
 */
@Composable
fun ScorepadScreen(
    state: ScorepadUiState,
    onAction: (ScorepadAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Scaffold(
        modifier = modifier.testTag(ScorepadTestTags.SCREEN),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.scorepad_title),
                onProfileClick = { onAction(ScorepadAction.ProfileClicked) },
                profileButtonTag = ScorepadTestTags.PROFILE_BUTTON
            )
        },
        bottomBar = {
            AppBottomBar(
                selected = AppTab.LIVE,
                onTabSelected = { tab -> onAction(ScorepadAction.TabSelected(tab)) }
            )
        },
        snackbarHost = { NeonSnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val contentModifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
        when (state) {
            ScorepadUiState.Loading -> LoadingContent(modifier = contentModifier)

            is ScorepadUiState.Error -> ErrorContent(
                message = state.message,
                onBackToSetup = { onAction(ScorepadAction.BackToSetupClicked) },
                modifier = contentModifier
            )

            is ScorepadUiState.Ready -> ScorepadContent(
                state = state,
                onAction = onAction,
                modifier = contentModifier
            )
        }
    }
    if (state is ScorepadUiState.Ready) {
        ScorepadDialogs(dialog = state.dialog, onAction = onAction)
        // System Back closes a picker that has a Cancel or Back button, as that button does,
        // instead of leaving the scorepad with half a ball entered.
        BackHandler(enabled = state.deck.canCancel()) { onAction(ScorepadAction.PickCancelled) }
    }
}

/** Pickers with a Cancel or Back button. */
private fun DeckUi.canCancel(): Boolean = when (this) {
    DeckUi.PickDismissal, is DeckUi.PickRunOutBatter, DeckUi.PickByes -> true
    is DeckUi.PickPlayer -> pick == PlayerPick.NON_STRIKER
    DeckUi.Keypad, is DeckUi.InningsBreak, DeckUi.MatchOver -> false
}

/**
 * The match. The keys stay put at the bottom, where the umpire's thumb is, and the score above
 * them scrolls if the phone is short. In landscape or on a tablet the score sits beside the keys.
 * With very large text, or on a very short screen, everything scrolls together.
 */
@Composable
fun ScorepadContent(
    state: ScorepadUiState.Ready,
    onAction: (ScorepadAction) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .testTag(ScorepadTestTags.CONTENT)
    ) {
        val largeText = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
        val compact = maxWidth < Dimensions.CompactWidth || largeText
        val sideBySide = maxWidth >= Dimensions.ScorepadTwoPaneMinWidth && maxWidth > maxHeight
        when {
            sideBySide -> Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(
                    Dimensions.SpacingSmall,
                    Alignment.CenterHorizontally
                )
            ) {
                ScoreInfo(
                    state = state,
                    onAction = onAction,
                    compact = compact,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = Dimensions.ScorepadPaneMaxWidth)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                )
                ScoringDeck(
                    state = state,
                    onAction = onAction,
                    compact = compact,
                    dense = true,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = Dimensions.ScorepadPaneMaxWidth)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                )
            }

            maxHeight >= Dimensions.ScorepadSplitMinHeight && !largeText -> Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // When the score area is taller than the room above the keys, scroll it so
                // "This over" sits next to the keys, but never past the top of the scoreboard:
                // the status strip and the header (whose news the ball chips, the Undo key and
                // the scoreboard repeat) are what scroll away, never the score.
                val infoScroll = rememberScrollState()
                var scoreboardTop by remember { mutableIntStateOf(0) }
                LaunchedEffect(infoScroll.maxValue, scoreboardTop) {
                    infoScroll.scrollTo(minOf(infoScroll.maxValue, scoreboardTop))
                }
                ScoreInfo(
                    state = state,
                    onAction = onAction,
                    compact = compact,
                    onScoreboardPlaced = { top -> scoreboardTop = top },
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = Dimensions.ContentMaxWidth)
                        .fillMaxWidth()
                        .verticalScroll(infoScroll)
                )
                ScoringDeck(
                    state = state,
                    onAction = onAction,
                    compact = compact,
                    modifier = Modifier
                        .widthIn(max = Dimensions.ContentMaxWidth)
                        .fillMaxWidth()
                )
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ScoreInfo(
                    state = state,
                    onAction = onAction,
                    compact = compact,
                    modifier = Modifier
                        .widthIn(max = Dimensions.ContentMaxWidth)
                        .fillMaxWidth()
                )
                ScoringDeck(
                    state = state,
                    onAction = onAction,
                    compact = compact,
                    modifier = Modifier
                        .widthIn(max = Dimensions.ContentMaxWidth)
                        .fillMaxWidth()
                )
            }
        }
    }
}

/** The status strip, who is batting, the scoreboard and this over. */
@Composable
private fun ScoreInfo(
    state: ScorepadUiState.Ready,
    onAction: (ScorepadAction) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onScoreboardPlaced: (top: Int) -> Unit = {}
) {
    val topPadding = with(LocalDensity.current) { Dimensions.SpacingSmall.roundToPx() }
    Column(
        modifier = modifier
            .testTag(ScorepadTestTags.INFO)
            .padding(horizontal = Dimensions.SpacingMedium, vertical = Dimensions.SpacingSmall),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)
    ) {
        state.status?.let { status ->
            StatusStrip(
                text = status.asString(),
                canUndo = state.canUndo,
                onUndo = { onAction(ScorepadAction.UndoClicked) }
            )
        }
        InningsHeader(header = state.header)
        ScoreboardCard(
            scoreboard = state.scoreboard,
            compact = compact,
            // Measured inside this column's top padding, which the scroll also covers.
            modifier = Modifier.onPlaced { coordinates ->
                onScoreboardPlaced(coordinates.positionInParent().y.roundToInt() + topPadding)
            }
        )
        state.thisOver?.let { thisOver -> ThisOverCard(thisOver = thisOver) }
    }
}

/** The bottom of the screen: the keypad, or whatever has to be picked or confirmed instead. */
@Composable
private fun ScoringDeck(
    state: ScorepadUiState.Ready,
    onAction: (ScorepadAction) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
    dense: Boolean = false
) {
    AnimatedContent(
        targetState = state.deck,
        contentKey = { deck -> deck::class },
        // The old panel goes at once and nothing resizes, so a quick tap after a picker closes
        // always lands on the keys now showing, never on a panel that is fading away.
        transitionSpec = {
            (fadeIn(tween(Motion.DECK_SWAP_MILLIS)) togetherWith ExitTransition.None)
                .using(null)
        },
        label = "scoringDeck",
        modifier = modifier
            .testTag(ScorepadTestTags.DECK)
            .padding(horizontal = Dimensions.SpacingMedium, vertical = Dimensions.SpacingSmall)
    ) { deck ->
        when (deck) {
            DeckUi.Keypad -> Keypad(
                canUndo = state.canUndo,
                menu = state.menu,
                onAction = onAction,
                dense = dense,
                compact = compact
            )

            is DeckUi.PickPlayer -> PlayerPicker(
                deck = deck,
                canUndo = state.canUndo,
                menu = state.menu,
                onAction = onAction
            )

            DeckUi.PickDismissal -> DismissalPicker(onAction = onAction)

            is DeckUi.PickRunOutBatter -> RunOutPicker(deck = deck, onAction = onAction)

            DeckUi.PickByes -> ByesPicker(onAction = onAction)

            is DeckUi.InningsBreak -> InningsBreakPanel(
                deck = deck,
                canUndo = state.canUndo,
                menu = state.menu,
                onAction = onAction
            )

            DeckUi.MatchOver -> MatchOverPanel(onAction = onAction)
        }
    }
}

@Composable
private fun LoadingContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag(ScorepadTestTags.LOADING),
        verticalArrangement = Arrangement.spacedBy(
            Dimensions.SpacingMedium,
            Alignment.CenterVertically
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            color = CricketCompanionTheme.colors.lime,
            strokeWidth = Dimensions.ProgressStroke,
            modifier = Modifier.size(Dimensions.IconTileLarge)
        )
        Text(
            text = stringResource(R.string.scorepad_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorContent(
    message: UiText,
    onBackToSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            // Scrolls, so the message and the button are reachable at large text sizes.
            .verticalScroll(rememberScrollState())
            .padding(Dimensions.SpacingXxLarge)
            .testTag(ScorepadTestTags.ERROR),
        verticalArrangement = Arrangement.spacedBy(
            Dimensions.SpacingLarge,
            Alignment.CenterVertically
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrandMark()
        Text(
            text = message.asString(),
            style = MaterialTheme.typography.titleMedium,
            color = CricketCompanionTheme.colors.textGlare,
            textAlign = TextAlign.Center
        )
        GradientButton(
            onClick = onBackToSetup,
            brush = CricketCompanionTheme.brushes.primaryAction,
            height = Dimensions.PrimaryButtonHeight,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(ScorepadTestTags.ERROR_BACK)
        ) {
            Text(
                text = stringResource(R.string.scorepad_back_to_setup).uppercase(),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

/** At this text scale and above, everything scrolls together (TalkBack's "Huge" is 1.3 to 2.0). */
private const val LARGE_FONT_SCALE = 1.5f

@ThemePreviews
@Composable
private fun ScorepadChasePreview() {
    CricketCompanionTheme {
        ScorepadScreen(state = ScorepadPreviews.chasing(), onAction = {})
    }
}

@PreviewScreenSizes
@Composable
private fun ScorepadScreenSizesPreview() {
    CricketCompanionTheme {
        ScorepadScreen(state = ScorepadPreviews.chasing(), onAction = {})
    }
}

@PreviewFontScale
@Composable
private fun ScorepadFontScalePreview() {
    CricketCompanionTheme {
        ScorepadScreen(state = ScorepadPreviews.firstInnings(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun ScorepadBowlerPickerPreview() {
    CricketCompanionTheme {
        ScorepadScreen(state = ScorepadPreviews.bowlerDue(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun ScorepadBreakPreview() {
    CricketCompanionTheme {
        ScorepadScreen(state = ScorepadPreviews.inningsBreak(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun ScorepadErrorPreview() {
    CricketCompanionTheme {
        ScorepadScreen(
            state = ScorepadUiState.Error(UiText.StringResource(R.string.scorepad_error_not_found)),
            onAction = {}
        )
    }
}
