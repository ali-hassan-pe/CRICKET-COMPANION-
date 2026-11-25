# Project Guide — How to Use This Template

> **Note:** This file describes the original base template. Where it differs from [ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md), the guidelines win.

This guide explains how to use each part of the stack so you can add features, tests, and configuration without guessing.

---

## 1. Modern Android stack

The template uses:

- **Kotlin 1.9+** with coroutines and Flow
- **Jetpack Compose** for UI (no XML layouts for screens)
- **Material 3** for components and theming
- **Hilt** for dependency injection
- **Retrofit + OkHttp** for networking
- **Room** for local persistence
- **Navigation Compose** for navigation
- **DataStore** (Preferences) for simple key-value storage
- **Security (EncryptedSharedPreferences)** for sensitive data

See [README](README.md) for a full “What’s included” checklist.

---

## 2. Clean Architecture and scalable structure

- **app** — UI only: Composables, ViewModels, navigation. ViewModels depend **only on UseCases**.
- **domain** — UseCases and repository **interfaces**. Pure Kotlin, no Android.
- **data/remote** — Retrofit, OkHttp, repository implementations for **remote** data.
- **data/local** — Room database, DAOs, optional repository implementations for **local** data.
- **core** — DataStore, translations, SecurePreferences, shared utilities.
- **models** — DTOs and API models.

Details: [ARCHITECTURE.md](ARCHITECTURE.md).

---

## 3. Hilt — dependency injection

**Application**

- `@HiltAndroidApp` on your `Application` class (e.g. `BaseApp`).

**Injecting dependencies**

- **ViewModels**: `@HiltViewModel` and inject UseCases in the constructor.
- **Repositories**: Implement interface in data layer; bind in a Hilt module with `@Binds`.

**Modules**

- **NetworkModule** (`data/remote`): provides `Retrofit`, `OkHttpClient`, API services.
- **RepositoryModule** (`data/remote`): binds repository interfaces to implementations.
- **DatabaseModule** (`data/local`): provides `AppDatabase` and DAOs.

**Adding a new injectable**

1. Create interface in domain (if needed).
2. Create implementation in `data/remote` or `data/local`.
3. In the appropriate module: `@Provides` for classes, `@Binds` for interfaces.
4. Inject via constructor in ViewModel or UseCase.

**Tests**

- Use `@HiltAndroidTest` for instrumented tests and `HiltAndroidRule`.
- For unit tests, use `@UninstallModules` to replace production modules or inject test doubles.

---

## 4. Retrofit — adding APIs

**Where**

- API interfaces: `data/remote/.../service/` (e.g. `SampleApiService`).
- Base URL and OkHttp: `NetworkModule`.

**Adding a new API**

1. Add method to the service interface (or create a new one):

   ```kotlin
   @GET("your/endpoint")
   suspend fun getYourData(): Response<YourResponse>
   ```

2. In repository implementation, call the service and map to `APIResult<T>`.
3. Expose via UseCase; ViewModel calls UseCase and exposes state.

**Interceptors**

- Add in `NetworkModule` when building `OkHttpClient` (e.g. auth header, logging).
- Do not add auth headers manually per request; use an interceptor.

---

## 5. Room — local database

**Where**

- **Entity / DAO / Database**: `data/local/`.
- **Hilt**: `DatabaseModule` provides `AppDatabase` and DAOs.

**Adding an entity**

1. Create entity in `data/local/.../entity/` (e.g. `YourEntity.kt` with `@Entity`).
2. Create DAO in `data/local/.../dao/` with `@Dao` and `@Query` / `@Insert` / etc.
3. In `AppDatabase`: add the entity to `entities = [...]` and add an `abstract fun yourDao(): YourDao`.
4. Bump `version` and add a migration (or use `fallbackToDestructiveMigration()` only for dev).

**Using in a UseCase**

- Define a repository interface in domain that returns `Flow<T>` or `suspend` functions.
- Implement it in `data/local` (or a dedicated repo impl that uses both remote and local). Bind in a Hilt module (e.g. in `data/local` or a shared module).
- UseCase injects the repository and calls it; ViewModel uses the UseCase only.

---

## 6. Compose — screens and state

**Conventions**

- One screen per feature folder (e.g. `ui/home/HomeScreen.kt`).
- State: data class (e.g. `HomeState`) held in ViewModel and exposed as `StateFlow`.
- One-off events: optional sealed class + `Channel` in ViewModel; collect in the Composable.

**Collecting state**

```kotlin
val state by viewModel.state.collectAsStateWithLifecycle()
```

**Navigation**

- Routes in `NavRoute`; composable destinations in `NavGraph.kt`.
- ViewModel must **not** hold or use `NavController`; pass callbacks from the Composable (e.g. `onItemClick: () -> Unit`) or use a single-event channel for “navigate to X”.

---

## 7. Flow — in ViewModels and UseCases

- **UseCases** can return `Flow<APIResult<T>>` or `suspend` functions; repository returns Flow or suspend.
- **ViewModel**: in `viewModelScope.launch { useCase(params).collect { ... } }` and emit to `StateFlow` or send to a `Channel`.
- Use `stateIn` or `MutableStateFlow` for UI state; use `Channel` for one-off events.

---

## 8. Unit test setup (TDD-ready)

**Stack**

- JUnit 4, MockK, Turbine, `kotlinx-coroutines-test` (`runTest`).

**Where**

- **Domain**: `domain/src/test/.../usecase/` — test UseCases with mocked repository.
- **App**: `app/src/test/...` — test ViewModels with mocked UseCases if needed.

**Example (UseCase)**

- Mock the repository interface with MockK.
- Call the UseCase and assert on the Flow (e.g. with Turbine) or on a single result.

**Example (ViewModel)**

- Use `runTest`, inject a fake or mock UseCase, call ViewModel methods, and assert on `StateFlow` or state changes.

---

## 9. Design system

- **Colors**: `app/.../theme/Color.kt`; used in `Theme.kt` for light/dark schemes.
- **Typography**: `app/.../theme/Type.kt` → `MaterialTheme.typography`.
- **Components**: Prefer Material 3 from `androidx.compose.material3`; add custom components in `presentation/components/` and use theme colors/typography only.

Full reference: [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md).

---

## 10. CI pipeline

**Location**: `.github/workflows/android.yml`

**What it does**

1. **test**: runs `./gradlew testDebugUnitTest` on push/PR to `main` or `master`.
2. **build**: runs `./gradlew assembleDebug` after tests pass.

**Extending**

- Add a job for `connectedDebugAndroidTest` if you have an emulator in CI.
- Add `./gradlew lint` (or `lintDebug`) if you enable lint and want it in CI.

---

## 11. Sample feature walkthrough

The template includes a minimal “sample” feature to copy from:

- **Domain**: `GetSampleDataUseCase`, `SampleRepository` (interface).
- **Data remote**: `SampleApiService` (Retrofit), `SampleRepositoryImpl` (calls API, returns `Flow<APIResult<SampleResponse>>`).
- **Data local**: `SampleCacheEntity`, `SampleCacheDao`, `AppDatabase` — example of Room (not wired into the sample flow; you can add a UseCase that reads/writes cache).
- **App**: `HomeViewModel` (calls `GetSampleDataUseCase`), `HomeScreen` (Compose), `NavRoute.Home`, `NavGraph` with Home only.

**Flow**

1. User opens app → Home screen.
2. ViewModel calls `getSampleDataUseCase().collect { ... }`.
3. UseCase calls `repository.getSampleData()`.
4. Repository calls Retrofit and maps to `APIResult.Success` or `APIResult.Error`.
5. ViewModel updates state; UI shows loading / content / error.

Use this as the pattern for new features: Domain (interface + UseCase) → Data (impl + API or Room) → App (ViewModel + Screen + NavRoute).

---

## 12. Security best practices

- **Network**: `network_security_config.xml` (e.g. system CAs, debug overrides). See CONFIG.md.
- **Sensitive data**: Use `SecurePreferences` (EncryptedSharedPreferences) from core; do not store secrets in plain DataStore or SharedPreferences.
- **ProGuard**: Release build uses ProGuard; security-related keep rules are in `proguard-rules.pro`.

---

## 13. Production-level quality

- **Modularisation**: app, domain, data/remote, data/local, core, models — clear boundaries.
- **No repository in ViewModel**: only UseCases; testable and consistent.
- **APIResult**: Consistent handling of loading / success / error across the app.
- **Tests**: Unit tests for UseCases (and optionally ViewModels); UI tests for critical screens.
- **CI**: Unit tests and assemble on every push/PR.

---

## Quick reference

| Need to…              | See / Use |
|-----------------------|-----------|
| Add a screen          | ARCHITECTURE.md “Adding a new feature”, NavRoute + NavGraph |
| Add an API            | PROJECT_GUIDE § Retrofit, RepositoryModule |
| Add a table (Room)    | PROJECT_GUIDE § Room, data/local |
| Add DI binding        | PROJECT_GUIDE § Hilt, NetworkModule / RepositoryModule / DatabaseModule |
| Theming / design      | DESIGN_SYSTEM.md, theme/Color.kt, Type.kt |
| Unit test a UseCase   | domain/src/test, MockK, Turbine, runTest |
| Run CI locally        | `./gradlew testDebugUnitTest` then `assembleDebug` |
