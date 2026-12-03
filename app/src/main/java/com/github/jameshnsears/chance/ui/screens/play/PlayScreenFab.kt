package com.github.jameshnsears.chance.ui.screens.play

import android.content.res.Configuration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.common.BottomSheetFabContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayScreenFab(
    modifier: Modifier = Modifier,
    scaffoldState: BottomSheetScaffoldState,
    isEnabled: Boolean,
    playAction: PlayAction = PlayAction.PLAY,
    onStopSpeech: () -> Unit,
    onAddPlay: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val fabLabel =
        stringResource(
            when (playAction) {
                PlayAction.PLAY -> R.string.plays_fab
                PlayAction.REPLAY -> R.string.plays_replay_fab
            },
        )
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    BottomSheetFabContainer(
        scaffoldState = scaffoldState,
        modifier = modifier,
        hideWhenRaised = !isPortrait,
    ) {
        ExtendedFloatingActionButton(
            modifier =
                Modifier
                    .testTag("play_fab")
                    .semantics {
                        contentDescription = fabLabel
                        if (!isEnabled) {
                            disabled()
                        }
                    },
            expanded = true,
            onClick = {
                if (isEnabled) {
                    scaffoldState.snackbarHostState.currentSnackbarData?.dismiss()
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStopSpeech()
                    onAddPlay()
                }
            },
            containerColor =
                if (isEnabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
            shape = FloatingActionButtonDefaults.shape,
            elevation = FloatingActionButtonDefaults.elevation(),
            icon = {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
            },
            text = {
                Text(text = fabLabel)
            },
        )
    }
}
