package com.github.jameshnsears.chance.ui.screens.collection.add

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.common.SurfaceSystemBars

@Composable
fun CollectionAddDialog(
    sets: List<ChanceSet>,
    onDismiss: () -> Unit,
    onSave: (String, String?, Map<String, Int>) -> Unit,
    isSaving: Boolean,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        SurfaceSystemBars()

        CollectionAddDialogContent(sets, onDismiss, onSave, isSaving)
    }
}
