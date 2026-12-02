# Configuration

> **Note:** The blueprint here is the original base template's. Sections marked **Changed** record
> where Cricket Companion now differs. Where anything differs from
> [ENGINEERING_GUIDELINES.md](ENGINEERING_GUIDELINES.md), the guidelines win.

## Language — **Changed**

The template's JSON translations (`assets/translations/`, `TranslationManager`,
`rememberTranslationManager()`) were removed. This app is English only, as the guidelines (§5)
require, so all text lives in `app/src/main/res/values/strings.xml` and is read with
`stringResource` / `pluralStringResource`.

Because Android still formats text with the *phone's* language, the app sets English text rules
itself in `core/ui/EnglishText.kt`, applied once in `MainActivity.attachBaseContext`. Without it a
Hindi phone wrote "0 runs" as "0 run" and a Marathi phone printed "४.२" beside the app's own
digits. It keeps the phone's region (so dates read the local way) and its reading direction (so
screens still mirror for right-to-left languages).

Two consequences to keep in mind:

- The app bundle must not split by language (`bundle { language { enableSplit = false } }` in
  `app/build.gradle.kts`), or the one language the app needs could be missing at runtime.
- To add a language later, undo the `withEnglishText()` call and add `values-xx/strings.xml`.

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
4. **Do not commit** `config/config.properties` or `config/*.keystore` to version control. They are
   already in `.gitignore`.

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

**Changed — not wired up yet.** `app/build.gradle.kts` has no release signing config. The release
build type is shrunk and minified but unsigned, so a signing config and keystore are still needed
before uploading to Google Play. The separate `benchmark` build type inherits from release and is
signed with the debug key on purpose, so performance can be measured on any device
(`scripts/perf/`); never ship it.

## Build flavors and environments — **Changed**

The template's root `environments.gradle.kts` and its `stg` / `prod` maps were removed with the
networking layer: this app talks to nothing, so it has no environments to switch between.

The blueprint still applies if that changes: add `productFlavors { ... }` under a dimension such
as `env` in `app/build.gradle.kts`, give each flavor its own `buildConfigField`, and let the data
module read the same dimension. `buildConfig = true` is already enabled.

## API base URL — **Changed**

There is no `data/remote` module and no `BuildConfig.BASE_URL`: every match is scored and stored
on the phone, and nothing is sent anywhere. Storage lives in `data/local` (Room for finished
matches, DataStore for the match in progress).
