package ie.atu.photoflashcards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import ie.atu.photoflashcards.ui.navigation.AppNavHost
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Clicks through the real screens to check navigation and Back behaviour
@RunWith(AndroidJUnit4::class)
class NavigationTest {

    // Gives each test an empty screen to show composables on
    @get:Rule
    val composeRule = createComposeRule()

    // Runs before every test: show the whole app, starting on Home
    @Before
    fun setUp() {
        composeRule.setContent {
            PhotoFlashcardsTheme {
                AppNavHost()
            }
        }
    }

    @Test
    fun appStartsOnHome() {
        composeRule.onNodeWithText("My decks").assertIsDisplayed()
    }

    @Test
    fun settingsOpens_andBackArrowReturnsHome() {
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Settings will go here").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("My decks").assertIsDisplayed()
    }

    @Test
    fun deckIdIsPassedToDeckDetail() {
        composeRule.onNodeWithText("Open test deck 1").performClick()
        composeRule.onNodeWithText("Deck 1").assertIsDisplayed()
    }

    @Test
    fun backFromResults_goesToDeck_notStudy() {
        composeRule.onNodeWithText("Open test deck 1").performClick()
        composeRule.onNodeWithText("Study").performClick()
        composeRule.onNodeWithText("Finish session").performClick()
        composeRule.onNodeWithText("Session complete").assertIsDisplayed()

        // The phone's Back button: Study was removed from the back stack, so we land on the deck
        pressBack()
        composeRule.onNodeWithText("Deck 1").assertIsDisplayed()
    }
}