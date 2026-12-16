package ie.atu.photoflashcards.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.FlashcardsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// What the Home screen shows: the list of decks
data class HomeUiState(
    val deckList: List<Deck> = listOf(),
)

// The add/edit deck dialog: whether it is open and what the user has typed so far
data class DeckDialogState(
    val isOpen: Boolean = false,
    // null = adding a new deck; otherwise the deck being edited
    val deckBeingEdited: Deck? = null,
    val name: String = "",
    val language: String = "",
) {
    // Save is only allowed when both fields have text
    val isValid: Boolean
        get() = name.isNotBlank() && language.isNotBlank()
}

/**
 * ViewModel for the Home screen. Holds the deck list and the dialog state,
 * and does every deck operation (add, edit, delete) through the repository.
 * It survives screen rotation, so typed text and open dialogs are kept.
 */
class HomeViewModel(private val repository: FlashcardsRepository) : ViewModel() {

    // The deck list from Room. It updates by itself whenever a deck is added, edited or deleted.
    // WhileSubscribed(5_000): keeps listening for 5 seconds after the screen stops watching,
    // so a quick rotation doesn't restart the database query.
    val homeUiState: StateFlow<HomeUiState> =
        repository.getAllDecks()
            .map { decks -> HomeUiState(deckList = decks) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
                initialValue = HomeUiState(),
            )

    // Private MutableStateFlow: only this ViewModel can change it.
    // Public StateFlow: the screen can read it but not change it.
    private val _dialogState = MutableStateFlow(DeckDialogState())
    val dialogState: StateFlow<DeckDialogState> = _dialogState.asStateFlow()

    // The deck waiting for the user to confirm deletion; null = no confirmation dialog open
    private val _deckToDelete = MutableStateFlow<Deck?>(null)
    val deckToDelete: StateFlow<Deck?> = _deckToDelete.asStateFlow()

    // Add/edit dialog

    fun openAddDeckDialog() {
        _dialogState.value = DeckDialogState(isOpen = true)
    }

    // Opens the dialog with the deck's current name and language already filled in
    fun openEditDeckDialog(deck: Deck) {
        _dialogState.value = DeckDialogState(
            isOpen = true,
            deckBeingEdited = deck,
            name = deck.name,
            language = deck.language,
        )
    }

    // update { }: makes a copy of the current state with one field changed
    fun onNameChange(name: String) {
        _dialogState.update { it.copy(name = name) }
    }

    fun onLanguageChange(language: String) {
        _dialogState.update { it.copy(language = language) }
    }

    // Closes the dialog without saving and clears what was typed
    fun closeDialog() {
        _dialogState.value = DeckDialogState()
    }

    // Inserts a new deck or updates the edited one, then closes the dialog
    fun saveDeck() {
        val dialog = _dialogState.value
        if (!dialog.isValid) return

        val name = dialog.name.trim()
        val language = dialog.language.trim()
        val deckBeingEdited = dialog.deckBeingEdited

        // Database work is a suspend function, so it runs in a coroutine.
        // viewModelScope cancels it automatically if the ViewModel is cleared.
        viewModelScope.launch {
            if (deckBeingEdited == null) {
                repository.insertDeck(Deck(name = name, language = language))
            } else {
                // copy() keeps the same id, so Room updates the existing row
                repository.updateDeck(deckBeingEdited.copy(name = name, language = language))
            }
        }
        closeDialog()
    }

    // Delete with confirmation

    fun askToDeleteDeck(deck: Deck) {
        _deckToDelete.value = deck
    }

    fun cancelDelete() {
        _deckToDelete.value = null
    }

    // Deletes the deck the user confirmed. Its cards are deleted too (CASCADE rule in Card).
    fun confirmDelete() {
        val deck = _deckToDelete.value ?: return
        _deckToDelete.value = null
        viewModelScope.launch {
            repository.deleteDeck(deck)
        }
    }

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
