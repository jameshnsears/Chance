package com.github.jameshnsears.chance.data.repository

import android.content.Context
import android.util.Log
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.repository.SetRepository
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import timber.log.Timber

@OptIn(ExperimentalCoroutinesApi::class)
class RepositoryValidationLoggingTest {
    private val loggedMessages = mutableListOf<String>()

    private val tree =
        object : Timber.DebugTree() {
            override fun log(
                priority: Int,
                tag: String?,
                message: String,
                t: Throwable?,
            ) {
                if (priority == Log.WARN) {
                    loggedMessages.add(message)
                }
            }
        }

    @Before
    fun setup() {
        Timber.uprootAll()
        Timber.plant(tree)
    }

    @After
    fun tearDown() {
        Timber.uprootAll()
    }

    @Test
    fun storeSetWithInvalidTitleLogsWarning() =
        runTest {
            val repository = sqlRepository()
            val invalidSet =
                ChanceSet(
                    uuid = "f47ac10b-58cc-4372-a567-0e02b2c3d479",
                    title = "",
                )

            repository.store(invalidSet)
            advanceUntilIdle()

            assertTrue(
                "Expected warning log for set validation failure not found. Logs: $loggedMessages",
                loggedMessages.any { it.contains("Set validation failed for uuid=${invalidSet.uuid}") },
            )
        }

    private fun TestScope.sqlRepository(): SetRepository =
        RepositoryFactory
            .buildSqlDelight(
                mockk<Context>(relaxed = true),
                StandardTestDispatcher(testScheduler),
                database = TestDatabase.createInMemory(),
            ).setRepository
}
