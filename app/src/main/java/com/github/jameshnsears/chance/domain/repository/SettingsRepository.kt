package com.github.jameshnsears.chance.domain.repository

import com.github.jameshnsears.chance.domain.model.Settings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getSettings(): Flow<Result<Settings?>>

    suspend fun store(settings: Settings): Result<Unit>
}
