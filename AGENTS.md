# Chance — Agent Guidelines

Single-module Android application (`:app`) written in Kotlin using Jetpack Compose (Material 3 Expressive), Navigation 3, Coroutines/Flow, and SQLDelight.

## Build & Environment Specs

* **Variants:** `fdroid` (default) and `googleplay` (adds Firebase Crashlytics). `app/google-services.json` is gitignored and not committed: without it, `googleplay` variants are disabled for generic tasks and explicit `googleplay` tasks fail fast. Never wire Crashlytics into `fdroid`; F-Droid release builds must remain independent of Google services.
* **SDK Levels:** `minSdk = 32`, `targetSdk = 37`, `compileSdk = 37` with `compileSdkMinor = 2`.
* **Java Versions:** Gradle daemon/CI uses **Java 21**; app source and target compatibility is **Java 17**.
* **Authoritative Config:** Always use `./gradlew` and consult `gradle/libs.versions.toml`, `app/build.gradle.kts`, and `build-logic/` before assuming dependency versions, tasks, or build behavior.
* **Custom build logic:** `build-logic/` is an included build providing:
    * `chance.git-hash` — injects an 8-character `BuildConfig.GIT_HASH` (from `GIT_HASH` env var if set, otherwise the current git revision).
    * `chance.jacoco` — configures JaCoCo coverage. Unit tests run against offline-instrumented classes because Robolectric's sandbox classloader bypasses the JaCoCo agent; keep instrumenter and runtime on the catalog `jacoco` version.
* **Quality config:** `.editorconfig` sets max line length to 160 and disables ktlint standard function-naming (Compose composables are PascalCase). Detekt and Android lint configs/baselines live under `config/`.

---

## Repository Layout

Keep application source changes within `app/src/main/java`, `app/src/main/sqldelight`, and their corresponding test source sets. Build configuration changes belong in `app/build.gradle.kts`, `build-logic/`, `gradle/`, `config/`, or `fastlane/` as appropriate. **Never edit generated or build outputs** (`app/build/`, `build/`, `build-logic/build/`, or SQLDelight-generated Kotlin).

```text
app/src/
├── main/
│   ├── java/com/github/jameshnsears/chance/
│   │   ├── domain/          # config, errors, models, repository contracts, Validator, use cases, Result helpers, import/export snapshot
│   │   ├── data/            # SQLDelight & preview repositories (sql/datasource, sql/mapper, preview/datasource), import/export, RepositoryFactory, repository state import, DB pragmas
│   │   ├── ui/              # Compose screens (collection/play/set), common wrappers, initialize flow, Navigation 3 setup, shortcuts, theme
│   │   ├── logging/         # Timber release/debug trees
│   │   ├── ChanceApplication.kt
│   │   ├── ChanceApplicationContainer.kt
│   │   └── MainActivity.kt
│   ├── sqldelight/          # SQLDelight .sq schemas (package com.github.jameshnsears.chance.data.repository.sql.local)
│   ├── assets/              # Initial seed (sql-repository-state.json) and adi-registration.properties
│   └── res/                 # Drawables, strings, themes, backup rules, shortcut resources
├── debug/java/              # Debug-only SAF documents-provider test hooks
├── test/java/               # JVM & Robolectric/Compose UI unit tests, shared test rules/helpers
├── test/resources/          # Import fixtures (import-fixtures/) and locally generated test DBs
└── androidTest/java/        # Instrumentation & Compose journey tests (requires device/emulator)

build-logic/                 # Included Gradle build with custom convention plugins
config/detekt/, config/lint/ # Detekt and Android lint configuration/baselines
fastlane/metadata/android/en-US/changelogs/ # Store release notes keyed by versionCode
doc/, bin/                   # Design assets/docs and local release/coverage helper scripts
```

---

## Commands

Run from the repository root. Always pass `-q` (or `--quiet`) to suppress verbose Gradle output and preserve context tokens.

### Build & Test (`fdroid` default flavor)

| Action | Command |
| :--- | :--- |
| **Debug APK** | `./gradlew assembleFdroidDebug -q` |
| **Release APK** | `./gradlew assembleFdroidRelease -q` |
| **All JVM Unit Tests** | `./gradlew :app:testFdroidDebugUnitTest -q` |
| **Single JVM Test** | `./gradlew :app:testFdroidDebugUnitTest --tests "fully.qualified.TestClass" -q` |
| **Instrumentation Tests** | `./gradlew :app:compileFdroidDebugAndroidTestKotlin :app:connectedFdroidDebugAndroidTest -q` |

> **Google Play Flavor:** Replace `Fdroid` with `Googleplay` (e.g., `./gradlew assembleGoogleplayDebug -q`, `./gradlew :app:testGoogleplayDebugUnitTest -q`). Requires `app/google-services.json`.

### Quality, Linting & Coverage

| Action | Command |
| :--- | :--- |
| **Format / Check Style** | `./gradlew ktlintFormat -q` / `./gradlew ktlintCheck -q` |
| **Static Analysis** | `./gradlew detekt -q` |
| **Android Lint** | `./gradlew :app:lintFdroidDebug -q` |
| **JVM Coverage Report** | `./gradlew :app:jacocoFdroidDebugUnitTestReport -q` |
| **Android Coverage Report** | `./gradlew :app:jacocoFdroidDebugAndroidTestReport -q` |

* **Unit test environment:** `app/src/test` mixes plain JVM tests with Robolectric/Compose UI tests; main assets are exposed as test resources so `sql-repository-state.json` loads in unit tests.
* **Coverage:** Use the Gradle report tasks rather than invoking JaCoCo directly. Reports are written to `app/build/reports/jacoco/unitTest.xml` and `androidTest.xml` (plus HTML alongside).

### Release Metadata

* `versionCode` and `versionName` live in `app/build.gradle.kts`. Add/update release notes in `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
* Tags matching `*.*.*-fdroid` or `*.*.*-rc` trigger `.github/workflows/release.yml`, which builds/signs the F-Droid release and generates release notes from the latest changelog via `bin/release-note.sh`.

---

## Engineering & Workflow Rules

1. **Inspect First:** Read affected implementations, callers, tests, and `git status`/worktree before editing. Preserve unrelated user changes.
2. **Scope & Ambiguity:** Ask when ambiguity could alter behavior or scope; otherwise proceed with a stated, reasonable assumption. Make the smallest coherent fix—avoid speculative abstractions, unrelated refactors, unsafe casts, broad `catch` blocks, and silent fallbacks.
3. **Test Discipline:**
    * Run the closest focused test *before* modifying navigation, repository, import/export, or persistence logic.
    * Add focused regression tests covering introduced/fixed behavior and meaningful edge cases.
    * Repository changes must keep parity/cascade/ordering tests aligned (`*ParityTest`, `PreviewCascadeTest`, `SqlDelightCascadeTest`, `RepositoryOrderingTest`).
    * Import/export changes should use fixtures under `app/src/test/resources/import-fixtures` and preserve integration/constraint coverage.
    * Broaden test runs only when warranted by the blast radius. Use injected dispatchers/randomness so tests stay deterministic.
4. **Static Analysis:** Keep changes clean under `ktlintCheck`, `detekt`, and Android lint. Do not widen baselines or suppress rules to hide new issues.
5. **Context Efficiency (< 150K tokens):** Suppress Gradle logs (`-q`), avoid duplicate file reads, use targeted line-bounded reads/searches, and summarize outputs rather than dumping large logs.
6. **Security:** Never commit secrets or credentials. `local.properties`, `app/google-services.json`, `app/keystore.jks`, and `bin/envvars.sh` are local/gitignored—keep them that way.

---

## Architecture & Project Patterns

### UI Design — Material 3 Expressive
* **Theme is the source of truth:** `ChanceTheme` in `ui/theme/` owns color, typography, shapes, and motion. Screens must consume tokens from `MaterialTheme.colorScheme`, `MaterialTheme.typography`, `MaterialTheme.shapes`, and the theme motion scheme; do not hardcode colors, type styles, corner radii, durations, or easings.
* **Expressive setup:** Use the Material 3 Expressive APIs available in the resolved Compose BOM (for example `MaterialExpressiveTheme` and `MotionScheme.expressive()`); consult `gradle/libs.versions.toml` rather than assuming API availability. Keep light/dark schemes and existing dynamic-color support working. Change tokens in `Theme.kt`/`Color.kt`/`Type.kt` together, never with a screen-local theme.
* **Motion:** Prefer expressive spring-based spatial and effects motion for state changes, container expansion, shape morphing, and transitions. Animate meaningful state changes, keep interactions responsive, avoid decorative looping motion, and respect the system animator duration/reduced-motion settings.
* **Shape, color, and hierarchy:** Favor bold rounded shapes and clear size/weight hierarchy using theme shape and type tokens. Communicate emphasis, state, and depth through color roles, typography, and shape rather than dense outlines, arbitrary corner radii, or custom shadows.
* **Components:** Prefer official `androidx.compose.material3` composables from the resolved dependency version (including available expressive components such as button groups, split buttons, loading indicators, toolbars, FABs, and bottom sheets) over bespoke reimplementations. Shared wrappers belong in `ui/common/` and must preserve theming, semantics, and touch targets. Do not add legacy Material 2 or XML View UI.
* **Accessibility and adaptation:** Expressive UI must remain usable: maintain minimum 48dp touch targets, theme-role contrast, content descriptions/semantics roles, large-font/display-size scaling, RTL, and edge-to-edge/insets behavior. State must never be conveyed by motion or shape alone.
* **Verification:** Check UI changes in light and dark themes (and dynamic color when enabled), including large text where relevant. Add or update Compose previews/tests for changed behavior (prefer `PreviewLightDark`), and run `ktlintCheck`, `detekt`, focused tests, and Android lint for UI work.

### UI & State Management
* Keep UI state and business logic inside ViewModels. Expose immutable `StateFlow` instances (often `AsyncState<T>` via `ViewModelActionHelper.stateIn`) and collect them in Compose using `collectAsStateWithLifecycle()`.
* One-off effects/errors use buffered `Flow`/`Channel` events from ViewModels; saving actions go through `ViewModelActionHelper.isSaving`/`launchWithSaving` to prevent duplicate submissions.
* Provide ViewModels via `ViewModelProvider.Factory`/`viewModelFactory`. Inject coroutine dispatchers and randomness (`SecureRandom`) so behavior is testable.
* Keep screen content composables stateless and previewable; route navigation and side effects through the ViewModel/`Navigator`. Present errors using `ChanceError`/`ValidationError` localization helpers in `ui/common/error/`.

### Navigation (Navigation 3)
* Managed via `Navigator` and `NavigationState`.
* `SetRoute`, `CollectionRoute`, and `PlayRoute` maintain separate top-level routes and back stacks; `ErrorRoute` is pushed for error presentation. Follow existing entry, restoration, and persistence conventions.
* Routes implement `NavKey` via `ChanceNavKey` and are `@Serializable` in `NavigationRoutes.kt`.
* Navigation snapshots/restoration live in `ui/navigation` and persist through `NavigationStateStore` (DataStore) with versioned `NavigationStateSnapshotCodec` (including legacy decoding). When modifying route shapes, update `NavigationRoutes.kt`, `NavigationStateEntries`, snapshot encoding, and related tests together. Back handling uses `NavigationBackHandler` from `androidx.navigationevent`.

### Data Layer & Repositories
* **Error Handling:** Repository APIs return Kotlin `Result<T>` (and `Flow<Result<T>>` for observable reads). Propagate failures using `domain/Result.kt` helpers (`suspendCancellableResult`, `runResult`, `runResultWithValidation`, `validateAndRunResult`, `asRepositoryResult`, `flatMap`) while preserving coroutine cancellation and Timber logging. Map failures through `toChanceError()`; repository exceptions should surface as failed `Result`, not be thrown across boundaries.
* **Dual Implementations:** Every domain repository contract has both a SQLDelight implementation and an in-memory/preview implementation, bundled by `ChanceRepository` via `RepositoryFactory.buildSqlDelight`/`buildPreview`.
    * SQL implementations live in `data/repository/sql/datasource` with mappers in `sql/mapper`; preview implementations live in `data/repository/preview/datasource` backed by `PreviewRepositoryState` and `PreviewRepositoryStatePersistence`.
    * Keep SQL and preview implementations strictly aligned in behavior, validation, ordering, state updates, and cascade effects.
    * Use preview repositories in tests/previews where persistence is not under test.
    * Always use injected coroutine dispatchers for repository reads and writes; SQLDelight repositories serialize database work on a single-lane database dispatcher.
* **SQLDelight:** Configured in `app/build.gradle.kts` under package `com.github.jameshnsears.chance.data.repository.sql.local`. Modify `.sq` and migration files directly rather than generated code. Column adapters live in `data/repository/sql/DatabaseAdapters.kt`, connection pragmas (foreign keys, WAL, busy timeout, synchronous) in `DatabasePragmas.kt`, and query-to-`Result`/`Flow` helpers in `SqlDelightResult.kt`.
* **Use Cases:** Pure domain logic belongs in `domain/usecase` (for example `GeneratePlayUseCase`) with injected `SecureRandom`; ViewModels orchestrate repositories/use cases and own UI state.

### Startup & Import/Export
* **Initialization:** `ChanceApplicationContainer.initializeRepository` builds the repository off the main thread and imports the seed via `RepositoryStateImporter.importIfEmpty` until `RepositoryStateStore.hasInitialImportDone()` returns `true`. `InitializeViewModel` exposes `Loading`/`Success`/`Error`, enforces `AppConfig.REPOSITORY_INITIALIZATION_TIMEOUT_MS`, and supports recovery from a damaged database (`recreateRepositoryWithDefaults()` deletes and rebuilds from bundled defaults). `MainActivity` keeps the splash screen visible until initialization resolves.
* **Serialization:** Import/export uses versioned `RepositoryStateSnapshot` (`domain/importexport/`), the shared JSON config in `data/importexport/JsonConfig.kt`, and `ImportExportService`/`SqlRepositoryStateStore`/`RepositoryStateStore`. Import rejects snapshots newer than `CURRENT_VERSION` and both import/export enforce `AppConfig.MAX_SIZE`.
* **Schema Evolution:** Preserve backwards compatibility for persisted shapes; bump `CURRENT_VERSION` whenever a persisted shape change requires a new version.
* **Validation:** `RepositoryStateSnapshot` enforces configured item-count limits from `AppConfig` (throwing `SnapshotLimitExceededException`, mapped to `ChanceError.importLimit`). Domain validation lives in `domain/Validator.kt` and surfaces existing `ValidationError`/`ChanceError.validation` errors rather than inventing UI-only error types.

### Testing
* **Unit tests:** Plain JVM and Robolectric/Compose UI tests under `app/src/test/java`; shared rules in `testing/` (`MainDispatcherRule`, `TimberRule`), SQL tests use `TestDatabase` and the in-memory `sqlite-driver`.
* **Guardrails:** Maintain repository parity/cascade/ordering coverage, import/export integration and fixture tests, and navigation snapshot codec/restoration tests when touching those areas.
* **Instrumentation tests:** Compose journeys and Android UI tests live under `app/src/androidTest/java`; debug-only SAF picker providers live in `app/src/debug/java`.
