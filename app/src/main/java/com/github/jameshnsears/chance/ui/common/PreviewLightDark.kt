package com.github.jameshnsears.chance.ui.common

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.ANNOTATION_CLASS,
)
@Preview(
    name = "Light",
    showBackground = true,
    heightDp = 1200,
)
@Preview(
    name = "Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    heightDp = 1200,
)
annotation class PreviewLightDark
