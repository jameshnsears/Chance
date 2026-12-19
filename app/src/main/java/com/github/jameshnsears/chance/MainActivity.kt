package com.github.jameshnsears.chance

import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import com.github.jameshnsears.chance.ui.initialize.InitializeViewModel
import com.github.jameshnsears.chance.ui.screens.ChanceScreen
import com.github.jameshnsears.chance.ui.shortcut.ShortcutYesNoActivity
import timber.log.Timber

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        Timber.d("Main activity created (restored=%b)", savedInstanceState != null)

        val appContainer = (application as ChanceApplication).container

        val initializeViewModel =
            ViewModelProvider(
                this,
                InitializeViewModel.Factory(
                    application,
                    appContainer.initializeRepository,
                ),
            )[InitializeViewModel::class.java]

        splashScreen.setKeepOnScreenCondition {
            initializeViewModel.uiState.value is InitializeViewModel.UiState.Loading
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        installShortcut()

        window.isNavigationBarContrastEnforced = false

        setContent {
            ChanceScreen(
                initializeViewModel = initializeViewModel,
            )
        }
    }

    private fun installShortcut() {
        val shortcutManager = getSystemService(ShortcutManager::class.java) ?: return

        runCatching {
            shortcutManager.pushDynamicShortcut(
                createShortcut(
                    getString(R.string.app_shortcut),
                    Icon.createWithResource(
                        applicationContext,
                        R.drawable.ic_shortcut_yes_no,
                    ),
                ),
            )
        }.onFailure { exception ->
            Timber.w(exception, "Unable to publish dynamic shortcut")
        }
    }

    private fun createShortcut(
        shortcutId: String,
        icon: Icon,
    ): ShortcutInfo =
        ShortcutInfo
            .Builder(applicationContext, shortcutId)
            .setShortLabel(shortcutId)
            .setIcon(icon)
            .setIntent(
                Intent(this, ShortcutYesNoActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                },
            ).build()
}
