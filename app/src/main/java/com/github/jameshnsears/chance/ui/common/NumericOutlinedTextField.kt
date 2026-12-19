package com.github.jameshnsears.chance.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R

const val MAX_NUMERIC_INPUT_DIGITS = 4

@Composable
fun NumericOutlinedTextField(
    modifier: Modifier = Modifier,
    value: String,
    onValueChange: (String) -> Unit,
    isValueValid: Boolean,
    labelId: Int,
    leadingIconId: Int? = null,
    maxDigitsLength: Int,
    supportingTextId: Int,
    defaultValue: String,
    allowNegative: Boolean = false,
    supportingText: String? = null,
    showStepper: Boolean = false,
    minLimit: Int = 1,
    maxLimit: Int = 1000,
) {
    var previousFocusState by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val filtered =
                if (allowNegative) {
                    input.filterIndexed { index, char ->
                        char.isDigit() || (index == 0 && char == '-')
                    }
                } else {
                    input.filter { it.isDigit() }
                }

            val digits = filtered.filter { it.isDigit() }
            if (digits.length <= maxDigitsLength) {
                onValueChange(filtered)
            }
        },
        isError = !isValueValid,
        label = { Text(stringResource(labelId)) },
        colors = cardOutlinedTextFieldColors(),
        modifier =
            modifier.onFocusChanged { focusState ->
                if (!focusState.isFocused && previousFocusState) {
                    if (!isValueValid || value.isEmpty() || value == "-") {
                        onValueChange(defaultValue)
                    }
                }
                previousFocusState = focusState.isFocused
            },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        leadingIcon =
            leadingIconId?.let { iconId ->
                { Icon(painter = painterResource(id = iconId), contentDescription = null) }
            },
        supportingText = {
            Text(
                text = supportingText ?: stringResource(supportingTextId),
                color = if (isValueValid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            )
        },
        trailingIcon = {
            NumericTrailingIcon(
                isValueValid = isValueValid,
                showStepper = showStepper,
                value = value,
                defaultValue = defaultValue,
                limits = minLimit..maxLimit,
                onValueChange = onValueChange,
            )
        },
    )
}

@Composable
private fun NumericTrailingIcon(
    isValueValid: Boolean,
    showStepper: Boolean,
    value: String,
    defaultValue: String,
    limits: IntRange,
    onValueChange: (String) -> Unit,
) {
    if (!isValueValid) {
        Icon(
            painter = painterResource(id = R.drawable.info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )
    } else if (showStepper) {
        val minLimit = limits.first
        val maxLimit = limits.last
        val current = value.toIntOrNull() ?: defaultValue.toIntOrNull() ?: minLimit
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RepeatableIconButton(
                onClick = {
                    if (current > minLimit) {
                        onValueChange((current - 1).toString())
                    }
                },
                enabled = current > minLimit,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = stringResource(R.string.collection_add_decrease),
                )
            }
            RepeatableIconButton(
                onClick = {
                    if (current < maxLimit) {
                        onValueChange((current + 1).toString())
                    }
                },
                enabled = current < maxLimit,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.collection_add_increase),
                )
            }
        }
    } else if (value.isNotEmpty()) {
        IconButton(onClick = { onValueChange(defaultValue) }) {
            Icon(
                painter = painterResource(id = R.drawable.cancel),
                contentDescription = stringResource(R.string.common_reset_to_default),
            )
        }
    }
}
