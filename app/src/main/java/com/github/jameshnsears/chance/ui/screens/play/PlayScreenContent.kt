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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.jameshnsears.chance.R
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
    var newestPlayEpoch by remember { mutableStateOf<Long?>(null) }
    var observedPlayEpochs by remember(playViewModel) { mutableStateOf<Set<Long>?>(null) }
    var spokenPlayEpochs by remember(playViewModel) { mutableStateOf(emptySet<Long>()) }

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

    LaunchedEffect(uiState) {
        val plays = (uiState as? AsyncState.Success<List<Play>>)?.data ?: return@LaunchedEffect
        val newEpoch = plays.maxOfOrNull { it.epoch }
        if (newestPlayEpoch != null && newEpoch != null && newEpoch != newestPlayEpoch) {
            withFrameNanos { }
            listState.animateScrollToItem(0)
        }
        newestPlayEpoch = newEpoch
    }

    Column(
        modifier =
            modifier
                .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (val state = uiState) {
            is AsyncState.Loading -> Unit
            is AsyncState.Error ->
                ErrorScreen(
                    error = state.error,
                )

            is AsyncState.Success<List<Play>> ->
                when (val lockState = lockedPlayState) {
                    is AsyncState.Loading -> Unit
                    is AsyncState.Error ->
                        ErrorScreen(
                            error = lockState.error,
                        )

                    is AsyncState.Success ->
                        if (state.data.isEmpty()) {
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
                                        style =
                                            MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = 18.sp,
                                            ),
                                        textAlign = TextAlign.Center,
                                    )

                                    Text(
                                        text = stringResource(R.string.plays_screen_empty_02),
                                        style =
                                            MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = 18.sp,
                                            ),
                                        textAlign = TextAlign.Center,
                                    )

                                    Text(
                                        text = stringResource(R.string.plays_screen_empty_03),
                                        style =
                                            MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = 18.sp,
                                            ),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        } else {
                            val playsToDisplay =
                                if (settings.history) {
                                    state.data
                                } else {
                                    val newestEpoch = state.data.maxOfOrNull { it.epoch }
                                    if (newestEpoch != null) {
                                        state.data.filter { it.epoch == newestEpoch }
                                    } else {
                                        state.data
                                    }
                                }
                            PlayList(
                                plays = playsToDisplay,
                                allPlays = state.data,
                                playListData = playListData,
                                settings = settings,
                                lockedPlays = lockState.data,
                                onTogglePlayLocked = playViewModel::onTogglePlayLocked,
                                onInversePlayLocked = playViewModel::onInversePlayLocked,
                                onEditSetRules = onEditSetRules,
                                contentPadding = contentPadding,
                                listState = listState,
                                imageRepository = imageRepository,
                            )
                        }
                }
        }
    }
}

@Composable
private fun collectPlayListData(playViewModel: PlayViewModel): PlayListData {
    val setsWithImagesState by playViewModel.setsWithImagesState.collectAsStateWithLifecycle()
    val collectionsState by playViewModel.collectionsState.collectAsStateWithLifecycle()
    return PlayListData(
        setsWithImages = (setsWithImagesState as? AsyncState.Success)?.data ?: emptyList(),
        collections = (collectionsState as? AsyncState.Success)?.data ?: emptyList(),
    )
}
