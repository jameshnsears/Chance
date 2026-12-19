package com.github.jameshnsears.chance.ui.shortcut

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.github.jameshnsears.chance.R
import java.security.SecureRandom

class ShortcutYesNoActivity : ComponentActivity() {
    private val secureRandom = SecureRandom()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    dismissAndRemoveTask()
                }
            },
        )

        enableEdgeToEdge()

        val thumbDown = secureRandom.nextInt(2) == 1

        setContent {
            YesNoDialog(
                isThumbDown = thumbDown,
                onDismiss = ::dismissAndRemoveTask,
                contentDescription =
                    if (thumbDown) {
                        this.getString(R.string.app_shortcut_no)
                    } else {
                        this.getString(
                            R.string.app_shortcut_yes,
                        )
                    },
            )
        }
    }

    private fun dismissAndRemoveTask() {
        if (isFinishing) return
        finishAndRemoveTask()
    }
}
