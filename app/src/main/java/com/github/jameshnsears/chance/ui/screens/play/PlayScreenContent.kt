package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.error.ErrorScreen

@Composable
fun PlayScreenContent(
    playViewModel: PlayViewModel,
    scoreSpeaker: PlayScoreSpeaker,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState,
    imageRepository: ImageRepository? = null,
    onEditSetRules: (String) -> Unit = {},
) {
    val uiState by playViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by playViewModel.settingsState.collectAsStateWithLifecycle()
    val lockedPlayState by playViewModel.lockedPlayState.collectAsStateWithLifecycle()
    val settings = (settingsState as? AsyncState.Success)?.data ?: Settings()
    val playListData = collectPlayListData(playViewModel)
    val contentContext =
        PlayContentContext(
            settings = settings,
            playListData = playListData,
            contentPadding = contentPadding,
            listState = listState,
            imageRepository = imageRepository,
            onTogglePlayLocked = playViewModel::onTogglePlayLocked,
            onInversePlayLocked = playViewModel::onInversePlayLocked,
            onEditSetRules = onEditSetRules,
        )

    PlayScoreSpeechEffect(uiState, settings, scoreSpeaker, resetKey = playViewModel)
    PlayAutoScrollEffect(uiState, listState)

    Column(
        modifier =
            modifier
                .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PlayContent(uiState, lockedPlayState, contentContext)
    }
}

@Composable
private fun PlayScoreSpeechEffect(
    uiState: AsyncState<List<Play>>,
    settings: Settings,
    scoreSpeaker: PlayScoreSpeaker,
    resetKey: Any,
) {
    var observedPlayEpochs by remember(resetKey) { mutableStateOf<Set<Long>?>(null) }
    var spokenPlayEpochs by remember(resetKey) { mutableStateOf(emptySet<Long>()) }

    LaunchedEffect(uiState, settings.total, settings.totalTTS) {
        val plays = (uiState as? AsyncState.Success<List<Play>>)?.data ?: return@LaunchedEffect
        val currentPlayEpochs = plays.mapTo(mutableSetOf()) { it.epoch }
        spokenPlayEpochs = spokenPlayEpochs intersect currentPlayEpochs
        val previousPlayEpochs = observedPlayEpochs
        observedPlayEpochs = currentPlayEpochs
        if (previousPlayEpochs == null) return@LaunchedEffect

        val newestAddedEpoch = (currentPlayEpochs - previousPlayEpochs).maxOrNull() ?: return@LaunchedEffect
        if (settings.total && settings.totalTTS && newestAddedEpoch !in spokenPlayEpochs) {
            val score = plays.filter { it.epoch == newestAddedEpoch }.sumOf { it.score.toLong() }
            scoreSpeaker.speak(score)
            spokenPlayEpochs = spokenPlayEpochs + newestAddedEpoch
        }
    }
}

@Composable
private fun PlayAutoScrollEffect(
    uiState: AsyncState<List<Play>>,
    listState: LazyListState,
) {
    var newestPlayEpoch by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(uiState) {
        val plays = (uiState as? AsyncState.Success<List<Play>>)?.data ?: return@LaunchedEffect
        val newEpoch = plays.maxOfOrNull { it.epoch }
        if (newestPlayEpoch != null && newEpoch != null && newEpoch != newestPlayEpoch) {
            withFrameNanos { }
            listState.animateScrollToItem(0)
        }
        newestPlayEpoch = newEpoch
    }
}

@Composable
private fun PlayContent(
    uiState: AsyncState<List<Play>>,
    lockedPlayState: AsyncState<List<LockedPlay>>,
    context: PlayContentContext,
) {
    when (val state = uiState) {
        is AsyncState.Loading -> Unit
        is AsyncState.Error ->
            ErrorScreen(
                error = state.error,
            )

        is AsyncState.Success<List<Play>> ->
            PlayContentWithLocks(
                plays = state.data,
                lockedPlayState = lockedPlayState,
                context = context,
            )
    }
}

@Composable
private fun PlayContentWithLocks(
    plays: List<Play>,
    lockedPlayState: AsyncState<List<LockedPlay>>,
    context: PlayContentContext,
) {
    when (val lockState = lockedPlayState) {
        is AsyncState.Loading -> Unit
        is AsyncState.Error ->
            ErrorScreen(
                error = lockState.error,
            )

        is AsyncState.Success ->
            if (plays.isEmpty()) {
                EmptyPlays(context.contentPadding)
            } else {
                PlayList(
                    plays = playsForDisplay(plays, context.settings.history),
                    allPlays = plays,
                    playListData = context.playListData,
                    settings = context.settings,
                    lockedPlays = lockState.data,
                    onTogglePlayLocked = context.onTogglePlayLocked,
                    onInversePlayLocked = context.onInversePlayLocked,
                    onEditSetRules = context.onEditSetRules,
                    contentPadding = context.contentPadding,
                    listState = context.listState,
                    imageRepository = context.imageRepository,
                )
            }
    }
}

@Composable
private fun EmptyPlays(contentPadding: PaddingValues) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(start = 12.dp, end = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.plays_screen_empty_01),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.plays_screen_empty_02),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.plays_screen_empty_03),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun playsForDisplay(
    plays: List<Play>,
    showHistory: Boolean,
): List<Play> {
    val newestEpoch = plays.maxOfOrNull { it.epoch }
    return when {
        showHistory || newestEpoch == null -> plays
        else -> plays.filter { it.epoch == newestEpoch }
    }
}

private data class PlayContentContext(
    val settings: Settings,
    val playListData: PlayListData,
    val contentPadding: PaddingValues,
    val listState: LazyListState,
    val imageRepository: ImageRepository?,
    val onTogglePlayLocked: (String, Int) -> Unit,
    val onInversePlayLocked: (Map<String, Int>) -> Unit,
    val onEditSetRules: (String) -> Unit,
)

@Composable
private fun collectPlayListData(playViewModel: PlayViewModel): PlayListData {
    val setsWithImagesState by playViewModel.setsWithImagesState.collectAsStateWithLifecycle()
    val collectionsState by playViewModel.collectionsState.collectAsStateWithLifecycle()
    return PlayListData(
        setsWithImages = (setsWithImagesState as? AsyncState.Success)?.data ?: emptyList(),
        collections = (collectionsState as? AsyncState.Success)?.data ?: emptyList(),
    )
}
