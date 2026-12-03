package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.common.AsyncState

@Composable
fun PlayBottomSheetContent(
    setsState: AsyncState<List<ChanceSet>>,
    collectionsState: AsyncState<List<ChanceCollection>>,
    exhaustedSetUuids: Set<String> = emptySet(),
    isReplayActive: Boolean = false,
    onToggleSetSelected: (ChanceSet) -> Unit,
    onToggleCollectionSelected: (ChanceCollection) -> Unit,
    onSettingsClicked: () -> Unit,
    onUndoClicked: () -> Unit,
    onAllClicked: () -> Unit,
    isUndoEnabled: Boolean = false,
) {
    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topPadding = if (navigationBarsBottom > 32.dp) 34.dp else 12.dp

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(min = 128.dp)
                .padding(16.dp, top = topPadding, end = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val sets =
            ((setsState as? AsyncState.Success)?.data ?: emptyList())
                .sortedWith(compareBy({ it.displayIndex }, { it.uuid }))

        val collections =
            ((collectionsState as? AsyncState.Success)?.data ?: emptyList())
                .sortedWith(compareBy({ it.displayIndex }, { it.uuid }))

        PlayBottomSheetFilterChipsRow(
            sets = sets,
            collections = collections,
            exhaustedSetUuids = exhaustedSetUuids,
            isReplayActive = isReplayActive,
            onToggleSetSelected = onToggleSetSelected,
            onToggleCollectionSelected = onToggleCollectionSelected,
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

        PlayBottomSheetActionsRow(
            isUndoEnabled = isUndoEnabled,
            isSettingsEnabled = sets.isNotEmpty(),
            onUndoClicked = onUndoClicked,
            onAllClicked = onAllClicked,
            onSettingsClicked = onSettingsClicked,
        )
    }
}

@Composable
private fun PlayBottomSheetFilterChipsRow(
    sets: List<ChanceSet>,
    collections: List<ChanceCollection>,
    exhaustedSetUuids: Set<String>,
    isReplayActive: Boolean,
    onToggleSetSelected: (ChanceSet) -> Unit,
    onToggleCollectionSelected: (ChanceCollection) -> Unit,
) {
    LazyRow(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        items(sets, key = { "set_${it.uuid}" }) { set ->
            val bringIntoViewRequester = remember { BringIntoViewRequester() }
            var previousSelected by remember { mutableStateOf(set.selected) }
            LaunchedEffect(set.selected) {
                if (previousSelected != set.selected) {
                    previousSelected = set.selected
                    bringIntoViewRequester.bringIntoView()
                }
            }
            val isEnabled = !isReplayActive && set.uuid !in exhaustedSetUuids

            FilterChip(
                modifier =
                    Modifier
                        .bringIntoViewRequester(bringIntoViewRequester)
                        .testTag("play_filter_set_${set.uuid}"),
                selected = set.selected,
                enabled = isEnabled,
                onClick = { onToggleSetSelected(set) },
                border =
                    FilterChipDefaults.filterChipBorder(
                        enabled = isEnabled,
                        selected = set.selected,
                        selectedBorderColor = MaterialTheme.colorScheme.outline,
                        disabledSelectedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.38f),
                        selectedBorderWidth = 1.dp,
                    ),
                label = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = set.title)
                    }
                },
            )
        }
        items(collections, key = { "collection_${it.uuid}" }) { collection ->
            val bringIntoViewRequester = remember { BringIntoViewRequester() }
            var previousSelected by remember { mutableStateOf(collection.selected) }
            LaunchedEffect(collection.selected) {
                if (previousSelected != collection.selected) {
                    previousSelected = collection.selected
                    bringIntoViewRequester.bringIntoView()
                }
            }
            val isEnabled = !isReplayActive

            FilterChip(
                modifier = Modifier.bringIntoViewRequester(bringIntoViewRequester),
                selected = collection.selected,
                enabled = isEnabled,
                onClick = { onToggleCollectionSelected(collection) },
                border =
                    FilterChipDefaults.filterChipBorder(
                        enabled = isEnabled,
                        selected = collection.selected,
                        selectedBorderColor = MaterialTheme.colorScheme.outline,
                        disabledSelectedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.38f),
                        selectedBorderWidth = 1.dp,
                    ),
                label = { Text(text = collection.name) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.collection_title),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
            )
        }
    }
}

@Composable
private fun PlayBottomSheetActionsRow(
    isUndoEnabled: Boolean,
    isSettingsEnabled: Boolean,
    onUndoClicked: () -> Unit,
    onAllClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            val buttonWidth = 170.dp

            PlayBottomSheetUndoButton(
                isUndoEnabled = isUndoEnabled,
                onUndoClicked = onUndoClicked,
                onAllClicked = onAllClicked,
            )

            Spacer(modifier = Modifier.width(24.dp))

            FilledTonalButton(
                onClick = onSettingsClicked,
                enabled = isSettingsEnabled,
                modifier =
                    Modifier
                        .width(buttonWidth)
                        .height(ButtonDefaults.MinHeight),
                shape = MaterialTheme.shapes.large,
                border = ButtonDefaults.outlinedButtonBorder(enabled = true),
            ) {
                Text(
                    text = stringResource(R.string.plays_bottom_sheet_settings),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun PlayBottomSheetUndoButton(
    isUndoEnabled: Boolean,
    onUndoClicked: () -> Unit,
    onAllClicked: () -> Unit,
) {
    Box {
        var expanded by remember { mutableStateOf(value = false) }
        var showUndoAllConfirmation by remember { mutableStateOf(false) }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            OutlinedButton(
                onClick = onUndoClicked,
                modifier =
                    Modifier
                        .width(115.dp)
                        .height(ButtonDefaults.MinHeight),
                enabled = isUndoEnabled,
                shape = RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50, topEndPercent = 0, bottomEndPercent = 0),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true),
            ) {
                Text(
                    text = stringResource(R.string.plays_bottom_sheet_undo),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            OutlinedButton(
                onClick = { expanded = true },
                modifier =
                    Modifier
                        .width(48.dp)
                        .height(ButtonDefaults.MinHeight)
                        .testTag("undo_dropdown_button"),
                enabled = isUndoEnabled,
                shape = RoundedCornerShape(topStartPercent = 0, bottomStartPercent = 0, topEndPercent = 50, bottomEndPercent = 50),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = stringResource(R.string.plays_bottom_sheet_undo_options),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(12.dp),
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.plays_bottom_sheet_all),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    expanded = false
                    showUndoAllConfirmation = true
                },
            )
        }

        if (showUndoAllConfirmation) {
            AlertDialog(
                onDismissRequest = { showUndoAllConfirmation = false },
                title = {
                    Text(text = stringResource(R.string.plays_bottom_sheet_undo_all_title))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showUndoAllConfirmation = false
                            onAllClicked()
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.plays_bottom_sheet_undo_all_confirm),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showUndoAllConfirmation = false },
                    ) {
                        Text(text = stringResource(R.string.plays_bottom_sheet_undo_all_cancel))
                    }
                },
            )
        }
    }
}
