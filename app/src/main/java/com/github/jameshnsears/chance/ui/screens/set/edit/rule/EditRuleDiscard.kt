package com.github.jameshnsears.chance.ui.screens.set.edit.rule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.common.InfoMessage
import com.github.jameshnsears.chance.ui.common.RadioRow
import com.github.jameshnsears.chance.ui.common.SwitchRow

@Composable
fun EditRuleDiscard(
    discard: Boolean,
    onDiscardChange: (Boolean) -> Unit,
    recycle: Boolean,
    onRecycleChange: (Boolean) -> Unit,
    onRestoreSet: () -> Unit,
    hasElementsToRestore: Boolean,
    isDecommissioned: Boolean = false,
) {
    val showForceRestoreConfirmation = remember { mutableStateOf(false) }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SwitchRow(
                iconRes = R.drawable.rule_discard,
                titleRes = R.string.set_edit_rules_discard_discard_it,
                checked = discard,
                onCheckedChange = onDiscardChange,
            )

            if (discard) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.set_edit_rules_discard_when_exhausted),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )

                    Column {
                        RadioRow(
                            titleRes = R.string.set_edit_rules_discard_start_over,
                            selected = recycle,
                            onClick = { onRecycleChange(true) },
                            enabled = !isDecommissioned,
                        )
                    }

                    Column {
                        RadioRow(
                            titleRes = R.string.set_edit_rules_discard_stop,
                            selected = !recycle,
                            onClick = { onRecycleChange(false) },
                        )
                    }
                }

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    OutlinedButton(
                        onClick = { showForceRestoreConfirmation.value = true },
                        enabled = hasElementsToRestore,
                        modifier = Modifier.width(170.dp),
                        shape = MaterialTheme.shapes.large,
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                    ) {
                        Text(
                            text = stringResource(R.string.set_edit_rules_discard_force_restore),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                InfoMessage(
                    messages =
                        listOf(
                            stringResource(R.string.set_edit_rules_discard_info_01),
                        ),
                )
            }
        }

        if (showForceRestoreConfirmation.value) {
            EditRuleForceRestoreDialog(
                onDismiss = { showForceRestoreConfirmation.value = false },
                onConfirm = {
                    onRestoreSet()
                    showForceRestoreConfirmation.value = false
                },
            )
        }
    }
}
