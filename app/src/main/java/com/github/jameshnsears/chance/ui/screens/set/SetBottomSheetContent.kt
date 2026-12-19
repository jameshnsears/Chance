package com.github.jameshnsears.chance.ui.screens.set

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.BuildConfig
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.common.isHyperOsDevice
import timber.log.Timber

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
    val context = LocalContext.current
    val clipboardManager = context.getSystemService(ClipboardManager::class.java)
    val versionText = "${BuildConfig.VERSION_NAME}-${BuildConfig.VARIANT}/${BuildConfig.GIT_HASH}"
    val showCopiedToast =
        isHyperOsDevice() ||
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SelectionContainer {
                Text(
                    text = versionText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier.clickable {
                            copyVersionToClipboard(
                                context = context,
                                clipboardManager = clipboardManager,
                                versionText = versionText,
                                showCopiedToast = showCopiedToast,
                            )
                        },
                )
            }
        }

        Column(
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

private fun copyVersionToClipboard(
    context: Context,
    clipboardManager: ClipboardManager?,
    versionText: String,
    showCopiedToast: Boolean,
) {
    val copied =
        try {
            if (clipboardManager == null) {
                false
            } else {
                clipboardManager.setPrimaryClip(
                    ClipData.newPlainText(versionText, versionText),
                )
                true
            }
        } catch (exception: SecurityException) {
            Timber.w(exception, "Unable to copy version text to clipboard")
            false
        }

    when {
        !copied ->
            Toast
                .makeText(context, context.getString(R.string.sets_bottom_sheet_version_copy_failed), Toast.LENGTH_SHORT)
                .show()

        showCopiedToast ->
            Toast
                .makeText(context, context.getString(R.string.sets_bottom_sheet_version_copied), Toast.LENGTH_SHORT)
                .show()
    }
}
