package com.gullycricket.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

/**
 * Corner sizes from the neon screens: 12dp for fields, chips and buttons (`medium`), 16dp for
 * cards (`large`), 24dp for dialogs (`extraLarge`).
 */
internal val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(Dimensions.CornerXSmall),
    small = RoundedCornerShape(Dimensions.CornerSmall),
    medium = RoundedCornerShape(Dimensions.CornerMedium),
    large = RoundedCornerShape(Dimensions.CornerLarge),
    extraLarge = RoundedCornerShape(Dimensions.CornerXLarge)
)
