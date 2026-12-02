package com.gullycricket.core.designsystem.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.gullycricket.domain.match.TeamSide

private val NeonColorScheme = darkColorScheme(
    primary = NeonLime,
    onPrimary = PitchNight,
    primaryContainer = LimeContainer,
    onPrimaryContainer = OnLimeContainer,
    inversePrimary = InversePrimary,
    secondary = SkyCyan,
    onSecondary = PitchNight,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = OnCyanContainer,
    tertiary = BoundaryAmber,
    onTertiary = PitchNight,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = PitchSurface,
    onBackground = TextOnSurface,
    surface = PitchSurface,
    onSurface = TextOnSurface,
    surfaceVariant = PitchContainerHighest,
    onSurfaceVariant = TextDim,
    // No green wash over raised surfaces: depth comes from the stadium tiers and glows.
    surfaceTint = Color.Transparent,
    inverseSurface = TextOnSurface,
    inverseOnSurface = InverseOnSurface,
    error = AlertRed,
    onError = PitchNight,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    outline = PitchContainerHighest,
    outlineVariant = PitchContainerHigh,
    scrim = Scrim,
    surfaceBright = PitchBright,
    surfaceDim = PitchSurface,
    surfaceContainerLowest = PitchNight,
    surfaceContainerLow = PitchContainerLow,
    surfaceContainer = PitchContainer,
    surfaceContainerHigh = PitchContainerHigh,
    surfaceContainerHighest = PitchContainerHighest
)

/** Design colours Material's colour scheme has no role for. */
@Immutable
data class NeonColors(
    /** Behind everything; also the top and bottom bars. */
    val bar: Color,
    /** Text and icons drawn on a neon fill. */
    val ink: Color,
    val lime: Color,
    val cyan: Color,
    val amber: Color,
    val crimson: Color,
    /** Wicket Crimson, darkened so white text on it is readable (6.2:1). */
    val crimsonDeep: Color,
    /** Headlines and typed text. */
    val textGlare: Color,
    val placeholder: Color,
    val cardBorder: Color,
    val fieldBorder: Color,
    val raised: Color,
    /** Scorepad keys and ball chips. */
    val key: Color,
    val keyBorder: Color,
    /** Text on the amber "6" key and other bright fills. */
    val amberDeep: Color
)

/** The design's gradients. */
@Immutable
data class NeonBrushes(
    val brandTile: Brush,
    val primaryAction: Brush,
    val limeToCyan: Brush,
    val cyanToBlue: Brush,
    val resumeCard: Brush,
    /** The scorepad's keys: 4 (lime), 6 (amber), Wicket (crimson). */
    val four: Brush,
    val six: Brush,
    val wicket: Brush,
    /** The scoreboard card, fading into the page. */
    val scoreCard: Brush,
    /** The glowing bar down the scoreboard's leading edge. */
    val scoreAccent: Brush,
    /** The Summary's result card: a midnight panel fading into the page. */
    val resultCard: Brush,
    /** The stripe along the top of the winning innings' card. */
    val winnerStripe: Brush,
    /** The stripe along the top of the other innings' card. */
    val neutralStripe: Brush,
    /** The player of the match's star tile. */
    val spotlight: Brush,
    /** The player of the match's card. */
    val spotlightCard: Brush
)

/** How one team is drawn everywhere: Team 1 is neon green, Team 2 sky cyan. */
@Immutable
data class TeamColors(val accent: Color, val badge: Brush, val bar: Brush, val selected: Brush)

@Immutable
data class NeonTheme(
    val colors: NeonColors,
    val brushes: NeonBrushes,
    val teamOne: TeamColors,
    val teamTwo: TeamColors,
    val typography: ExtendedTypography
)

private val AppNeonTheme = NeonTheme(
    colors = NeonColors(
        bar = PitchNight,
        ink = PitchNight,
        lime = NeonLime,
        cyan = SkyCyan,
        amber = BoundaryAmber,
        crimson = WicketCrimson,
        crimsonDeep = WicketCrimsonDeep,
        textGlare = TextGlare,
        placeholder = TextPlaceholder,
        cardBorder = PitchContainerHigh,
        fieldBorder = PitchContainerHighest,
        raised = PitchElevated,
        key = PitchKey,
        keyBorder = PitchKeyBorder,
        amberDeep = BoundaryAmberDeep
    ),
    brushes = NeonBrushes(
        brandTile = Brush.linearGradient(listOf(NeonLime, NeonLimeDeep)),
        primaryAction = Brush.horizontalGradient(listOf(NeonLime, NeonLimeMid, SkyCyan)),
        limeToCyan = Brush.horizontalGradient(listOf(NeonLime, SkyCyan)),
        cyanToBlue = Brush.horizontalGradient(listOf(SkyCyan, LineBlue)),
        resumeCard = Brush.horizontalGradient(
            listOf(PitchContainer, PitchContainerLow, PitchContainer)
        ),
        four = Brush.verticalGradient(listOf(NeonLime, NeonLimeDeep)),
        six = Brush.verticalGradient(listOf(BoundaryAmber, BoundaryAmberDeep)),
        wicket = Brush.horizontalGradient(listOf(WicketCrimson, WicketCrimsonDeep)),
        scoreCard = Brush.verticalGradient(listOf(PitchSurface, PitchNight)),
        scoreAccent = Brush.verticalGradient(listOf(NeonLime, SkyCyan, NeonLime)),
        resultCard = Brush.linearGradient(listOf(PitchContainerLow, PitchSurface, PitchNight)),
        winnerStripe = Brush.horizontalGradient(listOf(NeonLime, SkyCyan, NeonLime)),
        neutralStripe = Brush.horizontalGradient(
            listOf(PitchContainerHighest, TextDim, PitchContainerHighest)
        ),
        spotlight = Brush.linearGradient(listOf(NeonLime, SkyCyan)),
        spotlightCard = Brush.horizontalGradient(listOf(PitchSurface, PitchContainerLow))
    ),
    teamOne = TeamColors(
        accent = NeonLime,
        badge = Brush.linearGradient(listOf(NeonLime, SkyCyan)),
        bar = Brush.verticalGradient(listOf(NeonLime, NeonLimeDeep)),
        selected = Brush.horizontalGradient(listOf(NeonLime, SkyCyan))
    ),
    teamTwo = TeamColors(
        accent = SkyCyan,
        badge = Brush.linearGradient(listOf(SkyCyan, LineBlue)),
        bar = Brush.verticalGradient(listOf(SkyCyan, LineBlue)),
        selected = Brush.horizontalGradient(listOf(SkyCyan, LineBlue))
    ),
    typography = AppExtendedTypography
)

private val NeonSelectionColors = TextSelectionColors(
    handleColor = NeonLime,
    backgroundColor = NeonLime.copy(alpha = NeonAlpha.BORDER_STRONG)
)

private val LocalNeonTheme = staticCompositionLocalOf { AppNeonTheme }

/**
 * The app's theme. It is always the Dark neon design, whatever the phone's light/dark setting:
 * the lead locked the design as dark-only, and on 2026-11-24 the user accepted this exception to
 * the guidelines' "support light and dark" rule (§5).
 */
@Composable
fun CricketCompanionTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNeonTheme provides AppNeonTheme) {
        MaterialTheme(
            colorScheme = NeonColorScheme,
            typography = AppTypography,
            shapes = AppShapes
        ) {
            // MaterialTheme provides its own text-selection colours, so ours go inside it.
            CompositionLocalProvider(
                LocalTextSelectionColors provides NeonSelectionColors,
                content = content
            )
        }
    }
}

/** The design tokens Material has no slot for. Read them like `MaterialTheme`. */
object CricketCompanionTheme {
    val colors: NeonColors
        @Composable
        @ReadOnlyComposable
        get() = LocalNeonTheme.current.colors

    val brushes: NeonBrushes
        @Composable
        @ReadOnlyComposable
        get() = LocalNeonTheme.current.brushes

    val typography: ExtendedTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalNeonTheme.current.typography

    @Composable
    @ReadOnlyComposable
    fun team(side: TeamSide): TeamColors = when (side) {
        TeamSide.TEAM_ONE -> LocalNeonTheme.current.teamOne
        TeamSide.TEAM_TWO -> LocalNeonTheme.current.teamTwo
    }
}
