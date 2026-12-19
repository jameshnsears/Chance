# Chance — Agent Guidelines

Single-module Android application (`:app`) written in Kotlin using Jetpack Compose (Material 3 Expressive), Navigation 3, Coroutines/Flow, and SQLDelight.

## Build & Environment Specs

* **Variants:** `fdroid` (default) and `googleplay` (includes Firebase Crashlytics; Google Services plugin tolerates missing config for F-Droid builds). Crashlytics mapping-file upload is disabled for `fdroid` because no `google-services.json` is committed; keep it that way so F-Droid release builds stay independent of Crashlytics.
* **SDK Levels:** `minSdk = 32`, `targetSdk = 37`, `compileSdk = 37`.
* **Java Versions:** Gradle daemon requires **Java 21**; app source and target compatibility is **Java 17**.
* **Authoritative Config:** Always use `./gradlew` and consult `gradle/libs.versions.toml` and `app/build.gradle.kts` before assuming dependency versions or task names.

---

## Repository Layout

Keep source changes within `app/src/main/java`, `app/src/main/sqldelight`, and their corresponding test source sets. **Never edit generated or build outputs** (`app/build/`, `build/`, or SQLDelight-generated Kotlin).

```text
app/src/
├── main/
│   ├── java/com/github/jameshnsears/chance/
│   │   ├── domain/          # Models, repository contracts, validation, Result helpers, import/export types
│   │   ├── data/            # SQLDelight & preview repository implementations, import/export, assembly
│   │   ├── ui/              # Compose screens, ViewModels, theme, and Navigation 3 setup
│   │   ├── logging/         # Timber release/debug trees
│   │   ├── ChanceApplication.kt
│   │   └── ChanceApplicationContainer.kt
│   ├── sqldelight/          # SQLDelight .sq schemas and migrations
│   └── assets/              # Initial state seed (sql-repository-state.json)
├── debug/java/              # Debug-only Android sources
├── test/java/               # JVM & Robolectric unit tests (main assets are exposed here)
└── androidTest/java/        # Instrumentation tests (requires connected device/emulator)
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

> **Google Play Flavor:** Replace `Fdroid` with `Googleplay` (e.g., `./gradlew assembleGoogleplayDebug -q`, `./gradlew :app:testGoogleplayDebugUnitTest -q`).

### Quality, Linting & Coverage

| Action | Command |
| :--- | :--- |
| **Format / Check Style** | `./gradlew ktlintFormat -q` / `./gradlew ktlintCheck -q` |
| **Static Analysis** | `./gradlew detekt -q` |
| **Android Lint** | `./gradlew :app:lintFdroidDebug -q` |
| **JVM Coverage Report** | `./gradlew :app:jacocoFdroidDebugUnitTestReport -q` |
| **Android Coverage Report** | `./gradlew :app:jacocoFdroidDebugAndroidTestReport -q` |

---

## Engineering & Workflow Rules

1. **Inspect First:** Read affected implementations, callers, tests, and `git status`/worktree before editing. Preserve unrelated user changes.
2. **Scope & Ambiguity:** Ask when ambiguity could alter behavior or scope; otherwise proceed with a stated, reasonable assumption. Make the smallest coherent fix—avoid speculative abstractions, unrelated refactors, unsafe casts, broad `catch` blocks, and silent fallbacks.
3. **Test Discipline:**
    * Run the closest focused test *before* modifying navigation, repository, import/export, or persistence logic.
    * Add focused regression tests covering introduced/fixed behavior and meaningful edge cases.
    * Broaden test runs only when warranted by the blast radius.
4. **Context Efficiency (< 150K tokens):** Suppress Gradle logs (`-q`), avoid duplicate file reads, use targeted line-bounded reads/searches, and summarize outputs rather than dumping large logs.
5. **Security:** Never commit secrets or credentials.

---

## Architecture & Project Patterns

### UI Design — Material 3 Expressive
* **Theme is the source of truth:** `ChanceTheme` in `ui/theme/` owns color, typography, shapes, and motion. Screens must consume tokens from `MaterialTheme.colorScheme`, `MaterialTheme.typography`, `MaterialTheme.shapes`, and the theme motion scheme; do not hardcode colors, type styles, corner radii, durations, or easings.
* **Expressive setup:** Use the Material 3 Expressive APIs available in the resolved Compose BOM (for example `MaterialExpressiveTheme` and `MotionScheme.expressive()`); consult `gradle/libs.versions.toml` rather than assuming API availability. Keep light/dark schemes and existing dynamic-color support working. Change tokens in `Theme.kt`/`Color.kt`/`Type.kt` together, never with a screen-local theme.
* **Motion:** Prefer expressive spring-based spatial and effects motion for state changes, container expansion, shape morphing, and transitions. Animate meaningful state changes, keep interactions responsive, avoid decorative looping motion, and respect the system animator duration/reduced-motion settings.
* **Shape, color, and hierarchy:** Favor bold rounded shapes and clear size/weight hierarchy using theme shape and type tokens. Communicate emphasis, state, and depth through color roles, typography, and shape rather than dense outlines, arbitrary corner radii, or custom shadows.
* **Components:** Prefer official `androidx.compose.material3` composables from the resolved dependency version (including available expressive components such as button groups, split buttons, loading indicators, toolbars, FABs, and bottom sheets) over bespoke reimplementations. Shared wrappers belong in `ui/common/` and must preserve theming, semantics, and touch targets. Do not add legacy Material 2 or XML View UI.
* **Accessibility and adaptation:** Expressive UI must remain usable: maintain minimum 48dp touch targets, theme-role contrast, content descriptions/semantics roles, large-font/display-size scaling, RTL, and edge-to-edge/insets behavior. State must never be conveyed by motion or shape alone.
* **Verification:** Check UI changes in light and dark themes (and dynamic color when enabled), including large text where relevant. Add or update Compose previews/tests for changed behavior, and run `ktlintCheck`, `detekt`, focused tests, and Android lint for UI work.

### UI & State Management
* Keep UI state and business logic inside ViewModels. Expose immutable `StateFlow` instances and collect them in Compose using `collectAsStateWithLifecycle()`.

### Navigation (Navigation 3)
* Managed via `Navigator` and `NavigationState`.
* `SetRoute`, `CollectionRoute`, and `PlayRoute` maintain separate top-level routes and back stacks; follow existing entry, restoration, and persistence conventions.
* Routes implement `NavKey` via `ChanceNavKey` and are `@Serializable`.
* Navigation snapshots/restoration live in `ui/navigation`. When modifying route shapes, update `NavigationStateEntries`, snapshot encoding, and related tests together.

### Data Layer & Repositories
* **Error Handling:** Repository APIs return Kotlin `Result<T>`. Propagate failures using `domain/Result.kt` helpers (`suspendCancellableResult`, `runResult`) while preserving coroutine cancellation and Timber logging.
* **Dual Implementations:** Every domain repository contract has both a SQLDelight implementation and an in-memory/preview implementation.
    * Keep SQL and preview implementations strictly aligned in behavior, validation, ordering, state updates, and cascade effects.
    * Use preview repositories in tests/previews where persistence is not under test.
    * Always use injected coroutine dispatchers for repository reads and writes.
* **SQLDelight:** Configured in `app/build.gradle.kts` under package `com.github.jameshnsears.chance.data.repository.sql.local`. Modify `.sq` and migration files directly rather than generated code.

### Startup & Import/Export
* **Initial Seed:** App startup imports `app/src/main/assets/sql-repository-state.json` until `hasInitialImportDone()` returns `true`.
* **Serialization:** Import/export uses versioned `RepositoryStateSnapshot` and the shared JSON config in `data/importexport/JsonConfig.kt`.
* **Schema Evolution:** Preserve backwards compatibility for persisted shapes; bump `CURRENT_VERSION` whenever a persisted shape change requires a new version.
* **Validation:** `RepositoryStateSnapshot` enforces configured item-count limits. Import validation must honor those limits and surface existing domain validation errors rather than inventing UI-only error types.
