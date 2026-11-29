package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.isDatabaseFailure
import com.github.jameshnsears.chance.ui.common.SurfaceSystemBars
import com.github.jameshnsears.chance.ui.common.error.createErrorShareChooserIntent
import com.github.jameshnsears.chance.ui.common.error.localizedMessage
import com.github.jameshnsears.chance.ui.common.error.localizedValidationError

@Composable
fun SetErrorDialog(
    error: ChanceError?,
    onDismiss: () -> Unit,
    onRecreateDatabase: () -> Unit = {},
    onExportBackup: () -> Unit = {},
) {
    if (error == null) return

    var showRecreateConfirmation by remember(error) { mutableStateOf(false) }
    val context = LocalContext.current

    if (showRecreateConfirmation) {
        AlertDialog(
            onDismissRequest = { showRecreateConfirmation = false },
            title = { Text(stringResource(R.string.sets_screen_recreate_database_title)) },
            text = { Text(stringResource(R.string.sets_screen_recreate_database_message)) },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onExportBackup) {
                        Text(stringResource(R.string.sets_screen_export_backup))
                    }
                    TextButton(onClick = { showRecreateConfirmation = false }) {
                        Text(stringResource(R.string.sets_bottom_sheet_reset_cancel))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRecreateConfirmation = false
                        onDismiss()
                        onRecreateDatabase()
                    },
                ) {
                    Text(stringResource(R.string.sets_screen_recreate_database_confirm))
                }
            },
        )
    } else {
        val isImportError =
            error.code in
                setOf(
                    "validation",
                    "json_parse",
                    "import_version",
                    "import_file",
                    "import_limit",
                    "import_persistence",
                    "import_unexpected",
                    "defaults_persistence",
                )
        val titleRes =
            if (isImportError) {
                R.string.sets_screen_error_import_title
            } else {
                R.string.sets_screen_error
            }
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                SurfaceSystemBars()
                Text(stringResource(titleRes))
            },
            text = {
                if (error.code == "validation") {
                    SelectionContainer {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 300.dp),
                        ) {
                            Text(
                                text =
                                    pluralStringResource(
                                        R.plurals.error_import_validation_prefix,
                                        error.validationErrors.size,
                                        error.validationErrors.size,
                                    ),
                                modifier = Modifier.testTag("import-validation-prefix"),
                            )
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 264.dp)
                                        .horizontalScroll(rememberScrollState())
                                        .verticalScroll(rememberScrollState())
                                        .testTag("import-error-content"),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                error.validationErrors.forEach { validationError ->
                                    Text(validationError.localizedValidationError())
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp)
                                .horizontalScroll(rememberScrollState())
                                .verticalScroll(rememberScrollState())
                                .testTag("import-error-content"),
                    ) {
                        SelectionContainer {
                            Text(error.localizedMessage())
                        }
                    }
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isImportError) {
                        val chooserTitle = stringResource(R.string.sets_screen_share_chooser_title)
                        IconButton(
                            onClick = {
                                val chooser =
                                    createErrorShareChooserIntent(
                                        error,
                                        context,
                                        chooserTitle,
                                    )
                                context.startActivity(chooser)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.sets_screen_share_errors),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (error.isDatabaseFailure()) {
                        TextButton(onClick = { showRecreateConfirmation = true }) {
                            Text(stringResource(R.string.sets_screen_recreate_database))
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.sets_screen_ok))
                    }
                }
            },
        )
    }
}
