package com.github.jameshnsears.chance.ui.screens.set.common

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.ui.common.MAX_NUMERIC_INPUT_DIGITS
import com.github.jameshnsears.chance.ui.common.NumericOutlinedTextField
import com.github.jameshnsears.chance.ui.common.cardOutlinedTextFieldColors

@Composable
fun SetOutlinedTextField(
    title: String,
    onTitleChange: (String) -> Unit,
    isTitleValid: Boolean,
    elementCount: String,
    onElementCountChange: (String) -> Unit,
    isElementCountValid: Boolean,
    defaultElementValue: String,
) {
    Row(Modifier.padding(bottom = 6.dp)) {
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            isError = !isTitleValid,
            label = {
                Text(
                    text = stringResource(R.string.sets_add_name_label),
                    color = if (isTitleValid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
            },
            colors = cardOutlinedTextFieldColors(),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("set_title_field"),
            singleLine = true,
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.set_title),
                    contentDescription = null,
                )
            },
            supportingText = {
                Text(
                    text = stringResource(R.string.sets_add_name_label_info),
                    color = if (isTitleValid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
            },
            trailingIcon = {
                if (title.isNotEmpty()) {
                    IconButton(onClick = { onTitleChange("") }) {
                        Icon(
                            painter = painterResource(id = R.drawable.cancel),
                            contentDescription = stringResource(R.string.sets_add_clear_title),
                        )
                    }
                }
            },
        )
    }

    Row(Modifier.padding(top = 6.dp)) {
        NumericOutlinedTextField(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("set_element_count_field"),
            value = elementCount,
            onValueChange = onElementCountChange,
            isValueValid = isElementCountValid,
            labelId = R.string.sets_add_elements_label,
            maxDigitsLength = MAX_NUMERIC_INPUT_DIGITS,
            supportingTextId = R.string.sets_add_elements_label_info,
            defaultValue = defaultElementValue,
            showStepper = true,
            minLimit = AppConfig.MIN_SET_ELEMENT_COUNT,
            maxLimit = AppConfig.MAX_SET_ELEMENT_COUNT,
        )
    }
}
