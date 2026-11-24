package com.gullycricket.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.ThemePreviews

/**
 * The design's neon button: a gradient fill, dark ink text and a coloured glow. Disabled, it
 * turns into a flat navy panel. While [loading], it keeps its colours but ignores taps.
 * Buttons drawn smaller than 48dp still get a 48dp touch target.
 */
@Composable
fun GradientButton(
    onClick: () -> Unit,
    brush: Brush,
    height: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    glowColor: Color = Color.Unspecified,
    shape: Shape = MaterialTheme.shapes.medium,
    contentPadding: PaddingValues = PaddingValues(horizontal = Dimensions.SpacingMediumPlus),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interactionSource)
    val active = enabled || loading
    val colors = CricketCompanionTheme.colors
    val glow = if (active && glowColor.isSpecified) {
        Modifier.shadow(
            elevation = Dimensions.GlowMedium,
            shape = shape,
            ambientColor = glowColor,
            spotColor = glowColor
        )
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(glow)
            .clip(shape)
            .background(
                if (active) brush else SolidColor(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.ink),
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(
            Dimensions.SpacingXSmall,
            Alignment.CenterHorizontally
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(
            LocalContentColor provides
                if (active) colors.ink else MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            content()
        }
    }
}

@ThemePreviews
@Composable
private fun GradientButtonPreview() {
    CricketCompanionTheme {
        GradientButton(
            onClick = {},
            brush = CricketCompanionTheme.brushes.primaryAction,
            height = Dimensions.PrimaryButtonHeight,
            glowColor = CricketCompanionTheme.colors.lime,
            modifier = Modifier.padding(Dimensions.SpacingLarge)
        ) {
            Text(
                text = stringResource(R.string.setup_start_button).uppercase(),
                style = CricketCompanionTheme.typography.cta
            )
        }
    }
}
