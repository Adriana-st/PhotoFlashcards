package ie.atu.photoflashcards.ui

import ie.atu.photoflashcards.data.Card
import ie.atu.photoflashcards.data.Deck
import ie.atu.photoflashcards.data.ThemeSetting
import ie.atu.photoflashcards.fake.FakeFlashcardsRepository
import ie.atu.photoflashcards.fake.FakeSettingsRepository
import ie.atu.photoflashcards.rules.MainDispatcherRule
import ie.atu.photoflashcards.sensors.SensorAvailability
import ie.atu.photoflashcards.ui.screens.OnboardingViewModel
import ie.atu.photoflashcards.ui.screens.SettingsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

// Unit tests for SettingsViewModel and OnboardingViewModel, using fake repositories
@OptIn(ExperimentalCoroutinesApi::class) // UnconfinedTestDispatcher is marked experimental
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var settingsRepository: FakeSettingsRepository
    private lateinit var flashcardsRepository: FakeFlashcardsRepository
    private val bothSensors = SensorAvailability(hasProximity = true, hasAccelerometer = true)

    @Before
    fun setUp() {
        settingsRepository = FakeSettingsRepository()
        flashcardsRepository = FakeFlashcardsRepository()
    }

    private fun viewModel(sensors: SensorAvailability = bothSensors) =
        SettingsViewModel(settingsRepository, flashcardsRepository, sensors)

    @Test
    fun choosingDarkTheme_isSaved() = runTest {
        viewModel().setTheme(ThemeSetting.DARK)
        assertEquals(ThemeSetting.DARK, settingsRepository.settings.first().theme)
    }

    @Test
    fun reminderSettings_areSaved() = runTest {
        val viewModel = viewModel()
        viewModel.setReminderEnabled(false)
        viewModel.setReminderTime(8, 30)

        val settings = settingsRepository.settings.first()
        assertFalse(settings.reminderEnabled)
        assertEquals(8, settings.reminderHour)
        assertEquals(30, settings.reminderMinute)
    }

    @Test
    fun uiState_showsWhichSensorsThePhoneHas() = runTest {
        val viewModel = viewModel(SensorAvailability(hasProximity = true, hasAccelerometer = false))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertTrue(viewModel.uiState.value.sensors.hasProximity)
        assertFalse(viewModel.uiState.value.sensors.hasAccelerometer)
    }

    @Test
    fun resetProgress_putsEveryCardBackInBoxOne_dueToday() = runTest {
        val today = LocalDate.now().toEpochDay()
        val deck = flashcardsRepository.insertDeck(Deck(name = "Kitchen", language = "Spanish"))
        val cardId = flashcardsRepository.insertCard(
            Card(deckId = deck, word = "la taza", meaning = "cup", box = 4, nextReviewDate = today + 7)
        )
        val viewModel = viewModel()

        viewModel.askToResetProgress()
        assertTrue(viewModel.showResetDialog.value)
        viewModel.resetProgress()

        val card = flashcardsRepository.getCard(cardId).first()!!
        assertEquals(1, card.box)
        assertEquals(today, card.nextReviewDate)
        assertEquals("la taza", card.word) // the card itself is kept
        assertFalse(viewModel.showResetDialog.value)
    }

    @Test
    fun finishingOnboarding_savesSeen_thenFinishes() = runTest {
        val viewModel = OnboardingViewModel(settingsRepository)

        viewModel.finishOnboarding()

        assertTrue(settingsRepository.settings.first().onboardingSeen)
        assertTrue(viewModel.isFinished.value)
    }
}
