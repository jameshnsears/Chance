package com.github.jameshnsears.chance.ui.screens.set.edit.rule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.common.InfoMessage
import com.github.jameshnsears.chance.ui.common.SwitchRow
import com.github.jameshnsears.chance.ui.common.cardOutlinedTextFieldColors

@Composable
fun EditRuleExplode(
    explode: Boolean,
    onExplodeChange: (Boolean) -> Unit,
    explodeWhen: String,
    onExplodeWhenChange: (String) -> Unit,
    explodeValue: String,
    onExplodeValueChange: (String) -> Unit,
    explodeValueOptions: List<Int>,
) {
    var explodeWhenExpanded by remember { mutableStateOf(false) }
    val explodeWhenOptions = availableExplodeWhenOptions(explodeValue, explodeValueOptions)

    var explodeValueExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(explode, explodeWhen, explodeValue, explodeValueOptions) {
        if (explode) {
            val validExplodeWhen = normalizeExplodeWhen(explodeWhen, explodeValue, explodeValueOptions)
            if (explodeWhen != validExplodeWhen) {
                onExplodeWhenChange(validExplodeWhen)
            }
        }
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SwitchRow(
                iconRes = R.drawable.rule_explode,
                titleRes = R.string.set_edit_rules_explosions,
                checked = explode,
                onCheckedChange = onExplodeChange,
            )

            if (explode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ExposedDropdownMenuBox(
                        expanded = explodeWhenExpanded,
                        onExpandedChange = {
                            explodeWhenExpanded = !explodeWhenExpanded
                        },
                    ) {
                        OutlinedTextField(
                            modifier =
                                Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .width(120.dp),
                            readOnly = true,
                            value = explodeWhen,
                            onValueChange = {},
                            label = { Text(stringResource(R.string.set_edit_rules_explode_when)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = explodeWhenExpanded) },
                            colors = cardOutlinedTextFieldColors(),
                        )
                        ExposedDropdownMenu(
                            expanded = explodeWhenExpanded,
                            onDismissRequest = { explodeWhenExpanded = false },
                        ) {
                            explodeWhenOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(text = option) },
                                    onClick = {
                                        onExplodeWhenChange(option)
                                        explodeWhenExpanded = false
                                    },
                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(24.dp))

                    ExposedDropdownMenuBox(
                        expanded = explodeValueExpanded,
                        onExpandedChange = {
                            explodeValueExpanded = !explodeValueExpanded
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedTextField(
                            modifier =
                                Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth(),
                            readOnly = true,
                            value = explodeValue,
                            onValueChange = {},
                            label = { Text(stringResource(R.string.set_edit_rules_explode_value)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = explodeValueExpanded) },
                            colors = cardOutlinedTextFieldColors(),
                        )

                        ExposedDropdownMenu(
                            expanded = explodeValueExpanded,
                            onDismissRequest = { explodeValueExpanded = false },
                        ) {
                            explodeValueOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(text = option.toString()) },
                                    onClick = {
                                        onExplodeValueChange(option.toString())
                                        explodeValueExpanded = false
                                    },
                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                )
                            }
                        }
                    }
                }

                InfoMessage(
                    messages =
                        listOf(
                            stringResource(R.string.set_edit_rules_explode_info_01),
                            stringResource(R.string.set_edit_rules_explode_info_02),
                        ),
                )
            }
        }
    }
}

internal fun availableExplodeWhenOptions(
    explodeValue: String,
    explodeValueOptions: List<Int>,
): List<String> {
    val targetValue = explodeValue.toIntOrNull() ?: return listOf("=")

    return buildList {
        add("=")
        if (explodeValueOptions.any { it < targetValue }) add("<")
        if (explodeValueOptions.any { it > targetValue }) add(">")
    }
}

internal fun normalizeExplodeWhen(
    explodeWhen: String,
    explodeValue: String,
    explodeValueOptions: List<Int>,
): String = explodeWhen.takeIf { it in availableExplodeWhenOptions(explodeValue, explodeValueOptions) } ?: "="
