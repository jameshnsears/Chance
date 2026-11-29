package com.github.jameshnsears.chance.ui.screens.collection.edit

import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun CollectionEditDialogPreview() {
    ChanceTheme {
        CollectionEditDialogContent(
            collection =
                ChanceCollection(
                    uuid = "1",
                    name = "My Collection",
                    notes = "Preview notes for this collection",
                ),
            sets =
                listOf(
                    ChanceSet(uuid = "1", title = "D6 with some long text"),
                    ChanceSet(uuid = "2", title = "D20"),
                    ChanceSet(uuid = "3", title = "Coin"),
                ),
            initialSetInstances = mapOf("1" to 1),
            onDismiss = {},
            onSave = { _, _, _ -> },
            isSaving = false,
        )
    }
}
