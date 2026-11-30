package com.github.jameshnsears.chance.ui.screens.set

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class SetImportExportPickerTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @After
    fun deleteTemporaryJsonFixtures() {
        listOf(
            JsonPickerDocumentsProvider.VALID_IMPORT_NAME,
            JsonPickerDocumentsProvider.INVALID_IMPORT_NAME,
            JsonPickerDocumentsProvider.EXPORT_FILE_NAME,
        ).forEach { fixtureName ->
            val fixtureFile = File(composeTestRule.activity.cacheDir, fixtureName)
            assertTrue(
                "Could not delete temporary JSON fixture $fixtureName",
                !fixtureFile.exists() || fixtureFile.delete(),
            )
        }
    }

    @Test
    fun exportCancelReturnsToSetsWithoutExporting() {
        val world = launchScreen()

        openActions()
        composeTestRule.onNodeWithText(EXPORT_LABEL).performClick()
        awaitPicker()
        assertNoRuntimePermissionPrompt()
        assertPickerHasText(EXPORT_FILENAME)

        device.pressBack()
        awaitApp()

        composeTestRule.onNodeWithText(ORIGINAL_SET_TITLE).assertIsDisplayed()
        assertEquals(0, world.stateStore.exportCount.get())
        assertFalse(device.hasObject(By.text(EXPORTED_CONFIRMATION)))
        assertNoRuntimePermissionPrompt()
    }

    @Test
    fun selectingExportDestinationExportsOnceAndShowsConfirmation() {
        val world = launchScreen()

        openActions()
        composeTestRule.onNodeWithText(EXPORT_LABEL).performClick()
        awaitPicker()
        assertNoRuntimePermissionPrompt()
        assertPickerHasText(EXPORT_FILENAME)
        openFixtureRoot()
        assertPickerHasText(EXPORT_FILENAME)
        findPickerAction(SAVE_ACTION_REGEX).click()

        awaitApp()
        awaitConfirmation(EXPORTED_CONFIRMATION)
        assertEquals(1, world.stateStore.exportCount.get())
        assertTrue(
            "The test document provider did not receive the export",
            File(composeTestRule.activity.cacheDir, JsonPickerDocumentsProvider.EXPORT_FILE_NAME).isFile,
        )
        composeTestRule.onNodeWithText(ORIGINAL_SET_TITLE).assertIsDisplayed()
        assertNoRuntimePermissionPrompt()
    }

    @Test
    fun importCancelReturnsWithoutReloadingOrMutatingData() {
        val world = launchScreen()

        openActions()
        composeTestRule.onNodeWithText(IMPORT_LABEL).performClick()
        awaitPicker()
        assertNoRuntimePermissionPrompt()

        device.pressBack()
        awaitApp()

        composeTestRule.onNodeWithText(ORIGINAL_SET_TITLE).assertIsDisplayed()
        assertEquals(0, world.stateStore.restoreCount.get())
        val unchangedTitle =
            world.stateStore.snapshot.sets
                .single()
                .title
        assertEquals(ORIGINAL_SET_TITLE, unchangedTitle)
        assertNoRuntimePermissionPrompt()
    }

    @Test
    fun selectingValidJsonImportsItAndShowsConfirmation() {
        val world = launchScreen()

        openActions()
        composeTestRule.onNodeWithText(IMPORT_LABEL).performClick()
        awaitPicker()
        assertNoRuntimePermissionPrompt()
        selectFixture(JsonPickerDocumentsProvider.VALID_IMPORT_NAME)
        awaitConfirmation(IMPORTED_CONFIRMATION)

        composeTestRule.onNodeWithText(IMPORT_LABEL).assertIsDisplayed()
        composeTestRule.waitUntil(timeoutMillis = PICKER_TIMEOUT_MS) {
            composeTestRule
                .onAllNodesWithText(JsonPickerDocumentsProvider.IMPORTED_SET_TITLE)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        assertEquals(1, world.stateStore.restoreCount.get())
        val importedTitle =
            world.stateStore.snapshot.sets
                .single()
                .title
        assertEquals(JsonPickerDocumentsProvider.IMPORTED_SET_TITLE, importedTitle)
        assertNoRuntimePermissionPrompt()
    }

    @Test
    fun selectingInvalidJsonShowsImportErrorWithoutSuccessOrMutation() {
        val world = launchScreen()

        openActions()
        composeTestRule.onNodeWithText(IMPORT_LABEL).performClick()
        awaitPicker()
        assertNoRuntimePermissionPrompt()
        selectFixture(JsonPickerDocumentsProvider.INVALID_IMPORT_NAME)

        composeTestRule.waitUntil(timeoutMillis = PICKER_TIMEOUT_MS) {
            composeTestRule
                .onAllNodesWithText(IMPORT_ERROR_TITLE)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithText(IMPORT_ERROR_TITLE).assertIsDisplayed()
        assertEquals(0, world.stateStore.restoreCount.get())
        val unchangedTitle =
            world.stateStore.snapshot.sets
                .single()
                .title
        assertEquals(ORIGINAL_SET_TITLE, unchangedTitle)
        assertFalse(device.hasObject(By.text(IMPORTED_CONFIRMATION)))
        assertNoRuntimePermissionPrompt()
    }

    private fun launchScreen(): TestWorld {
        val initialSet =
            ChanceSet(
                uuid = INITIAL_SET_UUID,
                title = ORIGINAL_SET_TITLE,
            )
        val stateStore =
            InMemoryRepositoryStateStore(
                RepositoryStateSnapshot(
                    version = RepositoryStateSnapshot.CURRENT_VERSION,
                    settings = Settings(),
                    sets = listOf(initialSet),
                ),
            )
        val setRepository = InMemorySetRepository(stateStore)
        val viewModel =
            ViewModelProvider(
                composeTestRule.activity,
                object : ViewModelProvider.Factory {
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        if (modelClass != SetViewModel::class.java) {
                            throw IllegalArgumentException("Unsupported ViewModel: ${modelClass.name}")
                        }
                        val created =
                            SetViewModel(
                                setRepository = setRepository,
                                importExportService =
                                    ImportExportService(
                                        repositoryStateStore = stateStore,
                                        contentResolver = composeTestRule.activity.contentResolver,
                                        cacheDir = composeTestRule.activity.cacheDir,
                                    ),
                                settingsRepository = InMemorySettingsRepository(),
                                imageRepository = InMemoryImageRepository(),
                            )
                        return modelClass.cast(created)
                    }
                },
            )[SetViewModel::class.java]

        composeTestRule.setContent {
            ChanceTheme {
                SetScreen(setViewModel = viewModel)
            }
        }
        composeTestRule.waitUntil(timeoutMillis = PICKER_TIMEOUT_MS) {
            composeTestRule.onAllNodesWithText(ORIGINAL_SET_TITLE).fetchSemanticsNodes().isNotEmpty()
        }
        return TestWorld(stateStore)
    }

    private fun openActions() {
        composeTestRule.onRoot().performTouchInput {
            swipe(
                start = Offset(width / 2f, height * 0.92f),
                end = Offset(width / 2f, height * 0.35f),
                durationMillis = 300,
            )
        }
        composeTestRule.waitUntil(timeoutMillis = PICKER_TIMEOUT_MS) {
            composeTestRule.onAllNodesWithText(EXPORT_LABEL).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun selectFixture(name: String) {
        openFixtureRoot()

        val fixture = device.wait(Until.findObject(By.text(name)), PICKER_TIMEOUT_MS)
        assertNotNull("JSON fixture $name was not listed in the document picker", fixture)
        fixture!!.click()
        awaitApp()
        assertNoRuntimePermissionPrompt()
    }

    private fun openFixtureRoot() {
        if (clickWhenReady(JsonPickerDocumentsProvider.ROOT_TITLE)) return

        val showRoots =
            device.wait(
                Until.findObject(By.desc(Pattern.compile(ROOTS_BUTTON_PATTERN))),
                PICKER_TIMEOUT_MS,
            )
        assertNotNull("Document picker roots button was not found", showRoots)
        showRoots!!.click()
        assertTrue(
            "JSON test fixture root was not listed in the document picker",
            clickWhenReady(JsonPickerDocumentsProvider.ROOT_TITLE),
        )
    }

    private fun clickWhenReady(text: String): Boolean {
        repeat(3) {
            val node = device.wait(Until.findObject(By.text(text)), ROOT_WAIT_MS) ?: return false
            try {
                node.click()
                return true
            } catch (_: StaleObjectException) {
                // The picker refreshed while loading; look it up again.
            }
        }
        return false
    }

    private fun awaitPicker() {
        val pickerPackages = listOf("com.android.documentsui", "com.google.android.documentsui")
        val pickerVisible =
            pickerPackages.any { packageName ->
                device.wait(Until.hasObject(By.pkg(packageName)), PICKER_TIMEOUT_MS)
            }
        assertTrue("System document picker did not appear", pickerVisible)
    }

    private fun assertPickerHasText(text: String) {
        assertNotNull(
            "Picker did not show $text",
            device.wait(Until.findObject(By.text(text)), PICKER_TIMEOUT_MS),
        )
    }

    private fun findPickerAction(regex: String): UiObject2 =
        device.findObject(By.text(Pattern.compile(regex)))
            ?: device.findObject(By.desc(Pattern.compile(regex)))
            ?: throw AssertionError("Picker action matching $regex was not found")

    private fun awaitApp() {
        assertTrue(
            "Chance did not return after the picker closed",
            device.wait(Until.hasObject(By.pkg(APP_PACKAGE)), PICKER_TIMEOUT_MS),
        )
        assertEquals(APP_PACKAGE, device.currentPackageName)
    }

    private fun awaitConfirmation(text: String) {
        composeTestRule.waitUntil(timeoutMillis = PICKER_TIMEOUT_MS) {
            composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertNoRuntimePermissionPrompt() {
        assertFalse(device.hasObject(By.pkg("com.android.permissioncontroller")))
        assertFalse(device.hasObject(By.pkg("com.google.android.permissioncontroller")))
    }

    private data class TestWorld(
        val stateStore: InMemoryRepositoryStateStore,
    )

    private class InMemoryRepositoryStateStore(
        @Volatile var snapshot: RepositoryStateSnapshot,
    ) : RepositoryStateStore {
        val exportCount = AtomicInteger()
        val restoreCount = AtomicInteger()

        override suspend fun getRepositoryState(): Result<RepositoryStateSnapshot> {
            exportCount.incrementAndGet()
            return Result.success(snapshot)
        }

        override suspend fun restoreRepositoryState(state: RepositoryStateSnapshot): Result<Unit> {
            restoreCount.incrementAndGet()
            snapshot = state
            return Result.success(Unit)
        }

        override suspend fun hasInitialImportDone(): Result<Boolean> = Result.success(true)
    }

    private class InMemorySetRepository(
        private val stateStore: InMemoryRepositoryStateStore,
    ) : SetRepository {
        override fun getSets(): Flow<Result<List<ChanceSet>>> = flowOf(Result.success(stateStore.snapshot.sets))

        override fun getSetsWithImages(): Flow<Result<List<ChanceSetWithImages>>> =
            flowOf(
                Result.success(
                    stateStore.snapshot.sets.map { set ->
                        ChanceSetWithImages(chanceSet = set, images = emptyList())
                    },
                ),
            )

        override suspend fun store(set: ChanceSet): Result<Unit> = Result.success(Unit)

        override suspend fun store(
            set: ChanceSet,
            elements: List<Element>,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun delete(set: ChanceSet): Result<Unit> = Result.success(Unit)

        override suspend fun clone(set: ChanceSet): Result<Unit> = Result.success(Unit)

        override fun getElements(setUuid: String): Flow<Result<List<Element>>> = flowOf(Result.success(emptyList()))

        override fun getElements(setUuids: List<String>): Flow<Result<List<Element>>> = flowOf(Result.success(emptyList()))

        override suspend fun store(element: Element): Result<Unit> = Result.success(Unit)

        override suspend fun delete(element: Element): Result<Unit> = Result.success(Unit)

        override suspend fun updateSetPositions(sets: List<ChanceSet>): Result<Unit> = Result.success(Unit)

        override suspend fun reset(): Result<Unit> = Result.success(Unit)
    }

    private class InMemorySettingsRepository : SettingsRepository {
        override fun getSettings(): Flow<Result<Settings?>> = flowOf(Result.success(Settings()))

        override suspend fun store(settings: Settings): Result<Unit> = Result.success(Unit)
    }

    private class InMemoryImageRepository : ImageRepository {
        override suspend fun get(uuid: String): Result<Image?> = Result.success(null)

        override suspend fun get(uuids: List<String>): Result<List<Image>> = Result.success(emptyList())

        override suspend fun store(image: Image): Result<Unit> = Result.success(Unit)
    }

    companion object {
        private const val APP_PACKAGE = "com.github.jameshnsears.chance"
        private const val EXPORT_LABEL = "Export…"
        private const val IMPORT_LABEL = "Import…"
        private const val EXPORT_FILENAME = "chance.json"
        private const val EXPORTED_CONFIRMATION = "Exported"
        private const val IMPORTED_CONFIRMATION = "Imported"
        private const val IMPORT_ERROR_TITLE = "Import Failed"
        private const val ORIGINAL_SET_TITLE = "Original set"
        private const val INITIAL_SET_UUID = "11111111-1111-4111-8111-111111111111"
        private const val PICKER_TIMEOUT_MS = 10_000L
        private const val ROOT_WAIT_MS = 3_000L
        private const val SAVE_ACTION_REGEX = "(?i)^(save|save here|create)$"
        private const val ROOTS_BUTTON_PATTERN = "(?i).*(show roots|navigation drawer|browse).*"
    }
}
