package com.gullycricket.feature.setup.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.GradientButton
import com.gullycricket.core.designsystem.components.NeonCard
import com.gullycricket.core.designsystem.components.TeamBadge
import com.gullycricket.core.designsystem.components.rememberPressScale
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.Motion
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.feature.setup.SetupTestTags
import com.gullycricket.feature.setup.TeamFieldUi
import com.gullycricket.feature.setup.TossUi
import com.gullycricket.feature.setup.emptyTeamField

/** SET-05 and SET-06: the toss result with its Flip button, then who bats first. */
@Composable
fun TossCard(
    toss: TossUi,
    teamOne: TeamFieldUi,
    teamTwo: TeamFieldUi,
    battingFirst: TeamSide,
    compact: Boolean,
    onFlip: () -> Unit,
    onBattingFirstSelected: (TeamSide) -> Unit,
    modifier: Modifier = Modifier
) {
    NeonCard(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMediumPlus)
    ) {
        TossBar(toss = toss, onFlip = onFlip)
        Column(verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall)) {
            Text(
                text = stringResource(R.string.setup_batting_first_label).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (compact) {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)
                ) {
                    listOf(teamOne, teamTwo).forEach { team ->
                        BattingOption(
                            team = team,
                            selected = team.side == battingFirst,
                            onSelect = { onBattingFirstSelected(team.side) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)
                ) {
                    listOf(teamOne, teamTwo).forEach { team ->
                        BattingOption(
                            team = team,
                            selected = team.side == battingFirst,
                            onSelect = { onBattingFirstSelected(team.side) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TossBar(toss: TossUi, onFlip: () -> Unit) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.large
    val flipDescription = stringResource(R.string.setup_toss_button_description)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(Dimensions.BorderThin, colors.fieldBorder, shape)
            .padding(Dimensions.SpacingMedium),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TossCoin(flips = toss.flips)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.setup_toss_outcome).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = toss.summary.asString(),
                style = MaterialTheme.typography.titleSmall,
                color = colors.textGlare,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(SetupTestTags.TOSS_SUMMARY)
            )
        }
        GradientButton(
            onClick = onFlip,
            brush = CricketCompanionTheme.brushes.cyanToBlue,
            height = Dimensions.MediumButtonHeight,
            glowColor = colors.cyan,
            modifier = Modifier
                .testTag(SetupTestTags.TOSS_BUTTON)
                .semantics { contentDescription = flipDescription }
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_dice),
                contentDescription = null,
                modifier = Modifier.size(Dimensions.IconMedium)
            )
            Text(
                text = stringResource(R.string.setup_toss_button).uppercase(),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/**
 * The coin spins twice on every new toss. It remembers the last toss it spun for, so turning
 * the phone does not spin it again. The spin runs in the draw phase only.
 */
@Composable
private fun TossCoin(flips: Int) {
    val colors = CricketCompanionTheme.colors
    val rotation = remember { Animatable(0f) }
    var spunFor by rememberSaveable { mutableIntStateOf(flips) }
    LaunchedEffect(flips) {
        if (flips > spunFor) {
            spunFor = flips
            rotation.snapTo(0f)
            rotation.animateTo(
                targetValue = Motion.COIN_FLIP_DEGREES,
                animationSpec = tween(Motion.COIN_FLIP_MILLIS, easing = FastOutSlowInEasing)
            )
        }
    }
    Box(
        modifier = Modifier
            .size(Dimensions.CoinSize)
            .graphicsLayer {
                rotationY = rotation.value
                cameraDistance = Motion.COIN_CAMERA_DISTANCE * density
            }
            .shadow(
                Dimensions.GlowSmall,
                CircleShape,
                ambientColor = colors.cyan,
                spotColor = colors.cyan
            )
            .clip(CircleShape)
            .background(CricketCompanionTheme.brushes.cyanToBlue),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_coin),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(Dimensions.IconXLarge)
        )
    }
}

@Composable
private fun BattingOption(
    team: TeamFieldUi,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CricketCompanionTheme.colors
    val teamColors = CricketCompanionTheme.team(team.side)
    val shape = MaterialTheme.shapes.large
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interactionSource)
    val glow = if (selected) {
        Modifier.shadow(
            Dimensions.GlowSmall,
            shape,
            ambientColor = teamColors.accent,
            spotColor = teamColors.accent
        )
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(glow)
            .clip(shape)
            .background(
                if (selected) {
                    teamColors.selected
                } else {
                    SolidColor(MaterialTheme.colorScheme.surfaceContainer)
                }
            )
            .border(
                Dimensions.BorderThin,
                if (selected) teamColors.accent else colors.fieldBorder,
                shape
            )
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.RadioButton,
                onClick = onSelect
            )
            .padding(Dimensions.SpacingMedium)
            .testTag(SetupTestTags.battingFirst(team.side)),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmallPlus),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val badgeShape = MaterialTheme.shapes.medium
        TeamBadge(
            initials = team.initials.asString(),
            brush = SolidColor(
                if (selected) colors.ink else teamColors.accent.copy(alpha = NeonAlpha.TINT)
            ),
            size = Dimensions.TeamBadgeSmallSize,
            textStyle = CricketCompanionTheme.typography.badgeSmall,
            contentColor = teamColors.accent,
            shape = badgeShape,
            modifier = Modifier.border(
                Dimensions.BorderThin,
                teamColors.accent.copy(alpha = NeonAlpha.BORDER_STRONG),
                badgeShape
            )
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.setup_bats_first).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    colors.ink.copy(alpha = NeonAlpha.INK_MUTED)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Text(
                text = team.displayName.asString(),
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.ink else colors.textGlare,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@ThemePreviews
@Composable
private fun TossCardPreview() {
    CricketCompanionTheme {
        TossCard(
            toss = TossUi(),
            teamOne = emptyTeamField(TeamSide.TEAM_ONE),
            teamTwo = emptyTeamField(TeamSide.TEAM_TWO),
            battingFirst = TeamSide.TEAM_TWO,
            compact = false,
            onFlip = {},
            onBattingFirstSelected = {},
            modifier = Modifier.padding(Dimensions.SpacingLarge)
        )
    }
}
