package com.github.jameshnsears.chance.data.repository.preview.datasource

import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.asRepositoryResult
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.repository.LockedPlayRepository
import com.github.jameshnsears.chance.domain.suspendCancellableResult
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class PreviewLockedPlayRepository(
    private val stateFlow: MutableStateFlow<PreviewRepositoryState>,
) : LockedPlayRepository {
    override fun getLockedPlays(): Flow<Result<List<LockedPlay>>> =
        stateFlow
            .map { it.lockedPlays }
            .distinctUntilChanged()
            .map { it.sortedBy(LockedPlay::playUuid) }
            .asRepositoryResult()

    override suspend fun store(lockedPlay: LockedPlay): Result<Unit> =
        validateAndRunResult(
            model = lockedPlay,
            validator = Validator::validate,
            logMessagePrefix = "LockedPlay validation failed for playUuid=${lockedPlay.playUuid}",
        ) {
            stateFlow.update { current ->
                current.copy(
                    lockedPlays = current.lockedPlays.filterNot { it.playUuid == lockedPlay.playUuid } + lockedPlay,
                )
            }
        }

    override suspend fun delete(playUuid: String): Result<Unit> =
        suspendCancellableResult("failed to delete locked play") {
            stateFlow.update { current ->
                current.copy(lockedPlays = current.lockedPlays.filterNot { it.playUuid == playUuid })
            }
        }
}
