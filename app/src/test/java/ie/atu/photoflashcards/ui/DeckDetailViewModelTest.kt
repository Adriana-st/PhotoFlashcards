package ie.atu.photoflashcards.ui

import androidx.lifecycle.SavedStateHandle
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.DeckWithStats
import ie.atu.photoflashcards.fake.FakeFlashcardsRepository
import ie.atu.photoflashcards.fake.FakePhotoStorage
import ie.atu.photoflashcards.rules.MainDispatcherRule
import ie.atu.photoflashcards.ui.navigation.Screen
import ie.atu.photoflashcards.ui.screens.DeckDetailViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

// Unit tests for DeckDetailViewModel, using the fake repository instead of Room
@OptIn(ExperimentalCoroutinesApi::class) // UnconfinedTestDispatcher is marked experimental
class DeckDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: FakeFlashcardsRepository
    private val photoStorage = FakePhotoStorage()
    private val today = LocalDate.now().toEpochDay()

    @Before
    fun setUp() {
        repository = FakeFlashcardsRepository()
    }

    // Builds the ViewModel the way Navigation does: the deck id arrives in SavedStateHandle
    private fun viewModelFor(deckId: Long) =
        DeckDetailViewModel(SavedStateHandle(mapOf(Screen.ARG_DECK_ID to deckId)), repository, photoStorage)

    // uiState only reads the database while someone is watching it, so start a watcher like the screen would
    private fun TestScope.watch(viewModel: DeckDetailViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
    }

    @Test
    fun loadsTheDeck_andOnlyItsCards() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val animals = repository.insertDeck(Deck(name = "Animals", language = "Spanish"))
        repository.insertCard(Card(deckId = kitchen, word = "la taza", meaning = "cup"))
        repository.insertCard(Card(deckId = kitchen, word = "la mesa", meaning = "table"))
        repository.insertCard(Card(deckId = animals, word = "el gato", meaning = "cat"))

        val viewModel = viewModelFor(kitchen)
        watch(viewModel)

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Kitchen", state.deck?.name)
        assertEquals(listOf("la mesa", "la taza"), state.cards.map { it.word }) // A–Z, no "el gato"
    }

    @Test
    fun countsDueAndLearnedCards() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        repository.insertCard(Card(deckId = kitchen, word = "a", meaning = "1"))                          // due today
        repository.insertCard(Card(deckId = kitchen, word = "b", meaning = "2", nextReviewDate = today + 5))
        repository.insertCard(
            Card(deckId = kitchen, word = "c", meaning = "3", box = DeckWithStats.LEARNED_BOX, nextReviewDate = today + 9)
        )

        val viewModel = viewModelFor(kitchen)
        watch(viewModel)

        assertEquals(1, viewModel.uiState.value.dueCount)
        assertEquals(33, viewModel.uiState.value.learnedPercent) // 1 of 3 cards = 33%
    }

    @Test
    fun unknownDeck_finishesLoadingWithNoDeck() = runTest {
        val viewModel = viewModelFor(99L)
        watch(viewModel)

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.deck)
    }

    @Test
    fun editDeck_dialogStartsWithCurrentValues_andSavesChanges() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchn", language = "Spanish"))
        val viewModel = viewModelFor(kitchen)
        watch(viewModel)

        viewModel.openEditDeckDialog()
        assertEquals("Kitchn", viewModel.dialogState.value.name)
        assertEquals("Spanish", viewModel.dialogState.value.language)

        viewModel.onNameChange("Kitchen ")
        viewModel.saveDeck()

        assertEquals("Kitchen", viewModel.uiState.value.deck?.name) // fixed and trimmed
        assertEquals(kitchen, viewModel.uiState.value.deck?.id)       // same deck, not a new one
        assertFalse(viewModel.dialogState.value.isOpen)
    }

    @Test
    fun editDeck_withBlankLanguage_isNotSaved() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val viewModel = viewModelFor(kitchen)
        watch(viewModel)

        viewModel.openEditDeckDialog()
        viewModel.onLanguageChange("")
        viewModel.saveDeck()

        assertEquals("Spanish", viewModel.uiState.value.deck?.language)
        assertTrue(viewModel.dialogState.value.isOpen)
    }

    @Test
    fun deleteDeck_removesDeckAndItsCards() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        repository.insertCard(Card(deckId = kitchen, word = "la taza", meaning = "cup", photoPath = "cup.jpg"))
        val viewModel = viewModelFor(kitchen)
        watch(viewModel)

        viewModel.askToDeleteDeck()
        assertTrue(viewModel.showDeleteDialog.value)

        viewModel.deleteDeck()

        assertFalse(viewModel.showDeleteDialog.value)
        assertTrue(viewModel.deckDeleted.value) // the screen will go back to Home
        assertNull(repository.getDeck(kitchen).first())
        assertTrue(repository.getCardsForDeck(kitchen).first().isEmpty())
        assertEquals(listOf("cup.jpg"), photoStorage.deletedPaths) // photo files go with their cards
    }
}
