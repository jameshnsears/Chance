package com.github.jameshnsears.chance.ui.shortcut

import android.content.ComponentName
import android.content.pm.ActivityInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ShortcutYesNoActivityTest {
    @Test
    fun backFinishesAndRemovesShortcutTask() {
        val controller = Robolectric.buildActivity(ShortcutYesNoActivity::class.java).setup()
        val activity = controller.get()

        activity.onBackPressedDispatcher.onBackPressed()

        assertTrue(activity.isFinishing)
    }

    @Test
    @Suppress("DEPRECATION")
    fun shortcutIsExcludedFromRecentsInItsOwnTask() {
        val controller = Robolectric.buildActivity(ShortcutYesNoActivity::class.java).setup()
        val activity = controller.get()
        val activityInfo =
            activity.packageManager.getActivityInfo(
                ComponentName(activity, ShortcutYesNoActivity::class.java),
                0,
            )

        assertTrue(activityInfo.flags and ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS != 0)
        assertEquals("${activity.packageName}.shortcut", activityInfo.taskAffinity)
    }
}
