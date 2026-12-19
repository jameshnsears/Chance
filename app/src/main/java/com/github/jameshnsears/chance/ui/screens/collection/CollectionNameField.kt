package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.common.cardOutlinedTextFieldColors

@Composable
fun CollectionNameField(
    name: String,
    onNameChange: (String) -> Unit,
    isNameValid: Boolean,
    onNameTouched: () -> Unit,
    onClearName: () -> Unit,
) {
    var nameFocused by remember { mutableStateOf(value = false) }
    var textFieldValue by remember(name) {
        mutableStateOf(TextFieldValue(text = name, selection = TextRange(name.length)))
    }

    OutlinedTextField(
        value = textFieldValue,
        onValueChange = { newValue ->
            textFieldValue = newValue
            onNameChange(newValue.text)
        },
        isError = !isNameValid,
        label = {
            Text(
                text = stringResource(R.string.collections_add_name_label),
                color = if (isNameValid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            )
        },
        colors = cardOutlinedTextFieldColors(),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("collection_name_field")
                .onFocusChanged { focusState ->
                    if (nameFocused && !focusState.isFocused) {
                        onNameTouched()
                    } else if (!nameFocused && focusState.isFocused) {
                        textFieldValue = textFieldValue.copy(selection = TextRange(textFieldValue.text.length))
                    }
                    nameFocused = focusState.isFocused
                },
        singleLine = true,
        leadingIcon = {
            Icon(
                painter = painterResource(id = R.drawable.collection_title),
                contentDescription = null,
            )
        },
        supportingText = {
            Text(
                text = stringResource(R.string.sets_add_name_label_info),
                color = if (isNameValid) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            )
        },
        trailingIcon = {
            if (name.isNotEmpty()) {
                IconButton(onClick = {
                    textFieldValue = TextFieldValue(text = "", selection = TextRange(0))
                    onClearName()
                }) {
                    Icon(
                        painter = painterResource(id = R.drawable.cancel),
                        contentDescription = stringResource(R.string.collection_edit_clear_name),
                    )
                }
            }
        },
    )
}
