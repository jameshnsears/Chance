package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
fun SetScreenFab(
    scaffoldState: BottomSheetScaffoldState,
    isSaving: Boolean,
    onAddSet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val fabContentDescription = stringResource(R.string.sets_add_fab)
    BottomSheetFabContainer(
        scaffoldState = scaffoldState,
        modifier = modifier,
        hideWhenRaised = true,
    ) {
        ExtendedFloatingActionButton(
            modifier =
                Modifier
                    .testTag("set_fab")
                    .semantics {
                        contentDescription = fabContentDescription
                        if (isSaving) {
                            disabled()
                        }
                    },
            expanded = true,
            onClick = {
                if (!isSaving) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAddSet()
                }
            },
            containerColor =
                if (isSaving) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    FloatingActionButtonDefaults.containerColor
                },
            shape = FloatingActionButtonDefaults.shape,
            elevation = FloatingActionButtonDefaults.elevation(),
            icon = {
                Icon(Icons.Default.Add, contentDescription = null)
            },
            text = { Text(stringResource(R.string.sets_add_fab)) },
        )
    }
}
