package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import java.io.File

@PreviewLightDark
@Composable
fun SetScreenAppStartupPreview() {
    val context = LocalContext.current.applicationContext

    val repository = remember { RepositoryFactory.buildPreview() }
    val importExportService =
        remember(repository, context.contentResolver) {
            ImportExportService(
                repository.repositoryStateStore,
                context.contentResolver,
                cacheDir = context.cacheDir ?: context.filesDir ?: File(System.getProperty("java.io.tmpdir") ?: "."),
            )
        }
    val setViewModelFactory =
        remember(repository, importExportService) {
            SetViewModel.Factory(
                repository.setRepository,
                repository.settingsRepository,
                importExportService,
                repository.imageRepository,
                repository.playRepository,
            )
        }
    val setViewModel: SetViewModel = viewModel(factory = setViewModelFactory)

    MaterialTheme {
        SetScreen(
            setViewModel = setViewModel,
        )
    }
}
