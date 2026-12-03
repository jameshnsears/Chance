package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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

@Composable
fun CollectionScreenFab(
    isAddEnabled: Boolean,
    onAddCollection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val fabContentDescription = stringResource(R.string.collections_add_fab)
    ExtendedFloatingActionButton(
        modifier =
            modifier
                .testTag("collection_fab")
                .semantics {
                    contentDescription = fabContentDescription
                    if (!isAddEnabled) {
                        disabled()
                    }
                },
        expanded = true,
        onClick = {
            if (isAddEnabled) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                onAddCollection()
            }
        },
        icon = { Icon(Icons.Default.Add, contentDescription = null) },
        text = { Text(text = stringResource(R.string.collections_add_fab)) },
        containerColor =
            if (isAddEnabled) {
                FloatingActionButtonDefaults.containerColor
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
        shape = FloatingActionButtonDefaults.shape,
        elevation = FloatingActionButtonDefaults.elevation(),
    )
}
