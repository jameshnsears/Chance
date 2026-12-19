package com.github.jameshnsears.chance.data.importexport

import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.testing.TimberRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import java.util.UUID

class PreviewImportIntegrationTest {
    @get:Rule
    val timberRule = TimberRule()

    @Test
    fun importInvalidSnapshotFails() =
        runTest {
            val components = RepositoryFactory.buildPreview()
            val repositoryStateStore = components.repositoryStateStore

            val duplicateUuid = UUID.randomUUID().toString()

            val invalidState =
                RepositoryStateSnapshot(
                    version = 1,
                    settings = null,
                    sets =
                        listOf(
                            ChanceSet(uuid = duplicateUuid, title = "Set 1"),
                            ChanceSet(uuid = duplicateUuid, title = "Set 2"),
                        ),
                    collections = emptyList(),
                    elements = emptyList(),
                    images = emptyList(),
                    lockedPlays = emptyList(),
                    plays = emptyList(),
                    collectionSets = emptyList(),
                )

            val result = repositoryStateStore.restoreRepositoryState(invalidState)

            Assert.assertTrue("Restoring invalid state should fail", result.isFailure)
            val error = result.exceptionOrNull()!!.toChanceError()
            Assert.assertTrue(
                "Failure should carry validation errors: $error",
                error.code == "validation",
            )
            Assert.assertTrue(
                "Exception should be a validation failure: ${error.throwable}",
                error.throwable is IllegalStateException,
            )
        }

    @Test
    fun importValidSnapshotSucceeds() =
        runTest {
            val components = RepositoryFactory.buildPreview()
            val repositoryStateStore = components.repositoryStateStore

            val validState =
                RepositoryStateSnapshot(
                    version = 1,
                    settings = null,
                    sets =
                        listOf(
                            ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1"),
                        ),
                    collections = emptyList(),
                    elements = emptyList(),
                    images = emptyList(),
                    lockedPlays = emptyList(),
                    plays = emptyList(),
                    collectionSets = emptyList(),
                )

            val result = repositoryStateStore.restoreRepositoryState(validState)

            Assert.assertTrue(
                "Restoring valid state should succeed: ${if (result.isFailure) result.exceptionOrNull()!!.cause!! else ""}",
                result.isSuccess,
            )
        }
}
