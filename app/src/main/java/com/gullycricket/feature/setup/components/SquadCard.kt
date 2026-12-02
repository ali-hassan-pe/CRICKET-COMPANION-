package com.gullycricket.feature.setup.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.IconTile
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.Motion
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.UiText
import com.gullycricket.core.ui.asString
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.feature.setup.PlayerFieldUi
import com.gullycricket.feature.setup.SetupTestTags
import com.gullycricket.feature.setup.SquadUi
import com.gullycricket.feature.setup.squadUi

/**
 * One team's optional player names. Closed it is a single row ("6 players · 2 named"); open it
 * shows a field per player, two to a row on wider screens. Unnamed players appear on the
 * scorepad as "Player 3".
 */
@Composable
fun SquadCard(
    squad: SquadUi,
    compact: Boolean,
    onToggle: () -> Unit,
    onNameChange: (index: Int, name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = CricketCompanionTheme.team(squad.side).accent
    val shape = MaterialTheme.shapes.large
    val teamName = squad.teamName.asString()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(Dimensions.BorderThin, CricketCompanionTheme.colors.cardBorder, shape)
            .testTag(SetupTestTags.squadCard(squad.side))
    ) {
        val toggleLabel = stringResource(
            if (squad.isOpen) R.string.setup_squad_hide else R.string.setup_squad_show,
            teamName
        )
        val toggleState = stringResource(
            if (squad.isOpen) R.string.setup_squad_state_open else R.string.setup_squad_state_closed
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimensions.MinTouchTarget)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(),
                    role = Role.Button,
                    onClickLabel = toggleLabel,
                    onClick = onToggle
                )
                .semantics { stateDescription = toggleState }
                .testTag(SetupTestTags.squadToggle(squad.side))
                .padding(Dimensions.SpacingMediumPlus),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(
                icon = R.drawable.ic_groups,
                accent = accent,
                size = Dimensions.IconTileLarge,
                iconSize = Dimensions.IconLarge,
                bordered = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = teamName,
                    style = MaterialTheme.typography.titleSmall,
                    color = CricketCompanionTheme.colors.textGlare,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = squad.summary.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                painter = painterResource(
                    if (squad.isOpen) R.drawable.ic_expand_less else R.drawable.ic_expand_more
                ),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(Dimensions.IconXxLarge)
            )
        }
        AnimatedVisibility(
            visible = squad.isOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            PlayerFields(
                squad = squad,
                teamName = teamName,
                columns = if (compact) 1 else 2,
                onNameChange = onNameChange
            )
        }
    }
}

@Composable
private fun PlayerFields(
    squad: SquadUi,
    teamName: String,
    columns: Int,
    onNameChange: (index: Int, name: String) -> Unit
) {
    val lastIndex = squad.players.lastIndex
    Column(
        modifier = Modifier.padding(
            start = Dimensions.SpacingMediumPlus,
            end = Dimensions.SpacingMediumPlus,
            bottom = Dimensions.SpacingMediumPlus
        ),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)
    ) {
        squad.players.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall)) {
                row.forEach { player ->
                    PlayerNameField(
                        player = player,
                        side = squad.side,
                        teamName = teamName,
                        isLast = player.index == lastIndex,
                        onNameChange = { name -> onNameChange(player.index, name) },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Keeps a lone last field half width, in line with the column above it.
                repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PlayerNameField(
    player: PlayerFieldUi,
    side: TeamSide,
    teamName: String,
    isLast: Boolean,
    onNameChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CricketCompanionTheme.colors
    val scheme = MaterialTheme.colorScheme
    val accent = CricketCompanionTheme.team(side).accent
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            player.error != null -> scheme.error
            focused -> accent
            else -> colors.fieldBorder
        },
        animationSpec = tween(Motion.COLOR_CHANGE_MILLIS),
        label = "playerFieldBorder"
    )
    val fieldLabel = stringResource(R.string.setup_player_field, teamName, player.index + 1)
    val errorText = player.error?.asString()
    val shape = MaterialTheme.shapes.medium
    Column(modifier = modifier) {
        BasicTextField(
            value = player.name,
            onValueChange = onNameChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(SetupTestTags.playerField(side, player.index))
                .semantics {
                    contentDescription = fieldLabel
                    if (errorText != null) error(errorText)
                },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textGlare),
            singleLine = true,
            cursorBrush = SolidColor(accent),
            interactionSource = interactionSource,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = false,
                imeAction = if (isLast) ImeAction.Done else ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Next) },
                onDone = { focusManager.clearFocus() }
            ),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .heightIn(min = Dimensions.NameFieldMinHeight)
                        .clip(shape)
                        .background(scheme.surfaceContainer)
                        .border(Dimensions.BorderThin, borderColor, shape)
                        .padding(horizontal = Dimensions.SpacingMedium),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (player.name.isEmpty()) {
                        Text(
                            text = player.placeholder.asString(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.placeholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            }
        )
        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.error,
                modifier = Modifier
                    .padding(top = Dimensions.SpacingXxSmall)
                    .testTag(SetupTestTags.playerError(side, player.index))
            )
        }
    }
}

@ThemePreviews
@Composable
private fun SquadCardPreview() {
    CricketCompanionTheme {
        Surface {
            SquadCard(
                squad = squadUi(
                    side = TeamSide.TEAM_ONE,
                    teamName = UiText.Dynamic("Gully Kings"),
                    names = listOf("Sameer", "Ali", "", "Bilal", "", ""),
                    playersPerSide = 6,
                    isOpen = true,
                    errors = emptyList()
                ),
                compact = false,
                onToggle = {},
                onNameChange = { _, _ -> }
            )
        }
    }
}
