package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.error.ErrorScreen
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditDialog
import kotlinx.coroutines.launch

@Composable
fun SetScreenContent(
    setViewModel: SetViewModel,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState,
    resize: Float = 2.0f,
    restoredSetUuid: String? = null,
    restoreRevision: Int = 0,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onRecreateDatabase: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    onDefaultsRestored: () -> Unit = {},
) {
    val uiState by setViewModel.uiState.collectAsStateWithLifecycle()
    val isSaving by setViewModel.isSaving.collectAsStateWithLifecycle()
    val setAddedUuid by setViewModel.setAddedUuid.collectAsStateWithLifecycle()
    var selectedSetWithImages by remember { mutableStateOf<ChanceSetWithImages?>(null) }
    var showElementEditDialog by remember { mutableStateOf(false) }
    var initialTabIndex by remember { mutableIntStateOf(0) }
    var initialImageUuid by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<ChanceError?>(null) }
    var lastScrolledSetUuid by remember { mutableStateOf(setAddedUuid) }
    val setUpdatedCount by setViewModel.setUpdatedCount.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val stringImported = stringResource(R.string.sets_screen_imported)
    val stringExported = stringResource(R.string.sets_screen_exported)
    val stringDefaultsRestored = stringResource(R.string.sets_screen_defaults_restored)

    LaunchedEffect(setUpdatedCount) {
        if (setUpdatedCount > 0) {
            showElementEditDialog = false
        }
    }

    LaunchedEffect(restoredSetUuid, restoreRevision, selectedSetWithImages?.chanceSet?.uuid) {
        val uuid = restoredSetUuid ?: return@LaunchedEffect
        setViewModel.onSetAutomaticallyRestored(uuid)
        if (selectedSetWithImages?.chanceSet?.uuid == uuid) {
            setViewModel.loadElementsForSet(uuid)
        }
    }

    LaunchedEffect(setAddedUuid, uiState) {
        val addedSetUuid = setAddedUuid
        val setIsVisible =
            (uiState as? AsyncState.Success)?.data?.any { it.chanceSet.uuid == addedSetUuid } == true
        if (addedSetUuid != null && addedSetUuid != lastScrolledSetUuid && setIsVisible) {
            withFrameNanos { }
            listState.scrollToItem(0)
            lastScrolledSetUuid = addedSetUuid
        }
    }

    LaunchedEffect(Unit) {
        setViewModel.uiEvents.collect { event ->
            when (event) {
                is SetViewModel.SetsUiEvent.Imported -> {
                    withFrameNanos { }
                    listState.scrollToItem(0)
                    coroutineScope.launch { snackbarHostState.showSnackbar(stringImported) }
                }

                is SetViewModel.SetsUiEvent.Exported -> {
                    coroutineScope.launch { snackbarHostState.showSnackbar(stringExported) }
                }

                is SetViewModel.SetsUiEvent.DefaultsRestored -> {
                    onDefaultsRestored()
                    withFrameNanos { }
                    listState.scrollToItem(0)
                    coroutineScope.launch { snackbarHostState.showSnackbar(stringDefaultsRestored) }
                }

                is SetViewModel.SetsUiEvent.Error -> {
                    actionError = event.error
                }
            }
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .imePadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (val state = uiState) {
            is AsyncState.Loading -> Unit
            is AsyncState.Error ->
                ErrorScreen(
                    error = state.error,
                )

            is AsyncState.Success<List<ChanceSetWithImages>> ->
                SetList(
                    sets = state.data,
                    onEdit = { item, tabIndex, imageUuid ->
                        coroutineScope.launch {
                            setViewModel.loadElementsForSet(item.chanceSet.uuid).onSuccess {
                                selectedSetWithImages = item
                                initialTabIndex = tabIndex
                                initialImageUuid = imageUuid
                                showElementEditDialog = true
                            }
                        }
                    },
                    onDelete = { setViewModel.onDeleteSetClicked(it.chanceSet) },
                    onClone = { setViewModel.onCloneSetClicked(it.chanceSet) },
                    onPersistReorder = setViewModel::onPersistReorder,
                    contentPadding = contentPadding,
                    listState = listState,
                    resize = resize,
                    imageRepository = setViewModel.imageRepository,
                )
        }
    }

    selectedSetWithImages?.let {
        if (showElementEditDialog) {
            SetEditDialog(
                set = it.chanceSet,
                elements = setViewModel.selectedSetElements,
                discardedElementUuids = setViewModel.selectedDiscardedElementUuids,
                images = it.images,
                imageRepository = setViewModel.imageRepository,
                onDismiss = { showElementEditDialog = false },
                onSave = { updatedSet, updatedElements, newImages ->
                    setViewModel.onUpdateSetClicked(updatedSet, updatedElements, newImages)
                },
                onRestoreSet = setViewModel::onRestoreSetClicked,
                isSaving = isSaving,
                initialTabIndex = initialTabIndex,
                initialImageUuid = initialImageUuid,
            )
        }
    }

    actionError?.let {
        SetErrorDialog(
            error = it,
            onDismiss = { actionError = null },
            onRecreateDatabase = onRecreateDatabase,
            onExportBackup = onExportBackup,
        )
    }
}
