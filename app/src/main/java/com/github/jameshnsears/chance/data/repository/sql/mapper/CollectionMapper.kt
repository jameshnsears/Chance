package com.github.jameshnsears.chance.data.repository.sql.mapper

import com.github.jameshnsears.chance.data.repository.sql.local.CollectionQueries
import com.github.jameshnsears.chance.data.repository.sql.local.CollectionSet
import com.github.jameshnsears.chance.data.repository.sql.local.CollectionSetQueries
import com.github.jameshnsears.chance.data.repository.sql.local.Collection as SqlCollection
import com.github.jameshnsears.chance.domain.model.ChanceCollection as CollectionDomain
import com.github.jameshnsears.chance.domain.model.CollectionSet as CollectionSetDomain

fun SqlCollection.toDomain(): CollectionDomain =
    CollectionDomain(
        uuid = uuid,
        name = name,
        notes = notes,
        displayIndex = displayIndex,
        selected = selected,
    )

fun CollectionSet.toDomain(): CollectionSetDomain =
    CollectionSetDomain(
        collectionUuid = collectionUuid,
        instances = instances,
        setUuid = setUuid,
    )

fun CollectionQueries.save(collection: CollectionDomain) {
    saveCollection(
        uuid = collection.uuid,
        name = collection.name,
        notes = collection.notes,
        displayIndex = collection.displayIndex,
        selected = collection.selected,
    )
}

fun CollectionSetQueries.save(collectionSet: CollectionSetDomain) {
    saveCollectionSet(
        collectionUuid = collectionSet.collectionUuid,
        instances = collectionSet.instances,
        setUuid = collectionSet.setUuid,
    )
}
