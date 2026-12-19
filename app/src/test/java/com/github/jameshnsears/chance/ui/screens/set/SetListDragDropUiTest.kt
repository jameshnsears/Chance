package com.github.jameshnsears.chance.ui.screens.set

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SetListDragDropUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun draggingShortLastSetToTopPersistsItAtTheTop() {
        val sets =
            (0..19).map { index ->
                ChanceSetWithImages(
                    chanceSet = ChanceSet(uuid = "set-$index", title = "Set $index", displayIndex = index),
                    images = emptyList(),
                )
            }
        var persistedOrder: List<ChanceSet>? = null
        lateinit var listState: LazyListState

        composeTestRule.setContent {
            listState = rememberLazyListState(initialFirstVisibleItemIndex = sets.lastIndex)
            ChanceTheme {
                SetList(
                    sets = sets,
                    onEdit = { _, _, _ -> },
                    onDelete = {},
                    onClone = {},
                    onPersistReorder = { persistedOrder = it },
                    modifier = Modifier.fillMaxSize(),
                    listState = listState,
                )
            }
        }

        composeTestRule.waitForIdle()
        val handles = composeTestRule.onAllNodesWithContentDescription("Reorder set")
        val lastSetCenterY =
            composeTestRule
                .onNodeWithText("Set 19")
                .fetchSemanticsNode()
                .boundsInRoot.center.y
        val handleNodes = handles.fetchSemanticsNodes()
        val handleIndex =
            handleNodes.indices.minBy { index -> abs(handleNodes[index].boundsInRoot.center.y - lastSetCenterY) }
        val lastSetHandle = handles[handleIndex]
        val handleBounds = handleNodes[handleIndex].boundsInRoot
        val targetY =
            composeTestRule
                .onRoot()
                .fetchSemanticsNode()
                .boundsInRoot.top + 24f
        lastSetHandle.performTouchInput {
            val start = center
            val target = Offset(start.x, start.y + targetY - handleBounds.center.y)
            down(start)
            advanceEventTime(1_000)
            for (step in 1..30) {
                moveTo(Offset(start.x, start.y + (target.y - start.y) * step / 30), delayMillis = 50)
            }
            moveTo(target, delayMillis = 5_000)
            up()
        }
        composeTestRule.waitForIdle()

        assertEquals(
            "list firstVisibleItemIndex=${listState.firstVisibleItemIndex}",
            0,
            persistedOrder?.indexOfFirst { it.uuid == "set-19" },
        )
    }
}
