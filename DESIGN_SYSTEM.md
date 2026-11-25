# Design System

> **Note:** This file describes the original base template. Where it differs from [ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md), the guidelines win.

This document describes the template’s design system: colors, typography, and theming so you can keep UI consistent and extend it for your app.

## Overview

- **Material 3** is used for components and theming.
- **Colors** and **typography** are defined in `app/src/main/java/.../presentation/theme/`.
- **Dark/Light** schemes follow system setting by default.

## Colors

Defined in `Color.kt`:

| Token   | Light      | Usage              |
|--------|------------|--------------------|
| Primary| `#1D4ED8`  | Buttons, links, key UI |
| Error  | `#E15959`  | Error text, destructive actions |
| Background | `#F5F5F5` (light) / `#121212` (dark) | Screen background |
| Surface  | White (light) / `#121212` (dark) | Cards, sheets |

**How to add colors**

1. Add a new `val` in `Color.kt` (e.g. `val Secondary = Color(0xFF...)`).
2. Use it in `Theme.kt` in `LightColorScheme` / `DarkColorScheme` (e.g. `secondary = Secondary`).
3. In Composables use `MaterialTheme.colorScheme.secondary` or reference the val for one-off use.

## Typography

Defined in `Type.kt` as `AppTypography` and passed into `MaterialTheme(typography = AppTypography)`.

- **headlineMedium** – Screen titles (28sp, SemiBold).
- **bodyLarge** – Body text (16sp).
- **labelLarge** – Labels, buttons (14sp, Medium).

**How to use in Composables**

```kotlin
Text(
    text = "Title",
    style = MaterialTheme.typography.headlineMedium
)
```

**How to add styles**

1. Add a new `TextStyle` in `Type.kt` (e.g. `titleSmall = TextStyle(...)`).
2. Use `MaterialTheme.typography.titleSmall` in Composables.

## Theme

`AndroidBaseAppTheme` in `Theme.kt`:

- Picks light or dark `MaterialTheme.colorScheme` from `isSystemInDarkTheme()`.
- Sets status bar color and light/dark status bar icons via `WindowCompat`.
- Provides `AppTypography` to `MaterialTheme`.

**Using the theme**

Wrap your root Composable (e.g. in `MainActivity.setContent`):

```kotlin
AndroidBaseAppTheme {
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

For reusable custom components (e.g. branded button, list item):

1. Create a Composable in `app/.../presentation/components/` (or a `design/` package).
2. Use only `MaterialTheme.colorScheme`, `MaterialTheme.typography`, and shared `Color`/`Type` values.
3. Document the component and its parameters in this file or in code (KDoc).

## Accessibility

- Prefer `MaterialTheme.colorScheme` so dark/light and contrast are consistent.
- Use `Modifier.semantics` and `contentDescription` for images and icons.
- Test with large font sizes and high contrast in device settings.

## Summary

| Item        | Location                    | How to extend                    |
|------------|-----------------------------|-----------------------------------|
| Colors     | `theme/Color.kt`            | Add vals, wire in `Theme.kt`     |
| Typography | `theme/Type.kt`             | Add `TextStyle`s to `AppTypography` |
| Theme      | `theme/Theme.kt`            | Adjust color schemes / typography |
| Components | `presentation/` composables | Add in `components/` or `design/` |
