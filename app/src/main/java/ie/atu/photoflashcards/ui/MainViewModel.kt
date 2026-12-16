package ie.atu.photoflashcards.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ie.atu.photoflashcards.data.SettingsRepository
import ie.atu.photoflashcards.data.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for MainActivity: the settings the whole app needs before the first screen is drawn
 * (the theme, and whether to start on Onboarding or Home).
 */
class MainViewModel(settingsRepository: SettingsRepository) : ViewModel() {
    // null until the settings have been read from DataStore (a few milliseconds at start-up).
    // Eagerly: starts reading straight away, not only when the screen starts watching.
    val settings: StateFlow<UserSettings?> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
