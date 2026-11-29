package com.github.jameshnsears.chance.ui.screens.collection.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.common.SurfaceSystemBars

@Composable
fun CollectionEditDialog(
    collection: ChanceCollection,
    sets: List<ChanceSet>,
    initialSetInstances: Map<String, Int>,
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
        CollectionEditDialogContent(
            collection,
            sets,
            initialSetInstances,
            onDismiss,
            onSave,
            isSaving,
        )
    }
}
