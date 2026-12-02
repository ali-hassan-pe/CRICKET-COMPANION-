# Cricket Companion

An Android app for scoring a gully cricket match ball by ball, on one phone, with no account and
no internet. Four screens: set the match up, score it live, read the scorecard, and look back at
finished matches.

The rules this project is built to are in **[ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md)**,
and each screen is specified in **[docs/screens/](docs/screens/)**. Where anything else disagrees
with the guidelines, the guidelines win.

## The app

| Screen | What it does |
|---|---|
| **Match Setup** | Team names, overs (1–25), players a side, optional squad names, and the toss. |
| **Live Scorepad** | Ball-by-ball scoring: runs, wides, no balls, byes, wickets and undo; the innings break; the chase. |
| **Scorecard Summary** | The result, both innings in batting order, full batting and bowling cards, and Player of the Match. |
| **Match History** | Every finished match, newest first, with search, team filters, swipe to delete with undo, and clear history. |

Matches in progress survive the app being closed; finished matches are kept until the user
deletes them. Nothing leaves the phone.

## Stack

Kotlin · Jetpack Compose + Material 3 · Hilt · Coroutines and Flow · Room (finished matches) ·
DataStore (the match in progress) · Navigation Compose with type-safe routes · JUnit 4, Turbine,
Compose UI Test · Kover · ktlint.

minSdk 24, targetSdk 37. The app is English only and always dark (the locked "Dark neon" design).

## Modules

```
app        Screens, ViewModels, navigation, the design system, Hilt wiring
domain     Pure Kotlin: the scoring engine, the result, the summary, history. No Android.
data/local Room for finished matches, DataStore for the match in progress
testing    Fakes and test rules shared by every module's tests
```

Dependencies point one way: `app → domain ← data/local`. The domain module is plain Kotlin, so
Android code cannot compile into it.

Inside `app`, code is grouped by screen (`feature/setup`, `feature/scorepad`, `feature/summary`,
`feature/history`), each with its `Route` (gets the ViewModel), its stateless `Screen`, its
`Action`/`UiState`/`Effect` and its mapper.

## Getting started

Needs Android Studio 2026.1 or newer and JDK 17 (Android Studio's own JDK will do).

```bash
./gradlew installDebug          # build and install
./gradlew testDebugUnitTest     # unit tests (JVM, fast)
./gradlew connectedDebugAndroidTest   # UI and database tests (needs a device or emulator)
```

Before any merge, the guidelines (§7.5) require:

```bash
./gradlew lint ktlintCheck testDebugUnitTest :domain:koverVerify :app:koverVerifyDebug
```

`./gradlew ktlintFormat` fixes formatting. The same checks run in CI on every push and pull
request ([.github/workflows/android.yml](.github/workflows/android.yml)).

## Testing

Every rule of cricket is tested in `domain` as plain Kotlin, every ViewModel with Turbine and
fakes, every screen with Compose UI tests (including large text, small phones, landscape and
right-to-left), and the database with an in-memory Room instance on a device. Coverage is
enforced: at least 90% of the domain layer and 80% of ViewModels.

There is one end-to-end test, `FullJourneyTest`, that plays a whole match from Setup to History.

## Measuring speed

`scripts/perf/` measures each screen on a real device or emulator with `adb`, using the
`benchmark` build (release code, debug-signed) — never a debug build, which runs several times
slower.

```bash
./gradlew :app:assembleBenchmark
scripts/perf/measure_history.sh
```

## Other documents

- [ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md) — the rules. Read before changing code.
- [docs/screens/](docs/screens/) — what each screen must do.
- [docs/design/](docs/design/) — the locked design and its tokens.
- [ARCHITECTURE.md](ARCHITECTURE.md) — how the layers fit together.
- [CONFIG.md](CONFIG.md) — release signing.
