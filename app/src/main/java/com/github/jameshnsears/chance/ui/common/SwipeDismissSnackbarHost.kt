package com.github.jameshnsears.chance.ui.common

import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DismissSnackbarWhenBottomSheetLowered(
    scaffoldState: BottomSheetScaffoldState,
    snackbarHostState: SnackbarHostState,
) {
    LaunchedEffect(scaffoldState) {
        var wasExpanded = scaffoldState.bottomSheetState.targetValue == SheetValue.Expanded
        snapshotFlow { scaffoldState.bottomSheetState.targetValue }
            .distinctUntilChanged()
            .collect { targetValue ->
                if (wasExpanded && targetValue != SheetValue.Expanded) {
                    snackbarHostState.currentSnackbarData?.dismiss()
                }
                wasExpanded = targetValue == SheetValue.Expanded
            }
    }
}

@Composable
fun SwipeDismissSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
    ) { snackbarData ->
        key(snackbarData) {
            val dismissState = rememberSwipeToDismissBoxState()

            LaunchedEffect(dismissState.currentValue) {
                if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
                    snackbarData.dismiss()
                }
            }

            SwipeToDismissBox(
                state = dismissState,
                backgroundContent = {},
            ) {
                Snackbar(snackbarData)
            }
        }
    }
}
