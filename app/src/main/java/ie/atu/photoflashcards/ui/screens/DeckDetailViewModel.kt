package ie.atu.photoflashcards.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.DeckWithStats
import ie.atu.photoflashcards.data.FlashcardsRepository
import ie.atu.photoflashcards.data.PhotoStorage
import ie.atu.photoflashcards.ui.components.DeckDialogState
import ie.atu.photoflashcards.ui.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

// What the Deck detail screen shows
data class DeckDetailUiState(
    // null while loading, or if the deck doesn't exist (e.g. it was just deleted)
    val deck: Deck? = null,
    val cards: List<Card> = listOf(),
    val today: Long = 0,
    // true until the first data arrives from the database
    val isLoading: Boolean = true,
) {
    // Cards due today or earlier
    val dueCount: Int
        get() = cards.count { it.nextReviewDate <= today }

    // Share of learned cards as a whole percentage, e.g. 62
    val learnedPercent: Int
        get() = if (cards.isEmpty()) 0 else cards.count { it.box >= DeckWithStats.LEARNED_BOX } * 100 / cards.size
}

/**
 * ViewModel for the Deck detail screen: one deck, its cards and their stats.
 * Also edits and deletes the deck. The deck id comes from the route "deck/{deckId}".
 */
class DeckDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: FlashcardsRepository,
    private val photoStorage: PhotoStorage,
) : ViewModel() {

    // Navigation puts the route's arguments into SavedStateHandle, so the screen doesn't have to pass the id.
    // checkNotNull: stops with a clear error if the id is missing, which would be a navigation bug.
    private val deckId: Long = checkNotNull(savedStateHandle[Screen.ARG_DECK_ID])

    private val today = LocalDate.now().toEpochDay()

    // combine: listens to the deck and to its cards, and builds a new state when either changes
    val uiState: StateFlow<DeckDetailUiState> =
        combine(repository.getDeck(deckId), repository.getCardsForDeck(deckId)) { deck, cards ->
            DeckDetailUiState(deck = deck, cards = cards, today = today, isLoading = false)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
            initialValue = DeckDetailUiState(),
        )

    // The Edit deck dialog (same dialog as New deck on Home)
    private val _dialogState = MutableStateFlow(DeckDialogState())
    val dialogState: StateFlow<DeckDialogState> = _dialogState.asStateFlow()

    // Whether the "Delete this deck?" confirmation is open. Kept here so it survives rotation.
    private val _showDeleteDialog = MutableStateFlow(false)
    val showDeleteDialog: StateFlow<Boolean> = _showDeleteDialog.asStateFlow()

    // true once the deck has been deleted: the screen then goes back to Home
    private val _deckDeleted = MutableStateFlow(false)
    val deckDeleted: StateFlow<Boolean> = _deckDeleted.asStateFlow()

    // Edit deck

    // Opens the dialog with the deck's current name and language filled in
    fun openEditDeckDialog() {
        val deck = uiState.value.deck ?: return
        _dialogState.value = DeckDialogState(isOpen = true, name = deck.name, language = deck.language)
    }

    fun onNameChange(name: String) {
        _dialogState.update { it.copy(name = name) }
    }

    fun onLanguageChange(language: String) {
        _dialogState.update { it.copy(language = language) }
    }

    fun closeDialog() {
        _dialogState.value = DeckDialogState()
    }

    // Saves the new name and language, then closes the dialog
    fun saveDeck() {
        val dialog = _dialogState.value
        val deck = uiState.value.deck
        if (!dialog.isValid || deck == null) return

        // copy() keeps the same id, so Room updates the existing row
        val updatedDeck = deck.copy(name = dialog.name.trim(), language = dialog.language.trim())
        viewModelScope.launch {
            repository.updateDeck(updatedDeck)
        }
        closeDialog()
    }

    // Delete deck

    fun askToDeleteDeck() {
        _showDeleteDialog.value = true
    }

    fun cancelDelete() {
        _showDeleteDialog.value = false
    }

    // Deletes the deck, then deckDeleted tells the screen to go back to Home.
    // The deck's cards are deleted too (CASCADE rule in Card).
    fun deleteDeck() {
        _showDeleteDialog.value = false
        val deck = uiState.value.deck ?: return
        // The cards' photo files, which Room's CASCADE rule doesn't know about
        val photoPaths = uiState.value.cards.mapNotNull { it.photoPath }
        viewModelScope.launch {
            repository.deleteDeck(deck)
            photoPaths.forEach { photoStorage.delete(it) }
            _deckDeleted.value = true
        }
    }

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
