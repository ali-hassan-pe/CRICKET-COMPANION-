package com.gullycricket.feature.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.Dp
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.AppBottomBar
import com.gullycricket.core.designsystem.components.AppTopBar
import com.gullycricket.core.designsystem.components.GradientButton
import com.gullycricket.core.designsystem.components.IconTile
import com.gullycricket.core.designsystem.components.NeonSnackbarHost
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.Motion
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.navigation.AppTab
import com.gullycricket.feature.history.components.HistoryDialogs
import com.gullycricket.feature.history.components.HistorySearchBar
import com.gullycricket.feature.history.components.SwipeToDeleteCard
import com.gullycricket.feature.history.components.TeamFilterFlow
import com.gullycricket.feature.history.components.TeamFilterRow

/**
 * Screen 4, Match History, in its app bars. Stateless: it draws [state] and reports every tap
 * through [onAction] (guidelines §3). On a phone "New match" floats over the list; in landscape
 * it sits beside the list with the search, where it never covers a card.
 */
@OptIn(ExperimentalLayoutApi::class) // WindowInsets.isImeVisible
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onAction: (HistoryAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    BoxWithConstraints(modifier = modifier.testTag(HistoryTestTags.SCREEN)) {
        val twoPanes = useTwoPanes(width = maxWidth, height = maxHeight)
        // While the keyboard is open it covers the tabs, so they and "New match" step aside and
        // the list and messages end just above the keyboard.
        val typing = WindowInsets.isImeVisible
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.history_title),
                    onProfileClick = { onAction(HistoryAction.ProfileClicked) },
                    profileButtonTag = HistoryTestTags.PROFILE_BUTTON
                )
            },
            bottomBar = {
                if (!typing) {
                    AppBottomBar(
                        selected = AppTab.HISTORY,
                        onTabSelected = { tab -> onAction(HistoryAction.TabSelected(tab)) }
                    )
                }
            },
            floatingActionButton = {
                if (state is HistoryUiState.Matches && !twoPanes && !typing) {
                    NewMatchButton(onClick = { onAction(HistoryAction.NewMatchClicked) })
                }
            },
            snackbarHost = { NeonSnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            HistoryContent(
                state = state,
                onAction = onAction,
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
                twoPanes = twoPanes
            )
        }
    }
    if (state is HistoryUiState.Matches) {
        HistoryDialogs(dialog = state.dialog, onAction = onAction)
    }
}

/**
 * Wide landscape windows (a phone on its side, a tablet) put the search, the filters and "New
 * match" beside the list, so the cards keep the height.
 */
internal fun useTwoPanes(width: Dp, height: Dp): Boolean =
    width >= Dimensions.HistoryTwoPaneMinWidth && width > height

/**
 * Everything between the bars: loading, the error (HIS-09), the empty state (HIS-05) or the
 * matches (HIS-02). It fades between them, never while the list is showing. [twoPanes] is the
 * screen's layout; on its own the content works it out from its size.
 */
@Composable
fun HistoryContent(
    state: HistoryUiState,
    onAction: (HistoryAction) -> Unit,
    modifier: Modifier = Modifier,
    twoPanes: Boolean? = null
) {
    AnimatedContent(
        targetState = state,
        contentKey = { it::class },
        transitionSpec = {
            fadeIn(tween(Motion.CONTENT_FADE_MILLIS)) togetherWith
                fadeOut(tween(Motion.CONTENT_FADE_MILLIS))
        },
        label = "historyContent",
        modifier = modifier
            .fillMaxSize()
            .testTag(HistoryTestTags.CONTENT)
    ) { target ->
        when (target) {
            HistoryUiState.Loading -> LoadingContent()

            HistoryUiState.Error -> ErrorContent(onAction = onAction)

            is HistoryUiState.Empty -> EmptyContent(onAction = onAction)

            is HistoryUiState.Matches -> MatchesContent(
                state = target,
                onAction = onAction,
                twoPanes = twoPanes
            )
        }
    }
}

/**
 * The search, the team filters and the list. On a phone the search and filters stay pinned above
 * the list, as in the design; in landscape and on wide screens they sit beside it with "New
 * match", so the cards keep the height.
 */
@Composable
private fun MatchesContent(
    state: HistoryUiState.Matches,
    onAction: (HistoryAction) -> Unit,
    twoPanes: Boolean?
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
    ) {
        val largeText = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
        val compact = maxWidth < Dimensions.CompactWidth || largeText
        if (twoPanes ?: useTwoPanes(width = maxWidth, height = maxHeight)) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .width(Dimensions.HistorySidePaneWidth)
                        .fillMaxHeight()
                        .padding(Dimensions.SpacingMedium)
                        .testTag(HistoryTestTags.SIDE_PANE),
                    verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium)
                ) {
                    HistorySearchBar(
                        search = state.search,
                        isMenuOpen = state.isMenuOpen,
                        onAction = onAction
                    )
                    // Many teams scroll here; "New match" stays in view below them.
                    TeamFilterFlow(
                        filters = state.filters,
                        onAction = onAction,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                    )
                    NewMatchButton(
                        onClick = { onAction(HistoryAction.NewMatchClicked) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                MatchList(
                    state = state,
                    compact = compact,
                    onAction = onAction,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HistorySearchBar(
                    search = state.search,
                    isMenuOpen = state.isMenuOpen,
                    onAction = onAction,
                    modifier = Modifier
                        .widthIn(max = Dimensions.ContentMaxWidth)
                        .padding(horizontal = Dimensions.ScreenMargin)
                        .padding(top = Dimensions.SpacingMedium)
                )
                TeamFilterRow(
                    filters = state.filters,
                    onAction = onAction,
                    modifier = Modifier
                        .widthIn(max = Dimensions.ContentMaxWidth)
                        .padding(vertical = Dimensions.SpacingXSmall)
                )
                MatchList(
                    state = state,
                    compact = compact,
                    onAction = onAction,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * HIS-08: a lazy list keyed by match id, so hundreds of matches scroll smoothly and each card
 * keeps its place as others are deleted. Room is left below the last card for the floating
 * button.
 */
@Composable
private fun MatchList(
    state: HistoryUiState.Matches,
    compact: Boolean,
    onAction: (HistoryAction) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag(HistoryTestTags.LIST),
        contentPadding = PaddingValues(
            start = Dimensions.ScreenMargin,
            top = Dimensions.SpacingSmall,
            end = Dimensions.ScreenMargin,
            bottom = Dimensions.FabClearance
        ),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMediumPlus),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (state.cards.isEmpty()) {
            item(key = HistoryListKeys.NO_RESULTS) {
                NoResults(onAction = onAction)
            }
        }
        items(
            items = state.cards,
            key = { card -> card.id },
            contentType = { HistoryListKeys.CARD_TYPE }
        ) { card ->
            SwipeToDeleteCard(
                card = card,
                compact = compact,
                onOpen = { onAction(HistoryAction.MatchClicked(card.id)) },
                onDelete = { onAction(HistoryAction.DeleteMatchClicked(card.id)) },
                // Cards below a deleted one slide up and a restored one fades in. A deleted card
                // leaves at once: it is already swiped away, and if its deletion fails it comes
                // back as a new card, never one still swiped off the screen.
                modifier = Modifier
                    .widthIn(max = Dimensions.ContentMaxWidth)
                    .animateItem(fadeOutSpec = null)
            )
        }
    }
}

/** The search and team filter left nothing: say so, and offer every match again. */
@Composable
private fun NoResults(onAction: (HistoryAction) -> Unit) {
    val colors = CricketCompanionTheme.colors
    Column(
        modifier = Modifier
            .widthIn(max = Dimensions.ContentMaxWidth)
            .fillMaxWidth()
            .padding(vertical = Dimensions.SpacingXxLarge)
            .testTag(HistoryTestTags.NO_RESULTS),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Dimensions.IconHeadline)
        )
        Text(
            text = stringResource(R.string.history_no_results),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textGlare,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        Text(
            text = stringResource(R.string.history_no_results_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        OutlinedButton(
            onClick = { onAction(HistoryAction.ShowAllClicked) },
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(Dimensions.BorderThin, colors.fieldBorder),
            modifier = Modifier.testTag(HistoryTestTags.SHOW_ALL)
        ) {
            Text(
                text = stringResource(R.string.history_show_all).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textGlare
            )
        }
    }
}

/** The design's "+ New match" pill, in solid neon lime with a glow. */
@Composable
private fun NewMatchButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    GradientButton(
        onClick = onClick,
        brush = SolidColor(colors.lime),
        height = Dimensions.ActionButtonHeight,
        glowColor = colors.lime,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = Dimensions.SpacingXxLarge),
        modifier = modifier.testTag(HistoryTestTags.NEW_MATCH)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = null,
            modifier = Modifier.size(Dimensions.IconCta)
        )
        Text(
            text = stringResource(R.string.history_new_match).uppercase(),
            style = MaterialTheme.typography.titleSmall
        )
    }
}

@Composable
private fun LoadingContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(HistoryTestTags.LOADING),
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
            text = stringResource(R.string.history_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** HIS-09: "Match history couldn't be loaded." with "Try again". */
@Composable
private fun ErrorContent(onAction: (HistoryAction) -> Unit) {
    val colors = CricketCompanionTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimensions.SpacingXxLarge)
            .testTag(HistoryTestTags.ERROR),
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
            text = stringResource(R.string.history_error),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textGlare,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        GradientButton(
            onClick = { onAction(HistoryAction.RetryClicked) },
            brush = CricketCompanionTheme.brushes.primaryAction,
            height = Dimensions.ActionButtonHeight,
            modifier = Modifier
                .widthIn(max = Dimensions.SummaryPaneMaxWidth)
                .fillMaxWidth()
                .testTag(HistoryTestTags.ERROR_RETRY)
        ) {
            Text(
                text = stringResource(R.string.history_try_again).uppercase(),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

/** HIS-05: "No matches yet" and a way to start one. */
@Composable
private fun EmptyContent(onAction: (HistoryAction) -> Unit) {
    val colors = CricketCompanionTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimensions.SpacingXxLarge)
            .testTag(HistoryTestTags.EMPTY),
        verticalArrangement = Arrangement.spacedBy(
            Dimensions.SpacingMedium,
            Alignment.CenterVertically
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconTile(
            icon = R.drawable.ic_history,
            accent = colors.lime,
            size = Dimensions.TeamBadgeSize,
            iconSize = Dimensions.IconXxLarge,
            bordered = true
        )
        Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textGlare,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            }
        )
        Text(
            text = stringResource(R.string.history_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        GradientButton(
            onClick = { onAction(HistoryAction.NewMatchClicked) },
            brush = CricketCompanionTheme.brushes.primaryAction,
            height = Dimensions.ActionButtonHeight,
            glowColor = colors.lime,
            modifier = Modifier
                .padding(top = Dimensions.SpacingMedium)
                .widthIn(max = Dimensions.SummaryPaneMaxWidth)
                .fillMaxWidth()
                .testTag(HistoryTestTags.EMPTY_START)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                modifier = Modifier.size(Dimensions.IconXLarge)
            )
            Text(
                text = stringResource(R.string.history_start_match).uppercase(),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

/** At this text scale and above, a card's score moves under the team name. */
private const val LARGE_FONT_SCALE = 1.5f

/** Keys and content types for the lazy list (guidelines §3; cards use the match id, HIS-08). */
internal object HistoryListKeys {
    const val NO_RESULTS = "no_results"
    const val CARD_TYPE = "match_card"
}

@ThemePreviews
@Composable
private fun HistoryMatchesPreview() {
    CricketCompanionTheme {
        HistoryScreen(state = HistoryPreviews.matches(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun HistoryFilteredPreview() {
    CricketCompanionTheme {
        HistoryScreen(state = HistoryPreviews.matches(team = "Street Tigers"), onAction = {})
    }
}

@PreviewScreenSizes
@Composable
private fun HistoryScreenSizesPreview() {
    CricketCompanionTheme {
        HistoryScreen(state = HistoryPreviews.matches(), onAction = {})
    }
}

@PreviewFontScale
@Composable
private fun HistoryFontScalePreview() {
    CricketCompanionTheme {
        HistoryScreen(state = HistoryPreviews.matches(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun HistoryNothingFoundPreview() {
    CricketCompanionTheme {
        HistoryScreen(state = HistoryPreviews.nothingFound(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun HistoryEmptyPreview() {
    CricketCompanionTheme {
        HistoryScreen(state = HistoryUiState.Empty(), onAction = {})
    }
}

@ThemePreviews
@Composable
private fun HistoryErrorPreview() {
    CricketCompanionTheme {
        HistoryScreen(state = HistoryUiState.Error, onAction = {})
    }
}

@ThemePreviews
@Composable
private fun HistoryLoadingPreview() {
    CricketCompanionTheme {
        HistoryScreen(state = HistoryUiState.Loading, onAction = {})
    }
}

@ThemePreviews
@Composable
private fun HistoryClearDialogPreview() {
    CricketCompanionTheme {
        HistoryScreen(state = HistoryPreviews.clearDialog(), onAction = {})
    }
}
