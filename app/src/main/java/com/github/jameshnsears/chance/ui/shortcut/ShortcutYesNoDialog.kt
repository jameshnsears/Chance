package com.github.jameshnsears.chance.ui.shortcut

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.jameshnsears.chance.R

@Composable
fun YesNoDialog(
    isThumbDown: Boolean,
    contentDescription: String,
    onDismiss: () -> Unit,
) {
    val painterResource =
        when (isThumbDown) {
            true -> painterResource(id = R.drawable.shortcut_no)
            else -> painterResource(id = R.drawable.shortcut_yes)
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .clickable(
                    onClick = onDismiss,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Dialog(
            onDismissRequest = onDismiss,
            properties =
                DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
        ) {
            Image(
                painter = painterResource,
                contentDescription = contentDescription,
                colorFilter = ColorFilter.tint(Color.White),
                modifier =
                    Modifier
                        .size(256.dp)
                        .clickable(
                            onClick = onDismiss,
                        ),
            )
        }
    }
}
