package com.github.jameshnsears.chance.data.repository.sql

import app.cash.sqldelight.Query
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.github.jameshnsears.chance.domain.asRepositoryResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

fun <T : Any, R> Query<T>.asResultList(
    dispatcher: CoroutineDispatcher,
    logMessage: String,
    transform: (T) -> R,
): Flow<Result<List<R>>> =
    asFlow()
        .mapToList(dispatcher)
        .map { list -> list.map(transform) }
        .asRepositoryResult(logMessage)

fun <T : Any> Query<T>.asResultList(
    dispatcher: CoroutineDispatcher,
    logMessage: String,
): Flow<Result<List<T>>> =
    asFlow()
        .mapToList(dispatcher)
        .asRepositoryResult(logMessage)

fun <T : Any, R> Query<T>.asResultOneOrNull(
    dispatcher: CoroutineDispatcher,
    logMessage: String,
    transform: (T) -> R,
): Flow<Result<R?>> =
    asFlow()
        .mapToOneOrNull(dispatcher)
        .map { it?.let(transform) }
        .asRepositoryResult(logMessage)
