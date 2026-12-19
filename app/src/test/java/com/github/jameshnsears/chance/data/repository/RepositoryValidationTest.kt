package com.github.jameshnsears.chance.data.repository

import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.repository.SetRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RepositoryValidationTest {
    @Test
    fun storeSetInPreviewRepositoryFails() =
        runTest {
            val repository = previewRepository()
            val invalidSet =
                ChanceSet(
                    uuid = "f47ac10b-58cc-4372-a567-0e02b2c3d479",
                    title = "",
                )

            val result = repository.store(invalidSet)
            advanceUntilIdle()

            assertTrue(result.isFailure)
        }

    @Test
    fun sharedPreflightSetErrorPrecedenceAndFirstInvalidElement() {
        val validSet =
            ChanceSet(
                uuid = "f47ac10b-58cc-4372-a567-0e02b2c3d479",
                title = "Valid Set",
                turns = 10,
                displayIndex = 0,
            )
        val invalidSet = validSet.copy(title = "")

        val validElement =
            Element(
                uuid = "e47ac10b-58cc-4372-a567-0e02b2c3d479",
                setUuid = validSet.uuid,
                value = 6,
                valueOverride = 1,
            )
        val firstInvalidElement = validElement.copy(uuid = "not-a-uuid", value = 6)
        val secondInvalidElement = validElement.copy(uuid = "e47ac10b-58cc-4372-a567-0e02b2c3d479", value = -1)

        val result1 = Validator.validate(invalidSet, listOf(firstInvalidElement))
        assertTrue(result1!!.isFailure)
        assertTrue(
            result1
                .exceptionOrNull()!!
                .toChanceError()
                .validationErrors
                .any { it.key.contains("set") || it.key.contains("title") },
        )

        val result2 = Validator.validate(validSet, listOf(validElement, firstInvalidElement, secondInvalidElement))
        assertTrue(result2!!.isFailure)
        assertTrue(
            result2
                .exceptionOrNull()!!
                .toChanceError()
                .validationErrors
                .any { it.key.contains("uuid") },
        )

        val result3 = Validator.validate(validSet, listOf(validElement))
        assertNull(result3)
    }

    private fun previewRepository(): SetRepository =
        RepositoryFactory
            .buildPreview()
            .setRepository
}
