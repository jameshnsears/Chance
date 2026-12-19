package com.github.jameshnsears.chance.ui.common

import androidx.compose.runtime.staticCompositionLocalOf
import coil3.ImageLoader

val LocalChanceImageLoader =
    staticCompositionLocalOf<ImageLoader> {
        error("LocalChanceImageLoader was not provided")
    }
