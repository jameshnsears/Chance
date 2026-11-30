# Software Engineering Code Review: Chance Android App

## Architecture & Codebase Overview

This document presents a senior software engineering review of the **Chance** Android codebase (`:app`). The review focuses on practical, concrete opportunities to improve correctness, reliability, security, performance, maintainability, accessibility, testability, and developer experience while respecting the project's established conventions, architecture, and technology stack (Kotlin, Jetpack Compose, Navigation 3, SQLDelight, Coroutines/Flow).

---

## Codebase Strengths & Areas to Preserve

Before detailing findings, the following well-designed areas should be preserved:

1. **Idiomatic Architecture & Clean Layering**: Clean separation between domain models (`ChanceSet`, `Play`, `Element`), domain validation (`Validator`), SQLDelight repository implementations, and Jetpack Compose ViewModels.
2. **Robust Test Suite**: 382 passing unit tests covering domain rules, import/export, generator logic, and Robolectric/Compose UI tests.
3. **Data Integrity & Import/Export Safety**: Versioned JSON snapshots (`RepositoryStateSnapshot`, `ImportExportService`) with explicit stream length enforcement (`LimitedInputStream`, `CountingOutputStream`).
4. **Accessible List Reordering**: Custom accessibility actions (`CustomAccessibilityAction(moveUpLabel)` and `moveDownLabel`) in `SetList` and `CollectionList` enabling full TalkBack compatibility for drag-and-drop reordering.

---

## Objective Defects & High-Impact Improvements

### Finding 1: Serialized Single-Thread Database Dispatcher Nullifies SQLite WAL Concurrency

- **Severity**: High
- **Location**: `app/src/main/java/com/github/jameshnsears/chance/data/repository/RepositoryFactory.kt:48-73`
- **Problem**: `RepositoryFactory.buildSqlDelight` configures SQLite in Write-Ahead Logging (WAL) mode (`PRAGMA journal_mode = WAL`), but creates `databaseDispatcher = ioDispatcher.limitedParallelism(1)` and passes it as **both** `readDispatcher` and `writeDispatcher` to all repositories (`SqlDelightSetRepository`, `SqlDelightPlayRepository`, `SqlDelightCollectionRepository`, `SqlDelightSettingsRepository`, `SqlDelightImageRepository`).
- **Impact**: All database reads (reactive StateFlow queries for sets, plays, elements, settings) and database writes are serialized onto a single thread. When multiple UI screens or ViewModels collect database flows concurrently, reads block other reads and writes, negating SQLite's WAL concurrent reader capabilities and introducing unnecessary UI latency.
- **Recommendation**: Pass `ioDispatcher` (or a dedicated multi-threaded read dispatcher) as `readDispatcher` to repositories, keeping `databaseDispatcher` (`ioDispatcher.limitedParallelism(1)`) strictly as `writeDispatcher`. SQLite in WAL mode safely handles concurrent readers alongside a single writer.
- **Confidence**: 9/10

---

### Finding 2: Route-Scoped `SetViewModel` Instantiation Causes Isolated State & Duplicate Subscriptions

- **Severity**: High
- **Location**: `app/src/main/java/com/github/jameshnsears/chance/ui/screens/ChanceScreen.kt:173-189, 207-227` & `app/src/main/java/com/github/jameshnsears/chance/ui/screens/set/SetViewModelProvider.kt:12-29`
- **Problem**: In Navigation 3, `entrySetRoute` and `entryPlayRoute` both invoke `rememberSetViewModel(components)`. Because each Navigation 3 entry maintains its own `ViewModelStoreOwner`, two separate `SetViewModel` instances are instantiated.
- **Impact**: Internal `SetViewModel` state (such as `pendingSettings`, `automaticallyRestoredSetPlaySnapshots`, `selectedSetElements`, and `selectedDiscardedElementUuids`) is isolated per route rather than shared. Additionally, two concurrent sets of coroutine jobs collect repository flows from the database, executing duplicate SQL queries and risking state desynchronization (e.g., settings edits in `PlaySettingsViewModel` or `SetViewModel` clobbering each other).
- **Recommendation**: Scope shared ViewModels to the activity host or a shared parent `ViewModelStoreOwner` (e.g. using `LocalContext.current as ComponentActivity`) so a single `SetViewModel` instance is reused across `SetRoute` and `PlayRoute`.
- **Confidence**: 9/10

---

### Finding 3: Race Condition & Resource Leak in `AndroidPlayScoreSpeaker` TextToSpeech Initialization

- **Severity**: Medium
- **Location**: `app/src/main/java/com/github/jameshnsears/chance/ui/screens/play/PlayScoreSpeaker.kt:24-42, 66-74`
- **Problem**: `AndroidPlayScoreSpeaker` initializes `TextToSpeech` asynchronously in its constructor. If `shutdown()` is called while `TextToSpeech` is still initializing (e.g., when the user quickly navigates away from `PlayRoute`), `shutdown()` returns immediately because `textToSpeech` is null or `isReady` is false. When the TTS `onInit` callback eventually fires on the main thread, `isReady` is set to true or the newly created `TextToSpeech` engine instance is retained without being shut down.
- **Impact**: Leaked `TextToSpeech` engine instances and native audio resources when navigating rapidly between screens; potential `IllegalStateException` or TTS audio playback after the screen has been disposed.
- **Recommendation**: Inside the `TextToSpeech` initialization listener, check if `isReleased` is true. If `isReleased` is true, immediately call `textToSpeech?.shutdown()` and null out the reference.
- **Confidence**: 9/10

---

### Finding 4: Debounced Navigation State Persistence Loses State on Immediate App Exit

- **Severity**: Medium
- **Location**: `app/src/main/java/com/github/jameshnsears/chance/ui/screens/ChanceScreen.kt:62-73`
- **Problem**: Navigation state persistence in `ChanceScreen` uses `.debounce(200.milliseconds)` before saving the navigation snapshot to `DataStore`.
- **Impact**: If a user switches top-level tabs or navigates deeper and immediately exits or backgrounds the app within 200ms, the `LaunchedEffect` coroutine scope is cancelled before `navigationStore.save(snapshot)` is executed. On next launch, the app restores to an outdated route.
- **Recommendation**: Flush navigation state immediately on top-level route switches or lifecycle pause events (`ON_PAUSE`), debouncing only high-frequency sub-route transitions if necessary.
- **Confidence**: 8/10

---

### Finding 5: N+1 Database Query Amplification for Uncached SVG Images in `PlayRow`

- **Severity**: Medium
- **Location**: `app/src/main/java/com/github/jameshnsears/chance/data/repository/sql/datasource/SqlDelightSetRepository.kt:43-69` & `app/src/main/java/com/github/jameshnsears/chance/ui/common/RememberRepositoryImage.kt:20-30`
- **Problem**: `SqlDelightSetRepository.getSetsWithImages()` populates `ChanceSetWithImages` with dummy `Image(uuid, svg = null)` placeholders. When rendering `PlayRow` items, each element card invokes `rememberRepositoryImage` which launches an individual asynchronous database query `imageRepository.get(imageUuid)` for every element card.
- **Impact**: Displaying a row with 10–20 elements results in 10–20 individual SQL queries (`SELECT * FROM Image WHERE uuid = ?`) dispatched concurrently on every row render. This causes UI micro-stutters, delayed image pop-in, and unnecessary DB load.
- **Recommendation**: Either include SVG content in the `getSetsWithImages()` SQL query (or batch/join image queries in repository), or implement a batch loader/in-memory cache in `ImageRepository` for loaded SVGs.
- **Confidence**: 9/10

---

### Finding 6: Sub-optimal Keyboard Type & Touch Target Boundaries in `NumericOutlinedTextField`

- **Severity**: Low
- **Location**: `app/src/main/java/com/github/jameshnsears/chance/ui/common/NumericOutlinedTextField.kt:74-158`
- **Problem**:
  1. `keyboardOptions` uses `KeyboardType.Text` when `allowNegative = true` instead of a numeric keyboard type (e.g. `KeyboardType.Number` or `KeyboardType.Decimal`).
  2. In `NumericTrailingIcon`, two `RepeatableIconButton` instances are placed side-by-side in the standard `OutlinedTextField` trailing icon slot without enforcing minimum 48x48dp touch target padding.
- **Impact**: Displays a full QWERTY text keyboard when users try to enter numbers (such as modify score value in set rule editing), requiring extra taps to switch to the numbers layout. Overlapping or small touch targets for stepper buttons (+ / -).
- **Recommendation**: Use `KeyboardType.Number` or `KeyboardType.Decimal` for numeric entry, and ensure stepper buttons meet 48x48dp touch target guidelines with adequate padding.
- **Confidence**: 8/10

---

### Finding 7: Excessive SVG Size Limit (5MB) Risking Memory Spikes During Coil Rendering

- **Severity**: Low
- **Location**: `app/src/main/java/com/github/jameshnsears/chance/domain/model/SvgConverter.kt:8`
- **Problem**: `MAX_SVG_LENGTH` is set to 5,242,880 bytes (5 MB).
- **Impact**: Parsing multiple 5MB SVG strings with Coil's `SvgDecoder` in `LazyRow`/`FlowRow` during rapid scroll or play generation allocates large object graphs and Bitmaps, causing dropped frames (jank) or potential `OutOfMemoryError` on memory-constrained devices.
- **Recommendation**: Reduce `MAX_SVG_LENGTH` to a realistic maximum for icon/element SVGs (e.g., 512 KB or 1 MB) or add downscaling / parsing limits.
- **Confidence**: 8/10

---

## LLM Prompts for Applying Changes

Below are ready-to-use LLM prompts to implement each finding:

### Prompt 1 (Fix Database WAL Dispatcher Concurrency):
```text
In RepositoryFactory.kt, update buildSqlDelight so that readDispatcher uses ioDispatcher (or a dedicated multi-threaded read dispatcher) while keeping databaseDispatcher (ioDispatcher.limitedParallelism(1)) strictly as writeDispatcher for repositories. Update SqlDelightSetRepository, SqlDelightPlayRepository, SqlDelightCollectionRepository, SqlDelightSettingsRepository, and SqlDelightImageRepository constructors accordingly.
```

### Prompt 2 (Fix ViewModel Scoping Across Routes):
```text
In ChanceScreen.kt, update the ViewModel scoping so that SetViewModel and PlayViewModel are retrieved using the Activity's ViewModelStoreOwner (or a single shared parent scope) instead of creating separate instances inside entrySetRoute and entryPlayRoute. Ensure all unit tests pass.
```

### Prompt 3 (Fix TextToSpeech Teardown Race Condition):
```text
In AndroidPlayScoreSpeaker.kt, update the TextToSpeech initialization listener so that if isReleased is true when status callback fires, textToSpeech?.shutdown() is immediately invoked and textToSpeech is set to null.
```

### Prompt 4 (Fix Navigation State Flush on Exit):
```text
In ChanceScreen.kt, update the navigation state persistence logic so that navigationState.snapshot() is immediately persisted on top-level route changes or when the Activity enters the paused state, preventing state loss when exiting within 200ms.
```

### Prompt 5 (Fix Image Query Amplification):
```text
In SqlDelightSetRepository.kt and ImageRepository, optimize getSetsWithImages to fetch or batch-load element SVG images so that rendering PlayRow elements does not dispatch N+1 individual SQL queries for each uncached element image.
```

### Prompt 6 (Fix Numeric Outlined Text Field UX & Touch Targets):
```text
In NumericOutlinedTextField.kt, update keyboardOptions for allowNegative = true to use KeyboardType.Number (or KeyboardType.Decimal) and ensure RepeatableIconButton touch targets in trailingIcon meet minimum 48x48dp guidelines.
```

---

## Prioritized Action Plan

1. **Step 1 (High Priority)**: Separate DB Read vs Write dispatchers in `RepositoryFactory.kt` (Finding 1) to enable true WAL multi-reader concurrency.
2. **Step 2 (High Priority)**: Share `SetViewModel` instance across Navigation 3 routes in `ChanceScreen.kt` (Finding 2) to eliminate local state desync and redundant DB flow observers.
3. **Step 3 (Medium Priority)**: Fix `AndroidPlayScoreSpeaker` async initialization teardown race condition (Finding 3) to prevent native TTS memory leaks.
4. **Step 4 (Medium Priority)**: Ensure navigation state is persisted on lifecycle pause (Finding 4) and batch SVG image queries (Finding 5).
5. **Step 5 (Low Priority)**: Refine numeric keyboard input type and touch target bounds in `NumericOutlinedTextField` (Finding 6), and reduce maximum SVG size constraint in `SvgConverter` (Finding 7).
