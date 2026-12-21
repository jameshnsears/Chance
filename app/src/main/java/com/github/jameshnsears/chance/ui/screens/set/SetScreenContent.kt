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
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.repository.ImageRepository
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
    val localState = remember { SetScreenLocalState() }
    val setUpdatedCount by setViewModel.setUpdatedCount.collectAsStateWithLifecycle()

    SetSavedResetEditDialogEffect(setUpdatedCount) {
        localState.showElementEditDialog = false
    }
    RestoredSetEffect(restoredSetUuid, restoreRevision, localState.selectedSetWithImages?.chanceSet?.uuid, setViewModel)
    SetAddedScrollEffect(setAddedUuid, uiState, listState)
    SetUiEventsEffect(
        setViewModel = setViewModel,
        listState = listState,
        snackbarHostState = snackbarHostState,
        onDefaultsRestored = onDefaultsRestored,
        onError = { localState.actionError = it },
    )

    val listContext =
        rememberSetListScreenContext(
            setViewModel = setViewModel,
            state = localState,
            config = SetListScreenConfig(contentPadding, listState, resize),
        )
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .imePadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SetListStateContent(uiState, listContext)
    }

    SetEditDialogHost(
        state =
            SetEditDialogHostState(
                setWithImages = localState.selectedSetWithImages,
                visible = localState.showElementEditDialog,
                initialTabIndex = localState.initialTabIndex,
                initialImageUuid = localState.initialImageUuid,
            ),
        setViewModel = setViewModel,
        isSaving = isSaving,
        onDismiss = { localState.showElementEditDialog = false },
    )
    SetErrorDialogHost(
        error = localState.actionError,
        onDismiss = { localState.actionError = null },
        onRecreateDatabase = onRecreateDatabase,
        onExportBackup = onExportBackup,
    )
}

@Composable
private fun rememberSetListScreenContext(
    setViewModel: SetViewModel,
    state: SetScreenLocalState,
    config: SetListScreenConfig,
): SetListScreenContext {
    val coroutineScope = rememberCoroutineScope()
    return SetListScreenContext(
        contentPadding = config.contentPadding,
        listState = config.listState,
        resize = config.resize,
        imageRepository = setViewModel.imageRepository,
        onEdit = { item, tabIndex, imageUuid ->
            coroutineScope.launch {
                setViewModel.loadElementsForSet(item.chanceSet.uuid).onSuccess {
                    state.selectedSetWithImages = item
                    state.initialTabIndex = tabIndex
                    state.initialImageUuid = imageUuid
                    state.showElementEditDialog = true
                }
            }
        },
        onDelete = { setViewModel.onDeleteSetClicked(it.chanceSet) },
        onClone = { setViewModel.onCloneSetClicked(it.chanceSet) },
        onPersistReorder = setViewModel::onPersistReorder,
    )
}

private class SetScreenLocalState {
    var selectedSetWithImages by mutableStateOf<ChanceSetWithImages?>(null)
    var showElementEditDialog by mutableStateOf(false)
    var initialTabIndex by mutableIntStateOf(0)
    var initialImageUuid by mutableStateOf<String?>(null)
    var actionError by mutableStateOf<ChanceError?>(null)
}

private data class SetListScreenConfig(
    val contentPadding: PaddingValues,
    val listState: LazyListState,
    val resize: Float,
)

@Composable
private fun SetSavedResetEditDialogEffect(
    setUpdatedCount: Int,
    onSaved: () -> Unit,
) {
    LaunchedEffect(setUpdatedCount) {
        if (setUpdatedCount > 0) {
            onSaved()
        }
    }
}

@Composable
private fun RestoredSetEffect(
    restoredSetUuid: String?,
    restoreRevision: Int,
    selectedSetUuid: String?,
    setViewModel: SetViewModel,
) {
    LaunchedEffect(restoredSetUuid, restoreRevision, selectedSetUuid) {
        val uuid = restoredSetUuid ?: return@LaunchedEffect
        setViewModel.onSetAutomaticallyRestored(uuid)
        if (selectedSetUuid == uuid) {
            setViewModel.loadElementsForSet(uuid)
        }
    }
}

@Composable
private fun SetAddedScrollEffect(
    setAddedUuid: String?,
    uiState: AsyncState<List<ChanceSetWithImages>>,
    listState: LazyListState,
) {
    var lastScrolledSetUuid by remember { mutableStateOf(setAddedUuid) }
    LaunchedEffect(setAddedUuid, uiState) {
        val addedSetUuid = setAddedUuid
        val setIsVisible = isSetVisible(uiState, addedSetUuid)
        if (addedSetUuid != null && addedSetUuid != lastScrolledSetUuid && setIsVisible) {
            withFrameNanos { }
            listState.scrollToItem(0)
            lastScrolledSetUuid = addedSetUuid
        }
    }
}

private fun isSetVisible(
    uiState: AsyncState<List<ChanceSetWithImages>>,
    uuid: String?,
): Boolean = (uiState as? AsyncState.Success)?.data?.any { it.chanceSet.uuid == uuid } == true

@Composable
private fun SetUiEventsEffect(
    setViewModel: SetViewModel,
    listState: LazyListState,
    snackbarHostState: SnackbarHostState,
    onDefaultsRestored: () -> Unit,
    onError: (ChanceError) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val stringImported = stringResource(R.string.sets_screen_imported)
    val stringExported = stringResource(R.string.sets_screen_exported)
    val stringDefaultsRestored = stringResource(R.string.sets_screen_defaults_restored)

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
                    onError(event.error)
                }
            }
        }
    }
}

@Composable
private fun SetListStateContent(
    uiState: AsyncState<List<ChanceSetWithImages>>,
    context: SetListScreenContext,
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
                onEdit = context.onEdit,
                onDelete = context.onDelete,
                onClone = context.onClone,
                onPersistReorder = context.onPersistReorder,
                contentPadding = context.contentPadding,
                listState = context.listState,
                resize = context.resize,
                imageRepository = context.imageRepository,
            )
    }
}

@Composable
private fun SetEditDialogHost(
    state: SetEditDialogHostState,
    setViewModel: SetViewModel,
    isSaving: Boolean,
    onDismiss: () -> Unit,
) {
    val setWithImages = state.setWithImages ?: return
    if (!state.visible) return
    SetEditDialog(
        set = setWithImages.chanceSet,
        elements = setViewModel.selectedSetElements,
        discardedElementUuids = setViewModel.selectedDiscardedElementUuids,
        images = setWithImages.images,
        imageRepository = setViewModel.imageRepository,
        onDismiss = onDismiss,
        onSave = setViewModel::onUpdateSetClicked,
        onRestoreSet = setViewModel::onRestoreSetClicked,
        isSaving = isSaving,
        initialTabIndex = state.initialTabIndex,
        initialImageUuid = state.initialImageUuid,
    )
}

@Composable
private fun SetErrorDialogHost(
    error: ChanceError?,
    onDismiss: () -> Unit,
    onRecreateDatabase: () -> Unit,
    onExportBackup: () -> Unit,
) {
    if (error == null) return
    SetErrorDialog(
        error = error,
        onDismiss = onDismiss,
        onRecreateDatabase = onRecreateDatabase,
        onExportBackup = onExportBackup,
    )
}

private data class SetListScreenContext(
    val contentPadding: PaddingValues,
    val listState: LazyListState,
    val resize: Float,
    val imageRepository: ImageRepository?,
    val onEdit: (ChanceSetWithImages, Int, String?) -> Unit,
    val onDelete: (ChanceSetWithImages) -> Unit,
    val onClone: (ChanceSetWithImages) -> Unit,
    val onPersistReorder: (List<ChanceSet>) -> Unit,
)

private data class SetEditDialogHostState(
    val setWithImages: ChanceSetWithImages?,
    val visible: Boolean,
    val initialTabIndex: Int,
    val initialImageUuid: String?,
)
