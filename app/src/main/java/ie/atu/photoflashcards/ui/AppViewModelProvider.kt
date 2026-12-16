package ie.atu.photoflashcards.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ie.atu.photoflashcards.FlashcardsApplication
import ie.atu.photoflashcards.ui.screens.AddEditCardViewModel
import ie.atu.photoflashcards.ui.screens.CameraViewModel
import ie.atu.photoflashcards.ui.screens.DeckDetailViewModel
import ie.atu.photoflashcards.ui.screens.HomeViewModel
import ie.atu.photoflashcards.ui.screens.OnboardingViewModel
import ie.atu.photoflashcards.ui.screens.ResultsViewModel
import ie.atu.photoflashcards.ui.screens.SettingsViewModel
import ie.atu.photoflashcards.ui.screens.StudyViewModel

/**
 * Creates every ViewModel in the app and gives each one the repository it needs.
 * Screens ask for a ViewModel with viewModel(factory = AppViewModelProvider.Factory).
 */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        // One initializer per ViewModel.
        initializer {
            HomeViewModel(flashcardsApplication().container.flashcardsRepository)
        }
        initializer {
            // createSavedStateHandle(): gives the ViewModel the route's arguments, e.g. deckId
            DeckDetailViewModel(
                createSavedStateHandle(),
                flashcardsApplication().container.flashcardsRepository,
                flashcardsApplication().container.photoStorage,
            )
        }
        initializer {
            AddEditCardViewModel(
                createSavedStateHandle(),
                flashcardsApplication().container.flashcardsRepository,
                flashcardsApplication().container.photoStorage,
            )
        }
        initializer {
            CameraViewModel(flashcardsApplication().container.photoStorage)
        }
        initializer {
            StudyViewModel(
                createSavedStateHandle(),
                flashcardsApplication().container.flashcardsRepository,
                flashcardsApplication().container.studySessionStore,
                flashcardsApplication().container.settingsRepository,
                flashcardsApplication().container.sensorAvailability,
            )
        }
        initializer {
            ResultsViewModel(flashcardsApplication().container.studySessionStore)
        }
        initializer {
            MainViewModel(flashcardsApplication().container.settingsRepository)
        }
        initializer {
            SettingsViewModel(
                flashcardsApplication().container.settingsRepository,
                flashcardsApplication().container.flashcardsRepository,
                flashcardsApplication().container.sensorAvailability,
            )
        }
        initializer {
            OnboardingViewModel(flashcardsApplication().container.settingsRepository)
        }
    }
}

// Gets the running FlashcardsApplication, which holds the app container with the repository
fun CreationExtras.flashcardsApplication(): FlashcardsApplication =
    (this[AndroidViewModelFactory.APPLICATION_KEY] as FlashcardsApplication)
