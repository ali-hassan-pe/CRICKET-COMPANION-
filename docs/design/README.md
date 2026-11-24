# Cricket Companion: final design (Dark neon)

**Locked on 2026-11-23 by the lead and mentor.** All 4 screens use this design. Do not switch styles.

| Screen | Spec | Design |
|---|---|---|
| 1 · Match Setup | [SCREEN_1_MATCH_SETUP.md](../screens/SCREEN_1_MATCH_SETUP.md) | [PNG](SCREEN_1_MATCH_SETUP.png) · [HTML](SCREEN_1_MATCH_SETUP.html) |
| 2 · Live Scorepad | [SCREEN_2_LIVE_SCOREPAD.md](../screens/SCREEN_2_LIVE_SCOREPAD.md) | [PNG](SCREEN_2_LIVE_SCOREPAD.png) · [HTML](SCREEN_2_LIVE_SCOREPAD.html) |
| 3 · Scorecard Summary | [SCREEN_3_SCORECARD_SUMMARY.md](../screens/SCREEN_3_SCORECARD_SUMMARY.md) | [PNG](SCREEN_3_SCORECARD_SUMMARY.png) · [HTML](SCREEN_3_SCORECARD_SUMMARY.html) |
| 4 · Match History | [SCREEN_4_MATCH_HISTORY.md](../screens/SCREEN_4_MATCH_HISTORY.md) | [PNG](SCREEN_4_MATCH_HISTORY.png) · [HTML](SCREEN_4_MATCH_HISTORY.html) |

[DESIGN.md](DESIGN.md) is the design system behind these screens, "Electric Pitch Live", exported unchanged from Stitch. It holds every colour, type style, radius and spacing value, plus the component rules.

## At a glance

- **Backgrounds:** midnight navy tiers from `#070b12` to `#182234`. Cards are `#111827`; raised panels are `#182234`.
- **Accents:** Neon Lime `#00ff66` for primary actions and live state, Electric Cyan `#00f0ff`, Boundary Amber `#ffb300`, Wicket Crimson `#ff1744`. Team 1 is neon green, Team 2 is sky cyan.
- **Text:** `#ffffff` for headlines, `#dce2f8` for body, `#8e9bb0` for muted text.
- **Type:** Space Grotesk for headings and labels, Hanken Grotesk for body text, JetBrains Mono for every score, over and rate.
- **Shapes:** rounded cards (mostly 12–16 px corners); full pills for ball outcomes and status chips.
- **Depth:** thin light borders and coloured glows instead of soft shadows.

## Read with care

- **Name:** some mockups say "Fast Line X", "Cricket Line Pro" or "Pro Line". Those names come from a competitor app used as reference. The app is **Cricket Companion** everywhere.
- **DESIGN.md was written for a betting-style live-line app.** Odds, bookmaker panels, back/lay toggles, tablet and desktop layouts, video and wagon wheels are not part of this app. Take the look, not those features.
- **Where a screen and DESIGN.md disagree**, for example the colours of the 4 and 6 buttons or the corner sizes, confirm with the lead before building.
- **The mockups show things the specs don't have:** player names and stats, Player of the Match, overs up to 25 (the spec caps at 20), a profile button, search, venue, share and a bottom tab bar. Settle each one with the lead before building that screen.

## Source

Google Stitch project "Cricket Companion Android App" (`projects/16861804516111758163`).

| Screen | Stitch screen ID |
|---|---|
| Match Setup | `87097488f79c4c9bb5dffa3238960eb4` |
| Live Scorepad | `f82c7da1237a4bef828fdaab86c878f5` |
| Scorecard Summary | `46e963eea6f6477baa11f90974d520c0` |
| Match History | `968a74ff39e54ab8bf0efaa1750e3cb4` |

Design system asset: `assets/519ee9e42a2f44a9a44447bc597f8f5c`.
