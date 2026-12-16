package ie.atu.photoflashcards.ui

import androidx.lifecycle.SavedStateHandle
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.fake.FakeFlashcardsRepository
import ie.atu.photoflashcards.fake.FakePhotoStorage
import ie.atu.photoflashcards.rules.MainDispatcherRule
import ie.atu.photoflashcards.ui.navigation.Screen
import ie.atu.photoflashcards.ui.screens.AddEditCardViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

// Unit tests for AddEditCardViewModel, using the fake repository instead of Room
class AddEditCardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: FakeFlashcardsRepository
    private lateinit var photoStorage: FakePhotoStorage
    private val today = LocalDate.now().toEpochDay()

    @Before
    fun setUp() {
        repository = FakeFlashcardsRepository()
        photoStorage = FakePhotoStorage()
    }

    // Builds the ViewModel the way Navigation does: both ids arrive in SavedStateHandle
    private fun viewModelFor(deckId: Long, cardId: Long = Screen.NEW_CARD) =
        AddEditCardViewModel(
            SavedStateHandle(mapOf(Screen.ARG_DECK_ID to deckId, Screen.ARG_CARD_ID to cardId)),
            repository,
            photoStorage,
        )

    @Test
    fun newCard_startsEmptyAndInvalid_withTheDeckLoaded() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))

        val state = viewModelFor(kitchen).uiState.value

        assertTrue(state.isNewCard)
        assertFalse(state.isLoading)
        assertEquals("Spanish", state.deck?.language)
        assertEquals("", state.form.word)
        assertFalse(state.form.isValid)
    }

    @Test
    fun saveNewCard_insertsTrimmedCard_inBoxOneDueToday() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val viewModel = viewModelFor(kitchen)

        viewModel.onWordChange(" la mesa ")
        viewModel.onMeaningChange("table")
        viewModel.onPronunciationChange("   ")  // only spaces: saved as "no pronunciation"
        viewModel.saveCard()

        assertTrue(viewModel.uiState.value.isFinished) // the screen will go back
        val card = repository.getCardsForDeck(kitchen).first().single()
        assertEquals("la mesa", card.word)
        assertEquals("table", card.meaning)
        assertNull(card.pronunciation)
        assertEquals(1, card.box)
        assertEquals(today, card.nextReviewDate)
    }

    @Test
    fun saveCard_withoutMeaning_savesNothing() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val viewModel = viewModelFor(kitchen)

        viewModel.onWordChange("la mesa")
        viewModel.saveCard()

        assertFalse(viewModel.uiState.value.isFinished) // stays on the form
        assertTrue(repository.getCardsForDeck(kitchen).first().isEmpty())
    }

    @Test
    fun wordError_showsOnlyAfterTheUserHasTyped() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val viewModel = viewModelFor(kitchen)

        assertFalse(viewModel.uiState.value.form.showWordError) // new empty form: no red message yet

        viewModel.onWordChange("l")
        viewModel.onWordChange("")

        assertTrue(viewModel.uiState.value.form.showWordError)
    }

    @Test
    fun editCard_loadsCurrentValues() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val cardId = repository.insertCard(
            Card(deckId = kitchen, word = "la tetera", meaning = "kettle", pronunciation = "lah teh-TEH-rah")
        )

        val state = viewModelFor(kitchen, cardId).uiState.value

        assertFalse(state.isNewCard)
        assertEquals("la tetera", state.form.word)
        assertEquals("kettle", state.form.meaning)
        assertEquals("lah teh-TEH-rah", state.form.pronunciation)
        assertTrue(state.form.isValid)
    }

    @Test
    fun editCard_save_changesText_butKeepsBoxReviewDateAndPhoto() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val cardId = repository.insertCard(
            Card(
                deckId = kitchen, word = "la tetera", meaning = "kettel",
                photoPath = "kettle.jpg", box = 3, nextReviewDate = today + 4,
            )
        )
        val viewModel = viewModelFor(kitchen, cardId)

        viewModel.onMeaningChange("kettle")
        viewModel.saveCard()

        val card = repository.getCard(cardId).first()!!
        assertEquals("kettle", card.meaning)        // fixed
        assertEquals(3, card.box)                    // progress kept
        assertEquals(today + 4, card.nextReviewDate)
        assertEquals("kettle.jpg", card.photoPath)
        assertEquals(1, repository.getCardsForDeck(kitchen).first().size) // updated, not added again
    }

    @Test
    fun deleteCard_removesIt() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val cardId = repository.insertCard(Card(deckId = kitchen, word = "la taza", meaning = "cup"))
        val viewModel = viewModelFor(kitchen, cardId)

        viewModel.askToDeleteCard()
        assertTrue(viewModel.showDeleteDialog.value)
        viewModel.deleteCard()

        assertFalse(viewModel.showDeleteDialog.value)
        assertTrue(viewModel.uiState.value.isFinished)
        assertNull(repository.getCard(cardId).first())
    }

    @Test
    fun photoFromTheCamera_isSavedWithTheNewCard() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val viewModel = viewModelFor(kitchen)

        // What the screen does when the Camera screen returns a photo
        viewModel.onPhotoTaken("kettle.jpg")
        assertEquals("kettle.jpg", viewModel.uiState.value.form.photoPath)

        viewModel.onWordChange("la tetera")
        viewModel.onMeaningChange("kettle")
        viewModel.saveCard()

        assertEquals("kettle.jpg", repository.getCardsForDeck(kitchen).first().single().photoPath)
    }

    @Test
    fun replacingThePhoto_deletesTheOldFile_whenSaved() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val cardId = repository.insertCard(Card(deckId = kitchen, word = "la taza", meaning = "cup", photoPath = "old.jpg"))
        val viewModel = viewModelFor(kitchen, cardId)

        viewModel.onPhotoTaken("new.jpg")
        assertTrue(photoStorage.deletedPaths.isEmpty()) // not yet: the user might still cancel
        viewModel.saveCard()

        assertEquals("new.jpg", repository.getCard(cardId).first()?.photoPath)
        assertEquals(listOf("old.jpg"), photoStorage.deletedPaths)
    }

    @Test
    fun takingAnotherPhotoBeforeSaving_deletesTheUnsavedOne() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val viewModel = viewModelFor(kitchen)

        viewModel.onPhotoTaken("first.jpg")
        viewModel.onPhotoTaken("second.jpg")

        assertEquals("second.jpg", viewModel.uiState.value.form.photoPath)
        assertEquals(listOf("first.jpg"), photoStorage.deletedPaths)
    }

    @Test
    fun deletingTheCard_deletesItsPhoto() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val cardId = repository.insertCard(Card(deckId = kitchen, word = "la taza", meaning = "cup", photoPath = "cup.jpg"))
        val viewModel = viewModelFor(kitchen, cardId)

        viewModel.deleteCard()

        assertEquals(listOf("cup.jpg"), photoStorage.deletedPaths)
    }
}
