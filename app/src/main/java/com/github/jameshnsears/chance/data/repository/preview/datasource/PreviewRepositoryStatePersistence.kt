package com.github.jameshnsears.chance.data.repository.preview.datasource

import android.content.Context
import com.github.jameshnsears.chance.data.repository.RepositoryStateImporter
import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.ChanceErrorException
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.suspendCancellableResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class PreviewRepositoryStatePersistence(
    private val context: Context? = null,
    private val stateFlow: MutableStateFlow<PreviewRepositoryState>,
) : RepositoryStateStore {
    override suspend fun getRepositoryState(): Result<RepositoryStateSnapshot> =
        suspendCancellableResult("failed to get repository state") {
            val currentState = stateFlow.value
            RepositoryStateSnapshot(
                version = RepositoryStateSnapshot.CURRENT_VERSION,
                epoch = System.currentTimeMillis(),
                settings = currentState.settings,
                sets = currentState.sets,
                collections = currentState.collections,
                elements = currentState.elements,
                images = currentState.images,
                lockedPlays = currentState.lockedPlays,
                plays = currentState.plays,
                collectionSets = currentState.collectionSets,
            )
        }

    override suspend fun restoreRepositoryState(state: RepositoryStateSnapshot): Result<Unit> {
        val errors = Validator.validate(state)
        if (errors.isNotEmpty()) {
            return Result.failure(ChanceErrorException(ChanceError.validation(errors)))
        }

        return suspendCancellableResult("failed to restore repository state") {
            stateFlow.update {
                PreviewRepositoryState(
                    settings = state.settings,
                    sets = state.sets,
                    elements = state.elements,
                    images = state.images,
                    collections = state.collections,
                    collectionSets = state.collectionSets,
                    plays = state.plays,
                    lockedPlays = state.lockedPlays,
                )
            }
        }
    }

    override suspend fun hasInitialImportDone(): Result<Boolean> = Result.success(false)

    suspend fun importInitialState(): Result<Unit> =
        suspendCancellableResult("failed to reset repository") {
            val ctx = context ?: error("Context required for reset")
            val importer = RepositoryStateImporter(this)
            importer.import(
                ctx,
                "sql-repository-state.json",
                "failed to import sql-repository-state.json",
            )
        }
}
