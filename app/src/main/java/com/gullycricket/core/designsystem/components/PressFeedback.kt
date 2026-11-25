package com.gullycricket.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import com.gullycricket.core.designsystem.theme.Motion

/**
 * The scale a control should draw at: slightly smaller while pressed. Read the returned value
 * only inside `Modifier.graphicsLayer { }`, so a press redraws one layer and recomposes nothing.
 */
@Composable
fun rememberPressScale(interactionSource: InteractionSource): State<Float> {
    val pressed by interactionSource.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (pressed) Motion.PRESSED_SCALE else 1f,
        animationSpec = tween(Motion.PRESS_MILLIS),
        label = "pressScale"
    )
}
