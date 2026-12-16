package ie.atu.photoflashcards

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.CardResult
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.ui.screens.ResultsContent
import ie.atu.photoflashcards.ui.screens.ResultsUiState
import ie.atu.photoflashcards.ui.screens.StudyContent
import ie.atu.photoflashcards.ui.screens.StudyUiState
import ie.atu.photoflashcards.ui.theme.PhotoFlashcardsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// UI tests for the Study and Results screens, using test data (no database)
@RunWith(AndroidJUnit4::class)
class StudyScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val kitchen = Deck(1, "Kitchen", "Spanish")
    private val card = Card(id = 1, deckId = 1, word = "la tetera", meaning = "kettle", pronunciation = "lah teh-TEH-rah")

    private fun showStudy(state: StudyUiState, onAnswer: (Boolean) -> Unit = {}) {
        composeRule.setContent {
            PhotoFlashcardsTheme {
                StudyContent(state, onClose = {}, onRevealClick = {}, onShuffleClick = {}, onAnswer = onAnswer)
            }
        }
    }

    @Test
    fun question_showsPromptAndCounter_andHidesTheWord() {
        showStudy(StudyUiState(deck = kitchen, cards = listOf(card), isLoading = false))

        composeRule.onNodeWithText("What is this in Spanish?").assertIsDisplayed()
        composeRule.onNodeWithText("1 / 1").assertIsDisplayed()
        composeRule.onNodeWithText("Shuffle").assertIsNotEnabled() // only one card left
        composeRule.onNodeWithText("la tetera").assertDoesNotExist()
    }

    @Test
    fun answer_showsWordAndPronunciation_andKnewItReportsTrue() {
        var answer: Boolean? = null
        showStudy(StudyUiState(deck = kitchen, cards = listOf(card), isAnswerShown = true, isLoading = false)) { answer = it }

        composeRule.onNodeWithText("la tetera").assertIsDisplayed()
        composeRule.onNodeWithText("lah teh-TEH-rah · kettle").assertIsDisplayed()
        composeRule.onNodeWithText("Knew it").performClick()

        assertEquals(true, answer)
    }

    @Test
    fun sensorHint_showsTheShortcutsThatAreOn() {
        val second = card.copy(id = 2, word = "la taza", meaning = "cup")
        showStudy(
            StudyUiState(
                deck = kitchen, cards = listOf(card, second), isLoading = false,
                waveToReveal = true, shakeToShuffle = true,
            ),
        )
        composeRule.onNodeWithText("Wave over the phone to reveal · Shake to shuffle").assertIsDisplayed()
    }

    @Test
    fun sensorHint_isHidden_whenSensorsAreOff() {
        showStudy(StudyUiState(deck = kitchen, cards = listOf(card), isLoading = false))
        composeRule.onNodeWithText("Wave over the phone to reveal").assertDoesNotExist()
    }

    @Test
    fun afterAShuffle_showsCardsShuffledMessage() {
        val second = card.copy(id = 2, word = "la taza", meaning = "cup")
        showStudy(StudyUiState(deck = kitchen, cards = listOf(card, second), isLoading = false, shuffleCount = 1))
        composeRule.onNodeWithText("Cards shuffled").assertIsDisplayed()
    }

    @Test
    fun noCardsDue_showsNothingToStudy() {
        showStudy(StudyUiState(deck = kitchen, cards = listOf(), isLoading = false))
        composeRule.onNodeWithText("Nothing to study right now").assertIsDisplayed()
    }

    @Test
    fun results_showScoreAndWhereEachCardWent() {
        val results = listOf(
            CardResult("la tetera", knewIt = true, oldBox = 2, newBox = 3, nextReviewDate = 104),
            CardResult("la cuchara", knewIt = false, oldBox = 2, newBox = 1, nextReviewDate = 101),
        )
        composeRule.setContent {
            PhotoFlashcardsTheme {
                ResultsContent(ResultsUiState(results, today = 100), onClose = {}, onBackToDecks = {})
            }
        }

        composeRule.onNodeWithText("1/2").assertIsDisplayed()
        composeRule.onNodeWithText("Box 2 → 3 · in 4 days").assertIsDisplayed()
        composeRule.onNodeWithText("Back to Box 1 · tomorrow").assertIsDisplayed()
    }
}
