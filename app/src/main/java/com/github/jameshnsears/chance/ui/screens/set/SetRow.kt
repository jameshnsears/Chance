package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.ui.common.LocalChanceImageLoader
import com.github.jameshnsears.chance.ui.common.rememberRepositoryImage

@Composable
fun SetRow(
    modifier: Modifier = Modifier,
    set: ChanceSet,
    images: List<Image>,
    elements: List<Element> = emptyList(),
    onEdit: (Int, String?) -> Unit,
    onDelete: () -> Unit,
    onClone: () -> Unit,
    dragHandleModifier: Modifier = Modifier,
    imageLoader: ImageLoader? = null,
    resize: Float = 2.0f,
    imageRepository: ImageRepository? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Icon(
                    imageVector = Icons.Default.DragIndicator,
                    contentDescription = null,
                    modifier =
                        Modifier
                            .then(dragHandleModifier)
                            .padding(12.dp)
                            .size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.width(16.dp))

                Row(
                    modifier =
                        Modifier
                            .padding(end = 16.dp)
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable { onEdit(0, null) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = set.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box {
                    var expanded by remember { mutableStateOf(false) }
                    var showDeleteDialog by remember { mutableStateOf(false) }

                    IconButton(onClick = { expanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.sets_screen_overflow),
                        )
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sets_screen_clone)) },
                            onClick = {
                                expanded = false
                                onClone()
                            },
                        )

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.collections_screen_delete),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                expanded = false
                                showDeleteDialog = true
                            },
                        )
                    }

                    if (showDeleteDialog) {
                        SetDeleteDialog(
                            setTitle = set.title,
                            onDismiss = { showDeleteDialog = false },
                            onConfirm = {
                                showDeleteDialog = false
                                onDelete()
                            },
                        )
                    }
                }
            }

            val displayItems =
                remember(images, elements) {
                    if (elements.isNotEmpty()) {
                        elements.map { element ->
                            val image =
                                element.imageUuid?.let { imageUuid ->
                                    images.find { it.uuid == imageUuid }
                                }
                            DisplayItem(
                                uuid = element.uuid,
                                value = element.value,
                                valueOverride = element.valueOverride,
                                description = element.description,
                                image = image,
                            )
                        }
                    } else {
                        images.mapIndexed { index, image ->
                            DisplayItem(
                                uuid = "",
                                value = index + 1,
                                valueOverride = index + 1,
                                description = null,
                                image = image,
                            )
                        }
                    }
                }

            if (displayItems.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(displayItems, key = { item -> item.uuid.ifEmpty { item.image?.uuid ?: item.value } }) { item ->
                        DisplayItemCell(item, images, imageLoader, resize, imageRepository, onEdit)
                    }
                }
            }
        }
    }
}

@Composable
private fun DisplayItemCell(
    item: DisplayItem,
    images: List<Image>,
    imageLoader: ImageLoader?,
    resize: Float,
    imageRepository: ImageRepository?,
    onEdit: (Int, String?) -> Unit,
) {
    val context = LocalPlatformContext.current
    val localImageLoader = LocalChanceImageLoader.current
    val isInspectionMode = LocalInspectionMode.current
    val image = rememberRepositoryImage(item.image, imageRepository)
    val model =
        remember(image, context, isInspectionMode) {
            image?.let { displayImage ->
                ImageRequest
                    .Builder(context)
                    .data(
                        if (isInspectionMode) {
                            R.drawable.image_smile
                        } else {
                            displayImage.bytes
                        },
                    ).crossfade(true)
                    .apply {
                        if (!isInspectionMode) {
                            decoderFactory(SvgDecoder.Factory())
                            memoryCacheKey("${displayImage.uuid}_${displayImage.svg?.hashCode()}")
                        }
                    }.build()
            }
        }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
            Modifier.clickable {
                onEdit(1, item.uuid.ifEmpty { item.image?.uuid })
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = item.value.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (item.value != item.valueOverride) {
                Icon(
                    painter = painterResource(R.drawable.element_value_override),
                    contentDescription = stringResource(R.string.element_value_overridden),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = item.valueOverride.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        val imageSize = 128.dp * (resize / 2f)

        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription =
                    if (item.description.isNullOrBlank()) {
                        stringResource(R.string.element_image_for_value, item.value)
                    } else {
                        null
                    },
                contentScale = ContentScale.Fit,
                imageLoader = imageLoader ?: localImageLoader,
                modifier = Modifier.size(imageSize),
            )
        } else {
            Box(
                modifier =
                    if (images.isNotEmpty()) {
                        Modifier.size(imageSize)
                    } else {
                        Modifier.width(imageSize)
                    },
            )
        }

        if (!item.description.isNullOrBlank()) {
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
