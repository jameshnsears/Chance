package com.github.jameshnsears.chance.ui.screens.play.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.ui.common.SwitchRow

@Composable
fun PlaySettingsCardElement(
    settings: Settings,
    onUpdateSetting: ((Settings) -> Settings) -> Unit,
) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
        ) {
            SwitchRow(
                iconRes = R.drawable.collection_title,
                titleRes = R.string.plays_settings_collection_title,
                checked = settings.collectionTitle,
                onCheckedChange = { checked ->
                    onUpdateSetting { it.copy(collectionTitle = checked) }
                },
            )

            SwitchRow(
                iconRes = R.drawable.set_title,
                titleRes = R.string.plays_settings_set_title,
                checked = settings.setTitle,
                onCheckedChange = { checked ->
                    onUpdateSetting { it.copy(setTitle = checked) }
                },
            )

            SwitchRow(
                iconRes = R.drawable.element_value_override,
                titleRes = R.string.plays_settings_element_value,
                checked = settings.elementScore,
                onCheckedChange = { checked ->
                    onUpdateSetting { it.copy(elementScore = checked) }
                },
            )

            SwitchRow(
                iconRes = R.drawable.element_image,
                titleRes = R.string.plays_settings_element_image,
                checked = settings.elementSVG,
                onCheckedChange = { checked ->
                    onUpdateSetting { it.copy(elementSVG = checked) }
                },
            )

            SwitchRow(
                iconRes = R.drawable.element_description,
                titleRes = R.string.plays_settings_element_description,
                checked = settings.elementDescription,
                onCheckedChange = { checked ->
                    onUpdateSetting { it.copy(elementDescription = checked) }
                },
            )

            SwitchRow(
                titleRes = R.string.plays_settings_rule,
                checked = settings.rules,
                onCheckedChange = { checked ->
                    onUpdateSetting { it.copy(rules = checked) }
                },
            )
        }
    }
}
