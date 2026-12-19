package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun CollectionRowPreview() {
    ChanceTheme {
        CollectionRow(
            collection =
                ChanceCollection(
                    uuid = "1",
                    name = "Collection Name 123 234 345 456 567 678",
                ),
            onEdit = {},
            onDelete = {},
            onClone = {},
        )
    }
}
