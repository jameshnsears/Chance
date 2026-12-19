package com.github.jameshnsears.chance.ui.common

import android.app.Activity
import android.content.res.Configuration
import android.view.View
import android.view.Window
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

fun findDialogOrActivityWindow(view: View): Window? {
    var parent = view.parent
    var dialogWindow: Window? = null
    while (parent != null) {
        if (parent is DialogWindowProvider) {
            dialogWindow = parent.window
            break
        }
        parent = parent.parent
    }
    return dialogWindow ?: (view.context as? Activity)?.window
}

@Composable
fun SurfaceSystemBars() {
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val lightSystemBars = !isSystemInDarkTheme()

    if (!view.isInEditMode) {
        SideEffect {
            val window = findDialogOrActivityWindow(view)
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = lightSystemBars
                controller.isAppearanceLightNavigationBars = lightSystemBars
                if (isLandscape) {
                    controller.show(WindowInsetsCompat.Type.navigationBars())
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }
}
