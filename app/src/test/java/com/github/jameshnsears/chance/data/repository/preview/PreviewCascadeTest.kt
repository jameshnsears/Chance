package com.github.jameshnsears.chance.data.repository.preview

import com.github.jameshnsears.chance.data.repository.ChanceRepository
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.Play
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class PreviewCascadeTest {
    @Test
    fun deletingCollectionDeletesAllPlaysForItsEpochs() =
        runTest {
            val components = RepositoryFactory.buildPreview()
            val set = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set")
            val element =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set.uuid,
                    value = 1,
                    valueOverride = 0,
                )
            val collection1 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 1")
            val collection2 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 2")
            val play1 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 1000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 5,
                    elementUuid = element.uuid,
                    collectionUuid = collection1.uuid,
                )
            val play2 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 1000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 6,
                    elementUuid = element.uuid,
                    collectionUuid = collection2.uuid,
                )
            val play3 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 2000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 7,
                    elementUuid = element.uuid,
                    collectionUuid = collection2.uuid,
                )
            val play4 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 1000L,
                    turnIndex = 1,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 8,
                    elementUuid = element.uuid,
                    collectionUuid = null,
                )

            components.setRepository.store(set)
            components.setRepository.store(element)
            components.collectionRepository.store(collection1)
            components.collectionRepository.store(collection2)
            components.playRepository.store(play1)
            components.playRepository.store(play2)
            components.playRepository.store(play3)
            components.playRepository.store(play4)
            advanceUntilIdle()

            assertEquals(Result.success(Unit), components.collectionRepository.delete(collection1))
            advanceUntilIdle()

            val remainingCollections =
                components.collectionRepository
                    .getCollections()
                    .first()
                    .getOrThrow()
            val remainingPlays =
                components.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertEquals(listOf(collection2), remainingCollections)
            assertEquals(listOf(play3), remainingPlays)
        }

    @Test
    fun deleteSetCascadesToElements() =
        runTest {
            val components = RepositoryFactory.buildPreview()
            val setUuid = UUID.randomUUID().toString()
            val set = ChanceSet(uuid = setUuid, title = "Set")
            val element =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = setUuid,
                    value = 1,
                    valueOverride = 0,
                )

            val storeSetResult = components.setRepository.store(set)
            storeSetResult.getOrThrow()

            val storeElementResult = components.setRepository.store(element)
            storeElementResult.getOrThrow()

            advanceUntilIdle()

            val initialElementsResult = components.setRepository.getElements(set.uuid).first()
            initialElementsResult.getOrThrow()
            assertEquals(1, initialElementsResult.getOrThrow().size)

            components.setRepository.delete(set)
            advanceUntilIdle()

            val finalElementsResult = components.setRepository.getElements(set.uuid).first()
            finalElementsResult.getOrThrow()
            assertTrue(finalElementsResult.getOrThrow().isEmpty())
        }

    @Test
    fun deleteAllSetsCascadesToCollectionsAndPlays() =
        runTest {
            val components = RepositoryFactory.buildPreview()

            val set1 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
            val set2 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2")

            val element1 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set1.uuid,
                    value = 1,
                    valueOverride = 0,
                )
            val element2 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set2.uuid,
                    value = 2,
                    valueOverride = 0,
                )

            val collection1 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 1")
            val collection2 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 2")

            val play1 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 1000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 5,
                    elementUuid = element1.uuid,
                    collectionUuid = collection1.uuid,
                )
            val play2 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 2000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 6,
                    elementUuid = element2.uuid,
                    collectionUuid = collection2.uuid,
                )

            components.setRepository.store(set1)
            components.setRepository.store(set2)
            components.setRepository.store(element1)
            components.setRepository.store(element2)
            components.collectionRepository.store(collection1)
            components.collectionRepository.store(collection2)
            components.playRepository.store(play1)
            components.playRepository.store(play2)
            advanceUntilIdle()

            val initialSets =
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
            val initialCollections =
                components.collectionRepository
                    .getCollections()
                    .first()
                    .getOrThrow()
            val initialPlays =
                components.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertEquals(2, initialSets.size)
            assertEquals(2, initialCollections.size)
            assertEquals(2, initialPlays.size)

            components.setRepository.delete(set1)
            advanceUntilIdle()

            val afterFirstDeleteSets =
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
            val afterFirstDeleteCollections =
                components.collectionRepository
                    .getCollections()
                    .first()
                    .getOrThrow()
            val afterFirstDeletePlays =
                components.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertEquals(1, afterFirstDeleteSets.size)
            assertEquals(2, afterFirstDeleteCollections.size)
            assertEquals(1, afterFirstDeletePlays.size)

            components.setRepository.delete(set2)
            advanceUntilIdle()

            val finalSets =
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
            val finalCollections =
                components.collectionRepository
                    .getCollections()
                    .first()
                    .getOrThrow()
            val finalPlays =
                components.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertTrue(finalSets.isEmpty())
            assertTrue(finalCollections.isEmpty())
            assertTrue(finalPlays.isEmpty())
        }

    @Test
    fun deleteAllSetsEmptiesEntireDatabase() =
        runTest {
            val components = RepositoryFactory.buildPreview()
            val set = populatePreviewTestData(components)

            components.setRepository.delete(set)
            advanceUntilIdle()

            val finalSets =
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
            val finalElements =
                components.setRepository
                    .getElements(set.uuid)
                    .first()
                    .getOrThrow()
            val finalCollections =
                components.collectionRepository
                    .getCollections()
                    .first()
                    .getOrThrow()
            val finalPlays =
                components.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()

            assertTrue(finalSets.isEmpty())
            assertTrue(finalElements.isEmpty())
            assertTrue(finalCollections.isEmpty())
            assertTrue(finalPlays.isEmpty())
        }

    @Test
    fun deleteSetRemovesOnlyItsImages() =
        runTest {
            val components = RepositoryFactory.buildPreview()
            val set1 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
            val set2 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2")
            val image1 = Image(uuid = UUID.randomUUID().toString(), svg = "<svg id='1'/>")
            val image2 = Image(uuid = UUID.randomUUID().toString(), svg = "<svg id='2'/>")
            val element1 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set1.uuid,
                    value = 1,
                    imageUuid = image1.uuid,
                    valueOverride = 0,
                )
            val element2 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set2.uuid,
                    value = 2,
                    imageUuid = image2.uuid,
                    valueOverride = 0,
                )

            components.setRepository.store(set1)
            components.setRepository.store(set2)
            components.imageRepository.store(image1)
            components.imageRepository.store(image2)
            components.setRepository.store(element1)
            components.setRepository.store(element2)
            advanceUntilIdle()

            val before = components.repositoryStateStore.getRepositoryState().getOrThrow()
            assertEquals(2, before.images.size)

            components.setRepository.delete(set1)
            advanceUntilIdle()

            val after = components.repositoryStateStore.getRepositoryState().getOrThrow()
            assertEquals(1, after.sets.size)
            assertEquals(listOf(image2.uuid), after.images.map { it.uuid })
        }

    @Test
    fun staleReorderAfterDeleteDoesNotResurrectSet() =
        runTest {
            val components = RepositoryFactory.buildPreview()
            val set1 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1", displayIndex = 0)
            val set2 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2", displayIndex = 1)

            components.setRepository.store(set1)
            components.setRepository.store(set2)
            advanceUntilIdle()

            val staleSnapshot =
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()

            components.setRepository.delete(set1)
            advanceUntilIdle()

            components.setRepository.updateSetPositions(staleSnapshot)
            advanceUntilIdle()

            val sets =
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
            assertEquals(1, sets.size)
            assertEquals(set2.uuid, sets.single().uuid)
        }

    private suspend fun TestScope.populatePreviewTestData(components: ChanceRepository): ChanceSet {
        val set = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
        val image = Image(uuid = UUID.randomUUID().toString(), svg = "<svg/>")
        val element =
            Element(
                uuid = UUID.randomUUID().toString(),
                setUuid = set.uuid,
                value = 1,
                imageUuid = image.uuid,
                valueOverride = 0,
            )
        val collection = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 1")
        val play =
            Play(
                uuid = UUID.randomUUID().toString(),
                epoch = 1000L,
                turnIndex = 0,
                explodeIndex = 0,
                scoreAdjustment = 0,
                score = 5,
                elementUuid = element.uuid,
                collectionUuid = collection.uuid,
            )

        components.setRepository.store(set)
        components.imageRepository.store(image)
        components.setRepository.store(element)
        components.collectionRepository.store(collection)
        components.playRepository.store(play)
        advanceUntilIdle()
        return set
    }
}
