package com.github.jameshnsears.chance.domain.usecase

import com.github.jameshnsears.chance.domain.flatMap
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.PlaySelectionData
import java.security.SecureRandom
import java.util.UUID

data class GeneratedPlayBatch(
    val plays: List<Play>,
    val discardedElementUuids: Set<String>,
    val discardCycleBySet: Map<String, Int>,
    val exhaustedSetTitles: Set<String>,
    val recycledSetTitlesByUuid: Map<String, String>,
)

private data class DiscardTracking(
    val discardedElementUuids: MutableSet<String>,
    val discardCycleBySet: MutableMap<String, Int>,
    val stoppedSetUuids: MutableSet<String> = mutableSetOf(),
    val exhaustedSetTitles: MutableSet<String> = linkedSetOf(),
    val recycledSetTitlesByUuid: MutableMap<String, String> = linkedMapOf(),
)

private class PlayGenerationState(
    val collectionSetsMap: Map<String, List<CollectionSet>>,
    val setsMap: Map<String, ChanceSet>,
    val elementsMap: Map<String, List<Element>>,
    val plays: MutableList<Play>,
    val epoch: Long,
    val discardTracking: DiscardTracking,
)

private data class TurnPlayPosition(
    val turnIndex: Int,
    val turns: Int,
    val collectionUuid: String?,
    val scoreAdjustment: Int,
)

class GeneratePlayUseCase(
    private val secureRandom: SecureRandom = SecureRandom(),
) {
    operator fun invoke(
        selectionData: PlaySelectionData,
        epoch: Long,
    ): Result<GeneratedPlayBatch> {
        val discardTracking =
            DiscardTracking(
                discardedElementUuids = selectionData.discardedElementUuids.toMutableSet(),
                discardCycleBySet = selectionData.discardCycleBySet.toMutableMap(),
            )
        val elementsMap = selectionData.elements.groupBy { it.setUuid }
        val setsMap = selectionData.sets.associateBy { it.uuid }
        val collectionSetsMap = selectionData.collectionSets.groupBy { it.collectionUuid }
        val plays = mutableListOf<Play>()
        val state =
            PlayGenerationState(
                collectionSetsMap = collectionSetsMap,
                setsMap = setsMap,
                elementsMap = elementsMap,
                plays = plays,
                epoch = epoch,
                discardTracking = discardTracking,
            )

        markDecommissionedSets(selectionData.sets, elementsMap, discardTracking)

        return generatePlaysForSelectedCollections(
            selectionData.collections.filter { it.selected },
            state,
        ).flatMap {
            generatePlaysForSelectedSets(
                selectionData.sets.filter { it.selected },
                state,
            )
        }.map {
            GeneratedPlayBatch(
                plays = plays,
                discardedElementUuids = discardTracking.discardedElementUuids,
                discardCycleBySet = discardTracking.discardCycleBySet,
                exhaustedSetTitles = discardTracking.exhaustedSetTitles,
                recycledSetTitlesByUuid = discardTracking.recycledSetTitlesByUuid,
            )
        }
    }

    private fun markDecommissionedSets(
        sets: List<ChanceSet>,
        elementsMap: Map<String, List<Element>>,
        discardTracking: DiscardTracking,
    ) {
        sets.forEach { chanceSet ->
            val elements = elementsMap[chanceSet.uuid].orEmpty()
            if (isDecommissionedSet(chanceSet, elements, discardTracking)) {
                discardTracking.stoppedSetUuids.add(chanceSet.uuid)
            }
        }
    }

    private fun generatePlaysForSelectedCollections(
        selectedCollections: List<ChanceCollection>,
        state: PlayGenerationState,
    ): Result<Unit> {
        for (collection in selectedCollections) {
            val result = generatePlaysForCollection(collection, state)
            if (result.isFailure) return result
        }
        return Result.success(Unit)
    }

    private fun generatePlaysForCollection(
        collection: ChanceCollection,
        state: PlayGenerationState,
    ): Result<Unit> {
        val collectionSets = state.collectionSetsMap[collection.uuid].orEmpty()
        validateCollectionPlayability(collectionSets, state)?.let { return it }

        val playCountBeforeCollection = state.plays.size
        var hasGeneratedSetWithElements = false

        for (collectionSet in collectionSets) {
            val chanceSet = state.setsMap[collectionSet.setUuid] ?: continue
            val elements = state.elementsMap[chanceSet.uuid].orEmpty()
            hasGeneratedSetWithElements = true
            generatePlaysForSet(
                state = state,
                chanceSet = chanceSet,
                elements = elements,
                collectionUuid = collection.uuid,
                instanceCount = collectionSet.instances,
            )
        }
        return if (state.plays.size == playCountBeforeCollection && !hasGeneratedSetWithElements) {
            Result.failure(IllegalStateException("No plays generated"))
        } else {
            Result.success(Unit)
        }
    }

    private fun generatePlaysForSelectedSets(
        selectedSets: List<ChanceSet>,
        state: PlayGenerationState,
    ): Result<Unit> {
        for (chanceSet in selectedSets) {
            val elements = state.elementsMap[chanceSet.uuid].orEmpty()
            if (elements.isEmpty()) {
                return Result.failure(IllegalStateException("No elements available"))
            }
            generatePlaysForSet(
                state = state,
                chanceSet = chanceSet,
                elements = elements,
                collectionUuid = null,
                instanceCount = 1,
            )
        }
        return Result.success(Unit)
    }

    private fun generatePlaysForSet(
        state: PlayGenerationState,
        chanceSet: ChanceSet,
        elements: List<Element>,
        collectionUuid: String?,
        instanceCount: Int,
    ) {
        val turns = maxOf(1, chanceSet.turns)
        repeat(maxOf(1, instanceCount)) {
            for (turnIndex in 0 until turns) {
                val element = selectElement(chanceSet, elements, state.discardTracking) ?: break
                val scoreAdjustment = if (turnIndex == turns - 1) chanceSet.modifyScoreValue ?: 0 else 0
                addExplodingPlays(
                    state = state,
                    chanceSet = chanceSet,
                    elements = elements,
                    firstElement = element,
                    turn = TurnPlayPosition(turnIndex, turns, collectionUuid, scoreAdjustment),
                )
            }
        }
    }

    private fun addExplodingPlays(
        state: PlayGenerationState,
        chanceSet: ChanceSet,
        elements: List<Element>,
        firstElement: Element,
        turn: TurnPlayPosition,
    ) {
        var element: Element? = firstElement
        var explodeIndex = 0
        val firstPlayIndex = state.plays.size

        while (element != null && explodeIndex <= MAX_SEQUENTIAL_EXPLOSIONS) {
            val currentElement = element
            state.plays.add(
                createPlay(
                    state = state,
                    element = currentElement,
                    turn = turn,
                    explodeIndex = explodeIndex,
                    discarded =
                        if (chanceSet.discard) {
                            state.discardTracking.discardCycleBySet.getOrPut(chanceSet.uuid) { 1 }
                        } else {
                            0
                        },
                ),
            )
            val setExhaustedAndStopped = recordDiscardedElement(chanceSet, currentElement, elements, state.discardTracking)
            if (setExhaustedAndStopped && turn.turnIndex < turn.turns - 1) {
                val adjustment = chanceSet.modifyScoreValue ?: 0
                val firstPlay = state.plays[firstPlayIndex]
                state.plays[firstPlayIndex] =
                    firstPlay.copy(
                        scoreAdjustment = firstPlay.scoreAdjustment + adjustment,
                        score = firstPlay.score + adjustment,
                    )
            }
            if (
                explodeIndex >= MAX_SEQUENTIAL_EXPLOSIONS ||
                !matchesExplodeRule(chanceSet, currentElement) ||
                chanceSet.uuid in state.discardTracking.stoppedSetUuids
            ) {
                element = null
            } else {
                element = selectElement(chanceSet, elements, state.discardTracking)
                explodeIndex++
            }
        }
    }

    private fun selectElement(
        chanceSet: ChanceSet,
        elements: List<Element>,
        discardTracking: DiscardTracking,
    ): Element? =
        when {
            !chanceSet.discard -> selectRandomElement(elements)
            chanceSet.uuid in discardTracking.stoppedSetUuids -> null
            else -> {
                val availableElements = elements.filterNot { it.uuid in discardTracking.discardedElementUuids }
                if (availableElements.isNotEmpty()) {
                    selectRandomElement(availableElements)
                } else if (chanceSet.recycle && elements.isNotEmpty() && chanceSet.uuid !in discardTracking.recycledSetTitlesByUuid) {
                    discardTracking.discardCycleBySet[chanceSet.uuid] =
                        (discardTracking.discardCycleBySet[chanceSet.uuid] ?: 0) + 1
                    discardTracking.discardedElementUuids.removeAll(elements.mapTo(mutableSetOf()) { it.uuid })
                    selectRandomElement(elements)
                } else {
                    null
                }
            }
        }

    private fun selectRandomElement(elements: List<Element>): Element? =
        if (elements.isEmpty()) {
            null
        } else {
            elements[secureRandom.nextInt(elements.size)]
        }

    private fun createPlay(
        state: PlayGenerationState,
        element: Element,
        turn: TurnPlayPosition,
        explodeIndex: Int,
        discarded: Int,
    ): Play {
        val scoreAdjustment = if (explodeIndex == 0) turn.scoreAdjustment else 0
        val calculatedScore = element.valueOverride + scoreAdjustment
        return Play(
            uuid = UUID.randomUUID().toString(),
            epoch = state.epoch,
            turnIndex = turn.turnIndex,
            explodeIndex = explodeIndex,
            scoreAdjustment = scoreAdjustment,
            score = calculatedScore,
            discarded = discarded,
            elementUuid = element.uuid,
            collectionUuid = turn.collectionUuid,
        )
    }

    private companion object {
        const val MAX_SEQUENTIAL_EXPLOSIONS = 5
    }
}

private fun validateCollectionPlayability(
    collectionSets: List<CollectionSet>,
    state: PlayGenerationState,
): Result<Unit>? {
    if (collectionSets.isEmpty()) {
        return Result.failure(IllegalStateException("No collection sets available"))
    }
    val hasSetWithNoElements =
        collectionSets
            .mapNotNull { state.setsMap[it.setUuid] }
            .any { state.elementsMap[it.uuid].isNullOrEmpty() }
    return if (hasSetWithNoElements) {
        Result.failure(IllegalStateException("No elements available"))
    } else {
        null
    }
}

private fun recordDiscardedElement(
    chanceSet: ChanceSet,
    element: Element,
    elements: List<Element>,
    discardTracking: DiscardTracking,
): Boolean {
    if (!chanceSet.discard) return false

    val elementUuids = elements.mapTo(mutableSetOf()) { it.uuid }
    discardTracking.discardedElementUuids.add(element.uuid)
    val allElementsDiscarded = elementUuids.all { it in discardTracking.discardedElementUuids }
    if (allElementsDiscarded) {
        if (chanceSet.recycle) {
            discardTracking.recycledSetTitlesByUuid[chanceSet.uuid] = chanceSet.title
        } else {
            discardTracking.exhaustedSetTitles.add(chanceSet.title)
            discardTracking.stoppedSetUuids.add(chanceSet.uuid)
        }
    }
    return allElementsDiscarded && !chanceSet.recycle
}

private fun isDecommissionedSet(
    chanceSet: ChanceSet,
    elements: List<Element>,
    discardTracking: DiscardTracking,
): Boolean = !(!chanceSet.discard || chanceSet.recycle || elements.isEmpty()) && elements.all { it.uuid in discardTracking.discardedElementUuids }

private fun matchesExplodeRule(
    chanceSet: ChanceSet,
    element: Element,
): Boolean =
    chanceSet.explode &&
        chanceSet.explodeValue?.let { targetValue ->
            when (chanceSet.explodeWhen) {
                "=" -> element.valueOverride == targetValue
                "<" -> element.valueOverride < targetValue
                ">" -> element.valueOverride > targetValue
                else -> false
            }
        } ?: false
