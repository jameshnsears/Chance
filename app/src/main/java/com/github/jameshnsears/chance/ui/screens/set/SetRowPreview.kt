package com.github.jameshnsears.chance.ui.screens.set

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.ImageLoader
import coil3.svg.SvgDecoder
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun SetRowPreview() {
    val context = LocalContext.current
    val imageLoader =
        remember {
            ImageLoader
                .Builder(context)
                .components {
                    add(SvgDecoder.Factory())
                }.build()
        }

    ChanceTheme {
        SetRow(
            set =
                ChanceSet(
                    uuid = "1",
                    title = "Preview Set",
                ),
            images =
                listOf(
                    Image("1", """<svg viewBox="0 0 100 100"><circle cx="50" cy="50" r="40" stroke="black" stroke-width="3" fill="red" /></svg>"""),
                    Image("2", """<svg viewBox="0 0 100 100"><circle cx="50" cy="50" r="40" stroke="black" stroke-width="3" fill="red" /></svg>"""),
                ),
            elements =
                listOf(
                    Element(
                        uuid = "1",
                        setUuid = "1",
                        value = 1,
                        imageUuid = "1",
                        description = "First",
                        valueOverride = 1,
                    ),
                    Element(
                        uuid = "2",
                        setUuid = "1",
                        value = 2,
                        imageUuid = "2",
                        description = "Second",
                        valueOverride = 2,
                    ),
                ),
            onEdit = { _, _ -> },
            onDelete = {},
            onClone = {},
            imageLoader = imageLoader,
        )
    }
}

@PreviewLightDark
@Composable
fun SetRowSingleImagesPreview() {
    val context = LocalContext.current
    val imageLoader =
        remember {
            ImageLoader
                .Builder(context)
                .components {
                    add(SvgDecoder.Factory())
                }.build()
        }

    ChanceTheme {
        SetRow(
            set =
                ChanceSet(
                    uuid = "1",
                    title = "Preview Set",
                ),
            images =
                listOf(
                    Image("2", """<svg viewBox="0 0 100 100"><circle cx="50" cy="50" r="40" stroke="black" stroke-width="3" fill="red" /></svg>"""),
                ),
            elements =
                listOf(
                    Element(
                        uuid = "1",
                        setUuid = "1",
                        value = 1,
                        imageUuid = null,
                        description = "One",
                        valueOverride = 1,
                    ),
                    Element(
                        uuid = "2",
                        setUuid = "1",
                        value = 2,
                        imageUuid = "2",
                        description = "Two",
                        valueOverride = 2,
                    ),
                    Element(
                        uuid = "3",
                        setUuid = "1",
                        value = 3,
                        imageUuid = null,
                        description = "Three",
                        valueOverride = 3,
                    ),
                ),
            onEdit = { _, _ -> },
            onDelete = {},
            onClone = {},
            imageLoader = imageLoader,
        )
    }
}
