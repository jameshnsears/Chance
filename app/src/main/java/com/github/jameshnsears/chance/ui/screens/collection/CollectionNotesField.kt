package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.common.cardOutlinedTextFieldColors

@Composable
fun CollectionNotesField(
    notes: String,
    onNotesChange: (String) -> Unit,
    onNotesFocused: () -> Unit,
) {
    OutlinedTextField(
        value = notes,
        onValueChange = onNotesChange,
        label = { Text(stringResource(R.string.collections_add_notes_label)) },
        colors = cardOutlinedTextFieldColors(),
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("collection_notes_field")
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        onNotesFocused()
                    }
                },
        minLines = 3,
    )
}
