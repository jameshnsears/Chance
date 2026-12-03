package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.BuildConfig
import com.github.jameshnsears.chance.R

@Composable
fun SetBottomSheetContent(
    resize: Float = 2.0f,
    onResizeChanged: (Float) -> Unit = {},
    onExport: () -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit,
    isDatabaseEmpty: Boolean,
) {
    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topPadding = if (navigationBarsBottom > 32.dp) 34.dp else 12.dp

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(min = 256.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp, top = topPadding, end = 16.dp),
    ) {
        SetBottomSheetScaleSection(
            resize = resize,
            onResizeChanged = onResizeChanged,
            isDatabaseEmpty = isDatabaseEmpty,
        )

        HorizontalDivider()

        SetBottomSheetActionsSection(
            onExport = onExport,
            onImport = onImport,
            onReset = onReset,
            isDatabaseEmpty = isDatabaseEmpty,
        )

        HorizontalDivider()

        SetBottomSheetAboutSection()
    }
}

@Composable
private fun SetBottomSheetScaleSection(
    resize: Float,
    onResizeChanged: (Float) -> Unit,
    isDatabaseEmpty: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.sets_bottom_sheet_scale),
                style = MaterialTheme.typography.labelLarge,
                color =
                    if (isDatabaseEmpty) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
            )

            val enabled = !isDatabaseEmpty
            val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            val inactiveColor = if (enabled) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

            val sliderState =
                remember {
                    SliderState(
                        value = resize,
                        trackRange = 0.5f..5.0f,
                    )
                }

            LaunchedEffect(resize) {
                sliderState.value = resize
            }

            Slider(
                state = sliderState,
                onValueChange = { newZoom ->
                    onResizeChanged(newZoom)
                },
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                enabled = enabled,
                thumb = {
                    Box(
                        modifier =
                            Modifier
                                .size(20.dp)
                                .background(
                                    color = activeColor,
                                    shape = CircleShape,
                                ),
                    )
                },
                track = { state ->
                    val fraction =
                        (state.value - state.trackRange.start) /
                            (state.trackRange.endInclusive - state.trackRange.start)

                    Canvas(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(4.dp),
                    ) {
                        val width = size.width
                        val height = size.height
                        val activeWidth = width * fraction.coerceIn(0f, 1f)

                        drawRoundRect(
                            color = inactiveColor,
                            topLeft = Offset(0f, 0f),
                            size = Size(width, height),
                            cornerRadius = CornerRadius(height / 2, height / 2),
                        )

                        if (activeWidth > 0f) {
                            drawRoundRect(
                                color = activeColor,
                                topLeft = Offset(0f, 0f),
                                size = Size(activeWidth, height),
                                cornerRadius = CornerRadius(height / 2, height / 2),
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun SetBottomSheetActionsSection(
    onExport: () -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit,
    isDatabaseEmpty: Boolean,
) {
    val modifier = Modifier.width(170.dp)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            FilledTonalButton(
                onClick = onExport,
                modifier = modifier,
                enabled = !isDatabaseEmpty,
                shape = MaterialTheme.shapes.large,
                border = ButtonDefaults.outlinedButtonBorder(enabled = true),
            ) {
                Text(
                    text = stringResource(R.string.sets_bottom_sheet_export),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Spacer(modifier = Modifier.width(24.dp))

            FilledTonalButton(
                onClick = onImport,
                modifier = modifier,
                shape = MaterialTheme.shapes.large,
                border = ButtonDefaults.outlinedButtonBorder(enabled = true),
            ) {
                Text(
                    text = stringResource(R.string.sets_bottom_sheet_import),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        HorizontalDivider()

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            OutlinedButton(
                onClick = onReset,
                modifier = modifier,
                shape = MaterialTheme.shapes.large,
                border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
            ) {
                Text(
                    text = stringResource(R.string.sets_bottom_sheet_reset),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun SetBottomSheetAboutSection() {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SelectionContainer {
                Text(
                    text = "${BuildConfig.GIT_HASH}-${BuildConfig.VARIANT}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
        ) {
            IconButton(
                onClick = {
                    uriHandler.openUri("http://github.com/jameshnsears/chance")
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.setup_github_logo),
                    contentDescription = stringResource(R.string.sets_bottom_sheet_github),
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
