package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun SetBottomSheetContentPreview() {
    ChanceTheme {
        SetBottomSheetContent(
            resize = 2.0f,
            onResizeChanged = {},
            onExport = {},
            onImport = {},
            onReset = {},
            isDatabaseEmpty = false,
        )
    }
}
