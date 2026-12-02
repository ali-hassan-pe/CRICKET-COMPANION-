package com.gullycricket.core.designsystem.theme

import androidx.compose.ui.unit.dp

/** Every size the UI uses (guidelines §5), on the design's 2dp/4dp grid. */
object Dimensions {
    // Spacing.
    val SpacingNone = 0.dp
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

    /**
     * The tab bar's own height, not counting the system's bar below it. Material's own navigation
     * bar is 80dp tall and offers no way to change that, which left the scorepad too little room
     * to keep the score and the keys on screen together on a phone. A tab is this tall and a
     * quarter of the width, so each one is still far above the 48dp touch target minimum.
     */
    val BottomBarHeight = 56.dp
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

    // Scorepad (Screen 2).

    /** Keys are at least 72dp tall (SCO-03); the design draws them at 74dp. */
    val KeyMinHeight = 72.dp
    val KeyHeight = 74.dp
    val KeyGap = 10.dp
    val PickButtonMinHeight = 56.dp
    val BallChipSize = 40.dp

    /** The dashed outline of a ball still to come in the over. */
    val DashLength = 4.dp
    val DashGap = 3.dp
    val WicketIconTile = 40.dp
    val AtCreaseDotSize = 10.dp
    val ChaseBorder = 2.dp
    val ScoreAccentWidth = 6.dp

    /** The keypad plus room for the score: below this height the whole screen scrolls. */
    val ScorepadSplitMinHeight = 560.dp

    /** From this width, in landscape, the score sits beside the keypad. */
    val ScorepadTwoPaneMinWidth = 600.dp
    val ScorepadPaneMaxWidth = 520.dp

    // Summary (Screen 3).

    /** From this width, in landscape, the result sits beside the scorecards. */
    val SummaryTwoPaneMinWidth = 600.dp
    val SummaryPaneMaxWidth = 520.dp
    val ActionButtonHeight = 56.dp
    val InningsStripeHeight = 4.dp
    val StarTileSize = 52.dp
    val WatermarkSize = 120.dp

    /** Column widths in the batting and bowling cards: wide enough for "254.5" and "(11)". */
    val ColumnRunsWidth = 64.dp
    val ColumnPairWidth = 44.dp
    val ColumnRateWidth = 52.dp
    val ColumnCountWidth = 28.dp
    val ColumnGap = 8.dp

    // Match History (Screen 4).

    /** From this width, in landscape, the search and team filters sit beside the list. */
    val HistoryTwoPaneMinWidth = 600.dp
    val HistorySidePaneWidth = 300.dp
    val HistoryBadgeSize = 36.dp
    val SearchFieldMinHeight = 48.dp
    val FilterPillHeight = 36.dp

    /** Room below the last card, so the floating "New match" button never covers it. */
    val FabClearance = 88.dp

    // Icons.
    val IconXSmall = 15.dp
    val IconSmall = 16.dp
    val IconMedium = 18.dp
    val IconLarge = 20.dp
    val IconXLarge = 22.dp
    val IconXxLarge = 24.dp
    val IconCta = 26.dp
    val IconHeadline = 28.dp

    // Elevation. Depth comes from colour tiers and glows, never Material's tonal tint.
    val ElevationNone = 0.dp

    // Coloured glows (shadow elevation).
    val GlowSmall = 6.dp
    val GlowMedium = 10.dp
    val GlowLarge = 16.dp
}
