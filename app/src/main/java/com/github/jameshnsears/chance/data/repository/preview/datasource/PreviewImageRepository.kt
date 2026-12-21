package com.github.jameshnsears.chance.data.repository.preview.datasource

import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.domain.suspendCancellableResult
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class PreviewImageRepository(
    private val stateFlow: MutableStateFlow<PreviewRepositoryState>,
) : ImageRepository {
    override suspend fun store(image: Image): Result<Unit> =
        validateAndRunResult(
            model = image,
            validator = Validator::validate,
            logMessagePrefix = "Image validation failed for uuid=${image.uuid}",
        ) {
            stateFlow.update { current ->
                current.copy(images = current.images.filterNot { it.uuid == image.uuid } + image)
            }
        }

    override suspend fun get(uuid: String): Result<Image?> =
        suspendCancellableResult("failed to get image uuid=$uuid") {
            stateFlow.value.images.find { it.uuid == uuid }
        }

    override suspend fun get(uuids: List<String>): Result<List<Image>> =
        suspendCancellableResult("failed to get images uuids=$uuids") {
            if (uuids.isEmpty()) {
                emptyList()
            } else {
                val images = stateFlow.value.images
                uuids.mapNotNull { uuid -> images.find { it.uuid == uuid } }
            }
        }
}
