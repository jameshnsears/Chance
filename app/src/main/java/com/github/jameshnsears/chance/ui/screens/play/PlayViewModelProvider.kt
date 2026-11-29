package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.jameshnsears.chance.data.repository.ChanceRepository

@Composable
fun rememberPlayViewModel(components: ChanceRepository): PlayViewModel {
    val factory =
        remember(components) {
            PlayViewModel.Factory(
                components.playRepository,
                components.setRepository,
                components.collectionRepository,
                components.settingsRepository,
                lockedPlayRepository = components.lockedPlayRepository,
            )
        }

    return viewModel(key = "PlayViewModel-${System.identityHashCode(components)}", factory = factory)
}
