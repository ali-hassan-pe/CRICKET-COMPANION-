package com.gullycricket.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.ThemePreviews

/** A "Tier 1" card from the design: a solid navy panel with a thin, low-contrast border. */
@Composable
fun NeonCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(Dimensions.SpacingLarge),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.large
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(Dimensions.BorderThin, CricketCompanionTheme.colors.cardBorder, shape)
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content
    )
}

@ThemePreviews
@Composable
private fun NeonCardPreview() {
    CricketCompanionTheme {
        NeonCard {
            Text(
                text = stringResource(R.string.setup_players_title),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
