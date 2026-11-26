package com.gullycricket.feature.summary.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.summary.FormatUi
import com.gullycricket.feature.summary.SummaryPreviews
import com.gullycricket.feature.summary.SummaryTestTags
import com.gullycricket.feature.summary.SummaryUiState

/**
 * SUM-03 as the design's chips ("5 OV / SIDE", "6 PLAYERS (ALL OUT AT 5)"), read by TalkBack as
 * one line ("5 overs per side, 6 players per team"), and when the match finished.
 */
// FlowRow is still marked experimental in Compose 1.7; its basic use is settled.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchInfoCard(format: FormatUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.medium
    val spokenFormat = format.spoken.asString()
    val finishedAt = format.finishedAt.asString()
    val spokenTime = stringResource(R.string.summary_finished_spoken, finishedAt)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(Dimensions.BorderThin, colors.cardBorder, shape)
            .padding(Dimensions.SpacingMedium),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)
    ) {
        FlowRow(
            modifier = Modifier
                .testTag(SummaryTestTags.FORMAT)
                .clearAndSetSemantics { contentDescription = spokenFormat },
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall)
        ) {
            InfoChip(icon = R.drawable.ic_flag, text = format.overs.asString(), tint = colors.lime)
            InfoChip(
                icon = R.drawable.ic_groups,
                text = format.players.asString(),
                tint = colors.cyan
            )
        }
        HorizontalDivider(thickness = Dimensions.BorderThin, color = colors.cardBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { contentDescription = spokenTime }
                .testTag(SummaryTestTags.FINISHED_AT),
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
                text = stringResource(R.string.summary_finished),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = finishedAt,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun InfoChip(@DrawableRes icon: Int, text: String, tint: Color) {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(Dimensions.BorderThin, CricketCompanionTheme.colors.cardBorder, shape)
            .padding(
                horizontal = Dimensions.SpacingSmallPlus,
                vertical = Dimensions.SpacingXxSmall
            ),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(Dimensions.IconSmall)
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = CricketCompanionTheme.colors.textGlare
        )
    }
}

@ThemePreviews
@Composable
private fun MatchInfoCardPreview() {
    CricketCompanionTheme {
        Surface {
            val ready = SummaryPreviews.chaseWon() as SummaryUiState.Ready
            MatchInfoCard(
                format = ready.format,
                modifier = Modifier.padding(Dimensions.SpacingLarge)
            )
        }
    }
}
