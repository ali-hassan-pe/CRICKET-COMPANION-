package com.gullycricket.core.designsystem.theme

import androidx.compose.ui.graphics.Color

// Colour tokens of the locked Dark neon design ("Electric Pitch Live", docs/design/DESIGN.md).
// Composables read them through MaterialTheme.colorScheme or CricketCompanionTheme, which
// Theme.kt builds from these values; they never use a hex value directly (guidelines §5).

// Stadium tiers, darkest first.
internal val PitchVoid = Color(0xFF070B12)
internal val PitchNight = Color(0xFF070E1D)
internal val PitchSurface = Color(0xFF0C1322)
internal val PitchContainerLow = Color(0xFF141B2B)
internal val PitchElevated = Color(0xFF182234)
internal val PitchContainer = Color(0xFF191F2F)
internal val PitchContainerHigh = Color(0xFF232A3A)
internal val PitchContainerHighest = Color(0xFF2E3545)
internal val PitchBright = Color(0xFF32394A)

// Neon accents.
internal val NeonLime = Color(0xFF00FF66)
internal val NeonLimeMid = Color(0xFF00E55B)
internal val NeonLimeDeep = Color(0xFF00B047)
internal val SkyCyan = Color(0xFF00D4FF)
internal val LineBlue = Color(0xFF0072FF)
internal val BoundaryAmber = Color(0xFFFFB300)
internal val BoundaryAmberDeep = Color(0xFFE69500)
internal val WicketCrimson = Color(0xFFFF1744)
internal val WicketCrimsonDeep = Color(0xFFC4002F)

/** The scorepad's keypad and ball chips: a step lighter than a card so they read as buttons. */
internal val PitchKey = Color(0xFF141B2B)
internal val PitchKeyBorder = Color(0xFF1F293D)

/** Error text. Wicket Crimson is too dark for small text on navy (4.4:1); this is 5.4:1. */
internal val AlertRed = Color(0xFFFF5252)

// Material container roles, from the same hues.
internal val LimeContainer = Color(0xFF00531B)
internal val OnLimeContainer = Color(0xFF6BFF83)
internal val CyanContainer = Color(0xFF004F54)
internal val OnCyanContainer = Color(0xFF7DF4FF)
internal val AmberContainer = Color(0xFF5C4300)
internal val OnAmberContainer = Color(0xFFFFDEA6)
internal val ErrorContainer = Color(0xFF93000A)
internal val OnErrorContainer = Color(0xFFFFDAD6)
internal val InverseOnSurface = Color(0xFF293040)
internal val InversePrimary = Color(0xFF006E27)
internal val Scrim = Color(0xFF000000)

// Text.
internal val TextGlare = Color(0xFFFFFFFF)
internal val TextOnSurface = Color(0xFFDCE2F8)
internal val TextDim = Color(0xFF8E9BB0)

/**
 * Placeholder text: dimmer than labels (5.8:1) so it never reads as typed text, yet still 4.7:1
 * on the input fields, which meets WCAG AA for small text.
 */
internal val TextPlaceholder = Color(0xFF7D8AA0)

/** The opacity steps the design uses for tints, borders, glows and scrims. */
object NeonAlpha {
    const val TINT = 0.15f
    const val BORDER = 0.3f
    const val BORDER_STRONG = 0.4f
    const val GLOW = 0.25f
    const val GLOW_STRONG = 0.35f
    const val BAR = 0.95f
    const val BAR_BORDER = 0.6f
    const val BANNER_SCRIM = 0.8f
    const val INK_MUTED = 0.8f
    const val DISABLED = 0.38f
    const val BLOB = 0.1f
    const val WICKET_TILE = 0.25f
    const val BUTTON_EDGE = 0.4f

    /** The faint trophy behind the result. */
    const val WATERMARK = 0.08f

    /** The tint behind the batter who hit the winning runs. */
    const val HIGHLIGHT = 0.1f
    const val BORDER_SOFT = 0.2f
}
