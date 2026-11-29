package com.github.jameshnsears.chance.ui.screens.set.edit.rule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditState

@Composable
fun EditRule(
    state: SetEditState,
    onRestoreSet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.set_edit_rules_basic),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                EditRuleElementsToPlay(
                    turns = state.turns,
                    onTurnsChange = { state.turns = it },
                    isTurnsValid = state.isTurnsValid,
                    availableElementCount = state.availableElementCount,
                    isDecommissioned = state.isSetDecommissioned,
                    turnsWhenRestored = state.turnsWhenRestored,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.set_edit_rules_discard),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            EditRuleDiscard(
                discard = state.discard,
                onDiscardChange = { state.discard = it },
                recycle = state.recycle,
                onRecycleChange = { state.recycle = it },
                onRestoreSet = {
                    state.restoreDiscardedElements()
                    onRestoreSet()
                },
                hasElementsToRestore = state.discardedElementUuids.isNotEmpty(),
                isDecommissioned = state.isSetDecommissioned,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.set_edit_rules_score),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            EditRuleScoreModifier(
                modifyScoreValue = state.modifyScoreValue,
                isModifyScoreValueValid = state.isModifyScoreValueValid,
                onModifyScoreValueChange = { state.modifyScoreValue = it },
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.set_edit_rules_explode),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            EditRuleExplode(
                explode = state.explode,
                onExplodeChange = { state.explode = it },
                explodeWhen = state.explodeWhen,
                onExplodeWhenChange = { state.explodeWhen = it },
                explodeValue = state.explodeValue,
                onExplodeValueChange = { state.explodeValue = it },
                explodeValueOptions = state.elementScoreValues,
            )
        }
    }
}
