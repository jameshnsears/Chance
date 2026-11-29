package com.github.jameshnsears.chance.ui.screens.set.edit.element

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.ImageLoader
import coil3.svg.SvgDecoder
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.ui.common.PreviewLightDark
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditState
import com.github.jameshnsears.chance.ui.theme.ChanceTheme

@PreviewLightDark
@Composable
fun EditElementPreview() {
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
        EditElement(
            state =
                SetEditState(
                    ChanceSet(
                        uuid = "123",
                        title = "Preview Set",
                    ),
                ),
            images = listOf(Image(uuid = "456", svg = null)),
            initialImageUuid = "456",
            imageLoader = imageLoader,
            onImageLoaded = {},
        )
    }
}
