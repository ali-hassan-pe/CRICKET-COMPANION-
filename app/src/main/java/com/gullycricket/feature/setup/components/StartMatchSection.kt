package com.gullycricket.feature.setup.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.GradientButton
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.setup.SetupTestTags
import com.gullycricket.feature.setup.StartUi

/**
 * SET-07: the big neon Start button. Below it, either why it is switched off or the note that
 * the match is saved on the phone. While saving it shows a spinner and ignores taps.
 */
@Composable
fun StartMatchSection(start: StartUi, onStart: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GradientButton(
            onClick = onStart,
            brush = CricketCompanionTheme.brushes.primaryAction,
            height = Dimensions.PrimaryButtonHeight,
            enabled = start.isEnabled,
            loading = start.isSaving,
            glowColor = colors.lime,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(SetupTestTags.START_BUTTON)
        ) {
            if (start.isSaving) {
                CircularProgressIndicator(
                    color = LocalContentColor.current,
                    strokeWidth = Dimensions.ProgressStroke,
                    modifier = Modifier.size(Dimensions.ProgressSize)
                )
                Text(
                    text = stringResource(R.string.setup_start_saving).uppercase(),
                    style = CricketCompanionTheme.typography.cta
                )
            } else {
                Text(
                    text = stringResource(R.string.setup_start_button).uppercase(),
                    style = CricketCompanionTheme.typography.cta
                )
                Icon(
                    painter = painterResource(R.drawable.ic_bat_ball),
                    contentDescription = null,
                    modifier = Modifier.size(Dimensions.IconCta)
                )
            }
        }
        val hint = start.hint
        if (hint != null) {
            Text(
                text = hint.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag(SetupTestTags.START_HINT)
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_bolt),
                    contentDescription = null,
                    tint = colors.lime,
                    modifier = Modifier.size(Dimensions.IconXSmall)
                )
                Text(
                    text = stringResource(R.string.setup_start_footer).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun StartMatchSectionPreview() {
    CricketCompanionTheme {
        StartMatchSection(
            start = StartUi(isEnabled = true, hint = null),
            onStart = {},
            modifier = Modifier.padding(Dimensions.SpacingLarge)
        )
    }
}
