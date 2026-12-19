package com.github.jameshnsears.chance.domain

import com.github.jameshnsears.chance.domain.error.toChanceError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.test.assertFailsWith

class ResultFlowTest {
    @Test
    fun `asRepositoryResult rethrows CancellationException instead of emitting a failure`() =
        runTest {
            val cancellation = CancellationException("Flow cancelled")
            val testFlow =
                flow<Int> {
                    throw cancellation
                }

            assertFailsWith<CancellationException> {
                testFlow.asRepositoryResult().collect { }
            }
        }

    @Test
    fun `asRepositoryResult emits a failure for non-cancellation exceptions`() =
        runTest {
            val testException = IllegalStateException("Invalid state")
            val testFlow =
                flow<Int> {
                    throw testException
                }

            var emittedFailure: Throwable? = null
            testFlow.asRepositoryResult().collect { result ->
                emittedFailure = result.exceptionOrNull()
            }

            assertEquals("system", emittedFailure!!.toChanceError().code)
        }

    @Test
    fun `suspendCancellableResult rethrows CancellationException instead of returning a failure`() =
        runTest {
            val cancellation = CancellationException("Coroutines cancelled")

            assertFailsWith<CancellationException> {
                suspendCancellableResult {
                    throw cancellation
                }
            }
        }
}
