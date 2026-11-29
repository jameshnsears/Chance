package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.ui.common.plus
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun SetList(
    sets: List<ChanceSetWithImages>,
    onEdit: (ChanceSetWithImages, Int, String?) -> Unit,
    onDelete: (ChanceSetWithImages) -> Unit,
    onClone: (ChanceSetWithImages) -> Unit,
    onPersistReorder: (List<ChanceSet>) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    listState: LazyListState,
    resize: Float = 2.0f,
    imageRepository: ImageRepository? = null,
) {
    val sortedSets =
        remember(sets) {
            sets.sortedWith(compareBy({ it.chanceSet.displayIndex }, { it.chanceSet.uuid }))
        }
    if (sortedSets.isEmpty()) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(start = 12.dp, end = 12.dp),
            ) {
                Text(
                    text = stringResource(R.string.sets_screen_empty_01),
                    style =
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp,
                        ),
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.sets_screen_empty_02),
                    style =
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp,
                        ),
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.sets_screen_empty_03),
                    style =
                        MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp,
                        ),
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else {
        var localSets by remember(sortedSets) { mutableStateOf(sortedSets) }
        val hapticFeedback = LocalHapticFeedback.current
        val reorderableState =
            rememberReorderableLazyListState(listState) { from, to ->
                localSets =
                    localSets.toMutableList().apply {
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
            itemsIndexed(localSets, key = { _, set -> set.chanceSet.uuid }) { index, set ->
                ReorderableItem(reorderableState, key = set.chanceSet.uuid) {
                    val reorderLabel = stringResource(R.string.sets_screen_reorder)
                    val moveUpLabel = stringResource(R.string.common_move_up)
                    val moveDownLabel = stringResource(R.string.common_move_down)
                    SetRow(
                        modifier =
                            Modifier
                                .animateItem()
                                .semantics {
                                    customActions =
                                        listOf(
                                            CustomAccessibilityAction(moveUpLabel) {
                                                if (index > 0) {
                                                    localSets =
                                                        localSets.toMutableList().apply {
                                                            add(index - 1, removeAt(index))
                                                        }
                                                    onPersistReorder(localSets.map { it.chanceSet })
                                                    true
                                                } else {
                                                    false
                                                }
                                            },
                                            CustomAccessibilityAction(moveDownLabel) {
                                                if (index < localSets.lastIndex) {
                                                    localSets =
                                                        localSets.toMutableList().apply {
                                                            add(index + 1, removeAt(index))
                                                        }
                                                    onPersistReorder(localSets.map { it.chanceSet })
                                                    true
                                                } else {
                                                    false
                                                }
                                            },
                                        )
                                },
                        set = set.chanceSet,
                        images = set.images,
                        elements = set.elements,
                        imageRepository = imageRepository,
                        onEdit = { tabIndex, imageUuid -> onEdit(set, tabIndex, imageUuid) },
                        onDelete = { onDelete(set) },
                        onClone = { onClone(set) },
                        dragHandleModifier =
                            with(this) {
                                Modifier
                                    .longPressDraggableHandle(
                                        onDragStarted = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDragStopped = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onPersistReorder(localSets.map { it.chanceSet })
                                        },
                                    ).semantics {
                                        contentDescription = reorderLabel
                                    }
                            },
                        resize = resize,
                    )
                }
            }
        }
    }
}
