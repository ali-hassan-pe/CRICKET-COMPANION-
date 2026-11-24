package com.gullycricket.feature.setup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.IconTile
import com.gullycricket.core.designsystem.components.NeonCard
import com.gullycricket.core.designsystem.components.NeonIconButton
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.setup.PlayersUi
import com.gullycricket.feature.setup.SetupTestTags

/**
 * SET-04: players per side, 2 to 11, with the rule it sets ("All out at 5 wickets"). The
 * buttons switch off at the limits, and TalkBack announces each new count.
 */
@Composable
fun PlayersCard(
    players: PlayersUi,
    compact: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeonCard(modifier = modifier) {
        if (compact) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium)) {
                PlayersInfo(players)
                PlayersStepper(
                    players = players,
                    onDecrease = onDecrease,
                    onIncrease = onIncrease,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayersInfo(players, modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(Dimensions.SpacingMedium))
                PlayersStepper(players = players, onDecrease = onDecrease, onIncrease = onIncrease)
            }
        }
    }
}

@Composable
private fun PlayersInfo(players: PlayersUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(
                icon = R.drawable.ic_groups,
                accent = colors.lime,
                size = Dimensions.IconTileSmall,
                iconSize = Dimensions.IconMedium
            )
            Text(
                text = stringResource(R.string.setup_players_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textGlare
            )
        }
        AllOutRule(wickets = players.allOutWickets.asString())
    }
}

/** "All out at **5 wickets** (players − 1)", with the number of wickets in neon. */
@Composable
private fun AllOutRule(wickets: String) {
    val template = stringResource(R.string.setup_all_out_rule)
    val lime = CricketCompanionTheme.colors.lime
    val text = remember(template, wickets, lime) {
        val parts = template.split(ARGUMENT, limit = 2)
        buildAnnotatedString {
            append(parts.first())
            withStyle(SpanStyle(color = lime, fontWeight = FontWeight.Bold)) { append(wickets) }
            append(parts.getOrElse(1) { "" })
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag(SetupTestTags.ALL_OUT_RULE)
    )
}

@Composable
private fun PlayersStepper(
    players: PlayersUi,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = MaterialTheme.shapes.large
    val spoken = players.label.asString()
    Row(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(Dimensions.BorderThin, CricketCompanionTheme.colors.fieldBorder, shape)
            .padding(Dimensions.SpacingHairline),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeonIconButton(
            icon = R.drawable.ic_remove,
            contentDescription = stringResource(R.string.setup_players_decrease),
            onClick = onDecrease,
            enabled = players.canDecrease,
            size = Dimensions.StepperButtonSize,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            iconTint = CricketCompanionTheme.colors.textGlare,
            modifier = Modifier.testTag(SetupTestTags.PLAYERS_DECREASE)
        )
        Text(
            text = players.value.toString(),
            style = CricketCompanionTheme.typography.numberLarge,
            color = CricketCompanionTheme.colors.textGlare,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = Dimensions.StepperValueMinWidth)
                .testTag(SetupTestTags.PLAYERS_VALUE)
                .semantics {
                    contentDescription = spoken
                    liveRegion = LiveRegionMode.Polite
                }
        )
        NeonIconButton(
            icon = R.drawable.ic_add,
            contentDescription = stringResource(R.string.setup_players_increase),
            onClick = onIncrease,
            enabled = players.canIncrease,
            size = Dimensions.StepperButtonSize,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            iconTint = CricketCompanionTheme.colors.textGlare,
            modifier = Modifier.testTag(SetupTestTags.PLAYERS_INCREASE)
        )
    }
}

/** The placeholder Android's string formatting puts the wickets into. */
private const val ARGUMENT = "%1\$s"

@ThemePreviews
@Composable
private fun PlayersCardPreview() {
    CricketCompanionTheme {
        PlayersCard(
            players = PlayersUi(),
            compact = false,
            onDecrease = {},
            onIncrease = {},
            modifier = Modifier.padding(Dimensions.SpacingLarge)
        )
    }
}
