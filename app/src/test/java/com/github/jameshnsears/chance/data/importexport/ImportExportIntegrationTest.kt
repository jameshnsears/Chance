package com.github.jameshnsears.chance.data.importexport

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.github.jameshnsears.chance.BuildConfig
import com.github.jameshnsears.chance.data.repository.TestDatabase
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightSetRepository
import com.github.jameshnsears.chance.data.repository.sql.mapper.save
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.testing.TimberRule
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.decodeFromStream
import org.junit.After
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalSerializationApi::class)
class ImportExportIntegrationTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @get:Rule
    val timberRule = TimberRule()

    @After
    fun deleteGeneratedTestDatabase() {
        listOf(
            "test-repository-state.db",
            "test-repository-state.db-shm",
            "test-repository-state.db-wal",
        ).forEach { fixtureName ->
            val databaseFile = File("src/test/resources", fixtureName)
            if (!databaseFile.exists()) return@forEach
            Assert.assertTrue(
                "Could not delete generated import/export database fixture",
                databaseFile.delete(),
            )
        }
    }

    private fun TestScope.repositoryStateStore(url: String = JdbcSqliteDriver.IN_MEMORY): RepositoryStateStore =
        SqlRepositoryStateStore(
            TestDatabase.createInMemory(url),
            UnconfinedTestDispatcher(testScheduler),
        )

    /**
     * Keep the service on the test dispatcher so the whole import/export path runs on the test
     * scheduler. Leaving it on Dispatchers.IO mixes real and virtual time and is a common source of
     * tests that appear to hang.
     */
    private fun TestScope.importExportService(
        repositoryStateStore: RepositoryStateStore,
        contentResolver: ContentResolver,
    ): ImportExportService =
        ImportExportService(
            repositoryStateStore,
            contentResolver,
            UnconfinedTestDispatcher(testScheduler),
        )

    @Test
    fun importValidResourceRoundTrip() =
        runTest {
            val url =
                if (BuildConfig.FEATURE_GENERATE_IMPORT_EXPORT_TEST_DATABASE) {
                    "jdbc:sqlite:src/test/resources/test-repository-state.db"
                } else {
                    JdbcSqliteDriver.IN_MEMORY
                }
            val repositoryStateStore = repositoryStateStore(url)

            val contentResolver = mockk<ContentResolver>(relaxed = true)
            val service = importExportService(repositoryStateStore, contentResolver)

            val importUri = mockk<Uri>()
            val resourceStream = checkNotNull(javaClass.classLoader?.getResourceAsStream("sql-repository-state.json"))
            every { contentResolver.openInputStream(importUri) } returns resourceStream

            val importResult = service.importData(importUri)
            Assert.assertTrue("Import failed: ${importResult.exceptionOrNull()}", importResult.isSuccess)

            val exportFile = temporaryFolder.newFile("exported-state.json")
            val exportUri = mockk<Uri>()
            every { contentResolver.openOutputStream(exportUri, "wt") } returns FileOutputStream(exportFile)

            val exportResult = service.exportData(exportUri)
            Assert.assertTrue("Export should be successful", exportResult.isSuccess)

            val originalResourceStream =
                checkNotNull(javaClass.classLoader?.getResourceAsStream("sql-repository-state.json"))
            val originalState = JsonConfig.json.decodeFromStream<RepositoryStateSnapshot>(originalResourceStream)

            val exportedState = JsonConfig.json.decodeFromStream<RepositoryStateSnapshot>(FileInputStream(exportFile))

            assertSnapshotsMatch(originalState, exportedState, "Import/export round trip")
        }

    @Test
    fun deletingSetsThenExportingAndReimportingPreservesStoryCube() =
        runTest {
            val database = TestDatabase.createInMemory()
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val repositoryStateStore = SqlRepositoryStateStore(database, dispatcher)
            val setRepository =
                SqlDelightSetRepository(
                    mockk<Context>(relaxed = true),
                    database,
                    repositoryStateStore,
                    dispatcher,
                    dispatcher,
                )
            val contentResolver = mockk<ContentResolver>(relaxed = true)
            val service = importExportService(repositoryStateStore, contentResolver)
            val importUri = mockk<Uri>()
            val importStream =
                checkNotNull(javaClass.classLoader?.getResourceAsStream("sql-repository-state.json"))
            every { contentResolver.openInputStream(importUri) } returns importStream

            val importResult = service.importData(importUri)
            Assert.assertTrue("Import failed: ${importResult.exceptionOrNull()}", importResult.isSuccess)

            val importedState = repositoryStateStore.getRepositoryState().getOrThrow()
            val storyCube = importedState.sets.single { it.title == "Story Cube, Mr Benn" }
            val storyCubeElements = importedState.elements.filter { it.setUuid == storyCube.uuid }
            val storyCubeImageUuids = storyCubeElements.mapNotNull { it.imageUuid }.toSet()
            val setsToDelete =
                importedState.sets.filter {
                    it.title == "d6" || it.title == "52 Card deck, 2 Jokers"
                }
            Assert.assertEquals(
                setOf("d6", "52 Card deck, 2 Jokers"),
                setsToDelete.map { it.title }.toSet(),
            )

            setsToDelete.forEach { set ->
                val deleteResult = setRepository.delete(set)
                Assert.assertTrue("Deleting ${set.title} failed: ${deleteResult.exceptionOrNull()}", deleteResult.isSuccess)
            }

            val expectedRemainingState =
                importedState.copy(
                    sets = listOf(storyCube),
                    elements = storyCubeElements,
                    images = importedState.images.filter { it.uuid in storyCubeImageUuids },
                    collections =
                        importedState.collections.filter { collection ->
                            importedState.collectionSets.any {
                                it.collectionUuid == collection.uuid && it.setUuid == storyCube.uuid
                            }
                        },
                    collectionSets = importedState.collectionSets.filter { it.setUuid == storyCube.uuid },
                )
            val remainingState = repositoryStateStore.getRepositoryState().getOrThrow()
            assertSnapshotsMatch(expectedRemainingState, remainingState, "State after deleting d6 and card deck")

            val exportFile = temporaryFolder.newFile("story-cube.json")
            val exportUri = mockk<Uri>()
            every { contentResolver.openOutputStream(exportUri, "wt") } returns FileOutputStream(exportFile)

            val exportResult = service.exportData(exportUri)
            Assert.assertTrue("Export failed: ${exportResult.exceptionOrNull()}", exportResult.isSuccess)

            val exportedState = JsonConfig.json.decodeFromStream<RepositoryStateSnapshot>(FileInputStream(exportFile))
            assertSnapshotsMatch(remainingState, exportedState, "Exporting the remaining story cube")

            every { contentResolver.openInputStream(exportUri) } returns FileInputStream(exportFile)
            val reimportResult = service.importData(exportUri)
            Assert.assertTrue("Reimport failed: ${reimportResult.exceptionOrNull()}", reimportResult.isSuccess)

            val reimportedState = repositoryStateStore.getRepositoryState().getOrThrow()
            assertSnapshotsMatch(exportedState, reimportedState, "Reimporting the story cube export")
        }

    @Test
    fun importExportRoundTrip() =
        runTest {
            val repositoryStateStore = repositoryStateStore()

            val initialSettings = Settings(resize = 3.5f, history = true, elementScore = false)
            val initialSets =
                listOf(
                    ChanceSet(
                        uuid = "f47ac10b-58cc-4372-a567-0e02b2c3d479",
                        title = "Dice Set 1",
                        selected = true,
                    ),
                    ChanceSet(
                        uuid = "f47ac10b-58cc-4372-a567-0e02b2c3d480",
                        title = "Dice Set 2",
                        selected = false,
                    ),
                )

            val initialElements =
                listOf(
                    Element(
                        uuid = "07812aaf-2d75-4f17-9337-d096e488f906",
                        setUuid = "f47ac10b-58cc-4372-a567-0e02b2c3d479",
                        value = 6,
                        valueOverride = 100,
                    ),
                )

            val initialState =
                RepositoryStateSnapshot(
                    version = 1,
                    epoch = 123456789L,
                    settings = initialSettings,
                    sets = initialSets,
                    collections = emptyList(),
                    elements = initialElements,
                    images = emptyList(),
                    lockedPlays = emptyList(),
                    plays = emptyList(),
                    collectionSets = emptyList(),
                )

            repositoryStateStore.restoreRepositoryState(initialState)

            val capturedState = repositoryStateStore.getRepositoryState().getOrThrow()

            Assert.assertEquals(3.5f, capturedState.settings?.resize)
            Assert.assertEquals(false, capturedState.settings?.elementScore)
            Assert.assertEquals(2, capturedState.sets.size)
            Assert.assertEquals(1, capturedState.elements.size)
            Assert.assertEquals(6, capturedState.elements.first().value)
            Assert.assertEquals(100, capturedState.elements.first().valueOverride)
            Assert.assertEquals(
                "Dice Set 1",
                capturedState.sets
                    .find {
                        it.uuid == "f47ac10b-58cc-4372-a567-0e02b2c3d479"
                    }?.title,
            )

            val jsonString = JsonConfig.json.encodeToString(RepositoryStateSnapshot.serializer(), capturedState)

            Assert.assertNotNull(jsonString)

            val deserializedState = JsonConfig.json.decodeFromString<RepositoryStateSnapshot>(jsonString)
            assertSnapshotsMatch(capturedState, deserializedState, "Serialized JSON snapshot")

            repositoryStateStore.restoreRepositoryState(deserializedState)

            val finalState = repositoryStateStore.getRepositoryState().getOrThrow()
            Assert.assertEquals(initialSettings.resize, finalState.settings?.resize)
            Assert.assertEquals(initialSets.size, finalState.sets.size)
            assertSnapshotsMatch(capturedState, finalState, "In-memory import/export round trip")
        }

    @Test
    fun importValidResourceFileSucceeds() =
        runTest {
            val repositoryStateStore = repositoryStateStore()
            val contentResolver = mockk<ContentResolver>(relaxed = true)
            val mockUri = mockk<Uri>()
            val service =
                importExportService(
                    repositoryStateStore,
                    contentResolver,
                )

            val resourceStream =
                checkNotNull(javaClass.classLoader?.getResourceAsStream("sql-repository-state.json"))

            every { contentResolver.openInputStream(mockUri) } returns resourceStream

            val result = service.importData(mockUri)
            Assert.assertTrue("Import failed: ${result.exceptionOrNull()}", result.isSuccess)

            val importedState = repositoryStateStore.getRepositoryState().getOrThrow()
            Assert.assertEquals(1.25f, importedState.settings?.resize)
            Assert.assertEquals(true, importedState.settings?.elementScore)
            Assert.assertEquals("d6", importedState.sets.first().title)
            Assert.assertFalse(importedState.sets.first().discard)
        }

    @Test
    fun importExportServiceFileTest() =
        runTest {
            val repositoryStateStore = repositoryStateStore()
            val contentResolver = mockk<ContentResolver>(relaxed = true)
            val mockUri = mockk<Uri>()
            val service =
                importExportService(
                    repositoryStateStore,
                    contentResolver,
                )

            val state =
                RepositoryStateSnapshot(
                    version = 1,
                    epoch = 123456789L,
                    settings = Settings(resize = 4.2f),
                    sets =
                        listOf(
                            ChanceSet(uuid = "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11", title = "T1"),
                        ),
                    collections = emptyList(),
                    elements = emptyList(),
                    images = emptyList(),
                    lockedPlays = emptyList(),
                    plays = emptyList(),
                    collectionSets = emptyList(),
                )
            repositoryStateStore.restoreRepositoryState(state)

            val testResourceFile: File = temporaryFolder.newFile("repository-state.json")

            every { contentResolver.openOutputStream(mockUri, "wt") } returns
                FileOutputStream(
                    testResourceFile,
                )

            val exportResult = service.exportData(mockUri)
            Assert.assertTrue("Export should be successful", exportResult.isSuccess)
            Assert.assertTrue("File should exist", testResourceFile.exists())

            repositoryStateStore.restoreRepositoryState(
                RepositoryStateSnapshot(
                    version = 1,
                    settings = Settings(),
                    sets = emptyList(),
                    collections = emptyList(),
                    elements = emptyList(),
                    images = emptyList(),
                    lockedPlays = emptyList(),
                    plays = emptyList(),
                    collectionSets = emptyList(),
                ),
            )

            every { contentResolver.openInputStream(mockUri) } returns FileInputStream(testResourceFile)

            val importResult = service.importData(mockUri)
            Assert.assertTrue("Import should be successful", importResult.isSuccess)

            val importedState = repositoryStateStore.getRepositoryState().getOrThrow()
            Assert.assertEquals(4.2f, importedState.settings?.resize)
            Assert.assertEquals(1, importedState.sets.size)
        }

    @Test
    fun importExportAssetsRoundTrip() =
        runTest {
            val assetFiles = listOf("sql-repository-state.json")

            for (fileName in assetFiles) {
                val repositoryStateStore = repositoryStateStore()
                val contentResolver = mockk<ContentResolver>(relaxed = true)
                val service = importExportService(repositoryStateStore, contentResolver)

                val importUri = mockk<Uri>()
                val resourceStream =
                    checkNotNull(javaClass.classLoader?.getResourceAsStream(fileName)) {
                        "Resource not found: $fileName"
                    }
                every { contentResolver.openInputStream(importUri) } returns resourceStream

                val importResult = service.importData(importUri)
                Assert.assertTrue("Import failed for $fileName: ${importResult.exceptionOrNull()}", importResult.isSuccess)

                val exportFile = temporaryFolder.newFile("exported-$fileName")
                val exportUri = mockk<Uri>()
                every { contentResolver.openOutputStream(exportUri, "wt") } returns FileOutputStream(exportFile)

                val exportResult = service.exportData(exportUri)
                Assert.assertTrue("Export of $fileName should be successful", exportResult.isSuccess)

                val originalResourceStream =
                    checkNotNull(javaClass.classLoader?.getResourceAsStream(fileName))
                val originalState = JsonConfig.json.decodeFromStream<RepositoryStateSnapshot>(originalResourceStream)

                val exportedState = JsonConfig.json.decodeFromStream<RepositoryStateSnapshot>(FileInputStream(exportFile))

                assertSnapshotsMatch(originalState, exportedState, "Import/export round trip for $fileName")
            }
        }

    @Test
    fun restoreRepositoryStateWithSqlRepositoryStateJsonSnapshot() =
        runTest {
            val repositoryStateStore = repositoryStateStore()
            val resourceStream =
                checkNotNull(javaClass.classLoader?.getResourceAsStream("sql-repository-state.json"))
            val snapshot = JsonConfig.json.decodeFromStream<RepositoryStateSnapshot>(resourceStream)

            val restoreResult = repositoryStateStore.restoreRepositoryState(snapshot)
            Assert.assertTrue("Restoring repository state should be successful", restoreResult.isSuccess)

            val retrievedResult = repositoryStateStore.getRepositoryState()
            Assert.assertTrue("Getting repository state should be successful", retrievedResult.isSuccess)
            val retrievedState = retrievedResult.getOrThrow()

            assertSnapshotsMatch(snapshot, retrievedState, "Restoring the bundled repository state")
        }

    @Test
    fun hasInitialImportDoneReturnsFalseWhenSettingsExistButImportNotDone() =
        runTest {
            val db = TestDatabase.createInMemory()
            db.settingQueries.save(Settings())
            val store = SqlRepositoryStateStore(db, UnconfinedTestDispatcher(testScheduler))

            val result = store.hasInitialImportDone()
            Assert.assertTrue(result.isSuccess)
            Assert.assertEquals(false, result.getOrThrow())
        }

    @Test
    fun importChangedSvgContentUnderExistingUuidUpdatesImage() =
        runTest {
            val repositoryStateStore = repositoryStateStore()

            val imageUuid = "11111111-1111-1111-1111-111111111111"
            val setUuid = "22222222-2222-2222-2222-222222222222"

            val initialImage = Image(uuid = imageUuid, svg = "<svg>old</svg>")
            val initialState =
                RepositoryStateSnapshot(
                    version = 1,
                    epoch = 123456789L,
                    settings = Settings(),
                    sets = listOf(ChanceSet(uuid = setUuid, title = "Set")),
                    collections = emptyList(),
                    elements = emptyList(),
                    images = listOf(initialImage),
                    lockedPlays = emptyList(),
                    plays = emptyList(),
                    collectionSets = emptyList(),
                )

            repositoryStateStore.restoreRepositoryState(initialState)

            val updatedImage = Image(uuid = imageUuid, svg = "<svg>new</svg>")
            val updatedState = initialState.copy(images = listOf(updatedImage))

            repositoryStateStore.restoreRepositoryState(updatedState)

            val capturedState = repositoryStateStore.getRepositoryState().getOrThrow()
            Assert.assertEquals(1, capturedState.images.size)
            Assert.assertEquals(imageUuid, capturedState.images.first().uuid)
            Assert.assertEquals("<svg>new</svg>", capturedState.images.first().svg)
        }

    @Test
    fun restoreRepositoryStateDoesNotEmitTransientEmptySets() =
        runTest {
            val database = TestDatabase.createInMemory()
            val dispatcher = StandardTestDispatcher(testScheduler)
            val repositoryStateStore = SqlRepositoryStateStore(database, dispatcher)
            val initialState =
                RepositoryStateSnapshot(
                    version = 1,
                    epoch = 123456789L,
                    settings = Settings(),
                    sets = listOf(ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "Before")),
                    collections = emptyList(),
                    elements = emptyList(),
                    images = emptyList(),
                    lockedPlays = emptyList(),
                    plays = emptyList(),
                    collectionSets = emptyList(),
                )
            val updatedState =
                initialState.copy(
                    sets = listOf(ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "After")),
                )

            Assert.assertTrue(repositoryStateStore.restoreRepositoryState(initialState).isSuccess)

            val emissions = mutableListOf<List<*>>()
            backgroundScope.launch(dispatcher) {
                database.setQueries
                    .getAllSets()
                    .asFlow()
                    .mapToList(dispatcher)
                    .collect { emissions.add(it) }
            }
            runCurrent()

            Assert.assertTrue(repositoryStateStore.restoreRepositoryState(updatedState).isSuccess)

            Assert.assertTrue("The initial query should emit the existing set", emissions.isNotEmpty())
            Assert.assertTrue("Restore must not publish the cleared intermediate state", emissions.none { it.isEmpty() })
            Assert.assertEquals(1, emissions.last().size)
        }

    /**
     * SQLDelight returns rows in the order declared by its queries, which need not match the order
     * used by the JSON snapshot. Sort every collection into a stable order before comparing so the
     * round trip is not sensitive to that detail. The epoch is generated on read, so it is ignored.
     */
    private fun RepositoryStateSnapshot.withCanonicalOrdering(): RepositoryStateSnapshot =
        copy(
            version = RepositoryStateSnapshot.CURRENT_VERSION,
            epoch = null,
            sets = sets.sortedBy(ChanceSet::uuid),
            collections = collections.sortedBy(ChanceCollection::uuid),
            elements = elements.sortedWith(compareBy(Element::setUuid, Element::value, Element::uuid)),
            images = images.sortedBy(Image::uuid),
            lockedPlays = lockedPlays.sortedBy(LockedPlay::playUuid),
            plays = plays.sortedBy(Play::uuid),
            collectionSets = collectionSets.sortedWith(compareBy(CollectionSet::collectionUuid, CollectionSet::setUuid)),
        )

    /**
     * Asserts snapshots are equivalent without dumping the multi-megabyte SVG payloads into the
     * failure message, which makes failures slow to render and can appear to hang the test runner.
     */
    private fun assertSnapshotsMatch(
        expected: RepositoryStateSnapshot,
        actual: RepositoryStateSnapshot,
        message: String,
    ) {
        val expectedState = expected.withCanonicalOrdering()
        val actualState = actual.withCanonicalOrdering()
        if (expectedState == actualState) {
            return
        }

        val differences =
            listOfNotNull(
                "settings".takeIf { expectedState.settings != actualState.settings },
                listDifference("sets", expectedState.sets, actualState.sets),
                listDifference("collections", expectedState.collections, actualState.collections),
                listDifference("elements", expectedState.elements, actualState.elements),
                listDifference("images", expectedState.images, actualState.images),
                listDifference("lockedPlays", expectedState.lockedPlays, actualState.lockedPlays),
                listDifference("plays", expectedState.plays, actualState.plays),
                listDifference("collectionSets", expectedState.collectionSets, actualState.collectionSets),
            )

        Assert.fail("$message failed: ${differences.joinToString()}")
    }

    private fun <T> listDifference(
        field: String,
        expected: List<T>,
        actual: List<T>,
    ): String? {
        if (expected == actual) {
            return null
        }
        val sharedSize = minOf(expected.size, actual.size)
        val firstMismatch = (0 until sharedSize).firstOrNull { expected[it] != actual[it] } ?: sharedSize
        return "$field differs (expected ${expected.size} items, actual ${actual.size} items, first difference at index $firstMismatch)"
    }
}
