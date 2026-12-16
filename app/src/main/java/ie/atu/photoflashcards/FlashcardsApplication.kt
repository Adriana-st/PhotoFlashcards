package ie.atu.photoflashcards

import android.app.Application
import ie.atu.photoflashcards.data.AppContainer
import ie.atu.photoflashcards.data.AppDataContainer
import ie.atu.photoflashcards.reminders.ReminderNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

// Created once when the app starts, before any screen. Holds the app-wide container.
class FlashcardsApplication : Application() {

    lateinit var container: AppContainer

    // Lives as long as the app. SupervisorJob: one failing job doesn't cancel the others.
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppDataContainer(this)
        ReminderNotifier.createChannel(this)
        keepReminderScheduled()
    }

    // Watches the reminder settings and (re)schedules the daily job whenever they change.
    // This also runs at every start, so the reminder is set up on the first launch too.
    private fun keepReminderScheduled() {
        applicationScope.launch {
            container.settingsRepository.settings
                // Only react when a reminder setting changes, not e.g. the theme
                .distinctUntilChanged { old, new ->
                    old.reminderEnabled == new.reminderEnabled &&
                        old.reminderHour == new.reminderHour &&
                        old.reminderMinute == new.reminderMinute
                }
                .collect { settings ->
                    container.reminderScheduler.update(settings.reminderEnabled, settings.reminderHour, settings.reminderMinute)
                }
        }
    }
}
