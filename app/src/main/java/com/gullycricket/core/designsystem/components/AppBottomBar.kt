package com.gullycricket.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.TabLabelMinFontSize
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.navigation.AppTab

/**
 * The bottom tab bar from the design: neon for the current tab, dim for the others.
 *
 * Built here rather than with Material's navigation bar, which is 104dp tall and offers no way to
 * change that: 24dp of every screen, which the scorepad needs for its keys. Each tab is one
 * selectable item at the bar's full height, so the whole tab is the touch target.
 */
@Composable
fun AppBottomBar(selected: AppTab, onTabSelected: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val borderColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
        alpha = NeonAlpha.BAR_BORDER
    )
    Surface(
        color = colors.bar.copy(alpha = NeonAlpha.BAR),
        // The system's own bar (or gesture handle) sits below ours, never inside it.
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimensions.BottomBarHeight)
                .drawBehind {
                    val stroke = Dimensions.BorderThin.toPx()
                    drawLine(
                        borderColor,
                        Offset(0f, stroke / 2),
                        Offset(size.width, stroke / 2),
                        stroke
                    )
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                TabItem(
                    tab = tab,
                    isSelected = tab == selected,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: AppTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (isSelected) {
        CricketCompanionTheme.colors.lime
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(
                selected = isSelected,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                role = Role.Tab,
                onClick = onClick
            )
            .testTag(AppBottomBarTestTags.tab(tab)),
        verticalArrangement = Arrangement.spacedBy(
            Dimensions.SpacingXSmall,
            Alignment.CenterVertically
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(tab.icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(Dimensions.IconXxLarge)
        )
        // Large text grows the label until the tab is full, then it stops growing, so
        // "SUMMARY" and "HISTORY" are never cut short.
        val style = MaterialTheme.typography.labelSmall
        Text(
            text = stringResource(tab.label).uppercase(),
            style = style,
            color = tint,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = TabLabelMinFontSize,
                maxFontSize = style.fontSize
            )
        )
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
