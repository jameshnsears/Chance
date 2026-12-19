package com.github.jameshnsears.chance.ui.theme

import androidx.activity.ComponentActivity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ChanceThemeTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun usesExpressiveShapesAndMotion() {
        var shapes: Shapes? = null
        var motionScheme: MotionScheme? = null

        composeTestRule.setContent {
            ChanceTheme {
                shapes = MaterialTheme.shapes
                motionScheme = MaterialTheme.motionScheme
            }
        }

        composeTestRule.waitForIdle()

        assertEquals(RoundedCornerShape(28.dp), shapes!!.extraLarge)
        assertEquals(RoundedCornerShape(48.dp), shapes!!.extraExtraLarge)
        assertNotEquals(
            MotionScheme.standard().fastSpatialSpec<Float>(),
            motionScheme!!.fastSpatialSpec<Float>(),
        )
    }
}
