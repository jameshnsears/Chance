package com.github.jameshnsears.chance.data.repository.sql.mapper

import com.github.jameshnsears.chance.data.repository.sql.local.Setting
import com.github.jameshnsears.chance.data.repository.sql.local.SettingQueries
import com.github.jameshnsears.chance.domain.model.Settings

fun Setting.toDomain(): Settings =
    Settings(
        id = id,
        playIndexTime = playIndexTime,
        total = total,
        setTitle = setTitle,
        elementScore = elementScore,
        rules = rules,
        elementDescription = elementDescription,
        elementSVG = elementSVG,
        shuffleSets = shuffleSets,
        totalTTS = totalTTS,
        resize = resize,
        collectionTitle = collectionTitle,
        history = history,
    )

fun SettingQueries.save(settings: Settings) {
    saveSetting(
        playIndexTime = settings.playIndexTime,
        total = settings.total,
        setTitle = settings.setTitle,
        elementScore = settings.elementScore,
        rules = settings.rules,
        elementDescription = settings.elementDescription,
        elementSVG = settings.elementSVG,
        shuffleSets = settings.shuffleSets,
        totalTTS = settings.totalTTS,
        resize = settings.resize,
        collectionTitle = settings.collectionTitle,
        history = settings.history,
    )
}
