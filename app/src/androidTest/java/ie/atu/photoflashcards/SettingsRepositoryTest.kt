package ie.atu.photoflashcards

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ie.atu.photoflashcards.data.DataStoreSettingsRepository
import ie.atu.photoflashcards.data.ThemeSetting
import ie.atu.photoflashcards.data.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

// Tests the real DataStore settings repository, with its own test file so the app's settings aren't touched
@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    // The DataStore does its file work in this scope; it is cancelled after each test
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var file: File
    private lateinit var repository: DataStoreSettingsRepository

    @Before
    fun setUp() {
        file = context.preferencesDataStoreFile("test_settings_${System.nanoTime()}")
        val dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        repository = DataStoreSettingsRepository(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun newInstall_usesTheDefaults() = runBlocking {
        assertEquals(UserSettings(), repository.settings.first())
    }

    @Test
    fun changes_areSavedToTheFile_andReadBack() = runBlocking {
        repository.setTheme(ThemeSetting.DARK)
        repository.setReminderTime(8, 30)
        repository.setShakeToShuffle(false)
        repository.setOnboardingSeen()

        val settings = repository.settings.first()
        assertEquals(ThemeSetting.DARK, settings.theme)
        assertEquals(8, settings.reminderHour)
        assertEquals(30, settings.reminderMinute)
        assertFalse(settings.shakeToShuffle)
        assertTrue(settings.onboardingSeen)
    }
}
