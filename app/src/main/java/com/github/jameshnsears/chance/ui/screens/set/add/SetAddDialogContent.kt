package com.github.jameshnsears.chance.ui.screens.set.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.ui.common.plus
import com.github.jameshnsears.chance.ui.screens.set.common.SetOutlinedTextField

@Composable
fun SetAddDialogContent(
    innerPadding: PaddingValues,
    title: String,
    onTitleChange: (String) -> Unit,
    isTitleValid: Boolean,
    elementCount: String,
    onElementCountChange: (String) -> Unit,
    isElementCountValid: Boolean,
    defaultElementValue: String,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding.plus(PaddingValues(16.dp)))
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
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
                SetOutlinedTextField(
                    title = title,
                    onTitleChange = onTitleChange,
                    isTitleValid = isTitleValid,
                    elementCount = elementCount,
                    onElementCountChange = onElementCountChange,
                    isElementCountValid = isElementCountValid,
                    defaultElementValue = defaultElementValue,
                )
            }
        }
    }
}
