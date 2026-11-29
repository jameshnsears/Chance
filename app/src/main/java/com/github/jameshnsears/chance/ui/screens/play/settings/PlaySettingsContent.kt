package com.github.jameshnsears.chance.ui.screens.play.settings

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.error.ErrorScreen
import com.github.jameshnsears.chance.ui.screens.set.SetErrorDialog

@Composable
fun PlaySettingsContent(
    playSettingsViewModel: PlaySettingsViewModel,
    onDismiss: () -> Unit,
) {
    val uiState by playSettingsViewModel.uiState.collectAsStateWithLifecycle()
    val isSaving by playSettingsViewModel.isSaving.collectAsStateWithLifecycle()
    var actionError by remember { mutableStateOf<ChanceError?>(null) }

    LaunchedEffect(Unit) {
        playSettingsViewModel.uiEvents.collect { event ->
            when (event) {
                is PlaySettingsViewModel.PlaySettingsUiEvent.Error -> {
                    actionError = event.error
                }
            }
        }
    }

    when (val state = uiState) {
        is AsyncState.Loading -> Unit

        is AsyncState.Error -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                ErrorScreen(
                    error = state.error,
                )
            }
        }

        is AsyncState.Success<Settings?> -> {
            val settings = state.data ?: Settings()
            PlaySettingsScreen(
                settings = settings,
                onUpdateSetting = { updater ->
                    if (!isSaving) {
                        playSettingsViewModel.onUpdateSetting(updater)
                    }
                },
                onDismiss = onDismiss,
            )
        }
    }

    SetErrorDialog(
        error = actionError,
        onDismiss = { actionError = null },
    )
}
