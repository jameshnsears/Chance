package com.github.jameshnsears.chance.data.importexport

import android.content.ContentResolver
import android.net.Uri
import android.util.Log
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.importexport.SnapshotLimitExceededException
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Image
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import timber.log.Timber
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import kotlin.test.assertIs

class ImportExportServiceTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val repositoryStateStore = mockk<RepositoryStateStore>()
    private val contentResolver = mockk<ContentResolver>(relaxed = true)
    private val service by lazy {
        ImportExportService(repositoryStateStore, contentResolver)
    }
    private val mockUri = mockk<Uri>()

    private fun emptyState(version: Int = 1) =
        RepositoryStateSnapshot(
            version = version,
            settings = null,
            sets = emptyList(),
            collections = emptyList(),
            elements = emptyList(),
            images = emptyList(),
            lockedPlays = emptyList(),
            plays = emptyList(),
            collectionSets = emptyList(),
        )

    @Test
    fun importDataSuccess() =
        runTest {
            val state = emptyState()
            val json = JsonConfig.json.encodeToString(RepositoryStateSnapshot.serializer(), state)
            val inputStream = ByteArrayInputStream(json.toByteArray())

            every { contentResolver.openInputStream(mockUri) } returns inputStream
            coEvery { repositoryStateStore.restoreRepositoryState(any()) } returns Result.success(Unit)

            val result = service.importData(mockUri)
            Assert.assertTrue(result.isSuccess)
            verify(exactly = 1) { contentResolver.notifyChange(mockUri, null) }
        }

    @Test
    fun importLogsProgressWithoutDocumentUri() =
        runTest {
            val documentUri = "content://private/export.json"
            every { mockUri.toString() } returns documentUri
            val state = emptyState()
            val json = JsonConfig.json.encodeToString(RepositoryStateSnapshot.serializer(), state)
            every { contentResolver.openInputStream(mockUri) } returns ByteArrayInputStream(json.toByteArray())
            coEvery { repositoryStateStore.restoreRepositoryState(any()) } returns Result.success(Unit)

            val loggedMessages = mutableListOf<String>()
            val tree =
                object : Timber.DebugTree() {
                    override fun log(
                        priority: Int,
                        tag: String?,
                        message: String,
                        t: Throwable?,
                    ) {
                        if (priority >= Log.DEBUG) loggedMessages.add(message)
                    }
                }
            Timber.uprootAll()
            Timber.plant(tree)
            val result =
                try {
                    service.importData(mockUri)
                } finally {
                    Timber.uprootAll()
                }

            Assert.assertTrue(result.isSuccess)
            Assert.assertTrue(loggedMessages.any { it == "Import started" })
            Assert.assertTrue(loggedMessages.any { it == "Import completed" })
            Assert.assertTrue(loggedMessages.none { it.contains(documentUri) })
        }

    @Test
    fun importDataFileVersionException() =
        runTest {
            val state = emptyState(version = 99)
            val json = JsonConfig.json.encodeToString(RepositoryStateSnapshot.serializer(), state)
            val inputStream = ByteArrayInputStream(json.toByteArray())

            every { contentResolver.openInputStream(mockUri) } returns inputStream

            val result = service.importData(mockUri)
            Assert.assertTrue(result.isFailure)
            assertIs<IOException>(result.exceptionOrNull()!!.cause!!)
        }

    @Test
    fun importDataFileVersionExceptionWithSchemaChange() =
        runTest {
            val json = """{"version": 99, "unknown_field": "some value"}"""
            val inputStream = ByteArrayInputStream(json.toByteArray())

            every { contentResolver.openInputStream(mockUri) } returns inputStream

            val result = service.importData(mockUri)
            Assert.assertTrue(result.isFailure)
            assertIs<IOException>(result.exceptionOrNull()!!.cause!!)
        }

    @Test
    fun importDataIOException() =
        runTest {
            every { contentResolver.openInputStream(mockUri) } returns null

            val result = service.importData(mockUri)
            Assert.assertTrue(result.isFailure)
            assertIs<IOException>(result.exceptionOrNull()!!.cause!!)
        }

    @Test
    fun importDataJsonParsingError() =
        runTest {
            val inputStream = ByteArrayInputStream("invalid json".toByteArray())

            every { contentResolver.openInputStream(mockUri) } returns inputStream

            val result = service.importData(mockUri)
            Assert.assertTrue(result.isFailure)
        }

    @Test
    fun exportDataSuccess() =
        runTest {
            val state = emptyState()
            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)

            val testFile = temporaryFolder.newFile("export.json")
            every { contentResolver.openOutputStream(mockUri, "wt") } returns FileOutputStream(testFile)

            val result = service.exportData(mockUri)
            if (result.isFailure) {
                Assert.fail("exportData failed with: ${result.exceptionOrNull()!!.cause!!}")
            }
            Assert.assertTrue(result.isSuccess)
            Assert.assertTrue(testFile.exists())
            Assert.assertTrue(testFile.length() > 0)
            verify(exactly = 1) { contentResolver.notifyChange(mockUri, null) }
        }

    @Test
    fun exportDataOverwritesExistingFileCompletely() =
        runTest {
            val state = emptyState()
            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)

            val testFile = temporaryFolder.newFile("overwrite-export.json")
            testFile.writeText("original data that is much longer than the replacement export")
            every { contentResolver.openOutputStream(mockUri, "wt") } returns FileOutputStream(testFile)

            val result = service.exportData(mockUri)

            Assert.assertTrue("Export failed: ${result.exceptionOrNull()}", result.isSuccess)
            val exported = testFile.readText()
            Assert.assertFalse(exported.contains("original data"))
            Assert.assertEquals(
                JsonConfig.json.encodeToString(
                    RepositoryStateSnapshot.serializer(),
                    state.copy(version = RepositoryStateSnapshot.CURRENT_VERSION),
                ),
                exported,
            )
        }

    @Test
    fun exportDataUsesSqlRepositoryStateJsonStructureOrder() =
        runTest {
            val state =
                emptyState().copy(
                    sets = listOf(ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "Set")),
                )
            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)

            val testFile = temporaryFolder.newFile("ordered-export.json")
            every { contentResolver.openOutputStream(mockUri, "wt") } returns FileOutputStream(testFile)

            val result = service.exportData(mockUri)

            Assert.assertTrue("Export failed: ${result.exceptionOrNull()}", result.isSuccess)
            val root = JsonConfig.json.parseToJsonElement(testFile.readText()).jsonObject
            Assert.assertEquals(
                listOf("version", "settings", "sets", "elements", "images", "collections", "collectionSets", "plays", "locked"),
                root.keys.toList(),
            )
            val set = root["sets"]!!.jsonArray[0].jsonObject
            Assert.assertEquals(
                listOf(
                    "uuid",
                    "title",
                    "selected",
                    "turns",
                    "explode",
                    "explodeWhen",
                    "explodeValue",
                    "modifyScoreValue",
                    "discard",
                    "displayIndex",
                    "turnsBeforeDecommission",
                    "recycle",
                ),
                set.keys.toList(),
            )
        }

    @Test
    fun exportDataRejectsInvalidSnapshotBeforeOpeningDestination() =
        runTest {
            val invalidState =
                emptyState().copy(
                    sets =
                        listOf(
                            ChanceSet(
                                uuid = "not-a-uuid",
                                title = "",
                            ),
                        ),
                )
            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(invalidState)

            val result = service.exportData(mockUri)

            Assert.assertTrue(result.isFailure)
            Assert.assertEquals("validation", result.exceptionOrNull()!!.toChanceError().code)
            verify(exactly = 0) { contentResolver.openOutputStream(mockUri, "wt") }
        }

    @Test
    fun exportDataFailureDuringWrite() =
        runTest {
            val state = emptyState()
            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)

            val testFile = temporaryFolder.newFile("failure_test.json")
            val failingOutputStream =
                object : FileOutputStream(testFile) {
                    var bytesWritten = 0

                    override fun write(b: Int) {
                        if (bytesWritten > 10) throw IOException("Failure during write")
                        super.write(b)
                        bytesWritten++
                    }

                    override fun write(
                        b: ByteArray,
                        off: Int,
                        len: Int,
                    ) {
                        for (i in 0 until len) {
                            write(b[off + i].toInt())
                        }
                    }
                }
            every { contentResolver.openOutputStream(mockUri, "wt") } returns failingOutputStream

            val result = service.exportData(mockUri)

            Assert.assertTrue(result.isFailure)
            Assert.assertEquals("Failure during write", result.exceptionOrNull()!!.cause!!.message)
        }

    @Test
    fun exportDataOpenOutputStreamNull() =
        runTest {
            val state = emptyState()
            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)

            every { contentResolver.openOutputStream(mockUri, "wt") } returns null
            every { contentResolver.openOutputStream(mockUri, "w") } returns null

            val result = service.exportData(mockUri)
            Assert.assertTrue(result.isFailure)
            assertIs<IOException>(result.exceptionOrNull()!!.cause!!)
            Assert.assertTrue(
                result
                    .exceptionOrNull()!!
                    .cause!!
                    .message!!
                    .contains("Failed to open export destination"),
            )
        }

    @Test
    fun exportDataFallsBackToWriteModeWhenTruncateModeIsUnsupported() =
        runTest {
            val state = emptyState()
            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)

            val testFile = temporaryFolder.newFile("fallback-export.json")
            every { contentResolver.openOutputStream(mockUri, "wt") } throws FileNotFoundException("Unsupported mode: wt")
            every { contentResolver.openOutputStream(mockUri, "w") } returns FileOutputStream(testFile)

            val result = service.exportData(mockUri)

            Assert.assertTrue("Export failed: ${result.exceptionOrNull()}", result.isSuccess)
            verify(exactly = 1) { contentResolver.openOutputStream(mockUri, "w") }
            Assert.assertTrue(testFile.length() > 0)
        }

    @Test
    fun exportDataIgnoresNotifyChangeSecurityException() =
        runTest {
            val state = emptyState()
            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)

            val testFile = temporaryFolder.newFile("notify-export.json")
            every { contentResolver.openOutputStream(mockUri, "wt") } returns FileOutputStream(testFile)
            every { contentResolver.notifyChange(mockUri, null) } throws SecurityException("Denied")

            val result = service.exportData(mockUri)

            Assert.assertTrue("Export failed: ${result.exceptionOrNull()}", result.isSuccess)
            Assert.assertTrue(testFile.length() > 0)
        }

    @Test
    fun exportDataFailure() =
        runTest {
            val state = emptyState()
            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)

            every { contentResolver.openOutputStream(mockUri, "wt") } throws IOException("Disk full")

            val result = service.exportData(mockUri)
            Assert.assertTrue(result.isFailure)
            Assert.assertEquals("Disk full", result.exceptionOrNull()!!.cause!!.message)
        }

    @Test
    fun repositoryStateSnapshotExceedsCollectionLimit() {
        val tooManySets =
            List(RepositoryStateSnapshot.MAX_SETS + 1) {
                ChanceSet(uuid = "uuid-$it", title = "Set $it")
            }
        val exception =
            Assert.assertThrows(SnapshotLimitExceededException::class.java) {
                val snapshot = emptyState().copy(sets = tooManySets)
                Assert.assertNotNull(snapshot)
            }
        Assert.assertEquals("sets", exception.collectionName)
    }

    @Test
    fun importDataExceedsMaxSize() =
        runTest {
            val smallService =
                ImportExportService(repositoryStateStore, contentResolver, maxSize = 200L)
            val jsonHeader =
                "{\"version\":2,\"settings\":null,\"sets\":[],\"collections\":[],\"elements\":[],\"images\":[],\"locked\":[],\"plays\":[],\"collectionSets\":[]"
            val paddingSize = (300 - jsonHeader.length).coerceAtLeast(10)
            val padding = " ".repeat(paddingSize)
            val largeJson = "$jsonHeader$padding}"
            val largeInputStream = ByteArrayInputStream(largeJson.toByteArray())

            every { contentResolver.openInputStream(mockUri) } returns largeInputStream

            val result = smallService.importData(mockUri)
            Assert.assertTrue(result.isFailure)
            assertIs<IOException>(result.exceptionOrNull()!!.cause!!)
        }

    @Test
    fun importDataDecodedSnapshotExceedsExportLimit() =
        runTest {
            val state =
                emptyState().copy(
                    sets =
                        listOf(
                            ChanceSet(
                                uuid = "f47ac10b-58cc-4372-a567-0e02b2c3d479",
                                title =
                                    "A very long title that when pretty printed exceeds the small max size limit configured for this test service",
                            ),
                        ),
                )
            val json = JsonConfig.json.encodeToString(RepositoryStateSnapshot.serializer(), state)
            val smallService =
                ImportExportService(
                    repositoryStateStore,
                    contentResolver,
                    maxSize = json.length.toLong() - 20L,
                )

            val inputStream = ByteArrayInputStream(json.toByteArray())
            every { contentResolver.openInputStream(mockUri) } returns inputStream

            val result = smallService.importData(mockUri)
            Assert.assertTrue(result.isFailure)
            assertIs<IOException>(result.exceptionOrNull()!!.cause!!)
        }

    @Test
    fun nearLimitRoundTrip() =
        runTest {
            val state = emptyState()
            val json = JsonConfig.json.encodeToString(RepositoryStateSnapshot.serializer(), state)
            val limit = json.length.toLong() + 100L

            val smallService =
                ImportExportService(repositoryStateStore, contentResolver, maxSize = limit)
            val inputStream = ByteArrayInputStream(json.toByteArray())

            every { contentResolver.openInputStream(mockUri) } returns inputStream
            coEvery { repositoryStateStore.restoreRepositoryState(any()) } returns Result.success(Unit)

            val importResult = smallService.importData(mockUri)
            Assert.assertTrue("Import near limit should succeed", importResult.isSuccess)

            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)
            val testFile = temporaryFolder.newFile("near-limit-export.json")
            every { contentResolver.openOutputStream(mockUri, "wt") } returns FileOutputStream(testFile)

            val exportResult = smallService.exportData(mockUri)
            Assert.assertTrue("Export near limit should succeed", exportResult.isSuccess)
            Assert.assertTrue(testFile.exists())
        }

    @Test
    fun exportDataExceedsMaxSize() =
        runTest {
            val state = emptyState()
            val json = JsonConfig.json.encodeToString(RepositoryStateSnapshot.serializer(), state)
            val smallService =
                ImportExportService(
                    repositoryStateStore,
                    contentResolver,
                    maxSize = json.length.toLong() - 5L,
                )

            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)
            val testFile = temporaryFolder.newFile("exceeds-export.json")
            every { contentResolver.openOutputStream(mockUri, "wt") } returns FileOutputStream(testFile)

            val result = smallService.exportData(mockUri)
            Assert.assertTrue(result.isFailure)
            assertIs<IOException>(result.exceptionOrNull()!!.cause!!)
        }

    @Test
    fun exportDataExceedsMaxSizeLeavesExistingDestinationUnchanged() =
        runTest {
            val state = emptyState()
            val json = JsonConfig.json.encodeToString(RepositoryStateSnapshot.serializer(), state)
            val smallService =
                ImportExportService(
                    repositoryStateStore,
                    contentResolver,
                    maxSize = json.length.toLong() - 5L,
                )

            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)

            val existingFile = temporaryFolder.newFile("existing_destination.json")
            existingFile.writeText("initial pre-existing content")
            val initialContent = existingFile.readText()

            every { contentResolver.openOutputStream(mockUri, "wt") } answers { FileOutputStream(existingFile) }

            val result = smallService.exportData(mockUri)
            Assert.assertTrue(result.isFailure)
            assertIs<IOException>(result.exceptionOrNull()!!.cause!!)

            Assert.assertEquals(initialContent, existingFile.readText())
            verify(exactly = 0) { contentResolver.openOutputStream(mockUri, "wt") }
        }

    @Test
    fun exportImportSvgRoundTrip() =
        runTest {
            val image =
                Image(
                    uuid = "11111111-1111-1111-1111-111111111111",
                    svg = "<svg viewBox=\"0 0 100 100\"><circle cx=\"50\" cy=\"50\" r=\"40\"/></svg>",
                )
            val state = emptyState().copy(images = listOf(image))
            val json = JsonConfig.json.encodeToString(RepositoryStateSnapshot.serializer(), state)
            val inputStream = ByteArrayInputStream(json.toByteArray())

            every { contentResolver.openInputStream(mockUri) } returns inputStream
            coEvery { repositoryStateStore.restoreRepositoryState(any()) } returns Result.success(Unit)

            val importResult = service.importData(mockUri)
            Assert.assertTrue("Import round trip with SVG should succeed", importResult.isSuccess)

            coEvery { repositoryStateStore.getRepositoryState() } returns Result.success(state)
            val testFile = temporaryFolder.newFile("svg-roundtrip-export.json")
            every { contentResolver.openOutputStream(mockUri, "wt") } returns FileOutputStream(testFile)

            val exportResult = service.exportData(mockUri)
            Assert.assertTrue("Export round trip with SVG should succeed", exportResult.isSuccess)
            Assert.assertTrue(testFile.exists())
        }
}
