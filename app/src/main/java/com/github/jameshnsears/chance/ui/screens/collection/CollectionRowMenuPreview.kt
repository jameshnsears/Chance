package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun CollectionRowMenuPreview() {
    ChanceTheme {
        Box {
            CollectionRowMenu(
                expanded = true,
                onDismissRequest = {},
                onClone = {},
                onDeleteRequest = {},
            )
        }
    }
}
