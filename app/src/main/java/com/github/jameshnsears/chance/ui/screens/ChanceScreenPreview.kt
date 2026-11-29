package com.github.jameshnsears.chance.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.navigation.CollectionRoute
import com.github.jameshnsears.chance.ui.navigation.Navigator
import com.github.jameshnsears.chance.ui.navigation.PlayRoute
import com.github.jameshnsears.chance.ui.navigation.SetRoute
import com.github.jameshnsears.chance.ui.navigation.rememberNavigationState
import com.github.jameshnsears.chance.ui.screens.set.SetScreen
import com.github.jameshnsears.chance.ui.screens.set.SetViewModel
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import java.io.File

@PreviewLightDark
@Composable
fun ChanceScreenPreview() {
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

    val navigationState =
        rememberNavigationState(
            startRoute = SetRoute,
            topLevelRoutes = setOf(SetRoute, CollectionRoute, PlayRoute),
        )
    val navigator = remember(navigationState) { Navigator(navigationState) }

    ChanceTheme {
        ChanceContainerScreen(navigator = navigator) {
            SetScreen(
                setViewModel = setViewModel,
            )
        }
    }
}
