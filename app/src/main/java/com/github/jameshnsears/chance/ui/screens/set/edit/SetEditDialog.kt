package com.github.jameshnsears.chance.ui.screens.set.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.ui.common.SurfaceSystemBars

@Composable
fun SetEditDialog(
    set: ChanceSet,
    elements: List<Element>,
    images: List<Image>,
    onDismiss: () -> Unit,
    onSave: (ChanceSet, List<Element>, List<Image>) -> Unit,
    onRestoreSet: (String) -> Unit,
    isSaving: Boolean,
    initialTabIndex: Int = 0,
    initialImageUuid: String? = null,
    imageLoader: ImageLoader? = null,
    imageRepository: ImageRepository? = null,
    discardedElementUuids: Set<String> = emptySet(),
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
        SetEditDialogContent(
            set,
            elements,
            images,
            onDismiss,
            onSave,
            onRestoreSet,
            isSaving,
            initialTabIndex,
            initialImageUuid,
            imageLoader,
            imageRepository,
            discardedElementUuids,
        )
    }
}
