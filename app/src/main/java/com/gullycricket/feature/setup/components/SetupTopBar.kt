package com.gullycricket.feature.setup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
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
import com.gullycricket.core.designsystem.components.BrandMark
import com.gullycricket.core.designsystem.components.NeonIconButton
import com.gullycricket.core.designsystem.components.StatusPill
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.feature.setup.SetupTestTags

/** The bar at the top: app mark, brand, "Offline" pill, screen title and profile button. */
@Composable
fun SetupTopBar(onProfileClick: () -> Unit, modifier: Modifier = Modifier) {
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
            Text(
                text = stringResource(R.string.setup_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textGlare,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
        }
        NeonIconButton(
            icon = R.drawable.ic_person,
            contentDescription = stringResource(R.string.action_profile),
            onClick = onProfileClick,
            modifier = Modifier.testTag(SetupTestTags.PROFILE_BUTTON)
        )
    }
}

@ThemePreviews
@Composable
private fun SetupTopBarPreview() {
    CricketCompanionTheme {
        SetupTopBar(onProfileClick = {})
    }
}
