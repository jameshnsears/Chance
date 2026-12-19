package com.github.jameshnsears.chance.ui.screens.collection.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.screens.collection.CollectionDialogContent

@Composable
fun CollectionEditDialogContent(
    collection: ChanceCollection,
    sets: List<ChanceSet>,
    initialSetInstances: Map<String, Int>,
    onDismiss: () -> Unit,
    onSave: (String, String?, Map<String, Int>) -> Unit,
    isSaving: Boolean,
) {
    CollectionDialogContent(
        title = stringResource(R.string.collections_edit),
        initialName = collection.name,
        initialNotes = collection.notes ?: "",
        sets = sets,
        initialSetInstances = initialSetInstances,
        onDismiss = onDismiss,
        onSave = onSave,
        isSaving = isSaving,
        isEdit = true,
    )
}
