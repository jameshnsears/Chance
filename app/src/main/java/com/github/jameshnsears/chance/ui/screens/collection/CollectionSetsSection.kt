package com.github.jameshnsears.chance.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.screens.collection.common.CollectionSetInstanceCounter

private const val SCROLLBAR_TRACK_ALPHA = 0.3f
private const val SCROLLBAR_THUMB_HEIGHT_FRACTION = 0.3f
private const val SCROLLBAR_TRANSLATION_FACTOR = 2.33f

@Composable
fun CollectionSetsSection(
    sets: List<ChanceSet>,
    setInstances: MutableMap<String, Int>,
) {
    val scrollState = rememberScrollState()
    val sortedSets =
        remember(sets) {
            sets.sortedWith(compareBy({ it.displayIndex }, { it.uuid }))
        }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
        ) {
            Text(
                text = stringResource(R.string.collections_add_sets_label),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp),
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sortedSets.forEach { set ->
                        val currentInstances = setInstances[set.uuid] ?: 0
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = set.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            CollectionSetInstanceCounter(
                                setUuid = set.uuid,
                                setTitle = set.title,
                                value = currentInstances,
                                onValueChange = { newValue ->
                                    if (newValue == 0) {
                                        setInstances.remove(set.uuid)
                                    } else {
                                        setInstances[set.uuid] = newValue
                                    }
                                },
                            )
                        }
                    }
                }

                if (scrollState.maxValue > 0) {
                    val scrollProgress by remember {
                        derivedStateOf {
                            if (scrollState.maxValue > 0) {
                                scrollState.value.toFloat() / scrollState.maxValue.toFloat()
                            } else {
                                0f
                            }
                        }
                    }
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(6.dp)
                                .padding(vertical = 6.dp, horizontal = 1.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxHeight()
                                    .width(4.dp)
                                    .align(Alignment.CenterEnd)
                                    .background(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = SCROLLBAR_TRACK_ALPHA),
                                        shape = MaterialTheme.shapes.extraSmall,
                                    ),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxHeight(SCROLLBAR_THUMB_HEIGHT_FRACTION)
                                    .width(4.dp)
                                    .align(Alignment.TopEnd)
                                    .graphicsLayer {
                                        translationY = scrollProgress * (size.height * SCROLLBAR_TRANSLATION_FACTOR)
                                    }.background(
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = MaterialTheme.shapes.extraSmall,
                                    ),
                        )
                    }
                }
            }
        }
    }
}
