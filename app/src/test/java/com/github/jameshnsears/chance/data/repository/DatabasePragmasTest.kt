package com.github.jameshnsears.chance.data.repository

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test
import kotlin.test.assertEquals

class DatabasePragmasTest {
    @Test
    fun `pragmas returns the complete SQL list based on foreign key setting`() {
        assertEquals(
            listOf(
                DatabasePragmas.FOREIGN_KEYS,
                DatabasePragmas.JOURNAL_MODE,
                DatabasePragmas.BUSY_TIMEOUT,
                DatabasePragmas.SYNCHRONOUS,
            ),
            DatabasePragmas.pragmas(foreignKeys = true),
        )
        assertEquals(
            listOf(
                DatabasePragmas.JOURNAL_MODE,
                DatabasePragmas.BUSY_TIMEOUT,
                DatabasePragmas.SYNCHRONOUS,
            ),
            DatabasePragmas.pragmas(foreignKeys = false),
        )
    }

    @Test
    fun `support sqlite database applyPragmas executes all configured pragmas`() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        val cursor = mockk<Cursor>(relaxed = true)
        every { db.query(any<String>(), any()) } returns cursor

        db.applyPragmas()

        verify(exactly = 1) { db.enableWriteAheadLogging() }
        verify(exactly = 1) { db.setForeignKeyConstraintsEnabled(true) }
        verify(exactly = 1) { db.query(DatabasePragmas.BUSY_TIMEOUT, any()) }
        verify(exactly = 1) { db.query(DatabasePragmas.SYNCHRONOUS, any()) }
        verify(atLeast = 2) { cursor.close() }
    }

    @Test
    fun `support sqlite database applyPragmas can skip foreign keys pragma`() {
        val db = mockk<SupportSQLiteDatabase>(relaxed = true)
        val cursor = mockk<Cursor>(relaxed = true)
        every { db.query(any<String>(), any()) } returns cursor

        db.applyPragmas(foreignKeys = false)

        verify(exactly = 1) { db.enableWriteAheadLogging() }
        verify(exactly = 1) { db.setForeignKeyConstraintsEnabled(false) }
        verify(exactly = 1) { db.query(DatabasePragmas.BUSY_TIMEOUT, any()) }
        verify(exactly = 1) { db.query(DatabasePragmas.SYNCHRONOUS, any()) }
        verify(atLeast = 2) { cursor.close() }
    }
}
