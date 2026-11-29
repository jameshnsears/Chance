package com.github.jameshnsears.chance.data.repository.sql

import app.cash.sqldelight.adapter.primitive.FloatColumnAdapter
import app.cash.sqldelight.adapter.primitive.IntColumnAdapter
import app.cash.sqldelight.db.SqlDriver
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.data.repository.sql.local.CollectionSet
import com.github.jameshnsears.chance.data.repository.sql.local.Element
import com.github.jameshnsears.chance.data.repository.sql.local.Locked
import com.github.jameshnsears.chance.data.repository.sql.local.Play
import com.github.jameshnsears.chance.data.repository.sql.local.Setting
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceSet as SqlSet
import com.github.jameshnsears.chance.data.repository.sql.local.Collection as SqlCollection

object DatabaseAdapters {
    val setAdapter =
        SqlSet.Adapter(
            turnsAdapter = IntColumnAdapter,
            turnsBeforeDecommissionAdapter = IntColumnAdapter,
            explodeValueAdapter = IntColumnAdapter,
            modifyScoreValueAdapter = IntColumnAdapter,
            displayIndexAdapter = IntColumnAdapter,
        )

    val elementAdapter =
        Element.Adapter(
            value_Adapter = IntColumnAdapter,
            valueOverrideAdapter = IntColumnAdapter,
        )

    val playAdapter =
        Play.Adapter(
            turnIndexAdapter = IntColumnAdapter,
            explodeIndexAdapter = IntColumnAdapter,
            scoreAdjustmentAdapter = IntColumnAdapter,
            scoreAdapter = IntColumnAdapter,
            discardedAdapter = IntColumnAdapter,
        )

    val lockedAdapter =
        Locked.Adapter(
            displayIndexAdapter = IntColumnAdapter,
        )

    val collectionAdapter =
        SqlCollection.Adapter(
            displayIndexAdapter = IntColumnAdapter,
        )

    val collectionSetAdapter =
        CollectionSet.Adapter(
            instancesAdapter = IntColumnAdapter,
        )

    val settingAdapter =
        Setting.Adapter(
            idAdapter = IntColumnAdapter,
            resizeAdapter = FloatColumnAdapter,
        )
}

fun buildDatabaseWithAdapters(driver: SqlDriver): ChanceDatabase =
    ChanceDatabase(
        driver = driver,
        CollectionAdapter = DatabaseAdapters.collectionAdapter,
        CollectionSetAdapter = DatabaseAdapters.collectionSetAdapter,
        ElementAdapter = DatabaseAdapters.elementAdapter,
        LockedAdapter = DatabaseAdapters.lockedAdapter,
        PlayAdapter = DatabaseAdapters.playAdapter,
        ChanceSetAdapter = DatabaseAdapters.setAdapter,
        SettingAdapter = DatabaseAdapters.settingAdapter,
    )
