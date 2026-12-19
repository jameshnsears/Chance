package com.github.jameshnsears.chance.data.importexport

import android.content.ContentResolver
import android.net.Uri
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.github.jameshnsears.chance.data.repository.applyPragmas
import com.github.jameshnsears.chance.data.repository.sql.buildDatabaseWithAdapters
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.model.ChanceSet
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class ImportFailureFixturesTest {
    private val contentResolver = mockk<ContentResolver>(relaxed = true)
    private val uri = mockk<Uri>()

    @Test
    fun malformedJsonFixtureReportsJsonParseFailure() =
        runTest {
            val result = importFixture("malformed.json", mockk<RepositoryStateStore>())

            assertEquals("json_parse", result.exceptionOrNull()!!.toChanceError().code)
        }

    @Test
    fun unsupportedVersionFixtureReportsVersionFailure() =
        runTest {
            val result = importFixture("unsupported-version.json", mockk<RepositoryStateStore>())

            assertEquals("import_version", result.exceptionOrNull()!!.toChanceError().code)
        }

    @Test
    fun invalidSnapshotFixtureReportsValidationFailure() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val store = createStore(dispatcher)
            val result = importFixture("validation-failure.json", store)

            assertEquals("validation", result.exceptionOrNull()!!.toChanceError().code)
        }

    @Test
    fun duplicateSetUuidFixtureReportsValidationFailure() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val store = createStore(dispatcher)
            val result = importFixture("duplicate-set-uuid.json", store)

            assertEquals("validation", result.exceptionOrNull()!!.toChanceError().code)
        }

    @Test
    fun orphanedElementFixtureReportsValidationFailure() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val store = createStore(dispatcher)
            val result = importFixture("orphaned-element.json", store)

            assertEquals("validation", result.exceptionOrNull()!!.toChanceError().code)
        }

    @Test
    fun collectionWithoutLinkedSetsFixtureReportsValidationFailure() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val store = createStore(dispatcher)
            val result = importFixture("collection-without-linked-sets.json", store)

            assertEquals("validation", result.exceptionOrNull()!!.toChanceError().code)
        }

    @Test
    fun editedSettingsAndSetFixtureReportsValidationFailure() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val store = createStore(dispatcher)
            val result = importFixture("edited-settings-and-set.json", store)

            assertEquals("validation", result.exceptionOrNull()!!.toChanceError().code)
        }

    @Test
    fun snapshotCountLimitIsRejectedBeforeDatabaseRestore() =
        runTest {
            val store = mockk<RepositoryStateStore>()
            val setJson = """{"uuid":"11111111-1111-1111-1111-111111111111","title":"Fixture"}"""
            val sets = List(RepositoryStateSnapshot.MAX_SETS + 1) { setJson }.joinToString(",")
            val result =
                importJson(
                    """{"version":1,"sets":[$sets]}""",
                    store,
                )

            assertEquals("import_limit", result.exceptionOrNull()!!.toChanceError().code)
            coVerify(exactly = 0) { store.restoreRepositoryState(any()) }
        }

    @Test
    fun persistenceFailureFixtureReportsSaveFailureAndKeepsExistingState() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            ChanceDatabase.Schema.create(driver)
            driver.applyPragmas()
            driver.execute(
                null,
                """
                CREATE TRIGGER reject_test_snapshot
                BEFORE INSERT ON ChanceSet
                WHEN NEW.title = 'force-persistence-failure'
                BEGIN
                    SELECT RAISE(ABORT, 'forced persistence failure');
                END
                """.trimIndent(),
                0,
            )
            val database = buildDatabaseWithAdapters(driver)
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val store = SqlRepositoryStateStore(database, dispatcher)
            val existing =
                RepositoryStateSnapshot(
                    sets =
                        listOf(
                            ChanceSet(
                                uuid = "33333333-3333-3333-3333-333333333333",
                                title = "Existing user set",
                            ),
                        ),
                )
            assertTrue(store.restoreRepositoryState(existing).isSuccess)

            val result = importFixture("persistence-failure.json", store)
            val persistedState = store.getRepositoryState().getOrThrow()

            assertEquals("import_persistence", result.exceptionOrNull()!!.toChanceError().code)
            assertEquals(existing.sets, persistedState.sets)
        }

    private suspend fun TestScope.importFixture(
        fixtureName: String,
        store: RepositoryStateStore,
    ): Result<Unit> {
        val input =
            checkNotNull(javaClass.classLoader?.getResourceAsStream("import-fixtures/$fixtureName"))
                .use { it.readBytes().decodeToString() }

        return importJson(input, store)
    }

    private suspend fun TestScope.importJson(
        json: String,
        store: RepositoryStateStore,
    ): Result<Unit> {
        every { contentResolver.openInputStream(uri) } returns ByteArrayInputStream(json.toByteArray())
        return ImportExportService(store, contentResolver, UnconfinedTestDispatcher(testScheduler)).importData(uri)
    }

    private fun createStore(dispatcher: CoroutineDispatcher): SqlRepositoryStateStore {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        ChanceDatabase.Schema.create(driver)
        driver.applyPragmas()
        return SqlRepositoryStateStore(buildDatabaseWithAdapters(driver), dispatcher)
    }
}
