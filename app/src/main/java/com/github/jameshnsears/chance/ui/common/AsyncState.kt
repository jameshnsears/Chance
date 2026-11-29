package com.github.jameshnsears.chance.ui.common

import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.toChanceError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

sealed interface AsyncState<out T> {
    data object Loading : AsyncState<Nothing>

    data class Success<T>(
        val data: T,
    ) : AsyncState<T>

    data class Error(
        val error: ChanceError,
    ) : AsyncState<Nothing>
}

fun <T> Result<T>.toAsyncState(): AsyncState<T> =
    fold(
        onSuccess = { AsyncState.Success(it) },
        onFailure = { AsyncState.Error(it.toChanceError()) },
    )

fun <T> Flow<Result<T>>.asAsyncState(): Flow<AsyncState<T>> = map { it.toAsyncState() }.onStart { emit(AsyncState.Loading) }
