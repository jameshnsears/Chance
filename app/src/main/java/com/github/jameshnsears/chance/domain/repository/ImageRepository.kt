package com.github.jameshnsears.chance.domain.repository

import com.github.jameshnsears.chance.domain.model.Image

interface ImageRepository {
    suspend fun get(uuid: String): Result<Image?>

    suspend fun get(uuids: List<String>): Result<List<Image>>

    suspend fun store(image: Image): Result<Unit>
}
