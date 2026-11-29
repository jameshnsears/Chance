package com.github.jameshnsears.chance.data.repository.sql.datasource

import com.github.jameshnsears.chance.data.repository.sql.asResultOneOrNull
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.data.repository.sql.mapper.save
import com.github.jameshnsears.chance.data.repository.sql.mapper.toDomain
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class SqlDelightSettingsRepository(
    private val chanceDatabase: ChanceDatabase,
    private val readDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val writeDispatcher: CoroutineDispatcher = readDispatcher,
) : SettingsRepository {
    override fun getSettings(): Flow<Result<Settings?>> =
        chanceDatabase.settingQueries
            .getSetting()
            .asResultOneOrNull(readDispatcher, "failed to get settings") { it.toDomain() }

    override suspend fun store(settings: Settings): Result<Unit> =
        writeDispatcher.validateAndRunResult(
            model = settings,
            validator = Validator::validate,
            logMessagePrefix = "Setting validation failed",
        ) {
            chanceDatabase.settingQueries.save(settings)
        }
}
