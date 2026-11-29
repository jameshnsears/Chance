package com.github.jameshnsears.chance.ui.screens.set.edit.rule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.ui.common.InfoMessage
import com.github.jameshnsears.chance.ui.common.MAX_NUMERIC_INPUT_DIGITS
import com.github.jameshnsears.chance.ui.common.NumericOutlinedTextField

@Composable
fun EditRuleScoreModifier(
    modifyScoreValue: String,
    isModifyScoreValueValid: Boolean,
    onModifyScoreValueChange: (String) -> Unit,
) {
    val defaultOverrideValue = "0"
    var overrideValueTouched by remember { mutableStateOf(false) }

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
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("set_edit_score_modifier_field"),
                value = modifyScoreValue,
                onValueChange = {
                    onModifyScoreValueChange(it)
                    overrideValueTouched = true
                },
                isValueValid = isModifyScoreValueValid || !overrideValueTouched,
                labelId = R.string.set_edit_rules_modify_score_value,
                leadingIconId = R.drawable.rule_score_modifier,
                maxDigitsLength = MAX_NUMERIC_INPUT_DIGITS,
                supportingTextId = R.string.element_edit_value_supporting_text,
                defaultValue = defaultOverrideValue,
                allowNegative = true,
                showStepper = true,
                minLimit = AppConfig.MIN_MODIFY_SCORE_VALUE,
                maxLimit = AppConfig.MAX_MODIFY_SCORE_VALUE,
            )

            InfoMessage(
                messages =
                    listOf(
                        stringResource(R.string.set_edit_rules_modify_score_value_info),
                    ),
            )
        }
    }
}
