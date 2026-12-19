package com.github.jameshnsears.chance.data.repository.preview.datasource

import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.asRepositoryResult
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.suspendCancellableResult
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

internal class PreviewSetRepository(
    private val stateFlow: MutableStateFlow<PreviewRepositoryState>,
    private val repositoryStateStore: PreviewRepositoryStatePersistence,
) : SetRepository {
    override fun getSets(): Flow<Result<List<ChanceSet>>> =
        stateFlow
            .map { it.sets }
            .distinctUntilChanged()
            .map { sets ->
                sets.sortedWith(compareBy({ it.displayIndex }, { it.uuid }))
            }.asRepositoryResult()

    override fun getSetsWithImages(): Flow<Result<List<ChanceSetWithImages>>> =
        combine(
            stateFlow.map { it.sets }.distinctUntilChanged(),
            stateFlow.map { it.elements }.distinctUntilChanged(),
            stateFlow.map { it.images }.distinctUntilChanged(),
        ) { sets, elements, images ->
            sets
                .map { set ->
                    val setElements = elements.filter { it.setUuid == set.uuid }
                    val setImages =
                        setElements
                            .mapNotNull { element ->
                                images.find { it.uuid == element.imageUuid }
                            }.distinctBy { it.uuid }
                    ChanceSetWithImages(
                        chanceSet = set,
                        images = setImages,
                        elements = setElements,
                    )
                }.sortedWith(compareBy({ it.chanceSet.displayIndex }, { it.chanceSet.uuid }))
        }.asRepositoryResult()

    override suspend fun store(set: ChanceSet): Result<Unit> =
        validateAndRunResult(
            model = set,
            validator = Validator::validate,
            logMessagePrefix = "Set validation failed for uuid=${set.uuid}",
        ) {
            stateFlow.update { current ->
                val isNewSet = current.sets.none { it.uuid == set.uuid }
                val updatedSets =
                    current.sets
                        .map { existing ->
                            if (isNewSet && set.displayIndex == 0) {
                                existing.copy(displayIndex = existing.displayIndex + 1)
                            } else {
                                existing
                            }
                        }.filterNot { it.uuid == set.uuid } + set
                current.copy(sets = updatedSets)
            }
        }

    override suspend fun store(
        set: ChanceSet,
        elements: List<Element>,
    ): Result<Unit> {
        Validator.validate(set, elements)?.let { return it }

        return suspendCancellableResult("failed to store set and elements") {
            stateFlow.update { current ->
                val isNewSet = current.sets.none { it.uuid == set.uuid }
                val updatedSets =
                    current.sets
                        .map { existing ->
                            if (isNewSet && set.displayIndex == 0) {
                                existing.copy(displayIndex = existing.displayIndex + 1)
                            } else {
                                existing
                            }
                        }.filterNot { it.uuid == set.uuid } + set
                val otherElements = current.elements.filter { it.setUuid != set.uuid }
                val targetElementUuids = elements.map { it.uuid }.toSet()
                val deletedElementUuids = current.elements.filter { it.setUuid == set.uuid && it.uuid !in targetElementUuids }.map { it.uuid }
                val playUuids = current.plays.filter { deletedElementUuids.contains(it.elementUuid) }.map { it.uuid }

                current.copy(
                    sets = updatedSets,
                    elements = otherElements + elements,
                    plays = current.plays.filterNot { playUuids.contains(it.uuid) },
                    lockedPlays = current.lockedPlays.filterNot { playUuids.contains(it.playUuid) },
                )
            }
        }
    }

    override suspend fun delete(set: ChanceSet): Result<Unit> =
        suspendCancellableResult("failed to delete set") {
            stateFlow.update { current ->
                val remainingSets = current.sets.filterNot { it.uuid == set.uuid }
                val elementUuids = current.elements.filter { it.setUuid == set.uuid }.map { it.uuid }
                val playUuids = current.plays.filter { elementUuids.contains(it.elementUuid) }.map { it.uuid }

                if (remainingSets.isEmpty()) {
                    current.copy(
                        sets = emptyList(),
                        elements = emptyList(),
                        images = emptyList(),
                        collections = emptyList(),
                        collectionSets = emptyList(),
                        plays = emptyList(),
                        lockedPlays = emptyList(),
                    )
                } else {
                    val remainingElements = current.elements.filterNot { it.setUuid == set.uuid }
                    val referencedImageUuids = remainingElements.mapNotNull { it.imageUuid }.toSet()
                    val affectedCollectionUuids =
                        current.collectionSets
                            .filter { it.setUuid == set.uuid }
                            .map { it.collectionUuid }
                            .toSet()
                    val remainingCollectionSets = current.collectionSets.filterNot { it.setUuid == set.uuid }
                    val collectionsWithSets = remainingCollectionSets.map { it.collectionUuid }.toSet()
                    val deletedCollectionUuids =
                        current.collections
                            .filter { it.uuid in affectedCollectionUuids && it.uuid !in collectionsWithSets }
                            .map { it.uuid }
                            .toSet()
                    val collectionEpochsToDelete =
                        current.plays
                            .filter { it.collectionUuid in deletedCollectionUuids }
                            .map { it.epoch }
                            .toSet()
                    val deletedPlayUuids =
                        current.plays
                            .filter { it.epoch in collectionEpochsToDelete || it.uuid in playUuids }
                            .map { it.uuid }
                            .toSet()
                    current.copy(
                        sets = remainingSets,
                        elements = remainingElements,
                        images = current.images.filter { it.uuid in referencedImageUuids },
                        collections = current.collections.filterNot { it.uuid in deletedCollectionUuids },
                        collectionSets = remainingCollectionSets,
                        plays = current.plays.filterNot { it.uuid in deletedPlayUuids },
                        lockedPlays = current.lockedPlays.filterNot { it.playUuid in deletedPlayUuids },
                    )
                }
            }
        }

    override fun getElements(setUuid: String): Flow<Result<List<Element>>> = getElements(listOf(setUuid))

    override fun getElements(setUuids: List<String>): Flow<Result<List<Element>>> =
        stateFlow
            .map { it.elements }
            .distinctUntilChanged()
            .map { elements ->
                elements.filter { element -> element.setUuid in setUuids }.sortedBy { it.value }
            }.asRepositoryResult()

    override suspend fun store(element: Element): Result<Unit> =
        validateAndRunResult(
            model = element,
            validator = Validator::validate,
            logMessagePrefix = "Element validation failed for uuid=${element.uuid}",
        ) {
            stateFlow.update { current ->
                current.copy(elements = current.elements.filterNot { it.uuid == element.uuid } + element)
            }
        }

    override suspend fun delete(element: Element): Result<Unit> =
        suspendCancellableResult("failed to delete element") {
            stateFlow.update { current ->
                val remainingElements = current.elements.filterNot { it.uuid == element.uuid }
                val playUuids = current.plays.filter { it.elementUuid == element.uuid }.map { it.uuid }
                current.copy(
                    elements = remainingElements,
                    plays = current.plays.filterNot { playUuids.contains(it.uuid) },
                    lockedPlays = current.lockedPlays.filterNot { playUuids.contains(it.playUuid) },
                )
            }
        }

    override suspend fun updateSetPositions(sets: List<ChanceSet>): Result<Unit> =
        suspendCancellableResult("failed to update set positions") {
            val positions = sets.withIndex().associate { (index, set) -> set.uuid to index }
            stateFlow.update { current ->
                current.copy(
                    sets =
                        current.sets.map { existing ->
                            positions[existing.uuid]?.let { existing.copy(displayIndex = it) } ?: existing
                        },
                )
            }
        }

    override suspend fun clone(set: ChanceSet): Result<Unit> =
        suspendCancellableResult("failed to clone set") {
            stateFlow.update { current ->
                val newSetUuid = UUID.randomUUID().toString()
                val newTitle = "${set.title} ${LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SS"))}"
                val newDisplayIndex = set.displayIndex + 1
                val updatedSets =
                    current.sets.map { s ->
                        if (s.displayIndex > set.displayIndex) {
                            s.copy(displayIndex = s.displayIndex + 1)
                        } else {
                            s
                        }
                    } +
                        set.copy(
                            uuid = newSetUuid,
                            title = newTitle,
                            selected = false,
                            displayIndex = newDisplayIndex,
                        )

                val originalElements = current.elements.filter { it.setUuid == set.uuid }
                val newElements =
                    originalElements.map { e ->
                        e.copy(
                            uuid = UUID.randomUUID().toString(),
                            setUuid = newSetUuid,
                        )
                    }
                current.copy(
                    sets = updatedSets,
                    elements = current.elements + newElements,
                )
            }
        }

    override suspend fun reset(): Result<Unit> = repositoryStateStore.importInitialState()
}
