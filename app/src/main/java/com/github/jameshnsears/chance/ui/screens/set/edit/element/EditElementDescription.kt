package com.github.jameshnsears.chance.ui.screens.set.edit.element

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.common.SwitchRow
import com.github.jameshnsears.chance.ui.common.cardOutlinedTextFieldColors
import com.github.jameshnsears.chance.ui.screens.set.edit.ElementEditState

@Composable
fun EditElementDescription(
    elementState: ElementEditState,
    onApplyToAll: (String) -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = elementState.description,
                onValueChange = {
                    elementState.description = it
                    if (elementState.useDescriptionForAll) {
                        onApplyToAll(it)
                    }
                },
                label = {
                    Text(
                        text =
                            stringResource(R.string.element_edit_description_label),
                    )
                },
                colors = cardOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.element_description),
                        contentDescription = null,
                    )
                },
            )

            SwitchRow(
                titleRes = R.string.element_edit_description_use_for_all_element,
                checked = elementState.useDescriptionForAll,
                onCheckedChange = { checked ->
                    elementState.useDescriptionForAll = checked
                    if (checked) {
                        onApplyToAll(elementState.description)
                    }
                },
            )
        }
    }
}
