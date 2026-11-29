package com.github.jameshnsears.chance.ui.screens.set.add

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun SetAddDialogPreview() {
    ChanceTheme {
        SetAddDialogContent(
            innerPadding = PaddingValues(0.dp),
            title = "Preview Set",
            onTitleChange = {},
            isTitleValid = true,
            elementCount = "6",
            onElementCountChange = {},
            isElementCountValid = true,
            defaultElementValue = "2",
        )
    }
}
