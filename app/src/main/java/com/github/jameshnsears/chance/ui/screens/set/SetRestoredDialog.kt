package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.jameshnsears.chance.R

@Composable
fun SetRestoredDialog(
    setTitle: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.plays_set_restored))
        },
        text = {
            Text(text = stringResource(R.string.plays_set_restored_info, setTitle))
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
            ) {
                Text(text = stringResource(R.string.sets_screen_ok))
            }
        },
    )
}
