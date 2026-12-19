package com.github.jameshnsears.chance.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import timber.log.Timber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheetFabContainer(
    scaffoldState: BottomSheetScaffoldState,
    modifier: Modifier = Modifier,
    hideWhenRaised: Boolean = false,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val containerHeight = constraints.maxHeight.toFloat()
        val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val sheetPeekHeight = maxOf(56.dp, 34.dp + navigationBarsBottom)
        val defaultPeekOffset = containerHeight - density.run { sheetPeekHeight.toPx() }

        val sheetOffset =
            remember(scaffoldState) {
                derivedStateOf {
                    try {
                        scaffoldState.bottomSheetState.requireOffset()
                    } catch (exception: IllegalStateException) {
                        Timber.w(exception, "Bottom sheet offset is not available")
                        0f
                    }
                }
            }.value

        Box(
            modifier =
                Modifier
                    .padding(end = 16.dp)
                    .graphicsLayer {
                        val currentOffset = if (sheetOffset > 0f) sheetOffset else defaultPeekOffset
                        translationY = currentOffset - size.height - density.run { 16.dp.toPx() }
                        if (hideWhenRaised) {
                            alpha = if (currentOffset < defaultPeekOffset - 1f) 0f else 1f
                        }
                    },
        ) {
            content()
        }
    }
}
