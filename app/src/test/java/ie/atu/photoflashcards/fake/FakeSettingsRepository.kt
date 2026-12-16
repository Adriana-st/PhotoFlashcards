package ie.atu.photoflashcards.fake

import ie.atu.photoflashcards.data.SettingsRepository
import ie.atu.photoflashcards.data.ThemeSetting
import ie.atu.photoflashcards.data.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

// A pretend settings store for unit tests: keeps the settings in memory instead of a DataStore file
class FakeSettingsRepository(initial: UserSettings = UserSettings()) : SettingsRepository {

    private val state = MutableStateFlow(initial)
    override val settings: Flow<UserSettings> = state

    override suspend fun setTheme(theme: ThemeSetting) = state.update { it.copy(theme = theme) }
    override suspend fun setReminderEnabled(enabled: Boolean) = state.update { it.copy(reminderEnabled = enabled) }
    override suspend fun setReminderTime(hour: Int, minute: Int) =
        state.update { it.copy(reminderHour = hour, reminderMinute = minute) }
    override suspend fun setWaveToReveal(enabled: Boolean) = state.update { it.copy(waveToReveal = enabled) }
    override suspend fun setShakeToShuffle(enabled: Boolean) = state.update { it.copy(shakeToShuffle = enabled) }
    override suspend fun setOnboardingSeen() = state.update { it.copy(onboardingSeen = true) }
}
