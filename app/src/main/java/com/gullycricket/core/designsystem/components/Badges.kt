package com.gullycricket.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.Motion
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews
import com.gullycricket.domain.match.TeamSide

/**
 * A team's initials on its gradient tile. Decorative: the name next to it carries the meaning,
 * so TalkBack skips it, and the initials keep their size at large font scales so they always
 * fit the tile.
 */
@Composable
fun TeamBadge(
    initials: String,
    brush: Brush,
    size: Dp,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    glowColor: Color = Color.Unspecified,
    contentColor: Color = CricketCompanionTheme.colors.ink
) {
    val fontScale = LocalDensity.current.fontScale
    val glow = if (glowColor.isSpecified) {
        Modifier.shadow(
            Dimensions.GlowSmall,
            shape,
            ambientColor = glowColor,
            spotColor = glowColor
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(size)
            .then(glow)
            .clip(shape)
            .background(brush)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = textStyle.copy(fontSize = textStyle.fontSize / fontScale),
            color = contentColor,
            maxLines = 1
        )
    }
}

/** The app mark: a bat and ball on a lime tile, as in the launcher icon. */
@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    val shape = MaterialTheme.shapes.large
    val lime = CricketCompanionTheme.colors.lime
    Box(
        modifier = modifier
            .size(Dimensions.BrandTileSize)
            .shadow(Dimensions.GlowSmall, shape, ambientColor = lime, spotColor = lime)
            .clip(shape)
            .background(CricketCompanionTheme.brushes.brandTile),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_bat_ball),
            contentDescription = null,
            tint = CricketCompanionTheme.colors.ink,
            modifier = Modifier.size(Dimensions.IconXLarge)
        )
    }
}

/** A small tinted tile holding a card's icon. */
@Composable
fun IconTile(
    @DrawableRes icon: Int,
    accent: Color,
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    bordered: Boolean = false
) {
    val shape = MaterialTheme.shapes.medium
    val border = if (bordered) {
        Modifier.border(Dimensions.BorderThin, accent.copy(alpha = NeonAlpha.BORDER_STRONG), shape)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(accent.copy(alpha = NeonAlpha.TINT))
            .then(border),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** A neon pill with a dot ("● OFFLINE"). */
@Composable
fun StatusPill(text: String, modifier: Modifier = Modifier) {
    val lime = CricketCompanionTheme.colors.lime
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(lime.copy(alpha = NeonAlpha.TINT))
            .border(Dimensions.BorderThin, lime.copy(alpha = NeonAlpha.BORDER), CircleShape)
            .padding(horizontal = Dimensions.SpacingXSmall, vertical = Dimensions.SpacingHairline),
        horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingXxSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dot(color = lime, size = Dimensions.StatusDotSize)
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = lime,
            maxLines = 1
        )
    }
}

@Composable
fun Dot(color: Color, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

/**
 * A dot that fades in and out to show something is live. The fade runs in the draw phase
 * (graphicsLayer), so it never recomposes anything.
 */
@Composable
fun LiveDot(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "liveDot")
    val alpha = transition.animateFloat(
        initialValue = 1f,
        targetValue = Motion.LIVE_PULSE_MIN_ALPHA,
        animationSpec = infiniteRepeatable(tween(Motion.LIVE_PULSE_MILLIS), RepeatMode.Reverse),
        label = "liveDotAlpha"
    )
    Dot(
        color = color,
        size = Dimensions.LiveDotSize,
        modifier = modifier.graphicsLayer { this.alpha = alpha.value }
    )
}

@ThemePreviews
@Composable
private fun BadgesPreview() {
    CricketCompanionTheme {
        Row(
            modifier = Modifier.padding(Dimensions.SpacingLarge),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.SpacingMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandMark()
            TeamBadge(
                initials = stringResource(R.string.setup_team_one_short),
                brush = CricketCompanionTheme.team(TeamSide.TEAM_ONE).badge,
                size = Dimensions.TeamBadgeSize,
                textStyle = CricketCompanionTheme.typography.badge
            )
            StatusPill(text = stringResource(R.string.status_offline))
            LiveDot(color = CricketCompanionTheme.colors.lime)
        }
    }
}
