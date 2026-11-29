package com.github.jameshnsears.chance.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun InfoMessage(
    messages: List<String>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        messages.forEach { message ->
            Text(
                modifier =
                    Modifier.padding(
                        top = 12.dp,
                    ),
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
