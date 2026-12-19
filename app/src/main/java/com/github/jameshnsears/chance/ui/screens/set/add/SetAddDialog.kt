package com.github.jameshnsears.chance.ui.screens.set.add

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.ui.common.SurfaceSystemBars

@Composable
fun SetAddDialog(
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        elementCount: Int,
    ) -> Unit,
    isSaving: Boolean,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var titleTouched by rememberSaveable { mutableStateOf(false) }

    var elementCount by rememberSaveable { mutableStateOf(AppConfig.MIN_SET_ELEMENT_COUNT.toString()) }
    var elementCountTouched by rememberSaveable { mutableStateOf(false) }
    val elementCountInt = elementCount.toIntOrNull() ?: 0
    val isElementCountValid = elementCountInt in AppConfig.MIN_SET_ELEMENT_COUNT..AppConfig.MAX_SET_ELEMENT_COUNT
    val defaultElementValue = AppConfig.MIN_SET_ELEMENT_COUNT.toString()

    val isTitleValid = title.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        SurfaceSystemBars()
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.sets_add_title),
                                style = MaterialTheme.typography.titleLargeEmphasized,
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.sets_add_close),
                                )
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = {
                                    onSave(title, elementCountInt)
                                    onDismiss()
                                },
                                enabled = title.isNotBlank() && isElementCountValid && !isSaving,
                                modifier = Modifier.testTag("set_save_button"),
                            ) {
                                Text(stringResource(R.string.sets_add_save))
                            }
                        },
                        colors =
                            TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                    )
                },
            ) { innerPadding ->
                SetAddDialogContent(
                    innerPadding = innerPadding,
                    title = title,
                    onTitleChange = {
                        title = it
                        titleTouched = true
                    },
                    isTitleValid = isTitleValid || !titleTouched,
                    elementCount = elementCount,
                    onElementCountChange = {
                        elementCount = it
                        elementCountTouched = true
                    },
                    isElementCountValid = isElementCountValid || !elementCountTouched,
                    defaultElementValue = defaultElementValue,
                )
            }
        }
    }
}
