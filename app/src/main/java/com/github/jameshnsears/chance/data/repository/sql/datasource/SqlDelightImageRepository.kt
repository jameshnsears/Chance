package com.github.jameshnsears.chance.data.repository.sql.datasource

import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.data.repository.sql.mapper.save
import com.github.jameshnsears.chance.data.repository.sql.mapper.toDomain
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.domain.runResult
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

class SqlDelightImageRepository(
    private val chanceDatabase: ChanceDatabase,
    private val readDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val writeDispatcher: CoroutineDispatcher = readDispatcher,
) : ImageRepository {
    override suspend fun get(uuid: String): Result<Image?> =
        readDispatcher.runResult("failed to get image uuid=$uuid") {
            chanceDatabase.imageQueries
                .getImageByUuid(uuid)
                .executeAsOneOrNull()
                ?.toDomain()
        }

    override suspend fun get(uuids: List<String>): Result<List<Image>> =
        readDispatcher.runResult("failed to get images uuids=$uuids") {
            if (uuids.isEmpty()) {
                emptyList()
            } else {
                chanceDatabase.imageQueries
                    .getImagesByUuids(uuids)
                    .executeAsList()
                    .map { it.toDomain() }
            }
        }

    override suspend fun store(image: Image): Result<Unit> =
        writeDispatcher.validateAndRunResult(
            model = image,
            validator = Validator::validate,
            logMessagePrefix = "Image validation failed for uuid=${image.uuid}",
        ) {
            chanceDatabase.imageQueries.save(image)
        }
}
