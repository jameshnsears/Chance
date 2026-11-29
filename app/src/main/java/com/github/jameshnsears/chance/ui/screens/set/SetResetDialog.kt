package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.jameshnsears.chance.R

@Composable
fun SetResetDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.sets_bottom_sheet_reset_title))
        },
        text = {
            Text(text = stringResource(R.string.sets_bottom_sheet_reset_message))
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                },
            ) {
                Text(
                    text = stringResource(R.string.sets_bottom_sheet_reset_confirm),
                    color = MaterialTheme.colorScheme.error,
                )

            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
            ) {
                Text(text = stringResource(R.string.sets_bottom_sheet_reset_cancel))
            }
        },
    )
}
