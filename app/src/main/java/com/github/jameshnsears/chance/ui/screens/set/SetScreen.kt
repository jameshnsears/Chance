package com.github.jameshnsears.chance.ui.screens.set

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.DismissSnackbarWhenBottomSheetLowered
import com.github.jameshnsears.chance.ui.common.FreshCreateDocumentContract
import com.github.jameshnsears.chance.ui.common.FreshOpenDocumentContract
import com.github.jameshnsears.chance.ui.common.SwipeDismissSnackbarHost
import com.github.jameshnsears.chance.ui.common.floatingActionButtonContentPadding
import com.github.jameshnsears.chance.ui.common.plus
import com.github.jameshnsears.chance.ui.screens.set.add.SetAddDialog

internal fun dismissCurrentSnackbar(snackbarHostState: SnackbarHostState) {
    snackbarHostState.currentSnackbarData?.dismiss()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetScreen(
    setViewModel: SetViewModel,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    restoredSetUuid: String? = null,
    restoreRevision: Int = 0,
    onRecreateDatabase: () -> Unit = {},
) {
    val scaffoldState = rememberBottomSheetScaffoldState()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val isSaving by setViewModel.isSaving.collectAsStateWithLifecycle()
    val settingsState by setViewModel.settingsState.collectAsStateWithLifecycle()
    val persistedResize = (settingsState as? AsyncState.Success)?.data?.resize ?: 2.0f
    var resize by remember { mutableFloatStateOf(persistedResize) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(persistedResize) {
        resize = persistedResize
    }

    DismissSnackbarWhenBottomSheetLowered(
        scaffoldState = scaffoldState,
        snackbarHostState = snackbarHostState,
    )

    val exportLauncher =
        rememberLauncherForActivityResult(
            FreshCreateDocumentContract("application/json"),
        ) { uri ->
            uri?.let {
                setViewModel.onExportClicked(it)
            }
        }

    val importLauncher =
        rememberLauncherForActivityResult(
            FreshOpenDocumentContract(),
        ) { uri ->
            uri?.let {
                setViewModel.onImportClicked(it)
            }
        }

    val uiState by setViewModel.uiState.collectAsStateWithLifecycle()
    val isDatabaseEmpty = (uiState as? AsyncState.Success)?.data?.isEmpty() == true
    var pendingReload by remember { mutableStateOf(false) }
    var pendingSheetPartialExpand by remember { mutableStateOf(false) }

    LaunchedEffect(uiState, pendingReload, pendingSheetPartialExpand) {
        if (pendingReload && uiState is AsyncState.Success) {
            withFrameNanos { }
            listState.scrollToItem(0)
            if (pendingSheetPartialExpand) {
                scaffoldState.bottomSheetState.partialExpand()
            }
            pendingReload = false
            pendingSheetPartialExpand = false
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val sheetPeekHeight = maxOf(56.dp, 34.dp + navigationBarsBottom)
        BottomSheetScaffold(
            scaffoldState = scaffoldState,
            snackbarHost = { SwipeDismissSnackbarHost(hostState = snackbarHostState) },
            sheetContent = {
                SetBottomSheetContent(
                    resize = resize,
                    onResizeChanged = { zoom ->
                        resize = zoom
                        setViewModel.onUpdateSetting { it.copy(resize = zoom) }
                    },
                    onExport = {
                        exportLauncher.launch("chance.json")
                    },
                    onImport = {
                        importLauncher.launch(arrayOf("*/*"))
                    },
                    onReset = {
                        dismissCurrentSnackbar(snackbarHostState)
                        showResetDialog = true
                    },
                    isDatabaseEmpty = isDatabaseEmpty,
                )
            },
            sheetPeekHeight = sheetPeekHeight,
            containerColor = MaterialTheme.colorScheme.surface,
        ) { innerPadding ->
            SetScreenContent(
                setViewModel = setViewModel,
                contentPadding = innerPadding.plus(contentPadding).plus(floatingActionButtonContentPadding),
                resize = resize,
                listState = listState,
                restoredSetUuid = restoredSetUuid,
                restoreRevision = restoreRevision,
                snackbarHostState = snackbarHostState,
                onRecreateDatabase = {
                    pendingReload = true
                    pendingSheetPartialExpand = true
                    onRecreateDatabase()
                },
                onExportBackup = { exportLauncher.launch("chance-backup.json") },
                onDefaultsRestored = { pendingReload = true },
            )
        }

        SetScreenFab(
            scaffoldState = scaffoldState,
            isSaving = isSaving,
            onAddSet = { showAddDialog = true },
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }

    if (showAddDialog) {
        SetAddDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, elementCount ->
                setViewModel.onAddSetClicked(
                    title,
                    elementCount,
                )
            },
            isSaving = isSaving,
        )
    }

    if (showResetDialog) {
        SetResetDialog(
            onDismiss = { showResetDialog = false },
            onConfirm = {
                dismissCurrentSnackbar(snackbarHostState)
                showResetDialog = false
                setViewModel.onResetAppClicked()
            },
        )
    }
}
