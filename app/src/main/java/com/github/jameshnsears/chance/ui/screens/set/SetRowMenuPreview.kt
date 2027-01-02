package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun SetRowMenuPreview() {
    ChanceTheme {
        Box {
            SetRowMenu(
                expanded = true,
                onDismissRequest = {},
                onClone = {},
                onDeleteRequest = {},
            )
        }
    }
}
