package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.floatingActionButtonContentPadding
import com.github.jameshnsears.chance.ui.common.plus
import com.github.jameshnsears.chance.ui.navigation.Navigator
import com.github.jameshnsears.chance.ui.screens.ChanceContainerScreen
import com.github.jameshnsears.chance.ui.screens.collection.add.CollectionAddDialog
import com.github.jameshnsears.chance.ui.screens.collection.edit.CollectionEditDialog
import com.github.jameshnsears.chance.ui.screens.set.SetErrorDialog

@Composable
fun CollectionScreen(
    collectionRepository: CollectionRepository,
    setRepository: SetRepository,
    navigator: Navigator,
    modifier: Modifier = Modifier,
    collectionViewModel: CollectionViewModel =
        viewModel(
            factory = CollectionViewModel.Factory(collectionRepository, setRepository),
        ),
) {
    var showAddDialog by remember { mutableStateOf(value = false) }
    var showEditDialog by remember { mutableStateOf(value = false) }
    var selectedCollection by remember { mutableStateOf<ChanceCollection?>(value = null) }
    val listState = rememberLazyListState()
    val isSaving by collectionViewModel.isSaving.collectAsStateWithLifecycle()
    val setsState by collectionViewModel.setsState.collectAsStateWithLifecycle()
    val isAddEnabled = !isSaving && (setsState as? AsyncState.Success)?.data?.isNotEmpty() == true
    val collectionSetsState by collectionViewModel.collectionSetsState.collectAsStateWithLifecycle()
    val collectionAddedCount by collectionViewModel.collectionAddedCount.collectAsStateWithLifecycle()
    val collectionUpdatedCount by collectionViewModel.collectionUpdatedCount.collectAsStateWithLifecycle()
    var actionError by remember { mutableStateOf<ChanceError?>(null) }

    LaunchedEffect(collectionAddedCount) {
        if (collectionAddedCount > 0) {
            showAddDialog = false
        }
    }

    LaunchedEffect(collectionUpdatedCount) {
        if (collectionUpdatedCount > 0) {
            showEditDialog = false
        }
    }

    LaunchedEffect(Unit) {
        collectionViewModel.uiEvents.collect { event ->
            when (event) {
                is CollectionViewModel.CollectionsUiEvent.Error -> {
                    actionError = event.error
                }
            }
        }
    }

    ChanceContainerScreen(
        navigator = navigator,
        floatingActionButton = {
            CollectionScreenFab(
                isAddEnabled = isAddEnabled,
                onAddCollection = { showAddDialog = true },
            )
        },
    ) { paddingValues ->
        CollectionScreenContent(
            collectionViewModel = collectionViewModel,
            onEdit = {
                selectedCollection = it
                showEditDialog = true
            },
            modifier = modifier,
            contentPadding = paddingValues.plus(floatingActionButtonContentPadding),
            listState = listState,
        )
    }

    if (showAddDialog) {
        val sets = (setsState as? AsyncState.Success)?.data ?: emptyList()
        CollectionAddDialog(
            sets = sets,
            onDismiss = { showAddDialog = false },
            onSave = { name, notes, setInstances ->
                collectionViewModel.onAddCollectionClicked(name, notes, setInstances)
            },
            isSaving = isSaving,
        )
    }

    selectedCollection?.let { collection ->
        if (showEditDialog) {
            val sets = (setsState as? AsyncState.Success)?.data ?: emptyList()
            val collectionSets = (collectionSetsState as? AsyncState.Success)?.data ?: emptyList()
            val initialSetInstances =
                collectionSets
                    .asSequence()
                    .filter { it.collectionUuid == collection.uuid }
                    .associateBy({ it.setUuid }, { it.instances })

            CollectionEditDialog(
                collection = collection,
                sets = sets,
                initialSetInstances = initialSetInstances,
                onDismiss = { showEditDialog = false },
                onSave = { name, notes, setInstances ->
                    collectionViewModel.onUpdateCollectionClicked(collection, name, notes, setInstances)
                },
                isSaving = isSaving,
            )
        }
    }

    SetErrorDialog(
        error = actionError,
        onDismiss = { actionError = null },
    )
}
