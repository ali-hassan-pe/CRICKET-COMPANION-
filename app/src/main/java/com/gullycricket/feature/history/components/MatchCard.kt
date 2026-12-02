package com.gullycricket.feature.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.TeamBadge
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.Motion
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.history.HistoryPreviews
import com.gullycricket.feature.history.HistoryTestTags
import com.gullycricket.feature.history.InningsLineUi
import com.gullycricket.feature.history.InningsOutcome
import com.gullycricket.feature.history.MatchCardUi
import kotlinx.coroutines.flow.first

/**
 * HIS-07: a match card that deletes itself when swiped towards the start edge (left, or right in
 * right-to-left languages), over a red "Delete" strip. A swipe must cross most of the card, so a
 * sideways nudge while scrolling never deletes anything. TalkBack users get the same through the
 * card's "Delete match" action.
 */
@Composable
fun SwipeToDeleteCard(
    card: MatchCardUi,
    compact: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnDelete by rememberUpdatedState(onDelete)
    // Deliberately not remembered across the screen being rebuilt: a card always starts
    // un-swiped. A card brought back by Undo keeps its match id, and a saved swipe state would
    // bring it back already swiped off the screen.
    val state = remember(card.id) {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            positionalThreshold = { distance -> distance * Motion.SWIPE_DELETE_FRACTION }
        )
    }
    // Deletes once, when the swipe has carried the card past the threshold. Watching the state
    // (rather than vetoing changes) means a card that comes back is never deleted twice.
    LaunchedEffect(state) {
        snapshotFlow { state.currentValue }
            .first { value -> value == SwipeToDismissBoxValue.EndToStart }
        currentOnDelete()
    }
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) DeleteStrip()
        },
        modifier = modifier,
        enableDismissFromStartToEnd = false
    ) {
        MatchCard(card = card, compact = compact, onOpen = onOpen, onDelete = onDelete)
    }
}

/** What a swipe uncovers: the card's place, in wicket red, with "Delete" at the far end. */
@Composable
private fun DeleteStrip() {
    val colors = CricketCompanionTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(MaterialTheme.shapes.large)
            .background(colors.crimsonDeep)
            .padding(horizontal = Dimensions.SpacingXxLarge),
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = null,
                tint = colors.textGlare,
                modifier = Modifier.size(Dimensions.IconXLarge)
            )
            Text(
                text = stringResource(R.string.history_swipe_delete).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textGlare
            )
        }
    }
}

/**
 * HIS-02: one saved match. When it finished, its format, the result with a trophy (or "Tied"),
 * how it was won, and both innings in batting order. The whole card opens the scorecard (HIS-04),
 * and TalkBack reads it as one item that announces "Open scorecard" (HIS-10).
 */
@Composable
fun MatchCard(
    card: MatchCardUi,
    compact: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.large
    val winner = card.winner?.let { CricketCompanionTheme.team(it) }
    val accent = winner?.accent
    val stripe: Brush = winner?.bar ?: SolidColor(MaterialTheme.colorScheme.onSurfaceVariant)
    val spoken = card.spoken.asString()
    val openLabel = stringResource(R.string.history_open_action)
    val deleteLabel = stringResource(R.string.history_delete_action)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(HistoryTestTags.card(card.id))
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .drawBehind {
                // The design's glowing bar down the leading edge: the winner's colours.
                val width = Dimensions.AccentBarWidth.toPx()
                val left = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
                drawRect(stripe, Offset(left, 0f), Size(width, size.height))
            }
            .border(
                Dimensions.BorderThin,
                accent?.copy(alpha = NeonAlpha.BORDER_SOFT) ?: colors.cardBorder,
                shape
            )
            .clickable(onClickLabel = openLabel, onClick = onOpen)
            .semantics {
                contentDescription = spoken
                customActions = listOf(
                    CustomAccessibilityAction(deleteLabel) {
                        onDelete()
                        true
                    }
                )
            }
            .padding(
                start = Dimensions.SpacingLarge + Dimensions.AccentBarWidth,
                top = Dimensions.SpacingLarge,
                end = Dimensions.SpacingLarge,
                bottom = Dimensions.SpacingMedium
            ),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium)
    ) {
        MetaRow(card)
        ResultLines(card = card, accent = accent)
        card.innings.forEach { innings ->
            InningsRow(matchId = card.id, innings = innings, compact = compact)
        }
        CardFooter(linkColor = accent ?: colors.lime)
    }
}

/** "Today, 4:45 PM  LATEST" at the start, "5 ov · 6 players" at the end, wrapping when tight. */
@Composable
private fun MetaRow(card: MatchCardUi) {
    val colors = CricketCompanionTheme.colors
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall)
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .padding(end = Dimensions.SpacingSmall),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = card.finishedAt.asString(),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textGlare,
                modifier = Modifier.testTag(HistoryTestTags.date(card.id))
            )
            if (card.isLatest) {
                Chip(
                    text = stringResource(R.string.history_latest),
                    accent = colors.lime,
                    modifier = Modifier.testTag(HistoryTestTags.latest(card.id))
                )
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .clip(CircleShape)
                .background(colors.raised)
                .border(Dimensions.BorderThin, colors.keyBorder, CircleShape)
                .padding(
                    horizontal = Dimensions.SpacingSmallPlus,
                    vertical = Dimensions.SpacingHairline
                ),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_schedule),
                contentDescription = null,
                tint = colors.lime,
                modifier = Modifier.size(Dimensions.IconXSmall)
            )
            Text(
                text = card.format.asString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(HistoryTestTags.format(card.id))
            )
        }
    }
}

/** The result in the winner's colour with a trophy, or "Match tied"; then how it was won. */
@Composable
private fun ResultLines(card: MatchCardUi, accent: Color?) {
    val colors = CricketCompanionTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = card.result.asString(),
                style = MaterialTheme.typography.titleLarge,
                color = accent ?: colors.textGlare,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .testTag(HistoryTestTags.result(card.id))
            )
            if (accent != null) {
                Icon(
                    painter = painterResource(R.drawable.ic_trophy),
                    contentDescription = null,
                    tint = colors.amber,
                    modifier = Modifier.size(Dimensions.IconLarge)
                )
            } else {
                Chip(text = stringResource(R.string.history_tied), accent = colors.amber)
            }
        }
        Text(
            text = card.story.asString(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag(HistoryTestTags.story(card.id))
        )
    }
}

/**
 * One innings: the team's badge, name and how it batted, then its score. The winner is drawn
 * bright and the other side dimmed; in a tie both are bright. On small phones and with large
 * text the score moves under the name.
 */
@Composable
private fun InningsRow(matchId: String, innings: InningsLineUi, compact: Boolean) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(Dimensions.BorderThin, colors.keyBorder, shape)
            .padding(Dimensions.SpacingMedium)
            .testTag(HistoryTestTags.innings(matchId, innings.number)),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InningsBadge(innings)
            TeamLines(innings = innings, modifier = Modifier.weight(1f))
            if (!compact) Score(matchId = matchId, innings = innings)
        }
        if (compact) {
            Score(
                matchId = matchId,
                innings = innings,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

/** Bright for the winner, grey for the other side, tinted in a tie. */
@Composable
private fun InningsBadge(innings: InningsLineUi) {
    val team = CricketCompanionTheme.team(innings.side)
    val initials = innings.initials.asString()
    when (innings.outcome) {
        InningsOutcome.WON -> TeamBadge(
            initials = initials,
            brush = team.badge,
            size = Dimensions.HistoryBadgeSize,
            textStyle = CricketCompanionTheme.typography.badgeSmall,
            glowColor = team.accent
        )

        InningsOutcome.LOST -> TeamBadge(
            initials = initials,
            brush = SolidColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            size = Dimensions.HistoryBadgeSize,
            textStyle = CricketCompanionTheme.typography.badgeSmall,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )

        InningsOutcome.TIED -> TeamBadge(
            initials = initials,
            brush = SolidColor(team.accent.copy(alpha = NeonAlpha.TINT)),
            size = Dimensions.HistoryBadgeSize,
            textStyle = CricketCompanionTheme.typography.badgeSmall,
            contentColor = team.accent
        )
    }
}

/** The team name, a "Won" tag for the winner, and "Batted 1st · RR 12.40". */
@Composable
private fun TeamLines(innings: InningsLineUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val dim = innings.outcome == InningsOutcome.LOST
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingHairline)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingHairline)
        ) {
            Text(
                text = innings.team.asString(),
                style = MaterialTheme.typography.titleSmall,
                color = if (dim) MaterialTheme.colorScheme.onSurfaceVariant else colors.textGlare,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            if (innings.outcome == InningsOutcome.WON) {
                Chip(
                    text = stringResource(R.string.history_won),
                    accent = CricketCompanionTheme.team(innings.side).accent,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }
        Text(
            text = innings.role.asString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** "75/5 (4.5)": the score big and bold, the overs small, the winner's in its colour. */
@Composable
private fun Score(matchId: String, innings: InningsLineUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier.testTag(HistoryTestTags.score(matchId, innings.number)),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = innings.score.asString(),
            style = CricketCompanionTheme.typography.numberLarge,
            color = if (innings.outcome == InningsOutcome.LOST) dim else colors.textGlare,
            maxLines = 1
        )
        Text(
            text = innings.overs.asString(),
            style = MaterialTheme.typography.labelMedium,
            color = if (innings.outcome == InningsOutcome.WON) {
                CricketCompanionTheme.team(innings.side).accent
            } else {
                dim
            },
            maxLines = 1,
            modifier = Modifier.padding(bottom = Dimensions.SpacingHairline)
        )
    }
}

/** "Swipe to remove" and "SCORECARD SUMMARY ›": hints, since the whole card is the button. */
@Composable
private fun CardFooter(linkColor: Color) {
    val colors = CricketCompanionTheme.colors
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)) {
        HorizontalDivider(thickness = Dimensions.BorderThin, color = colors.keyBorder)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall)
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(end = Dimensions.SpacingSmall),
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = null,
                    tint = dim,
                    modifier = Modifier.size(Dimensions.IconXSmall)
                )
                Text(
                    text = stringResource(R.string.history_swipe_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = dim
                )
            }
            Row(
                modifier = Modifier.align(Alignment.CenterVertically),
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingHairline),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.history_open).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = linkColor
                )
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = linkColor,
                    modifier = Modifier.size(Dimensions.IconMedium)
                )
            }
        }
    }
}

/** A small tinted tag: "LATEST", "WON", "TIED". */
@Composable
private fun Chip(text: String, accent: Color, modifier: Modifier = Modifier) {
    val shape = MaterialTheme.shapes.extraSmall
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        maxLines = 1,
        modifier = modifier
            .clip(shape)
            .background(accent.copy(alpha = NeonAlpha.TINT))
            .border(Dimensions.BorderThin, accent.copy(alpha = NeonAlpha.BORDER_STRONG), shape)
            .padding(horizontal = Dimensions.SpacingXSmall, vertical = Dimensions.SpacingHairline)
    )
}

@ThemePreviews
@Composable
private fun MatchCardPreview() {
    CricketCompanionTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            MatchCard(
                card = HistoryPreviews.card(),
                compact = false,
                onOpen = {},
                onDelete = {},
                modifier = Modifier.padding(Dimensions.SpacingLarge)
            )
        }
    }
}

@ThemePreviews
@Composable
private fun TiedMatchCardPreview() {
    CricketCompanionTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            MatchCard(
                card = HistoryPreviews.tiedCard(),
                compact = true,
                onOpen = {},
                onDelete = {},
                modifier = Modifier.padding(Dimensions.SpacingLarge)
            )
        }
    }
}
