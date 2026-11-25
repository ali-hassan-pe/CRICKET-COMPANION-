package com.gullycricket.feature.setup.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.GradientButton
import com.gullycricket.core.designsystem.components.IconTile
import com.gullycricket.core.designsystem.components.LiveDot
import com.gullycricket.core.designsystem.components.NeonIconButton
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.UiText
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.setup.SetupTestTags
import com.gullycricket.feature.setup.UnfinishedMatchUi

/**
 * SET-08: the unfinished match, with Resume and a trash button. On narrow screens or large
 * text the buttons move under the text instead of squeezing it.
 */
@Composable
fun ResumeMatchCard(
    match: UnfinishedMatchUi,
    compact: Boolean,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.large
    val blobColor = colors.lime.copy(alpha = NeonAlpha.BLOB)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CricketCompanionTheme.brushes.resumeCard)
            .drawBehind {
                // A soft neon glow in the top end corner, like the design's blurred blob.
                val radius = Dimensions.GlowBlobSize.toPx() / 2
                val inset = Dimensions.GlowBlobOffset.toPx()
                val x = if (layoutDirection == LayoutDirection.Ltr) size.width - inset else inset
                val center = Offset(x, inset)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(blobColor, Color.Transparent),
                        center,
                        radius
                    ),
                    radius = radius,
                    center = center
                )
            }
            .border(Dimensions.BorderThin, colors.lime.copy(alpha = NeonAlpha.BORDER), shape)
            .padding(Dimensions.SpacingMediumPlus)
            .testTag(SetupTestTags.RESUME_CARD),
        verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium)) {
            IconTile(
                icon = R.drawable.ic_play_circle,
                accent = colors.lime,
                size = Dimensions.IconTileLarge,
                iconSize = Dimensions.IconXLarge,
                bordered = true
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiveDot(color = colors.lime)
                    Text(
                        text = stringResource(R.string.setup_resume_kicker).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.lime
                    )
                }
                Text(
                    text = match.teams.asString(),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textGlare,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = match.details.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!compact) {
                ResumeActions(onResume = onResume, onDiscard = onDiscard)
            }
        }
        if (compact) {
            ResumeActions(
                onResume = onResume,
                onDiscard = onDiscard,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
private fun ResumeActions(
    onResume: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GradientButton(
            onClick = onResume,
            brush = CricketCompanionTheme.brushes.limeToCyan,
            height = Dimensions.SmallButtonHeight,
            glowColor = CricketCompanionTheme.colors.lime,
            modifier = Modifier.testTag(SetupTestTags.RESUME_BUTTON)
        ) {
            Text(
                text = stringResource(R.string.setup_resume_button).uppercase(),
                style = MaterialTheme.typography.labelLarge
            )
            Icon(
                painter = painterResource(R.drawable.ic_arrow_forward),
                contentDescription = null,
                modifier = Modifier.size(Dimensions.IconSmall)
            )
        }
        NeonIconButton(
            icon = R.drawable.ic_delete,
            contentDescription = stringResource(R.string.setup_discard_button),
            onClick = onDiscard,
            iconSize = Dimensions.IconMedium,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                .copy(alpha = NeonAlpha.BAR_BORDER),
            modifier = Modifier.testTag(SetupTestTags.DISCARD_BUTTON)
        )
    }
}

@ThemePreviews
@Composable
private fun ResumeMatchCardPreview() {
    CricketCompanionTheme {
        ResumeMatchCard(
            match = UnfinishedMatchUi(
                teams = UiText.Dynamic("Gully Kings vs Street Tigers"),
                details = UiText.Dynamic("5 overs · 6 a side")
            ),
            compact = false,
            onResume = {},
            onDiscard = {},
            modifier = Modifier.padding(Dimensions.SpacingLarge)
        )
    }
}
