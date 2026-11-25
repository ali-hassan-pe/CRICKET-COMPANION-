package com.gullycricket.feature.scorepad.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.NeonIconButton
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.feature.scorepad.MenuUi
import com.gullycricket.feature.scorepad.ScorepadAction
import com.gullycricket.feature.scorepad.ScorepadTestTags

/**
 * SCO-08: the "more" button and its menu. On the keypad it is a full-height key, as in the
 * design; on the pickers and the innings break panel it is a small icon button.
 */
@Composable
fun ScorepadMenu(
    menu: MenuUi,
    onAction: (ScorepadAction) -> Unit,
    asKey: Boolean,
    modifier: Modifier = Modifier
) {
    val description = stringResource(R.string.scorepad_menu)
    Box(modifier = modifier) {
        if (asKey) {
            ScorepadKey(
                onClick = { onAction(ScorepadAction.MenuClicked) },
                style = KeyStyles.navy,
                contentDescription = description,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(ScorepadTestTags.MENU_BUTTON)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(Dimensions.IconLarge)
                )
            }
        } else {
            NeonIconButton(
                icon = R.drawable.ic_more_vert,
                contentDescription = description,
                onClick = { onAction(ScorepadAction.MenuClicked) },
                modifier = Modifier.testTag(ScorepadTestTags.MENU_BUTTON)
            )
        }
        DropdownMenu(
            expanded = menu.isOpen,
            onDismissRequest = { onAction(ScorepadAction.MenuDismissed) },
            shape = MaterialTheme.shapes.medium,
            containerColor = CricketCompanionTheme.colors.raised
        ) {
            if (menu.canSwapStrike) {
                MenuItem(
                    text = R.string.scorepad_menu_swap,
                    icon = R.drawable.ic_swap,
                    tag = ScorepadTestTags.MENU_SWAP,
                    onClick = { onAction(ScorepadAction.SwapStrikeClicked) }
                )
            }
            if (menu.canEndInnings) {
                MenuItem(
                    text = R.string.scorepad_menu_end_innings,
                    icon = R.drawable.ic_flag,
                    tag = ScorepadTestTags.MENU_END_INNINGS,
                    onClick = { onAction(ScorepadAction.EndInningsClicked) }
                )
            }
            MenuItem(
                text = R.string.scorepad_menu_quit,
                icon = R.drawable.ic_exit,
                tag = ScorepadTestTags.MENU_QUIT,
                color = MaterialTheme.colorScheme.error,
                onClick = { onAction(ScorepadAction.QuitClicked) }
            )
        }
    }
}

@Composable
private fun MenuItem(
    @StringRes text: Int,
    @DrawableRes icon: Int,
    tag: String,
    onClick: () -> Unit,
    color: Color = CricketCompanionTheme.colors.textGlare
) {
    DropdownMenuItem(
        text = { Text(text = stringResource(text), style = MaterialTheme.typography.bodyLarge) },
        onClick = onClick,
        leadingIcon = {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(Dimensions.IconLarge)
            )
        },
        colors = MenuDefaults.itemColors(textColor = color, leadingIconColor = color),
        modifier = Modifier.testTag(tag)
    )
}
