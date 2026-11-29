package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import java.io.File

@Composable
fun rememberSetViewModel(components: ChanceRepository): SetViewModel {
    val context = LocalContext.current.applicationContext
    val importExportService =
        remember(components, context.contentResolver) {
            ImportExportService(
                components.repositoryStateStore,
                context.contentResolver,
                cacheDir = context.cacheDir ?: context.filesDir ?: File(System.getProperty("java.io.tmpdir") ?: "."),
            )
        }
    val factory =
        remember(components, importExportService) {
            SetViewModel.Factory(
                components.setRepository,
                components.settingsRepository,
                importExportService,
                components.imageRepository,
                components.playRepository,
            )
        }

    return viewModel(key = "SetViewModel-${System.identityHashCode(components)}", factory = factory)
}
