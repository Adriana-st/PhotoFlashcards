package ie.atu.photoflashcards.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.FlashcardsRepository
import ie.atu.photoflashcards.data.PhotoStorage
import ie.atu.photoflashcards.ui.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// What the user has entered in the card form
data class CardFormState(
    val word: String = "",
    val meaning: String = "",
    val pronunciation: String = "",
    // Path of the card's photo file; null = a text card with no photo
    val photoPath: String? = null,
    // true once the user has typed in the field. Errors only show after that,
    // so a new, empty form doesn't start full of red messages.
    val wordEdited: Boolean = false,
    val meaningEdited: Boolean = false,
) {
    // Word and meaning are required; pronunciation and photo are optional
    val isValid: Boolean
        get() = word.isNotBlank() && meaning.isNotBlank()

    val showWordError: Boolean
        get() = wordEdited && word.isBlank()

    val showMeaningError: Boolean
        get() = meaningEdited && meaning.isBlank()
}

// Everything the Add/Edit card screen shows
data class AddEditCardUiState(
    // true = adding a new card; false = editing an existing one
    val isNewCard: Boolean = true,
    // The deck the card belongs to, for the language in the labels
    val deck: Deck? = null,
    // Edit mode: the card as it was loaded. Keeps its box and review date when saving.
    val existingCard: Card? = null,
    val form: CardFormState = CardFormState(),
    // true until the deck (and the card, when editing) have been loaded
    val isLoading: Boolean = true,
    // true once the card has been saved or deleted: the screen then goes back to the deck
    val isFinished: Boolean = false,
)

/**
 * ViewModel for the Add/Edit card screen. One screen does both jobs:
 * cardId = NEW_CARD (-1) means add, any other id means edit.
 * The ids come from the route "deck/{deckId}/card/{cardId}".
 * A photo taken on the Camera screen is passed in by the screen with onPhotoTaken().
 */
class AddEditCardViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: FlashcardsRepository,
    private val photoStorage: PhotoStorage,
) : ViewModel() {

    private val deckId: Long = checkNotNull(savedStateHandle[Screen.ARG_DECK_ID])
    private val cardId: Long = checkNotNull(savedStateHandle[Screen.ARG_CARD_ID])

    private val _uiState = MutableStateFlow(AddEditCardUiState(isNewCard = cardId == Screen.NEW_CARD))
    val uiState: StateFlow<AddEditCardUiState> = _uiState.asStateFlow()

    // Whether the "Delete this card?" confirmation is open
    private val _showDeleteDialog = MutableStateFlow(false)
    val showDeleteDialog: StateFlow<Boolean> = _showDeleteDialog.asStateFlow()

    // Runs once when the ViewModel is created (not again on rotation, because the ViewModel survives it).
    init {
        // Load the deck, and the card when editing. first(): reads the current value once,
        // because a form shouldn't change while the user is typing in it.
        viewModelScope.launch {
            val deck = repository.getDeck(deckId).first()
            val card = if (cardId == Screen.NEW_CARD) null else repository.getCard(cardId).first()
            _uiState.update { state ->
                state.copy(
                    deck = deck,
                    existingCard = card,
                    // Edit mode: fill the form with the card's current values
                    form = if (card == null) state.form else CardFormState(
                        word = card.word,
                        meaning = card.meaning,
                        pronunciation = card.pronunciation ?: "",
                        // Keep a photo that arrived from the camera already, otherwise the card's own photo
                        photoPath = state.form.photoPath ?: card.photoPath,
                    ),
                    isLoading = false,
                )
            }
        }
    }

    // Each change makes a copy of the form with one field replaced
    fun onWordChange(word: String) {
        _uiState.update { it.copy(form = it.form.copy(word = word, wordEdited = true)) }
    }

    fun onMeaningChange(meaning: String) {
        _uiState.update { it.copy(form = it.form.copy(meaning = meaning, meaningEdited = true)) }
    }

    fun onPronunciationChange(pronunciation: String) {
        _uiState.update { it.copy(form = it.form.copy(pronunciation = pronunciation)) }
    }

    // A new photo replaces the one in the form. A photo taken earlier on this form that was
    // never saved can be deleted straight away; the card's saved photo is only deleted on Save.
    fun onPhotoTaken(path: String) {
        deleteUnsavedPhoto()
        _uiState.update { it.copy(form = it.form.copy(photoPath = path)) }
    }

    // Turns the card into a text card (no photo)
    fun removePhoto() {
        deleteUnsavedPhoto()
        _uiState.update { it.copy(form = it.form.copy(photoPath = null)) }
    }

    // Saves the card: insert when adding, update when editing.
    // When the save has finished, isFinished becomes true and the screen goes back.
    fun saveCard() {
        val state = _uiState.value
        val form = state.form
        if (!form.isValid) return

        val word = form.word.trim()
        val meaning = form.meaning.trim()
        // An empty pronunciation is saved as null ("no pronunciation"), not as ""
        val pronunciation = form.pronunciation.trim().ifBlank { null }

        viewModelScope.launch {
            if (state.isNewCard) {
                // New cards start in box 1 and are due today (the defaults in Card)
                repository.insertCard(
                    Card(deckId = deckId, word = word, meaning = meaning, pronunciation = pronunciation, photoPath = form.photoPath)
                )
            } else {
                val existing = state.existingCard ?: return@launch
                // copy() keeps the id, box and review date; the text and photo come from the form
                repository.updateCard(
                    existing.copy(word = word, meaning = meaning, pronunciation = pronunciation, photoPath = form.photoPath)
                )
                // The old photo was replaced or removed: its file is no longer needed
                if (existing.photoPath != form.photoPath) photoStorage.delete(existing.photoPath)
            }
            _uiState.update { it.copy(isFinished = true) }
        }
    }

    // Delete card

    fun askToDeleteCard() {
        _showDeleteDialog.value = true
    }

    fun cancelDelete() {
        _showDeleteDialog.value = false
    }

    // Deletes the card and its photo file, then isFinished tells the screen to go back
    fun deleteCard() {
        _showDeleteDialog.value = false
        val card = _uiState.value.existingCard ?: return
        viewModelScope.launch {
            repository.deleteCard(card)
            photoStorage.delete(card.photoPath)
            deleteUnsavedPhoto()
            _uiState.update { it.copy(isFinished = true) }
        }
    }

    // Leaving with X (or Back) without saving: a photo taken on this form would be lost, so delete its file
    override fun onCleared() {
        if (!_uiState.value.isFinished) deleteUnsavedPhoto()
    }

    // Deletes the form's photo only if it is a new one that isn't saved on the card yet
    private fun deleteUnsavedPhoto() {
        val formPhoto = _uiState.value.form.photoPath
        if (formPhoto != null && formPhoto != _uiState.value.existingCard?.photoPath) {
            photoStorage.delete(formPhoto)
        }
    }
}
