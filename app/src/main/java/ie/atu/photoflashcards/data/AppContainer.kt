package ie.atu.photoflashcards.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import ie.atu.photoflashcards.reminders.ReminderScheduler
import ie.atu.photoflashcards.sensors.SensorAvailability
import java.io.File

// The settings file "settings". by preferencesDataStore makes sure there is only one DataStore for it.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

// Holds the objects the whole app shares
interface AppContainer {
    val flashcardsRepository: FlashcardsRepository
    val studySessionStore: StudySessionStore
    val settingsRepository: SettingsRepository
    val sensorAvailability: SensorAvailability
    val photoStorage: PhotoStorage
    val reminderScheduler: ReminderScheduler
}

// The real container: builds the repository on top of the Room database
class AppDataContainer(private val context: Context) : AppContainer {

    // by lazy: created the first time it's used, then reused
    override val flashcardsRepository: FlashcardsRepository by lazy {
        val database = FlashcardsDatabase.getDatabase(context)
        OfflineFlashcardsRepository(database.deckDao(), database.cardDao())
    }

    // One store for the whole app, so Study can hand its results to the Results screen
    override val studySessionStore: StudySessionStore = StudySessionStore()

    override val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(context.settingsDataStore)
    }

    override val sensorAvailability: SensorAvailability by lazy {
        SensorAvailability.from(context)
    }

    // Card photos go in the app's private "photos" folder
    override val photoStorage: PhotoStorage by lazy {
        FilePhotoStorage(File(context.filesDir, "photos"))
    }

    override val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(context) }
}