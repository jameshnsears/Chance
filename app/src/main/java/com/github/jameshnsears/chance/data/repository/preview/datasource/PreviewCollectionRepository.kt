package com.github.jameshnsears.chance.data.repository.preview.datasource

import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.asRepositoryResult
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.suspendCancellableResult
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

internal class PreviewCollectionRepository(
    private val stateFlow: MutableStateFlow<PreviewRepositoryState>,
) : CollectionRepository {
    override fun getCollections(): Flow<Result<List<ChanceCollection>>> =
        stateFlow
            .map { it.collections }
            .distinctUntilChanged()
            .map { collections ->
                collections.sortedWith(compareBy({ it.displayIndex }, { it.uuid }))
            }.asRepositoryResult()

    override suspend fun store(collection: ChanceCollection): Result<Unit> =
        validateAndRunResult(
            model = collection,
            validator = Validator::validate,
            logMessagePrefix = "Collection validation failed for uuid=${collection.uuid}",
        ) {
            stateFlow.update { current ->
                val isNewCollection = current.collections.none { it.uuid == collection.uuid }
                val updatedCollections =
                    current.collections
                        .map { existing ->
                            if (isNewCollection && collection.displayIndex == 0) {
                                existing.copy(displayIndex = existing.displayIndex + 1)
                            } else {
                                existing
                            }
                        }.filterNot { it.uuid == collection.uuid } + collection
                current.copy(collections = updatedCollections)
            }
        }

    override suspend fun store(
        collection: ChanceCollection,
        collectionSets: List<CollectionSet>,
    ): Result<Unit> {
        Validator.validate(collection, collectionSets)?.let { return it }

        return suspendCancellableResult("failed to store collection and collectionSets") {
            stateFlow.update { current ->
                val isNewCollection = current.collections.none { it.uuid == collection.uuid }
                val updatedCollections =
                    current.collections
                        .map { existing ->
                            if (isNewCollection && collection.displayIndex == 0) {
                                existing.copy(displayIndex = existing.displayIndex + 1)
                            } else {
                                existing
                            }
                        }.filterNot { it.uuid == collection.uuid } + collection
                val otherCollectionSets = current.collectionSets.filterNot { it.collectionUuid == collection.uuid }
                current.copy(
                    collections = updatedCollections,
                    collectionSets = otherCollectionSets + collectionSets,
                )
            }
        }
    }

    override suspend fun delete(collection: ChanceCollection): Result<Unit> =
        suspendCancellableResult("failed to delete collection") {
            stateFlow.update { current ->
                val epochsToDelete =
                    current.plays
                        .filter { it.collectionUuid == collection.uuid }
                        .map { it.epoch }
                        .toSet()
                current.copy(
                    collections = current.collections.filterNot { it.uuid == collection.uuid },
                    collectionSets = current.collectionSets.filterNot { it.collectionUuid == collection.uuid },
                    plays = current.plays.filterNot { it.epoch in epochsToDelete },
                )
            }
        }

    override suspend fun updateCollectionPositions(collections: List<ChanceCollection>): Result<Unit> =
        suspendCancellableResult("failed to update collection positions") {
            val positions = collections.withIndex().associate { (index, collection) -> collection.uuid to index }
            stateFlow.update { current ->
                current.copy(
                    collections =
                        current.collections.map { existing ->
                            positions[existing.uuid]?.let { existing.copy(displayIndex = it) } ?: existing
                        },
                )
            }
        }

    override suspend fun clone(collection: ChanceCollection): Result<Unit> =
        suspendCancellableResult("failed to clone collection") {
            stateFlow.update { current ->
                val newCollectionUuid = UUID.randomUUID().toString()
                val newName = "${collection.name} ${LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SS"))}"
                val newDisplayIndex = collection.displayIndex + 1
                val updatedCollections =
                    current.collections.map { c ->
                        if (c.displayIndex > collection.displayIndex) {
                            c.copy(displayIndex = c.displayIndex + 1)
                        } else {
                            c
                        }
                    } +
                        collection.copy(
                            uuid = newCollectionUuid,
                            name = newName,
                            selected = false,
                            displayIndex = newDisplayIndex,
                        )

                val originalCollectionSets = current.collectionSets.filter { it.collectionUuid == collection.uuid }
                val newCollectionSets =
                    originalCollectionSets.map { cs ->
                        cs.copy(collectionUuid = newCollectionUuid)
                    }
                current.copy(
                    collections = updatedCollections,
                    collectionSets = current.collectionSets + newCollectionSets,
                )
            }
        }

    override fun getCollectionSets(): Flow<Result<List<CollectionSet>>> =
        stateFlow
            .map { it.collectionSets }
            .distinctUntilChanged()
            .map { collectionSets ->
                collectionSets.sortedWith(compareBy({ it.collectionUuid }, { it.instances }))
            }.asRepositoryResult()

    override suspend fun store(collectionSet: CollectionSet): Result<Unit> =
        validateAndRunResult(
            model = collectionSet,
            validator = Validator::validate,
            logMessagePrefix = "CollectionSet validation failed for collectionUuid=${collectionSet.collectionUuid}",
        ) {
            stateFlow.update { current ->
                current.copy(
                    collectionSets =
                        current.collectionSets.filterNot {
                            it.collectionUuid == collectionSet.collectionUuid && it.setUuid == collectionSet.setUuid
                        } + collectionSet,
                )
            }
        }

    override suspend fun delete(collectionSet: CollectionSet): Result<Unit> =
        suspendCancellableResult("failed to delete collectionSet") {
            stateFlow.update { current ->
                current.copy(
                    collectionSets =
                        current.collectionSets.filterNot {
                            it.collectionUuid == collectionSet.collectionUuid && it.setUuid == collectionSet.setUuid
                        },
                )
            }
        }
}
