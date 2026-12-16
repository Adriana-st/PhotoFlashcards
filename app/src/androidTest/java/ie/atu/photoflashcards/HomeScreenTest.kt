package ie.atu.photoflashcards

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.DeckWithStats
import ie.atu.photoflashcards.ui.components.DeckDialog
import ie.atu.photoflashcards.ui.components.DeckDialogState
import ie.atu.photoflashcards.ui.screens.HomeContent
import ie.atu.photoflashcards.ui.screens.HomeUiState
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// UI tests for the Home screen. They use HomeContent with test data, so no database is needed.
@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val kitchen = DeckWithStats(Deck(1, "Kitchen", "Spanish"), cardCount = 24, dueCount = 2, learnedCount = 6)
    private val animals = DeckWithStats(Deck(2, "Animals", "Spanish"), cardCount = 12, dueCount = 5, learnedCount = 0)

    @Test
    fun noDecks_showsEmptyState() {
        composeRule.setContent {
            PhotoFlashcardsTheme {
                HomeContent(HomeUiState(), onDeckClick = {}, onStudyClick = {}, onSettingsClick = {}, onNewDeckClick = {})
            }
        }
        composeRule.onNodeWithText("No decks yet").assertIsDisplayed()
    }

    @Test
    fun deckRow_showsNameLanguageAndCounts() {
        composeRule.setContent {
            PhotoFlashcardsTheme {
                HomeContent(HomeUiState(listOf(kitchen)), onDeckClick = {}, onStudyClick = {}, onSettingsClick = {}, onNewDeckClick = {})
            }
        }
        composeRule.onNodeWithText("Kitchen · Spanish").assertIsDisplayed()
        composeRule.onNodeWithText("24 cards · 2 due").assertIsDisplayed()
    }

    @Test
    fun studyNow_opensDeckWithMostDueCards() {
        var studiedDeckId: Long? = null
        composeRule.setContent {
            PhotoFlashcardsTheme {
                HomeContent(
                    HomeUiState(listOf(kitchen, animals)),
                    onDeckClick = {},
                    onStudyClick = { deckId -> studiedDeckId = deckId },
                    onSettingsClick = {},
                    onNewDeckClick = {},
                )
            }
        }
        composeRule.onNodeWithText("7 cards due").assertIsDisplayed()

        composeRule.onNodeWithText("Study now").performClick()

        assertEquals(2L, studiedDeckId) // Animals has 5 due, Kitchen has 2
    }

    @Test
    fun newDeckDialog_createIsDisabledUntilBothFieldsHaveText() {
        composeRule.setContent {
            PhotoFlashcardsTheme {
                // Holds the typed text here, the way HomeViewModel does in the app
                var dialog by remember { mutableStateOf(DeckDialogState(isOpen = true)) }
                DeckDialog(
                    title = "New deck",
                    confirmText = "Create",
                    name = dialog.name,
                    language = dialog.language,
                    isValid = dialog.isValid,
                    onNameChange = { dialog = dialog.copy(name = it) },
                    onLanguageChange = { dialog = dialog.copy(language = it) },
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithText("Create").assertIsNotEnabled()

        composeRule.onNodeWithText("Deck name").performTextInput("Kitchen")
        composeRule.onNodeWithText("Create").assertIsNotEnabled()

        composeRule.onNodeWithText("Language").performTextInput("Spanish")
        composeRule.onNodeWithText("Create").assertIsEnabled()
    }
}
