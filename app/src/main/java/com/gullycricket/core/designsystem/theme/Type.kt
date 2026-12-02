package com.gullycricket.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gullycricket.R

// The design's three families, bundled so the app looks right offline (all SIL OFL 1.1).
// Glyphs these fonts lack (Urdu, Hindi, Tamil, emoji...) fall back to the system fonts.

/** Headings, labels and buttons. */
private val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

/** Body text. */
private val HankenGrotesk = FontFamily(
    Font(R.font.hanken_grotesk_regular, FontWeight.Normal),
    Font(R.font.hanken_grotesk_medium, FontWeight.Medium),
    Font(R.font.hanken_grotesk_bold, FontWeight.Bold)
)

/** Every number, and the small uppercase labels: fixed-width digits never jitter. */
private val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold)
)

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: Float,
    lineHeight: Float,
    letterSpacing: Float = 0f
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp
)

internal val AppTypography = Typography(
    displayLarge = style(SpaceGrotesk, FontWeight.Bold, 44f, 52f, -1.3f),
    displayMedium = style(SpaceGrotesk, FontWeight.Bold, 36f, 44f, -0.9f),
    displaySmall = style(SpaceGrotesk, FontWeight.Bold, 32f, 38f, -0.6f),
    headlineLarge = style(SpaceGrotesk, FontWeight.Bold, 26f, 32f, -0.5f),
    // Banner title.
    headlineMedium = style(SpaceGrotesk, FontWeight.Bold, 22f, 28f, -0.3f),
    // Screen title in the top bar.
    headlineSmall = style(SpaceGrotesk, FontWeight.Bold, 20f, 24f, -0.4f),
    titleLarge = style(SpaceGrotesk, FontWeight.Bold, 18f, 24f),
    // Card titles and the team name fields.
    titleMedium = style(SpaceGrotesk, FontWeight.Bold, 16f, 22f),
    // Team names in rows and the toss result.
    titleSmall = style(SpaceGrotesk, FontWeight.Bold, 14f, 18f),
    bodyLarge = style(HankenGrotesk, FontWeight.Medium, 16f, 24f),
    bodyMedium = style(HankenGrotesk, FontWeight.Normal, 14f, 20f),
    // Hints and subtitles.
    bodySmall = style(HankenGrotesk, FontWeight.Medium, 12f, 16f),
    // Buttons.
    labelLarge = style(SpaceGrotesk, FontWeight.Bold, 12f, 16f, 0.7f),
    // Section labels and counters.
    labelMedium = style(JetBrainsMono, FontWeight.Bold, 11f, 14f, 0.55f),
    // Kickers, pills and tab labels.
    labelSmall = style(JetBrainsMono, FontWeight.Bold, 10f, 12f, 0.5f)
)

/**
 * The smallest a bottom-bar tab label shrinks to when the phone's large text would not fit it on
 * one line. Even then it is bigger than at normal text size.
 */
val TabLabelMinFontSize = 6.sp

/** The smallest a scoring key's label ("+1 WD") shrinks to before it would wrap or be cut. */
val KeyLabelMinFontSize = 7.sp

/** The smallest a screen's title shrinks to before it would be cut short. */
val ScreenTitleMinFontSize = 14.sp

/** Styles Material's type scale has no slot for: the design's big numbers, badges and CTA. */
@Immutable
data class ExtendedTypography(
    /** The overs value beside the slider. */
    val numberHero: TextStyle,
    /** The players stepper value. */
    val numberLarge: TextStyle,
    /** Overs quick-pick chips. */
    val numberChip: TextStyle,
    /** The "Start match" label. */
    val cta: TextStyle,
    /** Initials in a 48dp team badge. */
    val badge: TextStyle,
    /** Initials in a 32dp team badge. */
    val badgeSmall: TextStyle,
    /** The scorepad's big "68/4". */
    val score: TextStyle,
    /** The score on small phones and with large text. */
    val scoreCompact: TextStyle,
    /** "4.2" beside the score. */
    val oversValue: TextStyle,
    /** CRR, required rate and extras under the score. */
    val statValue: TextStyle,
    /** The number on a keypad key. */
    val keyNumber: TextStyle,
    /** The word under a key's number ("SINGLE", "FOUR!"). */
    val keyCaption: TextStyle,
    /** "WICKET" on its key. */
    val wicketKey: TextStyle,
    /** An innings' score on the Summary ("75/5"). */
    val scoreSummary: TextStyle,
    /** A player's name in the batting and bowling cards. */
    val tableName: TextStyle,
    /** The numbers in the batting and bowling cards. */
    val tableNumber: TextStyle,
    /** A batter's runs, bolder than the other numbers. */
    val tableRuns: TextStyle
)

internal val AppExtendedTypography = ExtendedTypography(
    numberHero = style(JetBrainsMono, FontWeight.Bold, 30f, 32f, -1.2f),
    numberLarge = style(JetBrainsMono, FontWeight.Bold, 24f, 28f),
    numberChip = style(JetBrainsMono, FontWeight.Bold, 15f, 18f),
    cta = style(SpaceGrotesk, FontWeight.Bold, 20f, 24f, 1f),
    badge = style(SpaceGrotesk, FontWeight.Bold, 20f, 24f),
    badgeSmall = style(SpaceGrotesk, FontWeight.Bold, 12f, 14f),
    score = style(JetBrainsMono, FontWeight.Bold, 50f, 52f, -1.5f),
    scoreCompact = style(JetBrainsMono, FontWeight.Bold, 40f, 44f, -1.2f),
    oversValue = style(JetBrainsMono, FontWeight.Bold, 16f, 20f),
    statValue = style(JetBrainsMono, FontWeight.Bold, 18f, 22f),
    keyNumber = style(JetBrainsMono, FontWeight.Bold, 26f, 28f),
    keyCaption = style(SpaceGrotesk, FontWeight.Bold, 10f, 12f, 1f),
    wicketKey = style(SpaceGrotesk, FontWeight.Bold, 21f, 22f, -0.3f),
    scoreSummary = style(JetBrainsMono, FontWeight.Bold, 34f, 38f, -0.8f),
    tableName = style(HankenGrotesk, FontWeight.Bold, 14f, 18f),
    tableNumber = style(JetBrainsMono, FontWeight.Medium, 13f, 18f),
    tableRuns = style(JetBrainsMono, FontWeight.Bold, 13f, 18f)
)
