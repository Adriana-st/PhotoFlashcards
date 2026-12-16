package ie.atu.photoflashcards.ui

import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.DeckWithStats
import ie.atu.photoflashcards.fake.FakeFlashcardsRepository
import ie.atu.photoflashcards.rules.MainDispatcherRule
import ie.atu.photoflashcards.ui.screens.HomeUiState
import ie.atu.photoflashcards.ui.screens.HomeViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

// Unit tests for HomeViewModel, using the fake repository instead of Room
@OptIn(ExperimentalCoroutinesApi::class) // UnconfinedTestDispatcher is marked experimental
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: FakeFlashcardsRepository
    private lateinit var viewModel: HomeViewModel

    private val today = LocalDate.now().toEpochDay()

    // Runs before every test: a new empty repository and a new ViewModel
    @Before
    fun setUp() {
        repository = FakeFlashcardsRepository()
        viewModel = HomeViewModel(repository)
    }

    // homeUiState only reads the database while someone is watching it (WhileSubscribed),
    // so each test starts a watcher in the background, like the screen would
    private fun TestScope.watchHomeUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.homeUiState.collect {}
        }
    }

    @Test
    fun startsWithNoDecks() = runTest {
        watchHomeUiState()
        assertTrue(viewModel.homeUiState.value.decks.isEmpty())
    }

    @Test
    fun createDeck_savesTrimmedDeck_andClosesDialog() = runTest {
        watchHomeUiState()

        viewModel.openAddDeckDialog()
        viewModel.onNameChange("  Kitchen  ")
        viewModel.onLanguageChange("Spanish")
        viewModel.createDeck()

        val deck = viewModel.homeUiState.value.decks.single().deck
        assertEquals("Kitchen", deck.name)       // spaces removed
        assertEquals("Spanish", deck.language)
        assertFalse(viewModel.dialogState.value.isOpen)
    }

    @Test
    fun createDeck_withBlankName_savesNothing() = runTest {
        watchHomeUiState()

        viewModel.openAddDeckDialog()
        viewModel.onNameChange("   ")
        viewModel.onLanguageChange("Spanish")
        assertFalse(viewModel.dialogState.value.isValid)

        viewModel.createDeck()

        assertTrue(viewModel.homeUiState.value.decks.isEmpty())
        assertTrue(viewModel.dialogState.value.isOpen) // the dialog stays open so the user can fix it
    }

    @Test
    fun openAddDeckDialog_firstDeck_hasEmptyLanguage() = runTest {
        watchHomeUiState()
        viewModel.openAddDeckDialog()
        assertEquals("", viewModel.dialogState.value.language)
    }

    @Test
    fun openAddDeckDialog_prefillsLanguageOfNewestDeck() = runTest {
        watchHomeUiState()
        repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        repository.insertDeck(Deck(name = "Animals", language = "Ukrainian")) // newest, but first A–Z

        viewModel.openAddDeckDialog()

        assertEquals("Ukrainian", viewModel.dialogState.value.language)
    }

    @Test
    fun closeDialog_clearsTypedText() = runTest {
        viewModel.openAddDeckDialog()
        viewModel.onNameChange("Kitchen")

        viewModel.closeDialog()

        assertFalse(viewModel.dialogState.value.isOpen)
        assertEquals("", viewModel.dialogState.value.name)
    }

    @Test
    fun homeUiState_countsCardsFromRepository() = runTest {
        watchHomeUiState()
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        repository.insertCard(Card(deckId = kitchen, word = "la taza", meaning = "cup"))  // due today
        repository.insertCard(
            Card(deckId = kitchen, word = "la mesa", meaning = "table", nextReviewDate = today + 3)
        )

        val stats = viewModel.homeUiState.value.decks.single()
        assertEquals(2, stats.cardCount)
        assertEquals(1, stats.dueCount)
        assertEquals(1, viewModel.homeUiState.value.totalDue)
    }

    @Test
    fun uiState_studyNowPicksDeckWithMostDueCards() {
        val state = HomeUiState(
            decks = listOf(
                DeckWithStats(Deck(1, "Kitchen", "Spanish"), cardCount = 10, dueCount = 3, learnedCount = 0),
                DeckWithStats(Deck(2, "Greetings", "Ukrainian"), cardCount = 6, dueCount = 0, learnedCount = 6),
                DeckWithStats(Deck(3, "Animals", "Spanish"), cardCount = 8, dueCount = 5, learnedCount = 1),
            )
        )

        assertEquals(8, state.totalDue)
        assertEquals(2, state.decksWithDue)
        assertEquals(3L, state.deckToStudy?.id)
    }

    @Test
    fun uiState_nothingDue_noDeckToStudy() {
        val state = HomeUiState(
            decks = listOf(DeckWithStats(Deck(1, "Kitchen", "Spanish"), cardCount = 4, dueCount = 0, learnedCount = 0))
        )
        assertNull(state.deckToStudy)
    }
}
