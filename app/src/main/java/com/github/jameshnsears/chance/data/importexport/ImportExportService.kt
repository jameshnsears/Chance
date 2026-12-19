package com.github.jameshnsears.chance.data.importexport

import android.content.ContentResolver
import android.net.Uri
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.ChanceErrorException
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.flatMap
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.importexport.SnapshotLimitExceededException
import com.github.jameshnsears.chance.domain.model.SvgConverter
import com.github.jameshnsears.chance.domain.suspendCancellableResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream

@OptIn(ExperimentalSerializationApi::class)
class ImportExportService(
    private val repositoryStateStore: RepositoryStateStore,
    private val contentResolver: ContentResolver,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val maxSize: Long = AppConfig.MAX_SIZE,
) {
    suspend fun exportData(uri: Uri): Result<Unit> =
        withContext(ioDispatcher) {
            Timber.d("Export started")
            repositoryStateStore.getRepositoryState().flatMap { state ->
                val validationErrors = Validator.validate(state)
                if (validationErrors.isNotEmpty()) {
                    Result.failure(ChanceErrorException(ChanceError.validation(validationErrors)))
                } else {
                    val exportState = state.copy(version = RepositoryStateSnapshot.CURRENT_VERSION)
                    suspendCancellableResult(
                        logMessage = AppErrors.Log.EXPORT_FAILED.toString(),
                    ) {
                        val bufferedOutput = ByteArrayOutputStream()
                        val countingStream = CountingOutputStream(bufferedOutput, maxSize)
                        JsonConfig.json.encodeToStream(
                            RepositoryStateSnapshot.serializer(),
                            exportState,
                            countingStream,
                        )
                        countingStream.flush()

                        openExportOutputStream(uri).use { targetStream ->
                            bufferedOutput.writeTo(targetStream)
                            targetStream.flush()
                        }
                        notifyUriChanged(uri)
                        Timber.i("Export completed")
                    }
                }
            }
        }

    suspend fun importData(uri: Uri): Result<Unit> =
        withContext(ioDispatcher) {
            Timber.d("Import started")
            suspendCancellableResult(
                logMessage = AppErrors.Log.IMPORT_FAILED.toString(),
                errorMapper = ::mapImportReadError,
            ) {
                notifyUriChanged(uri)
                val inputStream =
                    contentResolver.openInputStream(uri)
                        ?: throw IOException(AppErrors.General.IO_FAILED_OPEN_INPUT_STREAM.toString())

                val snapshot =
                    LimitedInputStream(inputStream, maxSize).use { stream ->
                        JsonConfig.json.decodeFromStream<RepositoryStateSnapshot>(stream)
                    }

                if (snapshot.version > RepositoryStateSnapshot.CURRENT_VERSION) {
                    throw ChanceErrorException(
                        ChanceError.importVersion(
                            IOException(
                                "File version ${snapshot.version} is newer than app version ${RepositoryStateSnapshot.CURRENT_VERSION}",
                            ),
                        ),
                    )
                }

                val countingStream = CountingOutputStream(null, maxSize)
                JsonConfig.json.encodeToStream(RepositoryStateSnapshot.serializer(), snapshot, countingStream)

                snapshot
            }.flatMap { state ->
                repositoryStateStore.restoreRepositoryState(state).fold(
                    onSuccess = { Result.success(Unit) },
                    onFailure = { failure ->
                        val error = failure.toChanceError()
                        if (error.code == "validation") {
                            Result.failure(failure)
                        } else {
                            Result.failure(ChanceErrorException(ChanceError.importPersistence(error.throwable)))
                        }
                    },
                )
            }.onSuccess {
                Timber.i("Import completed")
            }
        }

    private fun openExportOutputStream(uri: Uri): OutputStream {
        val truncatingStream =
            try {
                contentResolver.openOutputStream(uri, "wt")
            } catch (exception: FileNotFoundException) {
                Timber.w(exception, "Export provider does not support truncate mode; retrying with write mode")
                null
            } catch (exception: IllegalArgumentException) {
                Timber.w(exception, "Export provider rejected truncate mode; retrying with write mode")
                null
            }

        return truncatingStream
            ?: contentResolver.openOutputStream(uri, "w")
            ?: throw IOException("Failed to open export destination")
    }

    private fun notifyUriChanged(uri: Uri) {
        try {
            contentResolver.notifyChange(uri, null)
        } catch (exception: SecurityException) {
            Timber.w(exception, "Unable to notify content resolver for uri")
        }
    }

    private fun mapImportReadError(throwable: Throwable): ChanceError =
        when (throwable) {
            is ChanceErrorException -> throwable.chanceError
            is SnapshotLimitExceededException -> ChanceError.importLimit(throwable)
            is SerializationException -> ChanceError.jsonParse(throwable)
            is IOException -> ChanceError.importFile(throwable)
            is SecurityException -> ChanceError.importFile(throwable)
            else -> ChanceError.importUnexpected(throwable)
        }

    private typealias LimitedInputStream = SvgConverter.LimitedInputStream

    private class CountingOutputStream(
        private val wrapped: OutputStream?,
        private val maxSize: Long,
    ) : OutputStream() {
        var bytesWritten = 0L
            private set

        override fun write(b: Int) {
            bytesWritten++
            enforceSizeLimit()
            wrapped?.write(b)
        }

        override fun write(
            b: ByteArray,
            off: Int,
            len: Int,
        ) {
            bytesWritten += len
            enforceSizeLimit()
            wrapped?.write(b, off, len)
        }

        private fun enforceSizeLimit() {
            if (bytesWritten > maxSize) {
                throw IOException("Output stream exceeds maximum allowed size of $maxSize bytes")
            }
        }

        override fun flush() {
            wrapped?.flush()
        }

        override fun close() {
            wrapped?.close()
        }
    }
}
