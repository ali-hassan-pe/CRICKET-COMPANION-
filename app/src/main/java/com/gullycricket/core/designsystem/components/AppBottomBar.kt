package com.gullycricket.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.navigation.AppTab

/** The bottom tab bar from the design: neon for the current tab, dim for the others. */
@Composable
fun AppBottomBar(selected: AppTab, onTabSelected: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val borderColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
        alpha = NeonAlpha.BAR_BORDER
    )
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    NavigationBar(
        modifier = modifier.drawBehind {
            val stroke = Dimensions.BorderThin.toPx()
            drawLine(borderColor, Offset(0f, stroke / 2), Offset(size.width, stroke / 2), stroke)
        },
        containerColor = colors.bar.copy(alpha = NeonAlpha.BAR),
        tonalElevation = Dimensions.ElevationNone
    ) {
        AppTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        painter = painterResource(tab.icon),
                        contentDescription = null,
                        modifier = Modifier.size(Dimensions.IconXxLarge)
                    )
                },
                label = {
                    Text(
                        text = stringResource(tab.label).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.lime,
                    selectedTextColor = colors.lime,
                    indicatorColor = Color.Transparent,
                    unselectedIconColor = dim,
                    unselectedTextColor = dim
                ),
                modifier = Modifier.testTag(AppBottomBarTestTags.tab(tab))
            )
        }
    }
}

object AppBottomBarTestTags {
    fun tab(tab: AppTab): String = "bottom_tab_${tab.name.lowercase()}"
}

@get:DrawableRes
private val AppTab.icon: Int
    get() = when (this) {
        AppTab.SETUP -> R.drawable.ic_bat_ball
        AppTab.LIVE -> R.drawable.ic_scoreboard
        AppTab.SUMMARY -> R.drawable.ic_analytics
        AppTab.HISTORY -> R.drawable.ic_history
    }

@get:StringRes
private val AppTab.label: Int
    get() = when (this) {
        AppTab.SETUP -> R.string.tab_setup
        AppTab.LIVE -> R.string.tab_live
        AppTab.SUMMARY -> R.string.tab_summary
        AppTab.HISTORY -> R.string.tab_history
    }

@ThemePreviews
@Composable
private fun AppBottomBarPreview() {
    CricketCompanionTheme {
        AppBottomBar(selected = AppTab.SETUP, onTabSelected = {})
    }
}
