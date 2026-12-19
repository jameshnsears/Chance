package com.github.jameshnsears.chance.domain

import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.ChanceErrorException
import com.github.jameshnsears.chance.domain.error.ValidationError
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.error.toValidationFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import timber.log.Timber

inline fun <T, R> Result<T>.flatMap(transform: (T) -> Result<R>): Result<R> =
    fold(
        onSuccess = transform,
        onFailure = { Result.failure(it) },
    )

@Suppress("TooGenericExceptionCaught")
suspend inline fun <T> suspendCancellableResult(
    logMessage: String = "",
    dispatcher: CoroutineDispatcher? = null,
    errorMapper: (Throwable) -> ChanceError = { it.toChanceError() },
    crossinline block: suspend () -> T,
): Result<T> =
    try {
        val result =
            if (dispatcher != null) {
                withContext(dispatcher) { block() }
            } else {
                block()
            }
        Result.success(result)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val error = errorMapper(e)
        Timber.e(e, logMessage.ifBlank { "Exception caught in suspendCancellableResult" })
        Result.failure(ChanceErrorException(error))
    }

suspend inline fun <T> CoroutineDispatcher.runResult(
    logMessage: String = "",
    errorMapper: (Throwable) -> ChanceError = { it.toChanceError() },
    crossinline block: suspend () -> T,
): Result<T> = suspendCancellableResult(logMessage, this, errorMapper, block)

@Suppress("TooGenericExceptionCaught")
suspend inline fun <T> CoroutineDispatcher.runResultWithValidation(
    logMessage: String = "",
    errorMapper: (Throwable) -> ChanceError = { it.toChanceError() },
    crossinline block: suspend () -> Result<T>,
): Result<T> =
    try {
        withContext(this) {
            block()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val error = errorMapper(e)
        Timber.e(e, logMessage.ifBlank { "Exception caught in runResultWithValidation" })
        Result.failure(ChanceErrorException(error))
    }

suspend inline fun <T, R> validateAndRunResult(
    model: T,
    crossinline validator: (T) -> List<ValidationError>,
    logMessagePrefix: String,
    dispatcher: CoroutineDispatcher? = null,
    crossinline block: suspend () -> R,
): Result<R> {
    val errors = validator(model)
    return errors.toValidationFailure(logMessagePrefix)
        ?: suspendCancellableResult(logMessagePrefix, dispatcher, block = block)
}

suspend inline fun <T, R> CoroutineDispatcher.validateAndRunResult(
    model: T,
    crossinline validator: (T) -> List<ValidationError>,
    logMessagePrefix: String,
    crossinline block: suspend () -> R,
): Result<R> = validateAndRunResult(model, validator, logMessagePrefix, this, block)

fun <T> Flow<T>.asRepositoryResult(
    logMessage: String = "",
    errorMapper: (Throwable) -> ChanceError = { it.toChanceError() },
): Flow<Result<T>> =
    map<T, Result<T>> { Result.success(it) }
        .catch {
            Timber.e(it, logMessage.ifBlank { "Exception caught in asRepositoryResult" })
            emit(Result.failure(ChanceErrorException(errorMapper(it))))
        }
