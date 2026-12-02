# Design System

> **Note:** The blueprint here is the original base template's. Sections marked **Changed** record
> where Cricket Companion now differs. Where anything differs from
> [ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md), the guidelines win. The design itself —
> every colour, font and spacing value — is locked in [docs/design/](docs/design/); this file says
> where those values live in code and how to extend them.

## Overview

- **Material 3** is used for components and theming.
- **Changed — location.** Colors, typography, shapes, spacing and motion live in
  `app/src/main/java/com/gullycricket/core/designsystem/theme/` (`Color.kt`, `Type.kt`,
  `Theme.kt`, `Dimensions.kt`, `Motion.kt`), not under `presentation/`.
- **Changed — always dark.** The app ignores the system light/dark setting and always draws the
  locked "Dark neon" scheme. This is a deliberate exception to the guidelines' light-and-dark
  rule, agreed on 2026-11-24. Previews and UI tests still render under both system settings to
  prove the screen looks the same either way.

## Colors

**Changed — the template's blue palette was replaced by the locked neon one.** Defined in
`Color.kt`:

| Token | Value | Usage |
|---|---|---|
| `NeonLime` | `#00FF66` | Primary actions, the live state, the selected tab |
| `SkyCyan` | `#00D4FF` | Team 2, links, secondary emphasis |
| `BoundaryAmber` | `#FFB300` | Fours and sixes |
| `WicketCrimson` | `#FF1744` | Wickets; `WicketCrimsonDeep` where white text sits on it |
| `PitchNight` / `PitchSurface` | `#070E1D` / `#0C1322` | Page and screen background |
| `PitchContainer` / `PitchElevated` | `#191F2F` / `#182234` | Cards and raised panels |
| `TextGlare` / `TextOnSurface` / `TextDim` | `#FFFFFF` / `#DCE2F8` / `#8E9BB0` | Text, by emphasis |

Tokens Material has no slot for (gradients, glows, team colours) are exposed through
`CricketCompanionTheme.colors` and `CricketCompanionTheme.brushes` beside `MaterialTheme`.

**How to add colors**

1. Add a new `internal val` in `Color.kt`.
2. Wire it into `NeonColorScheme` in `Theme.kt` if Material has a slot for it, or add it to
   `NeonColors` if it does not.
3. In Composables use `MaterialTheme.colorScheme.x` or `CricketCompanionTheme.colors.x`. Never
   write a raw hex value in a Composable (guidelines §5).
4. **Check contrast before committing:** normal text needs 4.5:1 against its background, large or
   bold text 3:1.

## Typography

Defined in `Type.kt` as `AppTypography` and passed into `MaterialTheme(typography = AppTypography)`.

**Changed — three fonts, each with a job**, bundled in `res/font/`: Space Grotesk for headlines and
labels, Hanken Grotesk for body text, and JetBrains Mono for every score, over and rate, so digits
line up in columns.

- **headlineSmall** – Screen titles (20sp, Bold, Space Grotesk).
- **bodyLarge** – Body text (16sp, Hanken Grotesk).
- **labelLarge** – Buttons and section labels (12sp, Bold, Space Grotesk).
- **labelMedium / labelSmall** – Chips and tab labels (11/10sp, Bold, JetBrains Mono).

Styles Material's scale has no slot for — the big score numbers, the keypad digits — live in
`ExtendedTypography`, read as `CricketCompanionTheme.typography`.

**How to use in Composables**

```kotlin
Text(
    text = "Title",
    style = MaterialTheme.typography.headlineMedium
)
```

**How to add styles**

1. Add a new `TextStyle` in `Type.kt`, to `AppTypography` if Material has a slot for it or to
   `ExtendedTypography` if it does not.
2. Use `MaterialTheme.typography.x` or `CricketCompanionTheme.typography.x` in Composables.
3. Size text in `sp`, never `dp`, so it grows with the phone's text setting. Where a label must
   stay on one line, let it shrink with `TextAutoSize.StepBased` rather than cutting it off — see
   the tab labels in `AppBottomBar.kt`.

## Theme

**Changed — `CricketCompanionTheme`** in `Theme.kt` (the template's `AndroidBaseAppTheme`):

- Always provides the neon dark `colorScheme`; `isSystemInDarkTheme()` is not consulted.
- Provides `AppTypography`, `AppShapes` and the app's own `NeonColors` / `NeonBrushes` /
  `ExtendedTypography` through `CricketCompanionTheme`.
- The window itself is drawn dark before Compose starts, by `res/values/themes.xml` and
  `colors.xml`, so there is never a white flash. `MainActivity` goes edge to edge and the screens
  handle the system bars and keyboard themselves.

**Using the theme**

Wrap your root Composable (e.g. in `MainActivity.setContent`):

```kotlin
CricketCompanionTheme {
    Surface(color = MaterialTheme.colorScheme.background) {
        // content
    }
}
```

## Components

Use Material 3 components from `androidx.compose.material3` so they automatically use the theme:

- `Button`, `OutlinedButton`, `TextButton`
- `TextField`, `OutlinedTextField`
- `Card`, `ElevatedCard`
- `TopAppBar`, `NavigationBar`
- `FloatingActionButton`, `IconButton`

**Changed — shared components live in `core/designsystem/components/`**: `AppTopBar`,
`AppBottomBar`, `GradientButton`, `NeonCard`, `NeonConfirmDialog`, `NeonIconButton`,
`NeonSnackbarHost`, `Badges`, `SectionHeader`, `PressFeedback`. Components used by one screen only
live beside it, in `feature/<screen>/components/`.

One component is deliberately **not** Material's: `AppBottomBar` is built from a `Row` of
`selectable` items because Material's own `NavigationBar` is 80dp tall with no way to change it,
which left the scorepad too little room for the score and the keys together.

For a new reusable component:

1. Create the Composable in `core/designsystem/components/`.
2. Use only `MaterialTheme.*`, `CricketCompanionTheme.*` and `Dimensions` — no raw hex, sp or dp
   literals (guidelines §5).
3. Give it a `@ThemePreviews` preview, which renders it with the phone in both light and dark mode.
4. Document it with KDoc.

## Accessibility

- Prefer `MaterialTheme.colorScheme` so contrast stays consistent.
- Use `Modifier.semantics` and `contentDescription` for images and icons; decorative icons take a
  `null` content description so TalkBack skips them.
- Touch targets are at least 48dp (the scoring keys at least 72dp).
- **Changed — proven by tests, not by eye.** Each screen has a parameterised responsive test that
  renders it at 320dp wide, at 150% and 200% text, in landscape, on a foldable and on a tablet,
  and asserts that nothing is cut off and every target is big enough. Right-to-left layout is
  tested too, with names in Urdu and Hindi.

## Summary

**Changed — locations.** All under `app/src/main/java/com/gullycricket/`:

| Item | Location | How to extend |
|---|---|---|
| Colors | `core/designsystem/theme/Color.kt` | Add vals, wire into `NeonColorScheme` or `NeonColors` |
| Typography | `core/designsystem/theme/Type.kt` | Add `TextStyle`s to `AppTypography` or `ExtendedTypography` |
| Theme | `core/designsystem/theme/Theme.kt` | Adjust the scheme, shapes or the app's own tokens |
| Spacing, sizes | `core/designsystem/theme/Dimensions.kt` | Add a named constant; never an inline dp |
| Animation | `core/designsystem/theme/Motion.kt` | Add a named duration or fraction |
| Shared components | `core/designsystem/components/` | Add a Composable with `@ThemePreviews` |
| Screen components | `feature/<screen>/components/` | Keep here while only that screen uses it |
