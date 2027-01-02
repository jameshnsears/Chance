package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun PlayRowMenuPreview() {
    ChanceTheme {
        Box {
            PlayRowMenuPopup(
                expanded = true,
                onDismissRequest = {},
                sets =
                    listOf(
                        "set-1" to "First set",
                        "set-2" to "An unusually long set title that should be truncated",
                    ),
                playedSetUuids = setOf("set-1"),
                onEditSetRules = {},
            )
        }
    }
}
