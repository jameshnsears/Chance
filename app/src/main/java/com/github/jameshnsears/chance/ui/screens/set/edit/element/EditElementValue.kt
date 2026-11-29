package com.github.jameshnsears.chance.ui.screens.set.edit.element

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.ui.common.InfoMessage
import com.github.jameshnsears.chance.ui.common.MAX_NUMERIC_INPUT_DIGITS
import com.github.jameshnsears.chance.ui.common.NumericOutlinedTextField
import com.github.jameshnsears.chance.ui.screens.set.edit.ElementEditState

@Composable
fun EditElementValue(elementState: ElementEditState) {
    val defaultOverrideValue = elementState.value.toString()
    val overrideValueInt = elementState.valueOverride.toIntOrNull()
    val isOverrideValueValid =
        elementState.valueOverride.isNotEmpty() &&
            elementState.valueOverride != "-" &&
            overrideValueInt != null &&
            overrideValueInt in AppConfig.MIN_ELEMENT_VALUE_OVERRIDE..AppConfig.MAX_ELEMENT_VALUE_OVERRIDE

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
                        .testTag("set_edit_element_value_field"),
                value = elementState.valueOverride,
                onValueChange = {
                    elementState.valueOverride = it
                    elementState.valueOverrideTouched = true
                },
                isValueValid = isOverrideValueValid || !elementState.valueOverrideTouched,
                R.string.element_edit_value,
                R.drawable.element_value_override,
                MAX_NUMERIC_INPUT_DIGITS,
                supportingTextId = R.string.element_edit_value_supporting_text,
                defaultValue = defaultOverrideValue,
                allowNegative = true,
                showStepper = true,
                minLimit = AppConfig.MIN_ELEMENT_VALUE_OVERRIDE,
                maxLimit = AppConfig.MAX_ELEMENT_VALUE_OVERRIDE,
            )

            InfoMessage(
                messages =
                    listOf(
                        stringResource(R.string.element_edit_value_label_info),
                    ),
            )
        }
    }
}
