package com.github.jameshnsears.chance.ui

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.test.core.app.ApplicationProvider
import com.github.jameshnsears.chance.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LauncherIconResourcesTest {
    @Test
    fun launcherIconBackgroundIsWhite() {
        assertEquals(
            0xFFFFFFFF.toInt(),
            ApplicationProvider.getApplicationContext<Context>().getColor(R.color.ic_launcher_background),
        )
    }

    @Test
    @Config(qualifiers = "night")
    fun launcherIconBackgroundStaysWhiteAtNight() {
        assertEquals(
            0xFFFFFFFF.toInt(),
            ApplicationProvider.getApplicationContext<Context>().getColor(R.color.ic_launcher_background),
        )
    }

    @Test
    fun launcherIconMonochromeLayerIsNotTheFullColourForeground() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val adaptiveIcon = context.getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable

        assertTrue(adaptiveIcon.monochrome != null)
        assertNotSame(adaptiveIcon.foreground, adaptiveIcon.monochrome)
    }

    @Test
    @Config(qualifiers = "night")
    fun shortcutIconColorsStayLightModeAtNight() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(0xFFEEEDF4.toInt(), context.getColor(R.color.ic_shortcut_background))
        assertEquals(0xFF1A1B21.toInt(), context.getColor(R.color.ic_shortcut_foreground))
    }

    @Test
    fun shortcutIconHasMonochromeLayer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val adaptiveIcon = context.getDrawable(R.drawable.ic_shortcut_yes_no) as AdaptiveIconDrawable

        assertTrue(adaptiveIcon.monochrome != null)
    }
}
