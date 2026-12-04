# Chance

Single-module Android app (`:app`), written in Kotlin with Jetpack Compose/Material 3,
Navigation 3, coroutines/Flow, and SQLDelight. Distribution variants are `fdroid` (default)
and `googleplay` (Firebase Crashlytics); the Google Services plugin tolerates missing config
for F-Droid builds. The configured SDK levels are 32 minimum, 37 target, and 37 compile.
The Gradle daemon requires Java 21; app source and target compatibility is Java 17.

Use the Gradle wrapper and treat build scripts and source as authoritative. Check
`gradle/libs.versions.toml` and `app/build.gradle.kts` before relying on versions or tasks.

## Layout

- `app/src/main/java/com/github/jameshnsears/chance/domain/`: models, repository contracts,
  validation, and import/export types.
- `app/src/main/java/com/github/jameshnsears/chance/data/`: SQLDelight and preview repository
  implementations, import/export, and repository assembly.
- `app/src/main/java/com/github/jameshnsears/chance/ui/`: Compose screens, ViewModels, theme,
  and navigation.
- `app/src/main/java/com/github/jameshnsears/chance/logging/`: Timber release/debug trees.
- `app/src/main/java/com/github/jameshnsears/chance/ChanceApplication.kt` and
  `ChanceApplicationContainer.kt`: app startup and repository/container assembly.
- `app/src/main/sqldelight/`: SQLDelight schemas and migrations.
- `app/src/test/java/`: JVM unit tests, including Robolectric tests. Main assets are exposed
  to this source set.
- `app/src/androidTest/java/`: instrumentation tests; requires a device or emulator.
- `app/src/debug/java/`: debug-only Android sources.

Keep source changes under `app/src/main/java`,
`app/src/main/sqldelight`, and the matching test source sets. Do not edit files under
`app/build`, `build`, or SQLDelight-generated output.

## Commands

Run these from the repository root:

- F-Droid debug build: `./gradlew assembleFdroidDebug`
- F-Droid release build: `./gradlew assembleFdroidRelease`
- JVM tests: `./gradlew :app:testFdroidDebugUnitTest`
- One JVM test: `./gradlew :app:testFdroidDebugUnitTest --tests "fully.qualified.TestClass"`
- Instrumentation tests: `./gradlew :app:compileFdroidDebugAndroidTestKotlin :app:connectedFdroidDebugAndroidTest`
- Android lint: `./gradlew :app:lintFdroidDebug`
- Formatting/check: `./gradlew ktlintFormat` / `./gradlew ktlintCheck`
- Static analysis: `./gradlew detekt`
- F-Droid JVM coverage report: `./gradlew :app:jacocoFdroidDebugUnitTestReport`
- F-Droid Android coverage report:
  `./gradlew :app:jacocoFdroidDebugAndroidTestReport`
- Google Play debug build/tests use the `googleplay` flavor, for example
  `./gradlew assembleGoogleplayDebug` or `./gradlew :app:testGoogleplayDebugUnitTest`.

Prefer the smallest relevant test or check, then broaden only when warranted.
Before changing navigation, repository, import/export, or persistence behavior, run the
closest focused test first and add a regression test for the changed behavior.

## Engineering rules

- Inspect the affected implementation, callers, tests, and worktree before editing. Preserve unrelated user changes.
- Ask when ambiguity could change behavior or scope; otherwise proceed with a stated,
  reasonable assumption.
- Make the smallest coherent fix. Preserve existing contracts and behavior; avoid
  speculative abstractions, unrelated refactors, unsafe casts, broad catches, and silent
  fallbacks.
- Add focused tests for introduced or corrected behavior and meaningful edge cases.
- Do not commit secrets or edit generated/build output. Change source or configuration.
- Use the existing Gradle task names and flavor/build-type casing. The primary flavor is
  `fdroid`; variant names combine the flavor and build type, such as
  `assembleFdroidRelease` and `testGoogleplayDebugUnitTest`.

## Project patterns

- Put UI state and behavior in ViewModels. Expose `StateFlow` and collect with
  `collectAsStateWithLifecycle()`.
- Navigation uses `Navigator` and `NavigationState`. Sets, Collections, and Plays are
  separate top-level routes/back stacks (`SetRoute`, `CollectionRoute`, and `PlayRoute`);
  follow nearby entry, restoration, and persistence patterns.
- Navigation routes implement `NavKey` through `ChanceNavKey` and are `Serializable`.
Navigation state snapshots and restoration belong in `ui/navigation`; update
`NavigationStateEntries`, snapshot encoding, and relevant tests together when route shapes
change.
- Repository APIs use Kotlin `Result<T>`. Propagate failures with the existing helpers in
  `domain/Result.kt`; preserve cancellation and logging behavior.
- Domain repository interfaces have SQLDelight implementations and a preview/in-memory
  implementation. Use preview repositories when persistence is not under test.
- Repository reads/writes should use the existing injected coroutine dispatchers and the
  shared `suspendCancellableResult`, `runResult`, and validation helpers. Keep SQL and
  preview implementations behaviorally aligned, including validation and cascade effects.
- Edit `.sq` and migration sources, not SQLDelight-generated output. Keep SQL and preview
  behavior consistent for writes, ordering, state updates, and cascades.
- SQLDelight database setup and the generated package are configured in
  `app/build.gradle.kts`; the database package is
  `com.github.jameshnsears.chance.data.repository.sql.local`.
- Startup imports `app/src/main/assets/sql-repository-state.json` until
  `hasInitialImportDone()` is true.
  Unit-test resources include the main assets through the app test source set.
- Import/export uses versioned `RepositoryStateSnapshot` and the shared JSON configuration
  in `data/importexport/JsonConfig.kt`. Preserve compatibility for persisted shape changes;
  update `CURRENT_VERSION` when the persisted shape requires a new version.
- Snapshot models enforce configured item-count limits in
  `RepositoryStateSnapshot`; import validation should preserve those limits and report
  existing domain validation errors rather than inventing UI-only failures.
