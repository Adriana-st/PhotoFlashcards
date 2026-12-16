package ie.atu.photoflashcards.ui

import androidx.lifecycle.SavedStateHandle
import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.StudySessionStore
import ie.atu.photoflashcards.data.UserSettings
import ie.atu.photoflashcards.fake.FakeFlashcardsRepository
import ie.atu.photoflashcards.fake.FakeSettingsRepository
import ie.atu.photoflashcards.rules.MainDispatcherRule
import ie.atu.photoflashcards.sensors.SensorAvailability
import ie.atu.photoflashcards.ui.navigation.Screen
import ie.atu.photoflashcards.ui.screens.StudyViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

// Unit tests for StudyViewModel, using the fake repository instead of Room
class StudyViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: FakeFlashcardsRepository
    private lateinit var sessionStore: StudySessionStore
    private val today = LocalDate.now().toEpochDay()

    @Before
    fun setUp() {
        repository = FakeFlashcardsRepository()
        sessionStore = StudySessionStore()
    }

    // By default: both sensor settings on, and a phone that has both sensors
    private fun viewModelFor(
        deckId: Long,
        settings: UserSettings = UserSettings(),
        sensors: SensorAvailability = SensorAvailability(hasProximity = true, hasAccelerometer = true),
    ) = StudyViewModel(
        SavedStateHandle(mapOf(Screen.ARG_DECK_ID to deckId)),
        repository,
        sessionStore,
        FakeSettingsRepository(settings),
        sensors,
    )

    // A deck with the given words, all due today
    private suspend fun deckWith(vararg words: String): Long {
        val deckId = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        words.forEach { repository.insertCard(Card(deckId = deckId, word = it, meaning = it)) }
        return deckId
    }

    @Test
    fun loadsOnlyTheDeckCardsThatAreDue() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        repository.insertCard(Card(deckId = kitchen, word = "la taza", meaning = "cup"))  // due today
        repository.insertCard(Card(deckId = kitchen, word = "la mesa", meaning = "table", nextReviewDate = today + 3))

        val state = viewModelFor(kitchen).uiState.value

        assertEquals(listOf("la taza"), state.cards.map { it.word })
        assertEquals("la taza", state.currentCard?.word)
    }

    @Test
    fun answer_beforeReveal_isIgnored() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        repository.insertCard(Card(deckId = kitchen, word = "la taza", meaning = "cup"))
        val viewModel = viewModelFor(kitchen)

        viewModel.answer(knewIt = true)

        assertEquals(0, viewModel.uiState.value.currentIndex)
    }

    @Test
    fun knewIt_savesNewBox_andMovesToTheNextCard() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val first = repository.insertCard(Card(deckId = kitchen, word = "a", meaning = "1"))
        repository.insertCard(Card(deckId = kitchen, word = "b", meaning = "2"))
        val viewModel = viewModelFor(kitchen)

        viewModel.revealAnswer()
        assertTrue(viewModel.uiState.value.isAnswerShown)
        viewModel.answer(knewIt = true)

        val saved = repository.getCard(first).first()!!
        assertEquals(2, saved.box)
        assertEquals(today + 2, saved.nextReviewDate)
        assertEquals(1, viewModel.uiState.value.currentIndex)
        assertFalse(viewModel.uiState.value.isAnswerShown) // next card starts hidden again
        assertFalse(viewModel.uiState.value.isFinished)
    }

    @Test
    fun lastAnswer_finishesTheSession_andSavesTheResults() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        repository.insertCard(Card(deckId = kitchen, word = "a", meaning = "1", box = 3))
        repository.insertCard(Card(deckId = kitchen, word = "b", meaning = "2", box = 3))
        val viewModel = viewModelFor(kitchen)

        viewModel.revealAnswer()
        viewModel.answer(knewIt = true)
        viewModel.revealAnswer()
        viewModel.answer(knewIt = false)

        assertTrue(viewModel.uiState.value.isFinished)
        val results = sessionStore.lastResults
        assertEquals(2, results.size)
        assertEquals(listOf(4, 1), results.map { it.newBox }) // up one box, then back to box 1
    }

    @Test
    fun shuffle_keepsAnsweredCardsInPlace_andKeepsAllCards() = runTest {
        val kitchen = repository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        listOf("a", "b", "c", "d", "e").forEach { repository.insertCard(Card(deckId = kitchen, word = it, meaning = it)) }
        val viewModel = viewModelFor(kitchen)
        viewModel.revealAnswer()
        viewModel.answer(knewIt = true)                    // "a" is answered
        val answeredFirst = viewModel.uiState.value.cards.first()

        viewModel.shuffle()

        val cards = viewModel.uiState.value.cards
        assertEquals(answeredFirst, cards.first())         // still first
        assertEquals(setOf("a", "b", "c", "d", "e"), cards.map { it.word }.toSet())
    }

    @Test
    fun sensorFeatures_areOn_whenSettingIsOnAndPhoneHasTheSensor() = runTest {
        val state = viewModelFor(deckWith("a")).uiState.value
        assertTrue(state.waveToReveal)
        assertTrue(state.shakeToShuffle)
    }

    @Test
    fun sensorFeatures_areOff_whenTurnedOffInSettings() = runTest {
        val settings = UserSettings(waveToReveal = false, shakeToShuffle = false)
        val state = viewModelFor(deckWith("a"), settings = settings).uiState.value
        assertFalse(state.waveToReveal)
        assertFalse(state.shakeToShuffle)
    }

    @Test
    fun sensorFeatures_areOff_whenThePhoneHasNoSensors() = runTest {
        val noSensors = SensorAvailability(hasProximity = false, hasAccelerometer = false)
        val state = viewModelFor(deckWith("a"), sensors = noSensors).uiState.value
        assertFalse(state.waveToReveal)
        assertFalse(state.shakeToShuffle)
    }

    @Test
    fun wave_revealsTheAnswer() = runTest {
        val viewModel = viewModelFor(deckWith("a"))
        viewModel.onWave()
        assertTrue(viewModel.uiState.value.isAnswerShown)
    }

    @Test
    fun shake_shufflesTheCards() = runTest {
        val viewModel = viewModelFor(deckWith("a", "b", "c"))
        viewModel.onShake()
        assertEquals(1, viewModel.uiState.value.shuffleCount)
    }

    @Test
    fun shake_isIgnored_whileTheAnswerIsShown_orWithOneCardLeft() = runTest {
        val viewModel = viewModelFor(deckWith("a", "b"))
        viewModel.revealAnswer()
        viewModel.onShake()
        assertTrue(viewModel.uiState.value.isAnswerShown) // the answer stays on screen
        assertEquals(0, viewModel.uiState.value.shuffleCount)

        viewModel.answer(knewIt = true) // now only "b" is left
        viewModel.onShake()
        assertEquals(0, viewModel.uiState.value.shuffleCount)
    }
}
