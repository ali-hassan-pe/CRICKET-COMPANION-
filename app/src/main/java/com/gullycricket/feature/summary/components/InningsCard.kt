package com.gullycricket.feature.summary.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.summary.InningsUi
import com.gullycricket.feature.summary.SummaryPreviews
import com.gullycricket.feature.summary.SummaryTestTags
import com.gullycricket.feature.summary.SummaryUiState

/**
 * SUM-04 and SUM-05: one innings, with its batters, bowlers and extras. The winning innings has a
 * neon stripe and border, a trophy and the word "Winner", so the winner never rests on colour.
 * [compact] (a small phone or large text) stacks what would otherwise sit side by side.
 */
@Composable
fun InningsCard(innings: InningsUi, compact: Boolean, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val brushes = CricketCompanionTheme.brushes
    val shape = MaterialTheme.shapes.large
    val border = if (innings.isWinner) {
        colors.lime.copy(alpha = NeonAlpha.BORDER_STRONG)
    } else {
        colors.cardBorder
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(Dimensions.BorderThin, border, shape)
            .testTag(SummaryTestTags.innings(innings.number))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimensions.InningsStripeHeight)
                .background(if (innings.isWinner) brushes.winnerStripe else brushes.neutralStripe)
        )
        Column(
            modifier = Modifier.padding(Dimensions.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium)
        ) {
            InningsHeading(innings = innings, compact = compact)
            if (innings.batters.isNotEmpty()) {
                BattingCard(innings = innings.number, batters = innings.batters, compact = compact)
            }
            if (innings.bowlers.isNotEmpty()) {
                BowlingCard(innings = innings.number, bowlers = innings.bowlers, compact = compact)
            }
            ExtrasStrip(innings = innings, compact = compact)
        }
    }
}

/** The pills, team and score: one stop for TalkBack, read as a sentence. */
// FlowRow is still marked experimental in Compose 1.7; its basic use is settled.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InningsHeading(innings: InningsUi, compact: Boolean) {
    val spoken = innings.spoken.asString()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = spoken
                heading()
            }
            .testTag(SummaryTestTags.inningsHeader(innings.number)),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmallPlus)
    ) {
        if (compact) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
                verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall)
            ) {
                InningsPill(innings)
                StatusChip(innings)
            }
            RoleLabel(innings)
            TeamAndDetail(innings)
            Score(innings, alignEnd = false)
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InningsPill(innings)
                StatusChip(innings)
                // Takes all the room left, so "BATTED FIRST" only shortens when there is none.
                RoleLabel(innings, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium),
                verticalAlignment = Alignment.Bottom
            ) {
                TeamAndDetail(innings, modifier = Modifier.weight(1f))
                Score(innings, alignEnd = true)
            }
        }
    }
}

/** "2ND INNINGS": solid neon for the winners, navy for the others. */
@Composable
private fun InningsPill(innings: InningsUi) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.small
    val winner = innings.isWinner
    Text(
        text = innings.label.asString().uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = if (winner) colors.ink else colors.textGlare,
        maxLines = 1,
        modifier = Modifier
            .clip(shape)
            .background(if (winner) colors.lime else MaterialTheme.colorScheme.surfaceContainerLow)
            .border(Dimensions.BorderThin, if (winner) colors.lime else colors.cardBorder, shape)
            .padding(horizontal = Dimensions.SpacingSmallPlus, vertical = Dimensions.SpacingXxSmall)
    )
}

/** SUM-05: a trophy and "WINNER", or "RUNNER-UP". A tie shows neither. */
@Composable
private fun StatusChip(innings: InningsUi) {
    val colors = CricketCompanionTheme.colors
    when {
        innings.isWinner -> Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.lime.copy(alpha = NeonAlpha.TINT))
                .border(
                    Dimensions.BorderThin,
                    colors.lime.copy(alpha = NeonAlpha.BORDER_STRONG),
                    CircleShape
                )
                .padding(
                    horizontal = Dimensions.SpacingSmall,
                    vertical = Dimensions.SpacingHairline
                )
                .testTag(SummaryTestTags.winnerChip(innings.number)),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_trophy),
                contentDescription = null,
                tint = colors.lime,
                modifier = Modifier.size(Dimensions.IconXSmall)
            )
            Text(
                text = stringResource(R.string.summary_winner).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.lime,
                maxLines = 1
            )
        }

        innings.isRunnerUp -> Text(
            text = stringResource(R.string.summary_runner_up).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(Dimensions.BorderThin, colors.cardBorder, CircleShape)
                .padding(
                    horizontal = Dimensions.SpacingSmall,
                    vertical = Dimensions.SpacingHairline
                )
        )
    }
}

@Composable
private fun RoleLabel(
    innings: InningsUi,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start
) {
    Text(
        text = innings.role.asString().uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        modifier = modifier
    )
}

@Composable
private fun TeamAndDetail(innings: InningsUi, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = innings.team.asString(),
            style = MaterialTheme.typography.headlineMedium,
            color = CricketCompanionTheme.colors.textGlare,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = innings.detail.asString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Dimensions.SpacingXxSmall)
        )
    }
}

/** "75/5" over "4.5 / 5.0 ov (RR 15.51)". */
@Composable
private fun Score(innings: InningsUi, alignEnd: Boolean) {
    val colors = CricketCompanionTheme.colors
    val scoreStyle = CricketCompanionTheme.typography.scoreSummary
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    val wicketsColor = if (innings.isWinner) colors.lime else dim
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Row(
            modifier = Modifier.testTag(SummaryTestTags.inningsScore(innings.number)),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(text = innings.runs.toString(), style = scoreStyle, color = colors.textGlare)
            Text(
                text = stringResource(R.string.summary_score_separator),
                style = scoreStyle,
                color = wicketsColor
            )
            Text(text = innings.wickets.toString(), style = scoreStyle, color = wicketsColor)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall)) {
            Text(
                text = innings.overs.asString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = innings.runRate.asString(),
                style = MaterialTheme.typography.labelMedium,
                color = if (innings.isWinner) colors.lime else colors.amber,
                maxLines = 1
            )
        }
    }
}

/** "Extras: 3 (2 wd, 1 nb, 0 b)" and how the innings ended. */
// FlowRow is still marked experimental in Compose 1.7; its basic use is settled.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtrasStrip(innings: InningsUi, compact: Boolean) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.small
    val spoken = innings.extrasSpoken.asString()
    val modifier = Modifier
        .fillMaxWidth()
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        .border(Dimensions.BorderThin, colors.cardBorder, shape)
        .padding(horizontal = Dimensions.SpacingMedium, vertical = Dimensions.SpacingSmall)
        .testTag(SummaryTestTags.extras(innings.number))
        .clearAndSetSemantics { contentDescription = spoken }
    val extras = @Composable {
        Text(
            text = innings.extras.asString(),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textGlare
        )
    }
    val detail = @Composable {
        Text(
            text = innings.extrasDetail.asString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    val endColor = if (innings.isWinner) colors.lime else MaterialTheme.colorScheme.onSurfaceVariant
    val end = @Composable {
        Text(
            text = innings.end.asString().uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = endColor
        )
    }
    if (compact) {
        FlowRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall)
        ) {
            extras()
            detail()
            end()
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            extras()
            Box(modifier = Modifier.weight(1f)) { detail() }
            end()
        }
    }
}

@ThemePreviews
@Composable
private fun InningsCardPreview() {
    CricketCompanionTheme {
        Surface {
            val ready = SummaryPreviews.chaseWon() as SummaryUiState.Ready
            InningsCard(
                innings = ready.innings.last(),
                compact = false,
                modifier = Modifier.padding(Dimensions.SpacingLarge)
            )
        }
    }
}
