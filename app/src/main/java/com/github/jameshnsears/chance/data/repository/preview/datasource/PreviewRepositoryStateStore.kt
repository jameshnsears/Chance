package com.github.jameshnsears.chance.data.repository.preview.datasource

import android.content.Context
import com.github.jameshnsears.chance.data.repository.RepositoryStateImporter
import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.asRepositoryResult
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.ChanceErrorException
import com.github.jameshnsears.chance.domain.error.toValidationFailure
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.PlaySelectionData
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.domain.repository.LockedPlayRepository
import com.github.jameshnsears.chance.domain.repository.PlayRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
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

class PreviewRepositoryStateStore(
    private val context: Context? = null,
    private val stateFlow: MutableStateFlow<PreviewRepositoryState>,
) : SettingsRepository,
    SetRepository,
    ImageRepository,
    CollectionRepository,
    PlayRepository,
    LockedPlayRepository,
    RepositoryStateStore {
    override fun getSettings(): Flow<Result<Settings?>> =
        stateFlow
            .map { it.settings }
            .distinctUntilChanged()
            .asRepositoryResult()

    override suspend fun store(settings: Settings): Result<Unit> =
        validateAndRunResult(
            model = settings,
            validator = Validator::validate,
            logMessagePrefix = "Setting validation failed",
        ) {
            stateFlow.update { it.copy(settings = settings) }
        }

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

    override suspend fun store(image: Image): Result<Unit> =
        validateAndRunResult(
            model = image,
            validator = Validator::validate,
            logMessagePrefix = "Image validation failed for uuid=${image.uuid}",
        ) {
            stateFlow.update { current ->
                current.copy(images = current.images.filterNot { it.uuid == image.uuid } + image)
            }
        }

    override suspend fun get(uuid: String): Result<Image?> =
        suspendCancellableResult("failed to get image uuid=$uuid") {
            stateFlow.value.images.find { it.uuid == uuid }
        }

    override suspend fun get(uuids: List<String>): Result<List<Image>> =
        suspendCancellableResult("failed to get images uuids=$uuids") {
            if (uuids.isEmpty()) {
                emptyList()
            } else {
                val images = stateFlow.value.images
                uuids.mapNotNull { uuid -> images.find { it.uuid == uuid } }
            }
        }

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

    override fun getPlays(): Flow<Result<List<Play>>> =
        stateFlow
            .map { it.plays }
            .distinctUntilChanged()
            .map { plays ->
                plays.sortedWith(compareByDescending<Play> { it.epoch }.thenByDescending { it.uuid })
            }.asRepositoryResult()

    override suspend fun getPlaySelectionData(): Result<PlaySelectionData> =
        suspendCancellableResult("failed to get play selection data") {
            val current = stateFlow.value
            val elementsByUuid = current.elements.associateBy { it.uuid }
            val discardCycleBySet =
                current.plays
                    .filter { it.discarded > 0 }
                    .mapNotNull { play ->
                        elementsByUuid[play.elementUuid]?.setUuid?.let { it to play.discarded }
                    }.groupBy({ it.first }, { it.second })
                    .mapValues { (_, cycles) -> cycles.max() }
            val discardedElementUuids =
                current.plays
                    .filter { play ->
                        val setUuid = elementsByUuid[play.elementUuid]?.setUuid
                        setUuid != null && play.discarded > 0 && play.discarded == discardCycleBySet[setUuid]
                    }.map { it.elementUuid }
                    .toSet()
            PlaySelectionData(
                collections = current.collections.sortedWith(compareBy({ it.displayIndex }, { it.uuid })),
                collectionSets = current.collectionSets.sortedWith(compareBy({ it.collectionUuid }, { it.instances })),
                sets = current.sets.sortedWith(compareBy({ it.displayIndex }, { it.uuid })),
                elements = current.elements.sortedWith(compareBy({ it.setUuid }, { it.value }, { it.uuid })),
                discardedElementUuids = discardedElementUuids,
                discardCycleBySet = discardCycleBySet,
            )
        }

    override suspend fun store(play: Play): Result<Unit> =
        validateAndRunResult(
            model = play,
            validator = Validator::validate,
            logMessagePrefix = "Play validation failed for uuid=${play.uuid}",
        ) {
            stateFlow.update { current ->
                val updatedPlays =
                    (current.plays.filterNot { it.uuid == play.uuid } + play)
                        .sortedWith(compareByDescending<Play> { it.epoch }.thenByDescending { it.uuid })
                        .take(RepositoryStateSnapshot.MAX_PLAYS)
                current.copy(plays = updatedPlays)
            }
        }

    override suspend fun store(plays: List<Play>): Result<Unit> =
        validateAndRunResult(
            model = plays,
            validator = Validator::validate,
            logMessagePrefix = "Play batch validation failed",
        ) {
            stateFlow.update { current ->
                val updatedPlays =
                    (current.plays.filterNot { existing -> plays.any { it.uuid == existing.uuid } } + plays)
                        .sortedWith(compareByDescending<Play> { it.epoch }.thenByDescending { it.uuid })
                        .take(RepositoryStateSnapshot.MAX_PLAYS)
                current.copy(plays = updatedPlays)
            }
        }

    override suspend fun restoreDiscardedElements(setUuid: String): Result<Unit> =
        suspendCancellableResult("failed to restore discarded elements for set $setUuid") {
            stateFlow.update { current ->
                val elementUuids =
                    current.elements
                        .filter { it.setUuid == setUuid }
                        .map { it.uuid }
                        .toSet()
                current.copy(
                    plays =
                        current.plays.map { play ->
                            if (play.elementUuid in elementUuids && play.discarded > 0) {
                                play.copy(discarded = -play.discarded)
                            } else {
                                play
                            }
                        },
                )
            }
        }

    override suspend fun delete(play: Play): Result<Unit> =
        suspendCancellableResult("failed to delete play") {
            stateFlow.update { current ->
                current.copy(
                    plays = current.plays.filterNot { it.uuid == play.uuid },
                    lockedPlays = current.lockedPlays.filterNot { it.playUuid == play.uuid },
                )
            }
        }

    override suspend fun deleteByEpoch(epoch: Long): Result<Unit> =
        suspendCancellableResult("failed to delete plays for epoch $epoch") {
            stateFlow.update { current ->
                val deletedUuids =
                    current.plays
                        .filter { it.epoch == epoch }
                        .map { it.uuid }
                        .toSet()
                current.copy(
                    plays = current.plays.filterNot { it.epoch == epoch },
                    lockedPlays = current.lockedPlays.filterNot { it.playUuid in deletedUuids },
                )
            }
        }

    override suspend fun replaceByEpoch(
        epoch: Long,
        plays: List<Play>,
        locksToCarryForward: List<LockedPlay>,
    ): Result<Unit> {
        val lockValidationErrors = locksToCarryForward.flatMap { Validator.validate(it) }
        val lockValidationFailure =
            lockValidationErrors.toValidationFailure<Unit>("Play replacement lock validation failed")
        if (lockValidationFailure != null) return lockValidationFailure

        return validateAndRunResult(
            model = plays,
            validator = Validator::validate,
            logMessagePrefix = "Play replacement validation failed for epoch $epoch",
        ) {
            require(plays.all { it.epoch == epoch }) { "Replacement plays must use epoch $epoch" }
            stateFlow.update { current ->
                val replacedUuids =
                    current.plays
                        .filter { it.epoch == epoch }
                        .mapTo(mutableSetOf()) { it.uuid }
                val updatedPlays =
                    (current.plays.filterNot { it.epoch == epoch } + plays)
                        .sortedWith(compareByDescending<Play> { it.epoch }.thenByDescending { it.uuid })
                        .take(RepositoryStateSnapshot.MAX_PLAYS)
                val updatedLocks =
                    current.lockedPlays
                        .filterNot { it.playUuid in replacedUuids } + locksToCarryForward
                current.copy(
                    plays = updatedPlays,
                    lockedPlays = updatedLocks,
                )
            }
        }
    }

    override suspend fun clear(): Result<Unit> =
        suspendCancellableResult("failed to clear plays") {
            stateFlow.update { current ->
                current.copy(
                    plays = emptyList(),
                    lockedPlays = emptyList(),
                )
            }
        }

    override fun getLockedPlays(): Flow<Result<List<LockedPlay>>> =
        stateFlow
            .map { it.lockedPlays }
            .distinctUntilChanged()
            .map { it.sortedBy(LockedPlay::playUuid) }
            .asRepositoryResult()

    override suspend fun store(lockedPlay: LockedPlay): Result<Unit> =
        validateAndRunResult(
            model = lockedPlay,
            validator = Validator::validate,
            logMessagePrefix = "LockedPlay validation failed for playUuid=${lockedPlay.playUuid}",
        ) {
            stateFlow.update { current ->
                current.copy(
                    lockedPlays = current.lockedPlays.filterNot { it.playUuid == lockedPlay.playUuid } + lockedPlay,
                )
            }
        }

    override suspend fun delete(playUuid: String): Result<Unit> =
        suspendCancellableResult("failed to delete locked play") {
            stateFlow.update { current ->
                current.copy(lockedPlays = current.lockedPlays.filterNot { it.playUuid == playUuid })
            }
        }

    override suspend fun getRepositoryState(): Result<RepositoryStateSnapshot> =
        suspendCancellableResult("failed to get repository state") {
            val currentState = stateFlow.value
            RepositoryStateSnapshot(
                version = RepositoryStateSnapshot.CURRENT_VERSION,
                epoch = System.currentTimeMillis(),
                settings = currentState.settings,
                sets = currentState.sets,
                collections = currentState.collections,
                elements = currentState.elements,
                images = currentState.images,
                lockedPlays = currentState.lockedPlays,
                plays = currentState.plays,
                collectionSets = currentState.collectionSets,
            )
        }

    override suspend fun restoreRepositoryState(state: RepositoryStateSnapshot): Result<Unit> {
        val errors = Validator.validate(state)
        if (errors.isNotEmpty()) {
            return Result.failure(ChanceErrorException(ChanceError.validation(errors)))
        }

        return suspendCancellableResult("failed to restore repository state") {
            stateFlow.update {
                PreviewRepositoryState(
                    settings = state.settings,
                    sets = state.sets,
                    elements = state.elements,
                    images = state.images,
                    collections = state.collections,
                    collectionSets = state.collectionSets,
                    plays = state.plays,
                    lockedPlays = state.lockedPlays,
                )
            }
        }
    }

    override suspend fun hasInitialImportDone(): Result<Boolean> = Result.success(false)

    override suspend fun reset(): Result<Unit> =
        suspendCancellableResult("failed to reset repository") {
            val ctx = context ?: error("Context required for reset")
            val importer = RepositoryStateImporter(this)
            importer.import(
                ctx,
                "sql-repository-state.json",
                "failed to import sql-repository-state.json",
            )
        }
}
