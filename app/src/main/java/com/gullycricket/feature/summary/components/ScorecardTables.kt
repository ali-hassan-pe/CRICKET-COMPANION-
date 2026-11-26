package com.gullycricket.feature.summary.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.summary.BatterRowUi
import com.gullycricket.feature.summary.BowlerRowUi
import com.gullycricket.feature.summary.SummaryPreviews
import com.gullycricket.feature.summary.SummaryTestTags
import com.gullycricket.feature.summary.SummaryUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

// The batting and bowling cards. Each row is one TalkBack stop, read as a sentence. With large
// text or on a small phone the numbers move under the name instead of into narrow columns.

/** Every batter, in batting order: runs (balls), fours/sixes, strike rate and how out. */
@Composable
fun BattingCard(
    innings: Int,
    batters: ImmutableList<BatterRowUi>,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    TableCard(modifier = modifier) {
        TableHeader(
            title = stringResource(R.string.summary_batter),
            spoken = stringResource(R.string.summary_batting),
            columns = if (compact) {
                persistentListOf()
            } else {
                persistentListOf(
                    TableColumn(
                        stringResource(R.string.summary_runs_balls),
                        Dimensions.ColumnRunsWidth
                    ),
                    TableColumn(
                        stringResource(R.string.summary_fours_sixes),
                        Dimensions.ColumnPairWidth
                    ),
                    TableColumn(
                        stringResource(R.string.summary_strike_rate),
                        Dimensions.ColumnRateWidth
                    )
                )
            }
        )
        batters.forEach { batter ->
            key(batter.player) {
                BatterRow(innings = innings, batter = batter, compact = compact)
            }
        }
    }
}

/** Every bowler, in the order they first bowled: overs, maidens, runs, wickets, economy. */
@Composable
fun BowlingCard(
    innings: Int,
    bowlers: ImmutableList<BowlerRowUi>,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    TableCard(modifier = modifier) {
        TableHeader(
            title = stringResource(R.string.summary_bowler),
            spoken = stringResource(R.string.summary_bowling),
            columns = if (compact) {
                persistentListOf()
            } else {
                persistentListOf(
                    TableColumn(
                        stringResource(R.string.summary_overs_short),
                        Dimensions.ColumnPairWidth
                    ),
                    TableColumn(
                        stringResource(R.string.summary_maidens_short),
                        Dimensions.ColumnCountWidth
                    ),
                    TableColumn(
                        stringResource(R.string.summary_runs_short),
                        Dimensions.ColumnCountWidth
                    ),
                    TableColumn(
                        stringResource(R.string.summary_wickets_short),
                        Dimensions.ColumnCountWidth
                    ),
                    TableColumn(
                        stringResource(R.string.summary_economy_short),
                        Dimensions.ColumnRateWidth
                    )
                )
            }
        )
        bowlers.forEach { bowler ->
            key(bowler.player) {
                BowlerRow(innings = innings, bowler = bowler, compact = compact)
            }
        }
    }
}

@Composable
private fun TableCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(Dimensions.BorderThin, CricketCompanionTheme.colors.cardBorder, shape)
            .padding(Dimensions.SpacingSmallPlus),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall),
        content = content
    )
}

/** A numbers column: its heading and its width. */
@Immutable
private data class TableColumn(val label: String, val width: Dp)

/** "BATTER   R (B)  4S/6S  SR", read by TalkBack as the heading "Batting". */
@Composable
private fun TableHeader(title: String, spoken: String, columns: ImmutableList<TableColumn>) {
    val lineColor = CricketCompanionTheme.colors.cardBorder
    val style = MaterialTheme.typography.labelSmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val stroke = Dimensions.BorderThin.toPx()
                val y = size.height - stroke / 2
                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), stroke)
            }
            .padding(horizontal = Dimensions.SpacingSmall)
            .padding(bottom = Dimensions.SpacingXSmall)
            .clearAndSetSemantics {
                contentDescription = spoken
                heading()
            },
        horizontalArrangement = Arrangement.spacedBy(Dimensions.ColumnGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = style,
            color = color,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        columns.forEach { column ->
            Text(
                text = column.label.uppercase(),
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.End,
                modifier = Modifier.width(column.width)
            )
        }
    }
}

@Composable
private fun BatterRow(innings: Int, batter: BatterRowUi, compact: Boolean) {
    val colors = CricketCompanionTheme.colors
    val typography = CricketCompanionTheme.typography
    val winning = batter.winningHit != null
    val spoken = batter.spoken.asString()
    val shape = MaterialTheme.shapes.small
    val highlight = if (winning) {
        Modifier
            .clip(shape)
            .background(colors.lime.copy(alpha = NeonAlpha.HIGHLIGHT))
            .border(Dimensions.BorderThin, colors.lime.copy(alpha = NeonAlpha.BORDER), shape)
    } else {
        Modifier
    }
    val rowModifier = Modifier
        .fillMaxWidth()
        .then(highlight)
        .padding(horizontal = Dimensions.SpacingSmall, vertical = Dimensions.SpacingXSmall)
        .semantics(mergeDescendants = true) { contentDescription = spoken }
        .testTag(SummaryTestTags.batter(innings, batter.player))
    if (compact) {
        Column(
            modifier = rowModifier,
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingHairline)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BatterName(batter, modifier = Modifier.weight(1f))
                Runs(batter)
            }
            HowOut(batter)
            Text(
                text = stringResource(
                    R.string.summary_compact_line,
                    stringResource(
                        R.string.summary_boundaries_labeled,
                        batter.boundaries.asString()
                    ),
                    stringResource(
                        R.string.summary_strike_rate_labeled,
                        batter.strikeRate.asString()
                    )
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(Dimensions.ColumnGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BatterName(batter)
                HowOut(batter)
            }
            Runs(batter, modifier = Modifier.width(Dimensions.ColumnRunsWidth))
            NumberCell(
                text = batter.boundaries.asString(),
                width = Dimensions.ColumnPairWidth,
                style = typography.tableNumber,
                color = MaterialTheme.colorScheme.onSurface
            )
            NumberCell(
                text = batter.strikeRate.asString(),
                width = Dimensions.ColumnRateWidth,
                style = typography.tableNumber,
                color = if (winning) colors.lime else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun BatterName(batter: BatterRowUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val winning = batter.winningHit != null
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (winning) {
            Icon(
                painter = painterResource(R.drawable.ic_star),
                contentDescription = null,
                tint = colors.lime,
                modifier = Modifier.size(Dimensions.IconXSmall)
            )
        }
        Text(
            text = batter.name.asString(),
            style = CricketCompanionTheme.typography.tableName,
            color = if (winning) colors.lime else colors.textGlare,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * "caught b Farhan", with "WINNING FOUR" beside it for the batter who hit the winning runs. The
 * label moves to its own line rather than cut the dismissal short.
 */
// FlowRow is still marked experimental in Compose 1.7; its basic use is settled.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HowOut(batter: BatterRowUi) {
    val colors = CricketCompanionTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingHairline)
    ) {
        Text(
            text = batter.howOut.asString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        batter.winningHit?.let { hit ->
            Text(
                text = hit.asString().uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.lime,
                maxLines = 1,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(colors.lime.copy(alpha = NeonAlpha.BORDER_SOFT))
                    .padding(
                        horizontal = Dimensions.SpacingXSmall,
                        vertical = Dimensions.SpacingHairline
                    )
            )
        }
    }
}

/** "28 (11)": the runs bold, the balls quieter. */
@Composable
private fun Runs(batter: BatterRowUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val typography = CricketCompanionTheme.typography
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingHairline, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = batter.runs.toString(),
            style = typography.tableRuns,
            color = if (batter.winningHit != null) colors.lime else colors.textGlare,
            maxLines = 1
        )
        Text(
            text = batter.balls.asString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun BowlerRow(innings: Int, bowler: BowlerRowUi, compact: Boolean) {
    val colors = CricketCompanionTheme.colors
    val typography = CricketCompanionTheme.typography
    val spoken = bowler.spoken.asString()
    val rowModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = Dimensions.SpacingSmall, vertical = Dimensions.SpacingXSmall)
        .semantics(mergeDescendants = true) { contentDescription = spoken }
        .testTag(SummaryTestTags.bowler(innings, bowler.player))
    val name = @Composable { nameModifier: Modifier ->
        Text(
            text = bowler.name.asString(),
            style = typography.tableName,
            color = colors.textGlare,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = nameModifier
        )
    }
    if (compact) {
        Column(
            modifier = rowModifier,
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingHairline)
        ) {
            name(Modifier)
            Text(
                text = stringResource(
                    R.string.summary_compact_line,
                    bowler.figures.asString(),
                    stringResource(R.string.summary_economy, bowler.economy.asString())
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(Dimensions.ColumnGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            name(Modifier.weight(1f))
            val onSurface = MaterialTheme.colorScheme.onSurface
            NumberCell(
                bowler.overs.asString(),
                Dimensions.ColumnPairWidth,
                typography.tableNumber,
                onSurface
            )
            NumberCell(
                bowler.maidens.toString(),
                Dimensions.ColumnCountWidth,
                typography.tableNumber,
                onSurface
            )
            NumberCell(
                bowler.runs.toString(),
                Dimensions.ColumnCountWidth,
                typography.tableNumber,
                onSurface
            )
            NumberCell(
                text = bowler.wickets.toString(),
                width = Dimensions.ColumnCountWidth,
                style = typography.tableRuns,
                color = if (bowler.wickets > 0) colors.lime else onSurface
            )
            NumberCell(
                bowler.economy.asString(),
                Dimensions.ColumnRateWidth,
                typography.tableNumber,
                onSurface
            )
        }
    }
}

@Composable
private fun NumberCell(text: String, width: Dp, style: TextStyle, color: Color) {
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        textAlign = TextAlign.End,
        modifier = Modifier.width(width)
    )
}

@ThemePreviews
@Composable
private fun ScorecardTablesPreview() {
    CricketCompanionTheme {
        Surface {
            val innings = (SummaryPreviews.chaseWon() as SummaryUiState.Ready).innings.last()
            Column(
                modifier = Modifier.padding(Dimensions.SpacingLarge),
                verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium)
            ) {
                BattingCard(innings = innings.number, batters = innings.batters, compact = false)
                BowlingCard(innings = innings.number, bowlers = innings.bowlers, compact = true)
            }
        }
    }
}
