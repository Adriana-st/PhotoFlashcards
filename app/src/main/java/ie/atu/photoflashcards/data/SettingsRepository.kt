package ie.atu.photoflashcards.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// The app's settings. ViewModels only see this interface, so tests can use a fake.
interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setTheme(theme: ThemeSetting)
    suspend fun setReminderEnabled(enabled: Boolean)
    suspend fun setReminderTime(hour: Int, minute: Int)
    suspend fun setWaveToReveal(enabled: Boolean)
    suspend fun setShakeToShuffle(enabled: Boolean)
    suspend fun setOnboardingSeen()
}

/**
 * Stores the settings with Preferences DataStore: small key-value pairs saved in a file on the phone.
 * Settings aren't a table of records, so DataStore fits them better than Room.
 */
class DataStoreSettingsRepository(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    // The key for each value in the file
    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val WAVE_TO_REVEAL = booleanPreferencesKey("wave_to_reveal")
        val SHAKE_TO_SHUFFLE = booleanPreferencesKey("shake_to_shuffle")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
    }

    private val defaults = UserSettings()

    override val settings: Flow<UserSettings> = dataStore.data
        // If the file can't be read, carry on with the default settings instead of crashing
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            UserSettings(
                // A missing (or unknown) value falls back to the default
                theme = prefs[Keys.THEME]?.let { name -> ThemeSetting.entries.find { it.name == name } } ?: defaults.theme,
                reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: defaults.reminderEnabled,
                reminderHour = prefs[Keys.REMINDER_HOUR] ?: defaults.reminderHour,
                reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: defaults.reminderMinute,
                waveToReveal = prefs[Keys.WAVE_TO_REVEAL] ?: defaults.waveToReveal,
                shakeToShuffle = prefs[Keys.SHAKE_TO_SHUFFLE] ?: defaults.shakeToShuffle,
                onboardingSeen = prefs[Keys.ONBOARDING_SEEN] ?: defaults.onboardingSeen,
            )
        }

    // edit { }: changes values and saves the file in one safe step
    override suspend fun setTheme(theme: ThemeSetting) {
        dataStore.edit { it[Keys.THEME] = theme.name }
    }

    override suspend fun setReminderEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.REMINDER_ENABLED] = enabled }
    }

    override suspend fun setReminderTime(hour: Int, minute: Int) {
        dataStore.edit {
            it[Keys.REMINDER_HOUR] = hour
            it[Keys.REMINDER_MINUTE] = minute
        }
    }

    override suspend fun setWaveToReveal(enabled: Boolean) {
        dataStore.edit { it[Keys.WAVE_TO_REVEAL] = enabled }
    }

    override suspend fun setShakeToShuffle(enabled: Boolean) {
        dataStore.edit { it[Keys.SHAKE_TO_SHUFFLE] = enabled }
    }

    override suspend fun setOnboardingSeen() {
        dataStore.edit { it[Keys.ONBOARDING_SEEN] = true }
    }
}
