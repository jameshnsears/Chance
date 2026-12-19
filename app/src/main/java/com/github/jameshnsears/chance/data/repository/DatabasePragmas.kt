package com.github.jameshnsears.chance.data.repository

import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver

object DatabasePragmas {
    const val FOREIGN_KEYS = "PRAGMA foreign_keys = ON"
    const val JOURNAL_MODE = "PRAGMA journal_mode = WAL"
    const val BUSY_TIMEOUT = "PRAGMA busy_timeout = 5000"
    const val SYNCHRONOUS = "PRAGMA synchronous = NORMAL"

    val PRAGMAS_WITH_FOREIGN_KEYS: List<String> =
        listOf(
            FOREIGN_KEYS,
            JOURNAL_MODE,
            BUSY_TIMEOUT,
            SYNCHRONOUS,
        )

    val PRAGMAS_WITHOUT_FOREIGN_KEYS: List<String> =
        listOf(
            JOURNAL_MODE,
            BUSY_TIMEOUT,
            SYNCHRONOUS,
        )

    val SUPPORT_SQLITE_PRAGMAS: List<String> =
        listOf(
            BUSY_TIMEOUT,
            SYNCHRONOUS,
        )

    fun pragmas(foreignKeys: Boolean = true): List<String> = if (foreignKeys) PRAGMAS_WITH_FOREIGN_KEYS else PRAGMAS_WITHOUT_FOREIGN_KEYS
}

fun SupportSQLiteDatabase.applyPragmas(foreignKeys: Boolean = true) {
    enableWriteAheadLogging()
    setForeignKeyConstraintsEnabled(foreignKeys)
    DatabasePragmas.SUPPORT_SQLITE_PRAGMAS.forEach { query(it, emptyArray<Any?>()).close() }
}

fun SqlDriver.applyPragmas(foreignKeys: Boolean = true) {
    DatabasePragmas.pragmas(foreignKeys).forEach { execute(null, it, 0) }
}
