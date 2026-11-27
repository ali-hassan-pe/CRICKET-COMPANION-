package com.gullycricket.feature.summary

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.AppBottomBar
import com.gullycricket.core.designsystem.components.AppTopBar
import com.gullycricket.core.designsystem.components.GradientButton
import com.gullycricket.core.designsystem.components.IconTile
import com.gullycricket.core.designsystem.components.NeonIconButton
import com.gullycricket.core.designsystem.components.NeonSnackbarHost
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.Motion
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.summary.components.InningsCard
import com.gullycricket.feature.summary.components.MatchInfoCard
import com.gullycricket.feature.summary.components.PlayerOfTheMatchCard
import com.gullycricket.feature.summary.components.ResultCard
import com.gullycricket.feature.summary.components.SummaryDialogs

/**
 * Screen 3, the Scorecard Summary, in its app bars. Stateless: it draws [state] and reports every
 * tap through [onAction] (guidelines §3). The Undo button sits in the top bar, where it is on
 * screen at once after a mistaken last ball.
 */
@Composable
fun SummaryScreen(
    state: SummaryUiState,
    onAction: (SummaryAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Scaffold(
        modifier = modifier.testTag(SummaryTestTags.SCREEN),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.summary_title),
                onProfileClick = { onAction(SummaryAction.ProfileClicked) },
                profileButtonTag = SummaryTestTags.PROFILE_BUTTON,
                actions = {
                    if (state is SummaryUiState.Ready && state.canUndo) {
                        NeonIconButton(
                            icon = R.drawable.ic_undo,
                            contentDescription = stringResource(R.string.summary_undo),
                            onClick = { onAction(SummaryAction.UndoClicked) },
                            enabled = !state.isUndoing,
                            modifier = Modifier.testTag(SummaryTestTags.UNDO_BUTTON)
                        )
                    }
                }
            )
        },
        bottomBar = {
            AppBottomBar(
                selected = AppTab.SUMMARY,
                onTabSelected = { tab -> onAction(SummaryAction.TabSelected(tab)) }
            )
        },
        snackbarHost = { NeonSnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        SummaryContent(
            state = state,
            onAction = onAction,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        )
    }
    if (state is SummaryUiState.Ready) {
        SummaryDialogs(dialog = state.dialog, onAction = onAction)
    }
}

/**
 * Everything below the top bar: loading, the error (SUM-10) or the result. It fades between them,
 * and never while the result is showing.
 */
@Composable
fun SummaryContent(
    state: SummaryUiState,
    onAction: (SummaryAction) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = state,
        contentKey = { it::class },
        transitionSpec = {
            fadeIn(tween(Motion.CONTENT_FADE_MILLIS)) togetherWith
                fadeOut(tween(Motion.CONTENT_FADE_MILLIS))
        },
        label = "summaryContent",
        modifier = modifier.fillMaxSize()
    ) { target ->
        when (target) {
            SummaryUiState.Loading -> LoadingContent()
            is SummaryUiState.Error -> ErrorContent(error = target, onAction = onAction)
            is SummaryUiState.Ready -> ReadyContent(state = target, onAction = onAction)
        }
    }
}

/**
 * The result. On a phone it is one scrolling list, as in the design; in landscape or on a tablet
 * the result sits beside the scorecards. The lists are lazy, so opening the Summary lays out only
 * what is on screen. TalkBack starts with the result, whatever the layout.
 */
@Composable
private fun ReadyContent(state: SummaryUiState.Ready, onAction: (SummaryAction) -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .testTag(SummaryTestTags.CONTENT)
    ) {
        val largeText = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
        val compact = maxWidth < Dimensions.CompactWidth || largeText
        val twoPanes = maxWidth >= Dimensions.SummaryTwoPaneMinWidth && maxWidth > maxHeight
        if (twoPanes) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(
                    Dimensions.SpacingSmall,
                    Alignment.CenterHorizontally
                )
            ) {
                Pane(
                    modifier = Modifier
                        .weight(1f)
                        .semantics { traversalIndex = RESULT_FIRST }
                        .testTag(SummaryTestTags.RESULT_PANE)
                ) {
                    resultItems(state = state, compact = compact, onAction = onAction)
                }
                Pane(
                    modifier = Modifier
                        .weight(1f)
                        .testTag(SummaryTestTags.SCROLL)
                ) {
                    inningsItems(state = state, compact = compact)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics {
                        isTraversalGroup = true
                        traversalIndex = RESULT_FIRST
                    }
                    .testTag(SummaryTestTags.SCROLL),
                contentPadding = PaddingValues(
                    horizontal = Dimensions.SpacingLarge,
                    vertical = Dimensions.SpacingMedium
                ),
                verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMediumPlus),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val itemModifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth)
                item(key = SummaryListKeys.RESULT) {
                    ResultCard(state.result, modifier = itemModifier)
                }
                item(key = SummaryListKeys.FORMAT) {
                    MatchInfoCard(state.format, modifier = itemModifier)
                }
                inningsItems(state = state, compact = compact, modifier = itemModifier)
                playerOfTheMatchItem(state = state, compact = compact, modifier = itemModifier)
                newMatchItem(onAction = onAction, modifier = itemModifier)
                historyItem(onAction = onAction, modifier = itemModifier)
            }
        }
    }
}

/**
 * The landscape layout's left half: the result, the format, the star player, New match and Match
 * history.
 */
private fun LazyListScope.resultItems(
    state: SummaryUiState.Ready,
    compact: Boolean,
    onAction: (SummaryAction) -> Unit
) {
    item(key = SummaryListKeys.RESULT) { ResultCard(state.result) }
    item(key = SummaryListKeys.FORMAT) { MatchInfoCard(state.format) }
    playerOfTheMatchItem(state = state, compact = compact)
    newMatchItem(onAction = onAction)
    historyItem(onAction = onAction)
}

/** Both innings, in batting order (SUM-04). */
private fun LazyListScope.inningsItems(
    state: SummaryUiState.Ready,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    items(
        items = state.innings,
        key = { innings -> SummaryListKeys.innings(innings.number) },
        contentType = { SummaryListKeys.INNINGS_TYPE }
    ) { innings ->
        InningsCard(innings = innings, compact = compact, modifier = modifier)
    }
}

private fun LazyListScope.playerOfTheMatchItem(
    state: SummaryUiState.Ready,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val player = state.playerOfTheMatch ?: return
    item(key = SummaryListKeys.PLAYER_OF_THE_MATCH) {
        PlayerOfTheMatchCard(player = player, compact = compact, modifier = modifier)
    }
}

private fun LazyListScope.newMatchItem(
    onAction: (SummaryAction) -> Unit,
    modifier: Modifier = Modifier
) {
    item(key = SummaryListKeys.NEW_MATCH) {
        NewMatchButton(onAction = onAction, modifier = modifier)
    }
}

private fun LazyListScope.historyItem(
    onAction: (SummaryAction) -> Unit,
    modifier: Modifier = Modifier
) {
    item(key = SummaryListKeys.HISTORY) {
        HistoryButton(onAction = onAction, modifier = modifier)
    }
}

/** One half of the landscape layout, scrolling on its own. */
@Composable
private fun Pane(modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = modifier
            .widthIn(max = Dimensions.SummaryPaneMaxWidth)
            .fillMaxHeight()
            .semantics { isTraversalGroup = true },
        contentPadding = PaddingValues(Dimensions.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMediumPlus),
        content = content
    )
}

/** SUM-08. */
@Composable
private fun NewMatchButton(onAction: (SummaryAction) -> Unit, modifier: Modifier = Modifier) {
    GradientButton(
        onClick = { onAction(SummaryAction.NewMatchClicked) },
        brush = CricketCompanionTheme.brushes.primaryAction,
        height = Dimensions.ActionButtonHeight,
        glowColor = CricketCompanionTheme.colors.lime,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Dimensions.SpacingXxSmall)
            .testTag(SummaryTestTags.NEW_MATCH)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = null,
            modifier = Modifier.size(Dimensions.IconXLarge)
        )
        Text(
            text = stringResource(R.string.summary_new_match).uppercase(),
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/** HIS-01: the way into Match History, quieter than "Start new match", as in the design. */
@Composable
private fun HistoryButton(onAction: (SummaryAction) -> Unit, modifier: Modifier = Modifier) {
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    OutlinedButton(
        onClick = { onAction(SummaryAction.HistoryClicked) },
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(Dimensions.BorderThin, CricketCompanionTheme.colors.fieldBorder),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.MinTouchTarget)
            .testTag(SummaryTestTags.HISTORY)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_history),
            contentDescription = null,
            tint = dim,
            modifier = Modifier.size(Dimensions.IconMedium)
        )
        Spacer(modifier = Modifier.width(Dimensions.SpacingSmall))
        Text(
            text = stringResource(R.string.summary_history).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = dim
        )
    }
}

@Composable
private fun LoadingContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(SummaryTestTags.LOADING),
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
            text = stringResource(R.string.summary_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** SUM-10: what went wrong, "Try again" when it can help, and a way back to Setup. */
@Composable
private fun ErrorContent(error: SummaryUiState.Error, onAction: (SummaryAction) -> Unit) {
    val colors = CricketCompanionTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimensions.SpacingXxLarge)
            .testTag(SummaryTestTags.ERROR),
        verticalArrangement = Arrangement.spacedBy(
            Dimensions.SpacingLarge,
            Alignment.CenterVertically
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconTile(
            icon = R.drawable.ic_warning,
            accent = colors.amber,
            size = Dimensions.TeamBadgeSize,
            iconSize = Dimensions.IconXxLarge,
            bordered = true
        )
        Text(
            text = error.message.asString(),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textGlare,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        if (error.canRetry) {
            GradientButton(
                onClick = { onAction(SummaryAction.RetryClicked) },
                brush = CricketCompanionTheme.brushes.primaryAction,
                height = Dimensions.ActionButtonHeight,
                modifier = Modifier
                    .widthIn(max = Dimensions.SummaryPaneMaxWidth)
                    .fillMaxWidth()
                    .testTag(SummaryTestTags.ERROR_RETRY)
            ) {
                Text(
                    text = stringResource(R.string.summary_try_again).uppercase(),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        OutlinedButton(
            onClick = { onAction(SummaryAction.BackToSetupClicked) },
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(Dimensions.BorderThin, colors.fieldBorder),
            modifier = Modifier
                .widthIn(max = Dimensions.SummaryPaneMaxWidth)
                .fillMaxWidth()
                .testTag(SummaryTestTags.ERROR_BACK)
        ) {
            Text(
                text = stringResource(R.string.summary_back_to_setup).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textGlare
            )
        }
    }
}

/** At this text scale and above, rows stack (TalkBack's "Huge" is 1.3 to 2.0). */
private const val LARGE_FONT_SCALE = 1.5f

/** TalkBack reads the result before the bars around it (spec, manual checks). */
private const val RESULT_FIRST = -1f

/** Keys for the lazy lists' items, so each keeps its state as the list scrolls (guidelines §3). */
internal object SummaryListKeys {
    const val RESULT = "result"
    const val FORMAT = "format"
    const val PLAYER_OF_THE_MATCH = "player_of_the_match"
    const val NEW_MATCH = "new_match"
    const val HISTORY = "history"
    const val INNINGS_TYPE = "innings"

    fun innings(number: Int): String = "innings_$number"
}

@ThemePreviews
@Composable
private fun SummaryChaseWonPreview() {
    CricketCompanionTheme {
        SummaryScreen(state = SummaryPreviews.chaseWon(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun SummaryDefendedPreview() {
    CricketCompanionTheme {
        SummaryScreen(state = SummaryPreviews.defended(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun SummaryTiedPreview() {
    CricketCompanionTheme {
        SummaryScreen(state = SummaryPreviews.tied(), onAction = {})
    }
}

@PreviewScreenSizes
@Composable
private fun SummaryScreenSizesPreview() {
    CricketCompanionTheme {
        SummaryScreen(state = SummaryPreviews.chaseWon(), onAction = {})
    }
}

@PreviewFontScale
@Composable
private fun SummaryFontScalePreview() {
    CricketCompanionTheme {
        SummaryScreen(state = SummaryPreviews.chaseWon(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun SummaryErrorPreview() {
    CricketCompanionTheme {
        SummaryScreen(state = SummaryPreviews.saveFailed(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun SummaryLoadingPreview() {
    CricketCompanionTheme {
        SummaryScreen(state = SummaryUiState.Loading, onAction = {})
    }
}
