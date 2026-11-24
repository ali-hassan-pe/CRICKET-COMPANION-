# Android Base App Template

> **Note:** This file describes the original base template. Where it differs from [ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md), the guidelines win.

Starter template for Android apps: **Clean Architecture**, multi-module, **Jetpack Compose**, **Hilt**, **Retrofit**, **Room**, **TDD-ready**, **CI/CD ready**. Use this repo as the base for new projects so every team member works from the same structure and practices.

## What’s included (checklist)

| Component | Description |
|-----------|-------------|
| **Modern Android stack** | Kotlin, Coroutines, Flow, Compose, Material 3, Navigation Compose |
| **Clean Architecture** | app → domain → data (remote + local); ViewModels use UseCases only |
| **Hilt** | DI for ViewModels, repositories, Retrofit, Room, core |
| **Retrofit** | Networking in `data/remote` with OkHttp and interceptors |
| **Room** | Local DB in `data/local` (entities, DAOs, Database, Hilt) |
| **Compose** | UI and theming (see [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md)) |
| **Flow** | StateFlow in ViewModels; Flow from UseCases/Repositories |
| **Security best practices** | Network config, SecurePreferences (EncryptedSharedPreferences), ProGuard |
| **Scalable architecture** | Reusable modules: core, domain, data/remote, data/local, models |
| **TDD-ready setup** | Unit tests (JUnit, MockK, Turbine, coroutines-test); sample UseCase test |
| **Unit test setup** | Domain and app test source sets; Hilt testing support |
| **Design system** | Theme (Color, Type), Material 3; doc: [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) |
| **CI pipeline** | GitHub Actions: unit tests → assembleDebug on push/PR to main/master |
| **CI/CD ready** | Add signing and deploy steps in CONFIG or your CI |
| **Production-level quality** | ProGuard, 16KB page size, edge-to-edge, translations |
| **Sample feature** | Home flow: GetSampleDataUseCase, SampleRepository, HomeScreen (see [PROJECT_GUIDE.md](PROJECT_GUIDE.md)) |
| **Project documentation** | [README](README.md), [ARCHITECTURE.md](ARCHITECTURE.md), [CONFIG.md](CONFIG.md), [PROJECT_GUIDE.md](PROJECT_GUIDE.md), [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) |

**How to use each part of the stack:** [PROJECT_GUIDE.md](PROJECT_GUIDE.md).

## Prerequisites

- **Android Studio** (latest stable, or Hedgehog | 2023.1.1+)
- **JDK 17**
- **Android SDK** (compileSdk 35, minSdk 24)

## Quick start

1. Clone this repo (or copy the `android-base-template` folder into a new Git repo).
2. Open the project in Android Studio and sync Gradle.
3. (Optional) To use your own package name, run:  
   `./scripts/new_project.sh com.yourcompany.yourapp`
4. Run the app: **Run** > **Run 'app'** (or `./gradlew installDebug`).
5. Run tests: **Run** > **Run 'Tests in android-base-template'** or:
   - Unit tests: `./gradlew testDebugUnitTest`
   - UI tests: `./gradlew connectedDebugAndroidTest` (emulator or device required)

## Project structure

```
android-base-template/
├── app/                    # UI layer: Compose screens, ViewModels, navigation
│   └── assets/translations/ # JSON translation files (en.json, etc.)
├── core/                   # Shared: DataStore, security-crypto, TranslationManager, SecurePreferences
├── data/remote/            # Retrofit API, repository implementations (remote)
├── data/local/             # Room database, entities, DAOs (local)
├── domain/                 # Domain layer: UseCases, repository interfaces
├── models/                 # DTOs and API models
├── extensionmodule/        # Shared Kotlin extensions
├── config/                 # Signing config (see CONFIG.md)
├── scripts/                # new_project.sh for package rename
└── gradle/
    └── libs.versions.toml  # Version catalog
```

## Included best practices

- **Translations**: JSON files in `app/src/main/assets/translations/` (e.g. `en.json`). Loaded by `TranslationManager` in core; use `rememberTranslationManager()` and `.string("key")` in Composables.
- **Security**: `network_security_config.xml` (system CAs, debug overrides, localhost for tests); `SecurePreferences` (EncryptedSharedPreferences via security-crypto) for sensitive data; ProGuard rules for release.
- **16 KB page size**: Packaging configured for native libraries (`jniLibs.useLegacyPackaging = false`, META-INF excludes).
- **Edge-to-edge**: `enableEdgeToEdge()` in MainActivity; `Modifier.systemBarsPadding()` on root content.

## Architecture (high level)

- **app** → Compose UI and ViewModels. ViewModels depend **only on UseCases** (never on repositories directly).
- **domain** → UseCases and repository **interfaces**. No Android dependencies; pure Kotlin.
- **data/remote** → Repository **implementations** and Retrofit/OkHttp for remote data.
- **data/local** → Room Database, entities, DAOs for local persistence.

```mermaid
flowchart LR
    subgraph app [app]
        UI[Compose UI]
        VM[ViewModel]
    end
    subgraph domain [domain]
        UC[UseCase]
        RepoInterface[Repo interface]
    end
    subgraph data [data]
        RepoImpl[Repo impl]
        API[Retrofit API]
        Room[Room DB]
    end
    UI --> VM
    VM --> UC
    UC --> RepoInterface
    RepoInterface --> RepoImpl
    RepoImpl --> API
    RepoImpl --> Room
```

## Adding a new feature

1. **Domain**
   - Add repository interface in `domain/src/.../repository/featurename/`.
   - Add UseCase in `domain/src/.../usecase/featurename/` (implement `BaseUseCase<Params, Result>`).
2. **Data**
   - Add Retrofit API method in `data/remote/.../service/` (or new service).
   - Add repository implementation in `data/remote/.../repository/featurename/`.
   - Bind interface to impl in `data/remote/.../di/RepositoryModule.kt`.
3. **App**
   - Add `*State` and optional `*Event` in `app/.../ui/featurename/`.
   - Add ViewModel that injects the UseCase and exposes `StateFlow` (+ optional `Channel` for one-off events).
   - Add Composable screen and collect state with `collectAsState()`.
   - Register route in `NavRoute` and add `composable(...)` in `NavGraph.kt`.
4. **Tests**
   - **Unit test** for the UseCase in `domain/src/test/.../usecase/featurename/` (MockK, Turbine, `runTest`).
   - **UI test** for the screen in `app/src/androidTest/.../ui/featurename/` (extend `BaseComposeTest` or use `createAndroidComposeRule` + `@HiltAndroidTest`).

## Testing

- **Unit tests** (JUnit 4, MockK, Turbine, coroutines-test): in `domain/src/test/` and `app/src/test/`.
- **Compose UI tests**: in `app/src/androidTest/`; use `BaseComposeTest` or `createAndroidComposeRule<MainActivity>()` with `@HiltAndroidTest`.
- **JaCoCo**: not enabled in this template by default; you can add it to the `domain` module (see your main project’s `domain/build.gradle.kts` for an example).

## Documentation

- **[PROJECT_GUIDE.md](PROJECT_GUIDE.md)** — How to use Hilt, Retrofit, Room, Compose, Flow, tests, CI, and the sample feature.
- **[DESIGN_SYSTEM.md](DESIGN_SYSTEM.md)** — Colors, typography, theming, and components.
- **[ARCHITECTURE.md](ARCHITECTURE.md)** — Layer rules, naming, dependency rule.

## Configuration and signing

See [CONFIG.md](CONFIG.md) for:

- Copying `config/config.properties.example` to `config/config.properties` and adding your keystore.
- Adding build flavors or envs via `environments.gradle.kts` and app `build.gradle.kts`.

## Architecture details

See [ARCHITECTURE.md](ARCHITECTURE.md) for layer rules, naming conventions, and dependency rules.

## License

Use and adapt for your team. No license file included by default; add your own if needed.
