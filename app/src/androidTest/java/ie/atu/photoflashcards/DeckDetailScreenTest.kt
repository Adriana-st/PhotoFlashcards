package ie.atu.photoflashcards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.ui.screens.DeckDetailContent
import ie.atu.photoflashcards.ui.screens.DeckDetailUiState
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// UI tests for Deck detail. They use DeckDetailContent with test data, so no database is needed.
@RunWith(AndroidJUnit4::class)
class DeckDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val today = 100L
    private val kitchen = Deck(1, "Kitchen", "Spanish")
    private val cards = listOf(
        Card(id = 7, deckId = 1, word = "la taza", meaning = "cup", box = 2, nextReviewDate = today),        // due
        Card(id = 8, deckId = 1, word = "la mesa", meaning = "table", box = 5, nextReviewDate = today + 9),  // learned
    )

    // Shows DeckDetailContent with the given cards; the click lambdas can be swapped per test
    private fun showDeck(
        cards: List<Card>,
        onCardClick: (Long) -> Unit = {},
        onDeleteDeckClick: () -> Unit = {},
    ) {
        composeRule.setContent {
            PhotoFlashcardsTheme {
                DeckDetailContent(
                    uiState = DeckDetailUiState(deck = kitchen, cards = cards, today = today, isLoading = false),
                    onBack = {},
                    onStudyClick = {},
                    onAddCardClick = {},
                    onCardClick = onCardClick,
                    onEditDeckClick = {},
                    onDeleteDeckClick = onDeleteDeckClick,
                )
            }
        }
    }

    @Test
    fun noCards_showsEmptyState_andStudyIsDisabled() {
        showDeck(cards = listOf())
        composeRule.onNodeWithText("No cards yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add cards to start studying").assertIsNotEnabled()
    }

    @Test
    fun showsTitleStatsAndStudyButton() {
        showDeck(cards)
        composeRule.onNodeWithText("Kitchen · Spanish").assertIsDisplayed()
        composeRule.onNodeWithText("50%").assertIsDisplayed()          // 1 of 2 cards learned
        composeRule.onNodeWithText("Study 1 due card").assertIsEnabled()
    }

    @Test
    fun cardRow_showsWordMeaningAndBox_andOpensTheCard() {
        var openedCardId: Long? = null
        showDeck(cards, onCardClick = { openedCardId = it })

        composeRule.onNodeWithText("cup").assertIsDisplayed()
        composeRule.onNodeWithText("Box 2").assertIsDisplayed()
        composeRule.onNodeWithText("la taza").performClick()

        assertEquals(7L, openedCardId)
    }

    @Test
    fun menu_deleteDeck_callsDelete() {
        var deleteClicked = false
        showDeck(cards, onDeleteDeckClick = { deleteClicked = true })

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Edit deck").assertIsDisplayed()
        composeRule.onNodeWithText("Delete deck").performClick()

        assertTrue(deleteClicked)
    }
}
