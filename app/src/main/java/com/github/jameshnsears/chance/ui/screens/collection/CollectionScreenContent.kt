package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.error.ErrorScreen

@Composable
fun CollectionScreenContent(
    collectionViewModel: CollectionViewModel,
    onEdit: (ChanceCollection) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState,
) {
    val uiState by collectionViewModel.uiState.collectAsStateWithLifecycle()
    val collectionAddedUuid by collectionViewModel.collectionAddedUuid.collectAsStateWithLifecycle()
    var lastScrolledCollectionUuid by remember { mutableStateOf(collectionAddedUuid) }

    LaunchedEffect(collectionAddedUuid, uiState) {
        val addedCollectionUuid = collectionAddedUuid
        val collectionIsVisible =
            (uiState as? AsyncState.Success)?.data?.any { it.uuid == addedCollectionUuid } == true
        if (addedCollectionUuid != null && addedCollectionUuid != lastScrolledCollectionUuid && collectionIsVisible) {
            withFrameNanos { }
            listState.scrollToItem(0)
            lastScrolledCollectionUuid = addedCollectionUuid
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (val state = uiState) {
                is AsyncState.Loading -> Unit
                is AsyncState.Error ->
                    ErrorScreen(
                        error = state.error,
                    )

                is AsyncState.Success ->
                    CollectionList(
                        collections = state.data,
                        onEdit = onEdit,
                        onDelete = collectionViewModel::onDeleteCollectionClicked,
                        onClone = collectionViewModel::onCloneCollectionClicked,
                        onPersistReorder = collectionViewModel::onPersistReorder,
                        contentPadding = contentPadding,
                        listState = listState,
                    )
            }
        }
    }
}
