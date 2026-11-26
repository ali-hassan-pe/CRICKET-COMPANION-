package com.gullycricket.feature.summary.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.core.ui.asString
import com.gullycricket.feature.summary.ResultUi
import com.gullycricket.feature.summary.SummaryPreviews
import com.gullycricket.feature.summary.SummaryTestTags
import com.gullycricket.feature.summary.SummaryUiState

/**
 * SUM-02: the result, how the match ended, and what was needed before the last ball. TalkBack
 * announces the headline as soon as it appears, so it is the first thing heard.
 */
@Composable
fun ResultCard(result: ResultUi, modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.large
    val blobColor = colors.lime.copy(alpha = NeonAlpha.BLOB)
    val headline = result.headline.asString()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CricketCompanionTheme.brushes.resultCard)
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
            .testTag(SummaryTestTags.RESULT_CARD)
    ) {
        // The design's faint trophy watermark. Decorative, so TalkBack skips it.
        Icon(
            painter = painterResource(R.drawable.ic_trophy),
            contentDescription = null,
            tint = colors.lime.copy(alpha = NeonAlpha.WATERMARK),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = Dimensions.SpacingLarge, y = Dimensions.SpacingXLarge)
                .size(Dimensions.WatermarkSize)
        )
        Column(
            modifier = Modifier.padding(Dimensions.SpacingLarge),
            verticalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmallPlus)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResultPill(
                    icon = R.drawable.ic_trophy,
                    text = stringResource(R.string.summary_result_kicker),
                    accent = colors.lime
                )
                Spacer(modifier = Modifier.weight(1f))
                SavedChip()
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(
                        if (result.winner != null) R.drawable.ic_trophy else R.drawable.ic_flag
                    ),
                    contentDescription = null,
                    tint = if (result.winner != null) colors.lime else colors.cyan,
                    modifier = Modifier.size(Dimensions.IconHeadline)
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.textGlare,
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            heading()
                            liveRegion = LiveRegionMode.Polite
                        }
                        .testTag(SummaryTestTags.HEADLINE)
                )
            }
            result.finish?.let { finish ->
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
                        text = finish.asString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag(SummaryTestTags.FINISH)
                    )
                }
            }
            result.lastBall?.let { lastBall -> LastBallStrip(text = lastBall.asString()) }
        }
    }
}

/** "MATCH RESULT" on a tinted pill. */
@Composable
private fun ResultPill(@DrawableRes icon: Int, text: String, accent: Color) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = NeonAlpha.BLOB))
            .border(Dimensions.BorderThin, accent.copy(alpha = NeonAlpha.BORDER), CircleShape)
            .padding(horizontal = Dimensions.SpacingMedium, vertical = Dimensions.SpacingXxSmall),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(Dimensions.IconXSmall)
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            maxLines = 1
        )
    }
}

/** SUM-06 made visible: the result is in history on this phone. */
@Composable
private fun SavedChip() {
    val colors = CricketCompanionTheme.colors
    val description = stringResource(R.string.summary_saved_description)
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(Dimensions.BorderThin, colors.fieldBorder, CircleShape)
            .padding(horizontal = Dimensions.SpacingSmallPlus, vertical = Dimensions.SpacingXxSmall)
            .testTag(SummaryTestTags.SAVED)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check_circle),
            contentDescription = null,
            tint = colors.cyan,
            modifier = Modifier.size(Dimensions.IconXSmall)
        )
        Text(
            text = stringResource(R.string.summary_saved).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

/** "NEEDED 3 RUNS OFF THE LAST 2 BALLS", the design's clutch-moment strip. */
@Composable
private fun LastBallStrip(text: String) {
    val colors = CricketCompanionTheme.colors
    val shape = MaterialTheme.shapes.medium
    Row(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(Dimensions.BorderThin, colors.lime.copy(alpha = NeonAlpha.BORDER_SOFT), shape)
            .padding(horizontal = Dimensions.SpacingMedium, vertical = Dimensions.SpacingXSmall)
            .semantics(mergeDescendants = true) {}
            .testTag(SummaryTestTags.LAST_BALL),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_fire),
            contentDescription = null,
            tint = colors.amber,
            modifier = Modifier.size(Dimensions.IconXSmall)
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textGlare
        )
    }
}

@ThemePreviews
@Composable
private fun ResultCardPreview() {
    CricketCompanionTheme {
        Surface {
            val ready = SummaryPreviews.chaseWon() as SummaryUiState.Ready
            ResultCard(result = ready.result, modifier = Modifier.padding(Dimensions.SpacingLarge))
        }
    }
}
