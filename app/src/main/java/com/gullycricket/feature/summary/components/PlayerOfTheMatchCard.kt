package com.gullycricket.feature.summary.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.summary.PlayerOfTheMatchUi
import com.gullycricket.feature.summary.SummaryPreviews
import com.gullycricket.feature.summary.SummaryTestTags
import com.gullycricket.feature.summary.SummaryUiState

/**
 * The player of the match, picked by the points formula, with what they did and their points.
 * One TalkBack stop. With large text the points move under the name.
 */
@Composable
fun PlayerOfTheMatchCard(
    player: PlayerOfTheMatchUi,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.large
    val spoken = player.spoken.asString()
    val cardModifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(CricketCompanionTheme.brushes.spotlightCard)
        .border(Dimensions.BorderThin, colors.cardBorder, shape)
        .padding(Dimensions.SpacingLarge)
        .testTag(SummaryTestTags.PLAYER_OF_THE_MATCH)
        .clearAndSetSemantics { contentDescription = spoken }
    if (compact) {
        Column(
            modifier = cardModifier,
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StarTile()
                PlayerDetails(player, modifier = Modifier.weight(1f))
            }
            PointsBox(player.points)
        }
    } else {
        Row(
            modifier = cardModifier,
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StarTile()
            PlayerDetails(player, modifier = Modifier.weight(1f))
            PointsBox(player.points)
        }
    }
}

@Composable
private fun StarTile() {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.large
    Box(
        modifier = Modifier
            .size(Dimensions.StarTileSize)
            .shadow(
                Dimensions.GlowMedium,
                shape,
                ambientColor = colors.lime,
                spotColor = colors.lime
            )
            .clip(shape)
            .background(CricketCompanionTheme.brushes.spotlight),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_star),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(Dimensions.IconCta)
        )
    }
}

@Composable
private fun PlayerDetails(player: PlayerOfTheMatchUi, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.summary_player_of_match).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = CricketCompanionTheme.colors.lime
        )
        Text(
            text = player.name.asString(),
            style = MaterialTheme.typography.titleMedium,
            color = CricketCompanionTheme.colors.textGlare,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = player.performance.asString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** The design's rating box, holding the formula's real points instead of a made-up rating. */
@Composable
private fun PointsBox(points: Int) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(Dimensions.BorderThin, colors.lime.copy(alpha = NeonAlpha.BORDER), shape)
            .padding(horizontal = Dimensions.SpacingMedium, vertical = Dimensions.SpacingXSmall),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.summary_points).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.lime
        )
        Text(
            text = points.toString(),
            style = CricketCompanionTheme.typography.oversValue,
            color = colors.textGlare
        )
    }
}

@ThemePreviews
@Composable
private fun PlayerOfTheMatchCardPreview() {
    CricketCompanionTheme {
        Surface {
            val ready = SummaryPreviews.chaseWon() as SummaryUiState.Ready
            ready.playerOfTheMatch?.let { player ->
                PlayerOfTheMatchCard(
                    player = player,
                    compact = false,
                    modifier = Modifier.padding(Dimensions.SpacingLarge)
                )
            }
        }
    }
}
