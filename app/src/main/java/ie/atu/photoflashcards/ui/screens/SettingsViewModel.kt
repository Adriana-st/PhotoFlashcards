package ie.atu.photoflashcards.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ie.atu.photoflashcards.data.FlashcardsRepository
import ie.atu.photoflashcards.data.SettingsRepository
import ie.atu.photoflashcards.data.ThemeSetting
import ie.atu.photoflashcards.data.UserSettings
import ie.atu.photoflashcards.sensors.SensorAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

// What the Settings screen shows
data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val sensors: SensorAvailability = SensorAvailability(hasProximity = true, hasAccelerometer = true),
)

/**
 * ViewModel for Settings. Each change is saved to DataStore straight away (there is no Save button),
 * and the screen updates because it watches the settings Flow.
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val flashcardsRepository: FlashcardsRepository,
    private val sensorAvailability: SensorAvailability,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> =
        settingsRepository.settings
            .map { SettingsUiState(settings = it, sensors = sensorAvailability) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = SettingsUiState(sensors = sensorAvailability),
            )

    // Whether the "Reset all study progress?" confirmation is open
    private val _showResetDialog = MutableStateFlow(false)
    val showResetDialog: StateFlow<Boolean> = _showResetDialog.asStateFlow()

    fun setTheme(theme: ThemeSetting) {
        viewModelScope.launch { settingsRepository.setTheme(theme) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setReminderEnabled(enabled) }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch { settingsRepository.setReminderTime(hour, minute) }
    }

    fun setWaveToReveal(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWaveToReveal(enabled) }
    }

    fun setShakeToShuffle(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShakeToShuffle(enabled) }
    }

    fun askToResetProgress() {
        _showResetDialog.value = true
    }

    fun cancelReset() {
        _showResetDialog.value = false
    }

    // Puts every card back in box 1, due today. The cards themselves are kept.
    fun resetProgress() {
        _showResetDialog.value = false
        viewModelScope.launch {
            flashcardsRepository.resetAllProgress(LocalDate.now().toEpochDay())
        }
    }
}
