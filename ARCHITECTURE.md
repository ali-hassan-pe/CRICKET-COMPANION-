# Architecture

> **Note:** This file describes the original base template. Where it differs from [ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md), the guidelines win.

## Clean layers

| Layer   | Module(s)       | Contents                                      | Allowed dependencies        |
|---------|-----------------|-----------------------------------------------|-----------------------------|
| UI      | `app`           | Composables, ViewModels, navigation           | domain, core, data, models  |
| Domain  | `domain`        | UseCases, repository interfaces               | models, extensionmodule     |
| Data    | `data/remote`   | Repository implementations, Retrofit, OkHttp   | domain, models, core        |
| Data    | `data/local`    | Room Database, entities, DAOs                 | domain, models, core        |
| Shared  | `core`          | DataStore, security-crypto, TranslationManager (asset JSON), SecurePreferences | extensionmodule             |
| Models  | `models`        | DTOs, API request/response classes            | extensionmodule (optional)  |

- **Domain has no Android dependencies.** It is pure Kotlin so it stays testable and reusable.
- **ViewModels talk only to UseCases.** They must not inject or use repositories directly.

## Naming conventions

- **UseCase**: `GetXxxUseCase`, `SubmitXxxUseCase`; implement `BaseUseCase<Params, Result>`.
- **Repository interface**: `XxxRepository` in `domain/.../repository/featurename/`.
- **Repository implementation**: `XxxRepositoryImpl` in `data/remote/.../repository/featurename/`.
- **UI state**: `XxxState` (data class with all screen state).
- **One-off events**: optional `XxxEvent` sealed class + `Channel<XxxEvent>` in the ViewModel.
- **Navigation**: `NavRoute` enum with `path`; routes registered in `NavGraph.kt`.

## Dependency rule

- **ViewModel → UseCase only.** No repository (or API service) in the ViewModel.
- **UseCase → Repository interface.** UseCase receives the interface via constructor injection.
- **Data layer** implements the interface and is bound in Hilt’s `RepositoryModule`.

## Data flow (sample feature)

1. User interacts with the UI.
2. Composable calls ViewModel method (e.g. `viewModel.loadSampleData()`).
3. ViewModel calls `useCase(param).collect { ... }` and updates a `StateFlow`.
4. UseCase calls `repository.getXxx()` (returns `Flow<APIResult<T>>`).
5. Repository (in data layer) calls Retrofit and maps result to `APIResult.Success` or `APIResult.Error`.
6. ViewModel emits new state; Composable recomposes via `collectAsState()`.

## APIResult

Domain and data layers use a common wrapper: `APIResult<T>` (Success, Error, Loading). ViewModels and UI map this to `State` and display loading, content, or error.

## Hilt

- **Application**: `@HiltAndroidApp` on `BaseApp`.
- **ViewModels**: `@HiltViewModel` and constructor-inject UseCases.
- **Repositories**: Interfaces bound to implementations in `RepositoryModule` with `@Binds`.
- **Network**: Retrofit and OkHttp provided in `NetworkModule` (in `data/remote`).
