package com.github.jameshnsears.chance.ui.screens.play

import androidx.compose.runtime.Composable
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun PlayRowPreview() {
    val firstPlayUuid = "12345678-1234-1234-1234-1234567890ab"
    val element =
        Element(
            uuid = "element-uuid",
            setUuid = "set-uuid",
            value = 6,
            imageUuid = "image-uuid",
            description = "Critical hit",
            valueOverride = 12,
        )
    val secondElement =
        Element(
            uuid = "second-element-uuid",
            setUuid = "set-uuid",
            value = 3,
            imageUuid = "image-uuid",
            description = "Success",
            valueOverride = 3,
        )
    val image =
        Image(
            uuid = "image-uuid",
            svg = """<svg viewBox="0 0 100 100"><circle cx="50" cy="50" r="40" stroke="black" stroke-width="3" fill="red" /></svg>""",
        )
    val play =
        Play(
            uuid = firstPlayUuid,
            epoch = 1630742400000L,
            turnIndex = 0,
            explodeIndex = 0,
            scoreAdjustment = 0,
            score = 15,
            elementUuid = "element-uuid",
            collectionUuid = "collection-uuid",
        )

    ChanceTheme {
        PlayRow(
            collections =
                PlayRowCollections(
                    plays = listOf(play),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = element,
                                image = image,
                                scoreAdjustment = 2,
                                isDiscarded = true,
                                setTitle = "set 1",
                                playUuid = firstPlayUuid,
                            ),
                            PlayRowElement(
                                element = secondElement,
                                image = image,
                                explodeIndex = 1,
                                isExplosion = true,
                                setTitle = "set 1",
                                collectionTitle = "collection 1",
                                playUuid = "second-element-play-uuid",
                            ),
                        ),
                    lockedPlays =
                        listOf(
                            LockedPlay(
                                playUuid = firstPlayUuid,
                                displayIndex = 0,
                            ),
                        ),
                ),
            settings =
                Settings(
                    setTitle = true,
                    collectionTitle = true,
                    playIndexTime = true,
                    total = true,
                    rules = true,
                    elementDescription = true,
                ),
        )
    }
}
