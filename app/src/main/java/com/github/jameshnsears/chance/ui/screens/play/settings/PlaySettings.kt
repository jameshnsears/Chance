package com.github.jameshnsears.chance.ui.screens.play.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.ui.common.SurfaceSystemBars

@Composable
fun PlaySettings(
    settingsRepository: SettingsRepository,
    playSettingsViewModel: PlaySettingsViewModel =
        viewModel(
            factory = PlaySettingsViewModel.Factory(settingsRepository),
        ),
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        SurfaceSystemBars()

        PlaySettingsContent(
            playSettingsViewModel = playSettingsViewModel,
            onDismiss = onDismiss,
        )
    }
}
