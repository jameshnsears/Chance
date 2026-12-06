package com.github.jameshnsears.chance.data.repository

import android.content.Context
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightSetRepository
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class SetRepositoryParityTest {
    @Test
    fun deletingLastSetFromCollectionRemovesEmptyCollectionInBothRepositories() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val sqlComponents =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    dispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val components = listOf(sqlComponents, RepositoryFactory.buildPreview())
            val setToDelete = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Delete me")
            val remainingSet = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Keep me")
            val collection = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Temporary collection")
            val collectionSet =
                CollectionSet(
                    collectionUuid = collection.uuid,
                    setUuid = setToDelete.uuid,
                    instances = 1,
                )

            components.forEach { repository ->
                repository.setRepository.store(setToDelete).getOrThrow()
                repository.setRepository.store(remainingSet).getOrThrow()
                repository.collectionRepository.store(collection, listOf(collectionSet)).getOrThrow()
                repository.setRepository.delete(setToDelete).getOrThrow()
            }
            advanceUntilIdle()

            components.forEach { repository ->
                assertTrue(
                    repository.collectionRepository
                        .getCollections()
                        .first()
                        .getOrThrow()
                        .isEmpty(),
                )
                assertTrue(
                    repository.collectionRepository
                        .getCollectionSets()
                        .first()
                        .getOrThrow()
                        .isEmpty(),
                )
                assertEquals(
                    listOf(remainingSet),
                    repository.setRepository
                        .getSets()
                        .first()
                        .getOrThrow(),
                )
            }
        }

    @Test
    fun cloningSetMatchesPreviewRepositoryBehavior() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val sqlRepository =
                SqlDelightSetRepository(
                    mockk<Context>(relaxed = true),
                    TestDatabase.createInMemory(),
                    mockk(relaxed = true),
                    dispatcher,
                )
            val previewRepository = RepositoryFactory.buildPreview().setRepository
            val repositories = listOf(sqlRepository, previewRepository)
            val sets =
                listOf(
                    ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 0", displayIndex = 0),
                    ChanceSet(
                        uuid = UUID.randomUUID().toString(),
                        title = "Set 1",
                        selected = true,
                        displayIndex = 1,
                    ),
                    ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2", displayIndex = 2),
                )
            val element =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = sets[1].uuid,
                    value = 2,
                    description = "Middle set element",
                    valueOverride = 3,
                )

            repositories.forEach { repository ->
                sets.forEach { repository.store(it) }
                repository.store(element)
            }
            advanceUntilIdle()

            repositories.forEach { repository ->
                assertEquals(Result.success(Unit), repository.clone(sets[1]))
            }
            advanceUntilIdle()

            val clonedSetsByRepository =
                repositories.map { repository ->
                    repository.getSets().first().getOrThrow()
                }
            val sqlSets = clonedSetsByRepository[0]
            val previewSets = clonedSetsByRepository[1]
            assertEquals(sqlSets.map { it.displayIndex }, previewSets.map { it.displayIndex })
            assertEquals(listOf(0, 1, 2, 3), sqlSets.map { it.displayIndex })

            val sqlClone = sqlSets.single { it.uuid !in sets.map(ChanceSet::uuid) }
            val previewClone = previewSets.single { it.uuid !in sets.map(ChanceSet::uuid) }
            assertEquals(
                sqlClone.copy(uuid = "clone", title = "Set 1 <time>"),
                previewClone.copy(uuid = "clone", title = "Set 1 <time>"),
            )
            assertFalse(sqlClone.selected)
            assertFalse(previewClone.selected)
            assertTrue(sqlClone.title.matches(Regex("""Set 1 \d{2}:\d{2}:\d{2}\.\d{2}""")))
            assertTrue(previewClone.title.matches(Regex("""Set 1 \d{2}:\d{2}:\d{2}\.\d{2}""")))

            val clonedElementsByRepository =
                repositories.zip(listOf(sqlClone, previewClone)).map { (repository, clone) ->
                    repository.getElements(clone.uuid).first().getOrThrow()
                }
            assertEquals(1, clonedElementsByRepository[0].size)
            assertEquals(
                clonedElementsByRepository[0].single().copy(uuid = "element", setUuid = "clone"),
                clonedElementsByRepository[1].single().copy(uuid = "element", setUuid = "clone"),
            )
            assertFalse(clonedElementsByRepository[0].single().uuid == element.uuid)
            assertFalse(clonedElementsByRepository[1].single().uuid == element.uuid)
        }
}
