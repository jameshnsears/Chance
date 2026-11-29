package com.github.jameshnsears.chance.ui.screens.set.edit

import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun SetEditDialogPreview() {
    ChanceTheme {
        SetEditDialogContent(
            set =
                ChanceSet(
                    uuid = "123",
                    title = "Preview Set",
                ),
            elements = emptyList(),
            images = listOf(Image(uuid = "456", svg = null)),
            onDismiss = {},
            onSave = { _, _, _ -> },
            onRestoreSet = {},
            isSaving = false,
            initialTabIndex = 0,
            initialImageUuid = "456",
        )
    }
}
