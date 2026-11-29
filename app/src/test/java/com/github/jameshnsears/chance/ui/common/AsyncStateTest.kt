package com.github.jameshnsears.chance.ui.common

import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.ChanceErrorException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AsyncStateTest {
    @Test
    fun `result flow maps loading success and structured failure to async state`() =
        runTest {
            val error = ChanceError.validation(emptyList())
            val states =
                flowOf(
                    Result.success(42),
                    Result.failure<Int>(ChanceErrorException(error)),
                ).asAsyncState().toList()

            assertEquals(AsyncState.Loading, states[0])
            assertEquals(AsyncState.Success(42), states[1])
            assertEquals(AsyncState.Error(error), states[2])
        }
}
