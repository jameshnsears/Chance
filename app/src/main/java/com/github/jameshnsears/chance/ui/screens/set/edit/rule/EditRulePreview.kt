package com.github.jameshnsears.chance.ui.screens.set.edit.rule

import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditState
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun EditRulePreview() {
    ChanceTheme {
        EditRule(
            state =
                SetEditState(
                    ChanceSet(
                        uuid = "123",
                        title = "Preview Set",
                        discard = true,
                        explode = true,
                    ),
                ),
            onRestoreSet = {},
        )
    }
}
