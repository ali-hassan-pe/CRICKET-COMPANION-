---
name: Electric Pitch Live
colors:
  surface: '#0c1322'
  surface-dim: '#0c1322'
  surface-bright: '#32394a'
  surface-container-lowest: '#070e1d'
  surface-container-low: '#141b2b'
  surface-container: '#191f2f'
  surface-container-high: '#232a3a'
  surface-container-highest: '#2e3545'
  on-surface: '#dce2f8'
  on-surface-variant: '#b9ccb5'
  inverse-surface: '#dce2f8'
  inverse-on-surface: '#293040'
  outline: '#849581'
  outline-variant: '#3b4b3a'
  surface-tint: '#00e55b'
  primary: '#edffe8'
  on-primary: '#003911'
  primary-container: '#00ff66'
  on-primary-container: '#007128'
  inverse-primary: '#006e27'
  secondary: '#d3fbff'
  on-secondary: '#00363a'
  secondary-container: '#00eefc'
  on-secondary-container: '#00686f'
  tertiary: '#fff8f8'
  on-tertiary: '#680014'
  tertiary-container: '#ffd3d2'
  on-tertiary-container: '#c4002f'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#6bff83'
  primary-fixed-dim: '#00e55b'
  on-primary-fixed: '#002107'
  on-primary-fixed-variant: '#00531b'
  secondary-fixed: '#7df4ff'
  secondary-fixed-dim: '#00dbe9'
  on-secondary-fixed: '#002022'
  on-secondary-fixed-variant: '#004f54'
  tertiary-fixed: '#ffdad9'
  tertiary-fixed-dim: '#ffb3b3'
  on-tertiary-fixed: '#400009'
  on-tertiary-fixed-variant: '#920021'
  background: '#0c1322'
  on-background: '#dce2f8'
  surface-variant: '#2e3545'
  pitch-void: '#070b12'
  surface-stadium: '#0b101b'
  surface-card: '#111827'
  surface-elevated: '#182234'
  neon-lime: '#00ff66'
  electric-cyan: '#00f0ff'
  wicket-crimson: '#ff1744'
  boundary-amber: '#ffb300'
  text-glare: '#ffffff'
  text-dim: '#8e9bb0'
typography:
  headline-xl:
    fontFamily: Space Grotesk
    fontSize: 44px
    fontWeight: '700'
    lineHeight: 52px
    letterSpacing: -0.03em
  headline-xl-mobile:
    fontFamily: Space Grotesk
    fontSize: 34px
    fontWeight: '700'
    lineHeight: 40px
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Space Grotesk
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 38px
    letterSpacing: -0.02em
  headline-lg-mobile:
    fontFamily: Space Grotesk
    fontSize: 26px
    fontWeight: '700'
    lineHeight: 32px
    letterSpacing: -0.02em
  headline-md:
    fontFamily: Space Grotesk
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 28px
  title-score:
    fontFamily: JetBrains Mono
    fontSize: 28px
    fontWeight: '700'
    lineHeight: 32px
    letterSpacing: -0.04em
  title-odds:
    fontFamily: JetBrains Mono
    fontSize: 18px
    fontWeight: '600'
    lineHeight: 24px
  body-lg:
    fontFamily: Hanken Grotesk
    fontSize: 16px
    fontWeight: '500'
    lineHeight: 24px
  body-md:
    fontFamily: Hanken Grotesk
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Hanken Grotesk
    fontSize: 12px
    fontWeight: '400'
    lineHeight: 16px
  label-pill:
    fontFamily: Hanken Grotesk
    fontSize: 11px
    fontWeight: '700'
    lineHeight: 14px
    letterSpacing: 0.06em
  label-mono:
    fontFamily: JetBrains Mono
    fontSize: 11px
    fontWeight: '500'
    lineHeight: 14px
    letterSpacing: 0.02em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  gutter-desktop: 1.5rem
  margin: 0.75rem
  margin-desktop: 2rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 0.75rem
  space-lg: 1.25rem
  space-xl: 2rem
---

## Brand & Style

This design system delivers an intense, zero-latency sports broadcasting atmosphere tailored for rapid ball-by-ball consumption, live match odds, and high-frequency analytical cricket metrics. Built for high-engagement cricket enthusiasts, active sports traders, and fantasy league strategists, the experience commands instantaneous visual recognition under bright daylight or low-light pitch conditions.

The visual style unites **High-Contrast Digital Broadcast** with **Tactile Glass-Tonal Depth**. It uses an ultra-deep midnight stadium palette (#070b12 through #182234) contrasted sharply against high-voltage electric neon accents. Information architecture mirrors professional live scoreboards and broadcast stadium screens: high data density, monospaced computational score displays, glowing live status pills, and instant visual alerts for ball events (wickets, sixes, boundaries, and odds fluctuations). Every element prioritizes micro-second legibility and dynamic movement.

## Colors

The palette establishes an aggressive dark stadium baseline where colors function as instantaneous semiotic triggers rather than decorative accents:

- **Primary (`#00ff66` Neon Lime):** Designated strictly for live kinetic indicators, current runs, active strike indicators, win-probability progress tracks, and primary call-to-action buttons.
- **Secondary (`#00f0ff` Electric Cyan):** Dedicated to market odds, team run-rate comparisons, ball tracker paths, and analytical stats overlays.
- **Tertiary / Live Alert (`#ff1744` Wicket Crimson):** Reserved strictly for critical cricket events: fallen wickets, review failures, live flashing badges ("LIVE"), and defensive warnings.
- **Pitch Baseline & Neutrals (`#070b12` to `#182234`):** A disciplined multi-tier midnight blue/black structure. True black voids prevent visual fatigue, while subtle pitch-navy tints provide card distinction and component segmentation without muddy gray overlays.
- **Accent Amber (`#ffb300`):** Used for four-runs markers, strategic timeouts, and historical head-to-head records.

## Typography

The typographic hierarchy is split by operational purpose:

- **Display & Match Headers (`Space Grotesk`):** Delivers aerodynamic, sharp, athletic energy for match headings, tournament titles, and major team labels. Its technical geometry reinforces high-tech sports broadcasting.
- **Body & Player Information (`Hanken Grotesk`):** Provides pristine legibility in dense commentary columns, player profiles, and pitch condition analysis.
- **Odds, Scores & Ball Trackers (`JetBrains Mono`):** Fixed-pitch numerals prevent layout jitter during microsecond score ticks, odds changes, and run-rate adjustments. All overs, strike rates, economy figures, and live margins must render in this monospaced scale.
- Text sizes above 26px drop down systematically on handheld viewports via dedicated mobile tokens to prevent live score wraps.

## Layout & Spacing

The layout runs on a compact, data-dense fluid column model:

- **Mobile (< 768px):** Single-column layout with 0.75rem outer margins to maximize pitch screen real estate. Match center cards, over-by-over ball bubbles, and live commentary sit directly in vertical sequence, using 0.5rem gaps between related metric groups.
- **Tablet (768px - 1024px):** 8-column layout. The live score and graphical wagon wheel occupy the top 4 columns, while dynamic commentary and market odds stream simultaneously alongside.
- **Desktop (> 1024px):** 12-column fixed-max layout (1280px wide) with 2rem margins and 1.5rem gutters. 3 distinct panels: match overview and line graphs (left 5 columns), ball-by-ball video/virtual commentary feed (center 4 columns), and live bookmaker odds / session history (right 3 columns).
- Vertical rhythms follow a strict 4px/8px modular scale. High-frequency live tickers span the edge-to-edge canvas with zero vertical drift.

## Elevation & Depth

Visual separation bypasses traditional fuzzy dropshadows in favor of **Layered Stadium Tiers, Translucent Backdrops, and Colored Photonic Glows**:

- **Ground Level (Canvas):** Pitch-void (`#070b12`) serves as the base viewport background.
- **Tier 1 (Match Cards & Containers):** Solid `#111827` surface with a delicate 1px low-contrast boundary line (`rgba(255, 255, 255, 0.08)`).
- **Tier 2 (Active Innings & Live Panels):** Elevated `#182234` with an inner top hairline reflection (`rgba(255, 255, 255, 0.12)`) and a subtle ambient outer blur of `0 8px 24px rgba(0, 0, 0, 0.6)`.
- **Live State Glows:** Active live line metrics, active bowler pills, and wicket pulses emit low-spread directional photonic glow (`0 0 16px rgba(0, 255, 102, 0.35)` for primary neon, or `0 0 16px rgba(255, 23, 68, 0.45)` for wicket alerts).
- **Floating Overlays & Bottom Tickers:** Frosted glass backing using `rgba(11, 16, 27, 0.85)` with `backdrop-filter: blur(12px)` and a 1px border of `rgba(0, 240, 255, 0.2)`.

## Shapes

The geometric framework balances sports broadcast aerodynamics with crisp computational precision:

- **Base Cards & Match Modules:** Use 0.5rem (`rounded-base`) to keep cards looking structured, compact, and non-cluttered when multiple match modules are stacked.
- **Containers & Modal Sheets:** Use 1rem (`rounded-lg`) for major match hub wraps and bottom pull-up statistics drawers.
- **Broadcast Status Indicators:** Ball outcomes (0, 1, 4, 6, W, Nb, Wd), overs counters, and live status pills use full stadium pills (`rounded-full` / 9999px).
- **Micro Metrics & Odd Boxes:** Strict 0.25rem (`rounded-sm`) for betting rate splits and strike rate tags to preserve sharp numerical boundary edges.

## Components

### Buttons & Quick Actions
- **Primary CTA:** High-voltage Neon Lime (`#00ff66`) background with deep obsidian pitch text (`#070b12`), bold weight, pill-shaped or 0.5rem radius, with a subtle reactive glow on hover/active states.
- **Odds Action Toggle:** Dual-split interactive pill. Back side rendered in cyan tint (`rgba(0, 240, 255, 0.15)`), Lay side rendered in crimson tint (`rgba(255, 23, 68, 0.15)`), active selection triggers solid fill with white monospaced labels.
- **Ghost/Tertiary:** Transparent background with a 1px border of `rgba(255, 255, 255, 0.15)` and white typography.

### Scorecards & Match Center Cards
- Encapsulated inside `#111827` cards with a 1px perimeter border (`rgba(255, 255, 255, 0.08)`).
- Top bar displays tournament metadata and a pulsing crimson "● LIVE" badge in uppercase `label-pill`.
- Team name displayed in Space Grotesk bold alongside real-time monospaced scores (`JetBrains Mono`). Active batting team highlighted with a neon lime vertical indicator strip on the left border.

### Ball Outcome Pills
- Symmetrical circular pills (24px to 28px diameter).
- **Dot Ball (0):** Dark background `#182234`, gray text `#8e9bb0`.
- **Singles / Doubles (1, 2, 3):** Deep navy background, white text.
- **Boundary Four (4):** Bordered Amber (`#ffb300`) with matching colored text.
- **Maximum Six (6):** Solid Electric Cyan (`#00f0ff`) with pitch-void black text.
- **Wicket (W):** Solid Wicket Crimson (`#ff1744`) with white text and a rapid 1-second pulse animation upon occurrence.

### Input Fields & Search Bars
- Background surface `#0b101b`, 1px border `rgba(255, 255, 255, 0.12)`, 0.5rem corner radius.
- Placeholder styled in muted slate `#5F6368`. Focused state changes border to neon cyan `#00f0ff` with a soft outer cyan halo.

### Checkboxes, Radios & Switches
- Checkboxes and radios use a 1.5px border of `#8e9bb0` on midnight navy. Checked states snap directly into Neon Lime (`#00ff66`) with midnight black iconography.
- Switches utilize a compact 20px height track: inactive track is `#182234`, active track is `#00ff66` with a solid `#070b12` thumb.

### Live Run-Rate & Session Odds Tickers
- Horizontal carousel format with continuous zero-stutter momentum scrolling.
- Items partitioned by 1px vertical borders (`rgba(255, 255, 255, 0.06)`).
- Delta values (runs needed vs. balls remaining) use colored micro-badges (`+` in `#00ff66`, `-` in `#ff1744`).