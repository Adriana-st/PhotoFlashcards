package ie.atu.photoflashcards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import ie.atu.photoflashcards.ui.screens.CameraPermissionContent
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// UI tests for the camera permission screen (the live camera needs a real device and isn't tested here).
// performScrollTo(): scrolls the screen to the text first, so the tests also pass in landscape.
@RunWith(AndroidJUnit4::class)
class CameraScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun beforeAsking_explainsWhy_andAllowAsksForPermission() {
        var allowClicked = false
        composeRule.setContent {
            PhotoFlashcardsTheme {
                CameraPermissionContent(permissionDenied = false, onAllowClick = { allowClicked = true }, onBack = {})
            }
        }

        composeRule.onNodeWithText("Photos stay on your phone", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Allow camera").performScrollTo().performClick()

        assertTrue(allowClicked)
    }

    @Test
    fun afterRefusing_explainsHowToTurnItOn() {
        composeRule.setContent {
            PhotoFlashcardsTheme {
                CameraPermissionContent(permissionDenied = true, onAllowClick = {}, onBack = {})
            }
        }

        composeRule.onNodeWithText("Camera access is off", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Not now").performScrollTo().assertIsDisplayed()
    }
}
