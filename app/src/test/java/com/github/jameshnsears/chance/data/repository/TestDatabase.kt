package com.github.jameshnsears.chance.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.github.jameshnsears.chance.data.repository.sql.buildDatabaseWithAdapters
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import java.io.File

object TestDatabase {
    fun createInMemory(
        url: String = JdbcSqliteDriver.IN_MEMORY,
        foreignKeys: Boolean = true,
    ): ChanceDatabase {
        if (url != JdbcSqliteDriver.IN_MEMORY) {
            val file = File(url.removePrefix("jdbc:sqlite:")).absoluteFile
            file.parentFile?.mkdirs()
            if (file.exists()) {
                file.delete()
            }
        }
        val driver = JdbcSqliteDriver(url)
        ChanceDatabase.Schema.create(driver)
        driver.applyPragmas(foreignKeys)
        return buildDatabaseWithAdapters(driver)
    }
}
