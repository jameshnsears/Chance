package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.github.jameshnsears.chance.R

@Composable
fun CollectionDialogTopBar(
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    isSaveValid: Boolean,
) {
    CenterAlignedTopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLargeEmphasized) },
        navigationIcon = {
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.collection_edit_close),
                )
            }
        },
        actions = {
            TextButton(
                onClick = onSave,
                enabled = isSaveValid,
                modifier = Modifier.testTag("collection_save_button"),
            ) {
                Text(
                    stringResource(R.string.collections_add_save),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    )
}
