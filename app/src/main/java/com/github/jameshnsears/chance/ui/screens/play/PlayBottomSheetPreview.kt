package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun PlayBottomSheetPreview() {
    ChanceTheme {
        PlayBottomSheetContent(
            setsState =
                AsyncState.Success(
                    listOf(
                        ChanceSet(uuid = "1", title = "D6", selected = true),
                        ChanceSet(uuid = "2", title = "D20", selected = false),
                    ),
                ),
            collectionsState =
                AsyncState.Success(
                    listOf(
                        ChanceCollection(uuid = "3", name = "Collection 1", selected = false),
                    ),
                ),
            onToggleSetSelected = {},
            onToggleCollectionSelected = {},
            onSettingsClicked = {},
            onUndoClicked = {},
            onAllClicked = {},
            isUndoEnabled = true,
        )
    }
}
