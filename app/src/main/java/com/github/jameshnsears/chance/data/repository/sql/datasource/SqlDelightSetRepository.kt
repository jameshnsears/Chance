package com.github.jameshnsears.chance.data.repository.sql.datasource

import android.content.Context
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.github.jameshnsears.chance.data.repository.RepositoryStateImporter
import com.github.jameshnsears.chance.data.repository.sql.asResultList
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.data.repository.sql.mapper.save
import com.github.jameshnsears.chance.data.repository.sql.mapper.toDomain
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.asRepositoryResult
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.error.toValidationFailure
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.runResult
import com.github.jameshnsears.chance.domain.runResultWithValidation
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private val CLONE_TITLE_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss.SS")

class SqlDelightSetRepository(
    private val context: Context,
    private val chanceDatabase: ChanceDatabase,
    private val repositoryStateStore: RepositoryStateStore,
    private val readDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val writeDispatcher: CoroutineDispatcher = readDispatcher,
) : SetRepository {
    override fun getSets(): Flow<Result<List<ChanceSet>>> =
        chanceDatabase.setQueries
            .getAllSets()
            .asResultList(readDispatcher, "failed to get sets") { it.toDomain() }

    override fun getSetsWithImages(): Flow<Result<List<ChanceSetWithImages>>> =
        combine(
            chanceDatabase.setQueries
                .getAllSets()
                .asFlow()
                .mapToList(readDispatcher),
            chanceDatabase.elementQueries
                .getAllElements()
                .asFlow()
                .mapToList(readDispatcher),
            chanceDatabase.imageQueries
                .getAllImages()
                .asFlow()
                .mapToList(readDispatcher),
        ) { sets, elements, images ->
            val elementsBySet = elements.groupBy { it.setUuid }
            val imagesByUuid = images.associate { it.uuid to it.toDomain() }
            sets.map { set ->
                val setElements = elementsBySet[set.uuid].orEmpty().map { it.toDomain() }
                val setImages =
                    setElements
                        .mapNotNull { it.imageUuid }
                        .distinct()
                        .map { imageUuid -> imagesByUuid[imageUuid] ?: Image(uuid = imageUuid, svg = null) }

                ChanceSetWithImages(
                    chanceSet = set.toDomain(),
                    images = setImages,
                    elements = setElements,
                )
            }
        }.asRepositoryResult("failed to get sets with images")

    override suspend fun store(set: ChanceSet): Result<Unit> =
        writeDispatcher.runResultWithValidation("failed to store set") {
            Validator.validate(set).toValidationFailure<Unit>("Set validation failed for uuid=${set.uuid}")?.let {
                return@runResultWithValidation it
            }
            chanceDatabase.transaction {
                val isNewSet = chanceDatabase.setQueries.selectTitleByUuid(set.uuid).executeAsOneOrNull() == null
                if (isNewSet && set.displayIndex == 0) {
                    chanceDatabase.setQueries.shiftSetDisplayIndicesForTopInsertion()
                }
                chanceDatabase.setQueries.save(set)
            }
            Result.success(Unit)
        }

    override suspend fun store(
        set: ChanceSet,
        elements: List<Element>,
    ): Result<Unit> =
        writeDispatcher.runResultWithValidation("failed to store set and elements") {
            Validator.validate(set, elements)?.let {
                return@runResultWithValidation it
            }
            chanceDatabase.transaction {
                val isNewSet = chanceDatabase.setQueries.selectTitleByUuid(set.uuid).executeAsOneOrNull() == null
                if (isNewSet && set.displayIndex == 0) {
                    chanceDatabase.setQueries.shiftSetDisplayIndicesForTopInsertion()
                }
                chanceDatabase.setQueries.save(set)
                val existingElements = chanceDatabase.elementQueries.getElementsForSet(set.uuid).executeAsList()
                val targetUuids = elements.map { it.uuid }.toSet()
                existingElements.forEach { existing ->
                    if (existing.uuid !in targetUuids) {
                        chanceDatabase.elementQueries.deleteElement(existing.uuid)
                    }
                }
                elements.forEach { element ->
                    chanceDatabase.elementQueries.save(element)
                }
            }
            Result.success(Unit)
        }

    override suspend fun delete(set: ChanceSet): Result<Unit> =
        writeDispatcher.runResult("failed to delete set") {
            chanceDatabase.transaction {
                val affectedCollectionUuids =
                    chanceDatabase.collectionSetQueries
                        .getAllCollectionSets()
                        .executeAsList()
                        .filter { it.setUuid == set.uuid }
                        .map { it.collectionUuid }
                        .toSet()
                chanceDatabase.setQueries.deleteSet(set.uuid)
                chanceDatabase.imageQueries.deleteOrphanImages()
                val remainingSetsCount =
                    chanceDatabase.setQueries
                        .getAllSets()
                        .executeAsList()
                        .size
                if (remainingSetsCount == 0) {
                    chanceDatabase.playQueries.clear()
                    chanceDatabase.collectionQueries.clear()
                    chanceDatabase.imageQueries.clear()
                    chanceDatabase.initializationQueries.setInitialImportDone(true)
                } else {
                    val collectionsWithSets =
                        chanceDatabase.collectionSetQueries
                            .getAllCollectionSets()
                            .executeAsList()
                            .map { it.collectionUuid }
                            .toSet()
                    chanceDatabase.collectionQueries
                        .getAllCollections()
                        .executeAsList()
                        .filter { it.uuid in affectedCollectionUuids && it.uuid !in collectionsWithSets }
                        .forEach { collection ->
                            chanceDatabase.playQueries.deletePlaysByCollectionUuid(collection.uuid)
                            chanceDatabase.collectionQueries.deleteCollection(collection.uuid)
                        }
                }
            }
        }

    override suspend fun clone(set: ChanceSet): Result<Unit> =
        writeDispatcher.runResult("failed to clone set") {
            chanceDatabase.transaction {
                val newSetUuid = UUID.randomUUID().toString()
                val newTitle = "${set.title} ${LocalTime.now().format(CLONE_TITLE_TIME_FORMATTER)}"
                chanceDatabase.setQueries.shiftSetDisplayIndicesAfter(set.displayIndex)
                val newSet =
                    set.copy(
                        uuid = newSetUuid,
                        title = newTitle,
                        selected = false,
                        displayIndex = set.displayIndex + 1,
                    )
                chanceDatabase.setQueries.save(newSet)

                val elements = chanceDatabase.elementQueries.getElementsForSet(set.uuid).executeAsList()
                elements.forEach { element ->
                    val newElement =
                        element.toDomain().copy(
                            uuid = UUID.randomUUID().toString(),
                            setUuid = newSetUuid,
                        )
                    chanceDatabase.elementQueries.save(newElement)
                }
            }
        }

    override fun getElements(setUuid: String): Flow<Result<List<Element>>> = getElements(listOf(setUuid))

    override fun getElements(setUuids: List<String>): Flow<Result<List<Element>>> =
        if (setUuids.isEmpty()) {
            flowOf(Result.success(emptyList()))
        } else {
            chanceDatabase.elementQueries
                .getElementsForSets(setUuids)
                .asResultList(readDispatcher, "failed to get elements for sets") { it.toDomain() }
        }

    override suspend fun store(element: Element): Result<Unit> =
        writeDispatcher.validateAndRunResult(
            model = element,
            validator = Validator::validate,
            logMessagePrefix = "Element validation failed for uuid=${element.uuid}",
        ) {
            chanceDatabase.elementQueries.save(element)
        }

    override suspend fun delete(element: Element): Result<Unit> =
        writeDispatcher.runResult("failed to delete element") {
            chanceDatabase.elementQueries.deleteElement(element.uuid)
        }

    override suspend fun updateSetPositions(sets: List<ChanceSet>): Result<Unit> =
        writeDispatcher.runResult("failed to update set positions") {
            chanceDatabase.setQueries.transaction {
                sets.forEachIndexed { index, set ->
                    chanceDatabase.setQueries.updateSetDisplayIndex(index, set.uuid)
                }
            }
        }

    override suspend fun reset(): Result<Unit> =
        writeDispatcher.runResult(
            logMessage = "failed to reset repository",
            errorMapper = { throwable ->
                val error = throwable.toChanceError()
                if (error.code == "validation") error else ChanceError.defaultsPersistence(error.throwable)
            },
        ) {
            val importer = RepositoryStateImporter(repositoryStateStore)
            importer.import(
                context,
                "sql-repository-state.json",
                "failed to import sql-repository-state.json",
            )
        }
}
