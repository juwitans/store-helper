# Toko Saya — Store Helper (Android)

A simple, fully-offline store-management app for a small-shop owner. UI language is
**Bahasa Indonesia**; prices are whole **Rupiah** integers.

This repository currently contains **Milestone M1**: the complete Gradle project
scaffold plus the **Room data layer** (`Product` entity, `ProductDao`, `AppDatabase`,
`ProductRepository`). UI screens arrive in M2 — `MainActivity` is a placeholder shell.

## Tech stack (per `../specs/tech.md`)

| Layer | Choice |
|---|---|
| Language | Kotlin 2.x (K2 compiler) |
| UI | Jetpack Compose + Material 3 (BOM-managed) |
| Architecture | MVVM, single Activity, manual wiring (no DI framework) |
| Local DB | Room (SQLite) with KSP codegen |
| Async/state | Kotlin Coroutines + Flow/StateFlow |
| Navigation | Navigation Compose (wired in M2) |
| Barcode scan | CameraX + ML Kit Barcode Scanning (bundled, on-device) |
| minSdk / targetSdk | 26 / 34 |

All dependencies for every milestone (Compose, Room, Navigation, CameraX, ML Kit) are
already declared in `gradle/libs.versions.toml` and `app/build.gradle.kts`, so later
milestones never need to touch build files.

## Requirements

- **Android Studio** (Hedgehog 2023.1.1 or newer — includes the JDK)
- **Android SDK Platform 34** (install via Android Studio → SDK Manager)

There is no command-line build environment requirement — everything runs from
Android Studio.

## Opening & building the project

1. **Clone/copy** this folder (`app/`) to your machine.
2. Open **Android Studio** → **File → Open…** → select this `app/` directory.
3. Android Studio will notice there is no Gradle wrapper yet and offer to use a
   local Gradle distribution — accept, or run **File → Sync Project with Gradle
   Files**. On first sync Android Studio generates the **Gradle wrapper**
   (`gradlew`, `gradlew.bat`, `gradle/wrapper/…`) automatically. Commit those
   wrapper files afterwards so the project becomes self-contained.
4. If prompted, let Android Studio install **Android SDK Platform 34**.
5. **Build → Make Project** (or ▶ Run on an emulator/device with Android 8.0+).

> Note: do not hand-create `gradle-wrapper.properties` with a mismatched
> distribution URL — letting Android Studio generate the wrapper during the first
> sync avoids version drift between the IDE and the CLI.

## Project layout

```
app/
├── settings.gradle.kts          # root project: name, module include
├── build.gradle.kts             # root: plugin aliases (apply false)
├── gradle.properties            # JVM args, AndroidX, caching
├── gradle/libs.versions.toml    # version catalog — ALL dependency versions
├── README.md
└── app/                         # the :app module
    ├── build.gradle.kts         # module: SDK levels, compose, deps, KSP
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml  # CAMERA permission, ML Kit bundled-model meta-data
        ├── java/com/storehelper/
        │   ├── StoreHelperApp.kt    # Application: manual singletons (DB + repo)
        │   ├── MainActivity.kt      # placeholder shell (real NavHost in M2)
        │   └── data/
        │       ├── Product.kt           # @Entity (unique index on barcode)
        │       ├── ProductDao.kt        # observeAll/search/findByBarcode/getById/count/…
        │       ├── AppDatabase.kt       # Room database singleton
        │       └── ProductRepository.kt # thin pass-through + input normalization
        └── res/
            ├── values/strings.xml   # all UI strings (Bahasa Indonesia)
            ├── values/themes.xml
            └── mipmap-anydpi-v26/ic_launcher.xml
```

## Data layer notes

- **Barcode uniqueness**: `barcode` has a **unique index** (decision D1). SQLite
  allows multiple `NULL`s in a unique column, so barcode-less products are fine.
  `ProductRepository` normalizes empty/blank barcode → `null` before saving, and
  duplicate-barcode saves surface as `SQLiteConstraintException` — catch it in the
  ViewModel and show a friendly message.
- **Money**: `price` is a `Long` of whole Rupiah. Format for display with
  `NumberFormat` + `Locale("id", "ID")` → "Rp 5.000".
- **Categories**: free-text only; the dropdown (M2) is fed by
  `SELECT DISTINCT category …` via `ProductDao.observeCategories()` (decision D2).
- Room's generated schema is exported to `app/schemas/` (configured via KSP arg).

## Milestones

- **M1 (this commit)**: project scaffold + Room data layer. ✅
- **M2**: Compose screens 1–6 + Navigation (build files need no changes).
- **M3**: CameraX + ML Kit scanner wiring (deps already declared).
- **v1 extra**: one-tap CSV backup/export via share sheet (decision D4).
