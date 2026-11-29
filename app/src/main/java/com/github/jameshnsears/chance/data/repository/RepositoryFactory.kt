package com.github.jameshnsears.chance.data.repository

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.github.jameshnsears.chance.data.importexport.SqlRepositoryStateStore
import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.data.repository.preview.datasource.PreviewRepositoryStateStore
import com.github.jameshnsears.chance.data.repository.sql.buildDatabaseWithAdapters
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightCollectionRepository
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightImageRepository
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightLockedPlayRepository
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightPlayRepository
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightSetRepository
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightSettingsRepository
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import timber.log.Timber

object RepositoryFactory {
    const val DATABASE_NAME = "chance.db"

    fun buildSqlDelight(
        context: Context,
        ioDispatcher: CoroutineDispatcher,
        database: ChanceDatabase? = null,
        sqlDriver: SqlDriver? = null,
    ): ChanceRepository {
        val driver =
            sqlDriver ?: if (database == null) {
                AndroidSqliteDriver(
                    schema = ChanceDatabase.Schema,
                    context = context,
                    name = DATABASE_NAME,
                    callback =
                        object : AndroidSqliteDriver.Callback(ChanceDatabase.Schema) {
                            override fun onOpen(db: SupportSQLiteDatabase) {
                                db.applyPragmas()
                            }
                        },
                )
            } else {
                null
            }

        val db = database ?: buildDatabaseWithAdapters(driver!!)

        val databaseDispatcher =
            try {
                ioDispatcher.limitedParallelism(1)
            } catch (e: UnsupportedOperationException) {
                Timber.w(e, "limitedParallelism(1) not supported by dispatcher; falling back to ioDispatcher")
                ioDispatcher
            }

        val settingsRepository = SqlDelightSettingsRepository(db, databaseDispatcher, databaseDispatcher)

        val repositoryStateStore =
            SqlRepositoryStateStore(
                db,
                databaseDispatcher,
                databaseDispatcher,
            )

        val setRepository =
            SqlDelightSetRepository(context, db, repositoryStateStore, databaseDispatcher, databaseDispatcher)
        val imageRepository = SqlDelightImageRepository(db, databaseDispatcher, databaseDispatcher)
        val collectionRepository = SqlDelightCollectionRepository(db, databaseDispatcher, databaseDispatcher)
        val playRepository = SqlDelightPlayRepository(db, databaseDispatcher, databaseDispatcher)
        val lockedPlayRepository = SqlDelightLockedPlayRepository(db, databaseDispatcher, databaseDispatcher)

        return ChanceRepository(
            settingsRepository = settingsRepository,
            setRepository = setRepository,
            imageRepository = imageRepository,
            collectionRepository = collectionRepository,
            playRepository = playRepository,
            lockedPlayRepository = lockedPlayRepository,
            repositoryStateStore = repositoryStateStore,
            driver = driver,
        )
    }

    fun buildPreview(
        context: Context? = null,
        initialSettings: Settings? = null,
        initialPlays: List<Play> = emptyList(),
    ): ChanceRepository {
        val stateFlow =
            MutableStateFlow(
                PreviewRepositoryState(
                    settings = initialSettings,
                    plays = initialPlays,
                ),
            )
        val previewRepositoryStateStore = PreviewRepositoryStateStore(context, stateFlow)

        return ChanceRepository(
            settingsRepository = previewRepositoryStateStore,
            setRepository = previewRepositoryStateStore,
            imageRepository = previewRepositoryStateStore,
            collectionRepository = previewRepositoryStateStore,
            playRepository = previewRepositoryStateStore,
            lockedPlayRepository = previewRepositoryStateStore,
            repositoryStateStore = previewRepositoryStateStore,
        )
    }
}
