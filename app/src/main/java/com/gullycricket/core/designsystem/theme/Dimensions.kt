package com.gullycricket.core.designsystem.theme

import androidx.compose.ui.unit.dp

/** Every size the UI uses (guidelines §5), on the design's 2dp/4dp grid. */
object Dimensions {
    // Spacing.
    val SpacingHairline = 2.dp
    val SpacingXxSmall = 4.dp
    val SpacingXSmall = 6.dp
    val SpacingSmall = 8.dp
    val SpacingSmallPlus = 10.dp
    val SpacingMedium = 12.dp
    val SpacingMediumPlus = 14.dp
    val SpacingLarge = 16.dp
    val SpacingXLarge = 20.dp
    val SpacingXxLarge = 24.dp

    // Layout.
    val ScreenMargin = 14.dp
    val ContentMaxWidth = 640.dp

    /** Below this width, rows that hold two things stack them instead (small phones). */
    val CompactWidth = 360.dp

    // Corners.
    val CornerXSmall = 4.dp
    val CornerSmall = 8.dp
    val CornerMedium = 12.dp
    val CornerLarge = 16.dp
    val CornerXLarge = 24.dp

    // Strokes.
    val BorderThin = 1.dp
    val AccentBarWidth = 6.dp

    // Controls. Visual sizes below 48dp still get a 48dp touch target.
    val MinTouchTarget = 48.dp
    val TopBarHeight = 64.dp
    val BrandTileSize = 40.dp
    val TopBarButtonSize = 36.dp
    val IconTileSmall = 28.dp
    val IconTileLarge = 40.dp
    val TeamBadgeSize = 48.dp
    val TeamBadgeSmallSize = 32.dp
    val CoinSize = 44.dp
    val QuickPickHeight = 40.dp
    val QuickPickMinWidth = 44.dp
    val StepperButtonSize = 40.dp
    val StepperValueMinWidth = 36.dp
    val SmallButtonHeight = 36.dp
    val MediumButtonHeight = 40.dp
    val PrimaryButtonHeight = 64.dp
    val NameFieldMinHeight = 48.dp
    val HeroBannerHeight = 128.dp
    val StatusDotSize = 6.dp
    val LiveDotSize = 8.dp
    val SliderTrackHeight = 8.dp
    val SliderThumbSize = 22.dp
    val GlowBlobSize = 112.dp
    val GlowBlobOffset = 32.dp
    val ProgressSize = 22.dp
    val ProgressStroke = 2.5.dp

    // Icons.
    val IconXSmall = 15.dp
    val IconSmall = 16.dp
    val IconMedium = 18.dp
    val IconLarge = 20.dp
    val IconXLarge = 22.dp
    val IconXxLarge = 24.dp
    val IconCta = 26.dp

    // Elevation. Depth comes from colour tiers and glows, never Material's tonal tint.
    val ElevationNone = 0.dp

    // Coloured glows (shadow elevation).
    val GlowSmall = 6.dp
    val GlowMedium = 10.dp
    val GlowLarge = 16.dp
}
