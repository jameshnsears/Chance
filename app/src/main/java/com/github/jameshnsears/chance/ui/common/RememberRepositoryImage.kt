package com.github.jameshnsears.chance.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import timber.log.Timber

@Composable
fun rememberRepositoryImage(
    image: Image?,
    imageRepository: ImageRepository?,
): Image? {
    val inspectionMode = LocalInspectionMode.current
    var loadedImage by remember(image?.uuid, image?.svg, imageRepository) {
        mutableStateOf(image?.takeIf { it.svg != null })
    }

    LaunchedEffect(image?.uuid, image?.svg, imageRepository, inspectionMode) {
        val imageToLoad = image?.takeIf { it.svg == null }
        if (imageToLoad == null || imageRepository == null || inspectionMode) {
            loadedImage = image?.takeIf { it.svg != null }
            return@LaunchedEffect
        }

        imageRepository.get(imageToLoad.uuid).fold(
            onSuccess = { loadedImage = it },
            onFailure = { Timber.e(it.toChanceError().throwable, "Failed to get image uuid=${imageToLoad.uuid}") },
        )
    }

    return if (inspectionMode) image else loadedImage
}
