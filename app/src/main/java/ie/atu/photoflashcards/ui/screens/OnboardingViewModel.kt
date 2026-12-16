package ie.atu.photoflashcards.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ie.atu.photoflashcards.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ViewModel for Onboarding: remembers that the user has seen it, so the app starts on Home next time
class OnboardingViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {

    // true once the "seen" flag is saved: the screen then goes to Home
    private val _isFinished = MutableStateFlow(false)
    val isFinished: StateFlow<Boolean> = _isFinished.asStateFlow()

    fun finishOnboarding() {
        viewModelScope.launch {
            // Save first, then leave: leaving earlier could cancel the save
            settingsRepository.setOnboardingSeen()
            _isFinished.value = true
        }
    }
}
