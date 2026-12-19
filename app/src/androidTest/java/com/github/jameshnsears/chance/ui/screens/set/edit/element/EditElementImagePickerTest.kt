package com.github.jameshnsears.chance.ui.screens.set.edit.element

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditDialogContent
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class EditElementImagePickerTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @After
    fun deleteTemporarySvgFixtures() {
        listOf(
            "valid-svg",
            "malformed-svg",
            "oversized-svg",
        ).forEach { fixtureId ->
            val fixtureFile = File(composeTestRule.activity.cacheDir, "$fixtureId.svg")
            assertTrue(
                "Could not delete temporary SVG fixture $fixtureId",
                !fixtureFile.exists() || fixtureFile.delete(),
            )
        }
    }

    @Test
    fun cancelingPickerReturnsToEditorWithoutImageOrErrorAndNoLegacyStoragePermissions() {
        showEditor()
        assertNoLegacyStoragePermissions()

        openImagePicker()
        awaitPicker()
        assertNoRuntimePermissionPrompt()

        device.pressBack()
        awaitApp()

        assertNoImage()
        assertNoErrorDialog()
        assertNoRuntimePermissionPrompt()
        assertNoLegacyStoragePermissions()
    }

    @Test
    fun selectingValidSvgPreviewsItAndSaveReceivesImageAndAssignment() {
        val savedEdits = mutableListOf<SavedEdit>()
        showEditor(onSave = savedEdits::add)

        selectFixture(VALID_SVG_NAME)

        composeTestRule.waitUntil(PICKER_TIMEOUT_MS) {
            composeTestRule
                .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.element_edit_image_preview))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.element_edit_image_preview))
            .performScrollTo()
            .assertIsDisplayed()
        clearImageButton().performScrollTo().assertIsEnabled()
        assertNoErrorDialog()

        composeTestRule.onNodeWithTag(SAVE_BUTTON_TAG).assertIsEnabled().performClick()

        val savedEdit = savedEdits.single()
        val savedImage = savedEdit.images.single()
        assertEquals(SvgPickerDocumentsProvider.VALID_SVG, savedImage.svg)
        assertEquals(savedImage.uuid, savedEdit.elements.first().imageUuid)
        assertEquals(null, savedEdit.elements.last().imageUuid)
    }

    @Test
    fun malformedAndOverLimitSvgShowDismissibleInvalidImageDialogWithoutAssignment() {
        showEditor()

        listOf(MALFORMED_SVG_NAME, OVERSIZED_SVG_NAME).forEach { fixtureName ->
            selectFixture(fixtureName)
            awaitInvalidImageDialog()
            composeTestRule
                .onNodeWithText(composeTestRule.activity.getString(R.string.sets_screen_ok))
                .performClick()
            composeTestRule.waitUntil(PICKER_TIMEOUT_MS) {
                composeTestRule
                    .onAllNodesWithText(composeTestRule.activity.getString(R.string.sets_screen_error))
                    .fetchSemanticsNodes()
                    .isEmpty()
            }
            assertNoImage()
            assertNoRuntimePermissionPrompt()
        }
    }

    @Test
    fun applyToAllAssignsSelectedImageToEveryElementAndClearRemovesEveryAssignment() {
        val savedEdits = mutableListOf<SavedEdit>()
        showEditor(onSave = savedEdits::add)

        composeTestRule
            .onAllNodesWithText(composeTestRule.activity.getString(R.string.element_edit_image_use_for_all_elements))[0]
            .assertIsOff()
            .performClick()
            .assertIsOn()

        selectFixture(VALID_SVG_NAME)
        clearImageButton().performScrollTo().assertIsEnabled()

        navigateToSecondElement()
        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.element_edit_image_preview))
            .performScrollTo()
            .assertIsDisplayed()
        clearImageButton().performScrollTo().assertIsEnabled()

        navigateToFirstElement()
        composeTestRule.onNodeWithTag(SAVE_BUTTON_TAG).assertIsEnabled().performClick()
        val savedEdit = savedEdits.single()
        val savedImageUuid = savedEdit.images.single().uuid
        assertTrue(savedEdit.elements.all { it.imageUuid == savedImageUuid })

        clearImageButton().performScrollTo().performClick()
        assertNoImage()

        navigateToSecondElement()
        assertNoImage()
        assertEquals(2, savedEdit.elements.size)
        composeTestRule.onNodeWithTag(SAVE_BUTTON_TAG).assertIsNotEnabled()
    }

    private fun showEditor(onSave: (SavedEdit) -> Unit = {}) {
        composeTestRule.setContent {
            ChanceTheme {
                SetEditDialogContent(
                    set = SET,
                    elements = ELEMENTS,
                    images = emptyList(),
                    onDismiss = {},
                    onSave = { set, elements, images -> onSave(SavedEdit(set, elements, images)) },
                    onRestoreSet = {},
                    isSaving = false,
                    initialTabIndex = 1,
                )
            }
        }
    }

    private fun openImagePicker() {
        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.element_edit_image_label))
            .performScrollTo()
            .performClick()
    }

    private fun clearImageButton() = composeTestRule.onNodeWithText(composeTestRule.activity.getString(R.string.element_edit_image_clear))

    private fun selectFixture(name: String) {
        openImagePicker()
        awaitPicker()
        assertNoRuntimePermissionPrompt()
        openFixtureRoot()

        val fixture = device.wait(Until.findObject(By.text(name)), PICKER_TIMEOUT_MS)
        assertNotNull("SVG fixture $name was not listed in the document picker", fixture)
        fixture!!.click()
        awaitApp()
        assertNoRuntimePermissionPrompt()
    }

    private fun openFixtureRoot() {
        if (clickWhenReady(SvgPickerDocumentsProvider.ROOT_TITLE)) return

        val showRoots =
            device.wait(
                Until.findObject(By.desc(Pattern.compile(ROOTS_BUTTON_PATTERN))),
                PICKER_TIMEOUT_MS,
            )
        assertNotNull("Document picker roots button was not found", showRoots)
        showRoots!!.click()
        assertTrue(
            "SVG test fixture root was not listed in the document picker",
            clickWhenReady(SvgPickerDocumentsProvider.ROOT_TITLE),
        )
    }

    private fun clickWhenReady(text: String): Boolean {
        repeat(3) {
            val node = device.wait(Until.findObject(By.text(text)), ROOT_WAIT_MS) ?: return false
            try {
                node.click()
                return true
            } catch (_: StaleObjectException) {
                // The picker refreshed while loading; look it up again.
            }
        }
        return false
    }

    private fun awaitPicker() {
        val pickerPackages = listOf("com.android.documentsui", "com.google.android.documentsui", "com.android.fileexplorer")
        val pickerVisible =
            pickerPackages.any { packageName ->
                device.wait(Until.hasObject(By.pkg(packageName)), PICKER_TIMEOUT_MS)
            }
        assertTrue("System document picker did not appear", pickerVisible)
    }

    private fun awaitApp() {
        assertTrue(
            "Chance did not return after the document picker closed",
            device.wait(Until.hasObject(By.pkg(APP_PACKAGE)), PICKER_TIMEOUT_MS),
        )
        assertEquals(APP_PACKAGE, device.currentPackageName)
        composeTestRule.waitForIdle()
    }

    private fun awaitInvalidImageDialog() {
        composeTestRule.waitUntil(PICKER_TIMEOUT_MS) {
            composeTestRule
                .onAllNodesWithText(composeTestRule.activity.getString(R.string.sets_screen_error))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.sets_screen_error))
            .assertIsDisplayed()
    }

    private fun assertNoImage() {
        composeTestRule
            .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.element_edit_image_preview))
            .assertCountEquals(0)
        clearImageButton().performScrollTo().assertIsNotEnabled()
    }

    private fun assertNoErrorDialog() {
        composeTestRule
            .onAllNodesWithText(composeTestRule.activity.getString(R.string.sets_screen_error))
            .assertCountEquals(0)
    }

    private fun assertNoRuntimePermissionPrompt() {
        assertFalse(device.hasObject(By.pkg("com.android.permissioncontroller")))
        assertFalse(device.hasObject(By.pkg("com.google.android.permissioncontroller")))
    }

    private fun assertNoLegacyStoragePermissions() {
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext

        @Suppress("DEPRECATION")
        val requestedPermissions =
            targetContext.packageManager
                .getPackageInfo(targetContext.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()

        assertFalse(Manifest.permission.READ_EXTERNAL_STORAGE in requestedPermissions)
        assertFalse(Manifest.permission.WRITE_EXTERNAL_STORAGE in requestedPermissions)
    }

    private fun navigateToSecondElement() {
        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.element_edit_next))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("2 / 2").assertIsDisplayed()
    }

    private fun navigateToFirstElement() {
        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.element_edit_previous))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("1 / 2").assertIsDisplayed()
    }

    private data class SavedEdit(
        val set: ChanceSet,
        val elements: List<Element>,
        val images: List<Image>,
    )

    private companion object {
        const val APP_PACKAGE = "com.github.jameshnsears.chance"
        const val SAVE_BUTTON_TAG = "set_edit_save_button"
        const val PICKER_TIMEOUT_MS = 10_000L
        const val ROOT_WAIT_MS = 3_000L
        const val VALID_SVG_NAME = "valid-image.svg"
        const val MALFORMED_SVG_NAME = "malformed-image.svg"
        const val OVERSIZED_SVG_NAME = "over-limit-image.svg"
        const val ROOTS_BUTTON_PATTERN = "(?i).*(show roots|navigation drawer|browse).*"
        const val SET_UUID = "set-image-picker-fixture"
        const val FIRST_ELEMENT_UUID = "first-image-picker-element"
        const val SECOND_ELEMENT_UUID = "second-image-picker-element"

        val SET =
            ChanceSet(
                uuid = SET_UUID,
                title = "SVG image fixture",
                turns = 2,
            )
        val ELEMENTS =
            listOf(
                Element(
                    uuid = FIRST_ELEMENT_UUID,
                    setUuid = SET_UUID,
                    value = 1,
                    valueOverride = 1,
                ),
                Element(
                    uuid = SECOND_ELEMENT_UUID,
                    setUuid = SET_UUID,
                    value = 2,
                    valueOverride = 2,
                ),
            )
    }
}
