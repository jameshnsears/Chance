package com.github.jameshnsears.chance.ui.common

import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val REPEAT_INTERVAL_MILLIS = 100L

@Composable
fun RepeatableIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val latestOnClick by rememberUpdatedState(onClick)
    val latestEnabled by rememberUpdatedState(enabled)
    val longPressTimeoutMillis = LocalViewConfiguration.current.longPressTimeoutMillis
    var repeatedOnPress by remember { mutableStateOf(false) }

    LaunchedEffect(interactionSource, longPressTimeoutMillis) {
        var activePress: PressInteraction.Press? = null
        var repeatJob: Job? = null

        interactionSource.interactions.collect { interaction: Interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    activePress = interaction
                    repeatedOnPress = false
                    repeatJob?.cancel()
                    repeatJob =
                        this@LaunchedEffect.launch {
                            delay(longPressTimeoutMillis.milliseconds)
                            if (activePress == interaction && latestEnabled) {
                                repeatedOnPress = true
                                while (activePress == interaction && latestEnabled) {
                                    latestOnClick()
                                    delay(REPEAT_INTERVAL_MILLIS.milliseconds)
                                }
                            }
                        }
                }

                is PressInteraction.Release -> {
                    if (activePress == interaction.press) {
                        activePress = null
                        repeatJob?.cancel()
                    }
                }

                is PressInteraction.Cancel -> {
                    if (activePress == interaction.press) {
                        activePress = null
                        repeatJob?.cancel()
                    }
                }
            }
        }
    }

    IconButton(
        onClick = {
            if (repeatedOnPress) {
                repeatedOnPress = false
            } else {
                latestOnClick()
            }
        },
        modifier = modifier,
        enabled = enabled,
        interactionSource = interactionSource,
        content = content,
    )
}
