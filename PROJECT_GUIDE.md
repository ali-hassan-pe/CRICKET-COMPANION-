# Project Guide — How to Use This Template

> **Note:** The blueprint here is the original base template's, and the practices still stand.
> Sections marked **Changed** record where Cricket Companion now differs. Where anything differs
> from [ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md), the guidelines win.

This guide explains how to use each part of the stack so you can add features, tests, and configuration without guessing.

---

## 1. Modern Android stack

**Changed — the versions moved on and two pieces went away.** What this app uses:

- **Kotlin 2.3** with coroutines and Flow (AGP 9.2 compiles Kotlin itself, so modules no longer
  apply the Kotlin Android plugin)
- **Jetpack Compose** for UI (no XML layouts for screens) with **Material 3**
- **Hilt** for dependency injection
- **Room** for finished matches, **DataStore** (typed, not Preferences) for the match in progress
- **Navigation Compose** with type-safe `@Serializable` routes
- ~~Retrofit + OkHttp~~ — removed: the app is offline and talks to nothing
- ~~EncryptedSharedPreferences~~ — removed with the `core` module: nothing secret is stored

minSdk 24, targetSdk 37. See [README](README.md) for what the app does.

---

## 2. Clean Architecture and scalable structure

- **app** — UI only: Composables, ViewModels, navigation, the design system and the Hilt wiring.
  ViewModels depend **only on UseCases**.
- **domain** — UseCases and repository **interfaces**. Pure Kotlin, no Android.
- **data/local** — Room database and DAOs, the DataStore for the match in progress, and the
  repository implementations for both.
- **testing** — fakes for every repository and shared test rules, used by all three.

**Changed — three modules were removed** because nothing used them: `data/remote` (no
networking), `models` (domain models cover it), `core` (held only an encrypted-preferences helper
built on a deprecated alpha library), and the empty `buildSrc`. Shared UI code lives in
`app/core/`, which is a package, not a module.

Details: [ARCHITECTURE.md](ARCHITECTURE.md).

---

## 3. Hilt — dependency injection

**Application**

- `@HiltAndroidApp` on your `Application` class — here `CricketCompanionApp`.

**Injecting dependencies**

- **ViewModels**: `@HiltViewModel` and inject UseCases in the constructor.
- **Repositories**: Implement interface in data layer; bind in a Hilt module with `@Binds`.

**Changed — the modules, now that there is no network layer** (all in `data/local/.../di/`
unless noted):

- **HistoryDatabaseModule**: provides the Room database and its DAOs.
- **ActiveMatchStorageModule**: provides the DataStore holding the match in progress.
- **CompletedMatchRepositoryModule / MatchHistoryRepositoryModule**: bind the domain's repository
  interfaces to the Room implementations.
- **DispatchersModule** (`app/di`): provides `@IoDispatcher` and `@DefaultDispatcher`, so no class
  ever hardcodes one.
- **CoinTossModule** (`app/di`): the toss, kept in a module of its own so a test can swap in a coin
  it controls without replacing anything else.

**Adding a new injectable**

1. Create the interface in domain (if needed) — lean and specific, not a god interface.
2. Create the implementation in `data/local`.
3. In the appropriate module: `@Provides` for classes, `@Binds` for interfaces. Anything holding
   a file or a database is `@Singleton`.
4. Inject via constructor in the ViewModel or UseCase.

**Tests**

- Unit tests need no Hilt: build the class under test with the fakes from the `testing` module.
- Instrumented tests use `@HiltAndroidTest` with `HiltAndroidRule`; the fakes are installed with
  `@TestInstallIn` (see `app/src/androidTest/.../di/`), or per test with `@UninstallModules` plus
  `@BindValue` when only one binding should change.

---

## 4. Networking — **Changed: there is none**

Retrofit, OkHttp and the `data/remote` module were removed. Cricket Companion scores and stores
every match on the phone and sends nothing anywhere, which is why it needs no internet permission
and no privacy policy for data sharing.

The blueprint still applies if an API is ever added: put the service interfaces in a new
`data/remote` module, provide Retrofit and OkHttp from a `NetworkModule`, add auth and logging as
interceptors rather than per request, and map responses into the same `DataResult<T>` the rest of
the app already uses (see §13) so nothing above the data layer has to change.

---

## 5. Room — local database

**Where**

- **Entity / DAO / Database**: `data/local/.../history/` and `.../database/`. The database is
  `CricketCompanionDatabase`; today it holds one table, `completed_matches`.
- **Hilt**: `HistoryDatabaseModule` provides the database and its DAOs.

**Adding an entity**

1. Create the entity beside the others, with `@Entity` and explicit `@ColumnInfo` names.
2. Create the DAO with `@Dao` and `@Query` / `@Upsert` / etc. Return a `Flow` for anything the UI
   should see change by itself.
3. In `CricketCompanionDatabase`: add the entity to `entities = [...]` and an
   `abstract fun yourDao(): YourDao`.
4. Bump `version` **and write a migration**.

**Changed — never lose a user's matches.** `exportSchema` is on and every version's schema is
committed under `data/local/schemas`, with the Room Gradle plugin pointing at it.
`DatabaseMigrationTest` opens a database built from an old schema and checks this version accepts
it; add a case to it with each new version. **Do not use `fallbackToDestructiveMigration()`**, even
in development — it silently deletes every saved match.

**Changed — the stored format is pinned by tests.** Both stores write every field, defaults
included, so changing a default later cannot change what an old file means. `ActiveMatchSerializerTest`
and `CompletedMatchMapperTest` hold a file and a set of column codes exactly as the first version
wrote them; never edit those fixtures, add new ones beside them.

**Using in a UseCase**

- Define a repository interface in domain that returns `Flow<T>` or `suspend` functions.
- Implement it in `data/local` (or a dedicated repo impl that uses both remote and local). Bind in a Hilt module (e.g. in `data/local` or a shared module).
- UseCase injects the repository and calls it; ViewModel uses the UseCase only.

---

## 6. Compose — screens and state

**Conventions**

- One screen per feature folder: `feature/<screen>/` with `XxxRoute`, `XxxScreen`, `XxxViewModel`,
  `XxxAction`, `XxxUiState`, `XxxEffect` and `XxxUiStateMapper`.
- **Changed — Route and Screen are separate.** `XxxRoute` gets the ViewModel, collects state and
  turns Effects into navigation; `XxxScreen(state, onAction)` is stateless and draws only, so it
  can be tested and previewed with fake state.
- State: a sealed `UiState` exposed as `StateFlow`, built by a pure mapper. Lists in it are
  `ImmutableList` and models are `@Immutable`, so Compose can skip redraws.
- One-off events: a sealed `Effect` on a `Channel`, collected by `ObserveEffects` in the Route,
  which only runs them while the screen is visible.
- **Changed — no text in the UI layer.** ViewModels expose `UiText` (a resource id plus
  arguments); the Composable resolves it. ViewModels never touch `Context`.

**Collecting state**

```kotlin
val state by viewModel.state.collectAsStateWithLifecycle()
```

**Navigation**

- **Changed — type-safe routes.** `@Serializable` objects in `core/navigation/Routes.kt`;
  destinations in `CricketCompanionNavHost.kt`. A route's arguments are read from the
  `SavedStateHandle` by name, and `RouteArgumentsTest` pins those names so renaming a field cannot
  silently break every match.
- ViewModel must **not** hold or use `NavController`; it sends an `Effect` and the Route calls the
  navigation callback.

---

## 7. Flow — in ViewModels and UseCases

- **UseCases** return `Flow<DataResult<T>>` or `suspend` functions; the repository returns a Flow
  or a suspend function. (**Changed:** the result type is `DataResult`, not `APIResult` — see §13.)
- **ViewModel**: in `viewModelScope.launch { useCase(params).collect { ... } }` and emit to `StateFlow` or send to a `Channel`.
- Use `stateIn` or `MutableStateFlow` for UI state; use `Channel` for one-off events.
- **Changed — work that must not be cancelled.** `viewModelScope` dies with the screen. A write
  that must finish once started — saving a finished match, undoing a result — runs in
  `withContext(NonCancellable)` inside its use case, so leaving the screen mid-save cannot lose it.

---

## 8. Unit test setup (TDD-ready)

**Stack**

- JUnit 4, Turbine, `kotlinx-coroutines-test` (`runTest`).
- **Changed — fakes, not mocks.** MockK was dropped. The guidelines (§7.2) prefer hand-written
  fakes that implement the interface; they live in the `testing` module and every test shares them
  (`FakeActiveMatchRepository`, `FakeCompletedMatchRepository`, `FakeClock`, `FakeCoinTosser`,
  `MainDispatcherRule`). A fake can also be told to fail or to be slow, which is how error paths
  and mid-write cancellation are tested.

**Where**

- **Domain**: `domain/src/test/` — every cricket rule and use case, as plain Kotlin.
- **App**: `app/src/test/` — ViewModels and the pure mappers.
- **Data**: `data/local/src/test/` — mapping and error wrapping; `src/androidTest/` — the real Room
  database, in memory.
- **UI**: `app/src/androidTest/` — each screen, its responsive behaviour, and the whole journey.

**Example (UseCase)**

- Build the use case with the fakes, call it, and assert on the result or the Flow with Turbine.

**Example (ViewModel)**

- Use `runTest` with `MainDispatcherRule`, build the ViewModel with fakes, send Actions, and assert
  on `StateFlow` and the Effects collected from the channel.

**Changed — coverage is enforced, not hoped for.** `./gradlew :domain:koverVerify
:app:koverVerifyDebug` fails the build below 90% of the domain layer and 80% of ViewModels; both
sit above 98% today.

---

## 9. Design system

**Changed — the design system moved and the app is always dark.**

- **Colors**: `app/.../core/designsystem/theme/Color.kt`; one neon dark scheme, no light scheme.
- **Typography**: `app/.../core/designsystem/theme/Type.kt` → `MaterialTheme.typography`, plus
  `CricketCompanionTheme.typography` for the score numbers.
- **Spacing and sizes**: `Dimensions.kt` — no inline dp values in Composables.
- **Components**: prefer Material 3; shared custom components go in
  `core/designsystem/components/`, screen-only ones in `feature/<screen>/components/`.

Full reference: [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md).

---

## 10. CI pipeline

**Location**: `.github/workflows/android.yml`

**What it does**

1. **test**: runs `./gradlew lint ktlintCheck testDebugUnitTest koverVerify` on push/PR to `main`
   or `master` — the same check the guidelines (§7.5) require before every merge.
2. **build**: runs `./gradlew assembleDebug` after tests pass.

**Changed — lint, formatting and coverage are already in CI**, and lint runs with
`warningsAsErrors`, so a warning fails the build.

**Extending**

- Add a job for `connectedDebugAndroidTest` if you have an emulator in CI; until then run it
  locally before merging (see §8).

---

## 11. Sample feature walkthrough

**Changed — the template's sample Home flow was deleted.** Copy a real screen instead; Match
History is the smallest complete one:

- **Domain**: `MatchHistoryReader` / `MatchHistoryCleaner` (interfaces), `MatchHistoryEntry`
  (model), `ObserveMatchHistoryUseCase`, `DeleteMatchUseCase`, `RestoreMatchUseCase`.
- **Data local**: `MatchHistoryDao` and `RoomMatchHistoryRepository`, which wrap Room failures into
  `DataResult.Error(AppError.Storage)`.
- **App**: `HistoryViewModel`, `HistoryUiState` + `HistoryUiStateMapper`, `HistoryScreen` (stateless)
  and `HistoryRoute`, with `HistoryRoute` in `core/navigation/Routes.kt`.

**Flow**

1. User opens History.
2. The ViewModel collects `observeMatchHistory()` and maps each emission into `UiState` off the
   main thread.
3. The use case reads the repository's `Flow<DataResult<List<MatchHistoryEntry>>>`.
4. The repository reads Room and maps rows to domain models, turning failures into `AppError`.
5. The ViewModel updates state; the screen shows loading / list / empty / error.

Use this as the pattern for new features: Domain (interface + UseCase) → Data (implementation) →
App (ViewModel + mapper + Screen + Route).

---

## 12. Security best practices

**Changed — there is less to secure, and both template pieces went away.**

- **Network**: `network_security_config.xml` was removed with the networking layer. The app
  requests no permissions at all and sends nothing off the phone.
- **Sensitive data**: `SecurePreferences` was removed with the `core` module. Nothing secret is
  stored — only team names, scores and match results. If that ever changes, add encryption then,
  and do not put secrets in plain DataStore or SharedPreferences.
- **R8**: the release build is shrunk, optimised and resource-shrunk. Keep `proguard-rules.pro`
  minimal: broad `-keep class androidx.**` style rules switch off optimisation and make the app
  slower.
- **Debug builds** enable StrictMode, so storage read on the main thread, or a leaked activity,
  shows up in logcat instead of going unnoticed.

---

## 13. Production-level quality

- **Modularisation**: app, domain, data/local, testing — clear boundaries, and the domain module
  is plain Kotlin so Android code cannot compile into it.
- **No repository in ViewModel**: only UseCases; testable and consistent.
- **Changed — `DataResult`, not `APIResult`**: a sealed `Success` / `Error(AppError)` returned by
  every repository call. Named this way so it does not clash with Kotlin's own `Result`, and kept
  now that there is no API. Exceptions are caught narrowly at the data layer and turned into an
  `AppError`; nothing throws into a ViewModel.
- **Tests**: every cricket rule, every ViewModel Action and Effect, every screen state, the real
  database, and one end-to-end journey.
- **CI**: lint, formatting, unit tests, coverage and assemble on every push/PR.

---

## Quick reference

**Changed — updated for this app.**

| Need to… | See / Use |
|---|---|
| Add a screen | ARCHITECTURE.md “A screen”, `Routes.kt` + `CricketCompanionNavHost.kt` |
| Add an API | § 4 — there is no network layer; the blueprint is there if one is added |
| Add a table (Room) | § 5 — `data/local`, and write the migration plus its test |
| Add DI binding | § 3 — the modules in `data/local/.../di/` and `app/di/` |
| Theming / design | DESIGN_SYSTEM.md, `core/designsystem/theme/` |
| Unit test a UseCase | `domain/src/test`, the fakes in `testing`, Turbine, `runTest` |
| Run the merge check locally | `./gradlew lint ktlintCheck testDebugUnitTest :domain:koverVerify :app:koverVerifyDebug` |
| Run the UI tests | `./gradlew connectedDebugAndroidTest` (device or emulator) |
| Measure speed | `./gradlew :app:assembleBenchmark` then `scripts/perf/` |
