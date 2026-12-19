package com.github.jameshnsears.chance.data.repository.preview.datasource

import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.asRepositoryResult
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class PreviewSettingsRepository(
    private val stateFlow: MutableStateFlow<PreviewRepositoryState>,
) : SettingsRepository {
    override fun getSettings(): Flow<Result<Settings?>> =
        stateFlow
            .map { it.settings }
            .distinctUntilChanged()
            .asRepositoryResult()

    override suspend fun store(settings: Settings): Result<Unit> =
        validateAndRunResult(
            model = settings,
            validator = Validator::validate,
            logMessagePrefix = "Setting validation failed",
        ) {
            stateFlow.update { it.copy(settings = settings) }
        }
}
