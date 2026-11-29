package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.common.plus

@Composable
fun CollectionDialogContent(
    title: String,
    initialName: String,
    initialNotes: String,
    sets: List<ChanceSet>,
    initialSetInstances: Map<String, Int> = emptyMap(),
    onDismiss: () -> Unit,
    onSave: (String, String?, Map<String, Int>) -> Unit,
    isSaving: Boolean,
    isEdit: Boolean = false,
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var nameTouched by rememberSaveable(initialName) { mutableStateOf(value = false) }
    var notes by rememberSaveable(initialNotes) { mutableStateOf(initialNotes) }
    val setInstances =
        remember {
            mutableStateMapOf<String, Int>().apply {
                putAll(initialSetInstances)
            }
        }

    val isNameValid = name.isNotBlank() || !nameTouched
    val hasAtLeastOneSet = setInstances.values.any { it > 0 }

    val hasChanges =
        !isEdit ||
            name != initialName ||
            notes != initialNotes ||
            hasSetInstancesChanged(setInstances, initialSetInstances)

    val isSaveValid = name.isNotBlank() && hasAtLeastOneSet && hasChanges && !isSaving

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Scaffold(
            topBar = {
                CollectionDialogTopBar(
                    title = title,
                    onDismiss = onDismiss,
                    onSave = {
                        onSave(name, notes.takeIf { it.isNotBlank() }, setInstances)
                        onDismiss()
                    },
                    isSaveValid = isSaveValid,
                )
            },
        ) { innerPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding.plus(PaddingValues(16.dp)))
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
            ) {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        CollectionNameField(
                            name = name,
                            onNameChange = {
                                name = it
                                nameTouched = true
                            },
                            isNameValid = isNameValid,
                            onNameTouched = { nameTouched = true },
                            onClearName = { name = "" },
                        )

                        if (sets.isNotEmpty()) {
                            CollectionSetsSection(
                                sets = sets,
                                setInstances = setInstances,
                            )
                        }

                        CollectionNotesField(
                            notes = notes,
                            onNotesChange = { notes = it },
                            onNotesFocused = { nameTouched = true },
                        )
                    }
                }
            }
        }
    }
}

private fun hasSetInstancesChanged(
    current: Map<String, Int>,
    initial: Map<String, Int>,
): Boolean {
    val allKeys = current.keys + initial.keys
    return allKeys.any { key ->
        (current[key] ?: 0) != (initial[key] ?: 0)
    }
}
