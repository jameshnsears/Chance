package com.github.jameshnsears.chance.ui.shortcut

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import com.github.jameshnsears.chance.R
import java.security.SecureRandom

class ShortcutYesNoActivity : ComponentActivity() {
    private val secureRandom = SecureRandom()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val thumbDown = secureRandom.nextInt(2) == 1

        setContent {
            YesNoDialog(
                isThumbDown = thumbDown,
                onDismiss = { ActivityCompat.finishAffinity(this) },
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
}
