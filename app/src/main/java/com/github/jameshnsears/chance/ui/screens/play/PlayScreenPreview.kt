package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.navigation.CollectionRoute
import com.github.jameshnsears.chance.ui.navigation.Navigator
import com.github.jameshnsears.chance.ui.navigation.PlayRoute
import com.github.jameshnsears.chance.ui.navigation.SetRoute
import com.github.jameshnsears.chance.ui.navigation.rememberNavigationState
import com.github.jameshnsears.chance.ui.screens.ChanceContainerScreen
import com.github.jameshnsears.chance.ui.screens.set.rememberSetViewModel
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun PlayScreenPreview() {
    val repository =
        remember {
            RepositoryFactory.buildPreview(
                initialSettings = Settings(playIndexTime = true, total = true),
                initialPlays =
                    listOf(
                        Play(
                            uuid = "12345678-1234-1234-1234-1234567890ab",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 42,
                            elementUuid = "12345678-1234-1234-1234-1234567890ab",
                            collectionUuid = null,
                        ),
                    ),
            )
        }
    val playViewModelFactory =
        remember(repository) {
            PlayViewModel.Factory(
                repository.playRepository,
                repository.setRepository,
                repository.collectionRepository,
                repository.settingsRepository,
            )
        }
    val playViewModel: PlayViewModel = viewModel(factory = playViewModelFactory)
    val setViewModel = rememberSetViewModel(repository)

    val navigationState =
        rememberNavigationState(
            startRoute = PlayRoute,
            topLevelRoutes = setOf(SetRoute, CollectionRoute, PlayRoute),
        )
    val navigator = remember(navigationState) { Navigator(navigationState) }

    ChanceTheme {
        ChanceContainerScreen(navigator = navigator) {
            PlayScreen(
                chanceRepository = repository,
                playViewModel = playViewModel,
                setViewModel = setViewModel,
            )
        }
    }
}
