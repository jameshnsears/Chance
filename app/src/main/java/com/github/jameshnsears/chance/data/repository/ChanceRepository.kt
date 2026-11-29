package com.github.jameshnsears.chance.data.repository

import app.cash.sqldelight.db.SqlDriver
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.domain.repository.LockedPlayRepository
import com.github.jameshnsears.chance.domain.repository.PlayRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.repository.SettingsRepository

data class ChanceRepository(
    val settingsRepository: SettingsRepository,
    val setRepository: SetRepository,
    val imageRepository: ImageRepository,
    val collectionRepository: CollectionRepository,
    val playRepository: PlayRepository,
    val lockedPlayRepository: LockedPlayRepository,
    val repositoryStateStore: RepositoryStateStore,
    val driver: SqlDriver? = null,
) {
    fun close() {
        driver?.close()
    }
}
