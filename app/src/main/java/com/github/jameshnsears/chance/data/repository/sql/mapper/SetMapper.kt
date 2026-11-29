package com.github.jameshnsears.chance.data.repository.sql.mapper

import com.github.jameshnsears.chance.data.repository.sql.local.ElementQueries
import com.github.jameshnsears.chance.data.repository.sql.local.SetQueries
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceSet as SqlSet
import com.github.jameshnsears.chance.data.repository.sql.local.Element as SqlElement
import com.github.jameshnsears.chance.domain.model.Element as ElementDomain

fun SqlSet.toDomain(): ChanceSet =
    ChanceSet(
        uuid = uuid,
        title = title,
        selected = selected,
        turns = turns,
        turnsBeforeDecommission = turnsBeforeDecommission,
        explode = explode,
        explodeWhen = explodeWhen,
        explodeValue = explodeValue,
        modifyScoreValue = modifyScoreValue,
        discard = discard,
        recycle = recycle,
        displayIndex = displayIndex,
    )

fun SqlElement.toDomain(): ElementDomain =
    ElementDomain(
        uuid = uuid,
        setUuid = setUuid,
        value = value_,
        imageUuid = imageUuid,
        description = description,
        valueOverride = valueOverride,
    )

fun SetQueries.save(set: ChanceSet) {
    saveSet(
        uuid = set.uuid,
        title = set.title,
        selected = set.selected,
        turns = set.turns,
        turnsBeforeDecommission = set.turnsBeforeDecommission,
        explode = set.explode,
        explodeWhen = set.explodeWhen,
        explodeValue = set.explodeValue,
        modifyScoreValue = set.modifyScoreValue,
        discard = set.discard,
        recycle = set.recycle,
        displayIndex = set.displayIndex,
    )
}

fun ElementQueries.save(element: ElementDomain) {
    saveElement(
        uuid = element.uuid,
        setUuid = element.setUuid,
        value_ = element.value,
        imageUuid = element.imageUuid,
        description = element.description,
        valueOverride = element.valueOverride,
    )
}
