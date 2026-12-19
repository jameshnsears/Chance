package com.github.jameshnsears.chance.data.repository.sql.mapper

import com.github.jameshnsears.chance.data.repository.sql.local.PlayQueries
import com.github.jameshnsears.chance.data.repository.sql.local.Play as SqlPlay
import com.github.jameshnsears.chance.domain.model.Play as PlayDomain

fun SqlPlay.toDomain(): PlayDomain =
    PlayDomain(
        uuid = uuid,
        epoch = epoch,
        turnIndex = turnIndex,
        explodeIndex = explodeIndex,
        scoreAdjustment = scoreAdjustment,
        score = score,
        discarded = discarded,
        elementUuid = elementUuid,
        collectionUuid = collectionUuid,
    )

fun PlayQueries.save(play: PlayDomain) {
    savePlay(
        uuid = play.uuid,
        epoch = play.epoch,
        turnIndex = play.turnIndex,
        explodeIndex = play.explodeIndex,
        scoreAdjustment = play.scoreAdjustment,
        score = play.score,
        discarded = play.discarded,
        elementUuid = play.elementUuid,
        collectionUuid = play.collectionUuid,
    )
}
