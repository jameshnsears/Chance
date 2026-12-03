package com.github.jameshnsears.chance.ui.screens.set.edit.set

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.ui.common.InfoMessage
import com.github.jameshnsears.chance.ui.screens.set.common.SetOutlinedTextField
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditState

@Composable
fun EditSet(
    state: SetEditState,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SetOutlinedTextField(
                title = state.title,
                onTitleChange = {
                    state.title = it
                    state.titleTouched = true
                },
                isTitleValid = state.isTitleValid || !state.titleTouched,
                elementCount = state.elementCount,
                onElementCountChange = { state.elementCount = it },
                isElementCountValid = state.isElementCountValid,
                defaultElementValue = AppConfig.MIN_SET_ELEMENT_COUNT.toString(),
            )

            InfoMessage(
                messages =
                    listOf(
                        stringResource(R.string.sets_add_elements_info_01),
                        stringResource(R.string.sets_add_elements_info_02),
                    ),
            )
        }
    }
}
