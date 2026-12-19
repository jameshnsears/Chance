package com.github.jameshnsears.chance.ui.screens.collection.add

import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun CollectionAddDialogPreview() {
    ChanceTheme {
        CollectionAddDialogContent(
            sets =
                listOf(
                    ChanceSet(uuid = "1", title = "D1"),
                    ChanceSet(uuid = "2", title = "D2"),
                    ChanceSet(uuid = "3", title = "D3"),
                    ChanceSet(uuid = "4", title = "D4"),
                    ChanceSet(uuid = "5", title = "D5"),
                ),
            onDismiss = {},
            onSave = { _, _, _ -> },
            isSaving = false,
        )
    }
}
