package com.github.jameshnsears.chance.ui.screens.set.edit.element

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.SvgConverter
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.ui.common.FreshOpenDocumentContract
import com.github.jameshnsears.chance.ui.common.InfoMessage
import com.github.jameshnsears.chance.ui.common.LocalChanceImageLoader
import com.github.jameshnsears.chance.ui.common.SurfaceSystemBars
import com.github.jameshnsears.chance.ui.common.SwitchRow
import com.github.jameshnsears.chance.ui.common.rememberRepositoryImage
import com.github.jameshnsears.chance.ui.screens.set.edit.ElementEditState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import java.util.UUID

@Composable
fun EditElementImage(
    images: List<Image>,
    elementState: ElementEditState,
    imageLoader: ImageLoader? = null,
    imageRepository: ImageRepository? = null,
    onApplyToAll: (String) -> Unit,
    onImageLoaded: (Image) -> Unit,
) {
    var showInvalidSvgDialog by remember { mutableStateOf(false) }
    val context = LocalPlatformContext.current
    val localImageLoader = LocalChanceImageLoader.current
    val coroutineScope = rememberCoroutineScope()

    val imagePickerLauncher =
        rememberLauncherForActivityResult(FreshOpenDocumentContract()) { uri ->
            uri?.let {
                coroutineScope.launch(Dispatchers.IO) {
                    processSvgUri(uri, context, onImageLoaded, elementState, onApplyToAll) {
                        showInvalidSvgDialog = true
                    }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .height(IntrinsicSize.Max),
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    val modifier = Modifier.width(190.dp)

                    FilledTonalButton(
                        onClick = {
                            imagePickerLauncher.launch(arrayOf("*/*"))
                        },
                        modifier = modifier,
                        enabled = true,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.element_image),
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.element_edit_image_label),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            elementState.imageUuid = ""
                            if (elementState.useImageForAll) {
                                onApplyToAll("")
                            }
                        },
                        modifier = modifier,
                        enabled = elementState.imageUuid.isNotEmpty(),
                    ) {
                        Text(
                            text = stringResource(R.string.element_edit_image_clear),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                ElementImagePreviewColumn(
                    elementState = elementState,
                    images = images,
                    imageRepository = imageRepository,
                    imageLoader = imageLoader ?: localImageLoader,
                )
            }

            SwitchRow(
                titleRes = R.string.element_edit_image_use_for_all_elements,
                checked = elementState.useImageForAll,
                onCheckedChange = { checked ->
                    elementState.useImageForAll = checked
                    if (checked) {
                        onApplyToAll(elementState.imageUuid)
                    }
                },
            )

            InfoMessage(
                messages =
                    listOf(
                        stringResource(R.string.element_edit_image_info),
                    ),
            )
        }
    }

    if (showInvalidSvgDialog) {
        InvalidSvgDialog(onDismiss = { showInvalidSvgDialog = false })
    }
}

@Composable
private fun RowScope.ElementImagePreviewColumn(
    elementState: ElementEditState,
    images: List<Image>,
    imageRepository: ImageRepository?,
    imageLoader: ImageLoader,
) {
    Column(
        modifier =
            Modifier
                .weight(1f)
                .padding(start = 16.dp)
                .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val image = remember(elementState.imageUuid, images) { images.find { it.uuid == elementState.imageUuid } }
        if (image != null) {
            val displayImage = rememberRepositoryImage(image, imageRepository)
            val platformContext = LocalPlatformContext.current
            val isInspectionMode = LocalInspectionMode.current
            val model =
                remember(displayImage, image, platformContext, isInspectionMode) {
                    (displayImage ?: image)
                        .let { currentImage ->
                            ImageRequest
                                .Builder(platformContext)
                                .data(
                                    if (isInspectionMode) {
                                        R.drawable.image_smile
                                    } else {
                                        currentImage.bytes
                                    },
                                ).crossfade(true)
                                .apply {
                                    if (!isInspectionMode) {
                                        decoderFactory(SvgDecoder.Factory())
                                        memoryCacheKey("${currentImage.uuid}_${currentImage.svg?.hashCode()}")
                                    }
                                }.build()
                        }
                }

            AsyncImage(
                model = model,
                contentDescription = stringResource(R.string.element_edit_image_preview),
                contentScale = ContentScale.Fit,
                imageLoader = imageLoader,
                modifier = Modifier.size(128.dp),
            )
        }
    }
}

@Composable
private fun InvalidSvgDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            SurfaceSystemBars()
            Text(stringResource(R.string.sets_screen_error))
        },
        text = {
            Text(stringResource(R.string.element_edit_image_info))
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
            ) {
                Text(stringResource(R.string.sets_screen_ok))
            }
        },
    )
}

private suspend fun processSvgUri(
    uri: android.net.Uri,
    context: android.content.Context,
    onImageLoaded: (Image) -> Unit,
    elementState: ElementEditState,
    onApplyToAll: (String) -> Unit,
    onError: suspend () -> Unit,
) {
    try {
        try {
            context.contentResolver.notifyChange(uri, null)
        } catch (exception: SecurityException) {
            Timber.w(exception, "Unable to notify content resolver for SVG uri")
        }
        val content =
            context.contentResolver.openInputStream(uri)?.let { inputStream ->
                SvgConverter
                    .LimitedInputStream(inputStream, SvgConverter.MAX_SVG_LENGTH.toLong())
                    .bufferedReader()
                    .use { reader -> reader.readText() }
            } ?: throw IOException("Failed to open input stream for uri: $uri")

        if (SvgConverter.isSvg(content) && content.length <= SvgConverter.MAX_SVG_LENGTH) {
            val image = Image(uuid = UUID.randomUUID().toString(), svg = content)
            withContext(Dispatchers.Main) {
                onImageLoaded(image)
                elementState.imageUuid = image.uuid
                if (elementState.useImageForAll) {
                    onApplyToAll(image.uuid)
                }
            }
        } else {
            withContext(Dispatchers.Main) { onError() }
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: IOException) {
        Timber.e(exception, "Failed to process SVG image")
        withContext(Dispatchers.Main) { onError() }
    } catch (exception: SecurityException) {
        Timber.e(exception, "Failed to access SVG image uri")
        withContext(Dispatchers.Main) { onError() }
    }
}
