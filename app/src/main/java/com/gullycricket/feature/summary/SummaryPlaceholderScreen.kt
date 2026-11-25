package com.gullycricket.feature.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.BrandMark
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.ThemePreviews

const val SUMMARY_PLACEHOLDER_TAG = "summary_placeholder"

/** Where a finished match goes (SCO-07) until the Scorecard Summary is built in Screen 3. */
@Composable
fun SummaryPlaceholderScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(Dimensions.SpacingXxLarge)
            .testTag(SUMMARY_PLACEHOLDER_TAG),
        verticalArrangement = Arrangement.spacedBy(
            Dimensions.SpacingMedium,
            Alignment.CenterVertically
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrandMark()
        Text(
            text = stringResource(R.string.summary_placeholder_title),
            style = MaterialTheme.typography.headlineMedium,
            color = CricketCompanionTheme.colors.textGlare,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.summary_placeholder_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@ThemePreviews
@Composable
private fun SummaryPlaceholderScreenPreview() {
    CricketCompanionTheme {
        Surface {
            SummaryPlaceholderScreen()
        }
    }
}
