package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.ui.common.DismissSnackbarWhenBottomSheetLowered
import com.github.jameshnsears.chance.ui.common.SwipeDismissSnackbarHost
import com.github.jameshnsears.chance.ui.common.floatingActionButtonContentPadding
import com.github.jameshnsears.chance.ui.common.plus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScaffold(
    playViewModel: PlayViewModel,
    state: PlayScreenState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    imageRepository: ImageRepository? = null,
    onEditSetRules: (String) -> Unit = {},
) {
    val context = LocalContext.current.applicationContext
    val scoreSpeaker = remember(context) { AndroidPlayScoreSpeaker(context) }
    DisposableEffect(scoreSpeaker) {
        onDispose { scoreSpeaker.shutdown() }
    }

    DismissSnackbarWhenBottomSheetLowered(
        scaffoldState = state.scaffoldState,
        snackbarHostState = state.scaffoldState.snackbarHostState,
    )

    Box(modifier = modifier.fillMaxSize()) {
        val listState = rememberLazyListState()
        val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val sheetPeekHeight = maxOf(56.dp, 34.dp + navigationBarsBottom)
        BottomSheetScaffold(
            scaffoldState = state.scaffoldState,
            snackbarHost = { snackbarHostState -> SwipeDismissSnackbarHost(hostState = snackbarHostState) },
            sheetContent = {
                PlayBottomSheetContent(
                    setsState = state.setsState,
                    collectionsState = state.collectionsState,
                    exhaustedSetUuids = state.exhaustedSetUuids,
                    isReplayActive = state.playAction == PlayAction.REPLAY,
                    onToggleSetSelected = { if (!state.isSaving) state.onToggleSetSelected(it) },
                    onToggleCollectionSelected = { if (!state.isSaving) state.onToggleCollectionSelected(it) },
                    isUndoEnabled = state.isUndoEnabled,
                    onSettingsClicked = state.onShowSettings,
                    onUndoClicked = { if (!state.isSaving) playViewModel.onUndoPlayClicked() },
                    onAllClicked = { if (!state.isSaving) playViewModel.onAllPlaysClicked() },
                )
            },
            sheetPeekHeight = sheetPeekHeight,
        ) { innerPadding ->
            PlayScreenContent(
                playViewModel = playViewModel,
                scoreSpeaker = scoreSpeaker,
                contentPadding = innerPadding.plus(contentPadding).plus(floatingActionButtonContentPadding),
                listState = listState,
                onEditSetRules = onEditSetRules,
                imageRepository = imageRepository,
            )
        }

        PlayScreenFab(
            modifier = Modifier.align(Alignment.TopEnd),
            scaffoldState = state.scaffoldState,
            isEnabled = !state.isSaving && state.isPlayEnabled,
            playAction = state.playAction,
            onStopSpeech = scoreSpeaker::stop,
            onAddPlay = playViewModel::onAddPlayClicked,
        )
    }
}
