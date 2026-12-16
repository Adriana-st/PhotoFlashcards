package ie.atu.photoflashcards.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.CardResult
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.FlashcardsRepository
import ie.atu.photoflashcards.data.Leitner
import ie.atu.photoflashcards.data.StudySessionStore
import ie.atu.photoflashcards.ui.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

// What the Study screen shows
data class StudyUiState(
    val deck: Deck? = null,
    // The cards due in this session, in the order they are studied
    val cards: List<Card> = listOf(),
    // Position of the card on screen in the list (0 = first)
    val currentIndex: Int = 0,
    val isAnswerShown: Boolean = false,
    val isLoading: Boolean = true,
    // true once the last card has been answered and saved: the screen then opens Results
    val isFinished: Boolean = false,
) {
    // The card on screen; null when there are none left
    val currentCard: Card?
        get() = cards.getOrNull(currentIndex)

    // How far through the session we are, from 0.0 to 1.0, for the progress bar
    val progress: Float
        get() = if (cards.isEmpty()) 0f else currentIndex.toFloat() / cards.size
}

/**
 * ViewModel for a study session. Loads the deck's due cards once, then shows them one at a time.
 * Each answer moves the card to its new Leitner box and saves it straight away,
 * so progress is kept even if the user leaves the session early.
 */
class StudyViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: FlashcardsRepository,
    private val sessionStore: StudySessionStore,
) : ViewModel() {

    private val deckId: Long = checkNotNull(savedStateHandle[Screen.ARG_DECK_ID])
    private val today = LocalDate.now().toEpochDay()

    private val _uiState = MutableStateFlow(StudyUiState())
    val uiState: StateFlow<StudyUiState> = _uiState.asStateFlow()

    // The answers so far, for the Results screen
    private val results = mutableListOf<CardResult>()

    // Loads the deck and a snapshot of its due cards. A snapshot (not a Flow) so the list doesn't
    // change under the user while answered cards get new review dates.
    init {
        viewModelScope.launch {
            val deck = repository.getDeck(deckId).first()
            val dueCards = repository.getDueCards(deckId, today)
            _uiState.update { it.copy(deck = deck, cards = dueCards, isLoading = false) }
        }
    }

    fun revealAnswer() {
        _uiState.update { it.copy(isAnswerShown = true) }
    }

    // Mixes up the cards that haven't been answered yet. Answered cards stay where they are.
    fun shuffle() {
        _uiState.update { state ->
            val answered = state.cards.take(state.currentIndex)
            val notAnswered = state.cards.drop(state.currentIndex).shuffled()
            state.copy(cards = answered + notAnswered, isAnswerShown = false)
        }
    }

    // Records the answer for the card on screen, saves its new box and moves on to the next card
    fun answer(knewIt: Boolean) {
        val state = _uiState.value
        val card = state.currentCard ?: return
        if (!state.isAnswerShown) return // the answer buttons only work after the answer is revealed

        val updatedCard = Leitner.review(card, knewIt, today)
        results += CardResult(card.word, knewIt, card.box, updatedCard.box, updatedCard.nextReviewDate)
        val isLastCard = state.currentIndex == state.cards.lastIndex

        // Next card straight away, so the screen feels quick
        _uiState.update { it.copy(currentIndex = it.currentIndex + 1, isAnswerShown = false) }

        viewModelScope.launch {
            repository.updateCard(updatedCard)
            // Only after the last card is saved: hand the results over and finish.
            // (Finishing earlier could close the screen and cancel the last save.)
            if (isLastCard) {
                sessionStore.save(results.toList())
                _uiState.update { it.copy(isFinished = true) }
            }
        }
    }
}
