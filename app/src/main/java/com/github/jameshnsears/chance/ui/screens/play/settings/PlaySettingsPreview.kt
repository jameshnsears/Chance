package com.github.jameshnsears.chance.ui.screens.play.settings

import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun PlaySettingsPreview() {
    ChanceTheme {
        PlaySettingsScreen(
            settings = Settings(),
            onUpdateSetting = {},
            onDismiss = {},
        )
    }
}
