package com.github.jameshnsears.chance.domain.usecase

import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.PlaySelectionData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom
import java.util.UUID

class GeneratePlayUseCaseTest {
    private val useCase = GeneratePlayUseCase(IndexSecureRandom(0))

    @Test
    fun selectedSetExplosionsApplyScoreAdjustmentOnlyOnFinalTurnAndStopAtLimit() {
        val setUuid = uuid()
        val element = Element(uuid = uuid(), setUuid = setUuid, value = 2, valueOverride = 2)
        val set =
            ChanceSet(
                uuid = setUuid,
                title = "Exploding set",
                selected = true,
                turns = 2,
                explode = true,
                explodeWhen = ">",
                explodeValue = 0,
                modifyScoreValue = 4,
            )

        val generated = useCase(PlaySelectionData(sets = listOf(set), elements = listOf(element)), epoch = 42L).getOrThrow()

        assertEquals(12, generated.plays.size)
        assertEquals((0..5).toList(), generated.plays.filter { it.turnIndex == 0 }.map { it.explodeIndex })
        assertEquals((0..5).toList(), generated.plays.filter { it.turnIndex == 1 }.map { it.explodeIndex })
        assertEquals(4, generated.plays.single { it.turnIndex == 1 && it.explodeIndex == 0 }.scoreAdjustment)
        assertTrue(generated.plays.filterNot { it.turnIndex == 1 && it.explodeIndex == 0 }.all { it.scoreAdjustment == 0 })
    }

    @Test
    fun collectionInstancesAndTurnModifiersAreGeneratedPerInstance() {
        val collectionUuid = uuid()
        val setUuid = uuid()
        val collection =
            ChanceCollection(uuid = collectionUuid, name = "Collection", selected = true)
        val set = ChanceSet(uuid = setUuid, title = "Set", turns = 2, modifyScoreValue = 5)
        val element = Element(uuid = uuid(), setUuid = setUuid, value = 1, valueOverride = 4)
        val collectionSet = CollectionSet(collectionUuid = collectionUuid, setUuid = setUuid, instances = 2)

        val generated =
            useCase(
                PlaySelectionData(
                    collections = listOf(collection),
                    collectionSets = listOf(collectionSet),
                    sets = listOf(set),
                    elements = listOf(element),
                ),
                epoch = 42L,
            ).getOrThrow()

        assertEquals(4, generated.plays.size)
        assertTrue(generated.plays.all { it.collectionUuid == collectionUuid })
        assertEquals(2, generated.plays.count { it.turnIndex == 1 && it.scoreAdjustment == 5 && it.score == 9 })
        assertEquals(2, generated.plays.count { it.turnIndex == 0 && it.scoreAdjustment == 0 && it.score == 4 })
    }

    @Test
    fun discardSetStopsAfterEveryElementIsUsedAndReportsExhaustion() {
        val setUuid = uuid()
        val set = ChanceSet(uuid = setUuid, title = "Discard set", selected = true, turns = 3, discard = true, recycle = false)
        val elements =
            listOf(
                Element(uuid = uuid(), setUuid = setUuid, value = 1, valueOverride = 1),
                Element(uuid = uuid(), setUuid = setUuid, value = 2, valueOverride = 2),
            )

        val generated = useCase(PlaySelectionData(sets = listOf(set), elements = elements), epoch = 42L).getOrThrow()

        assertEquals(elements.map { it.uuid }.toSet(), generated.plays.map { it.elementUuid }.toSet())
        assertTrue(generated.plays.all { it.discarded == 1 })
        assertEquals(setOf(set.title), generated.exhaustedSetTitles)
        assertEquals(elements.map { it.uuid }.toSet(), generated.discardedElementUuids)
    }

    @Test
    fun discardSelectionUsesRandomIndexWithinAvailableElements() {
        val setUuid = uuid()
        val set = ChanceSet(uuid = setUuid, title = "Discard set", selected = true, discard = true)
        val elements =
            listOf(
                Element(uuid = uuid(), setUuid = setUuid, value = 1, valueOverride = 1),
                Element(uuid = uuid(), setUuid = setUuid, value = 2, valueOverride = 2),
                Element(uuid = uuid(), setUuid = setUuid, value = 3, valueOverride = 3),
            )
        val random = IndexSecureRandom(index = 1)

        val generated =
            GeneratePlayUseCase(random)(
                PlaySelectionData(
                    sets = listOf(set),
                    elements = elements,
                    discardedElementUuids = setOf(elements.first().uuid),
                ),
                epoch = 42L,
            ).getOrThrow()

        assertEquals(elements[2].uuid, generated.plays.single().elementUuid)
        assertEquals(listOf(2), random.requestedBounds)
    }

    @Test
    fun selectedCollectionWithoutSetInstancesReturnsFailure() {
        val collection = ChanceCollection(uuid = uuid(), name = "Empty collection", selected = true)

        val result = useCase(PlaySelectionData(collections = listOf(collection)), epoch = 42L)

        assertEquals("No collection sets available", result.exceptionOrNull()?.message)
    }

    private fun uuid(): String = UUID.randomUUID().toString()

    private class IndexSecureRandom(
        private val index: Int,
    ) : SecureRandom() {
        val requestedBounds = mutableListOf<Int>()

        override fun nextInt(bound: Int): Int {
            requestedBounds.add(bound)
            return index
        }
    }
}
