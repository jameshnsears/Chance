package com.github.jameshnsears.chance.ui.screens.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.ViewModelActionHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class CollectionViewModel(
    private val collectionRepository: CollectionRepository,
    private val setRepository: SetRepository,
) : ViewModel() {
    companion object {
        fun Factory(
            collectionRepository: CollectionRepository,
            setRepository: SetRepository,
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    CollectionViewModel(collectionRepository, setRepository)
                }
            }
    }

    sealed interface CollectionsUiEvent {
        data class Error(
            val error: ChanceError,
        ) : CollectionsUiEvent
    }

    private val helper = ViewModelActionHelper<CollectionsUiEvent>(viewModelScope)

    val isSaving: StateFlow<Boolean> = helper.isSaving
    val uiEvents: Flow<CollectionsUiEvent> = helper.uiEvents

    private val _collectionAddedCount = MutableStateFlow(0)
    val collectionAddedCount: StateFlow<Int> = _collectionAddedCount.asStateFlow()

    private val _collectionAddedUuid = MutableStateFlow<String?>(null)
    val collectionAddedUuid: StateFlow<String?> = _collectionAddedUuid.asStateFlow()

    private val _collectionUpdatedCount = MutableStateFlow(0)
    val collectionUpdatedCount: StateFlow<Int> = _collectionUpdatedCount.asStateFlow()

    private val _collectionClonedCount = MutableStateFlow(0)
    val collectionClonedCount: StateFlow<Int> = _collectionClonedCount.asStateFlow()

    val uiState: StateFlow<AsyncState<List<ChanceCollection>>> =
        helper.stateIn(viewModelScope) { collectionRepository.getCollections() }

    val setsState: StateFlow<AsyncState<List<ChanceSet>>> =
        helper.stateIn(viewModelScope) { setRepository.getSets() }

    val collectionSetsState: StateFlow<AsyncState<List<CollectionSet>>> =
        helper.stateIn(viewModelScope) { collectionRepository.getCollectionSets() }

    private fun createCollectionSets(
        collectionUuid: String,
        setInstances: Map<String, Int>,
    ): List<CollectionSet> =
        setInstances
            .asSequence()
            .filter { it.value > 0 }
            .map { (setUuid, instances) ->
                CollectionSet(
                    collectionUuid = collectionUuid,
                    instances = instances,
                    setUuid = setUuid,
                )
            }.toList()

    fun onAddCollectionClicked(
        name: String,
        notes: String?,
        setInstances: Map<String, Int>,
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        val collectionUuid = UUID.randomUUID().toString()
        val collectionSets = createCollectionSets(collectionUuid, setInstances)

        if (collectionSets.isEmpty()) return

        helper.launchWithSaving {
            collectionRepository
                .store(
                    ChanceCollection(
                        uuid = collectionUuid,
                        name = trimmedName,
                        notes = notes?.trim(),
                    ),
                    collectionSets,
                ).fold(
                    onSuccess = {
                        _collectionAddedUuid.value = collectionUuid
                        _collectionAddedCount.value += 1
                    },
                    onFailure = { helper.emitEvent(CollectionsUiEvent.Error(it.toChanceError())) },
                )
        }
    }

    fun onUpdateCollectionClicked(
        collection: ChanceCollection,
        name: String,
        notes: String?,
        setInstances: Map<String, Int> = emptyMap(),
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return

        val updatedCollection =
            collection.copy(
                name = trimmedName,
                notes = notes?.trim(),
            )
        val collectionSets = createCollectionSets(collection.uuid, setInstances)

        helper.launchWithSaving {
            collectionRepository
                .store(updatedCollection, collectionSets)
                .fold(
                    onSuccess = { _collectionUpdatedCount.value += 1 },
                    onFailure = { helper.emitEvent(CollectionsUiEvent.Error(it.toChanceError())) },
                )
        }
    }

    fun onDeleteCollectionClicked(collection: ChanceCollection) {
        viewModelScope.launch {
            collectionRepository
                .delete(collection)
                .onFailure { helper.emitEvent(CollectionsUiEvent.Error(it.toChanceError())) }
        }
    }

    fun onCloneCollectionClicked(collection: ChanceCollection) {
        helper.launchWithSaving {
            collectionRepository
                .clone(collection)
                .fold(
                    onSuccess = { _collectionClonedCount.value += 1 },
                    onFailure = { helper.emitEvent(CollectionsUiEvent.Error(it.toChanceError())) },
                )
        }
    }

    fun onPersistReorder(collections: List<ChanceCollection>) {
        viewModelScope.launch {
            collectionRepository
                .updateCollectionPositions(collections)
                .onFailure { helper.emitEvent(CollectionsUiEvent.Error(it.toChanceError())) }
        }
    }
}
