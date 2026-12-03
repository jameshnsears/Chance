package com.github.jameshnsears.chance.ui.screens.play

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.jameshnsears.chance.data.repository.ChanceRepository

@Composable
fun rememberPlayViewModel(
    components: ChanceRepository,
    viewModelStoreOwner: ViewModelStoreOwner? = null,
): PlayViewModel {
    val context = LocalContext.current
    val factory =
        remember(components) {
            PlayViewModel.Factory(
                components.playRepository,
                components.setRepository,
                components.collectionRepository,
                components.settingsRepository,
                lockedPlayRepository = components.lockedPlayRepository,
            )
        }

    val owner =
        viewModelStoreOwner
            ?: context.findActivity()
            ?: (LocalViewModelStoreOwner.current as? ComponentActivity)
    return viewModel(
        viewModelStoreOwner = checkNotNull(owner) { "Activity ViewModelStoreOwner required" },
        key = "PlayViewModel-${System.identityHashCode(components)}",
        factory = factory,
    )
}

tailrec fun Context.findActivity(): ComponentActivity? =
    when (this) {
        is ComponentActivity -> this
        is ContextWrapper -> baseContext?.findActivity()
        else -> null
    }
