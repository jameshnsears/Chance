package com.github.jameshnsears.chance.data.repository.sql.datasource

import com.github.jameshnsears.chance.data.repository.sql.asResultList
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.data.repository.sql.mapper.save
import com.github.jameshnsears.chance.data.repository.sql.mapper.toDomain
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.runResult
import com.github.jameshnsears.chance.domain.runResultWithValidation
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class SqlDelightCollectionRepository(
    private val chanceDatabase: ChanceDatabase,
    private val readDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val writeDispatcher: CoroutineDispatcher = readDispatcher,
) : CollectionRepository {
    override fun getCollections(): Flow<Result<List<ChanceCollection>>> =
        chanceDatabase.collectionQueries
            .getAllCollections()
            .asResultList(readDispatcher, "failed to get collections") { it.toDomain() }

    override suspend fun store(collection: ChanceCollection): Result<Unit> =
        writeDispatcher.validateAndRunResult(
            model = collection,
            validator = Validator::validate,
            logMessagePrefix = "Collection validation failed for uuid=${collection.uuid}",
        ) {
            chanceDatabase.transaction {
                val isNewCollection =
                    chanceDatabase.collectionQueries
                        .selectNameByUuid(collection.uuid)
                        .executeAsOneOrNull() == null
                if (isNewCollection && collection.displayIndex == 0) {
                    chanceDatabase.collectionQueries.shiftCollectionDisplayIndicesForTopInsertion()
                }
                chanceDatabase.collectionQueries.save(collection)
            }
        }

    override suspend fun store(
        collection: ChanceCollection,
        collectionSets: List<CollectionSet>,
    ): Result<Unit> =
        writeDispatcher.runResultWithValidation("failed to store collection and collectionSets") {
            Validator.validate(collection, collectionSets)?.let {
                return@runResultWithValidation it
            }
            chanceDatabase.transaction {
                val isNewCollection =
                    chanceDatabase.collectionQueries
                        .selectNameByUuid(collection.uuid)
                        .executeAsOneOrNull() == null
                if (isNewCollection && collection.displayIndex == 0) {
                    chanceDatabase.collectionQueries.shiftCollectionDisplayIndicesForTopInsertion()
                }
                chanceDatabase.collectionQueries.save(collection)
                val existingCollectionSets =
                    chanceDatabase.collectionSetQueries
                        .getCollectionSetsForCollection(collection.uuid)
                        .executeAsList()
                val targetSetUuids = collectionSets.map { it.setUuid }.toSet()
                existingCollectionSets.forEach { existing ->
                    if (existing.setUuid !in targetSetUuids) {
                        chanceDatabase.collectionSetQueries.deleteCollectionSet(
                            collectionUuid = collection.uuid,
                            setUuid = existing.setUuid,
                        )
                    }
                }
                collectionSets.forEach { collectionSet ->
                    chanceDatabase.collectionSetQueries.save(collectionSet)
                }
            }
            Result.success(Unit)
        }

    override suspend fun delete(collection: ChanceCollection): Result<Unit> =
        writeDispatcher.runResult("failed to delete collection") {
            chanceDatabase.transaction {
                chanceDatabase.playQueries.deletePlaysByCollectionUuid(collection.uuid)
                chanceDatabase.collectionQueries.deleteCollection(collection.uuid)
            }
        }

    override suspend fun clone(collection: ChanceCollection): Result<Unit> =
        writeDispatcher.runResult("failed to clone collection") {
            chanceDatabase.transaction {
                val newCollectionUuid = UUID.randomUUID().toString()
                val newName = "${collection.name} ${LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SS"))}"
                chanceDatabase.collectionQueries.shiftCollectionDisplayIndicesAfter(collection.displayIndex)
                val newCollection =
                    collection.copy(
                        uuid = newCollectionUuid,
                        name = newName,
                        selected = false,
                        displayIndex = collection.displayIndex + 1,
                    )
                chanceDatabase.collectionQueries.save(newCollection)

                val collectionSets =
                    chanceDatabase.collectionSetQueries
                        .getCollectionSetsForCollection(collection.uuid)
                        .executeAsList()
                collectionSets.forEach { cs ->
                    val newCollectionSet =
                        cs.toDomain().copy(
                            collectionUuid = newCollectionUuid,
                        )
                    chanceDatabase.collectionSetQueries.save(newCollectionSet)
                }
            }
        }

    override fun getCollectionSets(): Flow<Result<List<CollectionSet>>> =
        chanceDatabase.collectionSetQueries
            .getAllCollectionSets()
            .asResultList(readDispatcher, "failed to get collectionSets") { it.toDomain() }

    override suspend fun store(collectionSet: CollectionSet): Result<Unit> =
        writeDispatcher.validateAndRunResult(
            model = collectionSet,
            validator = Validator::validate,
            logMessagePrefix = "CollectionSet validation failed for collectionUuid=${collectionSet.collectionUuid}",
        ) {
            chanceDatabase.collectionSetQueries.save(collectionSet)
        }

    override suspend fun delete(collectionSet: CollectionSet): Result<Unit> =
        writeDispatcher.runResult("failed to delete collectionSet") {
            chanceDatabase.collectionSetQueries.deleteCollectionSet(
                collectionUuid = collectionSet.collectionUuid,
                setUuid = collectionSet.setUuid,
            )
        }

    override suspend fun updateCollectionPositions(collections: List<ChanceCollection>): Result<Unit> =
        writeDispatcher.runResult("failed to update collection positions") {
            chanceDatabase.collectionQueries.transaction {
                collections.forEachIndexed { index, collection ->
                    chanceDatabase.collectionQueries.updateCollectionDisplayIndex(index, collection.uuid)
                }
            }
        }
}
