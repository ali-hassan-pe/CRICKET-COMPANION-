# Configuration

> **Note:** This file describes the original base template. Where it differs from [ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md), the guidelines win.

## Translations (JSON from assets)

- Add JSON files under `app/src/main/assets/translations/` (e.g. `en.json`, `nl.json`) with key-value strings.
- Language preference is stored in DataStore; default is system locale then `"en"`.
- In Composables: `val t = rememberTranslationManager()` then `t.string("key")` or `t.string("key", "default")`.
- To change language: inject `TranslationManager` and call `setLanguage("en")` from a ViewModel (use `viewModelScope.launch`).

## Signing (release builds)

1. Copy the example config:
   ```bash
   cp config/config.properties.example config/config.properties
   ```
2. Create a keystore (if you don’t have one):
   ```bash
   keytool -genkey -v -keystore config/release.keystore -alias your_alias -keyalg RSA -keysize 2048 -validity 10000
   ```
3. Edit `config/config.properties` and set:
   - `signing.release.keyPath` – path to the keystore (e.g. `../config/release.keystore` relative to project root)
   - `signing.release.storePassword`
   - `signing.release.keyAlias`
   - `signing.release.keyPassword`
4. **Do not commit** `config/config.properties` or `config/*.keystore` to version control. Add them to `.gitignore`.

To enable release signing in the app module, add to `app/build.gradle.kts`:

```kotlin
val props = java.util.Properties()
file("${rootDir.path}/config/config.properties").takeIf { it.exists() }?.let { props.load(it.inputStream()) }

android {
    signingConfigs {
        create("release") {
            storeFile = file(props["signing.release.keyPath"] as String? ?: "")
            storePassword = props["signing.release.storePassword"] as String? ?: ""
            keyAlias = props["signing.release.keyAlias"] as String? ?: ""
            keyPassword = props["signing.release.keyPassword"] as String? ?: ""
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            // ...
        }
    }
}
```

(Only apply signing when the config file and keystore exist.)

## Build flavors and environments

- **Environments** (e.g. API base URLs, keys) are defined in `environments.gradle.kts` at the root. The template includes placeholder `stg` and `prod` maps.
- **Product flavors** can be added in `app/build.gradle.kts` under `productFlavors { ... }`. The `data/remote` module can use the same flavor dimension (e.g. `env`) and read from `rootProject.extra["environments"]` to set `buildConfigField("String", "BASE_URL", ...)`.
- To add a new environment, add a new key in `environments.gradle.kts` and reference it in the app and data modules as needed.

## API base URL

The template’s `data/remote` module uses `BuildConfig.BASE_URL` (set in `data/remote/build.gradle.kts` defaultConfig). For flavor-specific URLs, add a `productFlavors` block in `data/remote/build.gradle.kts` similar to your main project and set `buildConfigField("String", "BASE_URL", ...)` per flavor.
