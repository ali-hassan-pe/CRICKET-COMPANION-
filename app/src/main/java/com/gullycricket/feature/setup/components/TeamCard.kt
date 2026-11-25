package com.gullycricket.feature.setup.components

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.TeamBadge
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.Motion
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.domain.match.TeamSide
import com.gullycricket.feature.setup.SetupTestTags
import com.gullycricket.feature.setup.TeamFieldUi
import com.gullycricket.feature.setup.emptyTeamField

/**
 * SET-01 and SET-02: one team's card. Badge, colour tag, a live "11/20" counter, the name
 * field with a clear button, then either the error or which end of the order the team is on.
 * Any language works: the field takes every script, and the accent bar follows the reading
 * direction.
 */
@Composable
fun TeamCard(
    team: TeamFieldUi,
    imeAction: ImeAction,
    onNameChange: (String) -> Unit,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() }
) {
    val colors = CricketCompanionTheme.colors
    val teamColors = CricketCompanionTheme.team(team.side)
    val shape = MaterialTheme.shapes.large
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .drawBehind {
                val width = Dimensions.AccentBarWidth.toPx()
                val left = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
                drawRect(teamColors.bar, Offset(left, 0f), Size(width, size.height))
            }
            .border(Dimensions.BorderThin, colors.cardBorder, shape)
            .padding(Dimensions.SpacingMediumPlus),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMediumPlus)
    ) {
        TeamBadge(
            initials = team.initials.asString(),
            brush = teamColors.badge,
            size = Dimensions.TeamBadgeSize,
            textStyle = CricketCompanionTheme.typography.badge,
            glowColor = teamColors.accent,
            modifier = Modifier.testTag(SetupTestTags.teamBadge(team.side))
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall)
        ) {
            val counterSpoken = team.counterSpoken.asString()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(team.side.tagText).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = teamColors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = team.counter.asString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (team.isOverLimit) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .testTag(SetupTestTags.teamCounter(team.side))
                        .semantics { contentDescription = counterSpoken }
                )
            }
            TeamNameInput(
                team = team,
                accent = teamColors.accent,
                imeAction = imeAction,
                onNameChange = onNameChange,
                onImeAction = onImeAction,
                focusRequester = focusRequester
            )
            val error = team.error
            if (error == null) {
                Text(
                    text = team.role.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag(SetupTestTags.teamRole(team.side))
                )
            } else {
                Text(
                    text = error.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag(SetupTestTags.teamError(team.side))
                )
            }
        }
    }
}

@Composable
private fun TeamNameInput(
    team: TeamFieldUi,
    accent: Color,
    imeAction: ImeAction,
    onNameChange: (String) -> Unit,
    onImeAction: () -> Unit,
    focusRequester: FocusRequester
) {
    val colors = CricketCompanionTheme.colors
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = when {
            team.error != null -> scheme.error
            focused -> accent
            else -> colors.fieldBorder
        },
        animationSpec = tween(Motion.COLOR_CHANGE_MILLIS),
        label = "nameFieldBorder"
    )
    val fieldLabel = stringResource(team.side.fieldLabel)
    val errorText = team.error?.asString()
    val shape = MaterialTheme.shapes.medium
    BasicTextField(
        value = team.name,
        onValueChange = onNameChange,
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag(SetupTestTags.teamField(team.side))
            .semantics {
                contentDescription = fieldLabel
                if (errorText != null) error(errorText)
            },
        textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.textGlare),
        singleLine = true,
        cursorBrush = SolidColor(accent),
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { onImeAction() },
            onDone = { onImeAction() }
        ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .heightIn(min = Dimensions.NameFieldMinHeight)
                    .clip(shape)
                    .background(scheme.surfaceContainer)
                    .border(Dimensions.BorderThin, borderColor, shape)
                    .padding(start = Dimensions.SpacingMedium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = Dimensions.SpacingSmall)
                ) {
                    if (team.name.isEmpty()) {
                        Text(
                            text = stringResource(team.side.placeholder),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.placeholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
                if (team.name.isNotEmpty()) {
                    ClearNameButton(
                        fieldLabel = fieldLabel,
                        onClick = { onNameChange("") },
                        modifier = Modifier.testTag(SetupTestTags.clearButton(team.side))
                    )
                }
            }
        }
    )
}

@Composable
private fun ClearNameButton(
    fieldLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val description = stringResource(R.string.setup_clear_name, fieldLabel)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cancel),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Dimensions.IconMedium)
        )
    }
}

@get:StringRes
private val TeamSide.tagText: Int
    get() = when (this) {
        TeamSide.TEAM_ONE -> R.string.setup_team_one_tag
        TeamSide.TEAM_TWO -> R.string.setup_team_two_tag
    }

@get:StringRes
private val TeamSide.placeholder: Int
    get() = when (this) {
        TeamSide.TEAM_ONE -> R.string.setup_team_one_placeholder
        TeamSide.TEAM_TWO -> R.string.setup_team_two_placeholder
    }

@get:StringRes
private val TeamSide.fieldLabel: Int
    get() = when (this) {
        TeamSide.TEAM_ONE -> R.string.setup_team_one_field
        TeamSide.TEAM_TWO -> R.string.setup_team_two_field
    }

@ThemePreviews
@Composable
private fun TeamCardPreview() {
    CricketCompanionTheme {
        TeamCard(
            team = emptyTeamField(TeamSide.TEAM_TWO),
            imeAction = ImeAction.Done,
            onNameChange = {},
            onImeAction = {},
            modifier = Modifier.padding(Dimensions.SpacingLarge)
        )
    }
}
