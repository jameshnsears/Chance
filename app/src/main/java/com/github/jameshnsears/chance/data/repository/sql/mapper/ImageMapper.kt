package com.github.jameshnsears.chance.data.repository.sql.mapper

import com.github.jameshnsears.chance.data.repository.sql.local.ImageQueries
import com.github.jameshnsears.chance.data.repository.sql.local.Image as SqlImage
import com.github.jameshnsears.chance.domain.model.Image as ImageDomain

fun SqlImage.toDomain(): ImageDomain =
    ImageDomain(
        uuid = uuid,
        svg = svg,
    )

fun ImageQueries.save(image: ImageDomain) {
    saveImage(
        uuid = image.uuid,
        svg = image.svg,
    )
}
