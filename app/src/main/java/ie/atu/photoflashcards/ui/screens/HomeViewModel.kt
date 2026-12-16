package ie.atu.photoflashcards.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.DeckWithStats
import ie.atu.photoflashcards.data.FlashcardsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

// What the Home screen shows: every deck with its card counts
data class HomeUiState(
    val decks: List<DeckWithStats> = listOf(),
) {
    // Due cards across all decks, for the "Today" card
    val totalDue: Int
        get() = decks.sumOf { it.dueCount }

    // How many decks have at least one card due
    val decksWithDue: Int
        get() = decks.count { it.dueCount > 0 }

    // The deck "Study now" opens: the one with the most due cards; null when nothing is due
    val deckToStudy: Deck?
        get() = decks.filter { it.dueCount > 0 }.maxByOrNull { it.dueCount }?.deck
}

// The New deck dialog: whether it is open and what the user has typed so far
data class DeckDialogState(
    val isOpen: Boolean = false,
    val name: String = "",
    val language: String = "",
) {
    // Create is only allowed when both fields have text
    val isValid: Boolean
        get() = name.isNotBlank() && language.isNotBlank()
}

/**
 * ViewModel for the Home screen. Holds the deck list and the New deck dialog,
 * and creates decks through the repository. (Editing and deleting a deck happen on Deck detail.)
 * It survives screen rotation, so an open dialog and typed text are kept.
 */
class HomeViewModel(private val repository: FlashcardsRepository) : ViewModel() {

    // Today's date as a day number, used to decide which cards are due
    private val today = LocalDate.now().toEpochDay()

    // The decks with their counts from Room. Updates by itself whenever a deck or card changes.
    // WhileSubscribed(5_000): keeps listening for 5 seconds after the screen stops watching,
    // so a quick rotation doesn't restart the database query.
    val homeUiState: StateFlow<HomeUiState> =
        repository.getAllDecksWithStats(today, DeckWithStats.LEARNED_BOX)
            .map { decks -> HomeUiState(decks = decks) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(TIMEOUT_MILLIS),
                initialValue = HomeUiState(),
            )

    // Private MutableStateFlow: only this ViewModel can change it.
    // Public StateFlow: the screen can read it but not change it.
    private val _dialogState = MutableStateFlow(DeckDialogState())
    val dialogState: StateFlow<DeckDialogState> = _dialogState.asStateFlow()

    // Opens the dialog with the language of the newest deck already filled in,
    // because new decks are often in the same language. Empty for the very first deck.
    fun openAddDeckDialog() {
        val lastLanguage = homeUiState.value.decks
            .maxByOrNull { it.deck.id }   // highest id = most recently created
            ?.deck?.language ?: ""
        _dialogState.value = DeckDialogState(isOpen = true, language = lastLanguage)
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

    // Saves the new deck, then closes the dialog
    fun createDeck() {
        val dialog = _dialogState.value
        if (!dialog.isValid) return

        val newDeck = Deck(name = dialog.name.trim(), language = dialog.language.trim())

        // Database work is a suspend function, so it runs in a coroutine.
        // viewModelScope cancels it automatically if the ViewModel is cleared.
        viewModelScope.launch {
            repository.insertDeck(newDeck)
        }
        closeDialog()
    }

    companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
