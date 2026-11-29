package com.github.jameshnsears.chance.ui.screens.collection.add

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.screens.collection.CollectionDialogContent

@Composable
fun CollectionAddDialogContent(
    sets: List<ChanceSet>,
    onDismiss: () -> Unit,
    onSave: (String, String?, Map<String, Int>) -> Unit,
    isSaving: Boolean,
) {
    CollectionDialogContent(
        title = stringResource(R.string.collections_add_title),
        initialName = "",
        initialNotes = "",
        sets = sets,
        onDismiss = onDismiss,
        onSave = onSave,
        isSaving = isSaving,
        isEdit = false,
    )
}
