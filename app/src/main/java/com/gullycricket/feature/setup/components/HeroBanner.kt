package com.gullycricket.feature.setup.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.gullycricket.R
import com.gullycricket.core.designsystem.components.Dot
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.feature.setup.SetupTestTags

/**
 * The street-cricket photo under a navy fade, with the fixture title and a "Gully rules" tag.
 * Purely decorative (the photo has no description); it grows with large text.
 */
@Composable
fun HeroBanner(modifier: Modifier = Modifier) {
    val colors = CricketCompanionTheme.colors
    val surface = MaterialTheme.colorScheme.surface
    val shape = MaterialTheme.shapes.large
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimensions.HeroBannerHeight)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(Dimensions.BorderThin, colors.cardBorder, shape)
            .testTag(SetupTestTags.HERO_BANNER)
    ) {
        Image(
            painter = painterResource(R.drawable.setup_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            surface.copy(alpha = NeonAlpha.BANNER_SCRIM),
                            surface
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(Dimensions.SpacingLarge),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingSmall),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Dot(color = colors.lime, size = Dimensions.LiveDotSize)
                    Text(
                        text = stringResource(R.string.setup_hero_kicker).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.lime
                    )
                }
                Text(
                    text = stringResource(R.string.setup_hero_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textGlare
                )
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.bar.copy(alpha = NeonAlpha.INK_MUTED))
                    .border(
                        Dimensions.BorderThin,
                        colors.lime.copy(alpha = NeonAlpha.BORDER_STRONG),
                        CircleShape
                    )
                    .padding(
                        horizontal = Dimensions.SpacingMedium,
                        vertical = Dimensions.SpacingXSmall
                    ),
                horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_bat_ball),
                    contentDescription = null,
                    tint = colors.lime,
                    modifier = Modifier.size(Dimensions.IconXSmall)
                )
                Text(
                    text = stringResource(R.string.setup_hero_chip).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.lime,
                    maxLines = 1
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun HeroBannerPreview() {
    CricketCompanionTheme {
        HeroBanner(modifier = Modifier.padding(Dimensions.SpacingLarge))
    }
}
