package com.gullycricket.feature.history.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.NeonIconButton
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.Motion
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.feature.history.HistoryAction
import com.gullycricket.feature.history.HistoryTestTags

/**
 * The design's search box with the "more" menu beside it, which holds Clear history (HIS-06).
 * Both exist only while there are matches, so Clear history is hidden on an empty list.
 */
@Composable
fun HistorySearchBar(
    search: String,
    isMenuOpen: Boolean,
    onAction: (HistoryAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchField(
            value = search,
            onValueChange = { onAction(HistoryAction.SearchChanged(it)) },
            modifier = Modifier.weight(1f)
        )
        HistoryMenu(isOpen = isMenuOpen, onAction = onAction)
    }
}

/** Finds matches by either team's name, as the user types. */
@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, modifier: Modifier) {
    val colors = CricketCompanionTheme.colors
    val scheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (focused) colors.lime else colors.fieldBorder,
        animationSpec = tween(Motion.COLOR_CHANGE_MILLIS),
        label = "searchBorder"
    )
    val label = stringResource(R.string.history_search_label)
    val shape = MaterialTheme.shapes.medium
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .testTag(HistoryTestTags.SEARCH)
            .semantics { contentDescription = label },
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textGlare),
        singleLine = true,
        cursorBrush = SolidColor(colors.lime),
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search
        ),
        // The list already shows what was typed; Search just puts the keyboard away.
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .heightIn(min = Dimensions.SearchFieldMinHeight)
                    .clip(shape)
                    .background(scheme.surfaceContainerLow)
                    .border(Dimensions.BorderThin, borderColor, shape)
                    // The clear button brings its own room at the end.
                    .padding(
                        start = Dimensions.SpacingMedium,
                        end = if (value.isEmpty()) {
                            Dimensions.SpacingMedium
                        } else {
                            Dimensions.SpacingNone
                        }
                    ),
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(Dimensions.IconLarge)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = Dimensions.SpacingSmall)
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = stringResource(R.string.history_search_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.placeholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
                if (value.isNotEmpty()) {
                    ClearSearchButton(onClick = { onValueChange("") })
                }
            }
        }
    )
}

@Composable
private fun ClearSearchButton(onClick: () -> Unit) {
    val description = stringResource(R.string.history_search_clear)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description }
            .testTag(HistoryTestTags.SEARCH_CLEAR),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cancel),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Dimensions.IconLarge)
        )
    }
}

/** The "more" button and its menu: Clear history, in wicket red because it deletes. */
@Composable
private fun HistoryMenu(isOpen: Boolean, onAction: (HistoryAction) -> Unit) {
    Box {
        NeonIconButton(
            icon = R.drawable.ic_more_vert,
            contentDescription = stringResource(R.string.history_menu),
            onClick = { onAction(HistoryAction.MenuClicked) },
            size = Dimensions.SearchFieldMinHeight,
            iconTint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag(HistoryTestTags.MENU_BUTTON)
        )
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { onAction(HistoryAction.MenuDismissed) },
            shape = MaterialTheme.shapes.medium,
            containerColor = CricketCompanionTheme.colors.raised
        ) {
            val color = MaterialTheme.colorScheme.error
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.history_clear),
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                onClick = { onAction(HistoryAction.ClearHistoryClicked) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete_sweep),
                        contentDescription = null,
                        modifier = Modifier.size(Dimensions.IconLarge)
                    )
                },
                colors = MenuDefaults.itemColors(textColor = color, leadingIconColor = color),
                modifier = Modifier.testTag(HistoryTestTags.MENU_CLEAR)
            )
        }
    }
}

@ThemePreviews
@Composable
private fun HistorySearchBarPreview() {
    CricketCompanionTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            HistorySearchBar(
                search = "",
                isMenuOpen = false,
                onAction = {},
                modifier = Modifier.padding(Dimensions.SpacingLarge)
            )
        }
    }
}

@ThemePreviews
@Composable
private fun HistorySearchBarTypedPreview() {
    CricketCompanionTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            HistorySearchBar(
                search = "Gully",
                isMenuOpen = false,
                onAction = {},
                modifier = Modifier.padding(Dimensions.SpacingLarge)
            )
        }
    }
}
