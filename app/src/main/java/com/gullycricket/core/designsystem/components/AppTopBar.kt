package com.gullycricket.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ScreenTitleMinFontSize
import com.gullycricket.core.designsystem.theme.ThemePreviews

/**
 * The bar at the top of every screen: app mark, brand, "Offline" pill, the screen's [title],
 * any [actions] the screen adds, and the profile button.
 */
@Composable
fun AppTopBar(
    title: String,
    onProfileClick: () -> Unit,
    profileButtonTag: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = CricketCompanionTheme.colors
    val borderColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
        alpha = NeonAlpha.BAR_BORDER
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bar.copy(alpha = NeonAlpha.BAR))
            .drawBehind {
                val stroke = Dimensions.BorderThin.toPx()
                val y = size.height - stroke / 2
                drawLine(borderColor, Offset(0f, y), Offset(size.width, y), stroke)
            }
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
            .heightIn(min = Dimensions.TopBarHeight)
            .padding(horizontal = Dimensions.SpacingLarge),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandMark()
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.brand_name).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.lime,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                StatusPill(text = stringResource(R.string.status_offline))
            }
            // One line, shrinking only as far as the bar needs: a long title at large text
            // sizes used to be cut short, and wrapping it made the bar taller, which left the
            // scorepad too little room to keep its keys on screen.
            val titleStyle = MaterialTheme.typography.headlineSmall
            Text(
                text = title,
                style = titleStyle,
                color = colors.textGlare,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = ScreenTitleMinFontSize,
                    maxFontSize = titleStyle.fontSize
                ),
                modifier = Modifier.semantics { heading() }
            )
        }
        actions()
        NeonIconButton(
            icon = R.drawable.ic_person,
            contentDescription = stringResource(R.string.action_profile),
            onClick = onProfileClick,
            modifier = Modifier.testTag(profileButtonTag)
        )
    }
}

@ThemePreviews
@Composable
private fun AppTopBarPreview() {
    CricketCompanionTheme {
        AppTopBar(
            title = stringResource(R.string.scorepad_title),
            onProfileClick = {},
            profileButtonTag = ""
        )
    }
}
