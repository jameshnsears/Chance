package com.github.jameshnsears.chance.data.repository

import android.content.Context
import com.github.jameshnsears.chance.data.importexport.JsonConfig
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.decodeFromStream
import timber.log.Timber

@OptIn(ExperimentalSerializationApi::class)
class RepositoryStateImporter(
    private val repositoryStateStore: RepositoryStateStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun importIfEmpty(
        context: Context,
        assetName: String,
        errorLogMessage: String,
    ) {
        withContext(ioDispatcher) {
            repositoryStateStore.hasInitialImportDone().fold(
                onSuccess = { imported ->
                    if (!imported) {
                        import(context, assetName, errorLogMessage)
                    }
                },
                onFailure = { throwable ->
                    val error = throwable.toChanceError()
                    Timber.e(error.throwable, errorLogMessage)
                    throw error.throwable
                },
            )
        }
    }

    suspend fun import(
        context: Context,
        assetName: String,
        errorLogMessage: String,
    ) {
        withContext(ioDispatcher) {
            runCatching {
                val snapshot =
                    JsonConfig.json.decodeFromStream<RepositoryStateSnapshot>(
                        context.assets.open(assetName),
                    )
                repositoryStateStore.restoreRepositoryState(snapshot).getOrThrow()
            }.onSuccess {
                Timber.d("Imported initial state from %s", assetName)
            }.onFailure { throwable ->
                if (throwable is CancellationException) throw throwable
                val chanceError = throwable.toChanceError()
                Timber.e(chanceError.throwable, errorLogMessage)
                throw chanceError.throwable
            }
        }
    }
}
