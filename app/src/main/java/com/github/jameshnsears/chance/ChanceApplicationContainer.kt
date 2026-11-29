package com.github.jameshnsears.chance

import android.content.Context
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.data.repository.RepositoryStateImporter
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.suspendCancellableResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import timber.log.Timber

@Suppress("TooGenericExceptionCaught")
class ChanceApplicationContainer(
    val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val componentBuilder: (Context, CoroutineDispatcher) -> ChanceRepository = { ctx, dispatcher ->
        RepositoryFactory.buildSqlDelight(ctx, dispatcher)
    },
) {
    val initializeRepository: suspend (Context) -> Result<ChanceRepository> = { context ->
        suspendCancellableResult("failed to initialize repository", ioDispatcher) {
            val components = componentBuilder(context, ioDispatcher)
            try {
                val importer =
                    RepositoryStateImporter(
                        components.repositoryStateStore,
                        ioDispatcher,
                    )
                importer.importIfEmpty(
                    context,
                    "sql-repository-state.json",
                    AppErrors.Log.LOAD_SQL_STATE_FAILED.toString(),
                )
                components
            } catch (e: CancellationException) {
                components.close()
                throw e
            } catch (e: Exception) {
                components.close()
                Timber.e(e, AppErrors.Log.LOAD_SQL_STATE_FAILED.toString())
                throw e
            }
        }
    }
}
