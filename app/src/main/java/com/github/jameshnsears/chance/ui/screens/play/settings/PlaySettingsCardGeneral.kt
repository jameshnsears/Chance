package com.github.jameshnsears.chance.ui.screens.play.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
fun PlaySettingsCardGeneral(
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
                    .padding(top = 16.dp, bottom = 16.dp),
        ) {
            Row(Modifier.padding(start = 16.dp, end = 16.dp)) {
                SwitchRow(
                    titleRes = R.string.plays_settings_index_time,
                    checked = settings.playIndexTime,
                    onCheckedChange = { checked ->
                        onUpdateSetting { it.copy(playIndexTime = checked) }
                    },
                )
            }

            Row(Modifier.padding(start = 16.dp, end = 16.dp)) {
                SwitchRow(
                    titleRes = R.string.plays_settings_score,
                    checked = settings.total,
                    onCheckedChange = { checked ->
                        onUpdateSetting { it.copy(total = checked) }
                    },
                )
            }

            Row(Modifier.padding(start = 16.dp, end = 16.dp)) {
                SwitchRow(
                    titleRes = R.string.plays_settings_score_tts,
                    checked = settings.totalTTS,
                    enabled = settings.total,
                    onCheckedChange = { checked ->
                        onUpdateSetting { it.copy(totalTTS = checked) }
                    },
                )
            }

            Row(Modifier.padding(start = 16.dp, end = 16.dp)) {
                SwitchRow(
                    titleRes = R.string.plays_settings_shuffle,
                    checked = settings.shuffleSets,
                    onCheckedChange = { checked ->
                        onUpdateSetting { it.copy(shuffleSets = checked) }
                    },
                )
            }

            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp),
            ) {
                SwitchRow(
                    titleRes = R.string.plays_settings_history,
                    checked = settings.history,
                    onCheckedChange = { checked ->
                        onUpdateSetting { it.copy(history = checked) }
                    },
                )
            }
        }
    }
}
