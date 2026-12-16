package ie.atu.photoflashcards.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ie.atu.photoflashcards.FlashcardsApplication
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * The background job WorkManager runs once a day at the reminder time.
 * It counts the cards that are due and shows a notification only if there are any.
 * CoroutineWorker: doWork is a suspend function, so it can read the database directly.
 */
class ReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as FlashcardsApplication).container

        // The user may have switched the reminder off since this was scheduled
        val settings = container.settingsRepository.settings.first()
        if (!settings.reminderEnabled) return Result.success()

        val dueCount = container.flashcardsRepository.countAllDueCards(LocalDate.now().toEpochDay())
        if (dueCount > 0) ReminderNotifier.show(applicationContext, dueCount)
        return Result.success()
    }
}
