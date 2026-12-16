package ie.atu.photoflashcards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import ie.atu.photoflashcards.data.ThemeSetting
import ie.atu.photoflashcards.data.UserSettings
import ie.atu.photoflashcards.sensors.SensorAvailability
import ie.atu.photoflashcards.ui.screens.OnboardingContent
import ie.atu.photoflashcards.ui.screens.SettingsContent
import ie.atu.photoflashcards.ui.screens.SettingsUiState
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// UI tests for the Settings and Onboarding screens, using test data.
// performScrollTo(): scrolls the screen to the text first, so the tests also pass in landscape.
@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun showSettings(
        sensors: SensorAvailability,
        notificationsAllowed: Boolean = true,
        // Last, so tests can pass it as a trailing lambda: showSettings(...) { chosen = it }
        onThemeChange: (ThemeSetting) -> Unit = {},
    ) {
        composeRule.setContent {
            PhotoFlashcardsTheme {
                SettingsContent(
                    uiState = SettingsUiState(UserSettings(), sensors),
                    onBack = {},
                    onThemeChange = onThemeChange,
                    onReminderEnabledChange = {},
                    onReminderTimeChange = { _, _ -> },
                    onWaveToRevealChange = {},
                    onShakeToShuffleChange = {},
                    onResetProgressClick = {},
                    onShowIntroductionClick = {},
                    notificationsAllowed = notificationsAllowed,
                )
            }
        }
    }

    @Test
    fun choosingDark_reportsTheDarkTheme() {
        var chosen: ThemeSetting? = null
        showSettings(SensorAvailability(hasProximity = true, hasAccelerometer = true)) { chosen = it }

        composeRule.onNodeWithText("19:00").performScrollTo().assertIsDisplayed() // default reminder time
        composeRule.onNodeWithText("Dark").performScrollTo().performClick()

        assertEquals(ThemeSetting.DARK, chosen)
    }

    @Test
    fun notificationsBlocked_showsAWarning_withAWayToTurnThemOn() {
        showSettings(SensorAvailability(hasProximity = true, hasAccelerometer = true), notificationsAllowed = false)

        composeRule.onNodeWithText("Notifications are off for Photo Flashcards, so the reminder can't be shown.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Turn on notifications").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun notificationsAllowed_showsNoWarning() {
        showSettings(SensorAvailability(hasProximity = true, hasAccelerometer = true))
        composeRule.onNodeWithText("Turn on notifications").assertDoesNotExist()
    }

    @Test
    fun missingSensor_disablesItsSwitch_andSaysWhy() {
        showSettings(SensorAvailability(hasProximity = true, hasAccelerometer = false))

        composeRule.onNodeWithText("Accelerometer · not available on this device").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Shake to shuffle").assertIsNotEnabled()
    }

    @Test
    fun onboarding_getStarted_reportsTheClick() {
        var clicked = false
        composeRule.setContent {
            PhotoFlashcardsTheme { OnboardingContent(onGetStartedClick = { clicked = true }) }
        }

        composeRule.onNodeWithText("Learn words from the world around you").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Get started").performScrollTo().performClick()

        assertTrue(clicked)
    }
}
