package com.github.jameshnsears.chance.ui.screens.set.edit.rule

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.github.jameshnsears.chance.R

@Composable
fun EditRuleForceRestoreDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.set_edit_rules_discard_force_restore_title))
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("set_edit_force_restore_confirm"),
            ) {
                Text(text = stringResource(R.string.set_edit_rules_discard_force_restore_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.set_edit_rules_discard_force_restore_cancel))
            }
        },
    )
}
