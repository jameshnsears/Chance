package com.github.jameshnsears.chance.ui.screens.set

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import java.io.File

@Composable
fun rememberSetViewModel(
    components: ChanceRepository,
    viewModelStoreOwner: ViewModelStoreOwner? = null,
): SetViewModel {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val importExportService =
        remember(components, appContext.contentResolver) {
            ImportExportService(
                components.repositoryStateStore,
                appContext.contentResolver,
                cacheDir = appContext.cacheDir ?: appContext.filesDir ?: File(System.getProperty("java.io.tmpdir") ?: "."),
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

    val owner =
        viewModelStoreOwner
            ?: context.findActivity()
            ?: (LocalViewModelStoreOwner.current as? ComponentActivity)
    return viewModel(
        viewModelStoreOwner = checkNotNull(owner) { "Activity ViewModelStoreOwner required" },
        key = "SetViewModel-${System.identityHashCode(components)}",
        factory = factory,
    )
}

tailrec fun Context.findActivity(): ComponentActivity? =
    when (this) {
        is ComponentActivity -> this
        is ContextWrapper -> baseContext?.findActivity()
        else -> null
    }
