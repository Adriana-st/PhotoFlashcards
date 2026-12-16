package ie.atu.photoflashcards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.ui.navigation.AppNavHost
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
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

    // The app's real repository, so the test can add a deck to click on
    private val repository =
        ApplicationProvider.getApplicationContext<FlashcardsApplication>().container.flashcardsRepository

    private lateinit var testDeck: Deck

    // Runs before every test: add a test deck with one card (due today), then show the whole app on Home
    @Before
    fun setUp() {
        testDeck = runBlocking {
            val deck = Deck(name = "Navigation test deck", language = "Spanish")
            val savedDeck = deck.copy(id = repository.insertDeck(deck))
            repository.insertCard(Card(deckId = savedDeck.id, word = "la taza", meaning = "cup"))
            savedDeck
        }
        composeRule.setContent {
            PhotoFlashcardsTheme {
                AppNavHost()
            }
        }
    }

    // Runs after every test: remove the test deck (and its card), so the app's real data is left as it was
    @After
    fun tearDown() {
        runBlocking { repository.deleteDeck(testDeck) }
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
        composeRule.onNodeWithText("Navigation test deck · Spanish").performClick()
        // Deck detail loaded the deck by its id: it shows the deck's one card and its Study button
        composeRule.onNodeWithText("la taza").assertIsDisplayed()
        composeRule.onNodeWithText("Study 1 due card").assertIsDisplayed()
    }

    @Test
    fun backFromResults_goesToDeck_notStudy() {
        composeRule.onNodeWithText("Navigation test deck · Spanish").performClick()
        composeRule.onNodeWithText("Study 1 due card").performClick()
        composeRule.onNodeWithText("Finish session").performClick()
        composeRule.onNodeWithText("Session complete").assertIsDisplayed()

        // The phone's Back button: Study was removed from the back stack, so we land on the deck
        pressBack()
        composeRule.onNodeWithText("Study 1 due card").assertIsDisplayed()
    }
}