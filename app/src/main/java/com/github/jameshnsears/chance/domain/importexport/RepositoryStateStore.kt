package com.github.jameshnsears.chance.domain.importexport

interface RepositoryStateStore {
    suspend fun getRepositoryState(): Result<RepositoryStateSnapshot>

    suspend fun restoreRepositoryState(state: RepositoryStateSnapshot): Result<Unit>

    suspend fun hasInitialImportDone(): Result<Boolean>
}
