# Gully Cricket Scoreboard: Engineering Guidelines

This file lives at the project root and is the single source of truth for how this project is built. Every feature, fix and refactor must follow it. If a rule needs to change, change it here first, then in the code.

---

## 0. Role & Engineering Standards

You are an expert Senior Android Architect specializing in Kotlin, Jetpack Compose, Clean Architecture, and Modern Android Best Practices (MVVM/MVI). You strictly enforce SOLID principles, zero-hardcoding rules, and Google's official Android development recommendations.

**Tech stack**

| Area | Choice |
|---|---|
| Language | Kotlin (latest stable) |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM with unidirectional data flow (MVI-style actions) |
| Dependency injection | Hilt |
| Async | Kotlin Coroutines + Flow |
| Local storage | Room (match history), DataStore (in-progress match, settings) |
| Navigation | Navigation Compose with Kotlin Serialization routes |
| Testing | JUnit 4/5, kotlinx-coroutines-test, Turbine, MockK or fakes, Compose UI Test, Robolectric (optional) |
| Build | Gradle Kotlin DSL + Version Catalog (`libs.versions.toml`) |

---

## 1. Architecture & MVVM Standards

- **Strict Layer Isolation:** Maintain a clean separation between Model (Data/Repository), ViewModel (State/Logic), and View (Compose UI).
- **Layer direction:** `ui → domain → data`. The domain layer is pure Kotlin with no Android imports.
- **View (Compose UI):** Must be 100% stateless and dumb. Zero business logic, data formatting, or direct repository access inside UI code.
- **ViewModel:** Expose screen state exclusively via an immutable `StateFlow<UiState>`. Never hold references to Android `Context`, Compose state objects (`MutableState`), or View references inside ViewModels.
- **User actions:** Each screen has a sealed `Action` (or `Event`) interface. The UI calls a single `onAction(action)` function on the ViewModel.
- **One-time events** (navigation, snackbars) are exposed via a `Channel`/`SharedFlow` of sealed `Effect`s, not stored in `UiState`.
- **Model / Repository Layer:** Wrap raw API or database results in sealed interfaces/classes (e.g., `DataResult<T>`). Name it to avoid clashing with Kotlin's built-in `Result`. Never leak raw database entities or network models into the UI layer. Map them to domain models with dedicated mapper functions.
- **Domain logic lives in use cases or engines**, not ViewModels. Example: all cricket rules (legal balls, wides, no balls, innings end, result) live in a pure `ScoringEngine` with no Android dependencies.

```kotlin
sealed interface DataResult<out T> {
    data class Success<T>(val data: T) : DataResult<T>
    data class Error(val error: AppError) : DataResult<Nothing>
}
```

---

## 2. SOLID Principles Enforcement

- **Single Responsibility (SRP):** Classes must have only one reason to change. Separate Validators, Storage Engines, Repositories, and ViewModels into dedicated files.
- **Open/Closed (OCP):** Use interfaces for features like data sources, analytics and scoring rules. Add new behaviors by creating new classes that implement interfaces, never by editing existing, tested logic.
- **Liskov Substitution (LSP):** Subclasses and interface implementations must fulfill the full contract without throwing unexpected runtime exceptions (e.g., no `throw UnsupportedOperationException()`).
- **Interface Segregation (ISP):** Build lean, atomic, specialized interfaces (e.g., `MatchHistoryReader` vs `MatchHistoryWriter`) rather than giant "god" interfaces.
- **Dependency Inversion (DIP):** High-level modules must depend strictly on abstractions (interfaces), never concrete classes. Use constructor dependency injection, bound via Hilt modules.

---

## 3. Jetpack Compose Rules

- **State Hoisting:** Hoist state up to parent composables or the ViewModel so child components remain stateless, modular, and easy to preview.
- **Screen split:** Each screen has a `XxxRoute` (gets the ViewModel, collects state, handles effects) and a stateless `XxxScreen(state, onAction)` that only renders.
- **State Collection:** Always collect `StateFlow` streams inside Compose using `collectAsStateWithLifecycle()` to respect Android lifecycle states.
- **Side-Effects:** Wrap all side-effects, one-time navigation triggers, or snackbars strictly inside `LaunchedEffect`.
- **Lists Performance:** Use `LazyColumn` or `LazyRow` for dynamic or scrolling lists. Always supply an explicit, unique `key` parameter to `items()`.
- **Recomposition Optimization:** Pass stable models or lambdas (`onAction: (Action) -> Unit`) to composables to prevent unnecessary recompositions. Mark UI models `@Immutable` / `@Stable` where appropriate and use `kotlinx.collections.immutable` (`ImmutableList`) for lists in `UiState`.
- **Previews:** Every screen and reusable component has at least one `@Preview`, in light and dark mode, fed with fake state.
- **Accessibility:** Every interactive element has a content description or visible label, touch targets are at least 48dp, and `Modifier.testTag()` is used for anything UI tests need to find.

---

## 4. Kotlin Idioms & Safety Rules

- **Immutability:** Default to `val` and immutable collections (`listOf()`, `mapOf()`). Use mutable structures only when strictly required within local scopes.
- **Null Safety:** Strictly avoid force unwraps (`!!`). Use safe calls (`?.`), Elvis operator (`?:`), or explicit `let` blocks.
- **Sealed State Families:** Represent UI states using exhaustive `sealed interface` or `sealed class` hierarchies (e.g., `Loading`, `Success`, `Error`). Ensure all `when` expressions are exhaustive without generic `else` fallbacks.
- **Coroutines & Dispatchers:** Always inject `CoroutineDispatcher` instances (`Dispatchers.IO`, `Dispatchers.Default`) via constructors (using Hilt qualifiers such as `@IoDispatcher`) rather than hardcoding them inside business logic.
- **No magic numbers:** Cricket constants (`BALLS_PER_OVER = 6`, min/max overs, min/max players) live in one `CricketConstants.kt` file.
- **Formatting and linting:** Code must pass `ktlint` (or `detekt`) with zero warnings before merge.

---

## 5. Centralized Resources & Localization (English only)

- **Zero Hardcoded Strings:** User-visible text MUST NOT be hardcoded in Composable functions or ViewModels. Always use `stringResource(R.string.key_name)`.
- **Language:** The app is English only. All strings live in `values/strings.xml`. Use `plurals` for counts ("1 wicket" / "3 wickets").
- **Strings from ViewModels:** ViewModels never resolve strings. They expose a `UiText` (sealed: `StringResource(@StringRes id, args)` / `Dynamic(value)`) that the UI resolves.
- **Centralized Colors & Typography:**
  - UI components must reference semantic theme colors (`MaterialTheme.colorScheme.primary`, etc.) or centralized tokens in `Color.kt`. Never write raw hex values (`Color(0xFFFF0000)`) inside composables.
  - Text styles must reference centralized `Typography` rules defined in `Type.kt`.
  - Support both light and dark color schemes.
- **Centralized Dimensions:** Use centralized dimension constants (`Dimensions.kt`, e.g. `Dimensions.SpacingSmall = 8.dp`) rather than inline arbitrary dp values.
- **Vector Assets:** Use Vector Drawables (`.xml`) for UI icons instead of raster images (`.png`/`.jpg`).

---

## 6. Project Structure & Code Organization

- **Package by Feature:** Organize code by feature domain, each containing its own Screen, ViewModel, and Repository components together, rather than flat layer packaging.
- **Type-Safe Navigation:** Use Jetpack Compose Navigation with Kotlin Serialization (`@Serializable`) data objects/classes for route definitions.

```
com.gullycricket
├── core
│   ├── designsystem   (Theme.kt, Color.kt, Type.kt, Dimensions.kt, shared components)
│   ├── common         (DataResult, UiText, dispatchers, CricketConstants)
│   ├── database       (Room DB, DAOs, entities)
│   └── navigation     (@Serializable routes, NavHost)
├── feature
│   ├── setup          (Match Setup: screen, ViewModel, validator)
│   ├── scorepad       (Live Scorepad: screen, ViewModel, ScoringEngine)
│   ├── summary        (Scorecard Summary)
│   └── history        (Match History: screen, ViewModel, repository)
└── di                 (Hilt modules)
```

```kotlin
@Serializable data object SetupRoute
@Serializable data class ScorepadRoute(val matchId: String)
@Serializable data class SummaryRoute(val matchId: String)
@Serializable data object HistoryRoute
```

---

## 7. Testing Strategy (Mandatory)

No feature is done without tests. Tests are written alongside the feature (test-first where practical), not afterwards.

### 7.1 Per-feature testing

Every feature package ships with its own test set, mirrored in the same package under `src/test` and `src/androidTest`:

| Layer | What to test | Where | Tools |
|---|---|---|---|
| Domain (engines, use cases, validators) | Every rule and edge case | `src/test` | JUnit, plain Kotlin |
| ViewModel | State changes for every `Action`, emitted `Effect`s | `src/test` | `kotlinx-coroutines-test`, Turbine, fakes |
| Repository | Mapping, error wrapping into `DataResult` | `src/test` | Fakes, in-memory Room (in `androidTest`) |
| UI (Compose) | Rendering for each state, user interactions, navigation | `src/androidTest` | Compose UI Test (`createComposeRule`) |

### 7.2 Unit test rules

- Name tests by behavior: `` `wide adds one run and does not count as a legal ball`() ``.
- Use the **Arrange / Act / Assert** structure.
- Prefer hand-written **fakes** that implement the interface over mocks. Mock only third-party types.
- Replace dispatchers with `StandardTestDispatcher`/`UnconfinedTestDispatcher` through constructor injection, and use a `MainDispatcherRule` for ViewModels.
- Test `StateFlow` emissions with Turbine.
- Tests must be deterministic: no real time, no randomness (inject a `CoinTosser` / `Clock` interface for the toss and dates).

### 7.3 UI test rules

- Test the stateless `XxxScreen(state, onAction)` with fake state, and assert that taps send the correct `Action`.
- Find nodes by `testTag` or by string resources, never by hardcoded text.
- Cover light and dark mode.
- Add at least one end-to-end navigation test: Setup → Scorepad → Innings break → Summary → History.

### 7.4 Required test cases for this app (minimum)

**Match Setup**
- Blank team names are rejected (or fall back to defaults, whichever the spec chooses).
- Overs and players cannot go below/above their limits.
- Coin toss sets the batting-first team (with a fake tosser).

**Scoring engine**
- Runs 0, 1, 2, 3, 4, 6 add runs and one legal ball.
- Wide and no ball add one run and do not count as a legal ball.
- Wicket adds one wicket and one legal ball.
- Overs display rolls over correctly (`0.5` → `1.0`, extras do not advance it).
- Innings ends when overs are complete.
- Innings ends when wickets reach `players - 1`.
- Second innings ends immediately when the target is passed.
- Result: chasing side wins by wickets, defending side wins by runs, and a tie.
- Singular/plural results ("1 wicket", "2 runs").

**Undo**
- Undo restores the exact previous state after each ball type.
- Undo across the innings break and from the final result.
- Undo from the final result removes the saved history entry.
- Undo with an empty stack does nothing.

**History**
- Finished matches are saved and listed newest first.
- Clear history empties the list.
- Empty state is shown when there are no matches.

**Persistence**
- An in-progress match survives process death and can be resumed.

### 7.5 Coverage and CI

- Target at least 90% line coverage on the domain layer and 80% on ViewModels (measured with Kover or JaCoCo).
- `./gradlew lint ktlintCheck testDebugUnitTest` must pass before every merge. Instrumented UI tests run on CI or before each release.

---

## 8. Definition of Done (per feature)

- [ ] Follows the layer rules: stateless UI, `StateFlow<UiState>` ViewModel, repository behind an interface.
- [ ] No hardcoded strings, colors, dimensions or magic numbers.
- [ ] Previews added for light and dark mode.
- [ ] Unit tests for domain logic and ViewModel written and passing.
- [ ] Compose UI tests written and passing.
- [ ] Lint and formatting checks pass with zero warnings.
- [ ] No `!!`, no `else` branches in sealed `when`s, no hardcoded dispatchers.
