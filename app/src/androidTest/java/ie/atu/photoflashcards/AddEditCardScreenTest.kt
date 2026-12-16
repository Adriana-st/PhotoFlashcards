package ie.atu.photoflashcards

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.ui.screens.AddEditCardContent
import ie.atu.photoflashcards.ui.screens.AddEditCardUiState
import ie.atu.photoflashcards.ui.screens.CardFormState
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// UI tests for the card form. They use AddEditCardContent with test data, so no database is needed.
@RunWith(AndroidJUnit4::class)
class AddEditCardScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val kitchen = Deck(1, "Kitchen", "Spanish")

    // Shows the form and keeps the typed text in a test state, the way the ViewModel does in the app
    private fun showForm(startState: AddEditCardUiState) {
        composeRule.setContent {
            PhotoFlashcardsTheme {
                var state by remember { mutableStateOf(startState) }
                AddEditCardContent(
                    uiState = state,
                    onWordChange = { state = state.copy(form = state.form.copy(word = it, wordEdited = true)) },
                    onMeaningChange = { state = state.copy(form = state.form.copy(meaning = it, meaningEdited = true)) },
                    onPronunciationChange = {},
                    onSaveClick = {},
                    onCloseClick = {},
                    onDeleteClick = {},
                    onTakePhotoClick = {},
                    onRemovePhotoClick = {},
                )
            }
        }
    }

    @Test
    fun newCard_saveIsDisabledUntilWordAndMeaningAreFilledIn() {
        showForm(AddEditCardUiState(isNewCard = true, deck = kitchen, isLoading = false))

        composeRule.onNodeWithText("New card").assertIsDisplayed()
        composeRule.onNodeWithText("Save").assertIsNotEnabled()

        composeRule.onNodeWithText("Spanish word *").performTextInput("la mesa")  // label uses the deck's language
        composeRule.onNodeWithText("Save").assertIsNotEnabled()

        composeRule.onNodeWithText("Meaning *").performTextInput("table")
        composeRule.onNodeWithText("Save").assertIsEnabled()
    }

    @Test
    fun clearingTheWord_showsAnError() {
        showForm(AddEditCardUiState(isNewCard = true, deck = kitchen, isLoading = false))

        composeRule.onNodeWithText("Spanish word *").performTextInput("la")
        composeRule.onNodeWithText("Spanish word *").performTextClearance()

        composeRule.onNodeWithText("Enter the word to save this card").assertIsDisplayed()
    }

    @Test
    fun editCard_showsDeleteButtonAndCardInfo() {
        val card = Card(id = 5, deckId = 1, word = "la tetera", meaning = "kettle", box = 3)
        showForm(
            AddEditCardUiState(
                isNewCard = false,
                deck = kitchen,
                existingCard = card,
                form = CardFormState(word = card.word, meaning = card.meaning),
                isLoading = false,
            )
        )

        composeRule.onNodeWithText("Edit card").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Delete card").assertIsDisplayed()
        composeRule.onNodeWithText("Box 3").assertIsDisplayed()
        composeRule.onNodeWithText("Save").assertIsEnabled()
    }
}
