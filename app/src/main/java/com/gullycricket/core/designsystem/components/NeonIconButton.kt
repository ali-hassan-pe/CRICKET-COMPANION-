package com.gullycricket.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.gullycricket.R
import com.gullycricket.core.designsystem.theme.CricketCompanionTheme
import com.gullycricket.core.designsystem.theme.Dimensions
import com.gullycricket.core.designsystem.theme.NeonAlpha
import com.gullycricket.core.designsystem.theme.ThemePreviews

/**
 * A square icon button on a navy tile (profile, discard, the players stepper). The tile is
 * drawn at [size]; the touch target is always at least 48dp.
 */
@Composable
fun NeonIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = Dimensions.TopBarButtonSize,
    iconSize: Dp = Dimensions.IconLarge,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interactionSource)
    val shape = MaterialTheme.shapes.medium
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(containerColor)
            .border(Dimensions.BorderThin, CricketCompanionTheme.colors.fieldBorder, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = if (enabled) iconTint else iconTint.copy(alpha = NeonAlpha.DISABLED),
            modifier = Modifier.size(iconSize)
        )
    }
}

@ThemePreviews
@Composable
private fun NeonIconButtonPreview() {
    CricketCompanionTheme {
        NeonIconButton(
            icon = R.drawable.ic_person,
            contentDescription = stringResource(R.string.action_profile),
            onClick = {}
        )
    }
}
