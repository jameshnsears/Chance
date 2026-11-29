package com.github.jameshnsears.chance

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.svg.SvgDecoder
import com.github.jameshnsears.chance.logging.DebugLogTree
import com.github.jameshnsears.chance.logging.ReleaseLogTree
import timber.log.Timber

class ChanceApplication :
    Application(),
    SingletonImageLoader.Factory {
    val container = ChanceApplicationContainer()

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(DebugLogTree())
        } else {
            Timber.plant(ReleaseLogTree())
        }

        Timber.i(
            "Application started (version=%s, variant=%s, commit=%s)",
            BuildConfig.VERSION_NAME,
            BuildConfig.VARIANT,
            BuildConfig.GIT_HASH,
        )
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader
            .Builder(context)
            .components {
                add(SvgDecoder.Factory())
            }.build()
}
