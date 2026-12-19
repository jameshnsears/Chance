package com.github.jameshnsears.chance.ui.screens

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.ui.common.error.ErrorScreen
import com.github.jameshnsears.chance.ui.initialize.InitializeViewModel
import com.github.jameshnsears.chance.ui.navigation.CollectionRoute
import com.github.jameshnsears.chance.ui.navigation.ErrorRoute
import com.github.jameshnsears.chance.ui.navigation.NavigationStateSnapshot
import com.github.jameshnsears.chance.ui.navigation.NavigationStateStore
import com.github.jameshnsears.chance.ui.navigation.Navigator
import com.github.jameshnsears.chance.ui.navigation.PlayRoute
import com.github.jameshnsears.chance.ui.navigation.SetRoute
import com.github.jameshnsears.chance.ui.navigation.currentStack
import com.github.jameshnsears.chance.ui.navigation.rememberNavigationState
import com.github.jameshnsears.chance.ui.navigation.snapshot
import com.github.jameshnsears.chance.ui.navigation.toEntries
import com.github.jameshnsears.chance.ui.screens.collection.CollectionScreen
import com.github.jameshnsears.chance.ui.screens.play.PlayScreen
import com.github.jameshnsears.chance.ui.screens.play.PlayViewModel
import com.github.jameshnsears.chance.ui.screens.play.rememberPlayViewModel
import com.github.jameshnsears.chance.ui.screens.set.SetScreen
import com.github.jameshnsears.chance.ui.screens.set.SetViewModel
import com.github.jameshnsears.chance.ui.screens.set.rememberSetViewModel
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

@Composable
@OptIn(FlowPreview::class)
fun ChanceScreen(initializeViewModel: InitializeViewModel) {
    val context = LocalContext.current
    val topLevelRoutes = remember { setOf(SetRoute, CollectionRoute, PlayRoute) }
    val navigationStore = remember(context) { NavigationStateStore(context) }
    val restoration = rememberNavigationRestoration(navigationStore, topLevelRoutes)
    if (!restoration.complete) return

    val navigationState =
        rememberNavigationState(
            startRoute = SetRoute,
            topLevelRoutes = topLevelRoutes,
            restoredState = restoration.snapshot,
        )
    val navigator = remember { Navigator(navigationState) }
    val uiState = initializeViewModel.uiState.collectAsStateWithLifecycle()
    var restoredSetUuid by remember { mutableStateOf<String?>(null) }
    var setRestoreRevision by remember { mutableIntStateOf(0) }
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val canNavigateBack =
        (navigationState.topLevelRoute != navigationState.startRoute) ||
            (navigationState.currentStack().size > 1)
    val backEventState =
        rememberNavigationEventState(
            currentInfo = NavigationEventInfo.None,
            backInfo = if (canNavigateBack) listOf(NavigationEventInfo.None) else emptyList(),
        )

    LaunchedEffect(navigationState.topLevelRoute) {
        try {
            navigationStore.save(navigationState.snapshot())
        } catch (exception: IOException) {
            Timber.e(exception, "Unable to persist navigation state on top-level route change")
        }
    }

    DisposableEffect(lifecycleOwner, navigationStore, navigationState) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE) {
                    coroutineScope.launch {
                        try {
                            navigationStore.save(navigationState.snapshot())
                        } catch (exception: IOException) {
                            Timber.e(exception, "Unable to persist navigation state on pause")
                        }
                    }
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(navigationStore, navigationState) {
        snapshotFlow { navigationState.snapshot() }
            .debounce(100.milliseconds)
            .distinctUntilChanged()
            .collect { snapshot ->
                try {
                    navigationStore.save(snapshot)
                } catch (exception: IOException) {
                    Timber.e(exception, "Unable to persist navigation state")
                }
            }
    }

    ChanceAppEffects(uiState.value, navigator)

    ChanceTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            NavigationBackHandler(
                state = backEventState,
                isBackEnabled = canNavigateBack,
                onBackCompleted = { navigator.goBack() },
            )

            if (uiState.value is InitializeViewModel.UiState.Loading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    ChanceLoadingIndicator()
                }
            } else {
                val components = (uiState.value as? InitializeViewModel.UiState.Success)?.components
                if (components != null) {
                    val repositoryViewModelStoreOwner = initializeViewModel.repositoryViewModelStoreOwner
                    val setViewModel = rememberSetViewModel(components, repositoryViewModelStoreOwner)
                    val playViewModel = rememberPlayViewModel(components, repositoryViewModelStoreOwner)
                    NavDisplay(
                        entries =
                            navigationState.toEntries(
                                entryProvider {
                                    entrySetRoute(
                                        setViewModel,
                                        navigator,
                                        restoredSetUuid,
                                        setRestoreRevision,
                                        onRecreateDatabase = initializeViewModel::recreateRepositoryWithDefaults,
                                    )
                                    entryCollectionRoute(uiState, navigator)
                                    entryPlayRoute(
                                        components,
                                        playViewModel,
                                        setViewModel,
                                        navigator,
                                        onSetRestored = { setUuid ->
                                            restoredSetUuid = setUuid
                                            setRestoreRevision += 1
                                        },
                                        onPlaysUpdated = {
                                            restoredSetUuid = null
                                            setRestoreRevision += 1
                                        },
                                    )
                                    entryErrorRoute()
                                },
                            ),
                    ) {
                        handleBackNavigation(navigator, context)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ChanceLoadingIndicator() {
    LoadingIndicator()
}

private data class NavigationRestoration(
    val complete: Boolean,
    val snapshot: NavigationStateSnapshot?,
)

@Composable
private fun rememberNavigationRestoration(
    navigationStore: NavigationStateStore,
    topLevelRoutes: Set<NavKey>,
): NavigationRestoration {
    var restoration by remember(navigationStore) { mutableStateOf(NavigationRestoration(false, null)) }

    LaunchedEffect(navigationStore, topLevelRoutes) {
        val snapshot =
            try {
                navigationStore.restore(topLevelRoutes)
            } catch (exception: IOException) {
                Timber.e(exception, "Unable to read persisted navigation state")
                null
            }
        restoration = NavigationRestoration(true, snapshot)
    }

    return restoration
}

@Composable
private fun ChanceAppEffects(
    uiState: InitializeViewModel.UiState,
    navigator: Navigator,
) {
    LaunchedEffect(uiState) {
        val errorState = uiState as? InitializeViewModel.UiState.Error ?: return@LaunchedEffect
        val errorRoute = ErrorRoute(errorState.error.code, errorState.error.details)
        if (navigator.state.currentStack().lastOrNull() != errorRoute) {
            navigator.navigate(errorRoute)
        }
    }
}

private fun EntryProviderScope<NavKey>.entrySetRoute(
    setViewModel: SetViewModel,
    navigator: Navigator,
    restoredSetUuid: String?,
    setRestoreRevision: Int,
    onRecreateDatabase: () -> Unit,
) {
    entry<SetRoute> {
        ChanceContainerScreen(navigator) { paddingValues ->
            SetScreen(
                setViewModel = setViewModel,
                contentPadding = paddingValues,
                restoredSetUuid = restoredSetUuid,
                restoreRevision = setRestoreRevision,
                onRecreateDatabase = onRecreateDatabase,
            )
        }
    }
}

private fun EntryProviderScope<NavKey>.entryCollectionRoute(
    uiState: State<InitializeViewModel.UiState>,
    navigator: Navigator,
) {
    entry<CollectionRoute> {
        val components = (uiState.value as? InitializeViewModel.UiState.Success)?.components
        if (components != null) {
            CollectionScreen(
                collectionRepository = components.collectionRepository,
                setRepository = components.setRepository,
                navigator = navigator,
            )
        }
    }
}

private fun EntryProviderScope<NavKey>.entryPlayRoute(
    chanceRepository: ChanceRepository,
    playViewModel: PlayViewModel,
    setViewModel: SetViewModel,
    navigator: Navigator,
    onSetRestored: (String) -> Unit,
    onPlaysUpdated: () -> Unit,
) {
    entry<PlayRoute> {
        ChanceContainerScreen(navigator) { paddingValues ->
            PlayScreen(
                chanceRepository = chanceRepository,
                playViewModel = playViewModel,
                setViewModel = setViewModel,
                contentPadding = paddingValues,
                onSetRestored = onSetRestored,
                onPlaysUpdated = onPlaysUpdated,
            )
        }
    }
}

private fun EntryProviderScope<NavKey>.entryErrorRoute() {
    entry<ErrorRoute> { key ->
        ErrorScreen(
            error =
                ChanceError(
                    code = key.code,
                    details = key.details,
                ),
            modifier = Modifier.safeDrawingPadding(),
        )
    }
}

private fun handleBackNavigation(
    navigator: Navigator,
    context: Context,
) {
    if (!navigator.goBack()) {
        (context as? ComponentActivity)?.finish()
    }
}
