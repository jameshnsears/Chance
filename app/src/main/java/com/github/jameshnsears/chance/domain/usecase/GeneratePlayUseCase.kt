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

        markDecommissionedSets(selectionData.sets, elementsMap, discardTracking)

        return generatePlaysForSelectedCollections(
            selectionData.collections.filter { it.selected },
            collectionSetsMap,
            setsMap,
            elementsMap,
            plays,
            epoch,
            discardTracking,
        ).flatMap {
            generatePlaysForSelectedSets(
                selectionData.sets.filter { it.selected },
                elementsMap,
                plays,
                epoch,
                discardTracking,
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
        collectionSetsMap: Map<String, List<CollectionSet>>,
        setsMap: Map<String, ChanceSet>,
        elementsMap: Map<String, List<Element>>,
        plays: MutableList<Play>,
        epoch: Long,
        discardTracking: DiscardTracking,
    ): Result<Unit> {
        var failure: Exception? = null
        for (collection in selectedCollections) {
            val collectionSets = collectionSetsMap[collection.uuid].orEmpty()
            if (collectionSets.isEmpty()) {
                failure = IllegalStateException("No collection sets available")
                break
            }
            val playCountBeforeCollection = plays.size
            var hasGeneratedSetWithElements = false

            for ((_, configuredInstanceCount, setUuid) in collectionSets) {
                val chanceSet = setsMap[setUuid] ?: continue
                val elements = elementsMap[chanceSet.uuid]
                if (elements.isNullOrEmpty()) {
                    failure = IllegalStateException("No elements available")
                    break
                }

                hasGeneratedSetWithElements = true
                generatePlaysForSet(
                    plays,
                    chanceSet,
                    elements,
                    collection.uuid,
                    epoch,
                    configuredInstanceCount,
                    discardTracking,
                )
            }
            if (failure != null) break

            if (plays.size == playCountBeforeCollection && !hasGeneratedSetWithElements) {
                failure = IllegalStateException("No plays generated")
                break
            }
        }
        return failure?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    private fun generatePlaysForSelectedSets(
        selectedSets: List<ChanceSet>,
        elementsMap: Map<String, List<Element>>,
        plays: MutableList<Play>,
        epoch: Long,
        discardTracking: DiscardTracking,
    ): Result<Unit> {
        for (chanceSet in selectedSets) {
            val elements = elementsMap[chanceSet.uuid].orEmpty()
            if (elements.isEmpty()) {
                return Result.failure(IllegalStateException("No elements available"))
            }
            generatePlaysForSet(
                plays,
                chanceSet,
                elements,
                null,
                epoch,
                1,
                discardTracking,
            )
        }
        return Result.success(Unit)
    }

    private fun generatePlaysForSet(
        plays: MutableList<Play>,
        chanceSet: ChanceSet,
        elements: List<Element>,
        collectionUuid: String?,
        epoch: Long,
        instanceCount: Int,
        discardTracking: DiscardTracking,
    ) {
        val turns = maxOf(1, chanceSet.turns)
        repeat(maxOf(1, instanceCount)) {
            for (turnIndex in 0 until turns) {
                val element = selectElement(chanceSet, elements, discardTracking) ?: break
                val scoreAdjustment = if (turnIndex == turns - 1) chanceSet.modifyScoreValue ?: 0 else 0
                addExplodingPlays(
                    plays,
                    chanceSet,
                    elements,
                    element,
                    turnIndex,
                    turns,
                    collectionUuid,
                    epoch,
                    scoreAdjustment,
                    discardTracking,
                )
            }
        }
    }

    private fun addExplodingPlays(
        plays: MutableList<Play>,
        chanceSet: ChanceSet,
        elements: List<Element>,
        firstElement: Element,
        turnIndex: Int,
        turns: Int,
        collectionUuid: String?,
        epoch: Long,
        scoreAdjustment: Int,
        discardTracking: DiscardTracking,
    ) {
        var element: Element? = firstElement
        var explodeIndex = 0
        val firstPlayIndex = plays.size

        while (element != null && explodeIndex <= MAX_SEQUENTIAL_EXPLOSIONS) {
            val currentElement = element
            plays.add(
                createPlay(
                    currentElement,
                    turnIndex,
                    collectionUuid,
                    epoch,
                    if (explodeIndex == 0) scoreAdjustment else 0,
                    explodeIndex,
                    discarded =
                        if (chanceSet.discard) {
                            discardTracking.discardCycleBySet.getOrPut(chanceSet.uuid) { 1 }
                        } else {
                            0
                        },
                ),
            )
            val setExhaustedAndStopped = recordDiscardedElement(chanceSet, currentElement, elements, discardTracking)
            if (setExhaustedAndStopped && turnIndex < turns - 1) {
                val adjustment = chanceSet.modifyScoreValue ?: 0
                val firstPlay = plays[firstPlayIndex]
                plays[firstPlayIndex] =
                    firstPlay.copy(
                        scoreAdjustment = firstPlay.scoreAdjustment + adjustment,
                        score = firstPlay.score + adjustment,
                    )
            }
            if (
                explodeIndex >= MAX_SEQUENTIAL_EXPLOSIONS ||
                !matchesExplodeRule(chanceSet, currentElement) ||
                chanceSet.uuid in discardTracking.stoppedSetUuids
            ) {
                element = null
            } else {
                element = selectElement(chanceSet, elements, discardTracking)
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
        element: Element,
        turnIndex: Int,
        collectionUuid: String?,
        epoch: Long,
        scoreAdjustment: Int,
        explodeIndex: Int,
        discarded: Int = 0,
    ): Play {
        val calculatedScore = element.valueOverride + scoreAdjustment
        return Play(
            uuid = UUID.randomUUID().toString(),
            epoch = epoch,
            turnIndex = turnIndex,
            explodeIndex = explodeIndex,
            scoreAdjustment = scoreAdjustment,
            score = calculatedScore,
            discarded = discarded,
            elementUuid = element.uuid,
            collectionUuid = collectionUuid,
        )
    }

    private companion object {
        const val MAX_SEQUENTIAL_EXPLOSIONS = 5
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
): Boolean {
    if (!chanceSet.discard || chanceSet.recycle || elements.isEmpty()) return false
    return elements.all { it.uuid in discardTracking.discardedElementUuids }
}

private fun matchesExplodeRule(
    chanceSet: ChanceSet,
    element: Element,
): Boolean {
    if (!chanceSet.explode) return false
    return chanceSet.explodeValue?.let { targetValue ->
        when (chanceSet.explodeWhen) {
            "=" -> element.valueOverride == targetValue
            "<" -> element.valueOverride < targetValue
            ">" -> element.valueOverride > targetValue
            else -> false
        }
    } ?: false
}
