package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.screens.play.settings.PlaySettings
import com.github.jameshnsears.chance.ui.screens.set.SetErrorDialog
import com.github.jameshnsears.chance.ui.screens.set.SetExhaustedDialog
import com.github.jameshnsears.chance.ui.screens.set.SetRestoredDialog
import com.github.jameshnsears.chance.ui.screens.set.SetViewModel
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditDialog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScreen(
    chanceRepository: ChanceRepository,
    playViewModel: PlayViewModel,
    setViewModel: SetViewModel,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onSetRestored: (String) -> Unit = {},
    onPlaysUpdated: () -> Unit = {},
) {
    val scaffoldState = rememberBottomSheetScaffoldState()
    val isSaving by playViewModel.isSaving.collectAsStateWithLifecycle()
    val uiState by playViewModel.uiState.collectAsStateWithLifecycle()
    val setsState by playViewModel.setsState.collectAsStateWithLifecycle()
    val setsWithImagesState by playViewModel.setsWithImagesState.collectAsStateWithLifecycle()
    val collectionsState by playViewModel.collectionsState.collectAsStateWithLifecycle()
    val lockedPlayState by playViewModel.lockedPlayState.collectAsStateWithLifecycle()
    val isSetSaving by setViewModel.isSaving.collectAsStateWithLifecycle()
    val setUpdatedCount by setViewModel.setUpdatedCount.collectAsStateWithLifecycle()
    val isUndoEnabled = (uiState as? AsyncState.Success)?.data?.isNotEmpty() == true
    val sets = ((setsState as? AsyncState.Success)?.data ?: emptyList())
    val collections = ((collectionsState as? AsyncState.Success)?.data ?: emptyList())
    val plays = (uiState as? AsyncState.Success<List<Play>>)?.data.orEmpty()
    val setsWithImages = (setsWithImagesState as? AsyncState.Success)?.data.orEmpty()
    val exhaustedSetUuids =
        remember(plays, setsWithImages) {
            exhaustedDiscardSetUuids(plays, setsWithImages)
        }
    val isPlayEnabled = hasSelectedEnabledFilterChip(sets, collections, exhaustedSetUuids)
    var actionError by remember { mutableStateOf<ChanceError?>(null) }
    var showSettings by remember { mutableStateOf(value = false) }
    var exhaustedSetTitle by remember { mutableStateOf<String?>(null) }
    var restoredSetTitle by remember { mutableStateOf<String?>(null) }
    var selectedSetWithImages by remember { mutableStateOf<ChanceSetWithImages?>(null) }
    var previousSetUpdatedCount by remember { mutableIntStateOf(setUpdatedCount) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(setViewModel.uiEvents) {
        setViewModel.uiEvents.collect { event ->
            if (event is SetViewModel.SetsUiEvent.Error) {
                actionError = event.error
            }
        }
    }

    LaunchedEffect(setUpdatedCount) {
        if (setUpdatedCount > previousSetUpdatedCount) {
            selectedSetWithImages = null
        }
        previousSetUpdatedCount = setUpdatedCount
    }

    PlayUiEventEffect(
        uiEvents = playViewModel.uiEvents,
        onError = { actionError = it },
        onSetExhausted = { exhaustedSetTitle = it },
        onSetRestored = { restoredSetTitle = it },
        onSetRestoredUuid = onSetRestored,
        onPlaysUpdated = onPlaysUpdated,
    )

    val state =
        PlayScreenState(
            scaffoldState = scaffoldState,
            isSaving = isSaving,
            isUndoEnabled = isUndoEnabled,
            isPlayEnabled = isPlayEnabled,
            setsState = setsState,
            collectionsState = collectionsState,
            exhaustedSetUuids = exhaustedSetUuids,
            onToggleSetSelected = playViewModel::onToggleSetSelected,
            onToggleCollectionSelected = playViewModel::onToggleCollectionSelected,
            onShowSettings = { showSettings = true },
            playAction =
                playActionFor(
                    plays = (uiState as? AsyncState.Success)?.data.orEmpty(),
                    lockedPlayUuids =
                        (lockedPlayState as? AsyncState.Success)?.data.orEmpty().map { it.playUuid },
                ),
        )

    PlayScaffold(
        playViewModel = playViewModel,
        state = state,
        modifier = modifier,
        contentPadding = contentPadding,
        onEditSetRules = { setUuid ->
            val set = setsWithImages.firstOrNull { it.chanceSet.uuid == setUuid }
            if (set == null) {
                actionError =
                    ChanceError.dataOperation(
                        IllegalStateException("Set $setUuid is not available for editing"),
                    )
            } else {
                coroutineScope.launch {
                    val result = setViewModel.loadElementsForSet(setUuid)
                    result
                        .onSuccess {
                            selectedSetWithImages = set
                        }.onFailure { error ->
                            actionError = error.toChanceError()
                        }
                }
            }
        },
        imageRepository = chanceRepository.imageRepository,
    )

    selectedSetWithImages?.let { set ->
        PlaySetEditDialog(
            set = set,
            setViewModel = setViewModel,
            imageRepository = chanceRepository.imageRepository,
            isSaving = isSetSaving,
            onDismiss = { selectedSetWithImages = null },
        )
    }

    SetErrorDialog(
        error = actionError,
        onDismiss = { actionError = null },
    )

    exhaustedSetTitle?.let { setTitle ->
        SetExhaustedDialog(
            setTitle = setTitle,
            onDismiss = { exhaustedSetTitle = null },
        )
    }

    restoredSetTitle?.let { setTitle ->
        SetRestoredDialog(
            setTitle = setTitle,
            onDismiss = { restoredSetTitle = null },
        )
    }

    if (showSettings) {
        PlaySettings(settingsRepository = chanceRepository.settingsRepository) {
            showSettings = false
        }
    }
}

@Composable
internal fun PlaySetEditDialog(
    set: ChanceSetWithImages,
    setViewModel: SetViewModel,
    imageRepository: ImageRepository?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
) {
    SetEditDialog(
        set = set.chanceSet,
        elements = setViewModel.selectedSetElements,
        discardedElementUuids = setViewModel.selectedDiscardedElementUuids,
        images = set.images,
        imageRepository = imageRepository,
        onDismiss = onDismiss,
        onSave = setViewModel::onUpdateSetClicked,
        onRestoreSet = setViewModel::onRestoreSetClicked,
        isSaving = isSaving,
        initialTabIndex = 2,
    )
}

@Composable
internal fun PlayUiEventEffect(
    uiEvents: Flow<PlayViewModel.PlaysUiEvent>,
    onError: (ChanceError) -> Unit,
    onSetExhausted: (String) -> Unit = {},
    onSetRestored: (String) -> Unit = {},
    onSetRestoredUuid: (String) -> Unit = {},
    onPlaysUpdated: () -> Unit = {},
) {
    LaunchedEffect(uiEvents) {
        uiEvents.collect { event ->
            when (event) {
                is PlayViewModel.PlaysUiEvent.Error -> onError(event.error)
                is PlayViewModel.PlaysUiEvent.PlaysUpdated -> onPlaysUpdated()
                is PlayViewModel.PlaysUiEvent.SetExhausted -> onSetExhausted(event.setTitle)
                is PlayViewModel.PlaysUiEvent.SetRestored -> {
                    onSetRestored(event.setTitle)
                    onSetRestoredUuid(event.setUuid)
                }
            }
        }
    }
}
