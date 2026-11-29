package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.ui.common.plus
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun CollectionList(
    collections: List<ChanceCollection>,
    onEdit: (ChanceCollection) -> Unit,
    onDelete: (ChanceCollection) -> Unit,
    onClone: (ChanceCollection) -> Unit,
    onPersistReorder: (List<ChanceCollection>) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState,
) {
    val sortedCollections =
        remember(collections) {
            collections.sortedWith(compareBy({ it.displayIndex }, { it.uuid }))
        }
    if (sortedCollections.isEmpty()) {
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.collections_screen_empty),
                style =
                    MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 18.sp,
                    ),
                textAlign = TextAlign.Center,
            )
        }
    } else {
        var localCollections by remember(sortedCollections) { mutableStateOf(sortedCollections) }
        val hapticFeedback = LocalHapticFeedback.current
        val reorderableState =
            rememberReorderableLazyListState(listState) { from, to ->
                localCollections =
                    localCollections.toMutableList().apply {
                        add(to.index, removeAt(from.index))
                    }
                hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }

        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = contentPadding.plus(PaddingValues(16.dp)),
        ) {
            itemsIndexed(localCollections, key = { _, collection -> collection.uuid }) { index, collection ->
                ReorderableItem(reorderableState, key = collection.uuid) {
                    val reorderLabel = stringResource(R.string.collections_screen_reorder)
                    val moveUpLabel = stringResource(R.string.common_move_up)
                    val moveDownLabel = stringResource(R.string.common_move_down)
                    CollectionRow(
                        collection = collection,
                        onEdit = { onEdit(collection) },
                        onDelete = { onDelete(collection) },
                        onClone = { onClone(collection) },
                        modifier =
                            Modifier
                                .animateItem()
                                .semantics {
                                    customActions =
                                        listOf(
                                            CustomAccessibilityAction(moveUpLabel) {
                                                if (index > 0) {
                                                    localCollections =
                                                        localCollections.toMutableList().apply {
                                                            add(index - 1, removeAt(index))
                                                        }
                                                    onPersistReorder(localCollections)
                                                    true
                                                } else {
                                                    false
                                                }
                                            },
                                            CustomAccessibilityAction(moveDownLabel) {
                                                if (index < localCollections.lastIndex) {
                                                    localCollections =
                                                        localCollections.toMutableList().apply {
                                                            add(index + 1, removeAt(index))
                                                        }
                                                    onPersistReorder(localCollections)
                                                    true
                                                } else {
                                                    false
                                                }
                                            },
                                        )
                                },
                        dragHandleModifier =
                            with(this) {
                                Modifier
                                    .longPressDraggableHandle(
                                        onDragStarted = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDragStopped = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onPersistReorder(localCollections)
                                        },
                                    ).semantics {
                                        contentDescription = reorderLabel
                                    }
                            },
                    )
                }
            }
        }
    }
}
