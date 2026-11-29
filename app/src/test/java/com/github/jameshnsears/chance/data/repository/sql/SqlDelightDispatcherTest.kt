package com.github.jameshnsears.chance.data.repository.sql

import android.content.Context
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.data.repository.TestDatabase
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightPlayRepository
import com.github.jameshnsears.chance.domain.model.ChanceSet
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID
import kotlin.coroutines.CoroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
class SqlDelightDispatcherTest {
    @Test
    fun readFlowsAndWritesUseSeparateDispatchers() =
        runTest {
            val dispatchedTo = mutableListOf<String>()
            val readDispatcher = RecordingDispatcher("read", StandardTestDispatcher(testScheduler), dispatchedTo)
            val writeDispatcher = RecordingDispatcher("write", StandardTestDispatcher(testScheduler), dispatchedTo)
            val repository =
                SqlDelightPlayRepository(
                    TestDatabase.createInMemory(),
                    readDispatcher,
                    writeDispatcher,
                )

            val writeJob =
                launch {
                    assertTrue(repository.clear().isSuccess)
                }
            advanceUntilIdle()
            writeJob.join()
            assertTrue("writes should use the write dispatcher", "write" in dispatchedTo)

            dispatchedTo.clear()
            val readJob = launch { repository.getPlays().first() }
            advanceUntilIdle()
            readJob.join()
            assertTrue("query flows should use the read dispatcher", "read" in dispatchedTo)
            assertFalse("query flows should not use the write dispatcher", "write" in dispatchedTo)
        }

    @Test
    fun databaseReadsAndWritesShareDatabaseDispatcher() =
        runTest {
            val callerDispatcher = StandardTestDispatcher(testScheduler)
            val dispatchedTo = mutableListOf<String>()
            val dbDispatcher = RecordingDispatcher("database", StandardTestDispatcher(testScheduler), dispatchedTo)

            val components =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    dbDispatcher,
                    database = TestDatabase.createInMemory(),
                )

            val setUuid = UUID.randomUUID().toString()
            val set = ChanceSet(uuid = setUuid, title = "Test Set")

            val job =
                launch(callerDispatcher) {
                    val result = components.setRepository.store(set)
                    assertTrue(result.isSuccess)
                }

            advanceUntilIdle()
            job.join()
            assertTrue("writes should use the database dispatcher", "database" in dispatchedTo)

            dispatchedTo.clear()
            val setsResult = components.setRepository.getSets().first()
            assertTrue("query flows should use the database dispatcher", "database" in dispatchedTo)

            assertTrue(setsResult.isSuccess)
            val sets = setsResult.getOrThrow()
            assertEquals(1, sets.size)
            assertEquals(setUuid, sets[0].uuid)
        }

    private class RecordingDispatcher(
        private val name: String,
        private val delegate: CoroutineDispatcher,
        private val dispatchedTo: MutableList<String>,
    ) : CoroutineDispatcher() {
        override fun dispatch(
            context: CoroutineContext,
            block: Runnable,
        ) {
            dispatchedTo += name
            delegate.dispatch(context, block)
        }
    }
}
