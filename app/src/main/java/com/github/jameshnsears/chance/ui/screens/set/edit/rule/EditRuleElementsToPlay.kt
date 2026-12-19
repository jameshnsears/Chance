package com.github.jameshnsears.chance.ui.screens.set.edit.rule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.ui.common.InfoMessage
import com.github.jameshnsears.chance.ui.common.MAX_NUMERIC_INPUT_DIGITS
import com.github.jameshnsears.chance.ui.common.NumericOutlinedTextField

@Composable
fun EditRuleElementsToPlay(
    turns: String,
    onTurnsChange: (String) -> Unit,
    isTurnsValid: Boolean,
    availableElementCount: Int,
    isDecommissioned: Boolean,
    turnsWhenRestored: Int,
) {
    var turnsValue by remember { mutableStateOf(turns) }
    var turnValueTouched by remember { mutableStateOf(false) }
    LaunchedEffect(turns) {
        if (turns != turnsValue) {
            turnsValue = turns
        }
    }
    val defaultTurnValue = if (isDecommissioned) "0" else "1"
    LaunchedEffect(isDecommissioned) {
        if (isDecommissioned && turns != "0") {
            turnsValue = "0"
            onTurnsChange("0")
        } else if (!isDecommissioned && turns == "0") {
            turnsValue = turnsWhenRestored.toString()
            onTurnsChange(turnsWhenRestored.toString())
        }
    }
    LaunchedEffect(turns, isTurnsValid) {
        if (turnValueTouched && !isTurnsValid && turns.toIntOrNull() != null) {
            turnsValue = defaultTurnValue
            onTurnsChange(defaultTurnValue)
        }
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            NumericOutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = turnsValue,
                onValueChange = {
                    turnsValue = it
                    turnValueTouched = true
                    onTurnsChange(it)
                },
                isValueValid = isTurnsValid || !turnValueTouched,
                labelId = R.string.set_edit_rules_turns,
                maxDigitsLength = MAX_NUMERIC_INPUT_DIGITS,
                supportingTextId = R.string.set_edit_rules_turns_leading,
                defaultValue = defaultTurnValue,
                allowNegative = true,
                supportingText =
                    if (isDecommissioned) {
                        "0"
                    } else {
                        stringResource(R.string.set_edit_rules_turns_leading, availableElementCount)
                    },
                showStepper = true,
                minLimit = if (isDecommissioned) 0 else AppConfig.MIN_SET_TURNS,
                maxLimit = if (isDecommissioned) 0 else maxOf(1, availableElementCount),
            )

            InfoMessage(
                messages =
                    listOf(
                        stringResource(R.string.set_edit_rules_turns_info),
                    ),
            )
        }
    }
}
